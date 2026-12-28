package com.example.ui.screens

import android.Manifest
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.ChatBubble
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.PronunciationResult
import com.example.analytics.DailyStreakState
import com.example.analytics.EngagementPrompt
import com.example.analytics.PromptAction
import com.example.audio.SpeechManager
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PracticeSession
import com.example.data.model.UserProfile
import com.example.donation.DonationChannel
import com.example.ui.DialogMessage
import com.example.ui.EvaluationUiState
import com.example.ui.LearningTab
import com.example.ui.MainViewModel
import com.example.ui.PracticePhrase
import com.example.ui.RoleplayScenario
import com.example.ui.RoleplayUiState
import com.example.ui.components.GuestTierUnlockBanner
import com.example.ui.components.QuotaExhaustedBanner
import com.example.ui.components.QuotaSoftNudgeBanner
import com.example.ui.components.SmartQuotaRecoveryDialog
import com.example.ui.components.ValueReceiptCard
import com.example.ui.view.Sensei3DView
import com.example.ui.view.SenseiViewController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    initialTabKey: String? = null,
    onInitialTabHandled: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val controller = remember { SenseiViewController(context) }

    val currentTab by viewModel.currentTab.collectAsState()
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val profile by viewModel.profileState.collectAsState()
    val senseiMood by viewModel.senseiMood.collectAsState()
    val senseiCostume by viewModel.senseiCostume.collectAsState()
    val activePrompt by viewModel.activeEngagementPrompt.collectAsState()
    val isActiveSupporter by viewModel.isActiveSupporter.collectAsState()
    val shouldShowDonationBanner by viewModel.shouldShowHomeDonationBanner.collectAsState()
    val donationUiState by viewModel.donationUiState.collectAsState()
    val openDonationRequested by viewModel.openDonationSheetRequested.collectAsState()
    val successfulOperations by viewModel.successfulOperationsCount.collectAsState()
    val dailyStreakState by viewModel.dailyStreakState.collectAsState()
    val dueVocabCount by viewModel.dueVocabCountState.collectAsStateWithLifecycle()
    val dailyQuestsState by viewModel.dailyQuestsState.collectAsStateWithLifecycle()
    val effectiveStreak = maxOf(
        dailyStreakState.currentStreak.toLong(),
        profile?.currentStreak ?: 0L
    )

    var showDonationModal by remember { mutableStateOf(false) }
    var donationInitialChannel by remember { mutableStateOf(DonationChannel.GOOGLE_PLAY) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    var manualStageExpanded by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(initialTabKey) {
        if (!initialTabKey.isNullOrBlank()) {
            val targetTab = when (initialTabKey.lowercase()) {
                "coach" -> LearningTab.COACH
                "roleplay" -> LearningTab.ROLEPLAY
                "vocab" -> LearningTab.VOCAB
                "league" -> LearningTab.LEAGUE
                "profile" -> LearningTab.PROFILE
                else -> null
            }
            if (targetTab != null) {
                viewModel.setTab(targetTab)
            }
            onInitialTabHandled()
        }
    }

    LaunchedEffect(dueVocabCount, dailyQuestsState.completedCount, dailyQuestsState.unclaimedCount, dailyStreakState.currentStreak, dailyStreakState.practicedToday) {
        com.example.widget.DojoWidgetProvider.refreshAll(context, dueVocabOverride = dueVocabCount)
    }

    LaunchedEffect(openDonationRequested) {
        if (openDonationRequested) {
            donationInitialChannel = DonationChannel.GOOGLE_PLAY
            viewModel.trackDonationSheetOpened(DonationChannel.GOOGLE_PLAY)
            showDonationModal = true
            viewModel.consumeOpenDonationSheetRequest()
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPurchases()
                viewModel.refreshDailyEngagement()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = currentTab != LearningTab.COACH) {
        viewModel.setTab(LearningTab.COACH)
    }

    val localizedMoodLabel = localizedMoodName(senseiMood)

    // Sync Sensei mood & costume with 3D scene
    DisposableEffect(senseiMood, senseiCostume, localizedMoodLabel) {
        controller.setMood(senseiMood, localizedMoodLabel)
        controller.setCostume(senseiCostume)
        onDispose {}
    }

    // Audio & Speech Manager
    val speechManager = remember {
        SpeechManager(
            context = context,
            onSpeakStart = { durationMs, text ->
                controller.speak(durationMs, text)
            },
            onSpeakEnd = {
                controller.setMood("idle", context.getString(R.string.mood_idle))
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            speechManager.destroy()
        }
    }

    LaunchedEffect(targetLanguage) {
        speechManager.setLanguage(targetLanguage)
    }

    // Microphone Permission Launcher
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
        if (!isGranted) {
            Toast.makeText(
                context,
                context.getString(R.string.mic_permission_required),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val configuration = LocalConfiguration.current
    val isTv = remember(context) {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
    val isTvOrWide = isTv || (configuration.screenWidthDp >= 840 && configuration.screenWidthDp > configuration.screenHeightDp)

    Scaffold(
        bottomBar = {
            if (!isTvOrWide) {
                SenseiBottomNavigation(
                    currentTab = currentTab,
                    dueVocabCount = dueVocabCount,
                    unclaimedQuestCount = dailyQuestsState.unclaimedCount,
                    onTabSelected = { viewModel.setTab(it) }
                )
            }
        },
        containerColor = Color(0xFF0F0E26)
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isTvOrWide) {
                SenseiNavigationRail(
                    currentTab = currentTab,
                    dueVocabCount = dueVocabCount,
                    unclaimedQuestCount = dailyQuestsState.unclaimedCount,
                    onTabSelected = { viewModel.setTab(it) }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Top App Bar
                TopBar(
                targetLanguage = targetLanguage,
                languages = viewModel.supportedLanguages,
                streak = effectiveStreak,
                practicedToday = dailyStreakState.practicedToday,
                freezesAvailable = dailyStreakState.freezesAvailable,
                freezeSavedStreak = dailyStreakState.freezeSavedStreak,
                isActiveSupporter = isActiveSupporter,
                onSupportClick = {
                    donationInitialChannel = DonationChannel.GOOGLE_PLAY
                    viewModel.trackDonationSheetOpened(DonationChannel.GOOGLE_PLAY)
                    showDonationModal = true
                },
                onStreakClick = {
                    viewModel.trackStreakDialogOpened(effectiveStreak.toInt())
                    showStreakDialog = true
                },
                onLanguageSelected = { lang ->
                    viewModel.setTargetLanguage(lang)
                    speechManager.setLanguage(lang)
                }
            )

                if (isTvOrWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxHeight()
                                .background(Color(0xFF0F0E26))
                        ) {
                            Sensei3DView(
                                controller = controller,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val costumes = listOf("traditional", "crimson", "cyber", "sakura")
                                        val nextIdx = (costumes.indexOf(senseiCostume) + 1) % costumes.size
                                        val nextCostume = costumes[nextIdx]
                                        viewModel.setSenseiCostume(nextCostume)
                                        controller.setCostume(nextCostume)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = stringResource(R.string.cd_cycle_outfit),
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        controller.praise()
                                        controller.playChime("praise")
                                        speechManager.speak(context.getString(R.string.hud_praise_speech), targetLanguage)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = stringResource(R.string.cd_praise_sensei),
                                            tint = Color(0xFFF472B6),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(0.64f)
                                .fillMaxHeight()
                                .background(Color(0xFF141233))
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(180)) +
                                        slideInVertically(animationSpec = tween(180)) { it / 24 })
                                        .togetherWith(fadeOut(animationSpec = tween(140)))
                                },
                                label = "tvTabTransition"
                            ) { tab ->
                                when (tab) {
                                    LearningTab.COACH -> CoachScreen(
                                        viewModel = viewModel,
                                        speechManager = speechManager,
                                        hasMicPermission = hasMicPermission,
                                        shouldShowDonationBanner = shouldShowDonationBanner && !isActiveSupporter,
                                        onOpenDonationSheet = {
                                            donationInitialChannel = DonationChannel.GOOGLE_PLAY
                                            viewModel.trackDonationSheetOpened(DonationChannel.GOOGLE_PLAY)
                                            showDonationModal = true
                                        },
                                        onDismissDonationBanner = { viewModel.dismissHomeDonationBanner() },
                                        onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                        onPraiseAndChime = {
                                            controller.praise()
                                            controller.playChime("praise")
                                        },
                                        onSignInClick = onSignOutComplete
                                    )
                                    LearningTab.ROLEPLAY -> RoleplayScreen(
                                        viewModel = viewModel,
                                        speechManager = speechManager,
                                        hasMicPermission = hasMicPermission,
                                        onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    )
                                    LearningTab.VOCAB -> VocabMasteryScreen(
                                        viewModel = viewModel,
                                        speechManager = speechManager
                                    )
                                    LearningTab.LEAGUE -> LeagueScreen(viewModel = viewModel)
                                    LearningTab.PROFILE -> ProfileScreen(
                                        viewModel = viewModel,
                                        isActiveSupporter = isActiveSupporter,
                                        successfulOperationsCount = successfulOperations,
                                        onOpenDonationSheet = { channel ->
                                            donationInitialChannel = channel
                                            viewModel.trackDonationSheetOpened(channel)
                                            showDonationModal = true
                                        },
                                        onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                                        onReplayOnboarding = onReplayOnboarding,
                                        onSignOut = {
                                            val credentialManager = CredentialManager.create(context)
                                            coroutineScope.launch {
                                                withContext(NonCancellable) {
                                                    try {
                                                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                                    } catch (_: Exception) {}
                                                    runCatching { Firebase.auth.signOut() }
                                                    onSignOutComplete()
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Context-aware & User-Collapsible 3D Sensei Stage
                    val autoStageHeight = when (currentTab) {
                LearningTab.COACH -> 220.dp
                LearningTab.ROLEPLAY -> 150.dp
                LearningTab.VOCAB, LearningTab.LEAGUE, LearningTab.PROFILE -> 108.dp
            }
            val effectiveExpanded = manualStageExpanded ?: (currentTab == LearningTab.COACH || currentTab == LearningTab.ROLEPLAY)
            val targetStageHeight = when (manualStageExpanded) {
                true -> 240.dp
                false -> 102.dp
                null -> autoStageHeight
            }
            val animatedStageHeight by animateDpAsState(
                targetValue = targetStageHeight,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "senseiStageHeight"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedStageHeight)
                    .background(Color(0xFF0F0E26))
            ) {
                Sensei3DView(
                    controller = controller,
                    modifier = Modifier.fillMaxSize()
                )

                // Stage Collapse / Expand HUD Control (Bottom Start)
                IconButton(
                    onClick = { manualStageExpanded = !effectiveExpanded },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(48.dp)
                        .testTag("stage_expand_toggle")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (effectiveExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = stringResource(R.string.cd_toggle_sensei_stage),
                            tint = Color(0xFFC7D2FE),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick Action HUD (Costume, Praise animation, Greet)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            val costumes = listOf("traditional", "crimson", "cyber", "sakura")
                            val nextIdx = (costumes.indexOf(senseiCostume) + 1) % costumes.size
                            val nextCostume = costumes[nextIdx]
                            viewModel.setSenseiCostume(nextCostume)
                            controller.setCostume(nextCostume)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("costume_cycle_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = stringResource(R.string.cd_cycle_outfit),
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            controller.praise()
                            controller.playChime("praise")
                            speechManager.speak(context.getString(R.string.hud_praise_speech), targetLanguage)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_praise_sensei),
                                tint = Color(0xFFF472B6),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            speechManager.speak(context.getString(R.string.hud_greet_speech), targetLanguage, slow = false)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF312E81).copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_sensei_greet),
                                tint = Color(0xFFA5B4FC),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Lower Tab Content with Smooth Animated Transition
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF141233))
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(180)) +
                            slideInVertically(animationSpec = tween(180)) { it / 24 })
                            .togetherWith(fadeOut(animationSpec = tween(140)))
                    },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
                        LearningTab.COACH -> CoachScreen(
                            viewModel = viewModel,
                            speechManager = speechManager,
                            hasMicPermission = hasMicPermission,
                            shouldShowDonationBanner = shouldShowDonationBanner && !isActiveSupporter,
                            onOpenDonationSheet = {
                                donationInitialChannel = DonationChannel.GOOGLE_PLAY
                                viewModel.trackDonationSheetOpened(DonationChannel.GOOGLE_PLAY)
                                showDonationModal = true
                            },
                            onDismissDonationBanner = { viewModel.dismissHomeDonationBanner() },
                            onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onPraiseAndChime = {
                                controller.praise()
                                controller.playChime("praise")
                            },
                            onSignInClick = onSignOutComplete
                        )
                        LearningTab.ROLEPLAY -> RoleplayScreen(
                            viewModel = viewModel,
                            speechManager = speechManager,
                            hasMicPermission = hasMicPermission,
                            onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        )
                        LearningTab.VOCAB -> VocabMasteryScreen(
                            viewModel = viewModel,
                            speechManager = speechManager
                        )
                        LearningTab.LEAGUE -> LeagueScreen(
                            viewModel = viewModel
                        )
                        LearningTab.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            isActiveSupporter = isActiveSupporter,
                            successfulOperationsCount = successfulOperations,
                            onOpenDonationSheet = { channel ->
                                donationInitialChannel = channel
                                viewModel.trackDonationSheetOpened(channel)
                                showDonationModal = true
                            },
                            onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                            onReplayOnboarding = onReplayOnboarding,
                            onSignOut = {
                                val credentialManager = CredentialManager.create(context)
                                coroutineScope.launch {
                                    withContext(NonCancellable) {
                                        try {
                                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                        } catch (_: Exception) {}
                                        runCatching { Firebase.auth.signOut() }
                                        onSignOutComplete()
                                    }
                                }
                            }
                        )
                    }
                }
            }
            }
        }
        }
    }

    activePrompt?.let { prompt ->
        EngagementPromptDialog(
            prompt = prompt,
            onAction = { action -> viewModel.onEngagementPromptAction(prompt, action) }
        )
    }

    if (showDonationModal) {
        DonationSupportModal(
            initialChannel = donationInitialChannel,
            donationUiState = donationUiState,
            onDismiss = {
                viewModel.clearDonationStatus()
                showDonationModal = false
            },
            onLaunchPlayPurchase = { productId ->
                viewModel.launchPlayDonation(context, productId)
            },
            onOpenPayPal = { amount -> viewModel.openPayPalDonation(context, amount) },
            onCopyPayPal = { amount -> viewModel.copyPayPalLink(context, amount) },
            onSharePayPal = { amount -> viewModel.sharePayPalLink(context, amount) },
            onOpenKofi = { viewModel.openKofiDonation(context) },
            onCopyKofi = { viewModel.copyKofiLink(context) },
            onClearStatus = { viewModel.clearDonationStatus() },
            onChannelSelected = { channel -> viewModel.trackDonationChannelSelected(channel) }
        )
    }

    if (showPrivacyPolicyDialog) {
        InAppPrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showStreakDialog) {
        DailyStreakDialog(
            streakCount = effectiveStreak.toInt(),
            bestStreak = maxOf(dailyStreakState.bestStreak, effectiveStreak.toInt()),
            practicedToday = dailyStreakState.practicedToday,
            freezesAvailable = dailyStreakState.freezesAvailable,
            freezeSavedStreak = dailyStreakState.freezeSavedStreak,
            onShareStreak = {
                showStreakDialog = false
                viewModel.shareStreakMilestone(effectiveStreak.toInt())
            },
            onPracticeNow = {
                showStreakDialog = false
                viewModel.setTab(LearningTab.COACH)
            },
            onDismiss = { showStreakDialog = false }
        )
    }
}

