package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Visibility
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
import kotlin.random.Random

enum class VocabQuizMode {
    STANDARD,
    LISTENING
}

data class VocabQuizQuestion(
    val word: VocabularyWord,
    val correctOption: String,
    val options: List<String>
)

data class VocabQuizSummary(
    val totalQuestions: Int,
    val correctCount: Int,
    val earnedXp: Int,
    val mode: VocabQuizMode = VocabQuizMode.STANDARD
)

fun buildVocabQuizQuestions(
    words: List<VocabularyWord>,
    maxQuestions: Int = 8,
    random: Random = Random.Default
): List<VocabQuizQuestion> {
    val valid = words.filter { it.word.isNotBlank() && it.translation.isNotBlank() }
    val distinctTranslations = valid.map { it.translation.trim() }.distinctBy { it.lowercase() }
    if (valid.size < 2 || distinctTranslations.size < 2) return emptyList()

    val selected = valid
        .sortedWith(compareBy<VocabularyWord> { it.masteryLevel }.thenBy { it.pronunciationScore })
        .take(maxQuestions.coerceAtLeast(1))
        .shuffled(random)

    return selected.map { target ->
        val correct = target.translation.trim()
        val distractors = distinctTranslations
            .filterNot { it.equals(correct, ignoreCase = true) }
            .shuffled(random)
            .take(3)
        val options = (distractors + correct).shuffled(random)
        VocabQuizQuestion(
            word = target,
            correctOption = correct,
            options = options
        )
    }
}

