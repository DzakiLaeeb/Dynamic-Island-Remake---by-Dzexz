package com.akira.island.island

import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.PlayerStyle
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.Icon
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.akira.island.core.BatteryInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.NoticeStyle
import com.akira.island.core.RecordingKind
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.usesCardSurface
import com.akira.island.data.BubbleSide
import com.akira.island.data.Elasticity
import com.akira.island.data.MessageStyle
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.data.shouldHideForPowerConnect
import com.akira.island.data.shouldTimeOutIdle
import com.akira.island.data.shouldUpdateDeadlines
import com.akira.island.data.TapAction
import com.akira.island.service.CallMonitor
import com.akira.island.service.NavScreen
import com.akira.island.service.Inbox
import com.akira.island.service.PayMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Пример активности для подбора ширины: стрелка направо и «300 м». */
private val WidthDemo = com.akira.island.core.LiveInfo(
    key = "width-demo", pkg = "", kind = com.akira.island.core.LiveKind.NAV, title = "", text = "", sub = "",
    icon = null, art = null, postTime = 0L, open = null, distance = tr("300 м", "300 m"), turn = com.akira.island.core.Turn.RIGHT,
)

/** Цвет острова на экране «Размер и положение»: его нужно спрятать под вырезом камеры. */
val CalibrationRed = Color(0xFFFF6B6B)

/** Запас вокруг острова в окне: под тень, «желе» и пузырь. */
const val ISLAND_PAD_DP = 12

private data class Frame(
    val activityId: String,
    val expanded: Boolean,
    val packageName: String?,
    val presentation: String?,
)

private fun Act.motionFrame(expanded: Boolean): Frame {
    val presentation = when (this) {
        is Act.NoticeA -> n.style.name
        is Act.LiveA -> l.kind.name
        is Act.ChronoA -> c.recordingKind?.name ?: if (c.countDown) "countdown" else "stopwatch"
        is Act.CallA -> if (c.incoming) "incoming" else "active"
        is Act.TimerA -> if (t.ringing) "ringing" else null
        else -> null
    }
    return Frame(id, expanded, pkg, presentation)
}

@Composable
private fun sceneActivity(frame: Frame, target: Frame, activity: Act): Act {
    val last = remember(frame) { arrayOf(activity) }
    if (frame == target) {
        SideEffect { last[0] = activity }
        return activity
    }
    return last[0]
}

