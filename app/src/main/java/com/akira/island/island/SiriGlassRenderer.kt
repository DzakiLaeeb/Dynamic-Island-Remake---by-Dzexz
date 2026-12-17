package com.akira.island.island

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Build
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.akira.island.core.SiriPhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Prismatic iOS 27 Siri spectrum palette
internal val SiriPrismAmber = Color(0xFFFDE047)
internal val SiriPrismWarmOrange = Color(0xFFFB923C)
internal val SiriPrismCoral = Color(0xFFFB7185)
internal val SiriPrismCyan = Color(0xFF38BDF8)
internal val SiriPrismSapphire = Color(0xFF2563EB)
internal val SiriPrismIndigo = Color(0xFF6366F1)
internal val SiriPrismMagenta = Color(0xFFEC4899)
internal val SiriPrismPink = Color(0xFFF43F5E)
internal val SiriPrismIceWhite = Color(0xFFE0F2FE)
internal val SiriPrismWarmWhite = Color(0xFFFFFBEB)
internal val SiriClearLensTint = Color(0xFF0A0F1A)

/**
 * Draws the surface layer inside Kyant0's `Modifier.drawBackdrop(..., onDrawSurface = ...)`.
 *
 * The underlying [com.kyant.backdrop.Backdrop] has already rendered vibrancy, Gaussian blur, and
 * SDF lens refraction + chromatic dispersion from real screen pixels (or transparent pixels over
 * Android 12+ `IslandBackdropBlur` when no screenshot bitmap is available). This surface pass
 * layers:
 * 1. Top punch-hole camera black mask that seamlessly dissolves into the clear refracting lens.
 * 2. Phase-appropriate glass body tint (`LISTENING` ultra-clear optical dome, `THINKING` dark
 *    obsidian capsule, `ANSWERING` adaptive readable frosted obsidian sheet).
 * 3. Volumetric 3-strand prismatic horizon aurora (`LISTENING`) & streaming iridescence (`ANSWERING`).
 */
internal fun DrawScope.drawSiriBackdropLensSurface(
    phase: SiriPhase,
    cornerPx: Float,
    cameraSplitFraction: Float,
    sweep: Float,
    rms: Float,
    glowStrength: Float,
    expandFraction: Float,
    reveal: Float,
    reduceEffects: Boolean,
    hasRealScreenBackdrop: Boolean,
) {
    val clipShape = Path().apply {
        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(cornerPx, cornerPx)))
    }
    val effectiveSweep = if (reduceEffects) 0.15f else sweep

    clipPath(clipShape) {
        when (phase) {
            SiriPhase.LISTENING -> drawListeningLensSurface(
                reveal = reveal,
                rms = rms,
                hasRealScreenBackdrop = hasRealScreenBackdrop,
            )
            SiriPhase.THINKING, SiriPhase.HIDDEN -> drawThinkingLensSurface(reveal = reveal)
            SiriPhase.ANSWERING, SiriPhase.TYPING, SiriPhase.ERROR -> drawAnswerLensSurface(
                cameraSplitFraction = cameraSplitFraction,
                expandFraction = expandFraction,
                reveal = reveal,
                hasRealScreenBackdrop = hasRealScreenBackdrop,
            )
        }

        if (reveal > 0.02f) {
            when (phase) {
                SiriPhase.LISTENING -> drawPrismaticHorizonAurora(
                    sweep = effectiveSweep,
                    rms = rms,
                    reveal = reveal,
                    reduceEffects = reduceEffects,
                )
                SiriPhase.ANSWERING, SiriPhase.ERROR, SiriPhase.TYPING -> if (glowStrength > 0.05f && !reduceEffects) {
                    drawCardStreamingIridescence(
                        sweep = effectiveSweep,
                        glowStrength = glowStrength,
                        reveal = reveal,
                    )
                }
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawListeningLensSurface(
    reveal: Float,
    rms: Float,
    hasRealScreenBackdrop: Boolean,
) {
    // Keep lower glass crystal clear when real screen refraction is active so bent wallpaper/clock shows cleanly
    val openLensAlpha = if (hasRealScreenBackdrop) 0.08f else 0.12f
    val lowerTintAlpha = lerpSiriFloat(1.0f, openLensAlpha, reveal)
    drawRect(color = SiriClearLensTint.copy(alpha = lowerTintAlpha))

    if (reveal > 0.05f) {
        drawRect(
            brush = Brush.radialGradient(
                0.00f to SiriPrismCyan.copy(alpha = (if (hasRealScreenBackdrop) 0.09f else 0.14f + rms * 0.06f) * reveal),
                0.55f to SiriPrismIndigo.copy(alpha = 0.05f * reveal),
                1.00f to Color.Transparent,
                center = Offset(size.width * 0.50f, size.height * 0.54f),
                radius = size.width * 0.55f,
            ),
            blendMode = BlendMode.Screen,
        )
    }

    val fadeMidAlpha = lerpSiriFloat(1.0f, 0.54f, reveal)
    val fadeEndAlpha = lerpSiriFloat(1.0f, 0.0f, reveal)
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to Color.Black,
            0.24f to Color.Black,
            0.35f to Color.Black.copy(alpha = fadeMidAlpha),
            0.47f to Color.Black.copy(alpha = fadeEndAlpha),
            1.00f to Color.Transparent,
        ),
    )
}

private fun DrawScope.drawThinkingLensSurface(reveal: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to Color.Black,
            0.56f to Color.Black.copy(alpha = lerpSiriFloat(1.0f, 0.90f, reveal)),
            1.00f to Color(0xFF0E1320).copy(alpha = lerpSiriFloat(1.0f, 0.84f, reveal)),
        ),
    )
}

