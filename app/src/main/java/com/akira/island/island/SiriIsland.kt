@file:OptIn(ExperimentalFoundationApi::class)

package com.akira.island.island

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.akira.island.core.IslandBus
import com.akira.island.core.SiriAiState
import com.akira.island.core.SiriErrorKind
import com.akira.island.core.SiriPhase
import com.akira.island.core.cleanSiriMarkdown
import com.akira.island.core.siriTr
import com.akira.island.data.IslandSettings
import com.akira.island.data.LauncherVisibility
import com.akira.island.ui.MainActivity
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * iOS 27 Siri AI in Dynamic Island (Pure Voice + TTS + Screen Awareness + Prismatic Liquid Glass):
 * 1. LISTENING -> "Liquid Drop Pour" from the user's idle camera pill down into a `146x124dp`
 *    (`radius = 60.dp`) prismatic 3D Liquid Glass Orb with chromatic dispersion walls, TIR groove,
 *    caustic lower meniscus, and a volumetric 3-strand prismatic horizon beam.
 * 2. THINKING  -> Morphs to match the user's single-activity capsule width & height settings
 *    (`singleSidePillWidth` + `siriThinkingHeight`) with an iOS 8-dot spinner on the left.
 * 3. ANSWERING -> Expands downward into a blurred prismatic Liquid Glass card with clean white
 *    text and a bottom grabber pill; dragging down (or tapping the grabber) expands into a taller
 *    obsidian-glass sheet with a top-right circular collapse (`CloseFullscreen`) button.
 */