@Composable
private fun EngagementPromptDialog(
    prompt: EngagementPrompt,
    onAction: (PromptAction) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onAction(PromptAction.LATER) },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when (prompt) {
                        is EngagementPrompt.UpdatePrompt -> Icons.Default.Refresh
                        is EngagementPrompt.RatePrompt -> Icons.Default.Star
                        is EngagementPrompt.SharePrompt -> Icons.Default.Share
                        is EngagementPrompt.DonationPrompt -> Icons.Default.Favorite
                    },
                    contentDescription = null,
                    tint = Color(0xFFFBBF24)
                )
                Text(
                    text = when (prompt) {
                        is EngagementPrompt.UpdatePrompt ->
                            stringResource(R.string.prompt_update_title, prompt.versionName)
                        is EngagementPrompt.RatePrompt ->
                            stringResource(R.string.prompt_rate_title)
                        is EngagementPrompt.SharePrompt ->
                            stringResource(R.string.prompt_share_title)
                        is EngagementPrompt.DonationPrompt ->
                            stringResource(R.string.prompt_donation_title)
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when (prompt) {
                        is EngagementPrompt.UpdatePrompt -> prompt.releaseNotes.ifBlank {
                            stringResource(R.string.prompt_update_default_notes)
                        }
                        is EngagementPrompt.RatePrompt ->
                            stringResource(
                                R.string.prompt_rate_body,
                                prompt.sessionsCompleted,
                                prompt.milestonesReached
                            )
                        is EngagementPrompt.SharePrompt -> {
                            val scoreNote = prompt.latestScore?.let {
                                stringResource(R.string.prompt_share_score_note, it)
                            }
                            if (scoreNote != null) {
                                stringResource(R.string.prompt_share_body, scoreNote)
                            } else {
                                stringResource(R.string.prompt_share_body_plain)
                            }
                        }
                        is EngagementPrompt.DonationPrompt ->
                            stringResource(R.string.prompt_donation_body, prompt.successfulOperations)
                    },
                    fontSize = 13.sp,
                    color = Color(0xFFC7D2FE)
                )

                val isMandatoryUpdate = (prompt as? EngagementPrompt.UpdatePrompt)?.isMandatory == true
                if (!isMandatoryUpdate) {
                    TextButton(
                        onClick = { onAction(PromptAction.NEVER) },
                        modifier = Modifier.testTag("prompt_never_button")
                    ) {
                        Text(
                            text = stringResource(R.string.prompt_dont_ask_again),
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAction(PromptAction.ACCEPTED) },
                modifier = Modifier.testTag("prompt_accept_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
            ) {
                Text(
                    text = when (prompt) {
                        is EngagementPrompt.UpdatePrompt -> stringResource(R.string.prompt_update_now)
                        is EngagementPrompt.RatePrompt -> stringResource(R.string.prompt_rate_cta)
                        is EngagementPrompt.SharePrompt -> stringResource(R.string.prompt_share_cta)
                        is EngagementPrompt.DonationPrompt -> stringResource(R.string.prompt_donation_cta)
                    },
                    color = Color.White
                )
            }
        },
        dismissButton = {
            val isMandatoryUpdate = (prompt as? EngagementPrompt.UpdatePrompt)?.isMandatory == true
            if (!isMandatoryUpdate) {
                TextButton(
                    onClick = { onAction(PromptAction.LATER) },
                    modifier = Modifier.testTag("prompt_later_button")
                ) {
                    Text(stringResource(R.string.prompt_maybe_later), color = Color(0xFFA5B4FC))
                }
            }
        },
        containerColor = Color(0xFF1E1B4B)
    )
}

