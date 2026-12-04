package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyPracticeLogDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(log: VocabularyPracticeLog): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLogs(logs: List<VocabularyPracticeLog>)

    @Query("SELECT * FROM vocabulary_practice_logs WHERE word_id = :wordId ORDER BY practiced_at DESC")
    fun observeLogsForWord(wordId: Int): Flow<List<VocabularyPracticeLog>>

    @Query("SELECT * FROM vocabulary_practice_logs ORDER BY practiced_at DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 50): Flow<List<VocabularyPracticeLog>>

    @Query("SELECT COUNT(*) FROM vocabulary_practice_logs WHERE word_id = :wordId AND practiced_at >= :sinceMs")
    fun observePracticeCountForWordSince(wordId: Int, sinceMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM vocabulary_practice_logs WHERE word_id = :wordId AND practiced_at >= :sinceMs")
    suspend fun getPracticeCountForWordSince(wordId: Int, sinceMs: Long): Int

    @Query(
        "SELECT " +
            "w.id AS word_id, " +
            "w.word AS word, " +
            "w.language AS language, " +
            "w.mastery_level AS mastery_level, " +
            "w.practice_count AS total_practice_count, " +
            "COUNT(l.id) AS recent_practice_count, " +
            "COALESCE(AVG(l.pronunciation_score), w.average_pronunciation_score) AS average_recent_score, " +
            "w.last_practiced_at AS last_practiced_at " +
            "FROM vocabulary_words w " +
            "LEFT JOIN vocabulary_practice_logs l " +
            "  ON l.word_id = w.id AND l.practiced_at >= :sinceMs " +
            "WHERE (:language IS NULL OR LOWER(w.language) = LOWER(:language)) " +
            "GROUP BY w.id " +
            "ORDER BY recent_practice_count DESC, w.practice_count DESC, w.last_practiced_at DESC"
    )
    fun observePracticeFrequencySince(
        sinceMs: Long,
        language: String? = null
    ): Flow<List<WordPracticeFrequency>>

    @Query("DELETE FROM vocabulary_practice_logs WHERE practiced_at < :cutoffMs")
    suspend fun deleteLogsOlderThan(cutoffMs: Long)

    @Query("DELETE FROM vocabulary_practice_logs WHERE word_id = :wordId")
    suspend fun deleteLogsForWord(wordId: Int)
}
