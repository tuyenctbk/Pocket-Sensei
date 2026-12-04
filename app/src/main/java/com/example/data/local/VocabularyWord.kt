package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

/**
 * Semantic mastery tiers aligned with the 1..5 scale persisted in Room and Firestore.
 */
enum class MasteryLevel(val level: Int) {
    NOVICE(1),
    FAMILIAR(2),
    LEARNING(3),
    PROFICIENT(4),
    MASTERED(5);

    companion object {
        fun fromLevel(level: Int): MasteryLevel {
            val clamped = level.coerceIn(1, 5)
            return entries.first { it.level == clamped }
        }
    }
}

/**
 * Identifies which learning activity generated a practice attempt for a word.
 */
enum class PracticeMode {
    COACH,
    FLASHCARD,
    ROLEPLAY,
    BLITZ,
    SCORE_UPDATE
}

class SenseiTypeConverters {
    @TypeConverter
    fun fromPracticeMode(mode: PracticeMode): String = mode.name

    @TypeConverter
    fun toPracticeMode(raw: String?): PracticeMode {
        if (raw.isNullOrBlank()) return PracticeMode.COACH
        return PracticeMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: PracticeMode.COACH
    }

    @TypeConverter
    fun fromMasteryLevel(level: MasteryLevel): Int = level.level

    @TypeConverter
    fun toMasteryLevel(raw: Int): MasteryLevel = MasteryLevel.fromLevel(raw)
}

@Entity(
    tableName = "vocabulary_words",
    indices = [
        Index(value = ["word", "language"], unique = true),
        Index(value = ["remote_id"]),
        Index(value = ["language", "mastery_level"]),
        Index(value = ["practice_count"]),
        Index(value = ["next_review_at"])
    ]
)
data class VocabularyWord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val translation: String,
    val phonetics: String,
    @ColumnInfo(name = "mastery_level") val masteryLevel: Int = 1,
    val language: String = "Japanese",
    @ColumnInfo(name = "pronunciation_score") val pronunciationScore: Int = 0,
    @ColumnInfo(name = "practice_count") val practiceCount: Int = 1,
    @ColumnInfo(name = "remote_id") val remoteId: String = "",
    @ColumnInfo(name = "last_practiced_at") val lastPracticedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "next_review_at") val nextReviewAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "interval_days") val intervalDays: Int = 1,
    @ColumnInfo(name = "created_at", defaultValue = "0") val createdAt: Long = lastPracticedAt,
    @ColumnInfo(name = "successful_practice_count", defaultValue = "0") val successfulPracticeCount: Int = 0,
    @ColumnInfo(name = "consecutive_correct_count", defaultValue = "0") val consecutiveCorrectCount: Int = 0,
    @ColumnInfo(name = "average_pronunciation_score", defaultValue = "0") val averagePronunciationScore: Int = pronunciationScore
) {
    val masteryStage: MasteryLevel
        get() = MasteryLevel.fromLevel(masteryLevel)

    val successRatePercent: Int
        get() = if (practiceCount <= 0) 0 else ((successfulPracticeCount * 100) / practiceCount).coerceIn(0, 100)
}