private fun DrawScope.drawAnswerLensSurface(
    cameraSplitFraction: Float,
    expandFraction: Float,
    reveal: Float,
    hasRealScreenBackdrop: Boolean,
) {
    val compactTint = if (hasRealScreenBackdrop) 0.44f else 0.56f
    val expandedTint = if (hasRealScreenBackdrop) 0.82f else 0.88f
    val openTintAlpha = lerpSiriFloat(compactTint, expandedTint, expandFraction)
    val lowerTintAlpha = lerpSiriFloat(1.0f, openTintAlpha, reveal)
    drawRect(color = SiriClearLensTint.copy(alpha = lowerTintAlpha))

    val topHold = (cameraSplitFraction * 0.50f).coerceIn(0.10f, 0.24f)
    val fadeDone = (cameraSplitFraction + 0.18f).coerceIn(0.26f, 0.52f)
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to Color.Black,
            topHold to Color.Black,
            fadeDone to Color.Black.copy(alpha = lerpSiriFloat(1.0f, openTintAlpha, reveal)),
            1.00f to Color.Transparent,
        ),
    )
}

private fun DrawScope.drawCardStreamingIridescence(
    sweep: Float,
    glowStrength: Float,
    reveal: Float,
) {
    val angle = sweep * 2f * PI.toFloat()
    val driftX = cos(angle) * size.width * 0.08f
    val alphaBoost = (glowStrength * reveal).coerceIn(0f, 1.0f)

    val bottomArc = Path().apply {
        moveTo(size.width * 0.08f, size.height - 2.dp.toPx())
        lineTo(size.width * 0.92f, size.height - 2.dp.toPx())
    }
    drawPath(
        path = bottomArc,
        brush = Brush.horizontalGradient(
            0.00f to Color.Transparent,
            0.18f to SiriPrismCyan.copy(alpha = 0.42f * alphaBoost),
            0.46f to SiriPrismWarmOrange.copy(alpha = 0.40f * alphaBoost),
            0.68f to SiriPrismMagenta.copy(alpha = 0.44f * alphaBoost),
            0.88f to SiriPrismIndigo.copy(alpha = 0.38f * alphaBoost),
            1.00f to Color.Transparent,
            startX = driftX,
            endX = size.width + driftX,
        ),
        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
        alpha = 0.34f,
        blendMode = BlendMode.Screen,
    )
}

