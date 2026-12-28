package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.MasteryDistributionRow
import com.example.data.local.WordPracticeFrequency
import com.example.ui.screens.DialogBubble
import com.example.ui.screens.ProfileMasteryAnalyticsCard
import com.example.ui.screens.SenseiBottomNavigation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoleplayAndProfileIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dialogBubble_senseiMessage_supportsSaveToVocabAndPracticeInCoach() {
        val senseiMessage = DialogMessage(
            id = "msg_sensei_1",
            speaker = "Barista",
            text = "いらっしゃいませ",
            phonetic = "Irasshaimase",
            translation = "Welcome!",
            isUser = false
        )
        var savedCount = 0
        var savedTranslation = ""
        var practicedTranslation = ""
        var isSaved by mutableStateOf(false)

        composeRule.setContent {
            MaterialTheme {
                DialogBubble(
                    message = senseiMessage,
                    isSavedInVocab = isSaved,
                    onPlayAudio = {},
                    onSaveToVocab = { translation ->
                        savedCount += 1
                        savedTranslation = translation
                        isSaved = true
                    },
                    onPracticeInCoach = { translation ->
                        practicedTranslation = translation
                    }
                )
            }
        }

        composeRule.onNodeWithTag("roleplay_save_vocab_msg_sensei_1")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(1, savedCount)
        assertEquals("Welcome!", savedTranslation)
        composeRule.onNodeWithText("Saved").assertIsDisplayed()

        // Clicking again while already saved must not trigger duplicate saves
        composeRule.onNodeWithTag("roleplay_save_vocab_msg_sensei_1").performClick()
        composeRule.waitForIdle()
        assertEquals(1, savedCount)

        composeRule.onNodeWithTag("roleplay_practice_coach_msg_sensei_1")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("Welcome!", practicedTranslation)
    }

    @Test
    fun dialogBubble_userMessage_hidesVocabAndCoachButtons() {
        val userMessage = DialogMessage(
            id = "msg_user_1",
            speaker = "You",
            text = "Kore o kudasai.",
            isUser = true
        )

        composeRule.setContent {
            MaterialTheme {
                DialogBubble(
                    message = userMessage,
                    onPlayAudio = {}
                )
            }
        }

        composeRule.onNodeWithTag("roleplay_save_vocab_msg_user_1").assertDoesNotExist()
        composeRule.onNodeWithTag("roleplay_practice_coach_msg_user_1").assertDoesNotExist()
    }

    @Test
    fun profileMasteryAnalyticsCard_rendersDistributionWeeklyWordsAndOpenVocabAction() {
        val distribution = listOf(
            MasteryDistributionRow(masteryLevel = 1, wordCount = 2, totalPractices = 3),
            MasteryDistributionRow(masteryLevel = 3, wordCount = 1, totalPractices = 4),
            MasteryDistributionRow(masteryLevel = 5, wordCount = 2, totalPractices = 12)
        )
        val weekly = listOf(
            WordPracticeFrequency(
                wordId = 1,
                word = "ありがとうございます",
                language = "Japanese",
                masteryLevel = 5,
                totalPracticeCount = 8,
                recentPracticeCount = 6,
                averageRecentScore = 94.0,
                lastPracticedAt = System.currentTimeMillis()
            ),
            WordPracticeFrequency(
                wordId = 2,
                word = "Bonjour",
                language = "French",
                masteryLevel = 3,
                totalPracticeCount = 3,
                recentPracticeCount = 2,
                averageRecentScore = 82.0,
                lastPracticedAt = System.currentTimeMillis()
            )
        )
        var openedVocab = false

        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ProfileMasteryAnalyticsCard(
                        totalWords = 5,
                        dueCount = 3,
                        distribution = distribution,
                        weeklyFrequency = weekly,
                        onOpenVocabTab = { openedVocab = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("profile_mastery_analytics_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_mastery_chart").assertIsDisplayed()
        composeRule.onNodeWithText("3 due").assertIsDisplayed()
        composeRule.onNodeWithText("5 words tracked").assertIsDisplayed()
        composeRule.onNodeWithText("6×").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("profile_open_vocab_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(openedVocab)
    }

    @Test
    fun senseiBottomNavigation_displaysDueBadgeWhenPositiveAndHidesWhenZero() {
        var dueCount by mutableStateOf(4)

        composeRule.setContent {
            MaterialTheme {
                SenseiBottomNavigation(
                    currentTab = LearningTab.COACH,
                    dueVocabCount = dueCount,
                    onTabSelected = {}
                )
            }
        }

        composeRule.onNodeWithTag("nav_vocab_due_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("4", useUnmergedTree = true).assertIsDisplayed()

        dueCount = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_vocab_due_badge", useUnmergedTree = true).assertDoesNotExist()
    }
}