@Composable
fun IslandOverlay(
    onBodyBounds: (Rect) -> Unit = {},
    onBubbleBounds: (Rect) -> Unit = {},
    onTertiaryBubbleBounds: (Rect) -> Unit = {},
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onIdleNetworkVisible: ((Boolean) -> Unit)? = null,
    rotation: Int = 0,
) {
    val saved by SettingsRepo.state.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    // В энергосбережении Android с «Экономией заряда» остров обходится без живых эффектов
    val s = remember(saved, powerSave) { saved.forPowerSave(powerSave) }
    val media by IslandBus.media.collectAsState()
    val lyrics by IslandBus.lyrics.collectAsState()
    val progress by IslandBus.progress.collectAsState()
    val chrono by IslandBus.chrono.collectAsState()
    val calls by IslandBus.calls.collectAsState()
    val live by IslandBus.live.collectAsState()
    val torch by IslandBus.torch.collectAsState()
    val timer by IslandBus.timer.collectAsState()
    val stopwatch by IslandBus.stopwatch.collectAsState()
    val notice by IslandBus.notice.collectAsState()
    val battery by IslandBus.battery.collectAsState()
    val foreground by IslandBus.foregroundPackage.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val focus by IslandBus.focus.collectAsState()
    val pinned by IslandBus.pinnedActivity.collectAsState()
    val savedOrder by IslandBus.activityOrder.collectAsState()
    val tucked by IslandBus.tucked.collectAsState()
    val calibrating by IslandBus.calibrating.collectAsState()
    val nextAlarm by IslandBus.nextAlarm.collectAsState()
    val egg by IslandBus.egg.collectAsState()
    val payReady by IslandBus.payReady.collectAsState()
    val inbox by IslandBus.inbox.collectAsState()
    val hotspot by com.akira.island.service.HotspotMonitor.state.collectAsState()
    val shadeOpen by IslandBus.shadeOpen.collectAsState()
    val siriAi by IslandBus.siriAi.collectAsState()
    // Будильник появляется в острове за 12 часов и уходит, когда прозвенел: просыпаемся ровно в эти два момента,
    // а не каждые полминуты. Пока телефон спит, ожидание стоит — поэтому со включением экрана пересчитываем
    val screenOn by IslandBus.screenOn.collectAsState()
    val displayState by IslandBus.displayState.collectAsState()
    // Off and on can be conflated while the overlay is not drawing. A wake still resets wall-clock delays.
    val wakeRevision by IslandBus.screenWakeRevision.collectAsState()
    val updateDeadlines = shouldUpdateDeadlines(screenOn, displayState, s.hideOnAod)
    var alarmNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(nextAlarm, wakeRevision, updateDeadlines) {
        if (!updateDeadlines) return@LaunchedEffect
        val at = nextAlarm?.triggerAt ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            alarmNow = now
            val next = when {
                now < at - ALARM_LEAD_MS -> at - ALARM_LEAD_MS
                now < at -> at
                else -> break
            }
            delay(next - now + 50)
        }
    }

    // Обратный отсчёт из чужого уведомления, дошедший до нуля, уходит через 3 секунды, а не висит «00:00».
    // Просыпаемся ровно к этому моменту; пока экран погашен, ожидание стоит — со включением пересчитываем
    var chronoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chrono, wakeRevision, updateDeadlines) {
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            chronoNow = now
            val next = chrono.values.filter { it.countDown && it.pausedMs == null }
                .map { it.base + ChronoInfo.DONE_MS }.filter { it >= now }.minOrNull() ?: break
            delay(next - now + 50)
        }
    }
    val chronoActive = remember(chrono, chronoNow) { chrono.values.filterNot { it.finished(chronoNow) } }

    // «История уведомлений»: уведомление уходит из острова ровно к своему сроку; пока экран погашен, ожидание
    // стоит — со включением экрана пересчитываем. Выключили историю — список очищается
    LaunchedEffect(inbox, wakeRevision, updateDeadlines, s.historyMinutes) {
        if (s.historyMinutes == 0) {
            Inbox.clear()
            return@LaunchedEffect
        }
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            Inbox.prune(now)
            val next = Inbox.nextExpiry(now) ?: break
            delay(next + 50)
        }
    }

    // Пробная «живая активность» исчезает по времени, даже если таймер удаления не сработал (сон телефона)
    val expirations = remember(live) { live.values.map { it.expiresAt }.filter { it > 0 }.distinct().sorted() }
    var wallNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expirations, wakeRevision, updateDeadlines) {
        if (!updateDeadlines || expirations.isEmpty()) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val next = expirations.firstOrNull { it > now } ?: break
            delay(next - now)
        }
    }
    // Навигатор, у которого в уведомлении пусто, дополняется тем, что видно на его экране
    val screenNav by NavScreen.data.collectAsState()
    val liveActive = remember(live, wallNow, screenNav) {
        val merged = live.values.filter { it.expiresAt == 0L || wallNow < it.expiresAt }
            .map { NavScreen.merge(it, screenNav[it.pkg]) }
        merged + screenNav.values.filter { sn -> sn.distance != null && merged.none { it.pkg == sn.pkg } }.map(NavScreen::synthetic)
    }

    val call = if (!s.cardCall) null else {
        val tel = calls[CallMonitor.KEY]
        val fromApp = calls.filterKeys { it != CallMonitor.KEY }.values.maxByOrNull { it.postTime }
        when {
            fromApp == null -> tel
            tel == null -> fromApp
            // У звонилки богаче карточка (имя, фото, кнопки), а состояние надёжнее у телефона
            else -> fromApp.copy(
                incoming = tel.incoming,
                base = if (!tel.incoming && fromApp.incoming) tel.base else fromApp.base,
                avatar = fromApp.avatar ?: tel.avatar,
            )
        }
    }
    // Смахнутый входящий не показываем, пока звонит (сбрасывает служба, когда звонить перестали)
    val callHidden by IslandBus.callHidden.collectAsState()
    val pulse by IslandBus.chargingPulse.collectAsState()
    val charging = chargingActivity(
        battery, sticky = s.cardCharging && !s.chargingBrief, expanded = expanded,
        pulse = pulse?.takeIf { screenOn && it.isCurrent(SystemClock.elapsedRealtime()) },
    )
    LaunchedEffect(expanded) {
        if (expanded) IslandBus.chargingPulse.value = null
    }
    val acts = buildList {
        // Входящий звонок важнее всего, как на iPhone
        if (call != null && call.incoming && !callHidden) add(Act.CallA(call))
        notice?.let { n ->
            // Hide only the presentation while its source is in front. Do not cancel the Android
            // notification or remove history; returning before expiry can show the banner again.
            val source = n.message?.pkg ?: n.live?.pkg ?: n.openPkg ?: n.alarm?.pkg
            if (!s.hideWhenSourceOpen || source == null || source != foreground) add(Act.NoticeA(n))
        }

        val persistent = mutableListOf<Act>()
        val t = timer
        if (t != null && t.ringing) persistent += Act.TimerA(t)
        // Оплата телефоном — пока ждём терминал, она главнее остального
        payReady?.let { persistent += Act.PayA(it) }
        if (call != null && !call.incoming) persistent += Act.CallA(call)
        if (torch.on && s.cardTorch) persistent += Act.TorchA(torch)
        if (t != null && !t.ringing) persistent += Act.TimerA(t)
        if (s.cardLive) liveActive.maxByOrNull { it.postTime }?.let { persistent += Act.LiveA(it) }
        stopwatch?.let { persistent += Act.StopwatchA(it) }
        chronoActive.filter { if (it.recording) s.cardRecording else s.cardTimer }
            .sortedByDescending { it.postTime }
            .forEach { persistent += Act.ChronoA(it) }
        val m = media
        if (s.cardMedia && m != null && !(s.hideWhenPlayerOpen && foreground == m.pkg)) {
            val at = if (s.preferMusic && (m.playing || m.loading)) persistent.indexOfFirst {
                it !is Act.PayA && it !is Act.CallA && !(it is Act.TimerA && it.t.ringing)
            }.let { if (it < 0) persistent.size else it } else persistent.size
            persistent.add(at, Act.MediaA(m))
        }
        if (s.cardProgress) groupedProgress(progress.values.toList())?.let { persistent += Act.ProgressA(it) }
        if (s.evHotspot && hotspot.enabled == true) persistent += Act.HotspotA(hotspot)
        // «Только при подключении» — зарядка не занимает остров всё время, пока телефон заряжается
        if (charging != null && !charging.brief) persistent += charging
        if (s.historyMinutes != 0 && inbox.isNotEmpty()) persistent += Act.InboxA(inbox)
        // Ожидающий будильник остаётся доступен в пузырьке, не занимая основную капсулу.
        val alarm = nextAlarm
        if (s.cardAlarm && alarm != null && alarm.triggerAt - alarmNow in 1..ALARM_LEAD_MS) persistent += Act.AlarmA(alarm)

        if (s.hideWhenSourceOpen) persistent.removeAll {
            it.pkg != null && it.pkg == foreground && (it as? Act.ChronoA)?.c?.recordingKind != RecordingKind.VOICE
        }

        val ringingTimer = persistent.firstOrNull { it is Act.TimerA && it.t.ringing }
        val activeCall = persistent.firstOrNull { it is Act.CallA && it.c.incoming }
        val pay = persistent.firstOrNull { it is Act.PayA }
        val urgentFrontId = (activeCall ?: ringingTimer ?: pay)?.id
        val persistentIds = persistent.map { it.id }
        val orderedIds = reconcileActivityOrder(savedOrder, persistentIds, urgentFrontId)
        val byId = persistent.associateBy { it.id }
        val ordered = orderedIds.mapNotNull { byId[it] }.toMutableList()

        // Выбранная активность выходит вперёд, но звонящий таймер всегда главный
        val ringing = (ordered.firstOrNull() as? Act.TimerA)?.t?.ringing == true || call?.incoming == true
        val selected = focus ?: pinned.takeIf { s.bubble && s.bubbleGestures }
        val i = ordered.indexOfFirst { it.id == selected }
        if (i > 0 && !ringing) ordered.add(0, ordered.removeAt(i))
        addAll(ordered)
    }

    val persistentActs = remember(acts) { acts.filterNot { it.transient } }
    val persistentIds = remember(persistentActs) { persistentActs.map { it.id } }
    val urgentFrontId = remember(acts) {
        acts.firstOrNull {
            (it is Act.CallA && it.c.incoming) || (it is Act.TimerA && it.t.ringing) || it is Act.PayA
        }?.id
    }
    LaunchedEffect(persistentIds, urgentFrontId) {
        val next = reconcileActivityOrder(IslandBus.activityOrder.value, persistentIds, urgentFrontId)
        if (IslandBus.activityOrder.value != next) IslandBus.activityOrder.value = next
    }

    val hasUrgentOrTransient = acts.any {
        it.transient || (it is Act.CallA && it.c.incoming) || (it is Act.TimerA && it.t.ringing)
    }
    val hasHiddenActivities = persistentActs.isNotEmpty() || charging?.brief == true
    LaunchedEffect(hasHiddenActivities, hasUrgentOrTransient, expanded, focus) {
        if (!hasHiddenActivities || hasUrgentOrTransient || (expanded && focus != Act.Idle.id)) {
            IslandBus.tucked.value = false
        }
    }

    // Пока двигают ползунок «Ширина с активностью», на острове пример: стрелка и метры
    val previewUntil by IslandBus.widthPreviewUntil.collectAsState()
    var previewNow by remember { mutableLongStateOf(0L) }
    LaunchedEffect(previewUntil) {
        while (true) {
            previewNow = android.os.SystemClock.elapsedRealtime()
            if (previewNow >= previewUntil) break
            delay(250)
        }
    }
    val previewing = previewNow < previewUntil
    val isTucked = tucked && !hasUrgentOrTransient && !expanded && !calibrating && !previewing

    // Во время подгонки размера показываем только пустую красную капсулу
    val primary = when {
        calibrating || s.collapseOnShade && shadeOpen || isTucked -> Act.Idle
        previewing -> Act.LiveA(WidthDemo)
        else -> primaryWithPendingAlarm(acts, expanded, focus).let { main ->
            if (main is Act.Idle && charging?.brief == true) charging else main
        }
    }
    val incoming = (primary as? Act.CallA)?.c?.incoming == true
    // Вторая активность — кружком рядом, третья — с противоположной стороны (iOS 27)
    val bubblesAllowed = s.bubble && !isTucked && !primary.transient && !incoming && !calibrating && !(s.collapseOnShade && shadeOpen)
    val secondary = if (!bubblesAllowed) null
    else secondaryWithPendingAlarm(acts, primary)
        ?: charging?.takeIf { it.brief && primary !is Act.ChargingA }
    val tertiary = if (!bubblesAllowed || secondary == null) null
    else tertiaryWithPendingAlarm(acts, primary, secondary)
    val showExpanded = expanded && !primary.transient && !incoming && !calibrating && !(s.collapseOnShade && shadeOpen)
    val h = s.heightDp.dp

    val rightAct = if (tertiary != null) secondary else secondary?.takeIf { s.bubbleSide == BubbleSide.RIGHT }
    val leftAct = if (tertiary != null) tertiary else secondary?.takeIf { s.bubbleSide == BubbleSide.LEFT }
    val rightOval = tertiary != null

    // Пузыри уходят с анимацией, поэтому помним последние активности в них
    val lastRight = remember { arrayOfNulls<Act>(1) }
    val lastRightOval = remember { booleanArrayOf(false) }
    if (rightAct != null) {
        lastRight[0] = rightAct
        lastRightOval[0] = rightOval
    }
    val lastLeft = remember { arrayOfNulls<Act>(1) }
    if (leftAct != null) lastLeft[0] = leftAct

    val rightBubbleVisible = rightAct != null && !showExpanded
    val leftBubbleVisible = leftAct != null && !showExpanded
    val instantSplit = showExpanded || s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
    val splitProgress = animateFloatAsState(
        targetValue = if (rightBubbleVisible) 1f else 0f,
        animationSpec = if (instantSplit) snap() else splitLiquidSpec(s, settle = !rightBubbleVisible),
        label = "splitProgress",
    )
    val leftSplitProgress = animateFloatAsState(
        targetValue = if (leftBubbleVisible) 1f else 0f,
        animationSpec = if (instantSplit) snap() else splitLiquidSpec(s, settle = !leftBubbleVisible),
        label = "leftSplitProgress",
    )
    val baseDiameter = iosCompactCapsuleHeight(primary, s)
    val rightWidth = if (rightOval || (rightAct == null && lastRightOval[0])) {
        bubbleWidthFor(baseDiameter, oval = true)
    } else baseDiameter
    // Место под пузыри читается при измерении: кадр анимации не пересобирает остров
    val slot = remember(primary, s, splitProgress, rightWidth) {
        derivedStateOf { (rightWidth + 6.dp) * splitProgress.value }
    }
    val leftSlot = remember(primary, s, leftSplitProgress, baseDiameter) {
        derivedStateOf { (baseDiameter + 6.dp) * leftSplitProgress.value }
    }

    val pinAvailable = pinned != null && acts.any { it.id == pinned && !it.transient }
    LaunchedEffect(pinned, pinAvailable, s.bubble, s.bubbleGestures) {
        if (pinned != null && (!pinAvailable || !s.bubble || !s.bubbleGestures)) IslandBus.pinnedActivity.value = null
    }

    // Раскрытая активность пропала (музыку закрыли, таймер отменили) — сворачиваемся, а не показываем часы
    val focusGone = expanded && focus != null && focus != Act.Idle.id && acts.none { it.id == focus }
    LaunchedEffect(focusGone) { if (focusGone) Controls.collapse() }

    // «Сворачивать раскрытый остров»: если его столько секунд не трогают, он сворачивается сам
    LaunchedEffect(showExpanded, s.autoCollapseSec) {
        val limit = s.autoCollapseSec * 1000L
        if (!showExpanded || limit <= 0) return@LaunchedEffect
        val opened = SystemClock.elapsedRealtime()
        while (true) {
            val idle = SystemClock.elapsedRealtime() - maxOf(opened, IslandBus.lastTouch)
            if (idle >= limit) break
            delay(limit - idle)
        }
        Controls.collapse()
    }

    val keyguard by IslandBus.keyguard.collectAsState()
    val autoHideEligible = shouldTimeOutIdle(s, primary is Act.Idle && secondary == null, showExpanded, calibrating, screenOn, keyguard, shadeOpen)
    var idleTimedOut by remember { mutableStateOf(false) }
    var idleWakeRevision by remember { mutableLongStateOf(0L) }
    LaunchedEffect(autoHideEligible, s.idleHideSec, idleWakeRevision) {
        idleTimedOut = false
        if (!autoHideEligible) return@LaunchedEffect
        val started = SystemClock.elapsedRealtime()
        val timeout = s.idleHideSec.coerceIn(1, 300) * 1000L
        // Sleep to the deadline; touches extend it without a polling loop.
        while (true) {
            val remaining = timeout - (SystemClock.elapsedRealtime() - maxOf(started, IslandBus.lastTouch))
            if (remaining <= 0) break
            delay(remaining)
        }
        idleTimedOut = true
    }
    val powerHideUntil by IslandBus.powerHideUntil.collectAsState()
    var powerHideActive by remember { mutableStateOf(false) }
    LaunchedEffect(powerHideUntil, s.hideOnCharging, calibrating, screenOn) {
        if (!s.enabled || !s.hideOnCharging || calibrating || !screenOn || powerHideUntil <= 0L) {
            powerHideActive = false
            return@LaunchedEffect
        }
        val remaining = powerHideUntil - SystemClock.elapsedRealtime()
        if (remaining <= 0L) {
            powerHideActive = false
            return@LaunchedEffect
        }
        powerHideActive = true
        delay(remaining)
        powerHideActive = false
    }
    val urgent = incoming || (primary as? Act.TimerA)?.t?.ringing == true
    val powerHidden = shouldHideForPowerConnect(
        settings = s,
        powerHideUntilMs = if (powerHideActive) powerHideUntil else 0L,
        nowElapsedMs = if (powerHideActive) powerHideUntil - 1L else Long.MAX_VALUE,
        calibrating = calibrating,
        urgent = urgent,
    )
    var closingSiri by remember { mutableStateOf<com.akira.island.core.SiriAiState?>(null) }
    val activeSiri = if (calibrating) null else (siriAi ?: closingSiri)
    val siriClosing = !calibrating && siriAi == null && closingSiri != null
    LaunchedEffect(siriAi, calibrating) {
        if (calibrating) {
            closingSiri = null
        } else if (siriAi != null) {
            closingSiri = siriAi
        }
    }
    val siriMounted = activeSiri != null
    val timedHidden = autoHideEligible && idleTimedOut
    // Explicitly hiding the empty capsule retains its previous non-interactive behavior.
    val hidden = !siriMounted && (powerHidden || timedHidden || s.hideIdle && primary is Act.Idle && secondary == null && !showExpanded && !calibrating && !(s.evLock && keyguard) && !isTucked)
    val idleRateVisible = s.idleNetworkRate && !hidden && !siriMounted && !showExpanded && !keyguard && !calibrating &&
        !(s.collapseOnShade && shadeOpen) && primary is Act.Idle
    if (onIdleNetworkVisible != null) {
        DisposableEffect(idleRateVisible) {
            onIdleNetworkVisible(idleRateVisible)
            onDispose { onIdleNetworkVisible(false) }
        }
    }
    val wakeBounds = remember { mutableStateOf(Rect.Zero) }

    // Спрятанный остров не ловит касания, даже пока уходит
    if (hidden) {
        SideEffect {
            onBodyBounds(if (timedHidden && !powerHidden) wakeBounds.value else Rect.Zero)
            onBubbleBounds(Rect.Zero)
            onTertiaryBubbleBounds(Rect.Zero)
        }
    } else if (siriMounted) {
        SideEffect {
            onBubbleBounds(Rect.Zero)
            onTertiaryBubbleBounds(Rect.Zero)
        }
    }
    val hiddenNow = rememberUpdatedState(hidden)
    val siriMountedNow = rememberUpdatedState(siriMounted)
    val timedHiddenNow = rememberUpdatedState(timedHidden && !powerHidden)

    // Где остров в окне — вокруг него рисуются эффекты пасхалки
    val body = remember { mutableStateOf(Rect.Zero) }
    val onBody = remember(onBodyBounds) {
        { r: Rect ->
            if (!siriMountedNow.value) {
                body.value = r
                onBodyBounds(if (hiddenNow.value) { if (timedHiddenNow.value) wakeBounds.value else Rect.Zero } else r)
            }
        }
    }
    val onBubble = remember(onBubbleBounds) { { r: Rect -> onBubbleBounds(if (hiddenNow.value || siriMountedNow.value) Rect.Zero else r) } }
    val onTertiaryBubble = remember(onTertiaryBubbleBounds) { { r: Rect -> onTertiaryBubbleBounds(if (hiddenNow.value || siriMountedNow.value) Rect.Zero else r) } }
    val eggOn = egg && !calibrating && !siriMounted

    // Остров меряется по своему размеру, а не по окну, и стоит сверху по центру окна
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Оплата: волны NFC и вспышка успеха вокруг острова, как в ролике
        if (!calibrating) PayEffects(primary, { body.value }, s)
        // Пасхалка: свечение за островом, вспышки и звёзды поверх
        if (eggOn) EggGlow { body.value }
        // «Скрывать пустой остров»: он не пропадает рывком, а уходит в камеру и выходит из неё
        val top = TransformOrigin(0.5f, 0f)
        if (!siriMounted) {
            AnimatedVisibility(
                !hidden,
                enter = if (s.reduceEffects) fadeIn() else scaleIn(islandSpec(s), initialScale = 0.3f, transformOrigin = top) + fadeIn(tween(120)),
                exit = if (s.reduceEffects) fadeOut() else scaleOut(islandSpec(s), targetScale = 0.3f, transformOrigin = top) + fadeOut(tween(160)),
            ) {
                val activeIds = persistentActs.map { it.id }
                val swapWithIndex: (Int) -> Unit = remember(activeIds) {
                    { targetIndex ->
                        if (activeIds.size > 1) {
                            IslandBus.activityOrder.value = swapActivityOrder(IslandBus.activityOrder.value, activeIds, 0, targetIndex)
                            IslandBus.focus.value = null
                            IslandBus.pinnedActivity.value = null
                        }
                    }
                }
                val cycleOrder: () -> Unit = remember(activeIds) {
                    {
                        if (activeIds.size > 1) {
                            IslandBus.activityOrder.value = cycleActivityOrder(IslandBus.activityOrder.value, activeIds)
                            IslandBus.focus.value = null
                            IslandBus.pinnedActivity.value = null
                        }
                    }
                }
                CompositionLocalProvider(LocalActivities provides persistentActs) {
                    val rightBubble = lastRight[0]?.withoutChargingWave(showExpanded)
                    val leftBubble = lastLeft[0]?.withoutChargingWave(showExpanded)
                    IslandRow(
                        slot = slot,
                        s = s,
                        primary = primary,
                        showExpanded = showExpanded,
                        lyrics = lyrics,
                        battery = battery,
                        bubbleVisible = rightBubbleVisible,
                        bubbleAct = rightBubble,
                        calibrating = calibrating,
                        onBodyBounds = onBody,
                        onBubbleBounds = onBubble,
                        onBackdropShape = onBackdropShape,
                        onBackdropSampler = onBackdropSampler,
                        rotation = rotation,
                        splitProgress = splitProgress,
                        leftBubbleVisible = leftBubbleVisible,
                        leftBubbleAct = leftBubble,
                        leftSlot = leftSlot,
                        leftSplitProgress = leftSplitProgress,
                        onLeftBubbleBounds = onTertiaryBubble,
                        rightBubbleOval = rightOval || (!rightBubbleVisible && lastRightOval[0]),
                        onSwapRightBubble = { swapWithIndex(1) },
                        onSwapLeftBubble = { swapWithIndex(if (tertiary != null) 2 else 1) },
                        tucked = isTucked,
                        hasHiddenActivities = hasHiddenActivities,
                        onTuckChange = { IslandBus.tucked.value = it },
                        onCycleActivities = cycleOrder,
                    )
                }
            }
        }
        if (activeSiri != null) {
            SiriIslandOverlay(
                state = activeSiri,
                s = s,
                closing = siriClosing,
                onExitComplete = {
                    if (IslandBus.siriAi.value == null) {
                        closingSiri = null
                    }
                },
                onBounds = { r ->
                    body.value = r
                    onBodyBounds(r)
                },
                onBackdropShape = onBackdropShape,
                onBackdropSampler = onBackdropSampler,
            )
        }
        if (timedHidden && !powerHidden && !siriMounted) CameraWakeTarget(s, onBounds = { r ->
            wakeBounds.value = r
            onBodyBounds(r)
        }) {
            IslandBus.lastTouch = SystemClock.elapsedRealtime()
            idleTimedOut = false
            idleWakeRevision++
        }
        if (eggOn) {
            EggSparks { body.value }
            EggDriver({ body.value }, s)
        }
        com.akira.island.face.FaceUnlockLayer(s, allowed = !calibrating && !shadeOpen &&
            !showExpanded && !eggOn && !siriMounted)
    }
}