@Composable
internal fun VocabQuizDialog(
    questions: List<VocabQuizQuestion>,
    playbackSpeed: Float,
    onCycleSpeed: () -> Unit,
    onDismiss: () -> Unit,
    onPlayWord: (VocabularyWord, slow: Boolean) -> Unit,
    onAnswerRecorded: (VocabularyWord, correct: Boolean) -> Unit,
    onQuizCompleted: (VocabQuizSummary) -> Unit,
    mode: VocabQuizMode = VocabQuizMode.STANDARD
) {
    if (questions.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val isListeningMode = mode == VocabQuizMode.LISTENING
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember(currentIndex) { mutableStateOf<String?>(null) }
    var showHint by remember(currentIndex) { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isListeningMode, currentIndex, isCompleted) {
        if (isListeningMode && !isCompleted && currentIndex in questions.indices) {
            onPlayWord(questions[currentIndex].word, false)
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("vocab_quiz_dialog"),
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
                            text = stringResource(
                                if (isListeningMode) R.string.vocab_listening_quiz_title else R.string.vocab_quiz_title
                            ),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (!isCompleted) {
                            Text(
                                text = stringResource(
                                    R.string.vocab_quiz_progress_format,
                                    (currentIndex + 1).coerceAtMost(questions.size),
                                    questions.size
                                ),
                                fontSize = 12.sp,
                                color = Color(0xFFA5B4FC)
                            )
                        }
                    }

                    PlaybackSpeedToggleChip(
                        playbackSpeed = playbackSpeed,
                        onCycleSpeed = onCycleSpeed,
                        testTag = "vocab_quiz_speed_toggle"
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("vocab_quiz_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = Color(0xFFC7D2FE)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val targetProgress = if (isCompleted) 1f else currentIndex.toFloat() / questions.size.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                    label = "vocabQuizProgress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF38BDF8),
                    trackColor = Color(0xFF0F0E26)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isCompleted) {
                    val perCorrectXp = if (isListeningMode) 20 else 15
                    val earnedXp = (correctCount * perCorrectXp) + ((questions.size - correctCount) * 5)
                    val accuracy = (correctCount * 100) / questions.size
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vocab_quiz_complete_view"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFF38BDF8), Color(0xFF4F46E5))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.vocab_quiz_complete_title),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(
                                R.string.vocab_quiz_complete_subtitle,
                                correctCount,
                                questions.size
                            ),
                            fontSize = 13.sp,
                            color = Color(0xFFC7D2FE),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF064E3B))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.vocab_deck_xp_earned, earnedXp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DeckSummaryStatTile(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.vocab_quiz_stat_accuracy),
                                value = stringResource(R.string.percent_format, accuracy),
                                accentColor = Color(0xFF38BDF8)
                            )
                            DeckSummaryStatTile(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.vocab_quiz_stat_correct),
                                value = stringResource(
                                    R.string.league_quest_progress_format,
                                    correctCount,
                                    questions.size
                                ),
                                accentColor = Color(0xFF34D399)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                onQuizCompleted(
                                    VocabQuizSummary(
                                        totalQuestions = questions.size,
                                        correctCount = correctCount,
                                        earnedXp = earnedXp,
                                        mode = mode
                                    )
                                )
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_quiz_done_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Text(stringResource(R.string.vocab_deck_btn_done), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val question = questions[currentIndex]
                    val answered = selectedOption != null
                    val isRight = answered && selectedOption.equals(question.correctOption, ignoreCase = true)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF16133B)),
                        border = BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(
                                    if (isListeningMode) {
                                        R.string.vocab_listening_quiz_prompt
                                    } else {
                                        R.string.vocab_quiz_prompt_meaning
                                    }
                                ),
                                fontSize = 11.sp,
                                color = Color(0xFFA5B4FC),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (!isListeningMode || answered) {
                                Text(
                                    text = question.word.word,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("vocab_quiz_word_text")
                                )
                                if (question.word.phonetics.isNotBlank()) {
                                    Text(
                                        text = question.word.phonetics,
                                        fontSize = 13.sp,
                                        color = Color(0xFFC7D2FE),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF312E81)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Headphones,
                                        contentDescription = null,
                                        tint = Color(0xFF7DD3FC),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                if (showHint) {
                                    Text(
                                        text = question.word.phonetics.ifBlank {
                                            stringResource(R.string.vocab_listening_quiz_hint_chars, question.word.word.length)
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFDE68A),
                                        modifier = Modifier
                                            .padding(top = 8.dp)
                                            .testTag("vocab_listening_hint_text")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onPlayWord(question.word, false) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("vocab_quiz_listen_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (isListeningMode) R.string.vocab_listening_btn_replay else R.string.vocab_btn_listen
                                        ),
                                        fontSize = 12.sp
                                    )
                                }
                                if (isListeningMode) {
                                    OutlinedButton(
                                        onClick = { onPlayWord(question.word, true) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("vocab_quiz_slow_btn"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF6366F1).copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC7D2FE))
                                    ) {
                                        Text(stringResource(R.string.shadowing_speed_slow), fontSize = 11.sp)
                                    }
                                    if (!answered && !showHint) {
                                        OutlinedButton(
                                            onClick = { showHint = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("vocab_quiz_hint_btn"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.7f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFDE68A))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.vocab_listening_btn_hint), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        question.options.forEachIndexed { idx, option ->
                            val isSelected = selectedOption == option
                            val isCorrectChoice = option.equals(question.correctOption, ignoreCase = true)
                            val borderColor = when {
                                answered && isCorrectChoice -> Color(0xFF34D399)
                                answered && isSelected && !isCorrectChoice -> Color(0xFFF43F5E)
                                else -> Color(0xFF312E81)
                            }
                            val containerColor = when {
                                answered && isCorrectChoice -> Color(0xFF064E3B)
                                answered && isSelected && !isCorrectChoice -> Color(0xFF4C0519)
                                else -> Color(0xFF1E1B4B)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!answered) {
                                        selectedOption = option
                                        val correct = option.equals(question.correctOption, ignoreCase = true)
                                        if (correct) correctCount++
                                        onAnswerRecorded(question.word, correct)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("vocab_quiz_option_$idx"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, borderColor),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = containerColor,
                                    contentColor = Color.White
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (answered && isCorrectChoice) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF6EE7B7),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (answered) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isRight) {
                                stringResource(R.string.vocab_quiz_correct)
                            } else {
                                stringResource(R.string.vocab_quiz_wrong_format, question.correctOption)
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRight) Color(0xFF6EE7B7) else Color(0xFFFDA4AF),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (currentIndex + 1 >= questions.size) {
                                    isCompleted = true
                                } else {
                                    currentIndex++
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("vocab_quiz_next_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Text(
                                text = stringResource(R.string.vocab_quiz_btn_next),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
