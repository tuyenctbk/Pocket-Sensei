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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PracticeMode
import com.example.data.local.VocabularyPracticeLog
import com.example.data.local.VocabularyWord
import com.example.data.local.VocabularyWordWithHistory
import com.example.data.local.WordPracticeFrequency
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordHistoryModalSheet(
    word: VocabularyWord,
    history: VocabularyWordWithHistory?,
    weeklyFrequency: WordPracticeFrequency?,
    onDismiss: () -> Unit,
    onPlayWord: (slow: Boolean) -> Unit,
    onDrillFlashcard: () -> Unit,
    onPracticeInCoach: () -> Unit,
    onEditWord: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveWord = history?.word ?: word
    val logs = remember(history) {
        (history?.practiceLogs ?: emptyList()).sortedByDescending { it.practicedAt }
    }
    val nowMs = remember(logs.size) { System.currentTimeMillis() }
    val weeklyCount = weeklyFrequency?.recentPracticeCount ?: logs.count {
        it.practicedAt >= nowMs - TimeUnit.DAYS.toMillis(7L)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141233),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("word_history_sheet")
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
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color(0xFF818CF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.vocab_history_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                if (effectiveWord.consecutiveCorrectCount >= 2) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF78350F).copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.vocab_history_streak_badge,
                                effectiveWord.consecutiveCorrectCount
                            ),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, Color(0xFF312E81))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${getFlagForLanguage(effectiveWord.language)} ${localizedLanguageName(effectiveWord.language)} • ${stringResource(R.string.vocab_level_format, effectiveWord.masteryLevel.coerceIn(1, 5))}",
                            fontSize = 11.sp,
                            color = Color(0xFFA5B4FC)
                        )
                        Text(
                            text = effectiveWord.word,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (effectiveWord.phonetics.isNotBlank()) {
                            Text(
                                text = effectiveWord.phonetics,
                                fontSize = 12.sp,
                                color = Color(0xFFC7D2FE)
                            )
                        }
                        Text(
                            text = effectiveWord.translation,
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEditWord != null) {
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onEditWord()
                                },
                                modifier = Modifier.testTag("word_history_edit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_word),
                                    tint = Color(0xFFC4B5FD)
                                )
                            }
                        }
                        IconButton(onClick = { onPlayWord(false) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_play_normal),
                                tint = Color(0xFF818CF8)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryMetricTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.vocab_history_stat_total),
                    value = "${effectiveWord.practiceCount}×",
                    accentColor = Color(0xFF818CF8)
                )
                HistoryMetricTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.vocab_history_stat_7d),
                    value = "$weeklyCount",
                    accentColor = Color(0xFF38BDF8)
                )
                HistoryMetricTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.vocab_history_stat_success),
                    value = "${effectiveWord.successRatePercent}%",
                    accentColor = Color(0xFF34D399)
                )
                HistoryMetricTile(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.vocab_history_stat_avg_score),
                    value = "${effectiveWord.averagePronunciationScore}%",
                    accentColor = Color(0xFFFBBF24)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (logs.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.vocab_history_chart_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC7D2FE)
                )
                Spacer(modifier = Modifier.height(6.dp))
                PracticeScoreSparklineCard(
                    logsChronological = logs.asReversed().takeLast(12)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Text(
                text = stringResource(R.string.vocab_history_recent_attempts),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFC7D2FE)
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (logs.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = stringResource(R.string.vocab_history_empty),
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_history_attempts_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    logs.take(12).forEach { attempt ->
                        PracticeAttemptRow(attempt = attempt, nowMs = nowMs)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onDrillFlashcard()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("word_history_drill_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF6366F1)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC7D2FE))
                ) {
                    Text(stringResource(R.string.vocab_btn_drill), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onPracticeInCoach()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("word_history_coach_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Text(
                        text = stringResource(R.string.vocab_btn_practice_coach),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HistoryMetricTile(
    modifier: Modifier,
    label: String,
    value: String,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PracticeScoreSparklineCard(
    logsChronological: List<VocabularyPracticeLog>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("word_history_sparkline")
        ) {
            val w = size.width
            val h = size.height
            val lineColor = Color(0xFF334155)
            drawLine(lineColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
            drawLine(lineColor.copy(alpha = 0.6f), Offset(0f, h * 0.15f), Offset(w, h * 0.15f), strokeWidth = 1f)

            val count = logsChronological.size
            val points = logsChronological.mapIndexed { idx, log ->
                val x = if (count == 1) w / 2f else (idx.toFloat() / (count - 1).toFloat()) * w
                val scoreNorm = (log.pronunciationScore.coerceIn(0, 100) / 100f)
                val y = h - (scoreNorm * h)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, h)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF6366F1).copy(alpha = 0.35f), Color.Transparent)
                    )
                )

                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = strokePath,
                    color = Color(0xFF818CF8),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            points.forEachIndexed { idx, pt ->
                val remembered = logsChronological[idx].remembered
                val dotColor = if (remembered) Color(0xFF34D399) else Color(0xFFF59E0B)
                drawCircle(color = Color(0xFF141233), radius = 5.5.dp.toPx(), center = pt)
                drawCircle(color = dotColor, radius = 3.8.dp.toPx(), center = pt)
            }
        }
    }
}

@Composable
private fun PracticeAttemptRow(
    attempt: VocabularyPracticeLog,
    nowMs: Long
) {
    val accent = if (attempt.remembered) Color(0xFF34D399) else Color(0xFFF59E0B)
    val modeLabel = when (attempt.practiceMode) {
        PracticeMode.COACH -> stringResource(R.string.vocab_history_mode_coach)
        PracticeMode.FLASHCARD -> stringResource(R.string.vocab_history_mode_flashcard)
        PracticeMode.ROLEPLAY -> stringResource(R.string.vocab_history_mode_roleplay)
        PracticeMode.BLITZ -> stringResource(R.string.vocab_history_mode_blitz)
        PracticeMode.SCORE_UPDATE -> stringResource(R.string.vocab_history_mode_score)
    }
    val relativeTime = formatRelativePracticeTime(attempt.practicedAt, nowMs)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = modeLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.vocab_level_format, attempt.masteryLevelAfter.coerceIn(1, 5)),
                            fontSize = 10.sp,
                            color = Color(0xFFA5B4FC)
                        )
                    }
                    Text(
                        text = relativeTime,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Text(
                text = stringResource(R.string.percent_format, attempt.pronunciationScore),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
    }
}

@Composable
private fun formatRelativePracticeTime(timestampMs: Long, nowMs: Long): String {
    val diffMs = (nowMs - timestampMs).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        minutes < 1 -> stringResource(R.string.vocab_history_just_now)
        hours < 1 -> stringResource(R.string.vocab_history_mins_ago, minutes.toInt())
        days < 1 -> stringResource(R.string.vocab_history_hours_ago, hours.toInt())
        else -> stringResource(R.string.vocab_history_days_ago, days.toInt())
    }
}
