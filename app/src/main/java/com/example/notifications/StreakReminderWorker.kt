package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.widget.DojoWidgetProvider
import com.example.widget.DojoWidgetSnapshot
import com.example.widget.DojoWidgetStore

enum class ReminderBodyKind {
    STREAK_AND_DUE_AND_QUESTS,
    STREAK_AND_DUE,
    STREAK_ONLY,
    DUE_ONLY,
    QUESTS_READY
}

data class SmartReminderDecision(
    val shouldNotify: Boolean,
    val bodyKind: ReminderBodyKind,
    val targetTabKey: String
)

internal object SmartReminderPlanner {
    fun evaluate(snapshot: DojoWidgetSnapshot): SmartReminderDecision {
        val hasDue = snapshot.dueVocabCount > 0
        val hasUnclaimed = snapshot.unclaimedQuestCount > 0
        val hasPendingQuests = snapshot.completedQuests < snapshot.totalQuests

        if (!snapshot.practicedToday) {
            val bodyKind = when {
                hasDue && hasPendingQuests -> ReminderBodyKind.STREAK_AND_DUE_AND_QUESTS
                hasDue -> ReminderBodyKind.STREAK_AND_DUE
                else -> ReminderBodyKind.STREAK_ONLY
            }
            val targetTab = when {
                hasUnclaimed -> DojoWidgetSnapshot.TAB_LEAGUE
                hasDue && snapshot.currentStreak == 0 -> DojoWidgetSnapshot.TAB_VOCAB
                else -> DojoWidgetSnapshot.TAB_COACH
            }
            return SmartReminderDecision(
                shouldNotify = true,
                bodyKind = bodyKind,
                targetTabKey = targetTab
            )
        }

        // Streak is already safe today: only nudge gently if quest rewards are waiting or words are due.
        return when {
            hasUnclaimed -> SmartReminderDecision(
                shouldNotify = true,
                bodyKind = ReminderBodyKind.QUESTS_READY,
                targetTabKey = DojoWidgetSnapshot.TAB_LEAGUE
            )
            hasDue -> SmartReminderDecision(
                shouldNotify = true,
                bodyKind = ReminderBodyKind.DUE_ONLY,
                targetTabKey = DojoWidgetSnapshot.TAB_VOCAB
            )
            else -> SmartReminderDecision(
                shouldNotify = false,
                bodyKind = ReminderBodyKind.STREAK_ONLY,
                targetTabKey = DojoWidgetSnapshot.TAB_COACH
            )
        }
    }
}

class StreakReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Refresh home screen widget snapshot even if notifications are disabled or already satisfied.
        val snapshot = DojoWidgetStore.loadLiveSnapshot(applicationContext)
        DojoWidgetProvider.refreshAll(applicationContext, dueVocabOverride = snapshot.dueVocabCount)

        if (!StreakReminderPreferences.isEnabled(applicationContext)) {
            return Result.success()
        }

        val decision = SmartReminderPlanner.evaluate(snapshot)
        if (!decision.shouldNotify) {
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                return Result.success()
            }
        }

        ensureChannel(applicationContext)

        val primaryIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_START_TAB, decision.targetTabKey)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            primaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (decision.bodyKind) {
            ReminderBodyKind.QUESTS_READY ->
                applicationContext.getString(R.string.reminder_notif_title_quests)
            ReminderBodyKind.DUE_ONLY ->
                applicationContext.getString(R.string.reminder_notif_title_due)
            else ->
                applicationContext.getString(R.string.reminder_notif_title)
        }
        val body = when (decision.bodyKind) {
            ReminderBodyKind.STREAK_AND_DUE_AND_QUESTS -> applicationContext.getString(
                R.string.reminder_notif_body_full,
                snapshot.currentStreak,
                snapshot.dueVocabCount,
                (snapshot.totalQuests - snapshot.completedQuests).coerceAtLeast(0)
            )
            ReminderBodyKind.STREAK_AND_DUE -> applicationContext.getString(
                R.string.reminder_notif_body_streak_due,
                snapshot.currentStreak,
                snapshot.dueVocabCount
            )
            ReminderBodyKind.STREAK_ONLY -> applicationContext.getString(
                R.string.reminder_notif_body_format,
                snapshot.currentStreak
            )
            ReminderBodyKind.DUE_ONLY -> applicationContext.getString(
                R.string.reminder_notif_body_due_only,
                snapshot.dueVocabCount
            )
            ReminderBodyKind.QUESTS_READY -> applicationContext.getString(
                R.string.reminder_notif_body_quests_ready,
                snapshot.unclaimedQuestCount
            )
        }

        val actionLabelRes = when (decision.targetTabKey) {
            DojoWidgetSnapshot.TAB_VOCAB -> R.string.reminder_notif_action_vocab
            DojoWidgetSnapshot.TAB_LEAGUE -> R.string.reminder_notif_action_quests
            else -> R.string.reminder_notif_action_coach
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                0,
                applicationContext.getString(actionLabelRes),
                pendingIntent
            )

        // Add quick Vocab action when reminding about streak AND due words are also waiting.
        if (snapshot.dueVocabCount > 0 && decision.targetTabKey != DojoWidgetSnapshot.TAB_VOCAB) {
            val vocabIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_START_TAB, DojoWidgetSnapshot.TAB_VOCAB)
            }
            val vocabPending = PendingIntent.getActivity(
                applicationContext,
                NOTIFICATION_ID + 1,
                vocabIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                applicationContext.getString(R.string.reminder_notif_action_vocab),
                vocabPending
            )
        }

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, builder.build())
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "sensei_streak_reminders"
        const val NOTIFICATION_ID = 4012

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
