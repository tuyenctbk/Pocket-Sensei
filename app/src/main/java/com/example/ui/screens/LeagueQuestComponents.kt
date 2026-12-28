package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.analytics.DailyQuestItem
import com.example.analytics.DailyQuestType
import com.example.analytics.DailyQuestsSnapshot
import com.example.data.model.LeaderboardEntry

@Composable
internal fun DailyDojoQuestsCard(
    snapshot: DailyQuestsSnapshot,
    onClaimQuest: (String) -> Unit,
    onOpenQuestTab: (DailyQuestType) -> Unit = {}
) {
    val totalQuests = snapshot.quests.size.coerceAtLeast(1)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_quests_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(
            1.dp,
            if (snapshot.unclaimedCount > 0) Color(0xFF34D399) else Color(0xFF312E81)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.league_quests_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (snapshot.completedCount >= totalQuests) Color(0xFF064E3B) else Color(0xFF312E81)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.league_quests_summary,
                            snapshot.completedCount,
                            totalQuests
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.completedCount >= totalQuests) Color(0xFF6EE7B7) else Color(0xFFC7D2FE)
                    )
                }
            }

            snapshot.quests.forEach { quest ->
                DailyQuestRow(
                    quest = quest,
                    onClaim = { onClaimQuest(quest.id) },
                    onNavigate = { onOpenQuestTab(quest.type) }
                )
            }
        }
    }
}

@Composable
private fun DailyQuestRow(
    quest: DailyQuestItem,
    onClaim: () -> Unit,
    onNavigate: () -> Unit
) {
    val icon = when (quest.type) {
        DailyQuestType.COACH_CHECKS -> Icons.Default.School
        DailyQuestType.ROLEPLAY_TURNS -> Icons.Default.ChatBubble
        DailyQuestType.VOCAB_REVIEWS -> Icons.Default.Star
    }
    val titleRes = when (quest.type) {
        DailyQuestType.COACH_CHECKS -> R.string.league_quest_coach_title
        DailyQuestType.ROLEPLAY_TURNS -> R.string.league_quest_roleplay_title
        DailyQuestType.VOCAB_REVIEWS -> R.string.league_quest_vocab_title
    }
    val descRes = when (quest.type) {
        DailyQuestType.COACH_CHECKS -> R.string.league_quest_coach_desc
        DailyQuestType.ROLEPLAY_TURNS -> R.string.league_quest_roleplay_desc
        DailyQuestType.VOCAB_REVIEWS -> R.string.league_quest_vocab_desc
    }
    val accentColor = when (quest.type) {
        DailyQuestType.COACH_CHECKS -> Color(0xFF38BDF8)
        DailyQuestType.ROLEPLAY_TURNS -> Color(0xFFA78BFA)
        DailyQuestType.VOCAB_REVIEWS -> Color(0xFFFBBF24)
    }

    val progressFraction = (quest.clampedProgress.toFloat() / quest.target.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFF141233))
        .let { base ->
            if (!quest.isCompleted) {
                base.clickable { onNavigate() }
            } else {
                base
            }
        }
        .padding(10.dp)

    Column(
        modifier = rowModifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (quest.isClaimed) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (quest.isClaimed) Color(0xFF34D399) else accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(titleRes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(descRes, quest.target),
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            when {
                quest.isClaimed -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF064E3B))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("quest_claimed_${quest.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.league_quest_claimed_badge),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7)
                        )
                    }
                }
                quest.isClaimable -> {
                    Button(
                        onClick = onClaim,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quest_claim_btn_${quest.id}"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color(0xFF0F0E26)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.league_quest_claim_btn, quest.rewardXp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.league_quest_reward_pill, quest.rewardXp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34D399)
                        )
                        Text(
                            text = stringResource(R.string.league_quest_progress_format, quest.clampedProgress, quest.target),
                            fontSize = 10.sp,
                            color = Color(0xFFA5B4FC)
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (quest.isCompleted) Color(0xFF34D399) else accentColor,
            trackColor = Color(0xFF232052)
        )
    }
}

@Composable
internal fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFFBBF24)
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFF97316)
        else -> Color(0xFF818CF8)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) Color(0xFF28245E) else Color(0xFF1E1B4B)
        ),
        border = BorderStroke(
            width = if (isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) Color(0xFF818CF8) else Color(0xFF312E81)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(rankColor.copy(alpha = 0.2f))
                        .border(1.dp, rankColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.league_rank_format, rank),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = rankColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isCurrentUser) {
                                stringResource(R.string.league_user_you, entry.displayName)
                            } else {
                                entry.displayName
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = getFlagForLanguage(entry.targetLanguage),
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.league_row_meta,
                            localizedTierName(entry.leagueTier),
                            entry.streakDays.toInt(),
                            entry.avgAccuracy
                        ),
                        fontSize = 11.sp,
                        color = Color(0xFFA5B4FC)
                    )
                }
            }

            Text(
                text = stringResource(R.string.league_xp_badge, entry.totalXp.toInt()),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF34D399)
            )
        }
    }
}
