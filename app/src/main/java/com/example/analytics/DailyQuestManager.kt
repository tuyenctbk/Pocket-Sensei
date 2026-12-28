package com.example.analytics

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

enum class DailyQuestType {
    COACH_CHECKS,
    ROLEPLAY_TURNS,
    VOCAB_REVIEWS
}

data class DailyQuestItem(
    val id: String,
    val type: DailyQuestType,
    val progress: Int,
    val target: Int,
    val rewardXp: Int,
    val isClaimed: Boolean
) {
    val clampedProgress: Int get() = progress.coerceIn(0, target)
    val isCompleted: Boolean get() = progress >= target
    val isClaimable: Boolean get() = isCompleted && !isClaimed
}

data class DailyQuestsSnapshot(
    val dayKey: String = "",
    val quests: List<DailyQuestItem> = emptyList(),
    val totalBonusXpEarned: Long = 0L
) {
    val unclaimedCount: Int get() = quests.count { it.isClaimable }
    val completedCount: Int get() = quests.count { it.isCompleted }
}

/**
 * Tracks 3 achievable Daily Dojo Quests (Coach, Roleplay, Vocab) with automatic
 * local-midnight reset and persistent claimable XP rewards that work in both
 * offline/guest and cloud-synced modes.
 */
class DailyQuestManager(
    context: Context?,
    private val dayKeyProvider: () -> String = { defaultLocalDayKey() }
) {
    private val prefs: SharedPreferences? = context
        ?.applicationContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // In-memory backing store used when prefs is null (unit tests) or as live cache.
    private val memoryInts = mutableMapOf<String, Int>()
    private val memoryBools = mutableMapOf<String, Boolean>()
    private var memoryDayKey: String = ""
    private var memoryTotalBonusXp: Long = 0L

    private val _state = MutableStateFlow(buildSnapshot(ensureCurrentDay()))
    val state: StateFlow<DailyQuestsSnapshot> = _state.asStateFlow()

    fun refreshForCurrentDay() {
        val day = ensureCurrentDay()
        _state.value = buildSnapshot(day)
    }

    fun recordCoachCheck(count: Int = 1) {
        if (count <= 0) return
        incrementQuest(QUEST_COACH_CHECKS, count)
    }

    fun recordRoleplayTurn(count: Int = 1) {
        if (count <= 0) return
        incrementQuest(QUEST_ROLEPLAY_TURNS, count)
    }

    fun recordVocabProgress(count: Int = 1) {
        if (count <= 0) return
        incrementQuest(QUEST_VOCAB_REVIEWS, count)
    }

    /**
     * Claims the XP reward for a completed, unclaimed quest.
     * Returns the earned XP (> 0) if newly claimed, or 0 if not eligible / already claimed.
     */
    fun claimQuest(questId: String): Int {
        val day = ensureCurrentDay()
        val spec = questSpecs.firstOrNull { it.id == questId } ?: return 0
        val currentProgress = readInt(progressKey(spec.id))
        val alreadyClaimed = readBool(claimedKey(spec.id))
        if (currentProgress < spec.target || alreadyClaimed) return 0

        writeBool(claimedKey(spec.id), true)
        val newBonus = readTotalBonusXp() + spec.rewardXp.toLong()
        writeTotalBonusXp(newBonus)
        _state.value = buildSnapshot(day)
        return spec.rewardXp
    }

    private fun incrementQuest(questId: String, delta: Int) {
        val day = ensureCurrentDay()
        val key = progressKey(questId)
        val updated = readInt(key) + delta
        writeInt(key, updated)
        _state.value = buildSnapshot(day)
    }

    private fun ensureCurrentDay(): String {
        val today = dayKeyProvider()
        val storedDay = readDayKey()
        if (storedDay != today) {
            questSpecs.forEach { spec ->
                writeInt(progressKey(spec.id), 0)
                writeBool(claimedKey(spec.id), false)
            }
            writeDayKey(today)
        }
        return today
    }

    private fun buildSnapshot(dayKey: String): DailyQuestsSnapshot {
        val items = questSpecs.map { spec ->
            DailyQuestItem(
                id = spec.id,
                type = spec.type,
                progress = readInt(progressKey(spec.id)),
                target = spec.target,
                rewardXp = spec.rewardXp,
                isClaimed = readBool(claimedKey(spec.id))
            )
        }
        return DailyQuestsSnapshot(
            dayKey = dayKey,
            quests = items,
            totalBonusXpEarned = readTotalBonusXp()
        )
    }

    private fun readDayKey(): String = prefs?.getString(KEY_LAST_DAY, "") ?: memoryDayKey

    private fun writeDayKey(day: String) {
        memoryDayKey = day
        prefs?.edit()?.putString(KEY_LAST_DAY, day)?.apply()
    }

    private fun readTotalBonusXp(): Long = prefs?.getLong(KEY_TOTAL_BONUS_XP, 0L) ?: memoryTotalBonusXp

    private fun writeTotalBonusXp(value: Long) {
        memoryTotalBonusXp = value
        prefs?.edit()?.putLong(KEY_TOTAL_BONUS_XP, value)?.apply()
    }

    private fun readInt(key: String): Int = prefs?.getInt(key, 0) ?: (memoryInts[key] ?: 0)

    private fun writeInt(key: String, value: Int) {
        memoryInts[key] = value
        prefs?.edit()?.putInt(key, value)?.apply()
    }

    private fun readBool(key: String): Boolean = prefs?.getBoolean(key, false) ?: (memoryBools[key] ?: false)

    private fun writeBool(key: String, value: Boolean) {
        memoryBools[key] = value
        prefs?.edit()?.putBoolean(key, value)?.apply()
    }

    private fun progressKey(id: String) = "quest_progress_$id"
    private fun claimedKey(id: String) = "quest_claimed_$id"

    private data class QuestSpec(
        val id: String,
        val type: DailyQuestType,
        val target: Int,
        val rewardXp: Int
    )

    companion object {
        private const val PREFS_NAME = "sensei_daily_quests"
        private const val KEY_LAST_DAY = "last_day_key"
        private const val KEY_TOTAL_BONUS_XP = "total_bonus_xp_earned"

        const val QUEST_COACH_CHECKS = "coach_checks"
        const val QUEST_ROLEPLAY_TURNS = "roleplay_turns"
        const val QUEST_VOCAB_REVIEWS = "vocab_reviews"

        private val questSpecs = listOf(
            QuestSpec(QUEST_COACH_CHECKS, DailyQuestType.COACH_CHECKS, target = 3, rewardXp = 75),
            QuestSpec(QUEST_ROLEPLAY_TURNS, DailyQuestType.ROLEPLAY_TURNS, target = 2, rewardXp = 60),
            QuestSpec(QUEST_VOCAB_REVIEWS, DailyQuestType.VOCAB_REVIEWS, target = 3, rewardXp = 65)
        )

        fun defaultLocalDayKey(): String {
            val cal = Calendar.getInstance()
            return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}