@Composable
private fun TopBar(
    targetLanguage: String,
    languages: List<String>,
    streak: Long,
    practicedToday: Boolean,
    freezesAvailable: Int = 0,
    freezeSavedStreak: Boolean = false,
    isActiveSupporter: Boolean,
    onSupportClick: () -> Unit,
    onStreakClick: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Title & Language Selector
        Box {
            val chevronRotation by animateFloatAsState(
                targetValue = if (menuExpanded) 180f else 0f,
                animationSpec = tween(220),
                label = "langChevronRotation"
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1B4B))
                    .border(1.dp, Color(0xFF312E81), RoundedCornerShape(20.dp))
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.topbar_brand_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF4F46E5))
                        .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "${getFlagForLanguage(targetLanguage)} ${localizedLanguageName(targetLanguage)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(Color(0xFF1E1B4B))
            ) {
                languages.forEach { lang ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${getFlagForLanguage(lang)} ${localizedLanguageName(lang)}",
                                color = if (lang == targetLanguage) Color(0xFFA5B4FC) else Color.White,
                                fontWeight = if (lang == targetLanguage) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onLanguageSelected(lang)
                            menuExpanded = false
                        }
                    )
                }
            }
        }

        // Right Action Cluster: Persistent Support/Supporter Action + Interactive Daily Streak Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isActiveSupporter) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF422006))
                        .border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(16.dp))
                        .clickable { onSupportClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("header_supporter_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = stringResource(R.string.cd_active_supporter),
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.supporter_badge_short),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A)
                    )
                }
            } else {
                IconButton(
                    onClick = onSupportClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_support_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.cd_support_app),
                        tint = Color(0xFFF472B6),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HeaderStreakBadge(
                streakCount = streak.toInt(),
                practicedToday = practicedToday,
                freezesAvailable = freezesAvailable,
                freezeSavedStreak = freezeSavedStreak,
                onClick = onStreakClick
            )
        }
    }
}

