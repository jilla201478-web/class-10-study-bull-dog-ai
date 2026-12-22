package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        StudyNoteEntity::class,
        QuizAttemptEntity::class,
        FlashcardDeckEntity::class,
        FlashcardEntity::class,
        AnswerEvaluationEntity::class,
        SamplePaperEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BulldogDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: BulldogDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sample_papers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `cbseClass` INTEGER NOT NULL,
                        `streamId` TEXT NOT NULL,
                        `scopeTopic` TEXT NOT NULL,
                        `totalMarks` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `sectionsJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BulldogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BulldogDatabase::class.java,
                    "bulldog_ai_study.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
