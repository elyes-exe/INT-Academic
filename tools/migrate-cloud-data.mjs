import { readFile, stat } from 'node:fs/promises';
import path from 'node:path';
import { parseEnv } from 'node:util';
import mysql from 'mysql2/promise';
import { put } from '@vercel/blob';

const database = process.env.MYSQL_DATABASE || 'int_app';
const db = await mysql.createConnection({
  host: process.env.MYSQL_HOST,
  port: Number(process.env.MYSQL_PORT || 4000),
  user: process.env.MYSQL_USER,
  password: process.env.MYSQL_PASSWORD,
  database,
  ssl: { minVersion: 'TLSv1.2' },
  multipleStatements: true,
});

async function importDatabase() {
  const [tables] = await db.query('SHOW TABLES');
  if (tables.length > 0) {
    throw new Error('The target database is not empty; refusing to run the destructive SQL dump.');
  }

  const dump = await readFile(path.join(process.cwd(), 'int_app.sql'), 'utf8');
  await db.query(dump);

  const [columns] = await db.query("SHOW COLUMNS FROM accounts LIKE 'profile_picture'");
  if (columns.length === 0) {
    await db.query('ALTER TABLE accounts ADD COLUMN profile_picture VARCHAR(255) NULL AFTER phone');
  }

  const sourceFile = await readFile(path.join(process.cwd(), '.env.local'), 'utf8');
  const sourceEnv = parseEnv(sourceFile);
  const sourceDb = await mysql.createConnection({
    host: sourceEnv.MYSQL_HOST || sourceEnv.MYSQLHOST || '127.0.0.1',
    port: Number(sourceEnv.MYSQL_PORT || sourceEnv.MYSQLPORT || 3306),
    user: sourceEnv.MYSQL_USER || sourceEnv.MYSQLUSER || 'root',
    password: sourceEnv.MYSQL_PASSWORD || sourceEnv.MYSQLPASSWORD || '',
    database: sourceEnv.MYSQL_DATABASE || sourceEnv.MYSQLDATABASE || 'int_app',
  });
  try {
    const [profiles] = await sourceDb.execute(
      "SELECT id, profile_picture FROM accounts WHERE profile_picture IS NOT NULL AND profile_picture <> ''",
    );
    for (const profile of profiles) {
      const [result] = await db.execute(
        'UPDATE accounts SET profile_picture = ? WHERE id = ?',
        [profile.profile_picture, profile.id],
      );
      if (result.affectedRows === 0) {
        throw new Error('A source account was not found in the imported database.');
      }
    }
  } finally {
    await sourceDb.end();
  }

  console.log('Imported the INT database dump.');
}

function imageContentType(filename) {
  if (filename.endsWith('.jpg') || filename.endsWith('.jpeg')) return 'image/jpeg';
  if (filename.endsWith('.png')) return 'image/png';
  if (filename.endsWith('.webp')) return 'image/webp';
  throw new Error('A referenced avatar has an unsupported file type.');
}

async function migrateAvatars() {
  if (!process.env.BLOB_READ_WRITE_TOKEN) {
    throw new Error('BLOB_READ_WRITE_TOKEN is missing.');
  }

  const [accounts] = await db.execute(
    "SELECT id, profile_picture FROM accounts WHERE profile_picture LIKE '/uploads/avatars/%'",
  );

  for (const account of accounts) {
    const match = String(account.profile_picture).match(/^\/uploads\/avatars\/([0-9a-f-]{36}\.(?:jpg|jpeg|png|webp))$/i);
    if (!match) continue;

    const filename = match[1];
    const localPath = path.join(process.cwd(), 'uploads', 'avatars', filename);
    const [bytes, fileStats] = await Promise.all([readFile(localPath), stat(localPath)]);
    if (fileStats.size > 2 * 1024 * 1024) {
      throw new Error('A referenced avatar exceeds the 2 MB upload limit.');
    }

    const blob = await put(`avatars/${filename}`, bytes, {
      access: 'public',
      contentType: imageContentType(filename.toLowerCase()),
    });
    await db.execute('UPDATE accounts SET profile_picture = ? WHERE id = ?', [blob.url, account.id]);
  }

  console.log(`Migrated ${accounts.length} referenced avatar(s) to Vercel Blob.`);
}

try {
  const actions = new Set(process.argv.slice(2));
  if (actions.size === 0 || actions.has('--import-db')) await importDatabase();
  if (actions.size === 0 || actions.has('--avatars')) await migrateAvatars();
} catch {
  console.error('Cloud data migration failed. Check the TiDB connection, Blob token, and SQL compatibility.');
  process.exitCode = 1;
} finally {
  await db.end();
}