@Composable
internal fun HeaderStreakBadge(
    streakCount: Int,
    practicedToday: Boolean,
    freezesAvailable: Int = 0,
    freezeSavedStreak: Boolean = false,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "headerStreakPulse")
    val flameScale by infiniteTransition.animateFloat(
        initialValue = if (practicedToday) 0.94f else 0.92f,
        targetValue = if (practicedToday) 1.20f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (practicedToday) 640 else 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = if (practicedToday) 0.22f else 0.08f,
        targetValue = if (practicedToday) 0.58f else 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (practicedToday) 640 else 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    val animatedStreakCount by animateIntAsState(
        targetValue = streakCount.coerceAtLeast(0),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "animatedStreakCount"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            practicedToday -> Color(0xFF431407)
            freezeSavedStreak -> Color(0xFF0C4A6E)
            streakCount > 0 -> Color(0xFF312E81)
            else -> Color(0xFF1E1B4B)
        },
        animationSpec = tween(280),
        label = "streakBgColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            practicedToday -> Color(0xFFF97316)
            freezeSavedStreak -> Color(0xFF38BDF8)
            streakCount > 0 -> Color(0xFFFBBF24).copy(alpha = 0.65f)
            else -> Color(0xFF475569)
        },
        animationSpec = tween(280),
        label = "streakBorderColor"
    )
    val flameTint by animateColorAsState(
        targetValue = when {
            practicedToday -> Color(0xFFF97316)
            freezeSavedStreak -> Color(0xFF38BDF8)
            streakCount > 0 -> Color(0xFFFBBF24)
            else -> Color(0xFF94A3B8)
        },
        animationSpec = tween(280),
        label = "streakFlameTint"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("header_streak_badge")
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                flameTint.copy(alpha = glowAlpha),
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension * 0.62f
                    )
                }
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = stringResource(R.string.cd_streak),
                    tint = flameTint,
                    modifier = Modifier
                        .size(18.dp)
                        .scale(flameScale)
                        .testTag("header_streak_fire_icon")
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.streak_day_format, animatedStreakCount),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (freezesAvailable > 0 || freezeSavedStreak) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                    modifier = Modifier
                        .size(12.dp)
                        .testTag("header_streak_freeze_icon")
                )
            }
        }
    }
}

