package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.SpeechManager
import com.example.ui.DialogMessage
import com.example.ui.LearningTab
import com.example.ui.MainViewModel
import com.example.ui.RoleplayScenario
import com.example.ui.RoleplaySessionRecap
import com.example.ui.RoleplayUiState
import kotlinx.coroutines.delay

@Composable
internal fun RoleplayScreen(
    viewModel: MainViewModel,
    speechManager: SpeechManager,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit
) {
    val selectedScenario by viewModel.selectedScenario.collectAsStateWithLifecycle()
    val dialogMessages by viewModel.dialogMessages.collectAsStateWithLifecycle()
    val suggestedReplies by viewModel.suggestedReplies.collectAsStateWithLifecycle()
    val roleplayState by viewModel.roleplayUiState.collectAsStateWithLifecycle()
    val isListening by speechManager.isListening.collectAsStateWithLifecycle()
    val speakingEpoch by speechManager.speakingEpoch.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val customScenarios by viewModel.customScenariosState.collectAsStateWithLifecycle()
    val isGeneratingTopicPack by viewModel.isGeneratingTopicPack.collectAsStateWithLifecycle()
    val localVocabulary by viewModel.localVocabularyState.collectAsStateWithLifecycle()
    val sessionRecap by viewModel.roleplaySessionRecap.collectAsStateWithLifecycle()
    val userTurnsCount = remember(dialogMessages) { dialogMessages.count { it.isUser } }

    val savedWordsForScenario = remember(localVocabulary, selectedScenario.language) {
        localVocabulary
            .filter { it.language.equals(selectedScenario.language, ignoreCase = true) }
            .map { it.word.trim().lowercase() }
            .toSet()
    }

    val mappedCustomScenarios = remember(customScenarios) {
        customScenarios.map { entity ->
            RoleplayScenario(
                id = "custom_sc_${entity.id}",
                title = entity.title,
                language = entity.language,
                description = "",
                senseiRole = entity.senseiRole,
                userRole = entity.userRole,
                initialMessage = entity.openingLine,
                initialPhonetic = "",
                initialTranslation = ""
            )
        }
    }
    val allScenarios = remember(mappedCustomScenarios) {
        mappedCustomScenarios + MainViewModel.defaultScenarios
    }

    var manualInput by remember(selectedScenario.id) { mutableStateOf("") }
    var showCreateScenarioDialog by remember { mutableStateOf(false) }
    var isLiveVoiceCallActive by remember { mutableStateOf(false) }
    var lastSpokenMsgId by remember(selectedScenario.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        onDispose {
            isLiveVoiceCallActive = false
        }
    }

    // Auto-scroll to bottom of conversation
    LaunchedEffect(dialogMessages.size) {
        if (dialogMessages.isNotEmpty()) {
            listState.animateScrollToItem(dialogMessages.size - 1)
        }
    }

    // Hands-Free Live Voice Call: Auto-speak Sensei's latest reply
    LaunchedEffect(dialogMessages.size, isLiveVoiceCallActive) {
        if (!isLiveVoiceCallActive || dialogMessages.isEmpty()) return@LaunchedEffect
        val latest = dialogMessages.last()
        if (!latest.isUser && latest.id != lastSpokenMsgId) {
            lastSpokenMsgId = latest.id
            speechManager.speak(latest.text, selectedScenario.language, slow = false)
        }
    }

    // Hands-Free Live Voice Call: Auto-start listening after Sensei finishes speaking
    LaunchedEffect(speakingEpoch, isLiveVoiceCallActive) {
        if (!isLiveVoiceCallActive || speakingEpoch == 0L) return@LaunchedEffect
        delay(650L)
        if (isLiveVoiceCallActive && hasMicPermission && !isListening && roleplayState !is RoleplayUiState.Thinking) {
            speechManager.startListening(selectedScenario.language) { spoken ->
                viewModel.sendRoleplayMessage(spoken)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Scenario Selection Header & Action Controls
        Text(
            text = stringResource(R.string.roleplay_scenarios_title),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFA5B4FC),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "live_voice") {
                FilterChip(
                    selected = isLiveVoiceCallActive,
                    onClick = {
                        if (!hasMicPermission && !isLiveVoiceCallActive) {
                            onRequestMicPermission()
                        } else {
                            isLiveVoiceCallActive = !isLiveVoiceCallActive
                            if (!isLiveVoiceCallActive) {
                                speechManager.stopSpeaking()
                                speechManager.stopListening()
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("roleplay_live_voice_toggle"),
                    leadingIcon = {
                        Icon(
                            imageVector = if (isLiveVoiceCallActive) Icons.Default.GraphicEq else Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(
                                if (isLiveVoiceCallActive) R.string.roleplay_live_call_active else R.string.roleplay_live_call_start
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF0284C7),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF1E1B4B),
                        labelColor = Color(0xFF7DD3FC)
                    )
                )
            }
            if (userTurnsCount >= 1) {
                item(key = "finish_recap") {
                    OutlinedButton(
                        onClick = {
                            isLiveVoiceCallActive = false
                            speechManager.stopSpeaking()
                            speechManager.stopListening()
                            viewModel.finishRoleplaySession()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("roleplay_finish_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.roleplay_btn_finish),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            item(key = "custom_scenario") {
                OutlinedButton(
                    onClick = { showCreateScenarioDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("create_custom_scenario_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF34D399))
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.custom_scenario_btn),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allScenarios, key = { it.id }) { scenario ->
                val isSelected = scenario.id == selectedScenario.id
                val isCustom = scenario.id.startsWith("custom_sc_")
                val scenarioTitle = if (scenario.titleRes != 0) {
                    stringResource(scenario.titleRes)
                } else {
                    scenario.title
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectScenario(scenario) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    label = { Text("${getFlagForLanguage(scenario.language)} $scenarioTitle", fontSize = 12.sp) },
                    trailingIcon = if (isCustom && isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.btn_cancel),
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable {
                                        scenario.id.removePrefix("custom_sc_").toIntOrNull()?.let { id ->
                                            viewModel.deleteCustomScenario(id)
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

        Spacer(modifier = Modifier.height(10.dp))

        // Dialog Bubbles List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(dialogMessages, key = { it.id }) { msg ->
                val isSaved = !msg.isUser && savedWordsForScenario.contains(msg.text.trim().lowercase())
                DialogBubble(
                    message = msg,
                    isSavedInVocab = isSaved,
                    onPlayAudio = { slow ->
                        speechManager.speak(msg.text, selectedScenario.language, slow = slow)
                    },
                    onSaveToVocab = { resolvedTranslation ->
                        viewModel.saveRoleplayPhraseToVocab(
                            word = msg.text,
                            phonetic = msg.phonetic,
                            translation = resolvedTranslation,
                            language = selectedScenario.language
                        )
                    },
                    onPracticeInCoach = { resolvedTranslation ->
                        isLiveVoiceCallActive = false
                        speechManager.stopSpeaking()
                        speechManager.stopListening()
                        viewModel.practiceRoleplayPhraseInCoach(
                            word = msg.text,
                            phonetic = msg.phonetic,
                            translation = resolvedTranslation,
                            language = selectedScenario.language
                        )
                    }
                )
            }

            if (roleplayState is RoleplayUiState.Thinking) {
                item {
                    val senseiRoleLabel = if (selectedScenario.senseiRoleRes != 0) {
                        stringResource(selectedScenario.senseiRoleRes)
                    } else {
                        selectedScenario.senseiRole
                    }
                    val typingTransition = rememberInfiniteTransition(label = "senseiTypingDots")
                    val dot1 by typingTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(520, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot1"
                    )
                    val dot2 by typingTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(520, delayMillis = 150, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot2"
                    )
                    val dot3 by typingTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(520, delayMillis = 300, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot3"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E1B4B))
                            .border(1.dp, Color(0xFF312E81), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(dot1, dot2, dot3).forEach { alpha ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF818CF8).copy(alpha = alpha))
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.roleplay_thinking, senseiRoleLabel),
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC)
                        )
                    }
                }
            } else if (roleplayState is RoleplayUiState.Error) {
                item {
                    val errorMsg = (roleplayState as RoleplayUiState.Error).message
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roleplay_error_card"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3F1D2B)),
                        border = BorderStroke(1.dp, Color(0xFFF87171))
                    ) {
                        Text(
                            text = errorMsg,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Suggested Reply Quick Chips
        if (suggestedReplies.isNotEmpty()) {
            Column {
                Text(
                    text = stringResource(R.string.roleplay_suggested_label),
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(suggestedReplies, key = { it }) { reply ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF312E81))
                                .clickable {
                                    viewModel.sendRoleplayMessage(reply)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.roleplay_reply_chip_format, reply),
                                fontSize = 11.sp,
                                color = Color(0xFFC7D2FE)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Speaking / Sending input bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = manualInput,
                onValueChange = { manualInput = it },
                placeholder = {
                    Text(
                        text = if (isListening) {
                            stringResource(R.string.roleplay_listening_placeholder)
                        } else {
                            stringResource(
                                R.string.roleplay_input_placeholder,
                                localizedLanguageName(selectedScenario.language)
                            )
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF1E1B4B),
                    unfocusedContainerColor = Color(0xFF1E1B4B)
                )
            )

            // Microphone trigger
            IconButton(
                onClick = {
                    if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else if (isListening) {
                        speechManager.stopListening()
                    } else {
                        speechManager.startListening(selectedScenario.language) { spoken ->
                            viewModel.sendRoleplayMessage(spoken)
                        }
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isListening) Color(0xFFEF4444) else Color(0xFF4F46E5))
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = stringResource(R.string.cd_speak_to_sensei),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Send typed message
            if (manualInput.isNotBlank()) {
                IconButton(
                    onClick = {
                        val text = manualInput
                        manualInput = ""
                        viewModel.sendRoleplayMessage(text)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4F46E5))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showCreateScenarioDialog) {
        CustomScenarioBuilderDialog(
            language = targetLanguage,
            isGeneratingTopicPack = isGeneratingTopicPack,
            onGenerateTopicPack = { topic ->
                viewModel.generateTopicLessonPack(topic) {
                    showCreateScenarioDialog = false
                }
            },
            onSave = { title, senseiRole, userRole, openingLine ->
                viewModel.addCustomScenario(
                    title = title,
                    language = targetLanguage,
                    senseiRole = senseiRole,
                    userRole = userRole,
                    openingLine = openingLine
                )
                showCreateScenarioDialog = false
            },
            onDismiss = { showCreateScenarioDialog = false }
        )
    }

    sessionRecap?.let { recap ->
        RoleplaySessionRecapDialog(
            recap = recap,
            onRetry = {
                isLiveVoiceCallActive = false
                speechManager.stopSpeaking()
                speechManager.stopListening()
                viewModel.retryRoleplayScenario()
            },
            onOpenVocab = {
                viewModel.dismissRoleplayRecap()
                viewModel.setTab(LearningTab.VOCAB)
            },
            onDismiss = { viewModel.dismissRoleplayRecap() }
        )
    }
}

@Composable
internal fun RoleplaySessionRecapDialog(
    recap: RoleplaySessionRecap,
    onRetry: () -> Unit,
    onOpenVocab: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val scenarioLabel = if (recap.scenarioTitleRes != 0) {
        stringResource(recap.scenarioTitleRes)
    } else {
        recap.scenarioTitle
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("roleplay_recap_dialog"),
        containerColor = Color(0xFF1E1B4B),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFC7D2FE),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.roleplay_recap_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "${getFlagForLanguage(recap.language)} $scenarioLabel",
                        fontSize = 12.sp,
                        color = Color(0xFFA5B4FC)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF064E3B))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.roleplay_recap_xp_earned, recap.xpEarned),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6EE7B7)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecapStatTile(
                        label = stringResource(R.string.roleplay_recap_stat_turns),
                        value = "${recap.userTurns}",
                        valueColor = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatTile(
                        label = stringResource(R.string.roleplay_recap_stat_saved),
                        value = "${recap.savedWordsCount}",
                        valueColor = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatTile(
                        label = stringResource(R.string.roleplay_recap_stat_messages),
                        value = "${recap.totalMessages}",
                        valueColor = Color(0xFFA78BFA),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (recap.lastAccentNote.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141233)),
                        border = BorderStroke(1.dp, Color(0xFF312E81))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = stringResource(R.string.roleplay_recap_tip_title),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = recap.lastAccentNote,
                                fontSize = 12.sp,
                                color = Color(0xFFE0E7FF)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("roleplay_recap_retry_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.roleplay_recap_btn_retry),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (recap.savedWordsCount > 0) {
                    TextButton(
                        onClick = onOpenVocab,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("roleplay_recap_open_vocab_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.roleplay_recap_btn_vocab),
                            color = Color(0xFF34D399)
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("roleplay_recap_done_btn")
                ) {
                    Text(
                        text = stringResource(R.string.roleplay_recap_btn_done),
                        color = Color(0xFFC7D2FE)
                    )
                }
            }
        }
    )
}

@Composable
private fun RecapStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141233))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFFA5B4FC),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DialogBubble(
    message: DialogMessage,
    isSavedInVocab: Boolean = false,
    onPlayAudio: (slow: Boolean) -> Unit,
    onSaveToVocab: (resolvedTranslation: String) -> Unit = {},
    onPracticeInCoach: (resolvedTranslation: String) -> Unit = {}
) {
    val isUser = message.isUser
    var showTranslation by remember(message.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = if (message.speakerRes != 0) stringResource(message.speakerRes) else message.speaker,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isUser) Color(0xFF818CF8) else Color(0xFFA5B4FC),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )

        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) Color(0xFF4338CA) else Color(0xFF1E1B4B)
            ),
            modifier = Modifier.fillMaxWidth(0.90f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )

                    if (!isUser) {
                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            IconButton(
                                onClick = { onPlayAudio(false) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_normal_voice),
                                    tint = Color(0xFFA5B4FC),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onPlayAudio(true) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SlowMotionVideo,
                                    contentDescription = stringResource(R.string.cd_slow_voice),
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (message.phonetic.isNotBlank()) {
                    Text(
                        text = message.phonetic,
                        fontSize = 12.sp,
                        color = Color(0xFFA5B4FC),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                val resolvedTranslation = if (message.translationRes != 0) {
                    stringResource(message.translationRes)
                } else {
                    message.translation
                }
                if (resolvedTranslation.isNotBlank()) {
                    TextButton(
                        onClick = { showTranslation = !showTranslation },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (showTranslation) {
                                stringResource(R.string.roleplay_hide_translation)
                            } else {
                                stringResource(R.string.roleplay_show_translation)
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFFBBF24)
                        )
                    }

                    AnimatedVisibility(visible = showTranslation) {
                        Text(
                            text = resolvedTranslation,
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }

                if (message.accentNote.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF312E81))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.roleplay_sensei_note, message.accentNote),
                            fontSize = 11.sp,
                            color = Color(0xFFC7D2FE)
                        )
                    }
                }

                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val saveDesc = stringResource(R.string.cd_save_roleplay_to_vocab)
                    val coachDesc = stringResource(R.string.cd_practice_roleplay_in_coach)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                if (!isSavedInVocab) {
                                    onSaveToVocab(resolvedTranslation)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSavedInVocab) Color(0xFF064E3B) else Color(0xFF312E81),
                            border = BorderStroke(
                                1.dp,
                                if (isSavedInVocab) Color(0xFF34D399) else Color(0xFF4F46E5)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .semantics { contentDescription = saveDesc }
                                .testTag("roleplay_save_vocab_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSavedInVocab) Icons.Default.CheckCircle else Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = if (isSavedInVocab) Color(0xFF34D399) else Color(0xFFA5B4FC),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(
                                        if (isSavedInVocab) R.string.roleplay_saved_to_vocab else R.string.roleplay_save_to_vocab
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSavedInVocab) Color(0xFF6EE7B7) else Color(0xFFE0E7FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = { onPracticeInCoach(resolvedTranslation) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .semantics { contentDescription = coachDesc }
                                .testTag("roleplay_practice_coach_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.roleplay_practice_in_coach),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