@Composable
fun SiriIslandOverlay(
    state: SiriAiState,
    s: IslandSettings,
    closing: Boolean,
    onExitComplete: () -> Unit,
    onBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val overlayView = LocalView.current
    val haptic = rememberHaptic()
    val summonFeedback = rememberSiriSummonFeedback()
    val latestOnExitComplete by rememberUpdatedState(onExitComplete)
    val latestBackdrop by rememberUpdatedState(onBackdropShape)
    val screenBackdropBitmap by IslandBus.siriBackdropBitmap.collectAsState()
    val capturingBackdrop by IslandBus.siriCapturingBackdrop.collectAsState()

    // Trigger soft double-pulse haptic + 2-tone Siri chime whenever LISTENING begins
    LaunchedEffect(state.sessionId, state.listenGeneration, state.phase, closing) {
        if (!closing && state.phase == SiriPhase.LISTENING) {
            summonFeedback.trigger(s.haptics)
        }
    }

    // Clear Android 12+ backdrop blur immediately when Siri unmounts
    DisposableEffect(Unit) {
        onDispose {
            latestBackdrop?.invoke(
                BackdropGeometry(
                    area = Rect.Zero,
                    bottomRadius = 0f,
                    topRadius = 0f,
                    usable = false,
                    card = false,
                ),
            )
        }
    }

    // "Liquid Drop Pour" choreography: wait briefly for clean screen capture (<= 120ms) before
    // expanding out of the camera pill so the Siri orb doesn't capture itself, then pour downward.
    var entered by remember(state.sessionId) { mutableStateOf(false) }
    var widenOrb by remember(state.sessionId) { mutableStateOf(false) }
    LaunchedEffect(state.sessionId) {
        withTimeoutOrNull(120L) {
            IslandBus.siriCapturingBackdrop.first { !it }
        }
        withFrameNanos { entered = true }
        delay(48L)
        widenOrb = true
    }

    var siriScreenOrigin by remember { mutableStateOf(IntOffset.Zero) }
    val canvasBackdrop = rememberCanvasBackdrop {
        val bmp = screenBackdropBitmap
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(-siriScreenOrigin.x, -siriScreenOrigin.y),
            )
        } else {
            drawRect(Color.Transparent)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ISLAND_PAD_DP.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        val gap = compactGap(s)
        val idleWidth = siriIdleWidth(s, maxWidth)
        val idleHeight = iosCompactCapsuleHeight(Act.Idle, s)
        val idleCorner = idleHeight / 2f
        val orbWidth = 146.dp.coerceAtMost(maxWidth - 28.dp)
        val orbHeight = 124.dp
        val thinkingWidth = siriThinkingWidth(s, maxWidth)
        val thinkingHeight = siriThinkingHeight(s)
        val thinkingCorner = thinkingHeight / 2f
        val fullCardWidth = siriExpandedCardWidth(s, maxWidth, idleWidth)
        val compactCardMaxHeight = 208.dp
        val expandedCardMaxHeight = (maxHeight - ISLAND_PAD_DP.dp - 10.dp).coerceIn(280.dp, 440.dp)

        val isCardPhase = state.phase == SiriPhase.ANSWERING || state.phase == SiriPhase.ERROR
        var expandedSheet by remember(state.sessionId) { mutableStateOf(false) }
        LaunchedEffect(state.phase) {
            if (state.phase != SiriPhase.ANSWERING) expandedSheet = false
        }
        val sheetExpandProgress by animateFloatAsState(
            targetValue = if (expandedSheet && state.phase == SiriPhase.ANSWERING && !closing) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
            label = "siriSheetExpand",
        )
        var lastMeasuredCardHeight by remember { mutableStateOf(132.dp) }

        val showExpandedMorph = entered && !closing

        val pourSpec = spring<Dp>(dampingRatio = 0.66f, stiffness = 310f)
        val morphSpec = when {
            closing -> spring<Dp>(dampingRatio = 0.80f, stiffness = 340f)
            state.phase == SiriPhase.LISTENING -> pourSpec
            state.phase == SiriPhase.THINKING -> spring<Dp>(dampingRatio = 0.78f, stiffness = 370f)
            else -> spring<Dp>(dampingRatio = 0.76f, stiffness = 320f)
        }

        val desiredWidth = when {
            !showExpandedMorph -> idleWidth
            state.phase == SiriPhase.LISTENING -> if (widenOrb) orbWidth else idleWidth
            state.phase == SiriPhase.THINKING -> thinkingWidth
            state.phase == SiriPhase.HIDDEN -> idleWidth
            else -> fullCardWidth
        }
        val targetWidth by animateDpAsState(
            targetValue = desiredWidth,
            animationSpec = morphSpec,
            label = "siriWidth",
        )

        val desiredCorner = when {
            !showExpandedMorph -> idleCorner
            state.phase == SiriPhase.LISTENING -> if (widenOrb) 60.dp else 44.dp
            state.phase == SiriPhase.THINKING -> thinkingCorner
            state.phase == SiriPhase.HIDDEN -> idleCorner
            else -> 34.dp
        }
        val targetCorner by animateDpAsState(
            targetValue = desiredCorner,
            animationSpec = morphSpec,
            label = "siriCorner",
        )

        val desiredFixedHeight = when {
            !showExpandedMorph -> idleHeight
            state.phase == SiriPhase.LISTENING -> orbHeight
            state.phase == SiriPhase.THINKING -> thinkingHeight
            state.phase == SiriPhase.HIDDEN -> idleHeight
            else -> lastMeasuredCardHeight.coerceIn(104.dp, expandedCardMaxHeight)
        }
        val targetFixedHeight by animateDpAsState(
            targetValue = desiredFixedHeight,
            animationSpec = morphSpec,
            label = "siriHeight",
        )

        // Fast 90ms fade-out on dismiss while the orb sucks smoothly back up into the camera pill
        val innerReveal by animateFloatAsState(
            targetValue = if (showExpandedMorph) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (closing) 90 else 170,
                easing = if (closing) LinearEasing else FastOutSlowInEasing,
            ),
            label = "siriInnerReveal",
        )

        // Wait until the capsule finishes sucking back into `idleWidth x idleHeight` before unmounting
        LaunchedEffect(closing) {
            if (!closing) return@LaunchedEffect
            withTimeoutOrNull(360L) {
                snapshotFlow {
                    abs(targetWidth.value - idleWidth.value) <= 1.5f &&
                        abs(targetFixedHeight.value - idleHeight.value) <= 1.5f &&
                        abs(targetCorner.value - idleCorner.value) <= 1.5f
                }.first { it }
            }
            latestOnExitComplete()
        }

        val smoothRms by animateFloatAsState(
            targetValue = if (showExpandedMorph && state.phase == SiriPhase.LISTENING) {
                state.rmsLevel.coerceIn(0f, 1f)
            } else {
                0f
            },
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 300f),
            label = "siriRms",
        )

        // Subtle voice-reactive pulse anchored strictly at TopCenter
        val orbScale by animateFloatAsState(
            targetValue = if (showExpandedMorph && state.phase == SiriPhase.LISTENING && !s.reduceEffects) {
                1f + smoothRms * 0.04f
            } else {
                1f
            },
            animationSpec = spring(dampingRatio = 0.70f, stiffness = 320f),
            label = "siriOrbScale",
        )

        val answerGlowFactor by animateFloatAsState(
            targetValue = when {
                !showExpandedMorph -> 0f
                state.phase != SiriPhase.ANSWERING -> 0.25f
                state.isStreaming -> 1.0f
                else -> 0.18f
            },
            animationSpec = tween(durationMillis = if (closing) 90 else 950, easing = FastOutSlowInEasing),
            label = "siriAnswerGlow",
        )

        val infinite = rememberInfiniteTransition(label = "siriAuroraMotion")
        val sweep by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state.phase) {
                        SiriPhase.THINKING -> 1_650
                        SiriPhase.LISTENING -> 3_200
                        else -> 4_800
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "siriSweep",
        )
        val breath by infinite.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "siriBreath",
        )

        val shape = RoundedCornerShape(targetCorner)
        val topCameraPadding = cameraInset(s).coerceAtLeast(30.dp)

        val useAdaptiveCardHeight = showExpandedMorph && isCardPhase
        val heightModifier = if (useAdaptiveCardHeight) {
            if (expandedSheet && state.phase == SiriPhase.ANSWERING) {
                Modifier
                    .height(expandedCardMaxHeight)
                    .animateContentSize(animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f))
            } else {
                Modifier
                    .heightIn(min = 104.dp, max = compactCardMaxHeight)
                    .animateContentSize(animationSpec = spring(dampingRatio = 0.76f, stiffness = 330f))
            }
        } else {
            Modifier.height(targetFixedHeight)
        }

        // Frame-accurate native Android 12+ IslandBackdropBlur reporting (mirrors IslandRow sampler)
        val backdropCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        val reportedBackdrop = remember { arrayOfNulls<BackdropGeometry>(1) }
        val latestPhase by rememberUpdatedState(state.phase)
        val latestShowExpanded by rememberUpdatedState(showExpandedMorph)
        val latestCorner by rememberUpdatedState(targetCorner)
        val latestCapturingBackdrop by rememberUpdatedState(capturingBackdrop)
        val latestHasScreenBitmap by rememberUpdatedState(screenBackdropBitmap != null)

        fun reportSiriBackdrop() {
            val sink = latestBackdrop ?: return
            val c = backdropCoords[0]?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 } ?: return
            val origin = c.localToWindow(Offset.Zero)
            val xAxis = c.localToWindow(Offset(c.size.width.toFloat(), 0f))
            val yAxis = c.localToWindow(Offset(0f, c.size.height.toFloat()))
            val scale = maxOf((xAxis - origin).getDistance() / c.size.width, (yAxis - origin).getDistance() / c.size.height)
            val rect = c.boundsInWindow()
            val cornerPx = with(density) { latestCorner.coerceAtLeast(0.dp).toPx() } * scale
            val usable = latestShowExpanded &&
                !latestCapturingBackdrop &&
                !latestHasScreenBitmap &&
                latestPhase != SiriPhase.THINKING &&
                latestPhase != SiriPhase.HIDDEN &&
                !rect.isEmpty &&
                scale.isFinite()
            val geometry = BackdropGeometry(
                area = rect,
                bottomRadius = cornerPx,
                topRadius = cornerPx,
                usable = usable,
                card = true,
            )
            if (reportedBackdrop[0] != geometry) {
                reportedBackdrop[0] = geometry
                sink(geometry)
            }
        }

        DisposableEffect(onBackdropSampler, density) {
            onBackdropSampler?.invoke { reportSiriBackdrop() }
            onDispose { onBackdropSampler?.invoke(null) }
        }

        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val maxOffset = ((constraints.maxWidth - placeable.width) / 2).coerceAtLeast(0)
                    val offsetPx = s.offsetXDp.dp.roundToPx().coerceIn(-maxOffset, maxOffset)
                    layout(placeable.width, placeable.height) {
                        placeable.place(offsetPx, 0)
                    }
                }
                .graphicsLayer {
                    scaleX = orbScale
                    scaleY = orbScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .width(targetWidth)
                .then(heightModifier)
                .onSizeChanged { sz ->
                    if (useAdaptiveCardHeight && sz.height > 0) {
                        lastMeasuredCardHeight = with(density) { sz.height.toDp() }.coerceIn(92.dp, 380.dp)
                    }
                }
                .onGloballyPositioned { coords ->
                    backdropCoords[0] = coords
                    val loc = IntArray(2)
                    overlayView.getLocationOnScreen(loc)
                    val posInRoot = coords.localToRoot(Offset.Zero)
                    val nextOrigin = IntOffset(
                        x = (loc[0] + posInRoot.x).roundToInt(),
                        y = (loc[1] + posInRoot.y).roundToInt(),
                    )
                    if (siriScreenOrigin != nextOrigin) {
                        siriScreenOrigin = nextOrigin
                    }
                    onBounds(coords.boundsInWindow())
                    reportSiriBackdrop()
                }
                .testTag("siri_island_card")
                // Track touch activity so nothing collapses prematurely
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            IslandBus.lastTouch = SystemClock.elapsedRealtime()
                        }
                    }
                }
                // Vertical drag: swipe down on compact ANSWERING card expands sheet; swipe up collapses sheet or dismisses Siri
                .pointerInput(state.sessionId, state.phase, expandedSheet) {
                    var totalDy = 0f
                    val dismissThreshold = 36.dp.toPx()
                    val sheetThreshold = 26.dp.toPx()
                    detectVerticalDragGestures(
                        onDragStart = { totalDy = 0f },
                        onVerticalDrag = { _, dragAmount -> totalDy += dragAmount },
                        onDragEnd = {
                            when {
                                state.phase == SiriPhase.ANSWERING && !expandedSheet && totalDy > sheetThreshold -> {
                                    haptic()
                                    expandedSheet = true
                                }
                                state.phase == SiriPhase.ANSWERING && expandedSheet && totalDy < -sheetThreshold -> {
                                    haptic()
                                    expandedSheet = false
                                }
                                totalDy < -dismissThreshold -> {
                                    haptic()
                                    IslandBus.closeSiriAi()
                                }
                            }
                        },
                    )
                }
                .drawBackdrop(
                    backdrop = canvasBackdrop,
                    shape = { shape },
                    effects = {
                        if (screenBackdropBitmap != null) {
                            when (state.phase) {
                                SiriPhase.LISTENING -> {
                                    vibrancy()
                                    blur(if (s.reduceEffects) 2.dp.toPx() else 3.2f.dp.toPx())
                                    val maxLensH = (size.minDimension * 0.42f).coerceAtLeast(1f)
                                    val lensH = 24.dp.toPx().coerceAtMost(maxLensH)
                                    val lensA = (if (s.reduceEffects) 24.dp.toPx() else 42.dp.toPx())
                                        .coerceAtMost(size.minDimension * 0.55f)
                                    lens(
                                        refractionHeight = lensH,
                                        refractionAmount = lensA,
                                        depthEffect = true,
                                        chromaticAberration = !s.reduceEffects,
                                    )
                                }
                                SiriPhase.THINKING, SiriPhase.HIDDEN -> {
                                    blur(12.dp.toPx())
                                    val maxLensH = (size.minDimension * 0.40f).coerceAtLeast(1f)
                                    val lensH = 10.dp.toPx().coerceAtMost(maxLensH)
                                    val lensA = 16.dp.toPx().coerceAtMost(size.minDimension * 0.45f)
                                    lens(
                                        refractionHeight = lensH,
                                        refractionAmount = lensA,
                                        depthEffect = true,
                                        chromaticAberration = !s.reduceEffects,
                                    )
                                }
                                SiriPhase.ANSWERING, SiriPhase.TYPING, SiriPhase.ERROR -> {
                                    vibrancy()
                                    val blurDp = lerpSiriFloat(18f, 28f, sheetExpandProgress)
                                    blur(blurDp.dp.toPx())
                                    val maxLensH = (size.minDimension * 0.35f).coerceAtLeast(1f)
                                    val lensH = 16.dp.toPx().coerceAtMost(maxLensH)
                                    val lensA = 26.dp.toPx().coerceAtMost(size.minDimension * 0.45f)
                                    lens(
                                        refractionHeight = lensH,
                                        refractionAmount = lensA,
                                        depthEffect = true,
                                        chromaticAberration = !s.reduceEffects,
                                    )
                                }
                            }
                        }
                    },
                    highlight = {
                        if (!showExpandedMorph) {
                            null
                        } else {
                            val highlightAlpha = when (state.phase) {
                                SiriPhase.LISTENING -> 0.85f
                                SiriPhase.THINKING, SiriPhase.HIDDEN -> 0.42f
                                else -> lerpSiriFloat(0.68f, 0.36f, sheetExpandProgress)
                            }
                            Highlight(
                                width = 1.dp,
                                blurRadius = 0.5.dp,
                                alpha = highlightAlpha * innerReveal.coerceIn(0f, 1f),
                                style = HighlightStyle.Default(
                                    intensity = 0.65f,
                                    angle = 45f,
                                    falloff = 1f,
                                ),
                            )
                        }
                    },
                    shadow = { null },
                    innerShadow = {
                        if (showExpandedMorph && state.phase == SiriPhase.LISTENING) {
                            InnerShadow.Default
                        } else {
                            null
                        }
                    },
                    onDrawSurface = {
                        reportSiriBackdrop()
                        val cornerPx = targetCorner.toPx()
                        val cameraSplitFraction = (topCameraPadding.toPx() / size.height.coerceAtLeast(1f)).coerceIn(0.20f, 0.42f)
                        drawSiriBackdropLensSurface(
                            phase = state.phase,
                            cornerPx = cornerPx,
                            cameraSplitFraction = cameraSplitFraction,
                            sweep = sweep,
                            rms = smoothRms,
                            glowStrength = answerGlowFactor,
                            expandFraction = sheetExpandProgress,
                            reveal = innerReveal,
                            reduceEffects = s.reduceEffects,
                            hasRealScreenBackdrop = screenBackdropBitmap != null,
                        )
                    },
                    onDrawFront = {
                        val cornerPx = targetCorner.toPx()
                        val usingNativeKyantLens = Build.VERSION.SDK_INT >= 33 && screenBackdropBitmap != null
                        drawSiriPrismaticRim(
                            cornerPx = cornerPx,
                            phase = state.phase,
                            sweep = sweep,
                            glowStrength = answerGlowFactor,
                            expandFraction = sheetExpandProgress,
                            reveal = innerReveal,
                            reduceEffects = s.reduceEffects,
                            usingAgslShader = usingNativeKyantLens,
                        )
                    },
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .graphicsLayer { alpha = innerReveal },
            ) {
                AnimatedContent(
                    targetState = state.phase,
                    transitionSpec = {
                        val enter = fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing))
                        val exit = fadeOut(tween(durationMillis = 90, easing = LinearEasing))
                        enter togetherWith exit
                    },
                    label = "siriPhaseContent",
                ) { phase ->
                    when (phase) {
                        // 1. LISTENING: 100% text-free & button-free prismatic 3D Liquid Glass Aurora Orb
                        SiriPhase.LISTENING -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(orbHeight)
                                    .semantics {
                                        contentDescription = siriTr("Siri слушает", "Siri is listening", "Siri sedang mendengarkan")
                                    }
                                    .testTag("siri_listening_orb"),
                            )
                        }

                        // 2. THINKING: User-sized activity capsule with iOS rotating dots spinner on the left
                        SiriPhase.THINKING, SiriPhase.HIDDEN -> {
                            SiriThinkingSpinnerPill(
                                width = thinkingWidth,
                                height = thinkingHeight,
                                gap = gap,
                                sweep = sweep,
                                reduceEffects = s.reduceEffects,
                            )
                        }

                        // 3. ANSWERING: Clean iOS 27 blurred Liquid Glass card expandable to full tall sheet
                        SiriPhase.ANSWERING, SiriPhase.TYPING -> {
                            SiriCleanAnswerContent(
                                responseText = state.responseText,
                                isStreaming = state.isStreaming,
                                topCameraPadding = topCameraPadding,
                                expandedSheet = expandedSheet,
                                onExpandSheet = {
                                    haptic()
                                    expandedSheet = true
                                },
                                onCollapseSheet = {
                                    haptic()
                                    expandedSheet = false
                                },
                                onTapFollowUp = {
                                    haptic()
                                    IslandBus.openSiriAi()
                                },
                                onLongPressCopy = { cleaned ->
                                    haptic()
                                    copyToClipboard(context, cleaned)
                                },
                            )
                        }

                        // ERROR: Voice-only minimal glass error card (tap to speak again or open Settings if needed)
                        SiriPhase.ERROR -> {
                            SiriVoiceErrorContent(
                                state = state,
                                topCameraPadding = topCameraPadding,
                                onOpenSettings = {
                                    haptic()
                                    openSiriSettings(context)
                                },
                                onRetryMic = {
                                    haptic()
                                    IslandBus.openSiriAi()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 2 (THINKING): Activity-sized dark glass capsule with the iOS 8-dot spinner on the left wing.
 */
@Composable
private fun SiriThinkingSpinnerPill(
    width: Dp,
    height: Dp,
    gap: Dp,
    sweep: Float,
    reduceEffects: Boolean,
) {
    val horizontalPad = (height * 0.28f).coerceIn(8.dp, 14.dp)
    val leftWingRoom = ((width - gap) * 0.5f - horizontalPad).coerceAtLeast(12.dp)
    val spinnerSize = minOf(18.dp, height * 0.48f, leftWingRoom)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = horizontalPad)
            .semantics {
                contentDescription = siriTr("Siri думает", "Siri is thinking", "Siri sedang berpikir")
            }
            .testTag("siri_thinking_pill"),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier.size(spinnerSize),
        ) {
            val dotCount = 8
            val activeHead = if (reduceEffects) 0 else ((sweep * dotCount * 2f).toInt() % dotCount)
            val orbitRadius = size.minDimension * 0.36f
            val dotRadius = size.minDimension * 0.11f
            val center = Offset(size.width / 2f, size.height / 2f)
            for (i in 0 until dotCount) {
                val stepsBehind = (activeHead - i + dotCount) % dotCount
                val alpha = when (stepsBehind) {
                    0 -> 0.98f
                    1 -> 0.78f
                    2 -> 0.56f
                    3 -> 0.38f
                    else -> 0.20f
                }
                val theta = (i * (2.0 * PI / dotCount)) - PI / 2.0
                val x = center.x + orbitRadius * cos(theta).toFloat()
                val y = center.y + orbitRadius * sin(theta).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = dotRadius,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * Pure iOS 27 Answering content:
 * - Compact mode: crisp white text directly inside the blurred Liquid Glass card + bottom grabber pill.
 * - Expanded mode: smooth tall obsidian-glass sheet with scrollable text and a top-right circular
 *   collapse (`CloseFullscreen`) button.
 * Tap text = voice follow-up. Long-press = copy text.
 */
@Composable
private fun SiriCleanAnswerContent(
    responseText: String,
    isStreaming: Boolean,
    topCameraPadding: Dp,
    expandedSheet: Boolean,
    onExpandSheet: () -> Unit,
    onCollapseSheet: () -> Unit,
    onTapFollowUp: () -> Unit,
    onLongPressCopy: (String) -> Unit,
) {
    val cleaned = remember(responseText) { cleanSiriMarkdown(responseText) }
    val styled = remember(cleaned) { parseSiriStyledText(responseText) }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val textShadow = remember(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 5.dp.toPx() },
        )
    }

    LaunchedEffect(cleaned.length, isStreaming) {
        if (isStreaming && scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (expandedSheet) Modifier.weight(1f, fill = false) else Modifier)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTapFollowUp,
                        onLongClick = { onLongPressCopy(cleaned) },
                    )
                    .padding(
                        start = 20.dp,
                        end = if (expandedSheet) 56.dp else 20.dp,
                        top = topCameraPadding + 10.dp,
                        bottom = if (expandedSheet) 18.dp else 0.dp,
                    )
                    .verticalScroll(scrollState)
                    .semantics {
                        contentDescription = siriTr(
                            "Ответ Siri. Нажмите для нового вопроса, удерживайте для копирования",
                            "Siri answer. Tap to ask a follow-up, long press to copy",
                            "Jawaban Siri. Ketuk untuk bertanya lagi, tahan lama untuk menyalin",
                        )
                    }
                    .testTag("siri_answer_surface"),
            ) {
                Text(
                    text = styled,
                    color = Color.White,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal.island,
                        shadow = textShadow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("siri_response_text"),
                )
            }

            // Bottom frosted grabber pill in compact mode (tap or drag down to expand full card)
            if (!expandedSheet) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(26.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onExpandSheet,
                        )
                        .semantics {
                            contentDescription = siriTr(
                                "Развернуть ответ Siri",
                                "Expand Siri answer",
                                "Perluas jawaban Siri",
                            )
                        }
                        .testTag("siri_answer_grabber"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.44f)),
                    )
                }
            }
        }

        // Top-right circular collapse button (`CloseFullscreen`) when expanded
        if (expandedSheet) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
                    .padding(top = 10.dp, end = 10.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onCollapseSheet,
                    )
                    .semantics {
                        contentDescription = siriTr(
                            "Свернуть ответ Siri",
                            "Collapse Siri answer",
                            "Ciutkan jawaban Siri",
                        )
                    }
                    .testTag("siri_answer_collapse_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.9.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

/**
 * Formats bold (`**text**`) spans cleanly while preserving the rest of `cleanSiriMarkdown` cleanup.
 */
private fun parseSiriStyledText(raw: String): AnnotatedString {
    if (raw.isEmpty()) return AnnotatedString("")
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n').map { line ->
        var s = line
        s = s.replace(Regex("^\\s{0,3}#{1,6}\\s+"), "")
        s = s.replace(Regex("^\\s*>\\s?"), "")
        s = s.replace(Regex("^\\s*[-*+]\\s+"), "• ")
        if (s.trimStart().startsWith("```")) "" else s
    }
    val prepared = lines.joinToString("\n")
        .replace(Regex("__(.+?)__"), "$1")
        .replace(Regex("`([^`]+)`"), "$1")
        .replace(Regex("\n{3,}"), "\n\n")
        .trimStart()

    val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
    return buildAnnotatedString {
        var cursor = 0
        for (match in boldRegex.findAll(prepared)) {
            if (match.range.first > cursor) {
                append(prepared.substring(cursor, match.range.first).replace("**", ""))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(match.groupValues[1])
            }
            cursor = match.range.last + 1
        }
        if (cursor < prepared.length) {
            append(prepared.substring(cursor).replace("**", ""))
        }
    }
}