@Composable
internal fun DailyStreakDialog(
    streakCount: Int,
    bestStreak: Int,
    practicedToday: Boolean,
    freezesAvailable: Int = 0,
    freezeSavedStreak: Boolean = false,
    onShareStreak: (() -> Unit)? = null,
    onPracticeNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("daily_streak_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = stringResource(R.string.cd_streak),
                    tint = if (practicedToday) Color(0xFFF97316) else Color(0xFFFBBF24)
                )
                Text(
                    text = stringResource(R.string.streak_dialog_title),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF141233))
                        .border(
                            1.5.dp,
                            if (practicedToday) Color(0xFFF97316) else Color(0xFF4F46E5),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.streak_day_format, streakCount),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (practicedToday) Color(0xFFFDBA74) else Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.streak_best_format, maxOf(bestStreak, streakCount)),
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Streak Freeze conservation status pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0C4A6E).copy(alpha = 0.7f))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("streak_freeze_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = null,
                        tint = Color(0xFF7DD3FC),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.streak_freeze_count_format, freezesAvailable),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE0F2FE)
                    )
                }

                if (freezeSavedStreak) {
                    Text(
                        text = stringResource(R.string.streak_freeze_saved_banner),
                        fontSize = 11.sp,
                        color = Color(0xFF7DD3FC),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("streak_freeze_saved_text")
                    )
                }

                Text(
                    text = stringResource(
                        if (practicedToday) R.string.streak_status_active_today
                        else R.string.streak_status_pending_today
                    ),
                    fontSize = 13.sp,
                    color = if (practicedToday) Color(0xFF34D399) else Color(0xFFFDE68A),
                    textAlign = TextAlign.Center
                )

                if (streakCount > 0 && onShareStreak != null) {
                    OutlinedButton(
                        onClick = onShareStreak,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("streak_share_card_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF34D399))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.share_card_btn),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = if (practicedToday) onDismiss else onPracticeNow,
                modifier = Modifier.testTag("streak_dialog_primary_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (practicedToday) Color(0xFF4F46E5) else Color(0xFFF97316)
                )
            ) {
                Text(
                    text = stringResource(
                        if (practicedToday) R.string.btn_close else R.string.vocab_btn_practice_coach
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = if (!practicedToday) {
            {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_close), color = Color(0xFFA5B4FC))
                }
            }
        } else null,
        containerColor = Color(0xFF1E1B4B)
    )
}

