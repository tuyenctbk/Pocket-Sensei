package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyWord
import com.example.data.local.WordPracticeFrequency

data class ReviewDeckSummary(
    val totalReviewed: Int,
    val rememberedCount: Int,
    val needsPracticeCount: Int,
    val earnedXp: Int
)

fun buildDailyReviewQueue(
    words: List<VocabularyWord>,
    nowMs: Long = System.currentTimeMillis(),
    maxCards: Int = 10
): List<VocabularyWord> {
    if (words.isEmpty()) return emptyList()
    val dueWords = words
        .filter { SpacedRepetitionScheduler.isDueForReview(it, nowMs) }
        .sortedWith(
            compareBy<VocabularyWord> { it.nextReviewAt }
                .thenBy { it.masteryLevel }
                .thenBy { it.pronunciationScore }
        )
    if (dueWords.isNotEmpty()) {
        return dueWords.take(maxCards.coerceAtLeast(1))
    }
    return words
        .sortedWith(
            compareBy<VocabularyWord> { it.masteryLevel }
                .thenBy { it.lastPracticedAt }
                .thenBy { it.pronunciationScore }
        )
        .take(minOf(5, maxCards.coerceAtLeast(1)))
}

@Composable
fun DailyReviewDeckDialog(
    queue: List<VocabularyWord>,
    weeklyPracticeByWordId: Map<Int, WordPracticeFrequency>,
    playbackSpeed: Float = 1.0f,
    onCycleSpeed: () -> Unit = {},
    onDismiss: () -> Unit,
    onPlayWord: (VocabularyWord, slow: Boolean) -> Unit,
    onReviewCard: (VocabularyWord, remembered: Boolean) -> Unit,
    onOpenInCoach: (VocabularyWord) -> Unit,
    onDeckCompleted: (ReviewDeckSummary) -> Unit
) {
    if (queue.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val snapshotQueue = remember(queue.map { it.id }) { queue }
    var currentIndex by remember { mutableIntStateOf(0) }
    var rememberedCount by remember { mutableIntStateOf(0) }
    var needsPracticeCount by remember { mutableIntStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("daily_review_deck_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141233),
            border = BorderStroke(1.dp, Color(0xFF312E81)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1E1B4B), Color(0xFF100E28))
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vocab_deck_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (!isCompleted) {
                            Text(
                                text = stringResource(
                                    R.string.vocab_deck_progress_format,
                                    (currentIndex + 1).coerceAtMost(snapshotQueue.size),
                                    snapshotQueue.size
                                ),
                                fontSize = 12.sp,
                                color = Color(0xFFA5B4FC)
                            )
                        }
                    }

                    PlaybackSpeedToggleChip(
                        playbackSpeed = playbackSpeed,
                        onCycleSpeed = onCycleSpeed,
                        testTag = "daily_review_speed_toggle"
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("daily_review_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = Color(0xFFC7D2FE)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val targetProgress = if (isCompleted) 1f else currentIndex.toFloat() / snapshotQueue.size.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                    label = "dailyDeckProgress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF34D399),
                    trackColor = Color(0xFF0F0E26)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isCompleted) {
                    val totalReviewed = rememberedCount + needsPracticeCount
                    val earnedXp = (rememberedCount * 15) + (needsPracticeCount * 5)
                    DailyReviewCompletionView(
                        summary = ReviewDeckSummary(
                            totalReviewed = totalReviewed,
                            rememberedCount = rememberedCount,
                            needsPracticeCount = needsPracticeCount,
                            earnedXp = earnedXp
                        ),
                        onDone = {
                            onDeckCompleted(
                                ReviewDeckSummary(
                                    totalReviewed = totalReviewed,
                                    rememberedCount = rememberedCount,
                                    needsPracticeCount = needsPracticeCount,
                                    earnedXp = earnedXp
                                )
                            )
                            onDismiss()
                        }
                    )
                } else {
                    val activeWord = snapshotQueue[currentIndex]
                    val weeklyFreq = weeklyPracticeByWordId[activeWord.id]

                    AnimatedContent(
                        targetState = activeWord,
                        transitionSpec = {
                            (slideInHorizontally { it / 3 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut(tween(180)))
                        },
                        label = "deckCardTransition"
                    ) { cardWord ->
                        DailyReviewCardStage(
                            word = cardWord,
                            recent7DayCount = weeklyFreq?.recentPracticeCount ?: 0,
                            onPlay = { slow -> onPlayWord(cardWord, slow) },
                            onRate = { remembered ->
                                onReviewCard(cardWord, remembered)
                                if (remembered) rememberedCount++ else needsPracticeCount++
                                if (currentIndex + 1 >= snapshotQueue.size) {
                                    isCompleted = true
                                } else {
                                    currentIndex++
                                }
                            },
                            onPracticeInCoach = {
                                onDismiss()
                                onOpenInCoach(cardWord)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyReviewCardStage(
    word: VocabularyWord,
    recent7DayCount: Int,
    onPlay: (slow: Boolean) -> Unit,
    onRate: (remembered: Boolean) -> Unit,
    onPracticeInCoach: () -> Unit
) {
    var isFlipped by remember(word.id) { mutableStateOf(false) }
    val nextRememberedSchedule = remember(word.id, word.masteryLevel, word.intervalDays) {
        SpacedRepetitionScheduler.computeNextSchedule(
            currentMastery = word.masteryLevel,
            currentIntervalDays = word.intervalDays,
            remembered = true
        )
    }
    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "deckCardFlip"
    )
    val showBack = flipRotation >= 90f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 210.dp)
                .graphicsLayer {
                    rotationY = flipRotation
                    cameraDistance = 12f * density
                }
                .testTag("daily_review_flip_card")
                .clickable { isFlipped = !isFlipped },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (showBack) Color(0xFF1A1748) else Color(0xFF16133B)
            ),
            border = BorderStroke(
                width = if (showBack) 1.5.dp else 1.dp,
                color = if (showBack) Color(0xFFFBBF24) else Color(0xFF4F46E5)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = if (showBack) 180f else 0f }
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF312E81))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${getFlagForLanguage(word.language)} ${localizedLanguageName(word.language)}",
                            fontSize = 11.sp,
                            color = Color(0xFFC7D2FE)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.vocab_practice_count_format, word.practiceCount),
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    if (recent7DayCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0C4A6E))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.vocab_weekly_freq_badge, recent7DayCount),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7DD3FC)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = word.word,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (word.phonetics.isNotBlank()) {
                    Text(
                        text = word.phonetics,
                        fontSize = 14.sp,
                        color = Color(0xFFA5B4FC),
                        modifier = Modifier.padding(top = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (showBack) {
                    Text(
                        text = stringResource(R.string.vocab_meaning_label),
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = word.translation,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCD34D),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.vocab_tap_to_reveal),
                        fontSize = 12.sp,
                        color = Color(0xFF818CF8)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (i in 1..5) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (i <= word.masteryLevel) Color(0xFFFBBF24) else Color(0xFF475569),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onPlay(false) },
                modifier = Modifier.minimumInteractiveComponentSize(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vocab_btn_listen), fontSize = 12.sp)
            }

            Button(
                onClick = { onPlay(true) },
                modifier = Modifier.minimumInteractiveComponentSize(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vocab_btn_slow), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.vocab_next_review_hint_format, nextRememberedSchedule.nextIntervalDays),
            fontSize = 11.sp,
            color = Color(0xFF6EE7B7),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onRate(false) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("daily_review_repeat_btn"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Color(0xFFF59E0B)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.vocab_btn_repeat),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = { onRate(true) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("daily_review_got_it_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981),
                    contentColor = Color(0xFF042F2E)
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.vocab_btn_got_it),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(
            onClick = onPracticeInCoach,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("daily_review_coach_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = Color(0xFFA5B4FC),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.vocab_btn_practice_coach),
                fontSize = 12.sp,
                color = Color(0xFFA5B4FC)
            )
        }
    }
}

@Composable
private fun DailyReviewCompletionView(
    summary: ReviewDeckSummary,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("daily_review_complete_view"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(colors = listOf(Color(0xFFFBBF24), Color(0xFFD97706)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = Color(0xFF1E1B4B),
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.vocab_deck_complete_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(
                R.string.vocab_deck_complete_subtitle,
                summary.totalReviewed,
                summary.rememberedCount
            ),
            fontSize = 13.sp,
            color = Color(0xFFC7D2FE),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF064E3B))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(R.string.vocab_deck_xp_earned, summary.earnedXp),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF6EE7B7)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DeckSummaryStatTile(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.vocab_deck_stat_remembered),
                value = summary.rememberedCount.toString(),
                accentColor = Color(0xFF34D399)
            )
            DeckSummaryStatTile(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.vocab_deck_stat_needs_work),
                value = summary.needsPracticeCount.toString(),
                accentColor = Color(0xFFF59E0B)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("daily_review_done_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
        ) {
            Text(
                text = stringResource(R.string.vocab_deck_btn_done),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun DeckSummaryStatTile(
    modifier: Modifier,
    label: String,
    value: String,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
