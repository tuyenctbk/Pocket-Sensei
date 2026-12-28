package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.analytics.AchievementBadgeManager
import com.example.donation.DonationChannel
import com.example.ui.LearningTab
import com.example.ui.MainViewModel
import com.example.ui.components.GuestTierUnlockBanner
import com.example.ui.components.ValueReceiptCard
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
internal fun ProfileScreen(
    viewModel: MainViewModel,
    isActiveSupporter: Boolean,
    successfulOperationsCount: Int,
    onOpenDonationSheet: (DonationChannel) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val sessions by viewModel.sessionsListState.collectAsStateWithLifecycle()
    val dailyStreakState by viewModel.dailyStreakState.collectAsStateWithLifecycle()
    val localWords by viewModel.localVocabularyState.collectAsStateWithLifecycle()
    val masteryDistribution by viewModel.masteryDistributionState.collectAsStateWithLifecycle()
    val weeklyFrequency by viewModel.weeklyPracticeFrequencyState.collectAsStateWithLifecycle()
    val dueVocabCount by viewModel.dueVocabCountState.collectAsStateWithLifecycle()
    val activeCostume by viewModel.senseiCostume.collectAsStateWithLifecycle()
    val recentEvents by viewModel.recentAppEvents.collectAsStateWithLifecycle()
    val totalEventCount by viewModel.totalAppEventCount.collectAsStateWithLifecycle()
    val quotaSnapshot by viewModel.quotaState.collectAsStateWithLifecycle()
    val aiSettings by viewModel.aiSettingsState.collectAsStateWithLifecycle()
    val cachedEvalCount by viewModel.cachedEvalCount.collectAsStateWithLifecycle()
    val reminderEnabled by viewModel.streakReminderEnabled.collectAsStateWithLifecycle()
    val reminderHour by viewModel.streakReminderHour.collectAsStateWithLifecycle()
    val customPhrases by viewModel.customPhrasesState.collectAsStateWithLifecycle()
    val customScenarios by viewModel.customScenariosState.collectAsStateWithLifecycle()
    val dailyQuests by viewModel.dailyQuestsState.collectAsStateWithLifecycle()

    val effectiveStreakCount = if (dailyStreakState.lastPracticeDay != null) {
        dailyStreakState.currentStreak
    } else {
        (profile?.currentStreak ?: 0L).toInt()
    }
    val effectiveMasteredWords = maxOf(
        (profile?.wordsMastered ?: 0L).toInt(),
        localWords.count { it.masteryLevel >= 4 }
    )
    val effectiveTotalXp = ((profile?.wordsMastered ?: 0L) * 50L) +
        ((profile?.totalMinutesPracticed ?: 0L) * 20L) +
        dailyQuests.totalBonusXpEarned
    val badgeSummary = remember(effectiveTotalXp, dailyStreakState.bestStreak, effectiveStreakCount, effectiveMasteredWords) {
        AchievementBadgeManager.computeBadges(
            totalXp = effectiveTotalXp,
            bestStreakDays = maxOf(dailyStreakState.bestStreak, effectiveStreakCount),
            masteredWords = effectiveMasteredWords
        )
    }
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Profile Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, Color(0xFF312E81))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val safeDisplayName = user?.displayName?.takeIf { it.isNotBlank() }
                    val safeEmail = user?.email?.takeIf { it.isNotBlank() }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF6366F1), Color(0xFFA855F7))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (safeDisplayName ?: "S").take(1).uppercase(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = safeDisplayName ?: stringResource(R.string.profile_default_name),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = safeEmail ?: if (user != null) {
                                stringResource(R.string.profile_signed_in_google)
                            } else {
                                stringResource(R.string.profile_guest_mode)
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFA5B4FC)
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF312E81))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.profile_tier_badge),
                                fontSize = 10.sp,
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Sensei 3D Avatar Wardrobe Selector
        item {
            val costumes = listOf(
                "traditional" to stringResource(R.string.costume_traditional),
                "crimson" to stringResource(R.string.costume_crimson),
                "cyber" to stringResource(R.string.costume_cyber),
                "sakura" to stringResource(R.string.costume_sakura)
            )
            Column {
                Text(
                    text = stringResource(R.string.profile_outfit_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(costumes) { (id, label) ->
                        FilterChip(
                            selected = activeCostume == id,
                            onClick = { viewModel.setSenseiCostume(id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            label = { Text(label, fontSize = 11.sp) },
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
        }

        // Stats Grid
        item {
            Text(
                text = stringResource(R.string.profile_stats_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.profile_stat_streak),
                    value = if (effectiveStreakCount == 1) {
                        stringResource(R.string.streak_day_format, effectiveStreakCount)
                    } else {
                        stringResource(R.string.profile_stat_streak_value, effectiveStreakCount)
                    },
                    icon = Icons.Default.LocalFireDepartment,
                    color = Color(0xFFF97316)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.profile_stat_mastered),
                    value = "${maxOf(profile?.wordsMastered ?: 0L, localWords.count { it.masteryLevel >= 4 }.toLong())}",
                    icon = Icons.Default.EmojiEvents,
                    color = Color(0xFFFBBF24)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.profile_stat_practice_time),
                    value = stringResource(
                        R.string.profile_stat_practice_value,
                        (profile?.totalMinutesPracticed ?: 5L).toInt()
                    ),
                    icon = Icons.Default.School,
                    color = Color(0xFF38BDF8)
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.profile_stat_avg_accuracy),
                    value = stringResource(R.string.percent_format, (profile?.avgPronunciationScore ?: 85L).toInt()),
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF34D399)
                )
            }
        }

        // Milestone Achievement Badges (XP, Streak & Vocabulary Mastery)
        item {
            MilestoneBadgesCard(summary = badgeSummary)
        }

        // Room-backed Vocabulary Mastery Breakdown & 7-Day Activity Chart
        item {
            ProfileMasteryAnalyticsCard(
                totalWords = localWords.size,
                dueCount = dueVocabCount,
                distribution = masteryDistribution,
                weeklyFrequency = weeklyFrequency,
                onOpenVocabTab = { viewModel.setTab(LearningTab.VOCAB) }
            )
        }

        // Recent Sessions
        item {
            Text(
                text = stringResource(R.string.profile_recent_sessions_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (sessions.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.profile_no_sessions),
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        } else {
            items(sessions.take(5)) { sess ->
                SessionCard(session = sess)
            }
        }

        // Local Room Cache & App Event Telemetry Summary
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, Color(0xFF312E81))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.profile_telemetry_title),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(
                                R.string.profile_telemetry_counts,
                                localWords.size,
                                totalEventCount
                            ),
                            fontSize = 11.sp,
                            color = Color(0xFF34D399),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    recentEvents.take(3).forEach { ev ->
                        Text(
                            text = stringResource(R.string.profile_event_row_format, ev.category, ev.eventName),
                            fontSize = 11.sp,
                            color = Color(0xFFA5B4FC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.shareAppManually() },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_app_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA5B4FC))
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.profile_btn_share_app), fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.rateAppManually() },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("rate_app_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.profile_btn_rate_app), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Today's AI Value Receipt & Guest-to-Google Tier Unlock
        item {
            val receipt = remember(quotaSnapshot) { viewModel.getValueReceipt() }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ValueReceiptCard(receipt = receipt)
                if (!quotaSnapshot.isSignedIn) {
                    GuestTierUnlockBanner(onSignIn = onSignOut)
                }
            }
        }

        // Zero-Cost AI Coaching Engine & Personal BYOK Key Settings
        item {
            AiModeSettingsCard(
                settings = aiSettings,
                cachedEvalCount = cachedEvalCount,
                onModeSelected = { mode -> viewModel.setAiCoachingMode(mode) },
                onSaveByokKey = { key -> viewModel.saveByokApiKey(key) },
                onToggleEcoLite = { enabled -> viewModel.toggleEcoLiteMode(enabled) }
            )
        }

        // Opt-In Daily Evening Streak Reminder (WorkManager)
        item {
            val context = LocalContext.current
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted) {
                    viewModel.setStreakReminderEnabled(true, reminderHour)
                } else {
                    viewModel.setStreakReminderEnabled(false, reminderHour)
                    Toast.makeText(
                        context,
                        context.getString(R.string.reminder_permission_denied),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            StreakReminderSettingsCard(
                enabled = reminderEnabled,
                reminderHour = reminderHour,
                onToggle = { wantEnabled ->
                    if (!wantEnabled) {
                        viewModel.setStreakReminderEnabled(false, reminderHour)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.setStreakReminderEnabled(true, reminderHour)
                        } else {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        viewModel.setStreakReminderEnabled(true, reminderHour)
                    }
                },
                onSelectHour = { hour ->
                    viewModel.setStreakReminderEnabled(true, hour)
                }
            )
        }

        // Zero-permission Local Backup, Export & Restore (CSV / JSON)
        item {
            ProfileBackupSection(
                viewModel = viewModel,
                wordsCount = localWords.size,
                phrasesCount = customPhrases.size,
                scenariosCount = customScenarios.size
            )
        }

        // Static Support Development & Privacy Section
        item {
            ProfileSupportSection(
                isActiveSupporter = isActiveSupporter,
                successfulOperationsCount = successfulOperationsCount,
                onOpenDonationSheet = onOpenDonationSheet,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy
            )
        }

        // Interactive App Tour Replay & Sign Out
        item {
            OutlinedButton(
                onClick = onReplayOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("replay_onboarding_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF4F46E5)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC7D2FE))
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.profile_btn_replay_onboarding))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF312E81))
            ) {
                Text(stringResource(R.string.profile_btn_sign_out), color = Color(0xFFFCA5A5))
            }
        }
    }
}