@Composable
private fun SiriVoiceErrorContent(
    state: SiriAiState,
    topCameraPadding: Dp,
    onOpenSettings: () -> Unit,
    onRetryMic: () -> Unit,
) {
    val density = LocalDensity.current
    val textShadow = remember(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.50f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onRetryMic,
            )
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = topCameraPadding + 8.dp,
                bottom = 18.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = state.errorMessage.orEmpty().ifBlank {
                siriTr("Произошла ошибка.", "Something went wrong.", "Terjadi kesalahan.")
            },
            style = TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Normal.island,
                shadow = textShadow,
            ),
            modifier = Modifier.testTag("siri_error_text"),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val showSettings = state.errorKind == SiriErrorKind.MISSING_API_KEY ||
                state.errorKind == SiriErrorKind.INVALID_API_KEY ||
                state.errorKind == SiriErrorKind.MIC_PERMISSION
            if (showSettings) {
                SiriMinimalChip(
                    icon = Icons.Rounded.Settings,
                    label = siriTr("Настройки", "Open Settings", "Buka Pengaturan"),
                    highlighted = true,
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("siri_open_settings_button"),
                )
            }
            SiriMinimalChip(
                icon = Icons.Rounded.Mic,
                label = siriTr("Сказать снова", "Speak Again", "Bicara Lagi"),
                highlighted = !showSettings,
                onClick = onRetryMic,
                modifier = Modifier.testTag("siri_error_mic_button"),
            )
        }
    }
}

