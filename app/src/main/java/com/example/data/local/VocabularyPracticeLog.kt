package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Per-attempt practice log linked to a specific [VocabularyWord].
 * Enables accurate tracking of practice frequency over time windows (e.g. 7-day / 30-day),
 * mastery level progression, and per-mode recall accuracy.
 */
@Entity(
    tableName = "vocabulary_practice_logs",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyWord::class,
            parentColumns = ["id"],
            childColumns = ["word_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["word_id"]),
        Index(value = ["practiced_at"]),
        Index(value = ["word_id", "practiced_at"])
    ]
)
data class VocabularyPracticeLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "word_id") val wordId: Int,
    @ColumnInfo(name = "practiced_at") val practicedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "pronunciation_score") val pronunciationScore: Int,
    @ColumnInfo(name = "mastery_level_after") val masteryLevelAfter: Int,
    @ColumnInfo(name = "remembered") val remembered: Boolean = true,
    @ColumnInfo(name = "practice_mode") val practiceMode: PracticeMode = PracticeMode.COACH
)

/**
 * One-to-many Room relation pairing a [VocabularyWord] with its timestamped practice history.
 */
data class VocabularyWordWithHistory(
    @Embedded val word: VocabularyWord,
    @Relation(
        parentColumn = "id",
        entityColumn = "word_id"
    )
    val practiceLogs: List<VocabularyPracticeLog>
)

/**
 * Aggregated frequency & score projection for specific words within a time window.
 */
data class WordPracticeFrequency(
    @ColumnInfo(name = "word_id") val wordId: Int,
    @ColumnInfo(name = "word") val word: String,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "mastery_level") val masteryLevel: Int,
    @ColumnInfo(name = "total_practice_count") val totalPracticeCount: Int,
    @ColumnInfo(name = "recent_practice_count") val recentPracticeCount: Int,
    @ColumnInfo(name = "average_recent_score") val averageRecentScore: Double,
    @ColumnInfo(name = "last_practiced_at") val lastPracticedAt: Long
)

/**
 * Aggregated breakdown of vocabulary count and cumulative practices per mastery level (1..5).
 */
data class MasteryDistributionRow(
    @ColumnInfo(name = "mastery_level") val masteryLevel: Int,
    @ColumnInfo(name = "word_count") val wordCount: Int,
    @ColumnInfo(name = "total_practices") val totalPractices: Int
)
