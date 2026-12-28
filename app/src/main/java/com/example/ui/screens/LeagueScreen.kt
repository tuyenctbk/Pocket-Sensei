package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.analytics.AchievementBadgeManager
import com.example.analytics.DailyQuestType
import com.example.ui.LearningTab
import com.example.ui.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
internal fun LeagueScreen(viewModel: MainViewModel) {
    val leaderboard by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val filter by viewModel.leaderboardFilter.collectAsStateWithLifecycle()
    val dailyQuests by viewModel.dailyQuestsState.collectAsStateWithLifecycle()
    val dailyStreakState by viewModel.dailyStreakState.collectAsStateWithLifecycle()
    val localWords by viewModel.localVocabularyState.collectAsStateWithLifecycle()
    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: "guest_local"

    val filteredEntries = remember(leaderboard, filter) {
        if (filter == "All") leaderboard
        else leaderboard.filter { it.targetLanguage.equals(filter, ignoreCase = true) }
    }

    val myEntry = leaderboard.firstOrNull { it.userId == currentUid }
    val baseXp = myEntry?.totalXp
        ?: ((profile?.wordsMastered ?: 0L) * 50L + (profile?.totalMinutesPracticed ?: 0L) * 20L)
    val myXp = if (myEntry != null) {
        maxOf(baseXp, dailyQuests.totalBonusXpEarned)
    } else {
        baseXp + dailyQuests.totalBonusXpEarned
    }
    val myTier = when {
        myXp >= 2500 -> stringResource(R.string.tier_black_belt)
        myXp >= 1500 -> stringResource(R.string.tier_gold)
        myXp >= 800 -> stringResource(R.string.tier_silver)
        myXp >= 300 -> stringResource(R.string.tier_bronze)
        else -> stringResource(R.string.tier_white_belt)
    }
    val nextTierXp = when {
        myXp >= 2500 -> 2500L
        myXp >= 1500 -> 2500L
        myXp >= 800 -> 1500L
        myXp >= 300 -> 800L
        else -> 300L
    }
    val progress = (myXp.toFloat() / nextTierXp.toFloat()).coerceIn(0f, 1f)
    val effectiveStreak = maxOf(
        dailyStreakState.bestStreak,
        dailyStreakState.currentStreak,
        (profile?.currentStreak ?: 0L).toInt()
    )
    val effectiveMastered = maxOf(
        (profile?.wordsMastered ?: 0L).toInt(),
        localWords.count { it.masteryLevel >= 4 }
    )
    val badgeSummary = remember(myXp, effectiveStreak, effectiveMastered) {
        AchievementBadgeManager.computeBadges(
            totalXp = myXp,
            bestStreakDays = effectiveStreak,
            masteredWords = effectiveMastered
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, Color(0xFF4F46E5))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.league_title),
                                fontSize = 12.sp,
                                color = Color(0xFFA5B4FC),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "🥋 $myTier",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFBBF24)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF312E81))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.league_xp_badge, myXp.toInt()),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF34D399)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val animatedLeagueProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                        label = "leagueXpProgress"
                    )
                    LinearProgressIndicator(
                        progress = { animatedLeagueProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFFBBF24),
                        trackColor = Color(0xFF312E81)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.league_rank_up_hint),
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // Daily Dojo Quests with Claimable XP Rewards (works offline & guest)
        item {
            DailyDojoQuestsCard(
                snapshot = dailyQuests,
                onClaimQuest = { questId -> viewModel.claimDailyQuest(questId) },
                onOpenQuestTab = { questType ->
                    val targetTab = when (questType) {
                        DailyQuestType.COACH_CHECKS -> LearningTab.COACH
                        DailyQuestType.ROLEPLAY_TURNS -> LearningTab.ROLEPLAY
                        DailyQuestType.VOCAB_REVIEWS -> LearningTab.VOCAB
                    }
                    viewModel.setTab(targetTab)
                }
            )
        }

        // XP, Streak & Mastery Milestone Badges
        item {
            MilestoneBadgesCard(summary = badgeSummary)
        }

        item {
            val filters = remember {
                listOf("All", "Japanese", "Spanish", "French", "German", "Korean", "Mandarin", "Italian", "English")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filters, key = { it }) { lang ->
                    FilterChip(
                        selected = filter == lang,
                        onClick = { viewModel.setLeaderboardFilter(lang) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        label = { Text(localizedLanguageName(lang), fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4F46E5),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1E1B4B),
                            labelColor = Color(0xFFC7D2FE)
                        )
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.league_empty_title, localizedLanguageName(filter)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.league_empty_subtitle),
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredEntries,
                key = { _, entry -> "${entry.userId}_${entry.targetLanguage}" }
            ) { index, entry ->
                LeaderboardRowCard(
                    rank = index + 1,
                    entry = entry,
                    isCurrentUser = entry.userId == currentUid
                )
            }
        }
    }
}
