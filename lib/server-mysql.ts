import mysql from 'mysql2/promise';
import type { ResultSetHeader, RowDataPacket } from 'mysql2';
import { academicDiplomas, academicSectionSeeds, initialAcademicYear } from '@/lib/academic-seed-data';

const databaseName = process.env.MYSQL_DATABASE || process.env.MYSQLDATABASE || 'int_app';
const mysqlDatabaseReady = /^(1|true)$/i.test(process.env.MYSQL_DATABASE_READY || '');
const mysqlSsl = /^(1|true|required)$/i.test(process.env.MYSQL_SSL || '')
  ? { minVersion: 'TLSv1.2' as const }
  : undefined;

const baseConfig = {
  // Cloud database providers may expose unprefixed MYSQLHOST-style names;
  // keep MYSQL_HOST-style names for local development and other hosts too.
  host: process.env.MYSQL_HOST || process.env.MYSQLHOST || '127.0.0.1',
  port: Number(process.env.MYSQL_PORT || process.env.MYSQLPORT || 3306),
  user: process.env.MYSQL_USER || process.env.MYSQLUSER || 'root',
  password: process.env.MYSQL_PASSWORD || process.env.MYSQLPASSWORD || '',
  ...(mysqlSsl ? { ssl: mysqlSsl } : {}),
};

let pool: mysql.Pool | null = null;
let schemaPromise: Promise<void> | null = null;

function getPool() {
  if (!pool) {
    pool = mysql.createPool({
      ...baseConfig,
      database: databaseName,
      waitForConnections: true,
      connectionLimit: 10,
    });
  }

  return pool;
}

