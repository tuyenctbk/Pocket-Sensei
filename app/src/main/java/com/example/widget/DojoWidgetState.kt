package com.example.widget

import android.content.Context
import com.example.analytics.DailyQuestManager
import com.example.analytics.EngagementDecisionEngine
import com.example.data.local.SenseiLocalDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DojoWidgetSnapshot(
    val currentStreak: Int = 0,
    val practicedToday: Boolean = false,
    val dueVocabCount: Int = 0,
    val completedQuests: Int = 0,
    val totalQuests: Int = 3,
    val unclaimedQuestCount: Int = 0
) {
    val primaryActionTab: String
        get() = when {
            unclaimedQuestCount > 0 -> TAB_LEAGUE
            dueVocabCount > 0 -> TAB_VOCAB
            else -> TAB_COACH
        }

    val questProgressPercent: Int
        get() = if (totalQuests <= 0) 0 else ((completedQuests * 100) / totalQuests).coerceIn(0, 100)

    companion object {
        const val TAB_COACH = "coach"
        const val TAB_ROLEPLAY = "roleplay"
        const val TAB_VOCAB = "vocab"
        const val TAB_LEAGUE = "league"
    }
}

object DojoWidgetStore {
    private const val ENGAGEMENT_PREFS = "pocket_sensei_engagement_prefs"
    private const val WIDGET_PREFS = "pocket_sensei_widget_cache"
    private const val KEY_DUE_VOCAB_COUNT = "cached_due_vocab_count"

    fun cacheDueVocabCount(context: Context, dueCount: Int) {
        context.applicationContext
            .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DUE_VOCAB_COUNT, dueCount.coerceAtLeast(0))
            .apply()
    }

    fun readCachedDueVocabCount(context: Context): Int {
        return context.applicationContext
            .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_DUE_VOCAB_COUNT, 0)
            .coerceAtLeast(0)
    }

    fun readSnapshot(
        context: Context,
        dueVocabOverride: Int? = null
    ): DojoWidgetSnapshot {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(ENGAGEMENT_PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val streakState = EngagementDecisionEngine.computeDailyStreakReadState(
            lastPracticeDay = prefs.getString("daily_streak_last_day", null),
            storedStreak = prefs.getInt("daily_streak_count", 0),
            storedBestStreak = prefs.getInt("daily_streak_best", 0),
            todayDay = today,
            storedFreezes = prefs.getInt("daily_streak_freezes", 0)
        )
        val questSnapshot = DailyQuestManager(appContext).state.value
        val dueCount = (dueVocabOverride ?: readCachedDueVocabCount(appContext)).coerceAtLeast(0)

        return DojoWidgetSnapshot(
            currentStreak = streakState.currentStreak,
            practicedToday = streakState.practicedToday,
            dueVocabCount = dueCount,
            completedQuests = questSnapshot.completedCount,
            totalQuests = questSnapshot.quests.size.coerceAtLeast(1),
            unclaimedQuestCount = questSnapshot.unclaimedCount
        )
    }

    suspend fun loadLiveSnapshot(context: Context): DojoWidgetSnapshot {
        val appContext = context.applicationContext
        val dueCount = runCatching {
            SenseiLocalDatabase.getInstance(appContext).vocabularyWordDao().countDueWords()
        }.getOrElse { readCachedDueVocabCount(appContext) }
        cacheDueVocabCount(appContext, dueCount)
        return readSnapshot(appContext, dueVocabOverride = dueCount)
    }
}
