package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyWord

enum class MasteryFilter {
    ALL,
    DUE_TODAY,
    NEEDS_REVIEW,
    LEARNING,
    MASTERED
}

enum class MasteryStatus {
    NEEDS_REVIEW,
    LEARNING,
    MASTERED
}

data class MasteryCounts(
    val total: Int,
    val dueToday: Int,
    val needsReview: Int,
    val learning: Int,
    val mastered: Int
)

fun masteryStatusFor(masteryLevel: Int): MasteryStatus = when {
    masteryLevel >= 4 -> MasteryStatus.MASTERED
    masteryLevel == 3 -> MasteryStatus.LEARNING
    else -> MasteryStatus.NEEDS_REVIEW
}

fun computeMasteryCounts(
    words: List<VocabularyWord>,
    nowMs: Long = System.currentTimeMillis()
): MasteryCounts {
    var dueToday = 0
    var needsReview = 0
    var learning = 0
    var mastered = 0
    for (word in words) {
        if (SpacedRepetitionScheduler.isDueForReview(word, nowMs)) {
            dueToday++
        }
        when (masteryStatusFor(word.masteryLevel)) {
            MasteryStatus.NEEDS_REVIEW -> needsReview++
            MasteryStatus.LEARNING -> learning++
            MasteryStatus.MASTERED -> mastered++
        }
    }
    return MasteryCounts(
        total = words.size,
        dueToday = dueToday,
        needsReview = needsReview,
        learning = learning,
        mastered = mastered
    )
}

fun filterVocabularyWords(
    words: List<VocabularyWord>,
    languageFilter: String,
    masteryFilter: MasteryFilter,
    nowMs: Long = System.currentTimeMillis(),
    searchQuery: String = ""
): List<VocabularyWord> {
    val languageMatched = if (languageFilter == "All") {
        words
    } else {
        words.filter { it.language.equals(languageFilter, ignoreCase = true) }
    }

    val query = searchQuery.trim().lowercase()
    val searchMatched = if (query.isEmpty()) {
        languageMatched
    } else {
        languageMatched.filter { item ->
            item.word.lowercase().contains(query) ||
                item.translation.lowercase().contains(query) ||
                item.phonetics.lowercase().contains(query) ||
                item.language.lowercase().contains(query)
        }
    }

    val masteryMatched = when (masteryFilter) {
        MasteryFilter.ALL -> searchMatched
        MasteryFilter.DUE_TODAY -> searchMatched.filter { SpacedRepetitionScheduler.isDueForReview(it, nowMs) }
        MasteryFilter.NEEDS_REVIEW -> searchMatched.filter { masteryStatusFor(it.masteryLevel) == MasteryStatus.NEEDS_REVIEW }
        MasteryFilter.LEARNING -> searchMatched.filter { masteryStatusFor(it.masteryLevel) == MasteryStatus.LEARNING }
        MasteryFilter.MASTERED -> searchMatched.filter { masteryStatusFor(it.masteryLevel) == MasteryStatus.MASTERED }
    }

    return when (masteryFilter) {
        MasteryFilter.DUE_TODAY -> masteryMatched.sortedWith(
            compareBy<VocabularyWord> { it.nextReviewAt }
                .thenBy { it.masteryLevel }
                .thenBy { it.pronunciationScore }
        )
        MasteryFilter.NEEDS_REVIEW -> masteryMatched.sortedWith(
            compareBy<VocabularyWord> { it.masteryLevel }
                .thenBy { it.pronunciationScore }
                .thenByDescending { it.lastPracticedAt }
        )
        else -> masteryMatched.sortedByDescending { it.lastPracticedAt }
    }
}

fun weakestWordForReview(words: List<VocabularyWord>): VocabularyWord? {
    return words.minWithOrNull(
        compareBy<VocabularyWord> { it.masteryLevel }
            .thenBy { it.pronunciationScore }
            .thenBy { it.lastPracticedAt }
    )
}

internal data class MasteryStatusVisuals(
    val label: String,
    val accentColor: Color,
    val containerColor: Color,
    val icon: ImageVector
)

@Composable
internal fun statusVisualsFor(status: MasteryStatus): MasteryStatusVisuals {
    return when (status) {
        MasteryStatus.MASTERED -> MasteryStatusVisuals(
            label = stringResource(R.string.vocab_status_mastered),
            accentColor = Color(0xFF34D399),
            containerColor = Color(0xFF064E3B).copy(alpha = 0.7f),
            icon = Icons.Default.Verified
        )
        MasteryStatus.LEARNING -> MasteryStatusVisuals(
            label = stringResource(R.string.vocab_status_learning),
            accentColor = Color(0xFF38BDF8),
            containerColor = Color(0xFF0C4A6E).copy(alpha = 0.7f),
            icon = Icons.AutoMirrored.Filled.TrendingUp
        )
        MasteryStatus.NEEDS_REVIEW -> MasteryStatusVisuals(
            label = stringResource(R.string.vocab_status_needs_review),
            accentColor = Color(0xFFF59E0B),
            containerColor = Color(0xFF78350F).copy(alpha = 0.65f),
            icon = Icons.Default.Refresh
        )
    }
}

@Composable
internal fun StatusBadgePill(visuals: MasteryStatusVisuals) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(visuals.containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = visuals.icon,
            contentDescription = visuals.label,
            tint = visuals.accentColor,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = visuals.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = visuals.accentColor
        )
    }
}
