package com.example.intapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [UserEntity::class, SubjectEntity::class, TimetableEntity::class, AnnouncementEntity::class, ClassroomEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun subjectDao(): SubjectDao
    abstract fun timetableDao(): TimetableDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun classroomDao(): ClassroomDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Delete only rows matching the seeder's known IDs and complete sample values.
                db.execSQL("DELETE FROM users WHERE id IN ('account-1793989124262','account-1793993688458','admin-int-admin','google-4b5732b1-2b4a-4a84-8352-affe3f9ecb67')")
                db.execSQL("DELETE FROM subjects WHERE id GLOB '[0-9]*' AND code = 'SUBJ-' || id AND teacherName = 'Faculty' AND description = 'Programme - Annual'")
                db.execSQL("DELETE FROM timetables WHERE (id='1' AND dayOfWeek='MONDAY' AND startTime='08:30' AND endTime='10:00' AND subjectName='Technique comptable' AND room='Room 101' AND targetRole='STUDENT') OR (id='2' AND dayOfWeek='MONDAY' AND startTime='10:15' AND endTime='11:45' AND subjectName='Législation commerciale' AND room='Room 103' AND targetRole='STUDENT') OR (id='3' AND dayOfWeek='MONDAY' AND startTime='13:30' AND endTime='15:00' AND subjectName='Comptabilisation des opérations courantes' AND room='Lab 2' AND targetRole='STUDENT') OR (id='4' AND dayOfWeek='TUESDAY' AND startTime='08:30' AND endTime='10:00' AND subjectName='Internet' AND room='Lab 4' AND targetRole='STUDENT') OR (id='5' AND dayOfWeek='TUESDAY' AND startTime='10:15' AND endTime='11:45' AND subjectName='Systèmes d’exploitation' AND room='Room 205' AND targetRole='STUDENT') OR (id='6' AND dayOfWeek='WEDNESDAY' AND startTime='09:00' AND endTime='12:00' AND subjectName='Projet Workshop' AND room='Hall A' AND targetRole='ALL') OR (id='7' AND dayOfWeek='THURSDAY' AND startTime='08:30' AND endTime='10:00' AND subjectName='Sécurité des réseaux' AND room='Room 102' AND targetRole='STUDENT') OR (id='8' AND dayOfWeek='THURSDAY' AND startTime='10:15' AND endTime='11:45' AND subjectName='Algorithmique et structures de données' AND room='Room 104' AND targetRole='STUDENT') OR (id='9' AND dayOfWeek='FRIDAY' AND startTime='09:30' AND endTime='11:00' AND subjectName='Traitement vidéo' AND room='Room 301' AND targetRole='STUDENT')")
                db.execSQL("DELETE FROM announcements WHERE (id='1' AND title='Welcome to INT Academic Year 2026-2027' AND content='We are thrilled to welcome all new and returning students to the Institute of National Technology. Please check your timetables on the app.' AND author='Administration Office' AND date='2026-11-07 09:00') OR (id='2' AND title='Academic Catalogue 2026-2027 Published' AND content='The updated academic subjects and section curricula for 2026-2027 are now available.' AND author='Academic Affairs' AND date='2026-11-07 10:00') OR (id='3' AND title='Faculty & Staff Notice' AND content='Departmental meetings and course coordination sessions will take place this week.' AND author='Dean of Faculty' AND date='2026-11-07 11:00')")
                db.execSQL("DELETE FROM classrooms WHERE (id='c1' AND name='Room 101' AND capacity=40 AND building='Building A' AND status='Available') OR (id='c2' AND name='Room 102' AND capacity=35 AND building='Building A' AND status='Occupied') OR (id='c3' AND name='Lab 2' AND capacity=25 AND building='IT Block' AND status='Available') OR (id='c4' AND name='Lab 4' AND capacity=30 AND building='IT Block' AND status='Available') OR (id='c5' AND name='Hall A' AND capacity=150 AND building='Main Auditorium' AND status='Available') OR (id='c6' AND name='Room 205' AND capacity=50 AND building='Building B' AND status='Maintenance')")

                val userColumns = mutableSetOf<String>()
                db.query("PRAGMA table_info(users)").use { cursor ->
                    val nameColumn = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) userColumns += cursor.getString(nameColumn)
                }
                val phoneValue = if ("phone" in userColumns) "phone" else "NULL"
                db.execSQL("CREATE TABLE users_v2 (id TEXT NOT NULL, email TEXT NOT NULL, name TEXT NOT NULL, role TEXT NOT NULL, phone TEXT, isVerified INTEGER NOT NULL, className TEXT, createdAt INTEGER NOT NULL, isActiveSession INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'pending', PRIMARY KEY(id))")
                db.execSQL("INSERT INTO users_v2 (id,email,name,role,phone,isVerified,className,createdAt,isActiveSession,status) SELECT id,email,name,role,$phoneValue,isVerified,className,createdAt,0,CASE WHEN isVerified=1 THEN 'verified' ELSE 'pending' END FROM users")
                db.execSQL("DROP TABLE users")
                db.execSQL("ALTER TABLE users_v2 RENAME TO users")
                db.execSQL("ALTER TABLE timetables ADD COLUMN className TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE timetables ADD COLUMN teacher TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE announcements ADD COLUMN priority TEXT NOT NULL DEFAULT 'Normal'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN profilePicture TEXT")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE announcements ADD COLUMN attachmentUrl TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN attachmentName TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "int_app_database")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
                .also { INSTANCE = it }
        }
    }
}
