package com.example.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.PracticeMode
import com.example.data.local.VocabularyPracticeLog
import com.example.data.local.VocabularyWord
import com.example.data.local.VocabularyWordWithHistory
import com.example.data.local.WordPracticeFrequency
import com.example.ui.screens.MasteryFilter
import com.example.ui.screens.MasteryStatus
import com.example.ui.screens.ReviewDeckSummary
import com.example.ui.screens.VocabMasteryContent
import com.example.ui.screens.buildDailyReviewQueue
import com.example.ui.screens.computeMasteryCounts
import com.example.ui.screens.filterVocabularyWords
import com.example.ui.screens.masteryStatusFor
import com.example.ui.screens.weakestWordForReview
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class VocabMasteryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleWords = listOf(
        VocabularyWord(
            id = 1,
            word = "おはようございます",
            translation = "Good morning",
            phonetics = "o-ha-you go-za-i-ma-su",
            masteryLevel = 5,
            language = "Japanese",
            pronunciationScore = 96,
            practiceCount = 7,
            successfulPracticeCount = 6,
            consecutiveCorrectCount = 3,
            averagePronunciationScore = 91,
            lastPracticedAt = 3000L,
            nextReviewAt = 1000L
        ),
        VocabularyWord(
            id = 2,
            word = "Sumimasen",
            translation = "Excuse me",
            phonetics = "su-mi-ma-sen",
            masteryLevel = 3,
            language = "Japanese",
            pronunciationScore = 79,
            practiceCount = 3,
            successfulPracticeCount = 2,
            averagePronunciationScore = 76,
            lastPracticedAt = 2000L,
            nextReviewAt = 500L
        ),
        VocabularyWord(
            id = 3,
            word = "Je voudrais un café",
            translation = "I would like a coffee",
            phonetics = "zhuh voo-dray uhn ka-fay",
            masteryLevel = 1,
            language = "French",
            pronunciationScore = 54,
            practiceCount = 1,
            successfulPracticeCount = 0,
            averagePronunciationScore = 54,
            lastPracticedAt = 1000L,
            nextReviewAt = 200L
        )
    )

    @Test
    fun `mastery helpers compute bucket counts and filter accurately`() {
        assertEquals(MasteryStatus.NEEDS_REVIEW, masteryStatusFor(1))
        assertEquals(MasteryStatus.NEEDS_REVIEW, masteryStatusFor(2))
        assertEquals(MasteryStatus.LEARNING, masteryStatusFor(3))
        assertEquals(MasteryStatus.MASTERED, masteryStatusFor(4))
        assertEquals(MasteryStatus.MASTERED, masteryStatusFor(5))

        val counts = computeMasteryCounts(sampleWords)
        assertEquals(3, counts.total)
        assertEquals(1, counts.needsReview)
        assertEquals(1, counts.learning)
        assertEquals(1, counts.mastered)

        val reviewOnly = filterVocabularyWords(sampleWords, "All", MasteryFilter.NEEDS_REVIEW)
        assertEquals(listOf("Je voudrais un café"), reviewOnly.map { it.word })

        val japaneseMastered = filterVocabularyWords(sampleWords, "Japanese", MasteryFilter.MASTERED)
        assertEquals(listOf("おはようございます"), japaneseMastered.map { it.word })

        assertEquals("Je voudrais un café", weakestWordForReview(sampleWords)?.word)

        // Daily review queue prioritizes earliest due words first
        val dueQueue = buildDailyReviewQueue(sampleWords, nowMs = 2000L)
        assertEquals(listOf(3, 2, 1), dueQueue.map { it.id })

        // When no words are due, falls back to lowest mastery refresher queue
        val futureWords = sampleWords.map { it.copy(nextReviewAt = 9_999_999L) }
        val refresherQueue = buildDailyReviewQueue(futureWords, nowMs = 2000L)
        assertEquals(listOf(3, 2, 1), refresherQueue.map { it.id })
    }

    @Test
    fun `vocab mastery screen displays status badges filters by level and launches weakest drill`() {
        var practicedWord: VocabularyWord? = null
        var reviewedWord: Pair<VocabularyWord, Boolean>? = null

        composeRule.setContent {
            MaterialTheme {
                VocabMasteryContent(
                    words = sampleWords,
                    onPlayWord = { _, _ -> },
                    onPracticeInCoach = { practicedWord = it },
                    onReviewMastery = { word, remembered -> reviewedWord = word to remembered },
                    onTrackFlashcardOpened = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_mastery_summary_card").assertIsDisplayed()
        composeRule.onNodeWithText("Vocabulary Mastery").assertIsDisplayed()
        composeRule.onNodeWithText("おはようございます").assertIsDisplayed()
        composeRule.onNodeWithTag("vocab_mastery_list").performScrollToNode(hasTestTag("vocab_card_3"))
        composeRule.onNodeWithText("Je voudrais un café").assertIsDisplayed()

        // Filter down to Mastered (Lv 4-5)
        composeRule.onNodeWithTag("mastery_filter_mastered").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("おはようございます").assertIsDisplayed()
        composeRule.onNodeWithText("Je voudrais un café").assertDoesNotExist()

        // Filter down to Learning (Lv 3)
        composeRule.onNodeWithTag("mastery_filter_learning").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sumimasen").assertIsDisplayed()
        composeRule.onNodeWithText("おはようございます").assertDoesNotExist()

        // Filter down to Needs Review (Lv 1-2)
        composeRule.onNodeWithTag("mastery_filter_needs_review").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Je voudrais un café").assertIsDisplayed()
        composeRule.onNodeWithText("おはようございます").assertDoesNotExist()

        // Open flashcard drill and click Got It to promote mastery
        composeRule.onNodeWithTag("vocab_drill_btn_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flashcard_got_it_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Je voudrais un café", reviewedWord?.first?.word)
        assertEquals(true, reviewedWord?.second)

        // Click Drill Weakest CTA on summary header
        composeRule.onNodeWithTag("vocab_drill_weakest_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Je voudrais un café", practicedWord?.word)
    }

    @Test
    fun `daily review deck steps through due queue and reports completion summary`() {
        val reviewedPairs = mutableListOf<Pair<Int, Boolean>>()
        var completedSummary: ReviewDeckSummary? = null
        val twoDueWords = sampleWords.take(2)

        composeRule.setContent {
            MaterialTheme {
                VocabMasteryContent(
                    words = twoDueWords,
                    onPlayWord = { _, _ -> },
                    onPracticeInCoach = {},
                    onReviewMastery = { word, remembered -> reviewedPairs += word.id to remembered },
                    onTrackFlashcardOpened = {},
                    onDailyReviewCompleted = { completedSummary = it }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_start_daily_review_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_review_deck_dialog").assertIsDisplayed()

        // Card 1: flip & mark Got It
        composeRule.onNodeWithTag("daily_review_flip_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_review_got_it_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Card 2: mark Needs Practice
        composeRule.onNodeWithTag("daily_review_repeat_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Completion state shows earned XP and invokes onDailyReviewCompleted when Done is clicked
        composeRule.onNodeWithTag("daily_review_complete_view").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_review_done_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(2, reviewedPairs.size)
        assertEquals(true, reviewedPairs[0].second)
        assertEquals(false, reviewedPairs[1].second)
        assertNotNull(completedSummary)
        assertEquals(2, completedSummary?.totalReviewed)
        assertEquals(1, completedSummary?.rememberedCount)
        assertEquals(1, completedSummary?.needsPracticeCount)
        assertEquals(20, completedSummary?.earnedXp)
    }

    @Test
    fun `word history sheet renders weekly frequency sparkline and attempt timeline`() {
        val word = sampleWords.first()
        val nowMs = System.currentTimeMillis()
        val history = VocabularyWordWithHistory(
            word = word,
            practiceLogs = listOf(
                VocabularyPracticeLog(
                    id = 10L,
                    wordId = word.id,
                    practicedAt = nowMs - 120_000L,
                    pronunciationScore = 88,
                    masteryLevelAfter = 4,
                    remembered = true,
                    practiceMode = PracticeMode.COACH
                ),
                VocabularyPracticeLog(
                    id = 11L,
                    wordId = word.id,
                    practicedAt = nowMs - 30_000L,
                    pronunciationScore = 96,
                    masteryLevelAfter = 5,
                    remembered = true,
                    practiceMode = PracticeMode.FLASHCARD
                )
            )
        )
        val weeklyMap = mapOf(
            word.id to WordPracticeFrequency(
                wordId = word.id,
                word = word.word,
                language = word.language,
                masteryLevel = word.masteryLevel,
                totalPracticeCount = word.practiceCount,
                recentPracticeCount = 4,
                averageRecentScore = 92.0,
                lastPracticedAt = nowMs
            )
        )

        composeRule.setContent {
            MaterialTheme {
                VocabMasteryContent(
                    words = listOf(word),
                    weeklyPracticeByWordId = weeklyMap,
                    observeWordHistory = { flowOf(history) },
                    onPlayWord = { _, _ -> },
                    onPracticeInCoach = {},
                    onReviewMastery = { _, _ -> },
                    onTrackFlashcardOpened = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_mastery_list").performScrollToNode(hasTestTag("vocab_card_${word.id}"))
        composeRule.onNodeWithText("4/7d").assertIsDisplayed()
        composeRule.onNodeWithTag("vocab_history_btn_${word.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("word_history_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("word_history_sparkline").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("word_history_attempts_list").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("96%").performScrollTo().assertIsDisplayed()
    }
}
