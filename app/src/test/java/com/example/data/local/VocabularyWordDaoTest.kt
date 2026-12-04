package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.VocabularyProgressRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VocabularyWordDaoTest {

    private lateinit var context: Context
    private lateinit var database: SenseiLocalDatabase
    private lateinit var vocabDao: VocabularyWordDao
    private lateinit var practiceLogDao: VocabularyPracticeLogDao
    private lateinit var eventDao: AppEventDao
    private lateinit var repository: VocabularyProgressRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SenseiLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        vocabDao = database.vocabularyWordDao()
        practiceLogDao = database.vocabularyPracticeLogDao()
        eventDao = database.appEventDao()
        repository = VocabularyProgressRepository(vocabDao, practiceLogDao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndObserveVocabularyWord_tracksProgressCorrectly() = runBlocking {
        val entry = VocabularyWord(
            word = "ありがとうございます",
            translation = "Thank you very much",
            phonetics = "Arigatou gozaimasu",
            masteryLevel = 3,
            language = "Japanese",
            pronunciationScore = 91
        )
        val rowId = vocabDao.insertOrUpdate(entry)
        assertTrue(rowId > 0)

        val words = vocabDao.observeAllWords().first()
        assertEquals(1, words.size)
        val saved = words.first()
        assertEquals("ありがとうございます", saved.word)
        assertEquals("Thank you very much", saved.translation)
        assertEquals("Arigatou gozaimasu", saved.phonetics)
        assertEquals(3, saved.masteryLevel)
        assertEquals(MasteryLevel.LEARNING, saved.masteryStage)

        vocabDao.recordPracticeAttempt(
            id = saved.id,
            masteryLevel = 5,
            pronunciationScore = 98
        )
        val updated = vocabDao.findByWordAndLanguage("ありがとうございます", "Japanese")
        assertNotNull(updated)
        assertEquals(5, updated?.masteryLevel)
        assertEquals(MasteryLevel.MASTERED, updated?.masteryStage)
        assertEquals(98, updated?.pronunciationScore)
        assertEquals(2, updated?.practiceCount)
        assertEquals(1, updated?.consecutiveCorrectCount)
    }

    @Test
    fun recordPracticeWithLog_tracksMasteryFrequencyAndHistoryAtomically() = runBlocking {
        val now = 1_800_000_000_000L
        val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)
        val twoDaysAgo = now - TimeUnit.DAYS.toMillis(2)
        val oneDayAgo = now - TimeUnit.DAYS.toMillis(1)

        val firstSaved = repository.recordWordPractice(
            word = "おはようございます",
            translation = "Good morning",
            phonetics = "Ohayou gozaimasu",
            language = "Japanese",
            pronunciationScore = 65,
            practiceMode = PracticeMode.COACH,
            nowMs = tenDaysAgo
        )
        assertEquals(1, firstSaved.practiceCount)
        assertEquals(0, firstSaved.successfulPracticeCount)
        assertEquals(0, firstSaved.consecutiveCorrectCount)

        val secondSaved = repository.recordWordPractice(
            word = "おはようございます",
            translation = "Good morning",
            phonetics = "Ohayou gozaimasu",
            language = "Japanese",
            pronunciationScore = 88,
            practiceMode = PracticeMode.COACH,
            nowMs = twoDaysAgo
        )
        assertEquals(2, secondSaved.practiceCount)
        assertEquals(1, secondSaved.successfulPracticeCount)
        assertEquals(1, secondSaved.consecutiveCorrectCount)
        assertTrue(secondSaved.masteryLevel >= 4)

        repository.recordFlashcardReview(
            word = secondSaved,
            remembered = true,
            nowMs = oneDayAgo
        )

        val withHistory = repository.observeWordWithHistory(firstSaved.id).first()
        assertNotNull(withHistory)
        assertEquals(3, withHistory!!.word.practiceCount)
        assertEquals(2, withHistory.word.successfulPracticeCount)
        assertEquals(2, withHistory.word.consecutiveCorrectCount)
        assertEquals(5, withHistory.word.masteryLevel)
        assertEquals(3, withHistory.practiceLogs.size)
        assertEquals(PracticeMode.FLASHCARD, withHistory.practiceLogs.maxBy { it.practicedAt }.practiceMode)

        // Rolling 7-day frequency excludes the attempt from 10 days ago
        val weeklyFrequency = repository.observePracticeFrequency(windowDays = 7, language = "Japanese", nowMs = now).first()
        assertEquals(1, weeklyFrequency.size)
        assertEquals(3, weeklyFrequency.first().totalPracticeCount)
        assertEquals(2, weeklyFrequency.first().recentPracticeCount)
    }

    @Test
    fun upsertPreservesPracticeLogs_andDeleteCascadesLogs() = runBlocking {
        val now = 1_800_000_000_000L
        val word = repository.recordWordPractice(
            word = "Bonjour",
            translation = "Hello",
            phonetics = "bohn-zhoor",
            language = "French",
            pronunciationScore = 92,
            nowMs = now
        )
        assertEquals(1, practiceLogDao.observeLogsForWord(word.id).first().size)

        // Updating via insertOrUpdate must NOT delete child practice logs via SQLite REPLACE cascade
        vocabDao.insertOrUpdate(word.copy(translation = "Hello / Good day"))
        val logsAfterUpsert = practiceLogDao.observeLogsForWord(word.id).first()
        assertEquals(1, logsAfterUpsert.size)
        assertEquals("Hello / Good day", vocabDao.findById(word.id)?.translation)

        // Explicit delete MUST cascade to child practice logs
        vocabDao.deleteWordById(word.id)
        assertTrue(practiceLogDao.observeLogsForWord(word.id).first().isEmpty())
    }

    @Test
    fun masteryDistributionAndPracticeRankingQueries_returnAccurateOrder() = runBlocking {
        val now = 1_800_000_000_000L
        vocabDao.insertOrUpdateAll(
            listOf(
                VocabularyWord(
                    word = "Merci",
                    translation = "Thanks",
                    phonetics = "mehr-see",
                    language = "French",
                    masteryLevel = 5,
                    pronunciationScore = 96,
                    practiceCount = 12,
                    lastPracticedAt = now
                ),
                VocabularyWord(
                    word = "S'il vous plaît",
                    translation = "Please",
                    phonetics = "seel voo pleh",
                    language = "French",
                    masteryLevel = 2,
                    pronunciationScore = 64,
                    practiceCount = 2,
                    lastPracticedAt = now - 1000
                ),
                VocabularyWord(
                    word = "Au revoir",
                    translation = "Goodbye",
                    phonetics = "oh ruh-vwahr",
                    language = "French",
                    masteryLevel = 5,
                    pronunciationScore = 95,
                    practiceCount = 8,
                    lastPracticedAt = now - 2000
                )
            )
        )

        val mostPracticed = repository.observeMostPracticedWords(limit = 2).first()
        assertEquals(listOf("Merci", "Au revoir"), mostPracticed.map { it.word })

        val leastPracticed = repository.observeLeastPracticedWords(limit = 2).first()
        assertEquals("S'il vous plaît", leastPracticed.first().word)

        val distribution = repository.observeMasteryDistribution("French").first()
        val level2 = distribution.first { it.masteryLevel == 2 }
        val level5 = distribution.first { it.masteryLevel == 5 }
        assertEquals(1, level2.wordCount)
        assertEquals(2, level2.totalPractices)
        assertEquals(2, level5.wordCount)
        assertEquals(20, level5.totalPractices)
    }

    @Test
    fun migration4To5_preservesExistingVocabularyAndEnablesPracticeLogs() = runBlocking {
        val dbName = "test_migration_4_5.db"
        context.deleteDatabase(dbName)

        // Create a schema v4 database directly using SupportSQLiteOpenHelper
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `vocabulary_words` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`word` TEXT NOT NULL, " +
                                "`translation` TEXT NOT NULL, " +
                                "`phonetics` TEXT NOT NULL, " +
                                "`mastery_level` INTEGER NOT NULL, " +
                                "`language` TEXT NOT NULL, " +
                                "`pronunciation_score` INTEGER NOT NULL, " +
                                "`practice_count` INTEGER NOT NULL, " +
                                "`remote_id` TEXT NOT NULL, " +
                                "`last_practiced_at` INTEGER NOT NULL, " +
                                "`next_review_at` INTEGER NOT NULL, " +
                                "`interval_days` INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vocabulary_words_word_language` ON `vocabulary_words` (`word`, `language`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_words_remote_id` ON `vocabulary_words` (`remote_id`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `app_events` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`event_name` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                                "`metadata_json` TEXT NOT NULL, `session_id` TEXT NOT NULL, " +
                                "`timestamp_ms` INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_app_events_event_name` ON `app_events` (`event_name`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_app_events_timestamp_ms` ON `app_events` (`timestamp_ms`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `cached_evaluations` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`cache_key` TEXT NOT NULL, `language` TEXT NOT NULL, " +
                                "`target_phrase` TEXT NOT NULL, `spoken_transcript` TEXT NOT NULL, " +
                                "`score` INTEGER NOT NULL, `phonetic_accuracy` INTEGER NOT NULL, " +
                                "`intonation_pitch` INTEGER NOT NULL, `fluency` INTEGER NOT NULL, " +
                                "`phonetic_breakdown` TEXT NOT NULL, `mispronounced_json` TEXT NOT NULL, " +
                                "`coaching_tip` TEXT NOT NULL, `native_phrasings_json` TEXT NOT NULL, " +
                                "`encouragement` TEXT NOT NULL, `pitch_contour_type` TEXT NOT NULL, " +
                                "`target_pitch_json` TEXT NOT NULL, `learner_pitch_json` TEXT NOT NULL, " +
                                "`pitch_guidance` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_cached_evaluations_cache_key` ON `cached_evaluations` (`cache_key`)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_phrases` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`language` TEXT NOT NULL, `target_text` TEXT NOT NULL, " +
                                "`phonetic` TEXT NOT NULL, `translation` TEXT NOT NULL, " +
                                "`accent_focus` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_scenarios` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`title` TEXT NOT NULL, `language` TEXT NOT NULL, " +
                                "`sensei_role` TEXT NOT NULL, `user_role` TEXT NOT NULL, " +
                                "`opening_line` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO `vocabulary_words` " +
                                "(`word`, `translation`, `phonetics`, `mastery_level`, `language`, `pronunciation_score`, `practice_count`, `remote_id`, `last_practiced_at`, `next_review_at`, `interval_days`) " +
                                "VALUES ('すみません', 'Excuse me', 'Sumimasen', 4, 'Japanese', 90, 5, 'rem_1', 1700000000000, 1700086400000, 3)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, SenseiLocalDatabase::class.java, dbName)
            .addMigrations(SenseiLocalDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedWord = migratedDb.vocabularyWordDao().findByWordAndLanguage("すみません", "Japanese")
            assertNotNull(migratedWord)
            assertEquals(4, migratedWord!!.masteryLevel)
            assertEquals(5, migratedWord.practiceCount)
            assertEquals(90, migratedWord.averagePronunciationScore)
            assertEquals(5, migratedWord.successfulPracticeCount)
            assertEquals(1_700_000_000_000L, migratedWord.createdAt)

            migratedDb.vocabularyWordDao().recordPracticeWithLog(
                id = migratedWord.id,
                masteryLevel = 5,
                pronunciationScore = 96,
                remembered = true,
                practiceMode = PracticeMode.COACH,
                practicedAt = 1_700_100_000_000L
            )
            val logs = migratedDb.vocabularyPracticeLogDao().observeLogsForWord(migratedWord.id).first()
            assertEquals(1, logs.size)
            assertEquals(5, logs.first().masteryLevelAfter)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun insertAndObserveAppEvents_persistsTelemetry() = runBlocking {
        eventDao.insertEvent(
            AppEventLog(
                eventName = "pronunciation_practiced",
                category = "coach",
                metadataJson = """{"score":94}""",
                sessionId = "sess_test_1"
            )
        )
        val count = eventDao.observeTotalEventCount().first()
        val recent = eventDao.observeRecentEvents(10).first()

        assertEquals(1, count)
        assertEquals("pronunciation_practiced", recent.first().eventName)
        assertEquals("coach", recent.first().category)
    }
}
