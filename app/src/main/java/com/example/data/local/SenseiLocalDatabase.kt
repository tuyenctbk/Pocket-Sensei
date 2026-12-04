package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VocabularyWord::class,
        VocabularyPracticeLog::class,
        AppEventLog::class,
        CachedEvaluationEntity::class,
        CustomPhraseEntity::class,
        CustomScenarioEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(SenseiTypeConverters::class)
abstract class SenseiLocalDatabase : RoomDatabase() {

    abstract fun vocabularyWordDao(): VocabularyWordDao
    abstract fun vocabularyPracticeLogDao(): VocabularyPracticeLogDao
    abstract fun appEventDao(): AppEventDao
    abstract fun cachedEvaluationDao(): CachedEvaluationDao
    abstract fun customPhraseDao(): CustomPhraseDao
    abstract fun customScenarioDao(): CustomScenarioDao

    companion object {
        @Volatile
        private var INSTANCE: SenseiLocalDatabase? = null

        /**
         * Preserves existing vocabulary rows when upgrading from schema v4 to v5:
         * adds mastery/frequency tracking columns & indices to `vocabulary_words`
         * and creates the relational `vocabulary_practice_logs` history table.
         */
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE vocabulary_words ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE vocabulary_words ADD COLUMN successful_practice_count INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE vocabulary_words ADD COLUMN consecutive_correct_count INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE vocabulary_words ADD COLUMN average_pronunciation_score INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE vocabulary_words " +
                        "SET created_at = last_practiced_at, " +
                        "average_pronunciation_score = pronunciation_score, " +
                        "successful_practice_count = CASE " +
                        "  WHEN pronunciation_score >= 70 OR mastery_level >= 3 THEN practice_count " +
                        "  ELSE 0 " +
                        "END"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_words_language_mastery_level " +
                        "ON vocabulary_words (language, mastery_level)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_words_practice_count " +
                        "ON vocabulary_words (practice_count)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_words_next_review_at " +
                        "ON vocabulary_words (next_review_at)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS vocabulary_practice_logs (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "word_id INTEGER NOT NULL, " +
                        "practiced_at INTEGER NOT NULL, " +
                        "pronunciation_score INTEGER NOT NULL, " +
                        "mastery_level_after INTEGER NOT NULL, " +
                        "remembered INTEGER NOT NULL, " +
                        "practice_mode TEXT NOT NULL, " +
                        "FOREIGN KEY(word_id) REFERENCES vocabulary_words(id) ON UPDATE NO ACTION ON DELETE CASCADE" +
                        ")"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_practice_logs_word_id " +
                        "ON vocabulary_practice_logs (word_id)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_practice_logs_practiced_at " +
                        "ON vocabulary_practice_logs (practiced_at)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_vocabulary_practice_logs_word_id_practiced_at " +
                        "ON vocabulary_practice_logs (word_id, practiced_at)"
                )
            }
        }

        fun getInstance(context: Context): SenseiLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SenseiLocalDatabase::class.java,
                    "pocket_sensei_local.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
