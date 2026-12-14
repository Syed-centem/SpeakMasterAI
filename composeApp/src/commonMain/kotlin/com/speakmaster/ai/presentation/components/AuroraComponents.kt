package com.speakmaster.ai.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speakmaster.ai.domain.model.DiffSeverity
import com.speakmaster.ai.domain.model.InterviewTurnEvaluation
import com.speakmaster.ai.domain.model.TeacherTurnEvaluation
import com.speakmaster.ai.presentation.theme.AuroraColors
import com.speakmaster.ai.presentation.theme.AuroraMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Slowly drifting atmospheric aurora light canvas for Midnight Aurora Studio.
 */
@Composable
fun AuroraAmbientCanvas(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition()
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart)
    )

    Canvas(modifier = modifier.fillMaxSize().background(AuroraColors.ObsidianBg)) {
        val c1 = Offset(
            x = size.width * (0.20f + 0.08f * cos(drift)),
            y = size.height * (0.10f + 0.04f * sin(drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuroraColors.ElectricCyan.copy(alpha = 0.13f), Color.Transparent),
                center = c1,
                radius = size.minDimension * 0.90f
            ),
            center = c1,
            radius = size.minDimension * 0.90f
        )

        val c2 = Offset(
            x = size.width * (0.84f + 0.07f * sin(drift * 0.8f)),
            y = size.height * (0.24f + 0.05f * cos(drift * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuroraColors.RoyalViolet.copy(alpha = 0.16f), Color.Transparent),
                center = c2,
                radius = size.minDimension * 0.95f
            ),
            center = c2,
            radius = size.minDimension * 0.95f
        )

        val c3 = Offset(
            x = size.width * 0.50f,
            y = size.height * (0.88f + 0.03f * sin(drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AuroraColors.EmeraldMastery.copy(alpha = 0.08f), Color.Transparent),
                center = c3,
                radius = size.minDimension * 0.80f
            ),
            center = c3,
            radius = size.minDimension * 0.80f
        )
    }
}

@Composable
fun AuroraGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AuroraColors.BorderSubtle,
    containerColor: Color = AuroraColors.GlassCard.copy(alpha = 0.92f),
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f)
    )

    val specularBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.16f),
            borderColor.copy(alpha = 0.65f),
            borderColor.copy(alpha = 0.22f)
        )
    )
    val baseMod = modifier
        .scale(scale)
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.verticalGradient(
                listOf(
                    containerColor.copy(alpha = 0.96f),
                    containerColor.copy(alpha = 0.88f)
                )
            )
        )
        .border(1.dp, specularBrush, RoundedCornerShape(cornerRadius))
        .animateContentSize(animationSpec = AuroraMotion.sizeExpandSpring)

    val clickableMod = if (onClick != null) {
        baseMod.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    } else {
        baseMod
    }

    Column(
        modifier = clickableMod.padding(contentPadding),
        content = content
    )
}

@Composable
fun LiveAudioSpectrumBars(
    audioLevel: Float,
    isActive: Boolean,
    isAiSpeaking: Boolean,
    barCount: Int = 20,
    modifier: Modifier = Modifier
) {
    val smoothed by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 450f)
    )
    val inf = rememberInfiniteTransition()
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing), RepeatMode.Restart)
    )

    Canvas(modifier = modifier.height(26.dp).fillMaxWidth()) {
        val totalW = size.width
        val gap = 4.dp.toPx()
        val barW = ((totalW - gap * (barCount - 1)) / barCount).coerceAtLeast(3.dp.toPx())
        val center = (barCount - 1) / 2f

        for (i in 0 until barCount) {
            val distNorm = 1f - (abs(i - center) / (center + 0.5f)).coerceIn(0f, 1f)
            val wave = if (isActive) {
                0.22f + 0.78f * abs(sin(phase + i * 0.48f)) * (0.25f + smoothed * 0.95f) * (0.45f + 0.55f * distNorm)
            } else {
                0.14f + 0.08f * distNorm
            }
            val barH = (size.height * wave).coerceIn(4.dp.toPx(), size.height)
            val x = i * (barW + gap)
            val y = (size.height - barH) / 2f
            val color = if (isAiSpeaking) AuroraColors.ElectricCyan else AuroraColors.RoyalViolet
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(color, AuroraColors.EmeraldMastery.copy(alpha = 0.75f))),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                alpha = if (isActive) 0.92f else 0.35f
            )
        }
    }
}