/**
 * Volumetric 3-Strand Prismatic Horizon Beam matching the reference iOS 27 Siri orb:
 * - Upper crest: luminous warm white-gold -> amber-orange halo
 * - Center core: razor-sharp incandescent white along the gentle arch (`y ≈ 0.38..0.42`)
 * - Lower scatter: electric cyan -> deep cobalt sapphire bleeding softly into the lens
 * - When voice RMS rises, smoothly infuses warm pink/magenta Siri voice bloom.
 */
private fun DrawScope.drawPrismaticHorizonAurora(
    sweep: Float,
    rms: Float,
    reveal: Float,
    reduceEffects: Boolean,
) {
    val angle = sweep * 2f * PI.toFloat()
    val waveX = cos(angle) * size.width * 0.042f
    val waveY = sin(angle) * size.height * 0.012f
    val voiceHeat = (rms * 1.40f).coerceIn(0f, 1f)
    val energy = (0.94f + rms * 0.28f) * reveal

    val upperWarmLeft = lerpSiriColor(SiriPrismAmber, SiriPrismCoral, voiceHeat * 0.70f)
    val upperWarmMid = lerpSiriColor(SiriPrismWarmWhite, SiriPrismWarmOrange, 0.32f + voiceHeat * 0.25f)
    val upperWarmRight = lerpSiriColor(SiriPrismWarmOrange, SiriPrismPink, voiceHeat * 0.75f)

    val lowerCoolLeft = lerpSiriColor(SiriPrismCyan, SiriPrismMagenta, voiceHeat * 0.55f)
    val lowerCoolMid = lerpSiriColor(SiriPrismSapphire, SiriPrismPink, voiceHeat * 0.65f)
    val lowerCoolRight = lerpSiriColor(SiriPrismIndigo, SiriPrismCoral, voiceHeat * 0.60f)

    val edgeY = size.height * (0.435f - rms * 0.012f) + waveY * 0.7f
    val apexY = size.height * (0.375f - rms * 0.016f) - waveY * 0.5f

    val upperWarmPath = Path().apply {
        val dy = -2.2.dp.toPx()
        moveTo(-size.width * 0.02f, edgeY + dy)
        quadraticTo(
            size.width * 0.52f + waveX * 0.45f,
            apexY + dy,
            size.width * 1.02f,
            edgeY + dy - 1.2.dp.toPx(),
        )
    }
    val lowerCoolPath = Path().apply {
        val dy = 4.2.dp.toPx() + rms * 2.dp.toPx()
        moveTo(-size.width * 0.02f, edgeY + dy)
        quadraticTo(
            size.width * 0.48f - waveX * 0.30f,
            apexY + dy,
            size.width * 1.02f,
            edgeY + dy,
        )
    }
    val corePath = Path().apply {
        val coreStartY = lerpSiriFloat(edgeY, apexY, 0.54f)
        moveTo(size.width * 0.16f, coreStartY)
        quadraticTo(
            size.width * 0.50f + waveX * 0.35f,
            apexY + 0.4.dp.toPx(),
            size.width * 0.84f,
            coreStartY - 0.5.dp.toPx(),
        )
    }

    drawIntoCanvas { canvas ->
        val bounds = RectF(0f, 0f, size.width, size.height)
        val screenPaint = AndroidPaint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        val outerSave = canvas.nativeCanvas.saveLayer(bounds, screenPaint)
        val innerSave = canvas.nativeCanvas.saveLayer(bounds, null)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Strand 1 (Lower cool scatter): electric cyan -> sapphire cobalt bleeding downward
            val coolPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.BUTT
                strokeWidth = 20.dp.toPx() + rms * 7.dp.toPx()
                maskFilter = BlurMaskFilter(12.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                shader = android.graphics.LinearGradient(
                    waveX * 0.5f,
                    apexY,
                    size.width + waveX * 0.5f,
                    apexY,
                    intArrayOf(
                        Color.Transparent.toArgb(),
                        lowerCoolLeft.copy(alpha = (0.62f * energy).coerceAtMost(0.84f)).toArgb(),
                        SiriPrismCyan.copy(alpha = (0.78f * energy).coerceAtMost(0.92f)).toArgb(),
                        lowerCoolMid.copy(alpha = (0.70f * energy).coerceAtMost(0.88f)).toArgb(),
                        lowerCoolRight.copy(alpha = (0.50f * energy).coerceAtMost(0.75f)).toArgb(),
                        Color.Transparent.toArgb(),
                    ),
                    floatArrayOf(0f, 0.18f, 0.44f, 0.66f, 0.86f, 1f),
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.nativeCanvas.drawPath(lowerCoolPath.asAndroidPath(), coolPaint)

            // Strand 2 (Upper warm crest): gold/amber -> warm peach-coral crowning the arc
            val warmPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.BUTT
                strokeWidth = 10.dp.toPx() + rms * 3.5.dp.toPx()
                maskFilter = BlurMaskFilter(5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                shader = android.graphics.LinearGradient(
                    waveX * 0.35f,
                    apexY,
                    size.width + waveX * 0.35f,
                    apexY,
                    intArrayOf(
                        Color.Transparent.toArgb(),
                        upperWarmLeft.copy(alpha = (0.72f * energy).coerceAtMost(0.90f)).toArgb(),
                        upperWarmMid.copy(alpha = (0.94f * energy).coerceAtMost(1f)).toArgb(),
                        upperWarmRight.copy(alpha = (0.86f * energy).coerceAtMost(0.96f)).toArgb(),
                        Color.Transparent.toArgb(),
                    ),
                    floatArrayOf(0f, 0.24f, 0.50f, 0.78f, 1f),
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.nativeCanvas.drawPath(upperWarmPath.asAndroidPath(), warmPaint)

            // Strand 3 (Razor incandescent white-ice core)
            val corePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.BUTT
                strokeWidth = 3.2.dp.toPx() + rms * 1.1.dp.toPx()
                maskFilter = BlurMaskFilter(1.6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                shader = android.graphics.LinearGradient(
                    size.width * 0.16f,
                    apexY,
                    size.width * 0.84f,
                    apexY,
                    intArrayOf(
                        Color.Transparent.toArgb(),
                        SiriPrismWarmWhite.copy(alpha = (0.96f * reveal).coerceAtMost(1f)).toArgb(),
                        Color.White.copy(alpha = (0.98f * reveal).coerceAtMost(1f)).toArgb(),
                        SiriPrismIceWhite.copy(alpha = (0.90f * reveal).coerceAtMost(1f)).toArgb(),
                        Color.Transparent.toArgb(),
                    ),
                    floatArrayOf(0f, 0.28f, 0.50f, 0.74f, 1f),
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.nativeCanvas.drawPath(corePath.asAndroidPath(), corePaint)
        } else {
            drawPath(
                path = lowerCoolPath,
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.20f to lowerCoolLeft.copy(alpha = (0.60f * energy).coerceAtMost(0.84f)),
                    0.46f to SiriPrismCyan.copy(alpha = (0.76f * energy).coerceAtMost(0.92f)),
                    0.70f to lowerCoolMid.copy(alpha = (0.66f * energy).coerceAtMost(0.84f)),
                    0.86f to lowerCoolRight.copy(alpha = (0.48f * energy).coerceAtMost(0.72f)),
                    1.00f to Color.Transparent,
                ),
                style = Stroke(width = 20.dp.toPx() + rms * 7.dp.toPx(), cap = StrokeCap.Butt),
            )
            drawPath(
                path = upperWarmPath,
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.24f to upperWarmLeft.copy(alpha = (0.70f * energy).coerceAtMost(0.90f)),
                    0.50f to upperWarmMid.copy(alpha = (0.92f * energy).coerceAtMost(1f)),
                    0.78f to upperWarmRight.copy(alpha = (0.84f * energy).coerceAtMost(0.95f)),
                    1.00f to Color.Transparent,
                ),
                style = Stroke(width = 10.dp.toPx() + rms * 3.5.dp.toPx(), cap = StrokeCap.Butt),
            )
            drawPath(
                path = corePath,
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.30f to SiriPrismWarmWhite.copy(alpha = (0.94f * reveal).coerceAtMost(1f)),
                    0.52f to Color.White.copy(alpha = (0.96f * reveal).coerceAtMost(1f)),
                    0.76f to SiriPrismIceWhite.copy(alpha = (0.88f * reveal).coerceAtMost(1f)),
                    1.00f to Color.Transparent,
                ),
                style = Stroke(width = 3.2.dp.toPx() + rms * 1.1.dp.toPx(), cap = StrokeCap.Butt),
            )
        }

        // Smooth horizontal edge feather mask so zero blunt strokes reach the orb border
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to Color.Transparent,
                0.14f to Color.Black,
                0.86f to Color.Black,
                1.00f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )

        canvas.nativeCanvas.restoreToCount(innerSave)
        canvas.nativeCanvas.restoreToCount(outerSave)
    }
}

/**
 * Outer specular rim + prismatic dispersion edge strokes drawn around the foreground.
 * On API 33+ hardware-accelerated canvases, the shader already handles inner caustic + TIR + RGB wall
 * dispersion, so this adds only a razor crisp outer specular lip and subtle chromatic accent;
 * on API 26–32 or software canvases, it renders the full multi-layer prismatic bevel & rim.
 */
internal fun DrawScope.drawSiriPrismaticRim(
    cornerPx: Float,
    phase: SiriPhase,
    sweep: Float,
    glowStrength: Float,
    expandFraction: Float,
    reveal: Float,
    reduceEffects: Boolean,
    usingAgslShader: Boolean,
) {
    if (reveal <= 0.02f) return

    val outerStrokePx = 1.dp.toPx()
    val outerInset = outerStrokePx / 2f
    val rectSize = Size((size.width - outerStrokePx).coerceAtLeast(0f), (size.height - outerStrokePx).coerceAtLeast(0f))
    val outerRadius = CornerRadius((cornerPx - outerInset).coerceAtLeast(0f))

    val prismBrush = Brush.horizontalGradient(
        0.00f to SiriPrismCyan.copy(alpha = 0.42f * reveal),
        0.28f to SiriPrismAmber.copy(alpha = 0.36f * reveal),
        0.52f to Color.White.copy(alpha = 0.56f * reveal),
        0.78f to SiriPrismCoral.copy(alpha = 0.36f * reveal),
        1.00f to SiriPrismIndigo.copy(alpha = 0.42f * reveal),
    )

    when (phase) {
        SiriPhase.LISTENING -> {
            if (!usingAgslShader) {
                val bevelStrokePx = 3.2.dp.toPx()
                val bevelInset = outerStrokePx + bevelStrokePx * 0.5f
                val bw = (size.width - bevelInset * 2f).coerceAtLeast(0f)
                val bh = (size.height - bevelInset * 2f).coerceAtLeast(0f)
                if (bw > 0f && bh > 0f) {
                    // Inner caustic crescent + chromatic cheek dispersion fallback
                    drawRoundRect(
                        brush = prismBrush,
                        topLeft = Offset(bevelInset, bevelInset),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius((cornerPx - bevelInset).coerceAtLeast(0f)),
                        alpha = 0.44f,
                        style = Stroke(width = bevelStrokePx),
                        blendMode = BlendMode.Screen,
                    )
                }
            }
            // Crisp prismatic outer specular lip (dim at top black camera, luminous at bottom)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.04f * reveal),
                    0.46f to SiriPrismIceWhite.copy(alpha = 0.24f * reveal),
                    0.80f to Color.White.copy(alpha = 0.50f * reveal),
                    1.00f to Color.White.copy(alpha = 0.72f * reveal),
                ),
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                style = Stroke(width = outerStrokePx),
            )
            // Delicate rainbow chromatic dispersion kiss along lower sides & bottom
            drawRoundRect(
                brush = prismBrush,
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                alpha = if (usingAgslShader) 0.28f else 0.48f,
                style = Stroke(width = 1.15.dp.toPx()),
                blendMode = BlendMode.Screen,
            )
        }

        SiriPhase.THINKING, SiriPhase.HIDDEN -> {
            val shimmerShift = if (reduceEffects) 0f else cos(sweep * 2f * PI.toFloat()) * size.width * 0.14f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.07f * reveal),
                    0.60f to Color.White.copy(alpha = 0.16f * reveal),
                    1.00f to Color.White.copy(alpha = 0.34f * reveal),
                ),
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                style = Stroke(width = outerStrokePx),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0.00f to SiriPrismCyan.copy(alpha = 0.24f * reveal),
                    0.35f to SiriPrismAmber.copy(alpha = 0.20f * reveal),
                    0.68f to SiriPrismPink.copy(alpha = 0.24f * reveal),
                    1.00f to SiriPrismIndigo.copy(alpha = 0.24f * reveal),
                    startX = shimmerShift,
                    endX = size.width + shimmerShift,
                ),
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                alpha = if (usingAgslShader) 0.30f else 0.45f,
                style = Stroke(width = 1.1.dp.toPx()),
                blendMode = BlendMode.Screen,
            )
        }

        SiriPhase.ANSWERING, SiriPhase.TYPING, SiriPhase.ERROR -> {
            if (!usingAgslShader) {
                val bevelStrokePx = 2.5.dp.toPx()
                val bevelInset = outerStrokePx + bevelStrokePx * 0.5f
                val bw = (size.width - bevelInset * 2f).coerceAtLeast(0f)
                val bh = (size.height - bevelInset * 2f).coerceAtLeast(0f)
                if (bw > 0f && bh > 0f) {
                    drawRoundRect(
                        brush = prismBrush,
                        topLeft = Offset(bevelInset, bevelInset),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius((cornerPx - bevelInset).coerceAtLeast(0f)),
                        alpha = lerpSiriFloat(0.32f, 0.16f, expandFraction),
                        style = Stroke(width = bevelStrokePx),
                        blendMode = BlendMode.Screen,
                    )
                }
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.06f * reveal),
                    0.50f to Color.White.copy(alpha = lerpSiriFloat(0.24f, 0.16f, expandFraction) * reveal),
                    1.00f to Color.White.copy(alpha = lerpSiriFloat(0.56f, 0.28f, expandFraction) * reveal),
                ),
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                style = Stroke(width = outerStrokePx),
            )

            val prismEdgeAlpha = if (!reduceEffects && glowStrength > 0.12f) {
                lerpSiriFloat(0.36f, 0.62f, glowStrength)
            } else {
                lerpSiriFloat(0.26f, 0.14f, expandFraction)
            }
            drawRoundRect(
                brush = prismBrush,
                topLeft = Offset(outerInset, outerInset),
                size = rectSize,
                cornerRadius = outerRadius,
                alpha = if (usingAgslShader) prismEdgeAlpha * 0.55f else prismEdgeAlpha,
                style = Stroke(width = 1.15.dp.toPx()),
                blendMode = BlendMode.Screen,
            )
        }
    }
}

internal fun lerpSiriFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

internal fun lerpSiriColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = lerpSiriFloat(start.red, stop.red, t),
        green = lerpSiriFloat(start.green, stop.green, t),
        blue = lerpSiriFloat(start.blue, stop.blue, t),
        alpha = lerpSiriFloat(start.alpha, stop.alpha, t),
    )
}
