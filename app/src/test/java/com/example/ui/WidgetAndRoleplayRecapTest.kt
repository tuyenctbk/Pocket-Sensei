package com.example.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.notifications.ReminderBodyKind
import com.example.notifications.SmartReminderPlanner
import com.example.ui.screens.RoleplaySessionRecapDialog
import com.example.widget.DojoWidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetAndRoleplayRecapTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dojoWidgetSnapshot_prioritizesUnclaimedQuestsThenDueVocabThenCoach() {
        val claimFirst = DojoWidgetSnapshot(
            currentStreak = 5,
            practicedToday = true,
            dueVocabCount = 4,
            completedQuests = 2,
            totalQuests = 3,
            unclaimedQuestCount = 1
        )
        assertEquals(DojoWidgetSnapshot.TAB_LEAGUE, claimFirst.primaryActionTab)
        assertEquals(66, claimFirst.questProgressPercent)

        val reviewDue = claimFirst.copy(unclaimedQuestCount = 0, dueVocabCount = 3)
        assertEquals(DojoWidgetSnapshot.TAB_VOCAB, reviewDue.primaryActionTab)

        val practiceCoach = reviewDue.copy(dueVocabCount = 0, completedQuests = 3)
        assertEquals(DojoWidgetSnapshot.TAB_COACH, practiceCoach.primaryActionTab)
        assertEquals(100, practiceCoach.questProgressPercent)
    }

    @Test
    fun smartReminderPlanner_selectsRightUrgencyAndSkipsWhenAllCaughtUp() {
        // Not practiced, due words + pending quests
        val full = SmartReminderPlanner.evaluate(
            DojoWidgetSnapshot(
                currentStreak = 4,
                practicedToday = false,
                dueVocabCount = 3,
                completedQuests = 1,
                totalQuests = 3,
                unclaimedQuestCount = 0
            )
        )
        assertTrue(full.shouldNotify)
        assertEquals(ReminderBodyKind.STREAK_AND_DUE_AND_QUESTS, full.bodyKind)
        assertEquals(DojoWidgetSnapshot.TAB_COACH, full.targetTabKey)

        // Not practiced, due words, all quests complete
        val streakAndDue = SmartReminderPlanner.evaluate(
            DojoWidgetSnapshot(
                currentStreak = 0,
                practicedToday = false,
                dueVocabCount = 2,
                completedQuests = 3,
                totalQuests = 3,
                unclaimedQuestCount = 0
            )
        )
        assertTrue(streakAndDue.shouldNotify)
        assertEquals(ReminderBodyKind.STREAK_AND_DUE, streakAndDue.bodyKind)
        assertEquals(DojoWidgetSnapshot.TAB_VOCAB, streakAndDue.targetTabKey)

        // Practiced today with unclaimed quest reward
        val questsReady = SmartReminderPlanner.evaluate(
            DojoWidgetSnapshot(
                currentStreak = 7,
                practicedToday = true,
                dueVocabCount = 5,
                completedQuests = 3,
                totalQuests = 3,
                unclaimedQuestCount = 2
            )
        )
        assertTrue(questsReady.shouldNotify)
        assertEquals(ReminderBodyKind.QUESTS_READY, questsReady.bodyKind)
        assertEquals(DojoWidgetSnapshot.TAB_LEAGUE, questsReady.targetTabKey)

        // Practiced today with due vocab only
        val dueOnly = SmartReminderPlanner.evaluate(
            DojoWidgetSnapshot(
                currentStreak = 7,
                practicedToday = true,
                dueVocabCount = 4,
                completedQuests = 3,
                totalQuests = 3,
                unclaimedQuestCount = 0
            )
        )
        assertTrue(dueOnly.shouldNotify)
        assertEquals(ReminderBodyKind.DUE_ONLY, dueOnly.bodyKind)
        assertEquals(DojoWidgetSnapshot.TAB_VOCAB, dueOnly.targetTabKey)

        // Practiced today and everything caught up -> never nag
        val quiet = SmartReminderPlanner.evaluate(
            DojoWidgetSnapshot(
                currentStreak = 7,
                practicedToday = true,
                dueVocabCount = 0,
                completedQuests = 3,
                totalQuests = 3,
                unclaimedQuestCount = 0
            )
        )
        assertFalse(quiet.shouldNotify)
    }

    @Test
    fun computeRoleplaySessionRecap_awardsBonusAtThreeTurnsAndTracksLatestNote() {
        val scenario = RoleplayScenario(
            id = "sc_test",
            title = "Tokyo Café",
            language = "Japanese",
            description = "Order coffee",
            senseiRole = "Barista",
            userRole = "You",
            initialMessage = "いらっしゃいませ",
            initialPhonetic = "Irasshaimase",
            initialTranslation = "Welcome"
        )
        val messages = listOf(
            DialogMessage("m0", "Barista", "いらっしゃいませ", isUser = false),
            DialogMessage("m1", "You", "Matcha latte kudasai", isUser = true),
            DialogMessage("m2", "Barista", "Hotto desu ka?", accentNote = "Keep 'o' short.", isUser = false),
            DialogMessage("m3", "You", "Aisu de onegaishimasu", isUser = true),
            DialogMessage("m4", "Barista", "Kashikomarimashita!", accentNote = "Polite phrasing!", isUser = false),
            DialogMessage("m5", "You", "Arigatou gozaimasu", isUser = true)
        )
        val recap = computeRoleplaySessionRecap(
            scenario = scenario,
            messages = messages,
            sessionSavedWords = setOf("kashikomarimashita!", "hotto desu ka?")
        )

        assertEquals("Tokyo Café", recap.scenarioTitle)
        assertEquals(3, recap.userTurns)
        assertEquals(6, recap.totalMessages)
        assertEquals(95, recap.xpEarned) // 3 * 25 + 20 bonus
        assertEquals(2, recap.savedWordsCount)
        assertEquals("Polite phrasing!", recap.lastAccentNote)
    }

    @Test
    fun roleplaySessionRecapDialog_displaysStatsAndHandlesActions() {
        val recap = RoleplaySessionRecap(
            scenarioTitle = "Paris Bakery",
            language = "French",
            userTurns = 3,
            totalMessages = 6,
            xpEarned = 95,
            savedWordsCount = 2,
            lastAccentNote = "Soften the final consonant in 'croissant'."
        )
        var retried = false
        var openedVocab = false
        var dismissed = false

        composeRule.setContent {
            MaterialTheme {
                RoleplaySessionRecapDialog(
                    recap = recap,
                    onRetry = { retried = true },
                    onOpenVocab = { openedVocab = true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("roleplay_recap_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("+95 XP Earned").assertIsDisplayed()
        composeRule.onNodeWithText("Soften the final consonant in 'croissant'.").assertIsDisplayed()

        composeRule.onNodeWithTag("roleplay_recap_open_vocab_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(openedVocab)

        composeRule.onNodeWithTag("roleplay_recap_done_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)

        composeRule.onNodeWithTag("roleplay_recap_retry_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(retried)
    }
}
