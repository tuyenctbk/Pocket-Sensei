package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.local.VocabularyWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

enum class AudioPlaylistPhase {
    LISTENING,
    RECALL_PAUSE,
    MEANING_REVEAL
}

fun buildHandsFreeQueue(
    words: List<VocabularyWord>,
    shuffle: Boolean = false
): List<VocabularyWord> {
    val clean = words.filter { it.word.isNotBlank() }
    val prioritized = clean.sortedWith(
        compareBy<VocabularyWord> { it.masteryLevel }
            .thenBy { it.pronunciationScore }
            .thenBy { it.lastPracticedAt }
    )
    return if (shuffle) prioritized.shuffled() else prioritized
}

@Composable
internal fun VocabHandsFreeAudioDialog(
    initialWords: List<VocabularyWord>,
    playbackSpeed: Float,
    speakingEpoch: Long,
    onCycleSpeed: () -> Unit,
    onPlayWord: (VocabularyWord, slow: Boolean) -> Unit,
    onStopAudio: () -> Unit,
    onSessionCompleted: (listenedCount: Int, earnedXp: Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (initialWords.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    var shuffleEnabled by remember { mutableStateOf(false) }
    var loopEnabled by remember { mutableStateOf(true) }
    var repeatSlow by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var playCycle by remember { mutableIntStateOf(0) }
    var listenedCount by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(AudioPlaylistPhase.LISTENING) }
    var latestEpoch by remember { mutableLongStateOf(speakingEpoch) }
    var reportedCompletion by remember { mutableStateOf(false) }

    val queue = remember(initialWords, shuffleEnabled) {
        buildHandsFreeQueue(initialWords, shuffle = shuffleEnabled)
    }

    LaunchedEffect(speakingEpoch) {
        latestEpoch = speakingEpoch
    }

    fun finishAndDismiss() {
        onStopAudio()
        if (!reportedCompletion && listenedCount > 0) {
            reportedCompletion = true
            val xp = (listenedCount * 5).coerceAtMost(50)
            onSessionCompleted(listenedCount, xp)
        }
        onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopAudio()
        }
    }

    BackHandler { finishAndDismiss() }

    val currentLoopEnabled by rememberUpdatedState(loopEnabled)

    val safeIndex = currentIndex.coerceIn(0, queue.lastIndex)
    val currentWord = queue[safeIndex]

    LaunchedEffect(isPlaying, safeIndex, queue, repeatSlow, playCycle) {
        if (!isPlaying) return@LaunchedEffect

        // Beat 1: Play word at chosen speed
        phase = AudioPlaylistPhase.LISTENING
        val startEpoch1 = latestEpoch
        onPlayWord(currentWord, false)
        withTimeoutOrNull(6500L) {
            snapshotFlow { latestEpoch }.first { it > startEpoch1 }
        }
        delay(400L)

        // Beat 2: Recall pause before revealing translation
        phase = AudioPlaylistPhase.RECALL_PAUSE
        delay(1800L)

        // Beat 3: Reveal meaning & optionally repeat slowly
        phase = AudioPlaylistPhase.MEANING_REVEAL
        if (repeatSlow) {
            val startEpoch2 = latestEpoch
            onPlayWord(currentWord, true)
            withTimeoutOrNull(7500L) {
                snapshotFlow { latestEpoch }.first { it > startEpoch2 }
            }
        }
        delay(2200L)

        listenedCount++

        if (safeIndex + 1 < queue.size) {
            currentIndex = safeIndex + 1
            playCycle++
        } else if (currentLoopEnabled) {
            currentIndex = 0
            playCycle++
        } else {
            isPlaying = false
        }
    }

    Dialog(
        onDismissRequest = { finishAndDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("hands_free_audio_dialog"),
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
                            colors = listOf(Color(0xFF1E1B4B), Color(0xFF0E0C24))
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
                            text = stringResource(R.string.hands_free_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.hands_free_progress_format,
                                safeIndex + 1,
                                queue.size
                            ),
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC)
                        )
                    }

                    PlaybackSpeedToggleChip(
                        playbackSpeed = playbackSpeed,
                        onCycleSpeed = onCycleSpeed,
                        testTag = "hands_free_speed_toggle"
                    )

                    IconButton(
                        onClick = { finishAndDismiss() },
                        modifier = Modifier.testTag("hands_free_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = Color(0xFFC7D2FE)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val targetProgress = (safeIndex + 1).toFloat() / queue.size.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                    label = "handsFreeProgress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF34D399),
                    trackColor = Color(0xFF0F0E26)
                )

                Spacer(modifier = Modifier.height(16.dp))

                val phaseLabelRes = when {
                    !isPlaying -> R.string.hands_free_phase_paused
                    phase == AudioPlaylistPhase.LISTENING -> R.string.hands_free_phase_listening
                    phase == AudioPlaylistPhase.RECALL_PAUSE -> R.string.hands_free_phase_recall
                    else -> R.string.hands_free_phase_meaning
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF16133B)),
                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF064E3B))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(phaseLabelRes),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = currentWord.word,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        if (currentWord.phonetics.isNotBlank()) {
                            Text(
                                text = currentWord.phonetics,
                                fontSize = 13.sp,
                                color = Color(0xFFA5B4FC),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedVisibility(visible = phase == AudioPlaylistPhase.MEANING_REVEAL || !isPlaying) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = currentWord.translation,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (phase != AudioPlaylistPhase.MEANING_REVEAL && isPlaying) {
                            Text(
                                text = stringResource(R.string.hands_free_recall_hint),
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Transport Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onStopAudio()
                            currentIndex = if (safeIndex > 0) safeIndex - 1 else queue.lastIndex
                            playCycle++
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF232052))
                            .testTag("hands_free_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.hands_free_cd_prev),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                isPlaying = false
                                onStopAudio()
                            } else {
                                isPlaying = true
                            }
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF34D399), Color(0xFF059669))
                                )
                            )
                            .testTag("hands_free_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.hands_free_cd_pause else R.string.hands_free_cd_play
                            ),
                            tint = Color(0xFF042F2E),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onStopAudio()
                            listenedCount++
                            currentIndex = (safeIndex + 1) % queue.size
                            playCycle++
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF232052))
                            .testTag("hands_free_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.hands_free_cd_next),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode toggles (horizontally scrollable for long localized labels)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    item {
                        FilterChip(
                            selected = repeatSlow,
                            onClick = { repeatSlow = !repeatSlow },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hands_free_repeat_toggle"),
                            label = {
                                Text(stringResource(R.string.hands_free_opt_repeat_slow), fontSize = 11.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF312E81),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF141233),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = loopEnabled,
                            onClick = { loopEnabled = !loopEnabled },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hands_free_loop_toggle"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(stringResource(R.string.hands_free_opt_loop), fontSize = 11.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF312E81),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF141233),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = shuffleEnabled,
                            onClick = {
                                shuffleEnabled = !shuffleEnabled
                                currentIndex = 0
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hands_free_shuffle_toggle"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(stringResource(R.string.hands_free_opt_shuffle), fontSize = 11.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF312E81),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF141233),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.hands_free_listened_count, listenedCount),
                    fontSize = 11.sp,
                    color = Color(0xFFA5B4FC)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { finishAndDismiss() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("hands_free_done_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Text(stringResource(R.string.vocab_deck_btn_done), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