@Composable
fun AnimatedFluencyRing(
    score: Float,
    label: String,
    accentColor: Color,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0f, 100f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f)
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val strokeWidth = 7.dp.toPx()
                val arcSize = Size(this.size.width, this.size.height)
                drawArc(
                    color = AuroraColors.BorderSubtle.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    size = arcSize
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(accentColor, AuroraColors.RoyalViolet, accentColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = (animatedScore / 100f) * 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    size = arcSize
                )
            }
            Text(
                text = "${animatedScore.toInt()}%",
                color = AuroraColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = AuroraColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun NeuralWaveformOrb(
    audioLevel: Float,
    isAiSpeaking: Boolean,
    isUserSpeaking: Boolean,
    isActive: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val smoothedLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)
    )
    val inf = rememberInfiniteTransition()
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart)
    )
    val breath by inf.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1_800, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )

    val primaryGlow = when {
        isUserSpeaking -> AuroraColors.EmeraldMastery
        isAiSpeaking -> AuroraColors.ElectricCyan
        isActive -> AuroraColors.RoyalViolet
        else -> AuroraColors.TextMuted
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = size.minDimension * 0.31f * breath
            val amp = baseRadius * (0.08f + smoothedLevel * 0.38f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.34f + smoothedLevel * 0.25f),
                        AuroraColors.RoyalViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.50f
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.50f
            )

            for (ring in 0 until 3) {
                val ringPath = Path()
                val ringOffset = ring * 1.1f
                val ringScale = 1f + ring * 0.14f
                val steps = 72
                for (i in 0..steps) {
                    val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                    val harmonic = sin(theta * (3 + ring) + phase * (if (ring % 2 == 0) 1f else -1.3f) + ringOffset) * 0.6f +
                        cos(theta * 5 - phase * 1.6f) * 0.4f
                    val r = baseRadius * ringScale + harmonic * amp
                    val x = cx + cos(theta) * r
                    val y = cy + sin(theta) * r
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()
                drawPath(
                    path = ringPath,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            AuroraColors.ElectricCyan,
                            AuroraColors.RoyalViolet,
                            primaryGlow,
                            AuroraColors.ElectricCyan
                        ),
                        center = Offset(cx, cy)
                    ),
                    style = Stroke(
                        width = (if (compact) 2.2f else 3.4f - ring * 0.8f).dp.toPx(),
                        cap = StrokeCap.Round
                    ),
                    alpha = (0.90f - ring * 0.24f).coerceAtLeast(0.24f)
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        primaryGlow.copy(alpha = 0.76f),
                        AuroraColors.RoyalViolet.copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseRadius * 0.82f
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 0.82f
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = AuroraColors.ObsidianBg,
                modifier = Modifier.size(if (compact) 20.dp else 28.dp)
            )
            if (!compact) {
                Text(
                    text = when {
                        isUserSpeaking -> "LISTENING"
                        isAiSpeaking -> "SPEAKING"
                        isActive -> "READY"
                        else -> "STANDBY"
                    },
                    color = AuroraColors.ObsidianBg,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@Composable
fun LiveDiffCard(
    eval: TeacherTurnEvaluation,
    onPlaySlow: (String) -> Unit,
    onPlayNormal: (String) -> Unit,
    initiallyExpanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    AuroraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AuroraColors.ElectricCyan.copy(alpha = 0.40f),
        containerColor = Color(0xFF0E1526).copy(alpha = 0.94f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = AuroraColors.ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Live Fluency & Grammar Diff",
                        color = AuroraColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle details",
                    tint = AuroraColors.TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricChip("Fluency ${eval.fluencyScore}%", AuroraColors.ElectricCyan)
                MetricChip("Clarity ${eval.pronunciationScore}%", AuroraColors.EmeraldMastery)
            }
        }

        if (expanded) {
            if (eval.diffHighlights.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                eval.diffHighlights.forEach { diff ->
                    val badgeColor = when (diff.severity) {
                        DiffSeverity.GRAMMAR_FIX -> AuroraColors.CoralFix
                        DiffSeverity.FILLER_OR_CLUNKY -> AuroraColors.AmberFiller
                        DiffSeverity.NATIVE_UPGRADE -> AuroraColors.ElectricCyan
                    }
                    val label = when (diff.severity) {
                        DiffSeverity.GRAMMAR_FIX -> "Grammar Fix"
                        DiffSeverity.FILLER_OR_CLUNKY -> "Filler / Clunky"
                        DiffSeverity.NATIVE_UPGRADE -> "Native Upgrade"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeColor.copy(alpha = 0.10f))
                            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(label, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"${diff.originalFragment}\"  ->  \"${diff.replacementFragment}\"",
                            color = AuroraColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (diff.note.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(diff.note, color = AuroraColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (eval.correctedSentence.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text("Natural Way to Say It:", color = AuroraColors.EmeraldMastery, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("\"${eval.correctedSentence}\"", color = AuroraColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if (eval.grammarRule.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(eval.grammarRule, color = AuroraColors.TextSecondary, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onPlaySlow(eval.correctedSentence) },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("0.75x Slow", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { onPlayNormal(eval.correctedSentence) },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("1.0x Normal", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (eval.fillerWordsDetected.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Filler words spotted: ${eval.fillerWordsDetected.joinToString(", ")}",
                    color = AuroraColors.AmberFiller,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (eval.phoneticBreakdowns.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Phonetic Syllable Coach:", color = AuroraColors.ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                eval.phoneticBreakdowns.forEach { pb ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pb.word}  ->  ${pb.syllables}", color = AuroraColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(pb.stressTip, color = AuroraColors.TextSecondary, fontSize = 11.sp)
                        }
                        TextButton(onClick = { onPlaySlow(pb.word) }) {
                            Text("0.75x", color = AuroraColors.ElectricCyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InterviewEvaluationCard(
    eval: InterviewTurnEvaluation,
    onSpeakModelAnswer: (String) -> Unit,
    onTryAgain: () -> Unit,
    initiallyExpanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    AuroraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = AuroraColors.RoyalViolet.copy(alpha = 0.45f),
        containerColor = Color(0xFF101528).copy(alpha = 0.94f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "4-Part Senior Interview Evaluation",
                    color = AuroraColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle evaluation",
                    tint = AuroraColors.TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricChip("Tech ${eval.technicalScore}%", AuroraColors.RoyalViolet)
                MetricChip("Comm ${eval.communicationScore}%", AuroraColors.ElectricCyan)
            }
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Text("1. What You Nailed", color = AuroraColors.EmeraldMastery, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            eval.whatYouNailed.forEach { item ->
                Text("• $item", color = AuroraColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }

            if (eval.whatWasMissingOrIncorrect.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("2. What Was Missing / Incorrect", color = AuroraColors.CoralFix, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                eval.whatWasMissingOrIncorrect.forEach { item ->
                    Text("• $item", color = AuroraColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }

            if (eval.englishCommunicationPolish.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("3. English & Communication Polish", color = AuroraColors.AmberFiller, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(eval.englishCommunicationPolish, color = AuroraColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }

            if (eval.modelTenOutOfTenAnswer.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AuroraColors.ElectricCyan.copy(alpha = 0.08f))
                        .border(1.dp, AuroraColors.ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text("4. Model 10/10 Interview Answer", color = AuroraColors.ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(eval.modelTenOutOfTenAnswer, color = AuroraColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSpeakModelAnswer(eval.modelTenOutOfTenAnswer) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraColors.ElectricCyan, contentColor = AuroraColors.ObsidianBg),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Speak 10/10", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onTryAgain,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Try Again", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricChip(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.42f), RoundedCornerShape(50))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LivePulseDot(color: Color, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition()
    val alpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse)
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