// Coach tab implemented in CoachScreen.kt.

// PronunciationResultCard, ScoreBar, PitchContourVisualizer implemented in CoachScreen.kt.

// Roleplay tab implemented in RoleplayScreen.kt.

// Vocab tab implemented in VocabMasteryScreen.kt using Room VocabularyWord entity.

// Profile tab implemented in ProfileScreen.kt.

// League tab implemented in LeagueScreen.kt.

@Composable
internal fun SenseiNavigationRail(
    currentTab: LearningTab,
    dueVocabCount: Int = 0,
    unclaimedQuestCount: Int = 0,
    onTabSelected: (LearningTab) -> Unit
) {
    NavigationRail(
        containerColor = Color(0xFF0F0E26),
        contentColor = Color.White,
        modifier = Modifier.fillMaxHeight()
    ) {
        val items = listOf(
            Triple(LearningTab.COACH, stringResource(R.string.nav_coach), Icons.Filled.School to Icons.Outlined.School),
            Triple(LearningTab.ROLEPLAY, stringResource(R.string.nav_roleplay), Icons.Filled.ChatBubble to Icons.Outlined.ChatBubble),
            Triple(LearningTab.VOCAB, stringResource(R.string.nav_vocab), Icons.Filled.Star to Icons.Outlined.Star),
            Triple(LearningTab.LEAGUE, stringResource(R.string.nav_league), Icons.Filled.EmojiEvents to Icons.Outlined.EmojiEvents),
            Triple(LearningTab.PROFILE, stringResource(R.string.nav_profile), Icons.Filled.Person to Icons.Outlined.Person)
        )
        Spacer(modifier = Modifier.height(12.dp))
        items.forEach { (tab, label, icons) ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    if (tab == LearningTab.VOCAB && dueVocabCount > 0) {
                        val badgeLabel = if (dueVocabCount > 99) "99+" else dueVocabCount.toString()
                        val badgeDesc = stringResource(R.string.cd_vocab_due_badge, dueVocabCount)
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = Color(0xFFF59E0B),
                                    contentColor = Color(0xFF0F0E26),
                                    modifier = Modifier
                                        .semantics { contentDescription = badgeDesc }
                                        .testTag("nav_vocab_due_badge")
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label
                            )
                        }
                    } else if (tab == LearningTab.LEAGUE && unclaimedQuestCount > 0) {
                        val questDesc = stringResource(R.string.cd_league_quest_badge, unclaimedQuestCount)
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = Color(0xFF10B981),
                                    contentColor = Color(0xFF0F0E26),
                                    modifier = Modifier
                                        .semantics { contentDescription = questDesc }
                                        .testTag("nav_league_quest_badge")
                                ) {
                                    Text(
                                        text = unclaimedQuestCount.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label
                        )
                    }
                },
                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    indicatorColor = Color(0xFF4F46E5),
                    unselectedIconColor = Color(0xFF818CF8),
                    unselectedTextColor = Color(0xFF818CF8)
                )
            )
        }
    }
}