/** Only the area at the camera remains tappable after a timed hide, not the old wide capsule. */
@Composable
internal fun CameraWakeTarget(s: IslandSettings, onBounds: (Rect) -> Unit, onWake: () -> Unit) {
    val label = tr("Показать остров", "Show the island")
    Box(Modifier.layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        val room = ((constraints.maxWidth - s.widthDp.dp.roundToPx() - 2 * ISLAND_PAD_DP.dp.roundToPx()) / 2).coerceAtLeast(0)
        layout(p.width, p.height) { p.place(s.offsetXDp.dp.roundToPx().coerceIn(-room, room), 0) }
    }.padding(ISLAND_PAD_DP.dp)) {
        Box(Modifier.size(s.widthDp.coerceIn(24f, 48f).dp, s.heightDp.coerceIn(24f, 48f).dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .testTag("idle-island-wake")
            .semantics { contentDescription = label }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = label, onClick = onWake))
    }
}

private class MetaballBridgeGeometry {
    var bodyX = 0f
    var bodyY = 0f
    var bodyW = 0f
    var bodyH = 0f
    var bubbleX = 0f
    var bubbleY = 0f
    var bubbleW = 0f
    var bubbleH = 0f
}

@Composable
internal fun IslandRow(
    slot: State<Dp>,
    s: IslandSettings,
    primary: Act,
    showExpanded: Boolean,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    bubbleVisible: Boolean,
    bubbleAct: Act?,
    calibrating: Boolean,
    onBodyBounds: (Rect) -> Unit,
    onBubbleBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    rotation: Int = 0,
    fixedViewport: Boolean = false,
    splitProgress: State<Float>? = null,
    leftBubbleVisible: Boolean = false,
    leftBubbleAct: Act? = null,
    leftSlot: State<Dp>? = null,
    leftSplitProgress: State<Float>? = null,
    onLeftBubbleBounds: (Rect) -> Unit = {},
    rightBubbleOval: Boolean = false,
    onSwapRightBubble: (() -> Unit)? = null,
    onSwapLeftBubble: (() -> Unit)? = null,
    tucked: Boolean = false,
    hasHiddenActivities: Boolean = false,
    onTuckChange: ((Boolean) -> Unit)? = null,
    onCycleActivities: (() -> Unit)? = null,
) {
    val compactWidth = remember { mutableIntStateOf(0) }
    val wrapPreview = LocalIslandPreview.current && !fixedViewport
    val detail by IslandBus.messageDetail.collectAsState()
    val bubbleDiameter = iosCompactCapsuleHeight(primary, s)
    val zeroDp = remember { mutableStateOf(0.dp) }
    val zeroProgress = remember { mutableStateOf(0f) }

    // Legacy single-bubble callers (previews/tests) pass bubbleVisible on BubbleSide.LEFT without left* args.
    val legacyLeftOnly = leftSlot == null && !leftBubbleVisible && leftBubbleAct == null && s.bubbleSide == BubbleSide.LEFT
    val rVisible = if (legacyLeftOnly) false else bubbleVisible
    val rAct = if (legacyLeftOnly) null else bubbleAct
    val rSlot = if (legacyLeftOnly) zeroDp else slot
    val lVisible = if (legacyLeftOnly) bubbleVisible else leftBubbleVisible
    val lAct = if (legacyLeftOnly) bubbleAct else leftBubbleAct
    val lSlot = if (legacyLeftOnly) slot else (leftSlot ?: zeroDp)
    val rOnBounds = if (legacyLeftOnly) ({ _: Rect -> }) else onBubbleBounds
    val lOnBounds = if (legacyLeftOnly) onBubbleBounds else onLeftBubbleBounds

    val rProgress = if (legacyLeftOnly) zeroProgress else (splitProgress ?: remember(rSlot, bubbleDiameter, rVisible) {
        derivedStateOf {
            val full = (bubbleDiameter + 6.dp).value
            if (full > 0f && rSlot.value.value > 0f) (rSlot.value.value / full).coerceIn(0f, 1.35f)
            else if (rVisible) 1f else 0f
        }
    })
    val lProgress = if (legacyLeftOnly) {
        splitProgress ?: remember(lSlot, bubbleDiameter, lVisible) {
            derivedStateOf {
                val full = (bubbleDiameter + 6.dp).value
                if (full > 0f && lSlot.value.value > 0f) (lSlot.value.value / full).coerceIn(0f, 1.35f)
                else if (lVisible) 1f else 0f
            }
        }
    } else (leftSplitProgress ?: zeroProgress)

    val rightWidth = bubbleWidthFor(bubbleDiameter, oval = !legacyLeftOnly && rightBubbleOval)
    val rightBridgeGeom = remember { MetaballBridgeGeometry() }
    val leftBridgeGeom = remember { MetaballBridgeGeometry() }
    val landscape = !LocalIslandPreview.current && IslandBus.landscape.collectAsState().value
    val moveBelow = !calibrating && !wrapPreview && !landscape && rotation == 0 &&
        shouldDropBelowStatusBar(primary, showExpanded, s, detail && !LocalIslandPreview.current)
    val below = if (moveBelow) (statusBarHeight() + 4.dp - s.topOffsetDp.dp).coerceAtLeast(0.dp) else 0.dp
    val drop = animateDpAsState(below, iosExpandSpring(s, settle = !moveBelow), label = "belowStatusBar")
    val reportCompactWidth: (Int) -> Unit = remember { { compactWidth.intValue = it } }
    val anySplitVisible = rVisible || lVisible
    val dualSplitVisible = rVisible && lVisible
    val twoActivitiesActive = !showExpanded && (rVisible xor lVisible)
    val splitOffsetTarget = if (twoActivitiesActive) s.splitOffsetXDp.coerceIn(-30, 30).dp else 0.dp
    val splitOffset = animateDpAsState(
        targetValue = splitOffsetTarget,
        animationSpec = if (s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) snap()
        else iosExpandSpring(s, settle = !twoActivitiesActive),
        label = "splitOffsetX",
    )
    val combinedSplit = remember(rProgress, lProgress) {
        derivedStateOf { maxOf(rProgress.value, lProgress.value) }
    }
    val dualSplit = remember(rProgress, lProgress) {
        derivedStateOf { minOf(rProgress.value, lProgress.value) }
    }
    Layout(
        modifier = Modifier.padding(vertical = ISLAND_PAD_DP.dp),
        content = {
            MetaballBridge(rProgress, rAct, showExpanded, calibrating, s, bubbleDiameter, left = false, geom = rightBridgeGeom)
            BubbleSlot(rVisible, rAct, s, bubbleDiameter, rightWidth, rOnBounds, left = false, rProgress, showExpanded,
                onSwapToPrimary = onSwapRightBubble)
            MetaballBridge(lProgress, lAct, showExpanded, calibrating, s, bubbleDiameter, left = true, geom = leftBridgeGeom)
            BubbleSlot(lVisible, lAct, s, bubbleDiameter, bubbleDiameter, lOnBounds, left = true, lProgress, showExpanded,
                onSwapToPrimary = onSwapLeftBubble ?: onSwapRightBubble)
            CompositionLocalProvider(
                LocalSplitIsland provides anySplitVisible,
                LocalDualSplitIsland provides dualSplitVisible,
                LocalSplitProgress provides combinedSplit,
                LocalDualSplitProgress provides dualSplit,
            ) {
                IslandBody(primary, showExpanded, s, lyrics, battery, calibrating, onBodyBounds,
                    onBackdropShape, onBackdropSampler, onCompactWidth = reportCompactWidth, rotation = rotation, belowStatusBar = moveBelow,
                    tucked = tucked, hasHiddenActivities = hasHiddenActivities, onTuckChange = onTuckChange, onCycleActivities = onCycleActivities)
            }
        },
    ) { children, constraints ->
        val pad = ISLAND_PAD_DP.dp.roundToPx()
        val offset = (s.offsetXDp.dp + splitOffset.value).roundToPx()
        val leftExtraPx = effectiveSplitLeftWidthDp(
            s = s,
            split = anySplitVisible,
            splitProgress = combinedSplit.value,
            dualSplit = dualSplitVisible,
            dualProgress = dualSplit.value,
        ).roundToPx().coerceAtLeast(0)
        val rSpace = if (!showExpanded && rVisible) (rightWidth + 6.dp).roundToPx() else 0
        val lSpace = if (!showExpanded && lVisible) (bubbleDiameter + 6.dp).roundToPx() else 0
        val bubbleSpace = maxOf(rSpace, lSpace)
        val maxBodyWidth = when {
            wrapPreview || !constraints.hasBoundedWidth -> Constraints.Infinity
            leftExtraPx > 0 && (rVisible xor lVisible) ->
                (constraints.maxWidth - 2 * pad - rSpace - lSpace).coerceAtLeast(0)
            else -> islandBodyWidthLimit(constraints.maxWidth, pad, bubbleSpace)
        }
        val loose = Constraints(maxWidth = maxBodyWidth, maxHeight = constraints.maxHeight)
        val dy = drop.value.roundToPx().coerceAtLeast(0)
        val bodyMaxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - dy).coerceAtLeast(0) else Constraints.Infinity
        val body = children[4].measure(loose.copy(maxHeight = bodyMaxHeight))
        val rightBubble = children[1].measure(loose)
        val leftBubble = children[3].measure(loose)
        val sideFootprint = maxOf(rightBubble.width, leftBubble.width)
        val extraPreviewRoom = if (wrapPreview) abs(offset) * 2 + leftExtraPx else 0
        val width = if (constraints.hasBoundedWidth && !wrapPreview) constraints.maxWidth
            else (body.width + 2 * (sideFootprint + pad) + extraPreviewRoom).coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = maxOf(body.height + dy, rightBubble.height, leftBubble.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        val rightBridge = children[0].measure(Constraints.fixed(width, layoutHeight))
        val leftBridge = children[2].measure(Constraints.fixed(width, layoutHeight))
        layout(width, layoutHeight) {
            val placement = dualIslandPlacement(
                width = width,
                body = body.width,
                compact = compactWidth.intValue,
                rightBubble = rightBubble.width,
                rightSlot = rSlot.value.roundToPx(),
                rightProgress = rProgress.value,
                leftBubble = leftBubble.width,
                leftSlot = lSlot.value.roundToPx(),
                leftProgress = lProgress.value,
                pad = pad,
                offset = offset,
                leftExtra = leftExtraPx,
            )
            rightBridgeGeom.bodyX = placement.bodyX.toFloat()
            rightBridgeGeom.bodyY = dy.toFloat()
            rightBridgeGeom.bodyW = body.width.toFloat()
            rightBridgeGeom.bodyH = body.height.toFloat()
            rightBridgeGeom.bubbleX = placement.rightBubbleX.toFloat()
            rightBridgeGeom.bubbleY = 0f
            rightBridgeGeom.bubbleW = rightBubble.width.toFloat()
            rightBridgeGeom.bubbleH = rightBubble.height.toFloat()

            leftBridgeGeom.bodyX = placement.bodyX.toFloat()
            leftBridgeGeom.bodyY = dy.toFloat()
            leftBridgeGeom.bodyW = body.width.toFloat()
            leftBridgeGeom.bodyH = body.height.toFloat()
            leftBridgeGeom.bubbleX = placement.leftBubbleX.toFloat()
            leftBridgeGeom.bubbleY = 0f
            leftBridgeGeom.bubbleW = leftBubble.width.toFloat()
            leftBridgeGeom.bubbleH = leftBubble.height.toFloat()

            rightBridge.place(0, 0, zIndex = 0f)
            leftBridge.place(0, 0, zIndex = 0f)
            rightBubble.place(placement.rightBubbleX, 0, zIndex = 0.5f)
            leftBubble.place(placement.leftBubbleX, 0, zIndex = 0.5f)
            body.place(placement.bodyX, dy, zIndex = 1f)
        }
    }
}

