package com.akira.island.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akira.island.core.RecordingKind
import kotlin.math.abs
import kotlin.math.sin

internal val IosRed = Color(0xFFFF3B30)
internal val IosOrange = Color(0xFFFF9F0A)
internal val IosAmber = IosOrange
internal val IosGreen = Color(0xFF30D158)
internal val IosDarkGrayControl = Color(0xFF3A3A3C)

/** SF-style vector icon for recording kinds; audio uses mic, screen/generic use solid record glyph. */
internal val RecordingKind.icon: ImageVector
    get() = when (this) {
        RecordingKind.VOICE -> Ios.mic
        RecordingKind.SCREEN -> Ios.screenRecordDot
        RecordingKind.GENERIC -> Ios.screenRecordDot
    }

/**
 * Pixel-identical iOS Screen Recording dot:
 * single solid #FF3B30 circle with subtle breathing alpha (0.75f..1.0f) when active.
 */
@Composable
internal fun ScreenRecordBadge(
    size: Dp,
    animate: Boolean,
    paused: Boolean = false,
    modifier: Modifier = Modifier,
    color: Color = IosRed,
    contentDescription: String? = null,
) {
    val active = animate && !paused
    val clock = rememberFxClock(active)
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier
    Canvas(semanticsModifier.size(size)) {
        val pulse = if (active) pingPong(clock.value, 950) else 1f
        val dotAlpha = when {
            paused -> 0.55f
            active -> 0.75f + 0.25f * pulse
            else -> 1f
        }
        drawCircle(
            color = color.copy(alpha = dotAlpha),
            radius = this.size.minDimension / 2f,
        )
    }
}

/**
 * Compact symmetrical iOS Voice Memos red waveform:
 * 9 slender rounded vertical bars tapering smoothly toward edges, symmetric around the center axis.
 */
@Composable
internal fun VoiceMemoWaveform(
    animate: Boolean,
    paused: Boolean,
    modifier: Modifier = Modifier,
    bars: Int = 9,
) {
    val moving = animate && !paused
    val clock = rememberFxClock(moving)
    Canvas(modifier) {
        val count = bars.coerceAtLeast(5)
        val w = (size.width / (count + (count - 1) * 1.35f)).coerceAtLeast(1.4.dp.toPx())
        val step = (size.width - w) / (count - 1).coerceAtLeast(1)
        val mid = (count - 1) / 2f
        val frame = if (moving) clock.value else 0L
        for (i in 0 until count) {
            val dist = abs(i - mid) / mid.coerceAtLeast(1f)
            val envelope = (1f - dist * 0.72f).coerceIn(0.24f, 1f)
            val factor = when {
                paused -> 0.14f + 0.14f * envelope
                moving -> {
                    val ripple = 0.55f * pingPong(frame + i * 139L, 360 + (i * 83) % 210) +
                        0.45f * pingPong(frame + i * 263L, 540 + (i * 117) % 240)
                    (0.18f + 0.82f * ripple) * envelope
                }
                else -> (0.28f + 0.56f * (1f - dist * 0.5f)) * envelope
            }
            val barH = (size.height * factor).coerceAtLeast(w)
            drawRoundRect(
                color = IosRed,
                topLeft = Offset(i * step, (size.height - barH) / 2f),
                size = Size(w, barH),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

/**
 * Real-time reactive red Voice Memos waveform for the expanded 84.dp horizontal capsule.
 */
@Composable
internal fun ExpandedVoiceMemoWaveform(
    animate: Boolean,
    paused: Boolean,
    modifier: Modifier = Modifier,
) {
    val moving = animate && !paused
    val clock = rememberFxClock(moving)
    val brush = remember {
        Brush.horizontalGradient(listOf(IosRed.copy(alpha = 0.88f), IosRed, Color(0xFFFF6961)))
    }
    Canvas(modifier) {
        val step = 4.2.dp.toPx()
        val barWidth = 2.dp.toPx()
        val count = (size.width / step).toInt().coerceAtLeast(1)
        val activeCount = (count * 0.72f).toInt()
        val phase = if (moving) (clock.value % 1300L) / 1300f * 6.28318f else 0f
        for (i in 0 until count) {
            val x = i * step + barWidth / 2f
            if (i < activeCount) {
                val env = if (paused) 0.18f else {
                    val primary = abs(sin((i * 0.62f - phase).toDouble())).toFloat()
                    val secondary = abs(sin((i * 1.18f - phase * 1.55f + 0.9f).toDouble())).toFloat()
                    0.16f + 0.84f * (0.62f * primary + 0.38f * secondary)
                }
                val h = (size.height * env).coerceAtLeast(barWidth)
                drawLine(
                    brush = brush,
                    start = Offset(x, (size.height - h) / 2f),
                    end = Offset(x, (size.height + h) / 2f),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round,
                )
            } else {
                drawCircle(
                    color = IosRed.copy(alpha = if (paused) 0.24f else 0.36f),
                    radius = 1.dp.toPx(),
                    center = Offset(x, size.height / 2f),
                )
            }
        }
    }
}

/**
 * Pixel-identical iOS Dynamic Island recording Stop button:
 * 52.dp circle with pure OLED black fill, 3.dp solid #FFFFFF circular stroke border,
 * and a centered 18.dp solid #FF3B30 rounded square (4.dp corner radius).
 */
@Composable
internal fun IosRedStopButton(
    label: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = rememberHaptic()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.90f else 1f,
        spring(dampingRatio = 0.78f, stiffness = 450f),
        label = "stop_press",
    )
    val ringStroke = (size * (3f / 52f)).coerceIn(2.2.dp, 3.5.dp)
    val squareSize = size * (18f / 52f)
    val squareRadius = (size * (4f / 52f)).coerceAtLeast(3.dp)
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(OledBlack)
            .border(ringStroke, Color.White, CircleShape)
            .semantics { contentDescription = label }
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = label) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(squareSize)
                .clip(RoundedCornerShape(squareRadius))
                .background(IosRed),
        )
    }
}