async function initializeMysqlSchema() {
  // Hosted providers often give the application user access to one pre-created
  // database only. In that case, don't require global CREATE DATABASE rights.
  if (!mysqlDatabaseReady) {
    const connection = await mysql.createConnection(baseConfig);
    try {
      await connection.query(
        `CREATE DATABASE IF NOT EXISTS \`${databaseName}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`,
      );
    } finally {
      await connection.end();
    }
  }

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS accounts (
      id VARCHAR(64) PRIMARY KEY,
      full_name VARCHAR(255) NOT NULL,
      email VARCHAR(255) NOT NULL UNIQUE,
      phone VARCHAR(50) NULL,
      profile_picture VARCHAR(255) NULL,
      password VARCHAR(255) NOT NULL,
      role ENUM('admin', 'staff', 'prof', 'teacher', 'student') NOT NULL DEFAULT 'student',
      class_name VARCHAR(150) NULL,
      status ENUM('pending', 'verified', 'rejected') NOT NULL DEFAULT 'pending',
      created_at DATETIME NOT NULL,
      verified_at DATETIME NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const [phoneColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM accounts LIKE 'phone'",
  );

  if (phoneColumns.length === 0) {
    await getPool().query('ALTER TABLE accounts ADD COLUMN phone VARCHAR(50) NULL AFTER email');
  }

  const [profilePictureColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM accounts LIKE 'profile_picture'",
  );
  if (profilePictureColumns.length === 0) {
    await getPool().query('ALTER TABLE accounts ADD COLUMN profile_picture VARCHAR(255) NULL AFTER phone');
  }

  const [roleColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM accounts LIKE 'role'",
  );

  const roleType = String(roleColumns[0]?.Type ?? '');
  if (!roleType.includes("'prof'") || !roleType.includes("'teacher'")) {
    await getPool().query(
      "ALTER TABLE accounts MODIFY COLUMN role ENUM('admin', 'staff', 'prof', 'teacher', 'student') NOT NULL DEFAULT 'student'",
    );
  }

  const [accountClassColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM accounts LIKE 'class_name'",
  );

  if (accountClassColumns.length === 0) {
    await getPool().query('ALTER TABLE accounts ADD COLUMN class_name VARCHAR(150) NULL AFTER role');
  }

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS students (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      name VARCHAR(255) NOT NULL,
      email VARCHAR(255) NOT NULL UNIQUE,
      class_name VARCHAR(100) NOT NULL,
      enrollment_date DATE NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS staff_members (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      name VARCHAR(255) NOT NULL,
      email VARCHAR(255) NOT NULL UNIQUE,
      position VARCHAR(255) NOT NULL,
      department VARCHAR(255) NOT NULL,
      join_date DATE NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS classrooms (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      name VARCHAR(255) NOT NULL,
      floor VARCHAR(100) NOT NULL,
      capacity INT NOT NULL DEFAULT 0,
      class_size INT NOT NULL DEFAULT 0,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS exams (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      name VARCHAR(255) NOT NULL,
      status VARCHAR(50) NOT NULL DEFAULT 'Planned',
      start_date DATE NOT NULL,
      end_date DATE NOT NULL,
      classes_count INT NOT NULL DEFAULT 0,
      class_name VARCHAR(150) NOT NULL DEFAULT 'All sections',
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const [examClassColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM exams LIKE 'class_name'",
  );

  if (examClassColumns.length === 0) {
    await getPool().query(
      "ALTER TABLE exams ADD COLUMN class_name VARCHAR(150) NOT NULL DEFAULT 'All sections' AFTER classes_count",
    );
  }

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS announcements (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      title VARCHAR(255) NOT NULL,
      content TEXT NOT NULL,
      target VARCHAR(50) NOT NULL DEFAULT 'All',
      priority VARCHAR(50) NOT NULL DEFAULT 'Normal',
      announcement_date DATE NOT NULL,
      attachment_url VARCHAR(2048) NULL,
      attachment_name VARCHAR(255) NULL,
      demo_key VARCHAR(120) NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const announcementColumns: Array<[string, string]> = [
    ['attachment_url', 'VARCHAR(2048) NULL'],
    ['attachment_name', 'VARCHAR(255) NULL'],
    ['demo_key', 'VARCHAR(120) NULL'],
  ];
  for (const [column, definition] of announcementColumns) {
    const [columns] = await getPool().query<RowDataPacket[]>(`SHOW COLUMNS FROM announcements LIKE '${column}'`);
    if (columns.length === 0) {
      await getPool().query(`ALTER TABLE announcements ADD COLUMN ${column} ${definition}`);
    }
  }
  const [demoKeyIndex] = await getPool().query<RowDataPacket[]>(
    "SHOW INDEX FROM announcements WHERE Key_name = 'uq_announcements_demo_key'",
  );
  if (demoKeyIndex.length === 0) {
    await getPool().query('CREATE UNIQUE INDEX uq_announcements_demo_key ON announcements (demo_key)');
  }
  // The legacy demo job offer is moved into the class-scoped Stage section below.
  await getPool().execute('DELETE FROM announcements WHERE demo_key = ?', ['internship-demo-offer-v1']);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS group_chat_messages (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      class_name VARCHAR(255) NOT NULL,
      sender_id VARCHAR(64) NOT NULL,
      sender_name VARCHAR(255) NOT NULL,
      sender_role VARCHAR(30) NOT NULL,
      message TEXT NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      KEY idx_group_chat_class_id (class_name, id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  for (const [column, definition] of [
    ['attachment_url', 'VARCHAR(2048) NULL'],
    ['attachment_name', 'VARCHAR(255) NULL'],
    ['attachment_type', "ENUM('image', 'pdf') NULL"],
  ]) {
    const [columns] = await getPool().query<RowDataPacket[]>(`SHOW COLUMNS FROM group_chat_messages LIKE '${column}'`);
    if (columns.length === 0) {
      await getPool().query(`ALTER TABLE group_chat_messages ADD COLUMN ${column} ${definition}`);
    }
  }

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS learning_materials (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      class_name VARCHAR(255) NOT NULL,
      subject_id BIGINT NOT NULL,
      subject_name VARCHAR(255) NOT NULL,
      title VARCHAR(255) NOT NULL,
      file_name VARCHAR(255) NOT NULL,
      file_url VARCHAR(2048) NOT NULL,
      uploaded_by VARCHAR(64) NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      KEY idx_learning_material_class_subject (class_name, subject_id, created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS internship_offers (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      title VARCHAR(255) NOT NULL,
      company VARCHAR(255) NOT NULL DEFAULT '',
      description TEXT NOT NULL,
      class_name VARCHAR(255) NOT NULL,
      subject_id BIGINT NOT NULL,
      subject_name VARCHAR(255) NOT NULL,
      contact_email VARCHAR(255) NOT NULL DEFAULT 'intyathrebstage@gmail.com',
      deadline DATE NULL,
      status ENUM('open', 'closed') NOT NULL DEFAULT 'open',
      demo_key VARCHAR(120) NULL,
      created_by VARCHAR(64) NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
      KEY idx_internship_offers_class_status (class_name, status, created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const [internshipDemoColumn] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM internship_offers LIKE 'demo_key'",
  );
  if (internshipDemoColumn.length === 0) {
    await getPool().query('ALTER TABLE internship_offers ADD COLUMN demo_key VARCHAR(120) NULL AFTER status');
  }
  const [internshipDemoIndex] = await getPool().query<RowDataPacket[]>(
    "SHOW INDEX FROM internship_offers WHERE Key_name = 'uq_internship_offers_demo_key'",
  );
  if (internshipDemoIndex.length === 0) {
    await getPool().query('CREATE UNIQUE INDEX uq_internship_offers_demo_key ON internship_offers (demo_key)');
  }

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS internship_applications (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      internship_id BIGINT NOT NULL,
      student_id VARCHAR(64) NOT NULL,
      student_name VARCHAR(255) NOT NULL,
      student_email VARCHAR(255) NOT NULL,
      cv_name VARCHAR(255) NOT NULL,
      cv_data MEDIUMBLOB NOT NULL,
      status ENUM('submitted', 'reviewed', 'accepted', 'rejected') NOT NULL DEFAULT 'submitted',
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      UNIQUE KEY uq_internship_student (internship_id, student_id),
      KEY idx_internship_applications_offer (internship_id, created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS timetable_entries (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      class_name VARCHAR(100) NOT NULL,
      day_name VARCHAR(30) NOT NULL,
      time_slot VARCHAR(50) NOT NULL,
      subject VARCHAR(255) NOT NULL,
      teacher VARCHAR(255) NOT NULL,
      classroom VARCHAR(255) NOT NULL,
      academic_year CHAR(9) NOT NULL DEFAULT '2026-2027',
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      UNIQUE KEY unique_schedule_slot (class_name, day_name, time_slot)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS institution_settings (
      id TINYINT PRIMARY KEY,
      institute_name VARCHAR(255) NOT NULL,
      email VARCHAR(255) NOT NULL,
      phone VARCHAR(100) NOT NULL,
      address VARCHAR(255) NOT NULL,
      notifications BOOLEAN NOT NULL DEFAULT TRUE,
      email_alerts BOOLEAN NOT NULL DEFAULT TRUE,
      two_factor BOOLEAN NOT NULL DEFAULT FALSE,
      updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS activity_logs (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      action VARCHAR(50) NOT NULL,
      resource VARCHAR(100) NOT NULL,
      item_label VARCHAR(255) NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      INDEX idx_activity_created_at (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS app_migrations (
      name VARCHAR(100) PRIMARY KEY,
      applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS verification_codes (
      id CHAR(36) PRIMARY KEY,
      email VARCHAR(255) NOT NULL,
      code_hash CHAR(64) NOT NULL,
      purpose ENUM('signup', 'password-reset') NOT NULL,
      expires_at BIGINT NOT NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      KEY idx_verification_code_expiry (expires_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().execute(
    "INSERT IGNORE INTO app_migrations (name) VALUES ('academic_catalogue_2026_2027_v1')",
  );

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS academic_diplomas (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      code VARCHAR(12) NOT NULL UNIQUE,
      name VARCHAR(255) NOT NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS academic_sections (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      diploma_id BIGINT NOT NULL,
      code VARCHAR(100) NOT NULL,
      name VARCHAR(255) NOT NULL,
      class_program VARCHAR(255) NOT NULL,
      status ENUM('active', 'inactive') NOT NULL DEFAULT 'active',
      UNIQUE KEY uq_academic_section_code (diploma_id, code),
      CONSTRAINT fk_academic_sections_diploma FOREIGN KEY (diploma_id)
        REFERENCES academic_diplomas(id) ON UPDATE CASCADE ON DELETE RESTRICT
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS academic_classes (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      section_id BIGINT NOT NULL,
      name VARCHAR(255) NOT NULL,
      academic_year CHAR(9) NOT NULL,
      study_year TINYINT UNSIGNED NOT NULL DEFAULT 0,
      status ENUM('active', 'inactive') NOT NULL DEFAULT 'active',
      UNIQUE KEY uq_academic_class_year (section_id, academic_year, study_year),
      UNIQUE KEY uq_academic_class_name_year (name, academic_year),
      CONSTRAINT fk_academic_classes_section FOREIGN KEY (section_id)
        REFERENCES academic_sections(id) ON UPDATE CASCADE ON DELETE RESTRICT
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  await getPool().query(`
    CREATE TABLE IF NOT EXISTS academic_subjects (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      section_id BIGINT NOT NULL,
      class_id BIGINT NULL,
      name VARCHAR(255) NOT NULL,
      category VARCHAR(100) NOT NULL DEFAULT 'Programme',
      description TEXT NULL,
      coefficient DECIMAL(6,2) NULL,
      weekly_hours DECIMAL(5,2) NULL,
      academic_year CHAR(9) NOT NULL,
      study_year TINYINT UNSIGNED NOT NULL DEFAULT 0,
      semester VARCHAR(30) NOT NULL DEFAULT 'Annual',
      status ENUM('active', 'inactive') NOT NULL DEFAULT 'active',
      teacher_id VARCHAR(64) NULL,
      UNIQUE KEY uq_academic_subject (section_id, academic_year, semester, study_year, name),
      KEY idx_academic_subject_class (class_id, status),
      CONSTRAINT fk_academic_subjects_section FOREIGN KEY (section_id)
        REFERENCES academic_sections(id) ON UPDATE CASCADE ON DELETE RESTRICT,
      CONSTRAINT fk_academic_subjects_class FOREIGN KEY (class_id)
        REFERENCES academic_classes(id) ON UPDATE CASCADE ON DELETE SET NULL,
      CONSTRAINT fk_academic_subjects_teacher FOREIGN KEY (teacher_id)
        REFERENCES accounts(id) ON UPDATE CASCADE ON DELETE SET NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const [accountClassIdColumns] = await getPool().query<RowDataPacket[]>(
    "SHOW COLUMNS FROM accounts LIKE 'class_id'",
  );
  if (accountClassIdColumns.length === 0) {
    await getPool().query('ALTER TABLE accounts ADD COLUMN class_id BIGINT NULL AFTER class_name');
  }

  await addForeignKeyIfMissing('accounts', 'fk_accounts_academic_class',
    'FOREIGN KEY (class_id) REFERENCES academic_classes(id) ON UPDATE CASCADE ON DELETE SET NULL');

  const timetableColumns: Array<[string, string]> = [
    ['class_id', 'BIGINT NULL'],
    ['subject_id', 'BIGINT NULL'],
    ['teacher_id', 'VARCHAR(64) NULL'],
    ['classroom_id', 'BIGINT NULL'],
    ['academic_year', "CHAR(9) NOT NULL DEFAULT '2026-2027'"],
  ];
  for (const [column, definition] of timetableColumns) {
    const [columns] = await getMysqlPool().query<RowDataPacket[]>(`SHOW COLUMNS FROM timetable_entries LIKE '${column}'`);
    if (columns.length === 0) {
      await getMysqlPool().query(`ALTER TABLE timetable_entries ADD COLUMN ${column} ${definition}`);
    }
  }

  await addForeignKeyIfMissing('timetable_entries', 'fk_timetable_academic_class',
    'FOREIGN KEY (class_id) REFERENCES academic_classes(id) ON UPDATE CASCADE ON DELETE RESTRICT');
  await addForeignKeyIfMissing('timetable_entries', 'fk_timetable_academic_subject',
    'FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON UPDATE CASCADE ON DELETE SET NULL');
  await addForeignKeyIfMissing('timetable_entries', 'fk_timetable_teacher',
    'FOREIGN KEY (teacher_id) REFERENCES accounts(id) ON UPDATE CASCADE ON DELETE SET NULL');
  await addForeignKeyIfMissing('timetable_entries', 'fk_timetable_classroom',
    'FOREIGN KEY (classroom_id) REFERENCES classrooms(id) ON UPDATE CASCADE ON DELETE SET NULL');

  const [academicSeedMarker] = await getMysqlPool().execute<RowDataPacket[]>(
    "SELECT name FROM app_migrations WHERE name = 'academic_subjects_2026_2027_seed_v1' LIMIT 1",
  );
  const [existingSeedRows] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT COUNT(*) AS subject_count FROM academic_subjects WHERE academic_year = ?',
    [initialAcademicYear],
  );
  const seedInitialSubjects = academicSeedMarker.length === 0 && Number(existingSeedRows[0]?.subject_count ?? 0) === 0;
  await seedAcademicYear(initialAcademicYear, seedInitialSubjects);
  await scopeSubjectsToClasses(initialAcademicYear);
  await getMysqlPool().execute(
    "INSERT IGNORE INTO app_migrations (name) VALUES ('academic_subjects_2026_2027_seed_v1')",
  );
  await syncAccountAcademicClasses();
  await syncTimetableAcademicReferences();
  await getMysqlPool().execute(
    `INSERT IGNORE INTO academic_subjects
      (section_id, class_id, name, category, academic_year, study_year, semester, status)
     SELECT c.section_id, c.id, 'Stage', 'Programme', c.academic_year, c.study_year, 'Annual', 'active'
     FROM academic_classes c
     JOIN academic_sections s ON s.id = c.section_id
     JOIN academic_diplomas d ON d.id = s.diploma_id
     WHERE c.name = ? AND c.academic_year = ? AND d.code = 'BTP' AND c.study_year = 1
     LIMIT 1`,
    ['BTP Formalités Douanières - 1ère année', initialAcademicYear],
  );
  await getMysqlPool().execute(
    `INSERT IGNORE INTO internship_offers
      (title, company, description, class_name, subject_id, subject_name, contact_email, deadline, status, demo_key, created_by)
     SELECT ?, ?, ?, c.name, sub.id, sub.name, ?, NULL, 'open', 'internship-demo-offer-v1', 'system-demo'
     FROM academic_classes c
     JOIN academic_sections s ON s.id = c.section_id
     JOIN academic_diplomas d ON d.id = s.diploma_id
     JOIN academic_subjects sub ON sub.class_id = c.id AND sub.status = 'active'
       AND sub.academic_year = c.academic_year AND sub.name = ?
     WHERE c.name = ? AND c.academic_year = ? AND d.code = 'BTP' AND c.study_year = 1
     LIMIT 1`,
    [
      'OFFRE D’EMPLOI – Stage en formalités douanières',
      'Société située à Radès',
      'Une société située à Radès souhaite recruter 3 diplômés de l’INT titulaires d’un BTP Formalités douanières.\n\nEnvoyez votre CV à : intyathrebstage@gmail.com en indiquant comme objet : DE17092026.\n\nPour plus d’informations, veuillez contacter l’administration :\n71 781 515 / 22 425 657',
      'intyathrebstage@gmail.com',
      'Stage',
      'BTP Formalités Douanières - 1ère année',
      initialAcademicYear,
    ],
  );

  const [scheduleIndexes] = await getMysqlPool().query<RowDataPacket[]>(
    "SHOW INDEX FROM timetable_entries WHERE Key_name IN ('unique_schedule_slot', 'unique_schedule_class_slot')",
  );
  const indexNames = new Set(scheduleIndexes.map((row) => String(row.Key_name)));
  if (indexNames.has('unique_schedule_slot')) {
    await getMysqlPool().query('ALTER TABLE timetable_entries DROP INDEX unique_schedule_slot');
  }
  if (!indexNames.has('unique_schedule_class_slot')) {
    await getMysqlPool().query(
      'ALTER TABLE timetable_entries ADD UNIQUE KEY unique_schedule_class_slot (class_id, class_name, academic_year, day_name, time_slot)',
    );
  }
  await seedCapVendeurTimetable();

  await getPool().execute(
    `
      INSERT INTO institution_settings
        (id, institute_name, email, phone, address, notifications, email_alerts, two_factor)
      VALUES
        (1, 'INT App', '', '', '', TRUE, TRUE, FALSE)
      ON DUPLICATE KEY UPDATE id = id
    `,
  );

  const migrationConnection = await getPool().getConnection();
  try {
    await migrationConnection.beginTransaction();
    const [migration] = await migrationConnection.execute<ResultSetHeader>(
      "INSERT IGNORE INTO app_migrations (name) VALUES ('remove_seeded_demo_data_v1')",
    );

    if (migration.affectedRows > 0) {
      await migrationConnection.execute(
        `DELETE FROM accounts
         WHERE id IN ('demo-admin', 'demo-staff-account', 'demo-student-account')
            OR (email = 'admin@int.edu' AND password = 'admin123')
            OR email IN ('staff.demo@int.edu', 'student.demo@int.edu', 'nadia.staff.demo@int.edu')`,
      );
      await migrationConnection.execute(
        "DELETE FROM students WHERE name LIKE '%demo%' OR email LIKE '%demo%' OR class_name LIKE '%demo%'",
      );
      await migrationConnection.execute(
        "DELETE FROM staff_members WHERE name LIKE '%demo%' OR email LIKE '%demo%' OR position LIKE '%demo%' OR department LIKE '%demo%'",
      );
      await migrationConnection.execute(
        "DELETE FROM classrooms WHERE name LIKE '%demo%'",
      );
      await migrationConnection.execute(
        "DELETE FROM exams WHERE name LIKE '%demo%' OR class_name LIKE '%demo%'",
      );
      await migrationConnection.execute(
        "DELETE FROM announcements WHERE title LIKE '%demo%' OR content LIKE '%demo%' OR content LIKE '%sample%'",
      );
      await migrationConnection.execute(
        "DELETE FROM timetable_entries WHERE class_name LIKE '%demo%' OR subject LIKE '%demo%' OR teacher LIKE '%demo%' OR classroom LIKE '%demo%'",
      );
      await migrationConnection.execute(
        "DELETE FROM activity_logs WHERE item_label LIKE '%demo%' OR item_label LIKE '%sample%'",
      );
      await migrationConnection.execute(
        `UPDATE institution_settings
         SET institute_name = 'INT App', email = '', phone = '', address = ''
         WHERE id = 1 AND email = 'admin@int.edu'
           AND phone = '+1 (555) 123-4567' AND address = '123 Education Street, City'`,
      );
    }

    await migrationConnection.commit();
  } catch (error) {
    await migrationConnection.rollback();
    throw error;
  } finally {
    migrationConnection.release();
  }
}

async function addForeignKeyIfMissing(table: string, name: string, definition: string) {
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT CONSTRAINT_NAME FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = ? AND TABLE_NAME = ? AND CONSTRAINT_NAME = ? AND CONSTRAINT_TYPE = \'FOREIGN KEY\'',
    [databaseName, table, name],
  );
  if (rows.length === 0) {
    await getMysqlPool().query(`ALTER TABLE ${table} ADD CONSTRAINT ${name} ${definition}`);
  }
}

async function seedAcademicYear(academicYear: string, seedSubjects = false) {
  const pool = getMysqlPool();
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();
    for (const diploma of academicDiplomas) {
      await connection.execute('INSERT IGNORE INTO academic_diplomas (code, name) VALUES (?, ?)', [diploma.code, diploma.name]);
    }
    for (const section of academicSectionSeeds) {
      const [diplomas] = await connection.execute<RowDataPacket[]>(
        'SELECT id FROM academic_diplomas WHERE code = ? LIMIT 1', [section.diplomaCode],
      );
      const diplomaId = Number(diplomas[0]?.id);
      await connection.execute(
        `INSERT INTO academic_sections (diploma_id, code, name, class_program, status)
         VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE name = VALUES(name), class_program = VALUES(class_program), status = VALUES(status)`,
        [diplomaId, section.code, section.name, section.classProgram, section.active ? 'active' : 'inactive'],
      );
      const [sections] = await connection.execute<RowDataPacket[]>(
        'SELECT id FROM academic_sections WHERE diploma_id = ? AND code = ? LIMIT 1', [diplomaId, section.code],
      );
      const sectionId = Number(sections[0]?.id);
      for (const studyYear of section.studyYears) {
        const name = studyYear === 0
          ? `${section.diplomaCode} ${section.classProgram}`
          : `${section.diplomaCode} ${section.classProgram} - ${studyYear === 1 ? '1ère' : '2ème'} année`;
        await connection.execute(
          `INSERT INTO academic_classes (section_id, name, academic_year, study_year, status)
           VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE name = VALUES(name), status = VALUES(status)`,
          [sectionId, name, academicYear, studyYear, section.active ? 'active' : 'inactive'],
        );
        if (seedSubjects) {
          const [classRows] = await connection.execute<RowDataPacket[]>(
            'SELECT id FROM academic_classes WHERE section_id = ? AND academic_year = ? AND study_year = ? LIMIT 1',
            [sectionId, academicYear, studyYear],
          );
          const classId = Number(classRows[0]?.id);
          for (const group of section.subjectGroups) {
            for (const subject of group.subjects) {
              await connection.execute(
                `INSERT IGNORE INTO academic_subjects
                  (section_id, class_id, name, category, academic_year, study_year, semester, status)
                 VALUES (?, ?, ?, ?, ?, ?, 'Annual', 'active')`,
                [sectionId, classId, subject, group.category, academicYear, studyYear],
              );
            }
          }
        }
      }
    }
    await connection.commit();
  } catch (error) {
    await connection.rollback();
    throw error;
  } finally {
    connection.release();
  }
}

async function scopeSubjectsToClasses(academicYear: string) {
  const migrationName = `academic_subjects_class_scope_${academicYear.replace('-', '_')}_v1`;
  const [appliedMigrations] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT name FROM app_migrations WHERE name = ? LIMIT 1', [migrationName],
  );
  if (appliedMigrations.length > 0) return;

  const connection = await getMysqlPool().getConnection();
  try {
    await connection.beginTransaction();
    const [classRows] = await connection.execute<RowDataPacket[]>(
      'SELECT id, section_id, study_year FROM academic_classes WHERE academic_year = ?',
      [academicYear],
    );
    for (const classRow of classRows) {
      await connection.execute(
        `INSERT INTO academic_subjects
          (section_id, class_id, name, category, description, coefficient, weekly_hours, academic_year, study_year, semester, status, teacher_id)
         SELECT src.section_id, ?, src.name, src.category, src.description, src.coefficient, src.weekly_hours,
           src.academic_year, ?, src.semester, src.status, src.teacher_id
         FROM academic_subjects src
         WHERE src.section_id = ? AND src.academic_year = ? AND src.class_id IS NULL
           AND src.status = 'active'
           AND (src.study_year = 0 OR src.study_year = ?)
         ON DUPLICATE KEY UPDATE class_id = VALUES(class_id), category = VALUES(category),
           description = VALUES(description), coefficient = VALUES(coefficient), weekly_hours = VALUES(weekly_hours),
           status = VALUES(status), teacher_id = VALUES(teacher_id)`,
        [Number(classRow.id), Number(classRow.study_year), Number(classRow.section_id), academicYear, Number(classRow.study_year)],
      );
    }
    await connection.execute(
      "UPDATE academic_subjects SET status = 'inactive' WHERE academic_year = ? AND class_id IS NULL AND status = 'active'",
      [academicYear],
    );
    await connection.execute('INSERT IGNORE INTO app_migrations (name) VALUES (?)', [migrationName]);
    await connection.commit();
  } catch (error) {
    await connection.rollback();
    throw error;
  } finally {
    connection.release();
  }
}

async function syncAccountAcademicClasses() {
  await getMysqlPool().execute(
    `UPDATE accounts a
     LEFT JOIN academic_classes c ON c.name = a.class_name AND c.academic_year = ?
     SET a.class_id = c.id
     WHERE a.class_name IS NOT NULL AND a.class_name <> ''`,
    [initialAcademicYear],
  );
}

async function syncTimetableAcademicReferences() {
  await getMysqlPool().execute(
    `UPDATE timetable_entries t
     LEFT JOIN academic_classes c ON c.name = t.class_name AND c.academic_year = ?
     SET t.class_id = c.id
     WHERE t.class_id IS NULL`,
    [initialAcademicYear],
  );
  await getMysqlPool().execute(
    `UPDATE timetable_entries t
     JOIN academic_classes c ON c.id = t.class_id
     JOIN academic_sections s ON s.id = c.section_id
     JOIN academic_subjects sub ON sub.section_id = s.id
       AND sub.academic_year = c.academic_year
       AND sub.study_year = c.study_year
       AND sub.class_id = c.id
       AND sub.name = t.subject
     SET t.subject_id = sub.id
     `,
  );
  await getMysqlPool().execute(
    `UPDATE timetable_entries t
     JOIN accounts a ON a.full_name = TRIM(SUBSTRING_INDEX(t.teacher, ' - ', 1))
       AND a.role IN ('teacher', 'prof')
     SET t.teacher_id = a.id
     WHERE t.teacher_id IS NULL`,
  );
  await getMysqlPool().execute(
    `UPDATE timetable_entries t JOIN classrooms c ON c.name = t.classroom
     SET t.classroom_id = c.id WHERE t.classroom_id IS NULL`,
  );
}

async function seedCapVendeurTimetable() {
  const migrationName = 'cap_vendeur_full_timetable_2026_2027_v1';
  const pool = getMysqlPool();
  const [applied] = await pool.execute<RowDataPacket[]>(
    'SELECT name FROM app_migrations WHERE name = ? LIMIT 1', [migrationName],
  );
  if (applied.length > 0) return;

  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();
    const [classRows] = await connection.execute<RowDataPacket[]>(
      `SELECT c.id, c.name FROM academic_classes c
       JOIN academic_sections s ON s.id = c.section_id
       JOIN academic_diplomas d ON d.id = s.diploma_id
       WHERE c.name = ? AND c.academic_year = ? AND c.study_year = 0 AND d.code = 'CAP'
       LIMIT 1`,
      ['CAP Vendeur Caissier', initialAcademicYear],
    );
    const classRow = classRows[0];
    if (!classRow) {
      await connection.rollback();
      return;
    }

    const classId = Number(classRow.id);
    const [subjectRows] = await connection.execute<RowDataPacket[]>(
      `SELECT id, name FROM academic_subjects
       WHERE class_id = ? AND academic_year = ? AND study_year = 0 AND status = 'active'
       ORDER BY name`,
      [classId, initialAcademicYear],
    );
    if (subjectRows.length === 0) {
      await connection.rollback();
      return;
    }

    const [existingSlots] = await connection.execute<RowDataPacket[]>(
      'SELECT day_name, time_slot FROM timetable_entries WHERE class_id = ? AND academic_year = ?',
      [classId, initialAcademicYear],
    );
    const occupied = new Set(existingSlots.map((row) => `${String(row.day_name)}|${String(row.time_slot)}`));
    const [teacherRows] = await connection.execute<RowDataPacket[]>(
      `SELECT id, full_name, class_name FROM accounts
       WHERE role IN ('teacher', 'prof') AND status = 'verified' ORDER BY full_name`,
    );
    const classTeachers = teacherRows.filter((row) =>
      String(row.class_name ?? '').toLocaleLowerCase().includes('cap vendeur'),
    );
    const teachers = classTeachers.length > 0 ? classTeachers : teacherRows;
    const [classroomRows] = await connection.execute<RowDataPacket[]>(
      'SELECT id, name FROM classrooms ORDER BY name',
    );
    const rooms = classroomRows.length > 0
      ? classroomRows.map((row) => ({ id: Number(row.id), name: String(row.name) }))
      : [{ id: null, name: 'Salle 101' }, { id: null, name: 'Salle 102' }, { id: null, name: 'Salle 103' }];

    let randomState = 0x56454e44;
    const random = () => {
      randomState = (Math.imul(randomState, 1664525) + 1013904223) >>> 0;
      return randomState / 0x100000000;
    };
    const shuffledSubjects = [...subjectRows];
    for (let index = shuffledSubjects.length - 1; index > 0; index -= 1) {
      const swapIndex = Math.floor(random() * (index + 1));
      [shuffledSubjects[index], shuffledSubjects[swapIndex]] = [shuffledSubjects[swapIndex], shuffledSubjects[index]];
    }
    const days = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday'];
    const slots = ['08:00 - 09:30', '09:30 - 11:00', '11:00 - 12:30', '12:30 - 14:00', '14:00 - 15:30', '15:30 - 17:00'];
    let scheduleIndex = 0;

    for (const day of days) {
      for (const time of slots) {
        if (occupied.has(`${day}|${time}`)) continue;
        const subject = shuffledSubjects[scheduleIndex % shuffledSubjects.length];
        const teacher = teachers.length > 0 ? teachers[Math.floor(random() * teachers.length)] : null;
        const room = rooms[Math.floor(random() * rooms.length)];
        await connection.execute(
          `INSERT IGNORE INTO timetable_entries
            (class_name, day_name, time_slot, subject, teacher, classroom, academic_year,
             class_id, subject_id, teacher_id, classroom_id)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
          [
            String(classRow.name), day, time, String(subject.name),
            teacher ? String(teacher.full_name) : 'INT Teacher', room.name, initialAcademicYear,
            classId, Number(subject.id), teacher ? String(teacher.id) : null, room.id,
          ],
        );
        scheduleIndex += 1;
      }
    }
    await connection.execute('INSERT IGNORE INTO app_migrations (name) VALUES (?)', [migrationName]);
    await connection.commit();
  } catch (error) {
    await connection.rollback();
    throw error;
  } finally {
    connection.release();
  }
}

export async function ensureAcademicYear(academicYear: string) {
  const [startYear, endYear] = academicYear.split('-').map(Number);
  if (!/^\d{4}-\d{4}$/.test(academicYear) || endYear !== startYear + 1) {
    throw new Error('Academic year must use consecutive YYYY-YYYY values.');
  }
  await seedAcademicYear(academicYear, false);
  if (academicYear !== initialAcademicYear) {
    const [priorYears] = await getMysqlPool().execute<RowDataPacket[]>(
      'SELECT DISTINCT academic_year FROM academic_subjects WHERE academic_year < ? ORDER BY academic_year DESC LIMIT 1',
      [academicYear],
    );
    const sourceYear = priorYears[0]?.academic_year ? String(priorYears[0].academic_year) : null;
    if (sourceYear) {
      await getMysqlPool().execute(
        `INSERT IGNORE INTO academic_subjects
          (section_id, class_id, name, category, description, coefficient, weekly_hours,
           academic_year, study_year, semester, status, teacher_id)
         SELECT section_id, NULL, name, category, description, coefficient, weekly_hours,
           ?, study_year, semester, status, NULL
         FROM academic_subjects WHERE academic_year = ?`,
        [academicYear, sourceYear],
      );
    }
  }
  await scopeSubjectsToClasses(academicYear);
}

export async function ensureMysqlSchema() {
  if (!schemaPromise) {
    schemaPromise = initializeMysqlSchema().catch((error) => {
      schemaPromise = null;
      throw error;
    });
  }
  return schemaPromise;
}

export function getMysqlPool() {
  return getPool();
}

export function mysqlDate(date: string | undefined) {
  if (!date) {
    return null;
  }

  return new Date(date).toISOString().slice(0, 19).replace('T', ' ');
}

export function isoDate(value: unknown) {
  if (!value) {
    return undefined;
  }

  return value instanceof Date ? value.toISOString() : new Date(String(value)).toISOString();
}