@Composable
private fun MetaballBridge(
    splitProgress: State<Float>,
    act: Act?,
    showExpanded: Boolean,
    calibrating: Boolean,
    s: IslandSettings,
    diameter: Dp,
    left: Boolean,
    geom: MetaballBridgeGeometry,
) {
    val bridgeColor = if (s.material == com.akira.island.data.IslandMaterial.PLAIN) islandFill(s) else OledBlack
    Canvas(Modifier.fillMaxSize().zIndex(0f)) {
        if (act == null || showExpanded || calibrating || s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) {
            return@Canvas
        }
        val p = splitProgress.value
        if (p !in 0.03f..0.72f) return@Canvas
        val bodyW = geom.bodyW
        val bodyH = geom.bodyH
        val d = geom.bubbleH.takeIf { it > 0f } ?: diameter.toPx()
        if (bodyW <= 0f || bodyH <= 0f || d <= 0f) return@Canvas

        val pClamped = p.coerceIn(0f, 1f)
        val bubbleScale = 0.42f + 0.58f * pClamped
        val dir = if (left) -1f else 1f
        val extraPush = dir * sin(PI * pClamped).toFloat() * (d * 0.46f)
        val r1 = bodyH / 2f
        val r2 = (d / 2f) * bubbleScale
        val c1x = if (left) geom.bodyX + r1 else geom.bodyX + bodyW - r1
        val c1y = geom.bodyY + r1
        val ovalHalfSpan = ((geom.bubbleW - d).coerceAtLeast(0f) * 0.5f * bubbleScale)
        val c2x = geom.bubbleX + geom.bubbleW / 2f - dir * ovalHalfSpan + extraPush
        val c2y = geom.bubbleY + geom.bubbleH / 2f

        val x1 = c1x
        val x2 = if (dir > 0f) maxOf(x1 + 2f, c2x) else minOf(x1 - 2f, c2x)
        val y1Top = c1y - r1
        val y1Bot = c1y + r1
        val y2Top = c2y - r2
        val y2Bot = c2y + r2

        val neckT = ((p - 0.05f) / (0.72f - 0.05f)).coerceIn(0f, 1f)
        val maxHalfNeck = (d * 0.86f) * 0.5f
        val halfNeck = maxHalfNeck * (1f - neckT)
        val edge1 = c1x + dir * r1
        val edge2 = c2x - dir * r2
        val midX = ((edge1 + edge2) * 0.5f).let { m ->
            if (dir > 0f) m.coerceIn(x1, x2) else m.coerceIn(x2, x1)
        }
        val centerY = (c1y + c2y) * 0.5f
        val ctrlTopY = 2f * (centerY - halfNeck) - 0.5f * (y1Top + y2Top)
        val ctrlBotY = 2f * (centerY + halfNeck) - 0.5f * (y1Bot + y2Bot)

        val path = Path().apply {
            moveTo(x1, y1Top)
            quadraticBezierTo(midX, ctrlTopY, x2, y2Top)
            lineTo(x2, y2Bot)
            quadraticBezierTo(midX, ctrlBotY, x1, y1Bot)
            close()
        }
        drawPath(path, color = bridgeColor)
    }
}

/** Нужно ли опускать остров под строку состояния: всё, что шире/выше компактной капсулы у камеры. */
internal fun shouldDropBelowStatusBar(primary: Act, showExpanded: Boolean, s: IslandSettings, detail: Boolean = false): Boolean {
    if (!s.expandBelowStatusBar) return false
    if (showExpanded) return true
    return when (primary) {
        is Act.CallA -> primary.c.incoming
        is Act.PayA -> true
        is Act.NoticeA -> {
            val n = primary.n
            when {
                n.message != null && detail -> true
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.ICON -> false
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.PILL -> false
                n.style == NoticeStyle.PILL || (n.title.isBlank() && n.state == null) -> false
                else -> true
            }
        }
        else -> false
    }
}

internal fun islandBodyWidthLimit(viewportWidth: Int, padding: Int, bubbleSpace: Int): Int =
    (viewportWidth - 2 * (padding + bubbleSpace)).coerceAtLeast(0)

internal data class IslandPlacement(val bodyX: Int, val bubbleX: Int)

internal data class DualIslandPlacement(val bodyX: Int, val rightBubbleX: Int, val leftBubbleX: Int)

internal fun islandPlacement(
    width: Int,
    body: Int,
    compact: Int,
    bubble: Int,
    slot: Int,
    pad: Int,
    offset: Int,
    left: Boolean,
): IslandPlacement {
    val dual = dualIslandPlacement(
        width = width,
        body = body,
        compact = compact,
        rightBubble = if (left) 0 else bubble,
        rightSlot = if (left) 0 else slot,
        rightProgress = if (left) 0f else if (slot > 0) 1f else 0f,
        leftBubble = if (left) bubble else 0,
        leftSlot = if (left) slot else 0,
        leftProgress = if (left) if (slot > 0) 1f else 0f else 0f,
        pad = pad,
        offset = offset,
    )
    return IslandPlacement(dual.bodyX, if (left) dual.leftBubbleX else dual.rightBubbleX)
}

internal fun dualIslandPlacement(
    width: Int,
    body: Int,
    compact: Int,
    rightBubble: Int,
    rightSlot: Int,
    rightProgress: Float,
    leftBubble: Int,
    leftSlot: Int,
    leftProgress: Float,
    pad: Int,
    offset: Int,
    leftExtra: Int = 0,
): DualIslandPlacement {
    val extraLeft = leftExtra.coerceIn(0, body)
    val symBody = body - extraLeft
    val rawCompact = if (compact > 0) minOf(body, compact) else body
    val symAnchor = (rawCompact - extraLeft).coerceAtLeast(0)
    val extR = rightSlot.coerceAtLeast(0)
    val extL = leftSlot.coerceAtLeast(0)
    val pR = rightProgress.coerceIn(0f, 1f)
    val pL = leftProgress.coerceIn(0f, 1f)
    val shift = ((extR * (1f - pL) - extL * (1f - pR)) * 0.5f).toInt()
    val bodyLeftRel = -(symBody / 2) - extraLeft - shift
    val bodyRightRel = bodyLeftRel + body
    val rightBubbleLeftRel = symAnchor / 2 + extR - shift - rightBubble
    val rightBubbleRightRel = rightBubbleLeftRel + rightBubble
    val leftBubbleLeftRel = -(symAnchor / 2) - extraLeft - extL - shift
    val leftBubbleRightRel = leftBubbleLeftRel + leftBubble

    val anchorLeftRel = -(symAnchor / 2) - extraLeft - shift
    val anchorRightRel = anchorLeftRel + symAnchor + extraLeft
    val minRel = minOf(
        anchorLeftRel,
        if (leftBubble > 0 && extL > 0) leftBubbleLeftRel else anchorLeftRel,
        if (rightBubble > 0 && extR > 0) rightBubbleLeftRel else anchorLeftRel,
    )
    val maxRel = maxOf(
        anchorRightRel,
        if (leftBubble > 0 && extL > 0) leftBubbleRightRel else anchorRightRel,
        if (rightBubble > 0 && extR > 0) rightBubbleRightRel else anchorRightRel,
    )
    val minOffset = pad - (width / 2) - minRel
    val maxOffset = (width - pad) - (width / 2) - maxRel
    val appliedOffset = if (minOffset <= maxOffset) offset.coerceIn(minOffset, maxOffset) else 0
    val center = width / 2 + appliedOffset
    val rawBodyX = center + bodyLeftRel
    val rawRightX = center + rightBubbleLeftRel
    val rawLeftX = center + leftBubbleLeftRel
    val bodyX = if (body <= width - 2 * pad) rawBodyX.coerceIn(pad, width - pad - body) else rawBodyX
    val rightX = if (rightBubble <= width - 2 * pad) rawRightX.coerceIn(pad, width - pad - rightBubble) else rawRightX
    val leftX = if (leftBubble <= width - 2 * pad) rawLeftX.coerceIn(pad, width - pad - leftBubble) else rawLeftX
    return DualIslandPlacement(bodyX, rightX, leftX)
}

internal fun Act.supportsOvalBubble(): Boolean =
    this is Act.MediaA || this is Act.ChronoA || this is Act.LiveA || this is Act.InboxA || this is Act.ProgressA

internal fun bubbleWidthFor(height: Dp, oval: Boolean): Dp =
    if (oval) height * 1.22f else height

internal fun bubbleWidthFor(act: Act, height: Dp, oval: Boolean): Dp =
    bubbleWidthFor(height, oval && act.supportsOvalBubble())

