package com.example.data.repository

import com.example.data.local.MasteryDistributionRow
import com.example.data.local.PracticeMode
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyPracticeLog
import com.example.data.local.VocabularyPracticeLogDao
import com.example.data.local.VocabularyWord
import com.example.data.local.VocabularyWordDao
import com.example.data.local.VocabularyWordWithHistory
import com.example.data.local.WordPracticeFrequency
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

/**
 * Local Room repository abstracting vocabulary mastery progression,
 * spaced-repetition scheduling, and per-word practice frequency analytics.
 */
class VocabularyProgressRepository(
    private val wordDao: VocabularyWordDao,
    private val practiceLogDao: VocabularyPracticeLogDao
) {

    fun observeAllWords(): Flow<List<VocabularyWord>> = wordDao.observeAllWords()

    fun observeWordsByLanguage(language: String): Flow<List<VocabularyWord>> =
        wordDao.observeWordsByLanguage(language)

    fun observeWordsByMasteryRange(
        minLevel: Int,
        maxLevel: Int,
        language: String? = null
    ): Flow<List<VocabularyWord>> {
        val safeMin = minLevel.coerceIn(1, 5)
        val safeMax = maxLevel.coerceIn(safeMin, 5)
        return if (language.isNullOrBlank() || language.equals("All", ignoreCase = true)) {
            wordDao.observeWordsByMasteryRange(safeMin, safeMax)
        } else {
            wordDao.observeWordsByLanguageAndMasteryRange(language, safeMin, safeMax)
        }
    }

    fun observeDueWords(nowMs: Long = System.currentTimeMillis()): Flow<List<VocabularyWord>> =
        wordDao.observeDueWords(nowMs)

    fun observeDueCount(nowMs: Long = System.currentTimeMillis()): Flow<Int> =
        wordDao.observeDueCount(nowMs)

    fun observeMostPracticedWords(limit: Int = 20): Flow<List<VocabularyWord>> =
        wordDao.observeMostPracticedWords(limit)

    fun observeLeastPracticedWords(limit: Int = 20): Flow<List<VocabularyWord>> =
        wordDao.observeLeastPracticedWords(limit)

    fun observeMasteryDistribution(language: String? = null): Flow<List<MasteryDistributionRow>> {
        return if (language.isNullOrBlank() || language.equals("All", ignoreCase = true)) {
            wordDao.observeMasteryDistribution()
        } else {
            wordDao.observeMasteryDistributionByLanguage(language)
        }
    }

    fun observeWordWithHistory(wordId: Int): Flow<VocabularyWordWithHistory?> =
        wordDao.observeWordWithHistory(wordId)

    fun observeAllWordsWithHistory(): Flow<List<VocabularyWordWithHistory>> =
        wordDao.observeAllWordsWithHistory()

    fun observeLogsForWord(wordId: Int): Flow<List<VocabularyPracticeLog>> =
        practiceLogDao.observeLogsForWord(wordId)

    fun observePracticeFrequency(
        windowDays: Int = 7,
        language: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Flow<List<WordPracticeFrequency>> {
        val sinceMs = (nowMs - TimeUnit.DAYS.toMillis(windowDays.coerceAtLeast(1).toLong()))
            .coerceAtLeast(0L)
        val normalizedLanguage = language?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
        return practiceLogDao.observePracticeFrequencySince(sinceMs = sinceMs, language = normalizedLanguage)
    }

    /**
     * Records a practice attempt for a specific word, creating the word entry if needed,
     * recalculating mastery + spaced repetition interval, and logging the timestamped attempt.
     */
    suspend fun recordWordPractice(
        word: String,
        translation: String,
        phonetics: String,
        language: String,
        pronunciationScore: Int,
        practiceMode: PracticeMode = PracticeMode.COACH,
        nowMs: Long = System.currentTimeMillis()
    ): VocabularyWord {
        val clampedScore = pronunciationScore.coerceIn(0, 100)
        val remembered = clampedScore >= 70
        val scoreMastery = SenseiRepository.masteryLevelForScore(clampedScore)
        val existing = wordDao.findByWordAndLanguage(word, language)

        return if (existing != null) {
            val effectiveMastery = maxOf(existing.masteryLevel, scoreMastery).coerceIn(1, 5)
            val bestScore = maxOf(existing.pronunciationScore, clampedScore)
            val schedule = SpacedRepetitionScheduler.computeScheduleForScore(
                currentMastery = effectiveMastery,
                currentIntervalDays = existing.intervalDays,
                pronunciationScore = clampedScore,
                nowMs = nowMs
            )
            if ((translation.isNotBlank() && existing.translation.isBlank()) ||
                (phonetics.isNotBlank() && existing.phonetics.isBlank())
            ) {
                wordDao.updateWord(
                    existing.copy(
                        translation = existing.translation.ifBlank { translation },
                        phonetics = existing.phonetics.ifBlank { phonetics }
                    )
                )
            }
            wordDao.recordPracticeWithLog(
                id = existing.id,
                masteryLevel = maxOf(effectiveMastery, schedule.nextMasteryLevel).coerceIn(1, 5),
                pronunciationScore = bestScore,
                remembered = remembered,
                practiceMode = practiceMode,
                practicedAt = nowMs,
                nextReviewAt = schedule.nextReviewAtMs,
                intervalDays = schedule.nextIntervalDays,
                attemptScore = clampedScore
            )
            wordDao.findById(existing.id) ?: existing
        } else {
            val schedule = SpacedRepetitionScheduler.computeScheduleForScore(
                currentMastery = scoreMastery,
                currentIntervalDays = 1,
                pronunciationScore = clampedScore,
                nowMs = nowMs
            )
            val initialMastery = maxOf(scoreMastery, schedule.nextMasteryLevel).coerceIn(1, 5)
            val insertedId = wordDao.insertOrUpdate(
                VocabularyWord(
                    word = word,
                    translation = translation,
                    phonetics = phonetics,
                    masteryLevel = initialMastery,
                    language = language,
                    pronunciationScore = clampedScore,
                    practiceCount = 1,
                    lastPracticedAt = nowMs,
                    nextReviewAt = schedule.nextReviewAtMs,
                    intervalDays = schedule.nextIntervalDays,
                    createdAt = nowMs,
                    successfulPracticeCount = if (remembered) 1 else 0,
                    consecutiveCorrectCount = if (remembered) 1 else 0,
                    averagePronunciationScore = clampedScore
                )
            ).toInt()
            practiceLogDao.insertLog(
                VocabularyPracticeLog(
                    wordId = insertedId,
                    practicedAt = nowMs,
                    pronunciationScore = clampedScore,
                    masteryLevelAfter = initialMastery,
                    remembered = remembered,
                    practiceMode = practiceMode
                )
            )
            wordDao.findById(insertedId) ?: VocabularyWord(
                id = insertedId,
                word = word,
                translation = translation,
                phonetics = phonetics,
                masteryLevel = initialMastery,
                language = language,
                pronunciationScore = clampedScore
            )
        }
    }

    suspend fun recordFlashcardReview(
        word: VocabularyWord,
        remembered: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val schedule = SpacedRepetitionScheduler.computeNextSchedule(
            currentMastery = word.masteryLevel,
            currentIntervalDays = word.intervalDays,
            remembered = remembered,
            nowMs = nowMs
        )
        val nextLevel = schedule.nextMasteryLevel
        val adjustedScore = if (remembered) {
            maxOf(word.pronunciationScore, nextLevel * 19).coerceIn(0, 100)
        } else {
            minOf(word.pronunciationScore, 65).coerceIn(0, 100)
        }
        wordDao.recordPracticeWithLog(
            id = word.id,
            masteryLevel = nextLevel,
            pronunciationScore = adjustedScore,
            remembered = remembered,
            practiceMode = PracticeMode.FLASHCARD,
            practicedAt = nowMs,
            nextReviewAt = schedule.nextReviewAtMs,
            intervalDays = schedule.nextIntervalDays
        )
    }

    suspend fun deleteWordById(id: Int) = wordDao.deleteWordById(id)
}
