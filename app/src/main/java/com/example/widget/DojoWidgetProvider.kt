package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Pocket Sensei Home Screen Widget showing daily streak, due vocabulary reviews,
 * and Daily Dojo Quest progress with one-tap deep links directly into each tab.
 */
class DojoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Render cached state immediately so the widget never flashes empty.
        val cachedSnapshot = DojoWidgetStore.readSnapshot(context)
        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId, cachedSnapshot)
        }

        // Then refresh live Room due-review count asynchronously.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val liveSnapshot = DojoWidgetStore.loadLiveSnapshot(context)
                appWidgetIds.forEach { widgetId ->
                    updateAppWidget(context, appWidgetManager, widgetId, liveSnapshot)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context?, dueVocabOverride: Int? = null) {
            if (context == null) return
            val appContext = context.applicationContext
            if (dueVocabOverride != null) {
                DojoWidgetStore.cacheDueVocabCount(appContext, dueVocabOverride)
            }
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, DojoWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val snapshot = DojoWidgetStore.readSnapshot(appContext, dueVocabOverride)
            ids.forEach { widgetId ->
                updateAppWidget(appContext, manager, widgetId, snapshot)
            }
        }

        internal fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: DojoWidgetSnapshot
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_dojo_summary)

            // Header subtitle reflects urgency cleanly.
            val subtitleText = when {
                snapshot.unclaimedQuestCount > 0 -> context.getString(
                    R.string.widget_subtitle_claim_ready,
                    snapshot.unclaimedQuestCount
                )
                snapshot.practicedToday && snapshot.dueVocabCount == 0 ->
                    context.getString(R.string.widget_subtitle_all_done)
                snapshot.practicedToday ->
                    context.getString(R.string.widget_subtitle_streak_safe)
                else ->
                    context.getString(R.string.widget_subtitle_keep_streak)
            }
            views.setTextViewText(R.id.widget_subtitle, subtitleText)

            // 3 Metric pills: Streak, Due Words, Daily Quests
            views.setTextViewText(R.id.widget_streak_value, "${snapshot.currentStreak}")
            views.setTextViewText(R.id.widget_due_value, "${snapshot.dueVocabCount}")
            views.setTextViewText(
                R.id.widget_quest_value,
                "${snapshot.completedQuests}/${snapshot.totalQuests}"
            )

            // Highlight quest pill when rewards are ready to claim
            views.setInt(
                R.id.widget_quest_pill,
                "setBackgroundResource",
                if (snapshot.unclaimedQuestCount > 0) {
                    R.drawable.widget_pill_highlight_bg
                } else {
                    R.drawable.widget_pill_bg
                }
            )
            views.setViewVisibility(
                R.id.widget_quest_ready_dot,
                if (snapshot.unclaimedQuestCount > 0) View.VISIBLE else View.GONE
            )

            views.setProgressBar(R.id.widget_quest_progress, 100, snapshot.questProgressPercent, false)

            // Smart CTA button
            val ctaText = when {
                snapshot.unclaimedQuestCount > 0 ->
                    context.getString(R.string.widget_cta_claim, snapshot.unclaimedQuestCount)
                snapshot.dueVocabCount > 0 ->
                    context.getString(R.string.widget_cta_review_due, snapshot.dueVocabCount)
                else ->
                    context.getString(R.string.widget_cta_practice)
            }
            views.setTextViewText(R.id.widget_cta_btn, ctaText)

            // Deep link PendingIntents for each interactive zone
            views.setOnClickPendingIntent(
                R.id.widget_root,
                createTabPendingIntent(context, appWidgetId * 10 + 1, DojoWidgetSnapshot.TAB_COACH)
            )
            views.setOnClickPendingIntent(
                R.id.widget_streak_pill,
                createTabPendingIntent(context, appWidgetId * 10 + 2, DojoWidgetSnapshot.TAB_COACH)
            )
            views.setOnClickPendingIntent(
                R.id.widget_due_pill,
                createTabPendingIntent(context, appWidgetId * 10 + 3, DojoWidgetSnapshot.TAB_VOCAB)
            )
            views.setOnClickPendingIntent(
                R.id.widget_quest_pill,
                createTabPendingIntent(context, appWidgetId * 10 + 4, DojoWidgetSnapshot.TAB_LEAGUE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_cta_btn,
                createTabPendingIntent(context, appWidgetId * 10 + 5, snapshot.primaryActionTab)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun createTabPendingIntent(
            context: Context,
            requestCode: Int,
            tabKey: String
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_START_TAB, tabKey)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