@Composable
private fun BubbleSlot(
    visible: Boolean,
    act: Act?,
    s: IslandSettings,
    diameter: Dp,
    bubbleWidth: Dp,
    onBounds: (Rect) -> Unit,
    left: Boolean,
    splitProgress: State<Float>,
    showExpanded: Boolean,
    onSwapToPrimary: (() -> Unit)? = null,
) {
    LaunchedEffect(visible) { if (!visible) onBounds(Rect.Zero) }
    val density = LocalDensity.current
    val instant = showExpanded || s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
    val active = act != null && (visible || (!instant && splitProgress.value > 0.005f))
    Box(Modifier.zIndex(0.5f)) {
        if (active && act != null) {
            Box(
                Modifier
                    .onGloballyPositioned { onBounds(if (visible) it.boundsInWindow() else Rect.Zero) }
                    .graphicsLayer {
                        if (instant) {
                            scaleX = 1f
                            scaleY = 1f
                            translationX = 0f
                        } else {
                            val pRaw = splitProgress.value
                            val pClamped = pRaw.coerceIn(0f, 1f)
                            val sc = (0.42f + 0.58f * pRaw).coerceIn(0.42f, 1.05f)
                            scaleX = sc
                            scaleY = sc
                            val dir = if (left) -1f else 1f
                            translationX = with(density) { dir * sin(PI * pClamped).toFloat() * (diameter * 0.46f).toPx() }
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                    },
            ) {
                IslandTextTheme(s) {
                    BubbleContent(
                        act = act,
                        s = s,
                        h = diameter,
                        width = bubbleWidth,
                        left = left,
                        clickable = visible,
                        onSwapToPrimary = onSwapToPrimary,
                        iconAlpha = {
                            if (instant) 1f
                            else {
                                val p = splitProgress.value
                                if (visible) ((p - 0.68f) / 0.28f).coerceIn(0f, 1f)
                                else ((p - 0.72f) / 0.24f).coerceIn(0f, 1f)
                            }
                        },
                        iconScale = {
                            if (instant) 1f
                            else {
                                val p = splitProgress.value
                                val a = if (visible) ((p - 0.68f) / 0.28f).coerceIn(0f, 1f)
                                else ((p - 0.72f) / 0.24f).coerceIn(0f, 1f)
                                0.72f + 0.28f * a
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun IslandBody(
    primary: Act,
    expanded: Boolean,
    s: IslandSettings,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    calibrating: Boolean,
    onBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onCompactWidth: ((Int) -> Unit)? = null,
    rotation: Int = 0,
    belowStatusBar: Boolean = false,
    tucked: Boolean = false,
    hasHiddenActivities: Boolean = false,
    onTuckChange: ((Boolean) -> Unit)? = null,
    onCycleActivities: (() -> Unit)? = null,
) {
    val preview = LocalIslandPreview.current
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val activities by rememberUpdatedState(LocalActivities.current)
    val scope = rememberCoroutineScope()
    val conf = LocalConfiguration.current
    // Раскрытый остров iPhone — 371 pt при ширине экрана 393 pt, то есть по 11 с каждой стороны;
    // «Ширина раскрытого острова» в «Оформлении» делает его уже
    val expandedWidth = expandedWidth(conf.screenWidthDp.dp, s)
    val h = s.heightDp.dp

    val realKeyguard by IslandBus.keyguard.collectAsState()
    val keyguard = LocalPreviewKeyguard.current ?: realKeyguard
    val lockPillActive = !expanded && primary is Act.Idle && s.evLock && keyguard && !s.idleNetworkRate && !s.idleClockBattery
    // Concentric Apple HIG corner radii: 44.dp on expanded cards, full 50% capsule on compact/idle pills
    val cornerDefault = when {
        expanded && primary is Act.TorchA -> 48.dp
        expanded && (primary is Act.Idle || primary is Act.ChargingA) -> 38.dp
        expanded -> IosExpandedCornerRadius
        primary is Act.NoticeA && primary.n.style == NoticeStyle.MESSAGE && s.messageStyle == MessageStyle.PILL -> 40.dp
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.MESSAGE || primary.n.style == NoticeStyle.EGG) -> 32.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.UPDATE -> 36.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.WIDE && primary.n.title.isNotBlank() -> noticeHeight(s) / 2
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.PAY_DONE ||
            primary.n.style == NoticeStyle.LIVE || primary.n.style == NoticeStyle.ALARM || primary.n.style == NoticeStyle.SENT) -> noticeHeight(s) / 2
        primary is Act.PayA -> noticeHeight(s) / 2
        primary is Act.CallA && primary.c.incoming -> callHeight(s) / 2
        lockPillActive -> (if (s.fineHeight == null && s.height == 31 && s.activeExtra == 6) IosCompactHeight else activeHeight(s)) / 2
        primary is Act.Idle -> iosCompactCapsuleHeight(primary, s) / 2
        else -> iosCompactCapsuleHeight(primary, s) / 2
    }
    val realDetail by IslandBus.messageDetail.collectAsState()
    val detail = realDetail && !preview
    val large = s.usesCardSurface(expanded, (primary as? Act.NoticeA)?.n?.style, detail)
    val radius = if (large) s.expandedCornerRadius else s.cornerRadius
    val cornerTarget = if (radius >= 0) radius.dp else cornerDefault
    // Скругление читается при рисовании: кадр раскрытия перерисовывает рамку и стекло, а не пересобирает остров
    val corner = animateDpAsState(cornerTarget, iosExpandSpring(s, settle = !expanded), label = "corner")
    val shape = remember(corner, s.notch, s.notchTopRadius) { AnimatedIslandShape(corner, s.notch, s.notchTopRadius) }
    val accent = primary.surfaceAccent()
    val scene = primary.motionFrame(expanded)
    val frames = updateTransition(scene, label = "island")
    val gradientMedia = (primary as? Act.MediaA)?.m?.takeIf { expanded && s.playerGradient && !calibrating }
    val playerLightActive = gradientMedia != null
    val playerTouch = remember(playerLightActive) { mutableStateOf(PlayerLightTouch()) }
    val cardRotation = if (s.expandStyle == ExpandStyle.SOFT &&
        (frames.currentState.expanded || frames.targetState.expanded)) rotation else 0
    val waveArtwork = (primary as? Act.MediaA)?.m?.art?.takeIf {
        expanded && !calibrating && s.playerStyle == PlayerStyle.WAVES
    }
    val playerBackdrop = wavesArtworkBackdrop(waveArtwork, animate = !s.reduceEffects, rotation = cardRotation)
        .then(playerGradient(gradientMedia, s.usesBackdropBlur, animated = !s.reduceEffects, rotation = cardRotation))
    val playerHighlight = if (gradientMedia != null)
        Modifier.playerTouchHighlight(gradientMedia, playerTouch, s.reduceEffects) else Modifier

    // Свечение цвета обложки, пока играет музыка («Эффекты»): с треком цвет плавно меняется, с паузой гаснет
    val playingMedia = (primary as? Act.MediaA)?.m?.takeIf { it.playing }
    val lastArt = remember { arrayOf(Color.White) }
    if (playingMedia != null) lastArt[0] = playingMedia.accent
    val glowOn = s.fxGlow && !s.reduceEffects && !calibrating && playingMedia != null
    val glowAlpha = animateFloatAsState(if (glowOn) 1f else 0f, tween(500), label = "glowAlpha")
    val glowTint = animateColorAsState(if (s.glowCustomColor) Color(s.glowColor) else lastArt[0], tween(500), label = "glowTint")
    val glowClock = rememberFxClock(glowOn && s.glowPulse)
    val ambientOn = glowOn && s.glowAmbient && !s.glowCustomColor
    val ambient = if (ambientOn) remember { AmbientGlow() } else null
    val ambientBitmap = playingMedia?.art
    val ambientFallback = playingMedia?.accent
    LaunchedEffect(ambient, ambientBitmap, ambientFallback) {
        if (ambient == null || ambientFallback == null) return@LaunchedEffect
        val colors = ambientBitmap?.let { withContext(Dispatchers.Default) { ambientColors(it) } }
        val first = !ambient.ready
        ambient.retarget(colors ?: ambientColorsFromTint(ambientFallback.toArgb()))
        if (first) ambient.progress = 1f
        else animate(0f, 1f, animationSpec = tween(500, easing = FastOutSlowInEasing)) { value, _ -> ambient.progress = value }
    }

    // Universal liquid container elasticity: delicate ~1.8-2.4% fluid stretch/rebound across
    // expand/collapse, activity switches, notices, and 1 <-> 2 <-> 3 bubble splits/merges.
    val jellyX = remember { Animatable(1f) }
    val jellyY = remember { Animatable(1f) }
    val split = LocalSplitIsland.current
    val dualSplit = LocalDualSplitIsland.current
    var prevPrimaryId by remember { mutableStateOf(primary.id) }
    var prevExpanded by remember { mutableStateOf(expanded) }
    var prevSplit by remember { mutableStateOf(split) }
    var prevDualSplit by remember { mutableStateOf(dualSplit) }
    val liquidElastic = !s.notch && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT && s.expandStyle != ExpandStyle.SOFT
    LaunchedEffect(primary.id, expanded, split, dualSplit, liquidElastic) {
        val expandedChanged = expanded != prevExpanded
        val splitChanged = split != prevSplit || dualSplit != prevDualSplit
        val activityChanged = primary.id != prevPrimaryId
        val splittingOut = (split && !prevSplit) || (dualSplit && !prevDualSplit)
        prevPrimaryId = primary.id
        prevExpanded = expanded
        prevSplit = split
        prevDualSplit = dualSplit
        if (!liquidElastic || (!expandedChanged && !splitChanged && !activityChanged)) {
            if (!liquidElastic) {
                jellyX.snapTo(1f)
                jellyY.snapTo(1f)
            }
            return@LaunchedEffect
        }
        val pressMs = (68 * motionScale(s)).toInt().coerceIn(32, 115)
        val (targetX, targetY, settling) = when {
            expandedChanged -> {
                val amp = if (s.elasticity == Elasticity.NONE) 0.014f else 0.024f
                val dir = if (expanded) 1f else -1f
                Triple(1f - amp * dir, 1f + amp * dir, !expanded)
            }
            splitChanged && !expanded -> {
                val tx = if (splittingOut) 0.978f else 1.022f
                val ty = if (splittingOut) 1.020f else 0.980f
                Triple(tx, ty, !splittingOut)
            }
            else -> {
                Triple(1.019f, 0.982f, false)
            }
        }
        val rebound = iosExpandSpring<Float>(s, settle = settling)
        launch {
            jellyX.animateTo(targetX, tween(pressMs, easing = FastOutSlowInEasing))
            jellyX.animateTo(1f, rebound)
        }
        launch {
            jellyY.animateTo(targetY, tween(pressMs, easing = FastOutSlowInEasing))
            jellyY.animateTo(1f, rebound)
        }
    }
    // Оттягивание вниз пальцем и упругий отклик при касании капсулы (iOS jelly poke)
    val pull = remember { Animatable(0f) }
    val pressBounce = remember { Animatable(1f) }
    var isPressed by remember { mutableStateOf(false) }
    var pendingIdlePoke by remember { mutableStateOf(false) }

    val pressEligible = isPressed && !expanded && !s.notch && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    LaunchedEffect(expanded) {
        if (expanded) {
            isPressed = false
            pendingIdlePoke = false
            pressBounce.snapTo(1f)
        }
    }
    LaunchedEffect(pressEligible, s.expandStyle, s.elasticity, s.durationPercent, s.reduceEffects, s.notch) {
        if (expanded || s.notch || s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) {
            pendingIdlePoke = false
            pressBounce.snapTo(1f)
            return@LaunchedEffect
        }
        if (pressEligible) {
            pressBounce.animateTo(1.028f, spring(dampingRatio = 0.65f, stiffness = 420f))
            pendingIdlePoke = false
        } else if (pressBounce.value != 1f || pendingIdlePoke) {
            val doPeak = pendingIdlePoke && pressBounce.value < 1.02f
            pendingIdlePoke = false
            if (doPeak) {
                pressBounce.animateTo(1.028f, tween((45 * motionScale(s)).toInt().coerceIn(25, 70), easing = FastOutSlowInEasing))
            }
            pressBounce.animateTo(1f, pressReboundSpec(s))
        }
    }

    // Liquid Glass: при смене содержимого по стеклу пробегает блик, при наклоне телефона блики сдвигаются
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val sheen = remember { Animatable(-1f) }
    LaunchedEffect(primary.id, expanded, s.liquidGlass, s.reduceEffects) {
        sheen.snapTo(-1f)
        if (!s.liquidGlass || s.reduceEffects) return@LaunchedEffect
        sheen.snapTo(0f)
        sheen.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        sheen.snapTo(-1f)
    }

    // Короткая пилюля (режим звука) вздрагивает вбок, как остров на iPhone при переключении «Звонок/Бесшумно»
    val shake = remember { Animatable(0f) }
    val pillId = (primary as? Act.NoticeA)?.n?.takeIf { it.style == NoticeStyle.PILL && !it.unlock }?.id
    val shakeEnabled = s.fxShake && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    LaunchedEffect(pillId, shakeEnabled) {
        if (pillId != null && shakeEnabled) {
            shake.animateTo(-4.5f, tween((65 * motionScale(s)).toInt().coerceIn(35, 110), easing = FastOutSlowInEasing))
            shake.animateTo(0f, iosMicroSpring(s))
        } else shake.snapTo(0f)
    }

    val current by rememberUpdatedState(primary)
    val isExpanded by rememberUpdatedState(expanded)
    val settings by rememberUpdatedState(s)
    val tuckedNow by rememberUpdatedState(tucked)
    val hiddenActivitiesNow by rememberUpdatedState(hasHiddenActivities)
    val onTuckNow by rememberUpdatedState(onTuckChange)
    val onCycleNow by rememberUpdatedState(onCycleActivities)
    val realEgg by IslandBus.egg.collectAsState()
    val egg = realEgg && !preview
    // Native material follows the drawn contour, including spring/drag transforms.
    // Touch bounds retain their existing behavior.
    val reportedBackdrop = remember { arrayOfNulls<BackdropGeometry>(1) }
    val backdropCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val backdropDensity = LocalDensity.current
    fun reportBackdrop() {
        if (s.usesBackdropBlur && !preview && onBackdropShape != null) {
            val c = backdropCoordinates[0]?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 } ?: return
            val origin = c.localToWindow(Offset.Zero)
            val x = c.localToWindow(Offset(c.size.width.toFloat(), 0f))
            val y = c.localToWindow(Offset(0f, c.size.height.toFloat()))
            val scale = maxOf((x-origin).getDistance()/c.size.width, (y-origin).getDistance()/c.size.height)
            val geometry = BackdropGeometry(c.boundsInWindow(),
                with(backdropDensity) { corner.value.coerceAtLeast(0.dp).toPx() }*scale,
                with(backdropDensity) { (if (s.notch) s.notchTopRadius.coerceAtLeast(0).dp else corner.value.coerceAtLeast(0.dp)).toPx() }*scale,
                !calibrating && !egg && scale.isFinite(), large)
            if (reportedBackdrop[0] != geometry) {
                reportedBackdrop[0] = geometry
                onBackdropShape(geometry)
            }
        }
    }
    DisposableEffect(onBackdropSampler, s.usesBackdropBlur, s.notch, s.notchTopRadius, large, calibrating, egg, preview, backdropDensity) {
        onBackdropSampler?.invoke { reportBackdrop() }
        onDispose { onBackdropSampler?.invoke(null) }
    }
    Box(
        Modifier
            .zIndex(1f)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .graphicsLayer {
                // Пасхалка: остров подпрыгивает в такт песни; оплата прошла — на миг подрастает
                val bump = if (preview) 1f else Egg.bump() * PayFx.pop.floatValue
                val press = if (s.notch || s.reduceEffects || isExpanded) 1f else pressBounce.value
                scaleX = if (s.notch) 1f else jellyX.value * press * (1f + 0.03f * pull.value) * bump
                scaleY = if (s.notch) 1f else jellyY.value * press * (1f + 0.08f * pull.value) * bump
                translationX = shake.value.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, if (isExpanded) 0f else 0.5f)
            }
            .onGloballyPositioned { backdropCoordinates[0] = it; reportBackdrop() }
            .then(if (s.usesBackdropBlur && !preview && onBackdropShape != null) Modifier.drawWithContent {
                reportBackdrop()
                drawContent()
            } else Modifier)
            .then(if (s.fxGlow && !s.reduceEffects && !calibrating) Modifier.drawBehind {
                val opacity = glowAlpha.value
                if (opacity <= 0f) return@drawBehind
                val radiusPx = corner.value.coerceAtLeast(0.dp).toPx()
                val breath = if (s.glowPulse) glowBreath(glowClock.value) else 1f
                val balance = if (s.glowBalance) glowBalance(glowTint.value, compact = !large) else 1f
                val alpha = (opacity * breath * balance).coerceAtMost(1f)
                if (ambientOn && ambient?.ready == true) {
                    ambientIslandGlow(ambient, alpha, radiusPx, s.notch, s.glowStrength / 100f, s.glowSpread.dp, s.glowSoftness)
                } else {
                    islandGlow(glowTint.value, alpha, radiusPx, s.notch, s.glowStrength, s.glowSpread, s.glowSoftness)
                }
            } else Modifier)
            .then(
                if (calibrating) Modifier.clip(shape).background(CalibrationRed).border(2.dp, Color.White, shape)
                else Modifier.islandSurface(s, large, shape, accent,
                    tilt = { previewTilt ?: tilt.value }, sheen = { sheen.value },
                    artworkBackdrop = playerBackdrop, touchHighlight = playerHighlight, rotation = cardRotation,
                    borderOverrideColor = if (!large && primary is Act.HotspotA) IosGreen else null,
                    borderOverrideWidth = if (!large && primary is Act.HotspotA) 1.2.dp else null),
            )
            .then(
                if (egg && !calibrating) {
                    Modifier.drawWithContent {
                        drawContent()
                        eggRim(corner.value.coerceAtLeast(0.dp).toPx(), s.notch)
                    }
                } else {
                    Modifier
                },
            )
            .then(if (playerLightActive) Modifier.trackPlayerLight(playerTouch) else Modifier)
            .then(if (preview) Modifier else Modifier
            // Любое касание — раскрытый остров не свернётся сам из-под пальца
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    }
                }
            }
            .pointerInput(s.doubleTapAction != TapAction.NOTHING, s.longPressAction != TapAction.NOTHING, s.siriIdleLongPress) {
                val doubleOn = settings.doubleTapAction != TapAction.NOTHING
                val longOn = settings.longPressAction != TapAction.NOTHING || settings.siriIdleLongPress
                val onDouble: ((Offset) -> Unit)? = if (!doubleOn) null else {
                    { _: Offset ->
                        haptic()
                        perform(context, settings.doubleTapAction, current)
                    }
                }
                val onLong: ((Offset) -> Unit)? = if (!longOn) null else {
                    { _: Offset ->
                        isPressed = false
                        pendingIdlePoke = false
                        haptic()
                        if (current is Act.Idle && settings.siriIdleLongPress) {
                            IslandBus.openSiriAi()
                        } else if (settings.longPressAction != TapAction.NOTHING) {
                            perform(context, settings.longPressAction, current)
                        }
                    }
                }
                detectTapGestures(
                    onPress = {
                        haptic()
                        if (!isExpanded && !settings.reduceEffects && !settings.notch && settings.expandStyle != ExpandStyle.INSTANT) {
                            pendingIdlePoke = current is Act.Idle
                            isPressed = true
                            val released = tryAwaitRelease()
                            if (!released) pendingIdlePoke = false
                            isPressed = false
                        } else {
                            tryAwaitRelease()
                        }
                    },
                    onTap = {
                        onTap(context, current, isExpanded, settings)
                    },
                    onDoubleTap = onDouble,
                    onLongPress = onLong,
                )
            }
            .pointerInput(rotation) {
                val threshold = 36.dp.toPx()
                val side = 56.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                    },
                    onDragEnd = {
                        scope.launch {
                            pull.animateTo(
                                0f,
                                if (settings.expandStyle == ExpandStyle.INSTANT || settings.reduceEffects) snap() else pressReboundSpec(settings),
                            )
                        }
                        val vertical = abs(dy) > abs(dx)
                        val act = current
                        when {
                            !isExpanded && vertical && dy > threshold && settings.swipeExpand && !act.transient &&
                                (act !is Act.Idle || settings.idleExpand) -> {
                                haptic()
                                Controls.expand(act.expansionTarget)
                            }
                            isExpanded && collapseSwipe(dx, dy, threshold,
                                if (settings.expandStyle == ExpandStyle.SOFT) rotation else 0) -> {
                                haptic()
                                Controls.collapse()
                            }
                            // Смахнуть уведомление вверх, как баннер на iPhone. Порог полный, чтобы палец,
                            // чуть съехавший при нажатии «Ответить», не убирал плашку.
                            // Сообщение приложения при этом отменяется и в самой шторке уведомлений.
                            !isExpanded && vertical && dy < -threshold && act is Act.NoticeA -> {
                                val key = act.n.message?.key
                                if (key != null && com.akira.island.service.NotifListener.canDismiss(key)) {
                                    haptic()
                                    com.akira.island.service.NotifListener.dismiss(key)
                                } else {
                                    IslandBus.notice.value = null
                                }
                            }
                            // Подсказку оплаты тоже можно смахнуть
                            !isExpanded && vertical && dy < -threshold && act is Act.PayA -> PayMonitor.clearReady()
                            // И входящий звонок, если не хочется отвечать: звонок идёт дальше, но остров свободен
                            !isExpanded && vertical && dy < -threshold && act is Act.CallA && act.c.incoming -> {
                                haptic()
                                Controls.hideIncomingCall()
                            }
                            !isExpanded && !vertical && abs(dx) > side && act is Act.Idle && tuckedNow && hiddenActivitiesNow && dx > side -> {
                                haptic()
                                onTuckNow?.invoke(false)
                            }
                            !isExpanded && !vertical && abs(dx) > side && !act.transient && act !is Act.Idle && dx < -side -> {
                                haptic()
                                onTuckNow?.invoke(true)
                            }
                            !isExpanded && !vertical && abs(dx) > side && !act.transient && act !is Act.Idle && dx > side && settings.swipeActivities && activities.size > 1 -> {
                                haptic()
                                val cycleAction = onCycleNow
                                if (cycleAction != null) {
                                    cycleAction()
                                } else {
                                    val i = activities.indexOfFirst { it.id == act.id }.coerceAtLeast(0)
                                    val next = Math.floorMod(i - 1, activities.size)
                                    IslandBus.focus.value = activities[next].id
                                }
                            }
                            !isExpanded && !vertical && abs(dx) > side && act is Act.MediaA && settings.swipeTracks && dx > side -> {
                                haptic()
                                Controls.prev(act.m.pkg)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { pull.animateTo(0f) } },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                        if (!isExpanded && settings.swipeExpand) {
                            scope.launch { pull.snapTo((dy / (threshold * 3)).coerceIn(0f, 1f)) }
                        }
                    },
                )
            }),
    ) {
        // Keep live updates such as track position in the same scene.
        val widths = remember { HashMap<Frame, Int>() }
        frames.AnimatedContent(
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                val resizing = initialState.expanded != targetState.expanded
                val softCard = s.softExpansion && (initialState.expanded || targetState.expanded)
                val useLiquid = !s.notch && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT && !softCard && s.liquidExpand
                val change = when {
                    s.expandStyle == ExpandStyle.INSTANT || s.reduceEffects -> EnterTransition.None togetherWith ExitTransition.None
                    softCard -> softContentChange(s, resizing, targetState.expanded)
                    useLiquid -> EnterTransition.None togetherWith ExitTransition.None
                    initialState.expanded && targetState.expanded -> switchExpandedActivity(s)
                    s.notch -> fadeIn(tween((165 * motionScale(s)).toInt().coerceIn(80, 280))) togetherWith
                        fadeOut(tween((110 * motionScale(s)).toInt().coerceIn(60, 200)))
                    else -> classicChange(s)
                }
                val settling = !targetState.expanded && (initialState.expanded || targetState.activityId == Act.Idle.id)
                change.using(SizeTransform(clip = true) { _, _ ->
                    if (softCard) softExpansionSpec(s, resizing) else iosExpandSpring(s, settle = settling)
                })
            },
        ) { frame ->
            val act = sceneActivity(frame, scene, primary).withoutChargingWave(expanded)
            val reportWidth = if (frame == scene && !frame.expanded && onCompactWidth != null)
                Modifier.onSizeChanged { onCompactWidth(it.width) } else Modifier
            val softCardActive = s.softExpansion && (frames.currentState.expanded || frames.targetState.expanded)
            val useLiquid = !s.notch && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT && !softCardActive && s.liquidExpand
            val contentMotion = when {
                softCardActive -> Modifier
                s.notch || s.expandStyle == ExpandStyle.INSTANT || s.reduceEffects -> Modifier
                useLiquid -> liquidFlow(frame, frames, widths, s)
                frames.currentState.expanded && frames.targetState.expanded -> Modifier
                else -> classicFlow(s)
            }
            val fitAtCamera = if (frame.expanded && s.expandStyle == ExpandStyle.SOFT) Modifier.layout { measurable, constraints ->
                val width = if (constraints.hasBoundedWidth) {
                    val minimum = (if (rotation == 0) 240.dp else 180.dp).roundToPx()
                    softExpansionWidth(constraints.maxWidth, s.offsetXDp.dp.roundToPx(), minimum)
                        .coerceAtLeast(constraints.minWidth)
                } else constraints.maxWidth
                val card = measurable.measure(constraints.copy(maxWidth = width))
                layout(card.width, card.height) { card.place(0, 0) }
            } else Modifier
            CompositionLocalProvider(LocalIslandOuterRadius provides cornerTarget) {
                Box(reportWidth.then(contentMotion).then(fitAtCamera)) {
                    if (frame.expanded && s.expandStyle == ExpandStyle.SOFT && rotation != 0) {
                        val scroll = rememberScrollState()
                        val inset = cameraInset(s)
                        Box(Modifier.uprightSideCard(rotation).absolutePadding(
                            left = if (rotation < 0) inset else 0.dp,
                            right = if (rotation > 0) inset else 0.dp,
                        ).verticalScroll(scroll, enabled = scroll.maxValue > 0)) {
                            ExpandedContent(act, s, lyrics, battery, expandedWidth, sideCamera = true)
                        }
                    } else if (frame.expanded) ExpandedContent(act, s, lyrics, battery, expandedWidth, sideCamera = belowStatusBar)
                    else CompactContent(act, s, expandedWidth, belowStatusBar)
                }
            }
        }
    }
}

