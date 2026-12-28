package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyWordDao {

    @Query("SELECT * FROM vocabulary_words ORDER BY last_practiced_at DESC")
    fun observeAllWords(): Flow<List<VocabularyWord>>

    @Query("SELECT * FROM vocabulary_words WHERE LOWER(language) = LOWER(:language) ORDER BY last_practiced_at DESC")
    fun observeWordsByLanguage(language: String): Flow<List<VocabularyWord>>

    @Query(
        "SELECT * FROM vocabulary_words " +
            "WHERE mastery_level BETWEEN :minLevel AND :maxLevel " +
            "ORDER BY mastery_level ASC, last_practiced_at DESC"
    )
    fun observeWordsByMasteryRange(minLevel: Int, maxLevel: Int): Flow<List<VocabularyWord>>

    @Query(
        "SELECT * FROM vocabulary_words " +
            "WHERE LOWER(language) = LOWER(:language) AND mastery_level BETWEEN :minLevel AND :maxLevel " +
            "ORDER BY mastery_level ASC, last_practiced_at DESC"
    )
    fun observeWordsByLanguageAndMasteryRange(
        language: String,
        minLevel: Int,
        maxLevel: Int
    ): Flow<List<VocabularyWord>>

    @Query(
        "SELECT * FROM vocabulary_words " +
            "WHERE next_review_at <= :nowMs " +
            "ORDER BY next_review_at ASC, mastery_level ASC"
    )
    fun observeDueWords(nowMs: Long = System.currentTimeMillis()): Flow<List<VocabularyWord>>

    @Query("SELECT COUNT(*) FROM vocabulary_words WHERE next_review_at <= :nowMs")
    fun observeDueCount(nowMs: Long = System.currentTimeMillis()): Flow<Int>

    @Query("SELECT COUNT(*) FROM vocabulary_words WHERE next_review_at <= :nowMs")
    suspend fun countDueWords(nowMs: Long = System.currentTimeMillis()): Int

    @Query(
        "SELECT * FROM vocabulary_words " +
            "ORDER BY practice_count DESC, last_practiced_at DESC " +
            "LIMIT :limit"
    )
    fun observeMostPracticedWords(limit: Int = 20): Flow<List<VocabularyWord>>

    @Query(
        "SELECT * FROM vocabulary_words " +
            "ORDER BY practice_count ASC, mastery_level ASC, last_practiced_at ASC " +
            "LIMIT :limit"
    )
    fun observeLeastPracticedWords(limit: Int = 20): Flow<List<VocabularyWord>>

    @Query(
        "SELECT mastery_level, COUNT(*) AS word_count, COALESCE(SUM(practice_count), 0) AS total_practices " +
            "FROM vocabulary_words " +
            "GROUP BY mastery_level " +
            "ORDER BY mastery_level ASC"
    )
    fun observeMasteryDistribution(): Flow<List<MasteryDistributionRow>>

    @Query(
        "SELECT mastery_level, COUNT(*) AS word_count, COALESCE(SUM(practice_count), 0) AS total_practices " +
            "FROM vocabulary_words " +
            "WHERE LOWER(language) = LOWER(:language) " +
            "GROUP BY mastery_level " +
            "ORDER BY mastery_level ASC"
    )
    fun observeMasteryDistributionByLanguage(language: String): Flow<List<MasteryDistributionRow>>

    @Transaction
    @Query("SELECT * FROM vocabulary_words WHERE id = :wordId LIMIT 1")
    fun observeWordWithHistory(wordId: Int): Flow<VocabularyWordWithHistory?>

    @Transaction
    @Query("SELECT * FROM vocabulary_words ORDER BY last_practiced_at DESC")
    fun observeAllWordsWithHistory(): Flow<List<VocabularyWordWithHistory>>

    @Query("SELECT * FROM vocabulary_words WHERE id = :id LIMIT 1")
    suspend fun findById(id: Int): VocabularyWord?

    @Query("SELECT * FROM vocabulary_words WHERE word = :word AND LOWER(language) = LOWER(:language) LIMIT 1")
    suspend fun findByWordAndLanguage(word: String, language: String): VocabularyWord?

    @Query("SELECT * FROM vocabulary_words WHERE remote_id = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: String): VocabularyWord?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWordInternal(word: VocabularyWord): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPracticeLogInternal(log: VocabularyPracticeLog): Long

    @Update
    suspend fun updateWord(word: VocabularyWord)

    /**
     * Foreign-key-safe upsert: updates in place when `(word, language)` or `id` already exists
     * instead of SQLite `REPLACE`, preserving child rows in `vocabulary_practice_logs`.
     */
    @Transaction
    suspend fun insertOrUpdate(word: VocabularyWord): Long {
        val existing = findByWordAndLanguage(word.word, word.language)
            ?: if (word.id > 0) findById(word.id) else null
        return if (existing != null) {
            updateWord(
                word.copy(
                    id = existing.id,
                    createdAt = if (existing.createdAt > 0L) existing.createdAt else word.createdAt
                )
            )
            existing.id.toLong()
        } else {
            insertWordInternal(word)
        }
    }

    @Transaction
    suspend fun insertOrUpdateAll(words: List<VocabularyWord>) {
        for (word in words) {
            insertOrUpdate(word)
        }
    }

    @Query(
        "UPDATE vocabulary_words " +
            "SET mastery_level = :masteryLevel, " +
            "pronunciation_score = :pronunciationScore, " +
            "practice_count = practice_count + 1, " +
            "successful_practice_count = successful_practice_count + :successIncrement, " +
            "consecutive_correct_count = CASE WHEN :successIncrement > 0 THEN consecutive_correct_count + 1 ELSE 0 END, " +
            "average_pronunciation_score = CASE " +
            "  WHEN practice_count <= 0 THEN :attemptScore " +
            "  ELSE ((average_pronunciation_score * practice_count) + :attemptScore) / (practice_count + 1) " +
            "END, " +
            "last_practiced_at = :practicedAt, " +
            "next_review_at = :nextReviewAt, " +
            "interval_days = :intervalDays " +
            "WHERE id = :id"
    )
    suspend fun recordPracticeAttempt(
        id: Int,
        masteryLevel: Int,
        pronunciationScore: Int,
        practicedAt: Long = System.currentTimeMillis(),
        nextReviewAt: Long = practicedAt,
        intervalDays: Int = 1,
        successIncrement: Int = if (pronunciationScore >= 70) 1 else 0,
        attemptScore: Int = pronunciationScore
    )

    /**
     * Atomically updates mastery progress + practice frequency counters on `vocabulary_words`
     * and appends an immutable attempt record to `vocabulary_practice_logs`.
     */
    @Transaction
    suspend fun recordPracticeWithLog(
        id: Int,
        masteryLevel: Int,
        pronunciationScore: Int,
        remembered: Boolean,
        practiceMode: PracticeMode = PracticeMode.COACH,
        practicedAt: Long = System.currentTimeMillis(),
        nextReviewAt: Long = practicedAt,
        intervalDays: Int = 1,
        attemptScore: Int = pronunciationScore
    ): Long {
        val clampedMastery = masteryLevel.coerceIn(1, 5)
        val clampedScore = pronunciationScore.coerceIn(0, 100)
        val clampedAttemptScore = attemptScore.coerceIn(0, 100)
        recordPracticeAttempt(
            id = id,
            masteryLevel = clampedMastery,
            pronunciationScore = clampedScore,
            practicedAt = practicedAt,
            nextReviewAt = nextReviewAt,
            intervalDays = intervalDays,
            successIncrement = if (remembered) 1 else 0,
            attemptScore = clampedAttemptScore
        )
        return insertPracticeLogInternal(
            VocabularyPracticeLog(
                wordId = id,
                practicedAt = practicedAt,
                pronunciationScore = clampedAttemptScore,
                masteryLevelAfter = clampedMastery,
                remembered = remembered,
                practiceMode = practiceMode
            )
        )
    }

    @Delete
    suspend fun deleteWord(word: VocabularyWord)

    @Query("DELETE FROM vocabulary_words WHERE id = :id")
    suspend fun deleteWordById(id: Int)

    @Query("DELETE FROM vocabulary_words")
    suspend fun clearAll()
}
