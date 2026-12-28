package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.analytics.AchievementBadgeManager
import com.example.data.local.VocabularyWord
import com.example.ui.screens.MilestoneBadgesCard
import com.example.ui.screens.VocabHandsFreeAudioDialog
import com.example.ui.screens.VocabQuizDialog
import com.example.ui.screens.VocabQuizMode
import com.example.ui.screens.VocabQuizQuestion
import com.example.ui.screens.VocabQuizSummary
import com.example.ui.screens.buildHandsFreeQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ListeningAudioAndBadgesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun achievementBadgeManager_computesZeroPartialAndMaxMilestones() {
        val zero = AchievementBadgeManager.computeBadges(
            totalXp = 0L,
            bestStreakDays = 0,
            masteredWords = 0
        )
        assertEquals(9, zero.totalCount)
        assertEquals(0, zero.unlockedCount)
        assertNotNull(zero.nextMilestone)

        val partial = AchievementBadgeManager.computeBadges(
            totalXp = 1200L,
            bestStreakDays = 8,
            masteredWords = 6
        )
        val unlockedIds = partial.badges.filter { it.isUnlocked }.map { it.id }.toSet()
        assertEquals(setOf("xp_300", "xp_1000", "streak_3", "streak_7", "mastery_5"), unlockedIds)
        assertEquals(5, partial.unlockedCount)
        assertNotNull(partial.nextMilestone)

        val maxed = AchievementBadgeManager.computeBadges(
            totalXp = 5000L,
            bestStreakDays = 40,
            masteredWords = 80
        )
        assertEquals(9, maxed.unlockedCount)
        assertNull(maxed.nextMilestone)
    }

    @Test
    fun milestoneBadgesCard_rendersUnlockedPillAndBadgeTiles() {
        val summary = AchievementBadgeManager.computeBadges(
            totalXp = 350L,
            bestStreakDays = 4,
            masteredWords = 2
        )

        composeRule.setContent {
            MaterialTheme {
                MilestoneBadgesCard(summary = summary)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("milestone_badges_card").assertIsDisplayed()
        composeRule.onNodeWithTag("milestone_badges_count_pill").assertIsDisplayed()
        composeRule.onNodeWithText("2 / 9 unlocked").assertIsDisplayed()
        composeRule.onNodeWithTag("milestone_badge_xp_300").assertIsDisplayed()
    }

    @Test
    fun vocabQuizDialog_listeningModeHidesWordUntilAnsweredAndAwardsListeningXp() {
        val word1 = VocabularyWord(
            id = 1,
            word = "ありがとうございます",
            phonetics = "a-ri-ga-tou go-za-i-ma-su",
            translation = "Thank you very much",
            language = "Japanese"
        )
        val word2 = VocabularyWord(
            id = 2,
            word = "すみません",
            phonetics = "su-mi-ma-sen",
            translation = "Excuse me",
            language = "Japanese"
        )
        val questions = listOf(
            VocabQuizQuestion(word1, "Thank you very much", listOf("Thank you very much", "Excuse me")),
            VocabQuizQuestion(word2, "Excuse me", listOf("Thank you very much", "Excuse me"))
        )
        val playedWords = mutableListOf<Pair<Int, Boolean>>()
        var completionSummary: VocabQuizSummary? = null

        composeRule.setContent {
            MaterialTheme {
                VocabQuizDialog(
                    questions = questions,
                    playbackSpeed = 1.0f,
                    onCycleSpeed = {},
                    onDismiss = {},
                    onPlayWord = { w, slow -> playedWords += w.id to slow },
                    onAnswerRecorded = { _, _ -> },
                    onQuizCompleted = { completionSummary = it },
                    mode = VocabQuizMode.LISTENING
                )
            }
        }

        composeRule.waitForIdle()
        // Auto-plays question 1 on launch
        assertEquals(listOf(1 to false), playedWords)
        // Word is hidden until answered
        composeRule.onNodeWithTag("vocab_quiz_word_text").assertDoesNotExist()

        // Tap hint button to reveal phonetics clue
        composeRule.onNodeWithTag("vocab_quiz_hint_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_listening_hint_text").assertIsDisplayed()

        // Tap slow replay button
        composeRule.onNodeWithTag("vocab_quiz_slow_btn").performScrollTo().performClick()
        assertTrue(playedWords.contains(1 to true))

        // Answer question 1 correctly -> word becomes visible
        composeRule.onNodeWithTag("vocab_quiz_option_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_quiz_word_text").assertIsDisplayed()

        // Next to question 2 and answer wrong
        composeRule.onNodeWithTag("vocab_quiz_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(playedWords.any { it.first == 2 })
        composeRule.onNodeWithTag("vocab_quiz_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("vocab_quiz_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("vocab_quiz_complete_view").assertExists()
        composeRule.onNodeWithTag("vocab_quiz_done_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 1 correct * 20 XP + 1 wrong * 5 XP = 25 XP
        assertEquals(
            VocabQuizSummary(
                totalQuestions = 2,
                correctCount = 1,
                earnedXp = 25,
                mode = VocabQuizMode.LISTENING
            ),
            completionSummary
        )
    }

    @Test
    fun buildHandsFreeQueue_prioritizesLowerMasteryWords() {
        val words = listOf(
            VocabularyWord(id = 1, word = "Mastered", phonetics = "mas-tered", translation = "Mastered", language = "French", masteryLevel = 5, pronunciationScore = 95),
            VocabularyWord(id = 2, word = "Weak", phonetics = "weak", translation = "Weak", language = "French", masteryLevel = 1, pronunciationScore = 45),
            VocabularyWord(id = 3, word = "   ", phonetics = "", translation = "Blank", language = "French", masteryLevel = 1, pronunciationScore = 10),
            VocabularyWord(id = 4, word = "Learning", phonetics = "learn-ing", translation = "Learning", language = "French", masteryLevel = 2, pronunciationScore = 70)
        )
        val queue = buildHandsFreeQueue(words, shuffle = false)
        assertEquals(listOf(2, 4, 1), queue.map { it.id })
    }

    @Test
    fun vocabHandsFreeAudioDialog_controlsAdvanceAndReportCompletion() {
        val words = listOf(
            VocabularyWord(id = 1, word = "こんにちは", phonetics = "konnichiwa", translation = "Hello", language = "Japanese", masteryLevel = 1),
            VocabularyWord(id = 2, word = "さようなら", phonetics = "sayounara", translation = "Goodbye", language = "Japanese", masteryLevel = 2)
        )
        var completedResult: Pair<Int, Int>? = null
        var dismissed = false
        var stoppedCount = 0

        composeRule.setContent {
            MaterialTheme {
                VocabHandsFreeAudioDialog(
                    initialWords = words,
                    playbackSpeed = 1.0f,
                    speakingEpoch = 0L,
                    onCycleSpeed = {},
                    onPlayWord = { _, _ -> },
                    onStopAudio = { stoppedCount++ },
                    onSessionCompleted = { listened, xp -> completedResult = listened to xp },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hands_free_audio_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Track 1 of 2").assertIsDisplayed()

        // Pause, then advance with Next button
        composeRule.onNodeWithTag("hands_free_play_pause_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hands_free_next_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Track 2 of 2").assertIsDisplayed()
        composeRule.onNodeWithTag("hands_free_done_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(dismissed)
        assertTrue(stoppedCount >= 1)
        assertEquals(1 to 5, completedResult)
    }
}
