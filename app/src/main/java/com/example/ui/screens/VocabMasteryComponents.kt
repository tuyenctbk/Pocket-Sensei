package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SpeechManager
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyWord

@Composable
internal fun PlaybackSpeedToggleChip(
    playbackSpeed: Float,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "playback_speed_toggle"
) {
    val label = SpeechManager.formatSpeedLabel(playbackSpeed)
    val speedCd = stringResource(R.string.cd_playback_speed, label)
    Surface(
        onClick = onCycleSpeed,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = speedCd }
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF312E81),
        border = BorderStroke(1.dp, Color(0xFF6366F1).copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = null,
                tint = Color(0xFFFDE68A),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun VocabSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    playbackSpeed: Float,
    onCycleSpeed: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .testTag("vocab_search_input"),
            placeholder = {
                Text(
                    text = stringResource(R.string.vocab_search_placeholder),
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Color(0xFFA5B4FC),
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("vocab_search_clear_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = Color(0xFFC7D2FE),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF141233),
                unfocusedContainerColor = Color(0xFF141233),
                focusedBorderColor = Color(0xFF6366F1),
                unfocusedBorderColor = Color(0xFF312E81),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Color(0xFFA5B4FC)
            )
        )

        PlaybackSpeedToggleChip(
            playbackSpeed = playbackSpeed,
            onCycleSpeed = onCycleSpeed,
            testTag = "vocab_speed_toggle"
        )
    }
}

@Composable
internal fun MasterySummaryHeaderCard(
    counts: MasteryCounts,
    reviewQueueSize: Int,
    canStartQuiz: Boolean,
    hasWeakestWord: Boolean,
    onAddWord: () -> Unit,
    onStartQuiz: () -> Unit,
    onStartDailyReview: () -> Unit,
    onDrillWeakest: () -> Unit,
    onStartListeningQuiz: () -> Unit = {},
    onStartHandsFree: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_mastery_summary_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1E1B4B), Color(0xFF272262))
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vocab_bank_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(
                            R.string.vocab_mastery_summary_format,
                            counts.total,
                            counts.mastered
                        ),
                        fontSize = 12.sp,
                        color = Color(0xFFA5B4FC),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onAddWord,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vocab_add_word_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF34D399),
                        contentColor = Color(0xFF042F2E)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.vocab_btn_add_word),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (reviewQueueSize > 0 || canStartQuiz || hasWeakestWord) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (reviewQueueSize > 0) {
                        val isDueQueue = counts.dueToday > 0
                        Button(
                            onClick = onStartDailyReview,
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_start_daily_review_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDueQueue) Color(0xFF4F46E5) else Color(0xFF312E81),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isDueQueue) {
                                    stringResource(R.string.vocab_btn_start_daily_review, reviewQueueSize)
                                } else {
                                    stringResource(R.string.vocab_btn_quick_review, reviewQueueSize)
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (canStartQuiz) {
                        OutlinedButton(
                            onClick = onStartQuiz,
                            modifier = Modifier
                                .weight(0.9f)
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_start_quiz_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.vocab_btn_quiz),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    if (hasWeakestWord) {
                        OutlinedButton(
                            onClick = onDrillWeakest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_drill_weakest_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = stringResource(R.string.vocab_btn_drill_weakest),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (counts.total > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canStartQuiz) {
                        OutlinedButton(
                            onClick = onStartListeningQuiz,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_start_listening_quiz_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.75f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF6EE7B7))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.vocab_btn_listen_quiz),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onStartHandsFree,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("vocab_start_hands_free_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC4B5FD))
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.vocab_btn_hands_free),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (counts.total > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                val masteredRatio by animateFloatAsState(
                    targetValue = counts.mastered.toFloat() / counts.total.toFloat(),
                    animationSpec = tween(450, easing = FastOutSlowInEasing),
                    label = "masteredRatio"
                )
                val learningRatio by animateFloatAsState(
                    targetValue = counts.learning.toFloat() / counts.total.toFloat(),
                    animationSpec = tween(450, easing = FastOutSlowInEasing),
                    label = "learningRatio"
                )
                val reviewRatio by animateFloatAsState(
                    targetValue = counts.needsReview.toFloat() / counts.total.toFloat(),
                    animationSpec = tween(450, easing = FastOutSlowInEasing),
                    label = "reviewRatio"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0F0E26))
                ) {
                    if (masteredRatio > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(masteredRatio.coerceAtLeast(0.001f))
                                .fillMaxHeight()
                                .background(Color(0xFF34D399))
                        )
                    }
                    if (learningRatio > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(learningRatio.coerceAtLeast(0.001f))
                                .fillMaxHeight()
                                .background(Color(0xFF38BDF8))
                        )
                    }
                    if (reviewRatio > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(reviewRatio.coerceAtLeast(0.001f))
                                .fillMaxHeight()
                                .background(Color(0xFFF59E0B))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MasteryFilterChip(
    selected: Boolean,
    label: String,
    dotColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else dotColor)
            )
        },
        label = {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = dotColor.copy(alpha = 0.25f),
            selectedLabelColor = Color.White,
            containerColor = Color(0xFF1E1B4B),
            labelColor = Color(0xFFC7D2FE)
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color(0xFF312E81),
            selectedBorderColor = dotColor
        )
    )
}

@Composable
internal fun VocabMasteryCard(
    word: VocabularyWord,
    recent7DayCount: Int,
    onPlay: (slow: Boolean) -> Unit,
    onEdit: () -> Unit,
    onShowHistory: () -> Unit,
    onDrill: () -> Unit
) {
    val status = masteryStatusFor(word.masteryLevel)
    val statusVisuals = statusVisualsFor(status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_card_${word.id}")
            .clickable(onClick = onDrill),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, statusVisuals.accentColor.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(statusVisuals.accentColor)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadgePill(visuals = statusVisuals)

                        if (SpacedRepetitionScheduler.isDueForReview(word)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF881337).copy(alpha = 0.7f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.vocab_due_now_badge),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDA4AF)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF064E3B).copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.vocab_next_interval_format, word.intervalDays),
                                    fontSize = 9.sp,
                                    color = Color(0xFF6EE7B7)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF312E81))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${getFlagForLanguage(word.language)} ${localizedLanguageName(word.language)}",
                                fontSize = 9.sp,
                                color = Color(0xFFA5B4FC)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = word.word,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (word.phonetics.isNotBlank()) {
                        Text(
                            text = word.phonetics,
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = word.translation,
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            for (i in 1..5) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (i <= word.masteryLevel) Color(0xFFFBBF24) else Color(0xFF475569),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.vocab_level_format, word.masteryLevel.coerceIn(1, 5)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0)
                        )
                        Text(
                            text = stringResource(R.string.vocab_accuracy_format, word.pronunciationScore),
                            fontSize = 10.sp,
                            color = statusVisuals.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.vocab_practice_count_format, word.practiceCount),
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                        if (recent7DayCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0C4A6E).copy(alpha = 0.75f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.vocab_weekly_freq_badge, recent7DayCount),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7DD3FC)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("vocab_edit_btn_${word.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_edit_word),
                                tint = Color(0xFFC4B5FD),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onShowHistory,
                            modifier = Modifier.testTag("vocab_history_btn_${word.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = stringResource(R.string.cd_word_history),
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = { onPlay(false) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_play_normal),
                                tint = Color(0xFF818CF8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Button(
                            onClick = onDrill,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_drill_btn_${word.id}"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Text(stringResource(R.string.vocab_btn_drill), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