private fun softContentChange(s: IslandSettings, resizing: Boolean, opening: Boolean): ContentTransform {
    val duration = softExpansionDurationMs(s, resizing)
    val delay = if (resizing && opening) duration / 6 else 0
    val enter = fadeIn(tween(duration * 2 / 3, delayMillis = delay, easing = SoftExpansionEasing))
    val exit = fadeOut(tween(duration * 2 / 3))
    if (!resizing || !opening) return enter togetherWith exit
    return (enter + slideInVertically(tween(duration, easing = SoftExpansionEasing)) { it / 18 }) togetherWith exit
}

private fun switchExpandedActivity(s: IslandSettings): ContentTransform {
    val m = motionScale(s).coerceIn(0.45f, 2.2f)
    val inMs = (180 * m).toInt().coerceIn(70, 320)
    val outMs = (105 * m).toInt().coerceIn(45, 200)
    val enter = fadeIn(tween(inMs, easing = FastOutSlowInEasing))
    val exit = fadeOut(tween(outMs, easing = LinearEasing))
    if (s.reduceEffects || s.notch) return enter togetherWith exit
    val origin = TransformOrigin(0.5f, 0f)
    return (enter + scaleIn(iosExpandSpring(s, settle = false), initialScale = 0.94f, transformOrigin = origin)) togetherWith
        (exit + scaleOut(iosExpandSpring(s, settle = true), targetScale = 0.96f, transformOrigin = origin))
}

