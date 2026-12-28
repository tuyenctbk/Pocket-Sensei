package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.PronunciationResult

@Composable
internal fun PronunciationResultCard(
    result: PronunciationResult,
    hasRecordedAudio: Boolean = false,
    isPlayingRecording: Boolean = false,
    onPlayMine: () -> Unit = {},
    onPlaySensei: () -> Unit = {},
    onShareCard: () -> Unit = {},
    onNextPhrase: (() -> Unit)? = null,
    showSupportMicroFooter: Boolean = false,
    onSupportClick: () -> Unit = {},
    onUnlockByokClick: (() -> Unit)? = null,
    onSave: () -> Unit = {}
) {
    val scoreColor = when {
        result.score >= 85 -> Color(0xFF34D399)
        result.score >= 70 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.result_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = result.encouragement,
                        fontSize = 12.sp,
                        color = Color(0xFFA5B4FC)
                    )
                }

                val animatedScore by animateIntAsState(
                    targetValue = result.score.coerceIn(0, 100),
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "scoreCounter"
                )
                val animatedSweep by animateFloatAsState(
                    targetValue = (result.score.coerceIn(0, 100) / 100f) * 360f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                    label = "scoreArc"
                )

                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 4.dp.toPx()
                        drawArc(
                            color = scoreColor.copy(alpha = 0.2f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = scoreColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$animatedScore",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scoreColor
                        )
                        Text(
                            text = stringResource(R.string.result_score_denominator),
                            fontSize = 9.sp,
                            color = scoreColor
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ScoreBar(stringResource(R.string.result_phonetic_precision), result.phoneticAccuracy)
                ScoreBar(stringResource(R.string.result_pitch_accent), result.intonationPitch)
                ScoreBar(stringResource(R.string.result_fluency_rhythm), result.fluency)
            }

            PitchContourVisualizer(result = result)

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF312E81)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = stringResource(R.string.cd_mouth_coach),
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.result_placement_tip_title),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCD34D)
                        )
                        Text(
                            text = result.coachingTip,
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            if (result.mispronouncedParts.isNotEmpty()) {
                Column {
                    Text(
                        text = stringResource(R.string.result_phonemes_to_refine),
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        result.mispronouncedParts.forEach { part ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.25f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = part,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFCA5A5),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (result.nativePhrasings.isNotEmpty()) {
                Column {
                    Text(
                        text = stringResource(R.string.result_native_phrasings),
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    result.nativePhrasings.forEach { phrase ->
                        Text(
                            text = stringResource(R.string.bullet_item_format, phrase),
                            fontSize = 12.sp,
                            color = Color(0xFFC7D2FE)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasRecordedAudio) {
                    OutlinedButton(
                        onClick = onPlayMine,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("result_play_mine_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFBBF24))
                    ) {
                        Icon(
                            imageVector = if (isPlayingRecording) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (isPlayingRecording) R.string.coach_stop_mine else R.string.coach_play_mine
                            ),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPlaySensei,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("result_play_sensei_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA5B4FC))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.result_play_sensei),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onShareCard,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("share_milestone_card_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF34D399))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.share_card_btn),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            if (onNextPhrase != null) {
                Button(
                    onClick = onNextPhrase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("coach_next_phrase_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4F46E5),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.coach_btn_next_phrase),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF312E81))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("eval_engine_source_badge")
                ) {
                    Text(
                        text = localizedEngineSource(result.engineSource),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF34D399).copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.cd_synced),
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.result_saved_to_vocab),
                        fontSize = 11.sp,
                        color = Color(0xFF34D399)
                    )
                }
            }

            if (onUnlockByokClick != null &&
                (result.engineSource.contains("Daily cap", ignoreCase = true) ||
                    result.engineSource.contains("Offline", ignoreCase = true) ||
                    result.engineSource.contains("Local Sensei", ignoreCase = true) ||
                    result.engineSource.contains("On-Device", ignoreCase = true))
            ) {
                OutlinedButton(
                    onClick = onUnlockByokClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("result_unlock_byok_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFDE68A))
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ai_byok_add_prompt),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showSupportMicroFooter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF312E81).copy(alpha = 0.65f))
                        .clickable { onSupportClick() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("post_op_support_footer"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.result_support_micro_footer),
                        fontSize = 11.sp,
                        color = Color(0xFFC7D2FE),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.result_support_cta_arrow),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF472B6)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, score: Int) {
    val clamped = score.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "scoreBarProgress"
    )
    val barColor = when {
        clamped >= 85 -> Color(0xFF34D399)
        clamped >= 70 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 11.sp, color = Color(0xFFC7D2FE))
            Text(
                text = stringResource(R.string.percent_format, clamped),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = Color(0xFF312E81)
        )
    }
}

@Composable
private fun PitchContourVisualizer(result: PronunciationResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141233)),
        border = BorderStroke(1.dp, Color(0xFF312E81))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pitch_comparison_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (result.hasMeasuredAudioContour) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF064E3B))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("live_f0_badge")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = stringResource(R.string.pitch_live_mic_badge),
                                fontSize = 9.sp,
                                color = Color(0xFF6EE7B7),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF312E81))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = result.pitchContourType,
                            fontSize = 10.sp,
                            color = Color(0xFFA5B4FC),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val targetPath = remember { Path() }
            val learnerPath = remember { Path() }
            val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
            val revealProgress = remember(result.targetPitchPoints, result.learnerPitchPoints) { Animatable(0f) }
            LaunchedEffect(result.targetPitchPoints, result.learnerPitchPoints) {
                revealProgress.snapTo(0f)
                revealProgress.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                val w = size.width
                val h = size.height
                val gridColor = Color(0xFF312E81)

                drawLine(gridColor.copy(alpha = 0.7f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), 1.dp.toPx())
                drawLine(gridColor.copy(alpha = 0.7f), Offset(0f, h * 0.50f), Offset(w, h * 0.50f), 1.dp.toPx())
                drawLine(gridColor.copy(alpha = 0.7f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), 1.dp.toPx())

                fun pointsToOffsets(points: List<Int>): List<Offset> {
                    val safe = if (points.size >= 2) points else listOf(50, 75, 60, 45)
                    return safe.mapIndexed { idx, value ->
                        val x = (idx.toFloat() / (safe.size - 1).coerceAtLeast(1)) * (w - 24f) + 12f
                        val normalizedY = 1f - (value.coerceIn(10, 95) / 100f)
                        val y = (normalizedY * (h - 20f)) + 10f
                        Offset(x, y)
                    }
                }

                fun populateSmoothPath(path: Path, offsets: List<Offset>) {
                    path.reset()
                    if (offsets.isEmpty()) return
                    path.moveTo(offsets.first().x, offsets.first().y)
                    for (i in 0 until offsets.size - 1) {
                        val p0 = offsets[i]
                        val p1 = offsets[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val targetOffsets = pointsToOffsets(result.targetPitchPoints)
                val learnerOffsets = pointsToOffsets(result.learnerPitchPoints)
                populateSmoothPath(targetPath, targetOffsets)
                populateSmoothPath(learnerPath, learnerOffsets)

                val clipRight = w * revealProgress.value.coerceIn(0.01f, 1f)
                clipRect(left = 0f, top = 0f, right = clipRight, bottom = h) {
                    drawPath(
                        path = targetPath,
                        color = Color(0xFF34D399),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = learnerPath,
                        color = Color(0xFFFBBF24),
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = dashedEffect
                        )
                    )
                    targetOffsets.forEach { pt ->
                        drawCircle(color = Color(0xFF34D399), radius = 4.dp.toPx(), center = pt)
                    }
                    learnerOffsets.forEach { pt ->
                        drawCircle(color = Color(0xFFFBBF24), radius = 3.5.dp.toPx(), center = pt)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF34D399)))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.pitch_legend_native),
                        fontSize = 10.sp,
                        color = Color(0xFF34D399)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFBBF24)))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.pitch_legend_yours),
                        fontSize = 10.sp,
                        color = Color(0xFFFBBF24)
                    )
                }
            }

            if (result.pitchGuidance.isNotBlank()) {
                Text(
                    text = result.pitchGuidance,
                    fontSize = 11.sp,
                    color = Color(0xFFC7D2FE),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
internal fun DailyDojoGoalCard(
    doneCount: Int,
    targetCount: Int,
    streakCount: Int = 0,
    practicedToday: Boolean = false,
    justUnlockedStreak: Boolean = false
) {
    val safeTarget = targetCount.coerceAtLeast(1)
    val clampedProgress by animateFloatAsState(
        targetValue = (doneCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "dailyGoalProgress"
    )
    val isMet = doneCount >= safeTarget
    val borderColor by animateColorAsState(
        targetValue = if (isMet) Color(0xFF34D399) else Color(0xFF312E81),
        label = "dailyGoalBorder"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_goal_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF191642)),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isMet) Icons.Default.CheckCircle else Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (isMet) Color(0xFF34D399) else Color(0xFFFBBF24),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.daily_goal_title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (practicedToday) Color(0xFF431407) else Color(0xFF312E81))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("coach_streak_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = stringResource(R.string.cd_streak),
                            tint = if (practicedToday) Color(0xFFF97316) else Color(0xFFA5B4FC),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.streak_day_format, streakCount),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (practicedToday) Color(0xFFFDBA74) else Color(0xFFC7D2FE)
                        )
                    }

                    if (isMet) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF064E3B))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.daily_goal_completed_badge),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.daily_goal_progress_format, doneCount, safeTarget),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA5B4FC)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = justUnlockedStreak && streakCount > 0) {
                Text(
                    text = stringResource(R.string.streak_new_day_banner_format, streakCount),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFDBA74),
                    modifier = Modifier.testTag("coach_streak_unlocked_banner")
                )
            }

            LinearProgressIndicator(
                progress = { clampedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isMet) Color(0xFF34D399) else Color(0xFFFBBF24),
                trackColor = Color(0xFF0F0E26)
            )
        }
    }
}
