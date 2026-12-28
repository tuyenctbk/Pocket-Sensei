package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MasteryDistributionRow
import com.example.data.local.WordPracticeFrequency
import com.example.data.model.PracticeSession

@Composable
internal fun ProfileMasteryAnalyticsCard(
    totalWords: Int,
    dueCount: Int,
    distribution: List<MasteryDistributionRow>,
    weeklyFrequency: List<WordPracticeFrequency>,
    onOpenVocabTab: () -> Unit
) {
    val levelCounts = remember(distribution) {
        val byLevel = distribution.associate { it.masteryLevel to it.wordCount }
        (1..5).map { level -> level to (byLevel[level] ?: 0) }
    }
    val topWeeklyWords = remember(weeklyFrequency) {
        weeklyFrequency
            .filter { it.recentPracticeCount > 0 }
            .sortedByDescending { it.recentPracticeCount }
            .take(3)
    }
    val barColors = remember {
        listOf(
            Color(0xFF94A3B8), // Lv 1: New
            Color(0xFFF59E0B), // Lv 2: Learning
            Color(0xFF38BDF8), // Lv 3: Familiar
            Color(0xFFA78BFA), // Lv 4: Strong
            Color(0xFF34D399)  // Lv 5: Mastered
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_mastery_analytics_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_mastery_chart_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.profile_mastery_total_words, totalWords),
                        fontSize = 11.sp,
                        color = Color(0xFFA5B4FC)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (dueCount > 0) Color(0xFF78350F) else Color(0xFF064E3B))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("profile_due_status_pill")
                ) {
                    Text(
                        text = if (dueCount > 0) {
                            stringResource(R.string.profile_mastery_due_now, dueCount)
                        } else {
                            stringResource(R.string.profile_mastery_all_caught_up)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dueCount > 0) Color(0xFFFDE68A) else Color(0xFF6EE7B7)
                    )
                }
            }

            if (totalWords == 0) {
                Text(
                    text = stringResource(R.string.profile_mastery_empty_hint),
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            } else {
                val maxCount = (levelCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141233))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("profile_mastery_chart")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        levelCounts.forEachIndexed { idx, (_, count) ->
                            Text(
                                text = count.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (count > 0) barColors[idx] else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    ) {
                        val slotWidth = size.width / 5f
                        val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        val minBarHeight = 6.dp.toPx()

                        levelCounts.forEachIndexed { idx, (_, count) ->
                            val left = slotWidth * idx + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = Color(0xFF232052),
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = corner
                            )
                            val fraction = if (count > 0) count.toFloat() / maxCount.toFloat() else 0f
                            val barHeight = if (count > 0) {
                                (size.height * fraction).coerceAtLeast(minBarHeight)
                            } else {
                                0f
                            }
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = barColors[idx],
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        levelCounts.forEach { (level, _) ->
                            Text(
                                text = stringResource(R.string.profile_mastery_level_short, level),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFA5B4FC),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (topWeeklyWords.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.profile_weekly_top_words),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFC7D2FE)
                        )
                        topWeeklyWords.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF141233))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${getFlagForLanguage(item.language)} ${item.word}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        R.string.profile_weekly_word_count,
                                        item.recentPracticeCount
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF34D399)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenVocabTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("profile_open_vocab_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF6366F1)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC7D2FE))
            ) {
                Text(
                    text = stringResource(R.string.profile_btn_open_vocab),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(text = title, fontSize = 11.sp, color = Color(0xFFA5B4FC))
        }
    }
}

@Composable
internal fun SessionCard(session: PracticeSession) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = localizedScenarioTitle(session.scenarioTitle),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 13.sp
                )
                Text(
                    text = stringResource(R.string.session_accuracy_format, session.avgScore),
                    color = Color(0xFF34D399),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(
                    R.string.session_meta_format,
                    localizedLanguageName(session.language),
                    session.turnsCount
                ),
                fontSize = 11.sp,
                color = Color(0xFFA5B4FC),
                modifier = Modifier.padding(top = 2.dp)
            )
            if (session.feedbackSummary.isNotBlank()) {
                Text(
                    text = stringResource(R.string.session_feedback_format, session.feedbackSummary),
                    fontSize = 11.sp,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
