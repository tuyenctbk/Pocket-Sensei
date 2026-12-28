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
import com.example.ai.PronunciationResult
import com.example.analytics.DailyQuestItem
import com.example.analytics.DailyQuestManager
import com.example.analytics.DailyQuestType
import com.example.analytics.DailyQuestsSnapshot
import com.example.ui.screens.DailyDojoQuestsCard
import com.example.ui.screens.PronunciationResultCard
import com.example.ui.screens.SenseiBottomNavigation
import com.example.ui.screens.selectNextCoachPhrase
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
class CoachAndLeagueQuestsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dailyQuestManager_tracksProgressAwardsXpOnceAndResetsOnNewDay() {
        var currentDay = "2026-12-27"
        val manager = DailyQuestManager(context = null, dayKeyProvider = { currentDay })

        val initial = manager.state.value
        assertEquals(3, initial.quests.size)
        assertEquals(0, initial.completedCount)
        assertEquals(0, initial.unclaimedCount)
        assertEquals(0L, initial.totalBonusXpEarned)

        // Premature claim yields 0 XP
        assertEquals(0, manager.claimQuest(DailyQuestManager.QUEST_COACH_CHECKS))

        // Complete Coach quest (target = 3, reward = 75)
        manager.recordCoachCheck()
        manager.recordCoachCheck()
        assertEquals(0, manager.state.value.unclaimedCount)
        manager.recordCoachCheck()
        assertEquals(1, manager.state.value.unclaimedCount)
        assertEquals(1, manager.state.value.completedCount)

        val coachXp = manager.claimQuest(DailyQuestManager.QUEST_COACH_CHECKS)
        assertEquals(75, coachXp)
        assertEquals(75L, manager.state.value.totalBonusXpEarned)
        assertEquals(0, manager.state.value.unclaimedCount)
        // Duplicate claim prevented
        assertEquals(0, manager.claimQuest(DailyQuestManager.QUEST_COACH_CHECKS))

        // Complete Roleplay (target = 2, reward = 60) and Vocab (target = 3, reward = 65)
        manager.recordRoleplayTurn(2)
        manager.recordVocabProgress(3)
        assertEquals(2, manager.state.value.unclaimedCount)
        assertEquals(60, manager.claimQuest(DailyQuestManager.QUEST_ROLEPLAY_TURNS))
        assertEquals(65, manager.claimQuest(DailyQuestManager.QUEST_VOCAB_REVIEWS))
        assertEquals(200L, manager.state.value.totalBonusXpEarned)
        assertEquals(3, manager.state.value.completedCount)
        assertEquals(0, manager.state.value.unclaimedCount)