@Composable
internal fun SenseiBottomNavigation(
    currentTab: LearningTab,
    dueVocabCount: Int = 0,
    unclaimedQuestCount: Int = 0,
    onTabSelected: (LearningTab) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFF0F0E26),
        contentColor = Color.White
    ) {
        val coachLabel = stringResource(R.string.nav_coach)
        val roleplayLabel = stringResource(R.string.nav_roleplay)
        val vocabLabel = stringResource(R.string.nav_vocab)
        val leagueLabel = stringResource(R.string.nav_league)
        val profileLabel = stringResource(R.string.nav_profile)

        NavigationBarItem(
            selected = currentTab == LearningTab.COACH,
            onClick = { onTabSelected(LearningTab.COACH) },
            icon = {
                Icon(
                    imageVector = if (currentTab == LearningTab.COACH) Icons.Filled.School else Icons.Outlined.School,
                    contentDescription = coachLabel
                )
            },
            label = { Text(coachLabel, fontSize = 10.sp, maxLines = 1, softWrap = false) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color(0xFF4F46E5),
                unselectedIconColor = Color(0xFF818CF8),
                unselectedTextColor = Color(0xFF818CF8)
            )
        )

        NavigationBarItem(
            selected = currentTab == LearningTab.ROLEPLAY,
            onClick = { onTabSelected(LearningTab.ROLEPLAY) },
            icon = {
                Icon(
                    imageVector = if (currentTab == LearningTab.ROLEPLAY) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubble,
                    contentDescription = roleplayLabel
                )
            },
            label = { Text(roleplayLabel, fontSize = 10.sp, maxLines = 1, softWrap = false) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color(0xFF4F46E5),
                unselectedIconColor = Color(0xFF818CF8),
                unselectedTextColor = Color(0xFF818CF8)
            )
        )

        NavigationBarItem(
            selected = currentTab == LearningTab.VOCAB,
            onClick = { onTabSelected(LearningTab.VOCAB) },
            icon = {
                if (dueVocabCount > 0) {
                    val badgeLabel = if (dueVocabCount > 99) "99+" else dueVocabCount.toString()
                    val badgeDesc = stringResource(R.string.cd_vocab_due_badge, dueVocabCount)
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF0F0E26),
                                modifier = Modifier
                                    .semantics { contentDescription = badgeDesc }
                                    .testTag("nav_vocab_due_badge")
                            ) {
                                Text(
                                    text = badgeLabel,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (currentTab == LearningTab.VOCAB) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = vocabLabel
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (currentTab == LearningTab.VOCAB) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = vocabLabel
                    )
                }
            },
            label = { Text(vocabLabel, fontSize = 10.sp, maxLines = 1, softWrap = false) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color(0xFF4F46E5),
                unselectedIconColor = Color(0xFF818CF8),
                unselectedTextColor = Color(0xFF818CF8)
            )
        )

        NavigationBarItem(
            selected = currentTab == LearningTab.LEAGUE,
            onClick = { onTabSelected(LearningTab.LEAGUE) },
            icon = {
                if (unclaimedQuestCount > 0) {
                    val questDesc = stringResource(R.string.cd_league_quest_badge, unclaimedQuestCount)
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color(0xFF0F0E26),
                                modifier = Modifier
                                    .semantics { contentDescription = questDesc }
                                    .testTag("nav_league_quest_badge")
                            ) {
                                Text(
                                    text = unclaimedQuestCount.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (currentTab == LearningTab.LEAGUE) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                            contentDescription = leagueLabel
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (currentTab == LearningTab.LEAGUE) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                        contentDescription = leagueLabel
                    )
                }
            },
            label = { Text(leagueLabel, fontSize = 10.sp, maxLines = 1, softWrap = false) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color(0xFF4F46E5),
                unselectedIconColor = Color(0xFF818CF8),
                unselectedTextColor = Color(0xFF818CF8)
            )
        )

        NavigationBarItem(
            selected = currentTab == LearningTab.PROFILE,
            onClick = { onTabSelected(LearningTab.PROFILE) },
            icon = {
                Icon(
                    imageVector = if (currentTab == LearningTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = profileLabel
                )
            },
            label = { Text(profileLabel, fontSize = 10.sp, maxLines = 1, softWrap = false) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color(0xFF4F46E5),
                unselectedIconColor = Color(0xFF818CF8),
                unselectedTextColor = Color(0xFF818CF8)
            )
        )
    }
}

