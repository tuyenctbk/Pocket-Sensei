package com.example.analytics

enum class BadgeCategory {
    XP,
    STREAK,
    MASTERY
}

data class MilestoneBadge(
    val id: String,
    val category: BadgeCategory,
    val target: Int,
    val current: Int,
    val isUnlocked: Boolean,
    val xpBonus: Int = 0
) {
    val clampedCurrent: Int
        get() = current.coerceIn(0, target)

    val progressFraction: Float
        get() = if (target <= 0) 1f else (clampedCurrent.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

data class MilestoneBadgeSummary(
    val badges: List<MilestoneBadge>,
    val unlockedCount: Int,
    val totalCount: Int,
    val nextMilestone: MilestoneBadge?
)

object AchievementBadgeManager {

    private data class BadgeSpec(
        val id: String,
        val category: BadgeCategory,
        val target: Int,
        val xpBonus: Int
    )

    private val specs = listOf(
        // XP milestones
        BadgeSpec("xp_300", BadgeCategory.XP, target = 300, xpBonus = 25),
        BadgeSpec("xp_1000", BadgeCategory.XP, target = 1000, xpBonus = 50),
        BadgeSpec("xp_2500", BadgeCategory.XP, target = 2500, xpBonus = 100),
        // Streak milestones
        BadgeSpec("streak_3", BadgeCategory.STREAK, target = 3, xpBonus = 25),
        BadgeSpec("streak_7", BadgeCategory.STREAK, target = 7, xpBonus = 50),
        BadgeSpec("streak_30", BadgeCategory.STREAK, target = 30, xpBonus = 150),
        // Vocabulary mastery milestones
        BadgeSpec("mastery_5", BadgeCategory.MASTERY, target = 5, xpBonus = 25),
        BadgeSpec("mastery_20", BadgeCategory.MASTERY, target = 20, xpBonus = 50),
        BadgeSpec("mastery_50", BadgeCategory.MASTERY, target = 50, xpBonus = 100)
    )

    fun computeBadges(
        totalXp: Long,
        bestStreakDays: Int,
        masteredWords: Int
    ): MilestoneBadgeSummary {
        val safeXp = totalXp.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val safeStreak = bestStreakDays.coerceAtLeast(0)
        val safeMastered = masteredWords.coerceAtLeast(0)

        val badges = specs.map { spec ->
            val current = when (spec.category) {
                BadgeCategory.XP -> safeXp
                BadgeCategory.STREAK -> safeStreak
                BadgeCategory.MASTERY -> safeMastered
            }
            MilestoneBadge(
                id = spec.id,
                category = spec.category,
                target = spec.target,
                current = current,
                isUnlocked = current >= spec.target,
                xpBonus = spec.xpBonus
            )
        }

        val unlockedCount = badges.count { it.isUnlocked }
        val nextMilestone = badges
            .filterNot { it.isUnlocked }
            .maxByOrNull { it.progressFraction }

        return MilestoneBadgeSummary(
            badges = badges,
            unlockedCount = unlockedCount,
            totalCount = badges.size,
            nextMilestone = nextMilestone
        )
    }
}
