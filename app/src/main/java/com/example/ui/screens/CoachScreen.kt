package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.AiCoachingMode
import com.example.ai.PronunciationResult
import com.example.audio.SpeechManager
import com.example.ui.EvaluationUiState
import com.example.ui.MainViewModel
import com.example.ui.PracticePhrase
import com.example.ui.components.QuotaExhaustedBanner
import com.example.ui.components.QuotaSoftNudgeBanner
import com.example.ui.components.SmartQuotaRecoveryDialog
import kotlinx.coroutines.delay

internal fun selectNextCoachPhrase(
    phrases: List<PracticePhrase>,
    currentId: String,
    masteredNormalizedTexts: Set<String>
): PracticePhrase? {
    if (phrases.isEmpty()) return null
    val currentIdx = phrases.indexOfFirst { it.id == currentId }
    val orderedCandidates = if (currentIdx >= 0) {
        phrases.drop(currentIdx + 1) + phrases.take(currentIdx)
    } else {
        phrases
    }
    return orderedCandidates.firstOrNull { candidate ->
        candidate.targetText.trim().lowercase() !in masteredNormalizedTexts
    } ?: orderedCandidates.firstOrNull() ?: phrases.first()
}

@Composable
internal fun CoachScreen(
    viewModel: MainViewModel,
    speechManager: SpeechManager,
    hasMicPermission: Boolean,
    shouldShowDonationBanner: Boolean,
    onOpenDonationSheet: () -> Unit,
    onDismissDonationBanner: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onPraiseAndChime: () -> Unit = {},
    onSignInClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val selectedPhrase by viewModel.selectedPhrase.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val evalState by viewModel.evaluationState.collectAsStateWithLifecycle()
    val dailyGoal by viewModel.dailyGoalProgress.collectAsStateWithLifecycle()
    val dailyStreak by viewModel.dailyStreakState.collectAsStateWithLifecycle()
    val customPhrasesAll by viewModel.customPhrasesState.collectAsStateWithLifecycle()
    val localVocabulary by viewModel.localVocabularyState.collectAsStateWithLifecycle()
    val aiSettings by viewModel.aiSettingsState.collectAsStateWithLifecycle()
    val quotaSnapshot by viewModel.quotaState.collectAsStateWithLifecycle()
    val isGeneratingTopicPack by viewModel.isGeneratingTopicPack.collectAsStateWithLifecycle()
    val hasRecordedAudio by speechManager.hasRecordedAudio.collectAsStateWithLifecycle()
    val isPlayingRecording by speechManager.isPlayingRecording.collectAsStateWithLifecycle()
    val isPcmRecording by speechManager.isPcmRecording.collectAsStateWithLifecycle()
    val isListening by speechManager.isListening.collectAsStateWithLifecycle()
    val playbackSpeed by speechManager.playbackSpeed.collectAsStateWithLifecycle()

    var showQuotaRecoveryDialog by remember { mutableStateOf(false) }

    val vocabByNormalizedText = remember(localVocabulary, targetLanguage) {
        localVocabulary
            .filter { it.language.equals(targetLanguage, ignoreCase = true) }
            .associateBy { it.word.trim().lowercase() }
    }
    val masteredNormalizedTexts = remember(vocabByNormalizedText) {
        vocabByNormalizedText
            .filterValues { it.masteryLevel >= 4 }
            .keys
    }

    val customPhrasesForLang = remember(customPhrasesAll, targetLanguage) {
        customPhrasesAll
            .filter { it.language.equals(targetLanguage, ignoreCase = true) }
            .map { entity ->
                PracticePhrase(
                    id = "custom_phrase_${entity.id}",
                    targetText = entity.targetText,
                    phonetic = entity.phonetic.ifBlank { entity.targetText },
                    translation = entity.translation,
                    difficulty = "Custom",
                    accentFocus = entity.accentFocus.ifBlank {
                        context.getString(R.string.coach_default_accent_focus)
                    },
                    accentFocusRes = if (entity.accentFocus.isBlank()) R.string.coach_default_accent_focus else 0
                )
            }
    }
    val builtInPhrases = remember(targetLanguage) { viewModel.getPhrasesForLanguage(targetLanguage) }
    val phrases = remember(customPhrasesForLang, builtInPhrases) {
        customPhrasesForLang + builtInPhrases
    }

    var manualInputText by remember(selectedPhrase.id) { mutableStateOf("") }
    var showManualDialog by remember { mutableStateOf(false) }
    var showDojoBlitzDialog by remember { mutableStateOf(false) }
    var showCustomPhraseDialog by remember { mutableStateOf(false) }
    var showByokQuickDialog by remember { mutableStateOf(false) }
    var isShadowingActive by remember { mutableStateOf(false) }
    var shadowingSlow by remember { mutableStateOf(false) }
    var shadowingIsListeningPhase by remember { mutableStateOf(true) }
    var shadowingProgress by remember { mutableStateOf(0f) }
    var lastCelebratedGoalCount by remember { mutableStateOf(dailyGoal.first) }
    var lastPracticedToday by remember { mutableStateOf(dailyStreak.practicedToday) }
    var showStreakUnlockedBanner by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            isShadowingActive = false
        }
    }

    LaunchedEffect(isListening, isPcmRecording) {
        if (isListening || isPcmRecording) {
            isShadowingActive = false
        }
    }

    LaunchedEffect(isShadowingActive, shadowingSlow, selectedPhrase.id, phrases.size) {
        if (!isShadowingActive || phrases.isEmpty()) {
            shadowingProgress = 0f
            return@LaunchedEffect
        }
        val activePhrase = selectedPhrase
        shadowingIsListeningPhase = true
        shadowingProgress = 0.08f
        speechManager.speak(activePhrase.targetText, targetLanguage, slow = shadowingSlow)
        val speakDurationMs = ((activePhrase.targetText.length * 75L) * if (shadowingSlow) 1.35f else 1.0f)
            .toLong()
            .coerceIn(1800L, 6500L)
        val speakSteps = 10
        for (i in 1..speakSteps) {
            if (!isShadowingActive) return@LaunchedEffect
            delay(speakDurationMs / speakSteps)
            shadowingProgress = (i.toFloat() / speakSteps) * 0.5f
        }
        shadowingIsListeningPhase = false
        val repeatPauseMs = 3200L
        val repeatSteps = 16
        for (i in 1..repeatSteps) {
            if (!isShadowingActive) return@LaunchedEffect
            delay(repeatPauseMs / repeatSteps)
            shadowingProgress = 0.5f + (i.toFloat() / repeatSteps) * 0.5f
        }
        if (isShadowingActive && phrases.isNotEmpty()) {
            val currentIdx = phrases.indexOfFirst { it.id == activePhrase.id }
            val nextPhrase = phrases[(currentIdx + 1).coerceAtLeast(0) % phrases.size]
            viewModel.selectPhrase(nextPhrase)
        }
    }

    LaunchedEffect(dailyGoal.first) {
        if (dailyGoal.first >= dailyGoal.second && lastCelebratedGoalCount < dailyGoal.second) {
            onPraiseAndChime()
        }
        lastCelebratedGoalCount = dailyGoal.first
    }

    LaunchedEffect(dailyStreak.practicedToday) {
        if (dailyStreak.practicedToday && !lastPracticedToday) {
            showStreakUnlockedBanner = true
            onPraiseAndChime()
        }
        lastPracticedToday = dailyStreak.practicedToday
    }

    LaunchedEffect(evalState) {
        val current = evalState
        if (current is EvaluationUiState.Success && current.result.score >= 85) {
            onPraiseAndChime()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (aiSettings.mode == AiCoachingMode.HYBRID_FREE && !quotaSnapshot.isPro) {
            if (quotaSnapshot.remainingEvaluations <= 0) {
                item {
                    QuotaExhaustedBanner(
                        countdownFormatted = quotaSnapshot.resetCountdownFormatted,
                        onOpenRecoverySheet = { showQuotaRecoveryDialog = true }
                    )
                }
            } else if (quotaSnapshot.evaluationUsagePercent >= 0.80f && !quotaSnapshot.ecoLiteMode) {
                item {
                    QuotaSoftNudgeBanner(
                        usagePercent = quotaSnapshot.evaluationUsagePercent,
                        remainingChecks = quotaSnapshot.remainingEvaluations,
                        countdownFormatted = quotaSnapshot.resetCountdownFormatted,
                        ecoLiteActive = quotaSnapshot.ecoLiteMode,
                        onEnableEcoLite = { viewModel.toggleEcoLiteMode(true) },
                        onOpenRecoverySheet = { showQuotaRecoveryDialog = true }
                    )
                }
            }
        }
        item {
            DailyDojoGoalCard(
                doneCount = dailyGoal.first,
                targetCount = dailyGoal.second,
                streakCount = dailyStreak.currentStreak,
                practicedToday = dailyStreak.practicedToday,
                justUnlockedStreak = showStreakUnlockedBanner
            )
        }
        if (shouldShowDonationBanner) {
            item {
                HomeDonationCompactBanner(
                    onSupportClick = onOpenDonationSheet,
                    onDismissClick = onDismissDonationBanner
                )
            }
        }
        // Phrase Selection Carousel + Mastery Badges + Custom Phrase + Dojo Blitz Quick Launch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.coach_practice_phrases),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFA5B4FC)
                )
                OutlinedButton(
                    onClick = { showDojoBlitzDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dojo_blitz_launch_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.coach_dojo_blitz_btn),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "add_custom_phrase_chip") {
                    OutlinedButton(
                        onClick = { showCustomPhraseDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_custom_phrase_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF34D399))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.custom_phrase_btn),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(phrases, key = { it.id }) { phrase ->
                    val isSelected = phrase.id == selectedPhrase.id
                    val isCustom = phrase.id.startsWith("custom_phrase_")
                    val trackedWord = vocabByNormalizedText[phrase.targetText.trim().lowercase()]
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectPhrase(phrase) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        leadingIcon = if (trackedWord != null) {
                            {
                                Icon(
                                    imageVector = if (trackedWord.masteryLevel >= 4) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.Star
                                    },
                                    contentDescription = null,
                                    tint = if (trackedWord.masteryLevel >= 4) {
                                        Color(0xFF34D399)
                                    } else {
                                        Color(0xFFFBBF24)
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = phrase.targetText.take(18) + if (phrase.targetText.length > 18) "..." else "",
                                fontSize = 12.sp
                            )
                        },
                        trailingIcon = if (isCustom && isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_cancel),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable {
                                            phrase.id.removePrefix("custom_phrase_").toIntOrNull()?.let { id ->
                                                viewModel.deleteCustomPhrase(id)
                                            }
                                        }
                                )
                            }
                        } else null,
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

        // Target Phrase Card with Mastery Status Pill, Slow Audio & Focus
        item {
            val activeTrackedWord = vocabByNormalizedText[selectedPhrase.targetText.trim().lowercase()]
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, Color(0xFF312E81))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF312E81))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = localizedDifficultyName(selectedPhrase.difficulty),
                                    fontSize = 11.sp,
                                    color = Color(0xFFA5B4FC),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (activeTrackedWord != null) {
                                val isMastered = activeTrackedWord.masteryLevel >= 4
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isMastered) Color(0xFF064E3B) else Color(0xFF312E81))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("coach_active_phrase_mastery")
                                ) {
                                    Icon(
                                        imageVector = if (isMastered) Icons.Default.CheckCircle else Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (isMastered) Color(0xFF34D399) else Color(0xFFFBBF24),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isMastered) {
                                            stringResource(R.string.coach_phrase_mastered_badge)
                                        } else {
                                            stringResource(
                                                R.string.coach_phrase_progress_badge,
                                                activeTrackedWord.masteryLevel,
                                                activeTrackedWord.pronunciationScore
                                            )
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMastered) Color(0xFF6EE7B7) else Color(0xFFFDE68A)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaybackSpeedToggleChip(
                                playbackSpeed = playbackSpeed,
                                onCycleSpeed = { speechManager.cyclePlaybackSpeed() },
                                testTag = "coach_speed_toggle"
                            )

                            // Normal Audio Playback
                            IconButton(
                                onClick = {
                                    speechManager.speak(selectedPhrase.targetText, targetLanguage, slow = false)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF312E81)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_normal_speed),
                                        tint = Color(0xFF818CF8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Slow Speed (0.72x) for accent clarity
                            IconButton(
                                onClick = {
                                    speechManager.speak(selectedPhrase.targetText, targetLanguage, slow = true)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF312E81)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SlowMotionVideo,
                                        contentDescription = stringResource(R.string.cd_slow_speed),
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = selectedPhrase,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 })
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "selectedPhraseTransition"
                    ) { phrase ->
                        Column {
                            Text(
                                text = phrase.targetText,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )

                            Text(
                                text = phrase.phonetic,
                                fontSize = 14.sp,
                                color = Color(0xFFA5B4FC),
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            Text(
                                text = if (phrase.translationRes != 0) {
                                    stringResource(phrase.translationRes)
                                } else {
                                    phrase.translation
                                },
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val focusLabel = if (phrase.accentFocusRes != 0) {
                                    stringResource(phrase.accentFocusRes)
                                } else {
                                    phrase.accentFocus
                                }
                                Text(
                                    text = stringResource(R.string.coach_focus_format, focusLabel),
                                    fontSize = 12.sp,
                                    color = Color(0xFFFCD34D)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hands-Free Commuter Shadowing Loop
        item {
            ShadowingModeControlBar(
                isActive = isShadowingActive,
                isSlow = shadowingSlow,
                stepLabel = stringResource(
                    if (shadowingIsListeningPhase) R.string.shadowing_step_listening
                    else R.string.shadowing_step_repeat
                ),
                stepProgress = shadowingProgress,
                onToggleActive = {
                    if (isShadowingActive) {
                        isShadowingActive = false
                        speechManager.stopSpeaking()
                    } else {
                        isShadowingActive = true
                    }
                },
                onToggleSlow = { shadowingSlow = !shadowingSlow }
            )
        }

        // Dedicated Pronunciation Coach Component: Live Canvas Waveform Visualizer & Audio Capture
        item {
            PronunciationCoachPanel(
                speechManager = speechManager,
                targetLanguage = targetLanguage,
                targetPhrase = selectedPhrase.targetText,
                hasMicPermission = hasMicPermission,
                onRequestMicPermission = onRequestMicPermission,
                onOpenManualInput = { showManualDialog = true },
                onTranscriptReady = { resultText, contour ->
                    viewModel.evaluateSpeech(selectedPhrase.targetText, resultText, contour)
                }
            )
        }

        // Evaluation Results Pane with Animated Entrance
        item {
            AnimatedVisibility(
                visible = evalState !is EvaluationUiState.Idle,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                when (evalState) {
                    is EvaluationUiState.Evaluating -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color(0xFF818CF8),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.coach_evaluating),
                                    color = Color(0xFFA5B4FC),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    is EvaluationUiState.Success -> {
                        val result = (evalState as EvaluationUiState.Success).result
                        val showPostOpSupport = remember(result) {
                            viewModel.canShowPostOperationSupportCard(result.score)
                        }
                        val nextPhrase = remember(phrases, selectedPhrase.id, masteredNormalizedTexts) {
                            selectNextCoachPhrase(phrases, selectedPhrase.id, masteredNormalizedTexts)
                        }
                        PronunciationResultCard(
                            result = result,
                            hasRecordedAudio = hasRecordedAudio,
                            isPlayingRecording = isPlayingRecording,
                            onPlayMine = { speechManager.togglePlayRecordedAudio() },
                            onPlaySensei = { speechManager.speak(selectedPhrase.targetText, targetLanguage, false) },
                            onShareCard = {
                                viewModel.sharePronunciationMilestone(
                                    phraseText = selectedPhrase.targetText,
                                    phoneticText = selectedPhrase.phonetic,
                                    score = result.score
                                )
                            },
                            onNextPhrase = if (nextPhrase != null && nextPhrase.id != selectedPhrase.id) {
                                { viewModel.selectPhrase(nextPhrase) }
                            } else null,
                            showSupportMicroFooter = showPostOpSupport,
                            onSupportClick = onOpenDonationSheet,
                            onUnlockByokClick = if (!aiSettings.hasByokKey) {
                                { showByokQuickDialog = true }
                            } else null,
                            onSave = {
                                viewModel.saveEvaluatedPhraseToVocab(
                                    phrase = selectedPhrase,
                                    phoneticBreakdown = result.phoneticBreakdown,
                                    score = result.score
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_saved_vocab_firestore),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                    is EvaluationUiState.Error -> {
                        val msg = (evalState as EvaluationUiState.Error).message
                        Text(
                            text = stringResource(R.string.coach_eval_note_format, msg),
                            color = Color(0xFFF87171),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    EvaluationUiState.Idle -> {}
                }
            }
        }
    }

    // Manual input dialog
    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text(stringResource(R.string.manual_dialog_title), color = Color.White) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.manual_dialog_desc),
                        fontSize = 12.sp,
                        color = Color(0xFFA5B4FC)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualInputText,
                        onValueChange = { manualInputText = it },
                        placeholder = { Text(selectedPhrase.targetText) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = manualInputText.isNotBlank(),
                    onClick = {
                        val toSend = manualInputText.trim()
                        if (toSend.isNotEmpty()) {
                            showManualDialog = false
                            manualInputText = ""
                            viewModel.evaluateSpeech(selectedPhrase.targetText, toSend, speechManager.lastUserPitchContour.value)
                        }
                    }
                ) {
                    Text(stringResource(R.string.btn_analyze))
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
            containerColor = Color(0xFF1E1B4B)
        )
    }

    if (showCustomPhraseDialog) {
        CustomPhraseDialog(
            language = targetLanguage,
            isGeneratingTopicPack = isGeneratingTopicPack,
            onGenerateTopicPack = { topic ->
                viewModel.generateTopicLessonPack(topic) {
                    showCustomPhraseDialog = false
                }
            },
            onSave = { target, phonetic, translation, focus ->
                viewModel.addCustomPhrase(targetLanguage, target, phonetic, translation, focus)
                showCustomPhraseDialog = false
            },
            onDismiss = { showCustomPhraseDialog = false }
        )
    }

    if (showByokQuickDialog) {
        ByokQuickSetupDialog(
            onSaveByokKey = { key ->
                viewModel.saveByokApiKey(key)
            },
            onDismiss = { showByokQuickDialog = false }
        )
    }

    if (showDojoBlitzDialog) {
        DojoBlitzGameDialog(
            language = targetLanguage,
            phrases = phrases,
            speechManager = speechManager,
            hasMicPermission = hasMicPermission,
            onRequestMicPermission = onRequestMicPermission,
            onPraiseSensei = onPraiseAndChime,
            onGameFinished = { pointsEarned, phrasesCleared ->
                viewModel.completeDojoBlitzSession(pointsEarned, phrasesCleared)
            },
            onDismiss = { showDojoBlitzDialog = false }
        )
    }

    if (showQuotaRecoveryDialog) {
        SmartQuotaRecoveryDialog(
            snapshot = quotaSnapshot,
            onClaimGraceCredits = { viewModel.claimGraceCredits() },
            onEnableEcoLite = {
                viewModel.toggleEcoLiteMode(true)
                showQuotaRecoveryDialog = false
            },
            onUseLocalSensei = {
                viewModel.setAiCoachingMode(AiCoachingMode.LOCAL_OFFLINE_ONLY)
                showQuotaRecoveryDialog = false
            },
            onDismiss = { showQuotaRecoveryDialog = false },
            onSignInUnlock = onSignInClick
        )
    }
}