@Composable
private fun localizedMoodName(mood: String): String {
    return when (mood.lowercase()) {
        "listening" -> stringResource(R.string.mood_listening)
        "speaking" -> stringResource(R.string.mood_speaking)
        "praising" -> stringResource(R.string.mood_praising)
        "thinking" -> stringResource(R.string.mood_thinking)
        "correcting" -> stringResource(R.string.mood_correcting)
        else -> stringResource(R.string.mood_idle)
    }
}

@Composable
internal fun localizedLanguageName(language: String): String {
    return when (language.lowercase()) {
        "all" -> stringResource(R.string.lang_all)
        "japanese", "ja" -> stringResource(R.string.lang_japanese)
        "spanish", "es" -> stringResource(R.string.lang_spanish)
        "french", "fr" -> stringResource(R.string.lang_french)
        "german", "de" -> stringResource(R.string.lang_german)
        "korean", "ko" -> stringResource(R.string.lang_korean)
        "mandarin", "chinese", "zh" -> stringResource(R.string.lang_mandarin)
        "italian", "it" -> stringResource(R.string.lang_italian)
        "english", "en" -> stringResource(R.string.lang_english)
        else -> language
    }
}

@Composable
internal fun localizedDifficultyName(difficulty: String): String {
    return when (difficulty.lowercase()) {
        "beginner" -> stringResource(R.string.difficulty_beginner)
        "intermediate" -> stringResource(R.string.difficulty_intermediate)
        "advanced" -> stringResource(R.string.difficulty_advanced)
        "core" -> stringResource(R.string.difficulty_core)
        "custom" -> stringResource(R.string.difficulty_custom)
        "roleplay" -> stringResource(R.string.difficulty_roleplay)
        else -> difficulty
    }
}

@Composable
internal fun localizedTierName(tier: String): String {
    return when (tier) {
        "Black Belt Sensei" -> stringResource(R.string.tier_black_belt)
        "Gold Tier" -> stringResource(R.string.tier_gold)
        "Silver Tier" -> stringResource(R.string.tier_silver)
        "Bronze Tier" -> stringResource(R.string.tier_bronze)
        "White Belt" -> stringResource(R.string.tier_white_belt)
        else -> tier
    }
}

@Composable
internal fun localizedEngineSource(source: String): String {
    return when {
        source.contains("Room Cache", ignoreCase = true) -> stringResource(R.string.engine_cache)
        source.contains("Eco Lite", ignoreCase = true) -> stringResource(R.string.quota_tier_eco_badge)
        source.contains("Standard AI", ignoreCase = true) -> stringResource(R.string.quota_tier_primary_badge)
        source.contains("Local Sensei", ignoreCase = true) -> stringResource(R.string.quota_action_local_title)
        source.contains("Offline Coach", ignoreCase = true) -> stringResource(R.string.engine_offline)
        source.contains("Daily cap", ignoreCase = true) -> stringResource(R.string.engine_offline_cap)
        source.contains("Offline Fallback", ignoreCase = true) -> stringResource(R.string.engine_offline_fallback)
        source.contains("Firebase AI", ignoreCase = true) -> stringResource(R.string.engine_firebase)
        source.contains("BYOK", ignoreCase = true) -> stringResource(R.string.engine_byok)
        else -> source
    }
}

@Composable
internal fun localizedScenarioTitle(title: String): String {
    return when (title) {
        "Tokyo Café Order" -> stringResource(R.string.scenario_tokyo_cafe_title)
        "Parisian Boulangerie" -> stringResource(R.string.scenario_paris_boulangerie_title)
        "Madrid Tapas Bar" -> stringResource(R.string.scenario_madrid_tapas_title)
        "Seoul Night Market" -> stringResource(R.string.scenario_seoul_market_title)
        "Florence Gelateria" -> stringResource(R.string.scenario_rome_gelato_title)
        "Berlin Tech Meetup" -> stringResource(R.string.scenario_berlin_tech_title)
        "Shanghai Teahouse" -> stringResource(R.string.scenario_shanghai_tea_title)
        "London Studio Coffee" -> stringResource(R.string.scenario_london_interview_title)
        else -> title
    }
}

fun getFlagForLanguage(lang: String): String {
    return when (lang.lowercase()) {
        "japanese", "ja" -> "🇯🇵"
        "french", "fr" -> "🇫🇷"
        "spanish", "es" -> "🇪🇸"
        "german", "de" -> "🇩🇪"
        "korean", "ko" -> "🇰🇷"
        "mandarin", "chinese", "zh" -> "🇨🇳"
        "italian", "it" -> "🇮🇹"
        else -> "🇺🇸"
    }
}