@Composable
private fun SiriMinimalChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(pillShape)
            .background(
                if (highlighted) {
                    Brush.horizontalGradient(
                        listOf(
                            SiriPrismCyan.copy(alpha = 0.30f),
                            SiriPrismPink.copy(alpha = 0.28f),
                            SiriPrismWarmOrange.copy(alpha = 0.24f),
                        ),
                    )
                } else {
                    SolidColor(Color.White.copy(alpha = 0.12f))
                },
            )
            .border(
                width = 0.85.dp,
                color = Color.White.copy(alpha = if (highlighted) 0.34f else 0.18f),
                shape = pillShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium.island,
            maxLines = 1,
        )
    }
}

internal fun siriIdleWidth(s: IslandSettings, maxWidth: Dp): Dp {
    val ceiling = (maxWidth - 20.dp).coerceAtLeast(60.dp)
    return s.widthDp.dp.coerceIn(60.dp, ceiling)
}

internal fun siriThinkingWidth(s: IslandSettings, maxWidth: Dp): Dp {
    val ceiling = (maxWidth - 20.dp).coerceAtLeast(80.dp)
    return singleSidePillWidth(s, compactGap(s), split = false).coerceAtMost(ceiling)
}

internal fun siriThinkingHeight(s: IslandSettings): Dp =
    if (s.fineHeight == null && s.height == 31 && s.activeExtra == 6) IosCompactHeight
    else activeHeight(s)

internal fun siriExpandedCardWidth(s: IslandSettings, maxWidth: Dp, idleWidth: Dp): Dp {
    val ceiling = (maxWidth - 16.dp).coerceAtLeast(180.dp)
    val floor = minOf(maxOf(idleWidth + 40.dp, 220.dp), ceiling)
    return expandedWidth(maxWidth, s).coerceIn(floor, ceiling)
}

private fun copyToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText("Siri AI", text))
    Toast.makeText(
        context,
        siriTr("Ответ скопирован", "Answer copied", "Jawaban disalin"),
        Toast.LENGTH_SHORT,
    ).show()
}

private fun openSiriSettings(context: Context) {
    IslandBus.closeSiriAi()
    val intent = LauncherVisibility.settingsIntent(context).apply {
        putExtra(MainActivity.EXTRA_OPEN_SCREEN, MainActivity.EXTRA_SCREEN_SIRI_AI)
    }
    runCatching { context.startActivity(intent) }
}