        // Advance day -> daily quest progress resets while lifetime bonus XP persists
        currentDay = "2026-12-28"
        manager.refreshForCurrentDay()
        val nextDay = manager.state.value
        assertEquals("2026-12-28", nextDay.dayKey)
        assertEquals(0, nextDay.completedCount)
        assertEquals(0, nextDay.unclaimedCount)
        assertTrue(nextDay.quests.all { it.progress == 0 && !it.isClaimed })
        assertEquals(200L, nextDay.totalBonusXpEarned)
    }

    @Test
    fun selectNextCoachPhrase_prefersNextUnmasteredAndWrapsWhenAllMastered() {
        val p1 = PracticePhrase("p1", "Konnichiwa", "Kon-ni-chi-wa", "Hello", "Beginner", "Flat pitch")
        val p2 = PracticePhrase("p2", "Arigatou", "A-ri-ga-tou", "Thank you", "Beginner", "Drop on ga")
        val p3 = PracticePhrase("p3", "Sumimasen", "Su-mi-ma-sen", "Excuse me", "Beginner", "Rise on mi")
        val list = listOf(p1, p2, p3)

        // p2 is mastered -> from p1, skip p2 and select p3
        val nextUnmastered = selectNextCoachPhrase(
            phrases = list,
            currentId = "p1",
            masteredNormalizedTexts = setOf("arigatou")
        )
        assertEquals("p3", nextUnmastered?.id)

        // All mastered -> advance sequentially from p3 back to p1
        val wrapped = selectNextCoachPhrase(
            phrases = list,
            currentId = "p3",
            masteredNormalizedTexts = setOf("konnichiwa", "arigatou", "sumimasen")
        )
        assertEquals("p1", wrapped?.id)
    }

    @Test
    fun pronunciationResultCard_displaysNextPhraseButtonAndTriggersCallback() {
        val sampleResult = PronunciationResult(
            score = 91,
            phoneticAccuracy = 92,
            intonationPitch = 89,
            fluency = 91,
            phoneticBreakdown = "A-ri-ga-tou",
            mispronouncedParts = emptyList(),
            coachingTip = "Keep the pitch crisp on the second mora.",
            nativePhrasings = listOf("ありがとうございます"),
            encouragement = "Great pronunciation!"
        )
        var nextClicked = false

        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    PronunciationResultCard(
                        result = sampleResult,
                        onNextPhrase = { nextClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("coach_next_phrase_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(nextClicked)
    }

    @Test
    fun dailyDojoQuestsCard_claimsRewardNavigatesIncompleteAndShowsClaimedBadge() {
        var snapshot by mutableStateOf(
            DailyQuestsSnapshot(
                dayKey = "2026-12-27",
                quests = listOf(
                    DailyQuestItem(
                        id = DailyQuestManager.QUEST_COACH_CHECKS,
                        type = DailyQuestType.COACH_CHECKS,
                        progress = 3,
                        target = 3,
                        rewardXp = 75,
                        isClaimed = false
                    ),
                    DailyQuestItem(
                        id = DailyQuestManager.QUEST_ROLEPLAY_TURNS,
                        type = DailyQuestType.ROLEPLAY_TURNS,
                        progress = 1,
                        target = 2,
                        rewardXp = 60,
                        isClaimed = false
                    ),
                    DailyQuestItem(
                        id = DailyQuestManager.QUEST_VOCAB_REVIEWS,
                        type = DailyQuestType.VOCAB_REVIEWS,
                        progress = 3,
                        target = 3,
                        rewardXp = 65,
                        isClaimed = true
                    )
                ),
                totalBonusXpEarned = 65L
            )
        )
        var claimedId: String? = null
        var navigatedType: DailyQuestType? = null

        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DailyDojoQuestsCard(
                        snapshot = snapshot,
                        onClaimQuest = { id ->
                            claimedId = id
                            snapshot = snapshot.copy(
                                quests = snapshot.quests.map { q ->
                                    if (q.id == id) q.copy(isClaimed = true) else q
                                },
                                totalBonusXpEarned = snapshot.totalBonusXpEarned + 75L
                            )
                        },
                        onOpenQuestTab = { type -> navigatedType = type }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("daily_quests_card").assertIsDisplayed()
        composeRule.onNodeWithTag("quest_claimed_${DailyQuestManager.QUEST_VOCAB_REVIEWS}")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("quest_claim_btn_${DailyQuestManager.QUEST_COACH_CHECKS}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(DailyQuestManager.QUEST_COACH_CHECKS, claimedId)
        composeRule.onNodeWithTag("quest_claimed_${DailyQuestManager.QUEST_COACH_CHECKS}")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("quest_claim_btn_${DailyQuestManager.QUEST_COACH_CHECKS}")
            .assertDoesNotExist()

        // Tap incomplete Roleplay quest to jump directly to Roleplay tab
        composeRule.onNodeWithText("Conversation Spark")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(DailyQuestType.ROLEPLAY_TURNS, navigatedType)
    }

    @Test
    fun senseiBottomNavigation_displaysLeagueQuestBadgeWhenUnclaimedPositiveAndHidesWhenZero() {
        var unclaimedCount by mutableStateOf(2)

        composeRule.setContent {
            MaterialTheme {
                SenseiBottomNavigation(
                    currentTab = LearningTab.COACH,
                    dueVocabCount = 0,
                    unclaimedQuestCount = unclaimedCount,
                    onTabSelected = {}
                )
            }
        }

        composeRule.onNodeWithTag("nav_league_quest_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("2", useUnmergedTree = true).assertIsDisplayed()

        unclaimedCount = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_league_quest_badge", useUnmergedTree = true).assertDoesNotExist()
        assertFalse(unclaimedCount > 0)
    }
}
