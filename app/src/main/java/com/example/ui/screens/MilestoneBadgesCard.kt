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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.analytics.BadgeCategory
import com.example.analytics.MilestoneBadge
import com.example.analytics.MilestoneBadgeSummary

@Composable
internal fun MilestoneBadgesCard(
    summary: MilestoneBadgeSummary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_badges_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.badges_card_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (summary.unlockedCount == summary.totalCount && summary.totalCount > 0) {
                                Color(0xFF064E3B)
                            } else {
                                Color(0xFF312E81)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("milestone_badges_count_pill")
                ) {
                    Text(
                        text = stringResource(
                            R.string.badges_unlocked_summary,
                            summary.unlockedCount,
                            summary.totalCount
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.unlockedCount > 0) Color(0xFF6EE7B7) else Color(0xFFC7D2FE)
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("milestone_badges_row")
            ) {
                items(summary.badges, key = { it.id }) { badge ->
                    MilestoneBadgeTile(badge = badge)
                }
            }

            summary.nextMilestone?.let { next ->
                val remaining = (next.target - next.clampedCurrent).coerceAtLeast(1)
                Text(
                    text = stringResource(
                        R.string.badges_next_hint,
                        badgeLabelFor(next),
                        remaining
                    ),
                    fontSize = 11.sp,
                    color = Color(0xFFA5B4FC),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } ?: Text(
                text = stringResource(R.string.badges_all_unlocked),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF6EE7B7)
            )
        }
    }
}

@Composable
private fun MilestoneBadgeTile(badge: MilestoneBadge) {
    val accent = when (badge.category) {
        BadgeCategory.XP -> Color(0xFF34D399)
        BadgeCategory.STREAK -> Color(0xFFF97316)
        BadgeCategory.MASTERY -> Color(0xFF38BDF8)
    }
    val categoryIcon = when (badge.category) {
        BadgeCategory.XP -> Icons.Default.Bolt
        BadgeCategory.STREAK -> Icons.Default.LocalFireDepartment
        BadgeCategory.MASTERY -> Icons.Default.Verified
    }
    val animatedProgress by animateFloatAsState(
        targetValue = badge.progressFraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "badgeProgress_${badge.id}"
    )

    Card(
        modifier = Modifier
            .width(126.dp)
            .testTag("milestone_badge_${badge.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (badge.isUnlocked) {
                accent.copy(alpha = 0.14f)
            } else {
                Color(0xFF141233)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.isUnlocked) accent.copy(alpha = 0.75f) else Color(0xFF2B275A)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.isUnlocked) accent.copy(alpha = 0.22f) else Color(0xFF232052)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = if (badge.isUnlocked) accent else Color(0xFF64748B),
                    modifier = Modifier.size(19.dp)
                )
            }

            Text(
                text = badgeLabelFor(badge),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (badge.isUnlocked) Color.White else Color(0xFFCBD5E1),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(30.dp)
            )

            if (badge.isUnlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.badges_status_unlocked),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = accent.copy(alpha = 0.85f),
                        trackColor = Color(0xFF232052)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.league_quest_progress_format,
                                badge.clampedCurrent,
                                badge.target
                            ),
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun badgeLabelFor(badge: MilestoneBadge): String = when (badge.id) {
    "xp_300" -> stringResource(R.string.badge_xp_300)
    "xp_1000" -> stringResource(R.string.badge_xp_1000)
    "xp_2500" -> stringResource(R.string.badge_xp_2500)
    "streak_3" -> stringResource(R.string.badge_streak_3)
    "streak_7" -> stringResource(R.string.badge_streak_7)
    "streak_30" -> stringResource(R.string.badge_streak_30)
    "mastery_5" -> stringResource(R.string.badge_mastery_5)
    "mastery_20" -> stringResource(R.string.badge_mastery_20)
    "mastery_50" -> stringResource(R.string.badge_mastery_50)
    else -> badge.id
}