private fun classicChange(s: IslandSettings): ContentTransform {
    val m = motionScale(s)
    val origin = TransformOrigin(0.5f, 0.3f)
    val inSpec = tween<Float>((225 * m).toInt(), easing = ExpoOut)
    val outSpec = tween<Float>((150 * m).toInt(), easing = LinearEasing)
    val enter = if (s.reduceEffects) {
        fadeIn(tween(150))
    } else {
        fadeIn(inSpec) + scaleIn(inSpec, initialScale = 0.95f, transformOrigin = origin)
    }
    val exit = if (s.reduceEffects) {
        fadeOut(tween(90))
    } else {
        fadeOut(outSpec) + scaleOut(outSpec, targetScale = 0.97f, transformOrigin = origin)
    }
    return enter togetherWith exit
}

/** Размытие к прежнему перетеканию (Android 12+): новое проявляется из 7 dp, уходящее размывается до 5 dp. */
@Composable
private fun AnimatedVisibilityScope.classicFlow(s: IslandSettings): Modifier {
    val m = motionScale(s)
    val blurCache = remember { BlurEffectCache() }
    val blur = transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) tween((225 * m).toInt(), easing = ExpoOut)
            else tween((150 * m).toInt())
        },
        label = "blur",
    ) { state ->
        when {
            s.reduceEffects || !s.fxBlur -> 0f
            state == EnterExitState.PreEnter -> 7f
            state == EnterExitState.PostExit -> 5f
            else -> 0f
        }
    }
    return Modifier.graphicsLayer { blurLayer(blur.value, blurCache) }
}

/**
 * Unified iOS-faithful liquid morph: content scales along the exact spring overshoot curve (without
 * clamping `presence` at 1.0f), old content melts out cleanly before new content arrives, and
 * Android 12+ applies a subtle 6.dp blur-to-sharp morph anchored at top-center.
 */
@Composable
private fun AnimatedVisibilityScope.liquidFlow(key: Frame, frames: Transition<Frame>, widths: HashMap<Frame, Int>, s: IslandSettings): Modifier {
    val blurCache = remember { BlurEffectCache() }
    val target = frames.targetState
    val other = if (key == target) frames.currentState else target
    val from = remember { arrayOfNulls<Frame>(1) }
    if (other != key) from[0] = other
    val presence = transition.animateFloat(
        transitionSpec = {
            iosExpandSpring(s, settle = targetState != EnterExitState.Visible)
        },
        label = "presence",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val fade = transition.animateFloat(
        transitionSpec = {
            val m = motionScale(s).coerceIn(0.45f, 2.2f)
            if (targetState == EnterExitState.Visible) {
                tween((175 * m).toInt().coerceIn(70, 320), easing = FastOutSlowInEasing)
            } else {
                tween((105 * m).toInt().coerceIn(45, 200), easing = LinearEasing)
            }
        },
        label = "fade",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    DisposableEffect(key) { onDispose { widths.remove(key) } }
    val zoom = !s.reduceEffects
    val blurDp = if (s.reduceEffects || !s.fxBlur) 0f else 6f
    return Modifier.layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        widths[key] = content.width
        layout(content.width, content.height) {
            content.placeWithLayer(0, 0) {
                val p = presence.value
                alpha = fade.value.coerceIn(0f, 1f)
                val ow = from[0]?.let { widths[it] }
                if (zoom && ow != null && content.width > 0) {
                    val k = (ow.toFloat() / content.width).coerceIn(0.84f, 1.12f)
                    scaleX = (k + (1f - k) * p).coerceIn(0.75f, 1.16f)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0.5f, 0f)
                } else if (zoom) {
                    val sFactor = (0.94f + 0.06f * p).coerceIn(0.86f, 1.04f)
                    scaleX = sFactor
                    scaleY = sFactor
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                val rest = (1f - p).coerceAtLeast(0f)
                blurLayer(blurDp * rest * sqrt(rest), blurCache)
            }
        }
    }
}

/** Размытие слоя на [dp] — на Android 12+, где оно есть, и только когда заметно. */
private class BlurEffectCache {
    private val effects = object : LinkedHashMap<Int, BlurEffect>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurEffect>?) = size > 48
    }
    fun effect(px: Float): BlurEffect {
        val key = (px * 2f).toInt().coerceAtLeast(1)
        return effects.getOrPut(key) { BlurEffect(key / 2f, key / 2f, TileMode.Decal) }
    }
}

private fun GraphicsLayerScope.blurLayer(dp: Float, cache: BlurEffectCache) {
    // Graphics layers retain their properties: explicitly clear a previous effect on the final frame.
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dp > 0.3f) cache.effect(dp.dp.toPx()) else null
}

private fun Act.withoutChargingWave(opening: Boolean): Act =
    if (opening && this is Act.ChargingA && waveStartedAt != null) copy(waveStartedAt = null) else this

private val Act.expansionTarget: String get() = if (this is Act.ChargingA) Act.Idle.id else id

private fun onTap(context: Context, act: Act, expanded: Boolean, s: IslandSettings) {
    if (expanded) {
        if (act is Act.MediaA && s.playerGradient) return

        Controls.collapse()
        return
    }
    if (s.tapAction == TapAction.SCROLL_TOP) {
        perform(context, s.tapAction, act)
        return
    }
    when (act) {
        is Act.NoticeA -> {
            // Пока вводят ответ, нажатие по карточке не должно открывать приложение
            if (IslandBus.reply.value != null) return
            if (act.n.message != null) {
                when (s.tapAction) {
                    TapAction.OPEN_APP, TapAction.DISMISS_NOTIFICATION -> perform(context, s.tapAction, act)
                    TapAction.NOTHING -> Unit
                    else -> {
                        if (IslandBus.notice.value?.id != act.n.id) return
                        if (IslandBus.messageDetail.value) Controls.openNotice(context, act.n)
                        else IslandBus.messageDetail.value = true
                    }
                }
                return
            }
            act.n.openPkg?.let { Controls.openApp(context, it) }
            act.n.alarm?.let { openAlarm(context, it) }
            IslandBus.notice.value = null
        }
        // Пустой остров по одиночному нажатию только пружинит без раскрытия
        is Act.Idle -> Unit
        // Оплата: нажатие открывает приложение оплаты (окно Google открывать нечего)
        is Act.PayA -> if (act.pkg != PayMonitor.GMS) Controls.openApp(context, act.pkg)
        is Act.TimerA -> if (act.t.ringing) Controls.cancelTimer() else perform(context, s.tapAction, act)
        is Act.CallA -> if (act.c.incoming) {
            Controls.openCall(context, act.c)
        } else {
            perform(context, s.tapAction, act)
        }
        else -> perform(context, s.tapAction, act)
    }
}

