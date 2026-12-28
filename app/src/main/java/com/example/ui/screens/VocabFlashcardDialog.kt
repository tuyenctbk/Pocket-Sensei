package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyWord

@Composable
internal fun VocabularyWordFlashcardDialog(
    word: VocabularyWord,
    playbackSpeed: Float = 1.0f,
    onCycleSpeed: () -> Unit = {},
    onDismiss: () -> Unit,
    onPlay: (slow: Boolean) -> Unit,
    onNeedsPractice: () -> Unit,
    onGotIt: () -> Unit,
    onOpenInCoach: () -> Unit
) {
    var isFlipped by remember(word.id, word.word) { mutableStateOf(false) }
    val visuals = statusVisualsFor(masteryStatusFor(word.masteryLevel))
    val nextRememberedSchedule = remember(word.masteryLevel, word.intervalDays) {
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
        label = "flashcardFlipRotation"
    )
    val showBackContent = flipRotation >= 90f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vocab_flashcard_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                StatusBadgePill(visuals = visuals)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = flipRotation
                            cameraDistance = 12f * density
                        }
                        .clickable { isFlipped = !isFlipped },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (showBackContent) Color(0xFF1A1748) else Color(0xFF141233)
                    ),
                    border = BorderStroke(
                        width = if (showBackContent) 1.5.dp else 1.dp,
                        color = if (showBackContent) Color(0xFFFBBF24) else Color(0xFF4F46E5)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = if (showBackContent) 180f else 0f
                            }
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${getFlagForLanguage(word.language)} ${localizedLanguageName(word.language)}",
                            fontSize = 11.sp,
                            color = Color(0xFFA5B4FC)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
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
                                modifier = Modifier.padding(top = 4.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (showBackContent) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.vocab_meaning_label),
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = word.translation,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFCD34D),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.vocab_tap_to_reveal),
                                fontSize = 11.sp,
                                color = Color(0xFF818CF8)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPlay(false) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.vocab_btn_listen), fontSize = 12.sp)
                    }

                    Button(
                        onClick = { onPlay(true) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.vocab_btn_slow), fontSize = 12.sp)
                    }

                    PlaybackSpeedToggleChip(
                        playbackSpeed = playbackSpeed,
                        onCycleSpeed = onCycleSpeed,
                        testTag = "flashcard_speed_toggle"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.vocab_next_review_hint_format, nextRememberedSchedule.nextIntervalDays),
                    fontSize = 10.sp,
                    color = Color(0xFF6EE7B7)
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onNeedsPractice,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flashcard_repeat_btn"),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                ) {
                    Text(stringResource(R.string.vocab_btn_repeat), fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onGotIt,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flashcard_got_it_btn"),
                    border = BorderStroke(1.dp, Color(0xFF34D399)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF34D399))
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.vocab_btn_got_it), fontSize = 11.sp)
                }

                Button(
                    onClick = onOpenInCoach,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("flashcard_coach_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Text(stringResource(R.string.vocab_btn_practice_coach), fontSize = 11.sp)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.btn_close))
            }
        },
        containerColor = Color(0xFF1E1B4B)
    )
}