private fun perform(context: Context, action: TapAction, act: Act) {
    if (action == TapAction.SCROLL_TOP) {
        Controls.scrollToTop()
        return
    }
    if (action == TapAction.SIRI_AI) {
        IslandBus.openSiriAi()
        return
    }
    if (act is Act.NoticeA && act.n.message != null) {
        if (IslandBus.locked.value) return
        val message = act.n.message
        when (action) {
            TapAction.OPEN_APP -> Controls.openNotice(context, act.n)
            TapAction.DISMISS_NOTIFICATION -> {
                if (!com.akira.island.service.NotifListener.dismiss(message.key)) android.widget.Toast.makeText(context,
                    tr("Не удалось удалить уведомление", "Couldn't dismiss notification"), android.widget.Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
        return
    }
    if (act.transient) return
    val hasMedia = IslandBus.media.value != null
    when (action) {
        TapAction.EXPAND -> Controls.expand(act.expansionTarget)
        TapAction.OPEN_APP -> act.pkg?.let { Controls.openApp(context, it) } ?: Controls.expand(act.expansionTarget)
        TapAction.PLAY_PAUSE -> if (hasMedia) Controls.playPause() else Controls.expand(act.expansionTarget)
        TapAction.NEXT_TRACK -> if (hasMedia) Controls.next() else Controls.expand(act.expansionTarget)
        TapAction.SCREENSHOT -> Controls.screenshot()
        TapAction.SCROLL_TOP -> Unit // Handled above, including the idle island and transient cards.
        TapAction.SIRI_AI -> Unit // Handled above, including the idle island and transient cards.
        TapAction.NOTHING -> Unit
        TapAction.DISMISS_NOTIFICATION -> Unit
    }
}

/** Вторая активность — круглый пузырь справа от острова. */
private fun Act.surfaceAccent(): Color? = when (this) {
    is Act.MediaA -> m.accent
    is Act.NoticeA -> n.message?.accent ?: n.tint
    is Act.ChargingA, is Act.CallA, is Act.HotspotA -> IosGreen
    is Act.TimerA, is Act.StopwatchA, is Act.ChronoA -> Tints.Orange
    is Act.TorchA -> Color.White
    is Act.ProgressA -> Tints.Blue
    is Act.LiveA -> liveTint(l.kind)
    else -> null
}

private fun glowBreath(timeMs: Long): Float =
    0.85f + 0.15f * kotlin.math.sin(2 * Math.PI * (timeMs % 3_200L) / 3_200.0).toFloat()

@Composable
private fun BubbleContent(
    act: Act,
    s: IslandSettings,
    h: Dp,
    width: Dp = h,
    left: Boolean = s.bubbleSide == BubbleSide.LEFT,
    clickable: Boolean = true,
    onSwapToPrimary: (() -> Unit)? = null,
    iconAlpha: () -> Float = { 1f },
    iconScale: () -> Float = { 1f },
) {
    val haptic = rememberHaptic()
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val now = rememberNow(500, active = act is Act.TimerA && !act.t.paused && !act.t.ringing)
    val currentAct by rememberUpdatedState(act)
    val isLeft by rememberUpdatedState(left)
    val swapCallback by rememberUpdatedState(onSwapToPrimary)
    val bubbleShape = if (width > h) RoundedCornerShape(50) else CircleShape
    val interactive = !LocalIslandPreview.current && clickable
    val downGestures = s.bubbleGestures
    val wave = (act as? Act.ChargingA)?.waveStartedAt?.let { chargingWave(s, it) } ?: Modifier
    Box(
        Modifier
            .size(width, h)
            .islandSurface(s, false, bubbleShape, act.surfaceAccent(), tilt = { previewTilt ?: tilt.value })
            .then(wave)
            .then(if (interactive) Modifier.pointerInput(Unit) {
                val down = 36.dp.toPx()
                val inward = 18.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDragEnd = {
                        val target = currentAct
                        val towardCenter = if (isLeft) dx else -dx
                        when {
                            abs(dx) >= abs(dy) && towardCenter > inward &&
                                !target.transient && target !is Act.AlarmA && target.expansionTarget == target.id -> {
                                haptic()
                                val swap = swapCallback
                                if (swap != null) {
                                    swap()
                                } else {
                                    IslandBus.pinnedActivity.value = target.id
                                    if (!IslandBus.expanded.value) IslandBus.focus.value = null
                                }
                            }
                            downGestures && dy > down && dy > abs(dx) -> {
                                haptic()
                                Controls.expand(target.expansionTarget)
                            }
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dx += amount.x
                    dy += amount.y
                }
            } else Modifier)
            .clickable(enabled = clickable) {
                haptic()
                Controls.expand(act.expansionTarget)
            },
        contentAlignment = Alignment.Center,
    ) {
        val inner: Dp = h * 0.62f
        val instantBubble = s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
        Box(
            Modifier.graphicsLayer {
                alpha = iconAlpha()
                val sc = iconScale()
                scaleX = sc
                scaleY = sc
            },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = act,
                contentKey = { it.id },
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    if (instantBubble) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val m = motionScale(s).coerceIn(0.45f, 2.2f)
                        val enter = fadeIn(tween((165 * m).toInt().coerceIn(65, 290), easing = FastOutSlowInEasing)) +
                            scaleIn(iosExpandSpring(s, settle = false), initialScale = 0.72f)
                        val exit = fadeOut(tween((95 * m).toInt().coerceIn(40, 180), easing = LinearEasing)) +
                            scaleOut(iosExpandSpring(s, settle = true), targetScale = 0.76f)
                        enter togetherWith exit
                    }
                },
                label = "bubbleGlyph",
            ) { shown ->
                when (shown) {
                    is Act.MediaA -> {
                        if (shown.m.loading) PlayerIndicator(shown.m, s, Modifier.size(inner))
                        else Art(shown.m.art, h * 0.72f, h / 2)
                    }
                    is Act.TimerA -> {
                        val left = shown.t.left(now)
                        val hasTotal = shown.t.totalMs > 0L
                        val progress = if (hasTotal) (left.toFloat() / shown.t.totalMs).coerceIn(0f, 1f) else 1f
                        val tint = timerTintColor(left, ringing = shown.t.ringing)
                        IosTimerRingIcon(
                            progress = if (shown.t.ringing) 1f else progress,
                            color = tint,
                            paused = shown.t.paused,
                            ringing = shown.t.ringing,
                            sweepHand = hasTotal,
                            contentDescription = when {
                                shown.t.ringing -> tr("Время вышло", "Time's up")
                                shown.t.paused -> tr("Пауза", "Paused")
                                else -> tr("Таймер", "Timer")
                            },
                            modifier = Modifier.size(inner).testTag("bubble_timer_icon"),
                        )
                    }
                    is Act.StopwatchA -> Icon(shown.w.statusIcon, if (shown.w.running) tr("Секундомер", "Stopwatch") else tr("Пауза", "Paused"),
                        tint = Tints.Orange, modifier = Modifier.size(inner * 0.8f))
                    is Act.AlarmA -> Icon(Ios.alarm, tr("Будильник", "Alarm"), tint = AlarmTint, modifier = Modifier.size(inner * 0.8f))
                    is Act.TorchA -> Icon(Ios.flashlight, tr("Фонарик", "Flashlight"), tint = Color.White, modifier = Modifier.size(inner * 0.75f))
                    is Act.ChronoA -> {
                        val kind = shown.c.recordingKind
                        val wallNow = if (kind == null && shown.c.countDown) rememberWallNow(1_000, active = shown.c.pausedMs == null) else 0L
                        val tint = when {
                            kind != null -> Tints.Red
                            shown.c.countDown -> timerTintColor(shown.c.elapsed(wallNow))
                            else -> Tints.Orange
                        }
                        when {
                            kind == null && shown.c.countDown && (shown.c.icon == null || shown.c.pausedMs != null) -> IosTimerRingIcon(
                                progress = 1f,
                                color = tint,
                                paused = shown.c.pausedMs != null,
                                sweepHand = false,
                                contentDescription = if (shown.c.pausedMs != null) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                                modifier = Modifier.size(inner),
                            )
                            shown.c.pausedMs != null -> Icon(Ios.pause, tr("Пауза", "Paused"), tint = tint, modifier = Modifier.size(inner))
                            kind != null -> Icon(kind.icon, kind.title, tint = tint, modifier = Modifier.size(inner))
                            else -> AppIcon(shown.c.icon, inner, Ios.timer, tint)
                        }
                    }
                    is Act.ProgressA -> {
                        Box(contentAlignment = Alignment.Center) {
                            ProgressRing(shown.p.fraction.takeUnless { shown.p.indeterminate }, Tints.Blue,
                                Modifier.size(inner), stroke = 2.5.dp, animate = !s.reduceEffects)
                            Icon(shown.p.transferIcon, null, tint = Tints.Blue, modifier = Modifier.size(inner * 0.5f))
                        }
                    }
                    is Act.CallA -> Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
                    is Act.LiveA -> LiveGlyph(shown.l, inner, liveTint(shown.l.kind))
                    is Act.ChargingA -> Icon(Ios.flash, tr("Зарядка", "Charging"), tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
                    is Act.HotspotA -> Icon(Ios.hotspot, tr("Точка доступа", "Hotspot"), tint = IosGreen, modifier = Modifier.size(inner))
                    is Act.InboxA -> AppIcon(shown.items.last().appIcon, inner, Ios.chatbubble, Tints.Blue)
                    else -> Unit
                }
            }
        }
    }
}

/**
 * Свечение вокруг острова: десять колец, всё прозрачнее наружу, — мягкий ореол без размытия, в запасе окна.
 * У «Как вырез» верх прямой, как у самого острова.
 */
fun DrawScope.islandGlow(color: Color, alpha: Float, corner: Float, notch: Boolean = false,
    strength: Int = 50, spreadDp: Int = 10, softness: Int = 50,
) {
    if (strength <= 0 || spreadDp <= 0) return
    val spread = spreadDp.dp.toPx()
    for (i in 1..10) {
        val d = spread * i / 10f
        val falloff = if (softness == 50) 1f else (1f - (i - 1) / 10f).pow((50 - softness) / 50f)
        val opacity = (0.06f * alpha * strength / 50f * falloff).coerceAtMost(0.35f)
        drawIslandRect(color, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), corner + d, notch, alpha = opacity)
    }
}

/** Контур формы острова со скруглением [corner] в [topLeft] — для свечения, волн и кромки вокруг него. */
private fun DrawScope.islandOutline(topLeft: Offset, size: Size, corner: Float, notch: Boolean, draw: DrawScope.(Outline) -> Unit) {
    val outline = islandShape(corner.coerceAtLeast(0f).toDp(), notch).createOutline(size, layoutDirection, this)
    translate(topLeft.x, topLeft.y) { draw(outline) }
}

/** Прямоугольник той же формы, что остров: у «Как вырез» верхние углы прямые. */
fun DrawScope.drawIslandRect(
    color: Color,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, color, alpha, style) }

fun DrawScope.drawIslandRect(
    brush: Brush,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, brush, alpha, style) }

/** Форма острова: капсула со скруглениями или, у «Как вырез», прямой верх у края экрана. */
fun islandShape(corner: Dp, s: IslandSettings): RoundedCornerShape =
    if (s.notch) RoundedCornerShape(s.notchTopRadius.dp, s.notchTopRadius.dp, corner, corner) else RoundedCornerShape(corner)

fun islandShape(corner: Dp, notch: Boolean): RoundedCornerShape =
    if (notch) RoundedCornerShape(0.dp, 0.dp, corner, corner) else RoundedCornerShape(corner)

/** Форма острова со скруглением из анимации: рамка и стекло читают его при рисовании и обновляются без пересборки. */
internal class AnimatedIslandShape(private val corner: State<Dp>, private val notch: Boolean, private val topRadius: Int) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bottom = corner.value.coerceAtLeast(0.dp)
        val top = if (notch) topRadius.coerceAtLeast(0).dp else bottom
        return RoundedCornerShape(top, top, bottom, bottom).createOutline(size, layoutDirection, density)
    }
}

/** Заливка острова: цвет из «Цвета капсулы» с непрозрачностью из «Оформления». */
fun islandFill(s: IslandSettings): Color = Color(s.color).let { it.copy(alpha = it.alpha * s.islandOpacity.coerceIn(10, 100) / 100f) }

/**
 * Ширина раскрытого острова и широких плашек: почти во всю ширину экрана, уже — по «Ширине раскрытого острова»,
 * но не уже капсулы и не шире экрана.
 */
fun expandedWidth(screen: Dp, s: IslandSettings): Dp {
    val full = (screen - 22.dp).coerceAtMost(420.dp)
    return (full * (s.expandedWidthPercent.coerceIn(60, 100) / 100f)).coerceAtLeast((s.widthDp.dp + 60.dp).coerceAtMost(full))
}

/** Unified island morph spec delegating to [islandSpec] so all styles, elasticity, and speed sliders stay in sync. */
internal fun <T> iosExpandSpring(s: IslandSettings, settle: Boolean = false): FiniteAnimationSpec<T> =
    islandSpec(s, settle)

/** Micro-interaction spec derived from the user's selected [ExpandStyle] and speed. */
internal fun <T> iosMicroSpring(s: IslandSettings): FiniteAnimationSpec<T> {
    if (s.expandStyle == ExpandStyle.INSTANT || s.reduceEffects) return snap()
    if (s.expandStyle == ExpandStyle.SOFT) return softExpansionSpec(s, resizing = false)
    val scale = motionScale(s).coerceIn(0.45f, 2.2f)
    val invScaleSq = 1f / (scale * scale)
    return spring(dampingRatio = 0.84f, stiffness = (420f * invScaleSq).coerceIn(110f, 1800f))
}

private fun pressReboundSpec(s: IslandSettings): FiniteAnimationSpec<Float> {
    if (s.expandStyle == ExpandStyle.INSTANT || s.reduceEffects) return snap()
    if (s.expandStyle == ExpandStyle.SOFT) return softExpansionSpec(s, resizing = false)
    val scale = motionScale(s).coerceIn(0.45f, 2.2f)
    val invScaleSq = 1f / (scale * scale)
    return spring(dampingRatio = 0.72f, stiffness = (340f * invScaleSq).coerceIn(100f, 1400f))
}

private fun splitLiquidSpec(s: IslandSettings, settle: Boolean = false): FiniteAnimationSpec<Float> =
    iosExpandSpring(s, settle = settle)

/** Uses Apple HIG 36.67.dp compact height at default settings while preserving explicit user calibration. */
internal fun iosCompactCapsuleHeight(act: Act, s: IslandSettings): Dp =
    if (s.fineHeight == null && s.height == 31 && s.activeExtra == 6) IosCompactHeight
    else compactCapsuleHeight(act, s)


private val LocalActivities = staticCompositionLocalOf<List<Act>> { emptyList() }

/** Stable aggregate: notification update times must not switch between downloads every second. */
internal fun groupedProgress(items: List<com.akira.island.core.ProgressInfo>): com.akira.island.core.ProgressInfo? {
    if (items.isEmpty()) return null
    val first = items.minWithOrNull(compareBy<com.akira.island.core.ProgressInfo> { it.postTime }.thenBy { it.key })!!
    if (items.size == 1) return first
    val unknown = items.any { it.indeterminate || it.max <= 0 }
    return first.copy(key = "downloads", title = trf("Загрузок: {0}", "Downloads: {0}", items.size),
        progress = (items.sumOf { it.fraction.toDouble() } / items.size * 1000).toInt(), max = 1000,
        indeterminate = unknown, transferDetails = null)
}
