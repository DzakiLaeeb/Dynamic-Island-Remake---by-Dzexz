@file:OptIn(ExperimentalFoundationApi::class)

package com.akira.island.island

import androidx.compose.ui.layout.onSizeChanged
import com.akira.island.data.VinylStyle
import com.akira.island.data.PlayerStyle
import androidx.compose.ui.platform.testTag

import android.content.Context
import android.media.AudioManager
import android.text.format.DateFormat
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import com.akira.island.service.SPOTIFY_PACKAGE
import com.akira.island.service.NotifListener
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Job
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.BatteryInfo
import com.akira.island.core.CallInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.RecordingKind
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.LiveInfo
import com.akira.island.core.Lyrics
import com.akira.island.core.LyricsStatus
import com.akira.island.core.MediaInfo
import com.akira.island.core.PlayerAction
import com.akira.island.core.ProgressInfo
import com.akira.island.core.StopwatchState
import com.akira.island.core.Tints
import com.akira.island.core.TimerState
import com.akira.island.core.TorchState
import com.akira.island.core.formatDuration
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.core.InboxItem
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.service.Inbox
import com.akira.island.data.QuickAction
import com.akira.island.data.SettingsRepo
import com.akira.island.service.ClockApps
import com.akira.island.service.ClockControl
import com.akira.island.service.ClockScreenReader
import java.text.SimpleDateFormat
import java.util.Date

private val Dim = Color.White.copy(alpha = 0.55f)

@Composable
fun ExpandedContent(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean = false) {
    IslandTextTheme(s) { ExpandedContentBody(act, s, lyrics, battery, width, sideCamera) }
}

@Composable
private fun ExpandedContentBody(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean) {
    // Фонарик, как в iOS 18, — не широкая плашка, а высокая карточка с лучом
    if (act is Act.TorchA) {
        TorchCard(act.t, s)
        return
    }
    if (act is Act.ChronoA && act.c.recordingKind == RecordingKind.SCREEN) {
        Box(Modifier.width(width), contentAlignment = Alignment.Center) {
            Scaled(s.contentScale) { ChronoExpanded(act.c, s) }
        }
        return
    }
    val horizontalPill = (act is Act.ChronoA && act.c.isRecording) ||
        (act is Act.TimerA && (width >= 260.dp || act.t.ringing)) ||
        act is Act.StopwatchA ||
        act is Act.CallA ||
        act is Act.HotspotA
    if (horizontalPill) {
        Box(
            Modifier
                .width(width)
                .height(IosHorizontalCardHeight)
                .padding(horizontal = if (width < 260.dp) 14.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Scaled(s.contentScale) {
                when (act) {
                    is Act.TimerA -> TimerExpanded(act.t, s)
                    is Act.StopwatchA -> StopwatchExpanded(act.w)
                    is Act.ChronoA -> ChronoExpanded(act.c, s)
                    is Act.CallA -> CallExpanded(act.c)
                    is Act.HotspotA -> HotspotDetails(act.status)
                    else -> Unit
                }
            }
        }
        return
    }
    val idleLike = act !is Act.HotspotA && act !is Act.MediaA && act !is Act.TimerA &&
        act !is Act.StopwatchA && act !is Act.TorchA && act !is Act.ChronoA &&
        act !is Act.ProgressA && act !is Act.LiveA && act !is Act.CallA &&
        act !is Act.AlarmA && act !is Act.InboxA
    // Сверху — полоса камеры: содержимое начинается ниже выреза, чтобы он ничего не закрывал.
    // Для пустого острова (Y1) верхняя строка часов/даты/батареи выравнивается по бокам камеры.
    val hPad = when {
        idleLike -> 18.dp
        act is Act.MediaA -> 20.dp
        else -> 22.dp
    }
    val topPad = when {
        idleLike -> 0.dp
        sideCamera -> 16.dp
        else -> cameraInset(s)
    }
    val bottomPad = when {
        idleLike -> 16.dp
        else -> 20.dp
    }
    Box(Modifier.width(width).heightIn(max = s.expandedMaxHeight.dp)
        .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad)) {
        Scaled(s.contentScale) {
            when (act) {
                is Act.HotspotA -> HotspotDetails(act.status)
                is Act.MediaA -> MediaExpanded(act.m, s, lyrics, battery)
                is Act.TimerA -> TimerExpanded(act.t, s)
                is Act.StopwatchA -> StopwatchExpanded(act.w)
                is Act.TorchA -> Unit
                is Act.ChronoA -> ChronoExpanded(act.c, s)
                is Act.ProgressA -> ProgressExpanded(act.p, s)
                is Act.LiveA -> LiveExpanded(act.l)
                is Act.CallA -> CallExpanded(act.c)
                is Act.AlarmA -> AlarmExpanded(act.a, s)
                is Act.InboxA -> InboxExpanded(act.items)
                // Зарядка раскрывается как пустой остров: часы, заряд и кнопки — зарядка не закрывает их собой
                else -> IdleExpanded(s, battery, sideCamera = sideCamera)
            }
        }
    }
}

/**
 * «История уведомлений» раскрытой: последние уведомления, новое сверху. Нажатие открывает уведомление,
 * «Очистить» убирает все. На заблокированном телефоне — как в шторке: скрытые без имени и текста.
 */
@Composable
private fun InboxExpanded(items: List<InboxItem>) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    val now = rememberWallNow(30_000)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Уведомления", "Notifications"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island,
                modifier = Modifier.weight(1f))
            PillButton(Ios.close, tr("Очистить историю", "Clear history")) {
                Inbox.clear()
                Controls.collapse()
            }
        }
        Spacer(Modifier.height(8.dp))
        items.asReversed().take(INBOX_SHOWN).forEach { item ->
            val hidden = locked && item.sensitive
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !locked) {
                        if (Controls.openNotificationTarget(context, item.intent, item.pkg)) {
                            Inbox.remove(item.key)
                            Controls.collapse()
                        }
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val face = if (hidden) item.appIcon else item.avatar ?: item.appIcon
                if (face != null) {
                    Image(face, null, Modifier.size(36.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                        Icon(Ios.chatbubble, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (hidden) item.appName else item.title, color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold.island, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        Text(ago(now - item.time), color = Dim, fontSize = 12.sp, maxLines = 1)
                    }
                    val text = if (hidden) tr("Содержимое скрыто", "Content hidden") else item.text
                    if (text.isNotEmpty()) {
                        Text(text, color = Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!locked && NotifListener.canDismiss(item.key)) {
                    RoundButton(Ios.close, size = 32.dp, iconScale = 0.45f) { NotifListener.dismiss(item.key) }
                }
            }
        }
        if (items.size > INBOX_SHOWN) {
            Text(trf("И ещё {0}", "And {0} more", items.size - INBOX_SHOWN), color = Dim, fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Сколько уведомлений истории видно в раскрытом острове: больше в окно не помещается. */
private const val INBOX_SHOWN = 5

/** «сейчас», «5 мин», «2 ч». */
private fun ago(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> tr("сейчас", "now")
        min < 60 -> trf("{0} мин", "{0} min", min)
        else -> trf("{0} ч", "{0} h", min / 60)
    }
}

/** Authentic iOS Now Playing expanded Dynamic Island layout. */
@Composable
private fun MediaExpanded(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo) {
    val context = LocalContext.current
    val secondaryText = if (s.playerGradient) Color.White.copy(alpha = 0.80f) else Tints.Gray
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 260.dp
            Column {
                if (narrow && s.showPlayerBattery && battery.level in 0..100) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.End) {
                        PlayerBattery(battery, percentOnly = false)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerArt(m, s, Modifier.size(if (narrow) 44.dp else 56.dp)
                        .clickable(onClickLabel = tr("Открыть плеер", "Open player")) { Controls.openApp(context, m.pkg) })
                    Spacer(Modifier.width(if (narrow) 8.dp else 12.dp))
                    Column(Modifier.weight(1f)) {
                        val titleFit = rememberMarqueeOverflow(m.title)
                        Text(m.title, color = Color.White, fontSize = 15.sp,
                            style = IslandType.titleStyle(15.sp, FontWeight.SemiBold), maxLines = 1,
                            onTextLayout = titleFit.onTextLayout, modifier = Modifier.marqueeFade(titleFit).basicMarquee(iterations = Int.MAX_VALUE))
                        if (m.artist.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(m.artist, color = secondaryText, fontSize = 14.sp,
                                style = IslandType.subtitleStyle(14.sp, FontWeight.Normal),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(if (narrow) 6.dp else 10.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!narrow && s.showPlayerBattery && battery.level in 0..100) {
                            PlayerBattery(battery, percentOnly = false)
                        }
                        PlayerIndicator(m, s, Modifier.size(if (narrow) 20.dp else 28.dp, 20.dp))
                    }
                }
            }
        }

        MediaTimeline(m, s, lyrics, secondaryText)
        Spacer(Modifier.height(6.dp))
        MediaControls(m, s.playerGradient)
    }
}

/** Only the lyric/timeline subtree ticks; artwork, title and playback controls stay outside it. */
@Composable
private fun MediaTimeline(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, secondaryText: Color) {
    val clock = rememberNowState(if (s.reduceEffects) 1_000 else 100, active = m.playing)
    MediaLyrics(m, s, lyrics, clock)
    if (m.durationMs > 0) MediaSeek(m, clock, secondaryText, s)
}

@Composable
private fun MediaLyrics(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, clock: State<Long>) {
    val lines = lyrics?.takeIf { it.key == m.key && s.lyricsEnabled && it.lines.isNotEmpty() }
    val status by IslandBus.lyricsStatus.collectAsState()
    if (lines != null) {
        Spacer(Modifier.height(14.dp))
        KaraokeLine(lines, m.positionAt(clock.value), s, m.playing, m.durationMs)
    } else if (s.lyricsEnabled && status?.first == m.key) {
        Spacer(Modifier.height(12.dp))
        Text(if (status?.second == LyricsStatus.LOADING) tr("Ищу текст песни…", "Looking for lyrics…") else tr("Текст песни не найден", "No lyrics found"),
            color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp)
    }
}

@Composable
private fun MediaSeek(m: MediaInfo, clock: State<Long>, secondaryText: Color, s: IslandSettings) {
    val waves = s.playerStyle == PlayerStyle.WAVES
    val waveTime = rememberFxClock(waves && m.playing && !s.reduceEffects)
    val pos = m.positionAt(rememberNow(1_000, active = m.playing))
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(formatDuration(pos), color = secondaryText, fontSize = 11.sp,
            style = IslandType.tabularStyle(11.sp, FontWeight.Normal),
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 32.dp))
        SeekBar(
            fraction = { m.positionAt(clock.value).toFloat() / m.durationMs },
            accessibleFraction = (pos.toFloat() / m.durationMs).coerceIn(0f, 1f),
            color = if (waves) androidx.compose.ui.graphics.lerp(m.accent, Color.White, 0.4f) else Color.White,
            enabled = m.canSeek,
            waveTime = if (waves) waveTime else null,
            onSeek = { f -> Controls.seekTo((f * m.durationMs).toLong(), m.pkg) },
            modifier = Modifier.weight(1f),
        )
        Text(
            "-" + formatDuration(m.durationMs - pos),
            color = secondaryText, fontSize = 11.sp,
            style = IslandType.tabularStyle(11.sp, FontWeight.Normal), textAlign = TextAlign.End,
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 36.dp),
        )
    }
}

/**
 * SF-style iOS Now Playing transport & output row: backward.fill, play.fill/pause.fill, forward.fill, plus airplayaudio.
 */
@Composable
private fun MediaControls(media: MediaInfo, gradient: Boolean) {
    val context = LocalContext.current
    val pause = media.playing || media.loading
    val controlDim = if (gradient) Color.White.copy(alpha = 0.78f) else Dim
    val spotify = media.pkg == SPOTIFY_PACKAGE
    val spotifyLocked = spotify && IslandBus.locked.collectAsState().value
    val ratings: @Composable () -> Unit = {
        media.like?.takeUnless { spotifyLocked }?.let { a ->
            RoundButton(if (a.on) Ios.heartFill else Ios.heart, size = 30.dp, bg = Color.Transparent,
                fg = if (a.on) IosRed else controlDim, iconScale = 0.62f,
                label = if (a.on) tr("Убрать отметку «Нравится»", "Unlike") else tr("Нравится", "Like")) {
                Controls.playerAction(context, a, media)
            }
        }
        if (spotify && !spotifyLocked && media.like == null) {
            RoundButton(Ios.heart, size = 30.dp, bg = Color.Transparent, fg = controlDim,
                iconScale = 0.62f, label = tr("Открыть Spotify, чтобы сохранить трек", "Open Spotify to save the track")) {
                Controls.openSpotifyForSaving(context, media)
            }
        }
        media.dislike?.let { a ->
            RoundButton(Ios.heartSlash, size = 30.dp, bg = Color.Transparent, fg = controlDim, iconScale = 0.60f, label = tr("Не нравится", "Dislike")) {
                Controls.playerAction(context, a, media)
            }
        }
    }
    val output: @Composable () -> Unit = {
        RoundButton(Ios.airplay, size = 36.dp, bg = Color.Transparent, fg = controlDim,
            iconScale = 0.60f, label = tr("Вывод звука", "Audio output")) { Controls.openOutput(context) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 260.dp
        val transport: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(if (narrow) 10.dp else 22.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Ios.back, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.64f, label = tr("Предыдущий трек", "Previous track")) { Controls.prev(media.pkg) }
                RoundButton(if (pause) Ios.pause else Ios.play, size = if (narrow) 44.dp else 50.dp,
                    bg = Color.Transparent, iconScale = 0.64f,
                    label = if (pause) tr("Приостановить", "Pause") else tr("Воспроизвести", "Play")) { Controls.playPause(media.pkg) }
                RoundButton(Ios.forward, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.64f, label = tr("Следующий трек", "Next track")) { Controls.next(media.pkg) }
            }
        }
        if (narrow) Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { transport() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ratings(); Spacer(Modifier.weight(1f)); output()
            }
        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { ratings() }
            transport()
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { output() }
        }
    }
}

/** Идущий разговор в стиле iOS Dynamic Island: аватар, подпись, имя, зелёное время и круглые кнопки. */
@Composable
private fun CallExpanded(c: CallInfo) {
    val context = LocalContext.current
    val now = rememberWallNow(500)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 260.dp
        val avatarSize = if (narrow) 40.dp else 48.dp
        val btnSize = if (narrow) 40.dp else 46.dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFDBA74), Color(0xFFF472B6)))),
                contentAlignment = Alignment.Center,
            ) {
                if (c.avatar != null) {
                    Image(c.avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(
                        c.name.take(1).uppercase(),
                        color = Color.White,
                        fontSize = if (narrow) 17.sp else 20.sp,
                        fontWeight = FontWeight.SemiBold.island,
                    )
                }
            }
            Spacer(Modifier.width(if (narrow) 9.dp else 12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clickable { Controls.openCall(context, c) },
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    tr("мобильный", "mobile"),
                    color = IslandSecondaryInk,
                    fontSize = 11.5.sp,
                    style = IslandType.subtitleStyle(11.5.sp, FontWeight.Medium),
                    maxLines = 1,
                )
                Text(
                    c.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    style = IslandType.titleStyle(16.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatDuration(now - c.base),
                    color = IosGreen,
                    fontSize = 14.sp,
                    style = IslandType.tabularStyle(14.sp, FontWeight.Medium),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundButton(
                    icon = Ios.speakerWave,
                    size = btnSize,
                    bg = IosDarkGrayControl,
                    fg = Color.White,
                    iconScale = 0.46f,
                    label = tr("Вывод звука", "Audio output"),
                ) {
                    Controls.openOutput(context)
                }
                RoundButton(
                    icon = Ios.call,
                    size = btnSize,
                    bg = IosRed,
                    fg = Color.White,
                    iconScale = 0.48f,
                    iconRotation = 135f,
                    label = tr("Завершить вызов", "End call"),
                ) {
                    Controls.endCall(context, c)
                }
            }
        }
    }
}

/**
 * Мягкая непрерывная подсветка внутри строки и плавная смена по настоящим LRC-меткам.
 */
@Composable
private fun KaraokeLine(lyrics: Lyrics, pos: Long, s: IslandSettings, playing: Boolean, durationMs: Long) {
    if (!lyrics.synced) {
        Text(tr("Текст без синхронизации", "Unsynced lyrics"), color = Dim, fontSize = 11.sp)
        Text(lyrics.lines.joinToString("\n") { it.text }, color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp, lineHeight = 19.sp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()))
        return
    }
    val index = lyrics.indexAt(pos)
    val text = lyrics.lines.getOrNull(index)?.text?.ifBlank { null } ?: "• • •"
    AnimatedContent(
        // Snapshot the outgoing text too: a new track can have the same line index.
        targetState = Triple(lyrics.key, index, text),
        transitionSpec = {
            val duration = if (s.reduceEffects) 0 else 260
            val transition = if (s.reduceEffects) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (slideInVertically(tween(duration)) { it / 4 } + fadeIn(tween(duration))) togetherWith
                    (slideOutVertically(tween(duration)) { -it / 4 } + fadeOut(tween(180)))
            }
            transition.using(SizeTransform { _, _ -> tween(duration) })
        },
        label = "lyrics",
    ) { line ->
        val interval = remember(line) {
            val start = lyrics.lines.getOrNull(line.second)?.timeMs ?: 0L
            val end = if (line.second < 0) start else lyrics.lines.getOrNull(line.second + 1)?.timeMs ?: durationMs
            start to end
        }
        SmoothKaraokeText(line.third, pos, interval.first, interval.second, playing,
            current = line.first == lyrics.key && line.second == index, settings = s)
    }
}

@Composable
private fun SeekBar(
    fraction: () -> Float,
    accessibleFraction: Float,
    color: Color,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    waveTime: State<Long>? = null,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val dragging by remember { derivedStateOf { drag != null } }
    val thick by animateDpAsState(if (dragging) 9.dp else 5.dp, label = "thick")
    Box(
        modifier
            .fillMaxWidth()
            .height(22.dp)
            .semantics {
                contentDescription = tr("Позиция воспроизведения", "Playback position")
                progressBarRangeInfo = ProgressBarRangeInfo(accessibleFraction, 0f..1f)
                if (enabled) setProgress { value ->
                    seek(value.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let(seek)
                        drag = null
                    },
                    onDragCancel = { drag = null },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { o -> seek((o.x / size.width).coerceIn(0f, 1f)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(if (waveTime != null) 16.dp else thick).drawBehind {
            val shown = (drag ?: fraction()).coerceIn(0f, 1f)
            if (waveTime != null) {
                drawPlayerWave(shown, if (enabled) color else color.copy(alpha = 0.55f), dragging, waveTime.value)
                return@drawBehind
            }
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.22f), cornerRadius = radius)
            if (shown > 0f) drawRoundRect(if (enabled) color else color.copy(alpha = 0.6f),
                size = Size(size.width * shown, size.height), cornerRadius = radius)
        })
    }
}

/** Single-row 84dp iOS Timer pill: 50dp translucent amber Pause & dark gray X on left; "Timer" baseline-aligned beside 40sp Light amber digits on right. */
@Composable
private fun TimerExpanded(t: TimerState, s: IslandSettings) {
    val now = rememberNow(1_000, active = t.pausedLeft == null && !t.ringing)
    if (t.ringing) {
        val wobble = rememberInfiniteTransition(label = "bell")
        val angle = if (s.reduceEffects || !s.fxShake) null
        else wobble.animateFloat(-16f, 16f, infiniteRepeatable(tween(110), RepeatMode.Reverse), label = "a")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(CircleShape).background(IosAmber.copy(alpha = 0.26f)), contentAlignment = Alignment.Center) {
                Icon(Ios.bell, null, tint = IosAmber,
                    modifier = Modifier.size(25.dp).graphicsLayer { rotationZ = angle?.value ?: 0f })
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Таймер", "Timer"), color = IosAmber, fontSize = 13.sp, style = IslandType.subtitleStyle(13.sp))
                Text(tr("Время вышло", "Time's up"), color = Color.White, fontSize = 18.sp,
                    style = IslandType.titleStyle(18.sp, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            PillButton(Ios.stop, tr("Стоп", "Stop"), bg = IosAmber, fg = Color.Black) { Controls.cancelTimer() }
        }
        return
    }
    val left = t.left(now)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 260.dp
        val buttons: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(if (t.paused) Ios.play else Ios.pause, size = if (narrow) 40.dp else 50.dp,
                    bg = IosAmber.copy(alpha = 0.26f), fg = IosAmber, iconScale = 0.44f,
                    label = if (t.paused) tr("Продолжить", "Resume") else tr("Пауза", "Pause")) {
                    if (t.paused) Controls.resumeTimer() else Controls.pauseTimer()
                }
                Spacer(Modifier.width(if (narrow) 8.dp else 10.dp))
                RoundButton(Ios.close, size = if (narrow) 40.dp else 50.dp,
                    bg = IosDarkGrayControl, fg = Color.White, iconScale = 0.40f,
                    label = tr("Отменить", "Cancel")) {
                    Controls.cancelTimer()
                }
            }
        }
        if (narrow) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(if (t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                        color = IosAmber, fontSize = 13.sp, style = IslandType.subtitleStyle(13.sp),
                        modifier = Modifier.alignByBaseline())
                    Spacer(Modifier.width(6.dp))
                    Text(formatDuration(left + 999), color = IosAmber, fontSize = 28.sp,
                        style = IslandType.tabularStyle(28.sp, FontWeight.Light, (-0.4).sp),
                        modifier = Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(6.dp))
                buttons()
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                buttons()
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        if (t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                        color = IosAmber,
                        fontSize = 14.sp,
                        style = IslandType.subtitleStyle(14.sp, FontWeight.Medium),
                        modifier = Modifier.alignByBaseline(),
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatDuration(left + 999),
                        color = IosAmber,
                        fontSize = 40.sp,
                        style = IslandType.tabularStyle(40.sp, FontWeight.Light, (-0.5).sp),
                        modifier = Modifier.alignByBaseline(),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun StopwatchExpanded(w: StopwatchState) {
    val now = rememberNow(100, active = w.running)
    val elapsed = w.elapsed(now)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(if (w.running) Ios.pause else Ios.play, size = 50.dp,
            bg = IosAmber.copy(alpha = 0.26f), fg = IosAmber, iconScale = 0.44f) { Controls.toggleStopwatch() }
        Spacer(Modifier.width(10.dp))
        if (w.running) {
            RoundButton(Ios.close, size = 50.dp, bg = IosDarkGrayControl, fg = Color.White, iconScale = 0.40f) { Controls.stopStopwatch() }
        } else {
            RoundButton(Ios.refresh, size = 50.dp, bg = IosDarkGrayControl, fg = Color.White, iconScale = 0.42f) {
                Controls.startStopwatch()
                Controls.toggleStopwatch()
            }
        }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(if (w.running) tr("Секундомер", "Stopwatch") else tr("Пауза", "Paused"),
                color = IosAmber, fontSize = 14.sp, style = IslandType.subtitleStyle(14.sp, FontWeight.Medium),
                modifier = Modifier.alignByBaseline(), maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(elapsed) + ",%d".format((elapsed % 1000) / 100), color = IosAmber, fontSize = 36.sp,
                style = IslandType.tabularStyle(36.sp, FontWeight.Light, (-0.4).sp),
                modifier = Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
        }
    }
}

/**
 * Authentic iOS 18 Dynamic Island Flashlight card:
 * 220dp x 260dp pure OLED card with upright silver-white flashlight silhouette at bottom-center,
 * upward cool-white conical beam scaled by brightness, active intensity arc with sun glyph,
 * dotted max-brightness arc, vertical drag intensity control, and tap to turn off.
 */
@Composable
private fun TorchCard(t: TorchState, s: IslandSettings) {
    val haptic = rememberHaptic()
    val density = LocalDensity.current
    val max = t.maxLevel.coerceAtLeast(1)
    var level by remember { mutableFloatStateOf(t.level.toFloat()) }
    LaunchedEffect(t.level) { level = t.level.toFloat() }
    val share = if (t.on) (if (max > 1) level / max else 1f) else 0f
    val intensity by animateFloatAsState(
        share,
        if (s.expandStyle == com.akira.island.data.ExpandStyle.INSTANT || s.reduceEffects) snap() else iosMicroSpring(s),
        label = "beam",
    )
    val flare = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val iconPx = with(density) { 13.dp.roundToPx() }
    val torchDesc = tr("Фонарик", "Flashlight")

    Box(
        Modifier
            .size(220.dp, 260.dp)
            .semantics { contentDescription = torchDesc }
            .pointerInput(max) {
                detectVerticalDragGestures(
                    onDragStart = { IslandBus.lastTouch = SystemClock.elapsedRealtime() },
                ) { change, dy ->
                    change.consume()
                    IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    if (max <= 1) return@detectVerticalDragGestures
                    val before = Math.round(level)
                    level = (level - dy / (size.height * 0.55f) * max).coerceIn(1f, max.toFloat())
                    val after = Math.round(level)
                    if (after != before) {
                        haptic()
                        Controls.torchLevel(after)
                        if (!s.reduceEffects) scope.launch {
                            flare.snapTo(1f)
                            flare.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    haptic()
                    Controls.torchOff()
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val apexY = size.height - 74.dp.toPx()
            val minR = 40.dp.toPx()
            val maxR = 114.dp.toPx()
            val activeR = minR + (maxR - minR) * intensity

            if (intensity > 0.01f) {
                val coneR = activeR * 1.18f
                val outerBeam = Path().apply {
                    moveTo(cx, apexY)
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(cx - coneR, apexY - coneR, cx + coneR, apexY + coneR),
                        startAngleDegrees = -135f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                    close()
                }
                drawPath(
                    path = outerBeam,
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFFEAF2FF).copy(alpha = (0.62f * intensity + 0.14f * flare.value).coerceAtMost(0.85f)),
                        0.38f to Color(0xFFDDE6F5).copy(alpha = (0.34f * intensity + 0.08f * flare.value).coerceAtMost(0.54f)),
                        0.78f to Color(0xFF9EB5D8).copy(alpha = (0.09f * intensity).coerceAtMost(0.20f)),
                        1.0f to Color.Transparent,
                        center = Offset(cx, apexY),
                        radius = coneR,
                    ),
                )

                val coreR = activeR * 0.90f
                val innerBeam = Path().apply {
                    moveTo(cx, apexY)
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(cx - coreR, apexY - coreR, cx + coreR, apexY + coreR),
                        startAngleDegrees = -116f,
                        sweepAngleDegrees = 52f,
                        forceMoveTo = false,
                    )
                    close()
                }
                drawPath(
                    path = innerBeam,
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = (0.44f * intensity).coerceAtMost(0.65f)),
                        0.55f to Color(0xFFDDE6F5).copy(alpha = (0.14f * intensity).coerceAtMost(0.25f)),
                        1.0f to Color.Transparent,
                        center = Offset(cx, apexY),
                        radius = coreR,
                    ),
                )
            }

            // Dotted maximum brightness arc
            drawArc(
                color = Color.White.copy(alpha = 0.35f),
                startAngle = -132f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(cx - maxR, apexY - maxR),
                size = Size(maxR * 2f, maxR * 2f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.5.dp.toPx(), 6.dp.toPx()), 0f),
                ),
            )

            // Active brightness arc
            drawArc(
                color = Color.White.copy(alpha = if (t.on) 0.72f else 0.25f),
                startAngle = -130f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(cx - activeR, apexY - activeR),
                size = Size(activeR * 2f, activeR * 2f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Small sun glyph beside the right tip of the active arc
        Icon(
            Ios.sun,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (t.on) 0.85f else 0.30f),
            modifier = Modifier
                .offset {
                    val cx = 110.dp.toPx()
                    val apexY = 260.dp.toPx() - 74.dp.toPx()
                    val minR = 40.dp.toPx()
                    val maxR = 114.dp.toPx()
                    val r = minR + (maxR - minR) * intensity + 6.dp.toPx()
                    val angle = Math.toRadians(-39.0)
                    val x = (cx + r * cos(angle)).roundToInt() - iconPx / 2
                    val y = (apexY + r * sin(angle)).roundToInt() - iconPx / 2
                    IntOffset(x, y)
                }
                .size(13.dp),
        )

        // Upright solid flashlight silhouette at bottom-center
        Icon(
            Ios.flashlightBody,
            contentDescription = null,
            tint = if (t.on) Color(0xFFE5E5EA) else Color.White.copy(alpha = 0.35f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .size(58.dp),
        )
    }
}

/** Single-row 84dp iOS Screen Recording & Voice Memos expanded capsules. */
@Composable
private fun ChronoExpanded(c: ChronoInfo, s: IslandSettings) {
    val context = LocalContext.current
    if (c.isRecording) {
        val now = rememberWallNow(1_000, active = c.pausedMs == null)
        val kind = c.recordingKind!!
        val paused = c.pausedMs != null
        fun openRecording() { if (!Controls.send(context, c.open)) Controls.openApp(context, c.pkg) }
        val pauseAction = if (paused) c.resume else c.pause
        val pauseLabel = if (paused) tr("Продолжить запись", "Resume recording") else tr("Приостановить запись", "Pause recording")
        val stopLabel = tr("Остановить запись", "Stop recording")
        val openLabel = tr("Открыть приложение", "Open app")

        when (kind) {
            RecordingKind.SCREEN -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Tints.Red))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatDuration(c.elapsed(now)),
                                color = Tints.Red,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold.island,
                                style = Digits,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (paused) "${kind.title} · ${tr("Пауза", "Paused")}" else kind.title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold.island,
                            style = IslandType.titleStyle(16.sp, FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { openRecording() },
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (pauseAction != null) {
                            RoundButton(
                                icon = if (paused) Ios.play else Ios.pause,
                                size = 44.dp,
                                bg = Tints.Red.copy(alpha = 0.22f),
                                fg = Tints.Red,
                                iconScale = 0.46f,
                                modifier = Modifier
                                    .testTag("screen_record_pause_button")
                                    .semantics { contentDescription = pauseLabel },
                            ) {
                                if (!Controls.send(context, pauseAction)) {
                                    android.widget.Toast.makeText(
                                        context,
                                        if (paused) tr("Не удалось продолжить запись", "Couldn't resume recording")
                                        else tr("Не удалось приостановить запись", "Couldn't pause recording"),
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                        val haptic = rememberHaptic()
                        val stopInteraction = remember { MutableInteractionSource() }
                        val stopPressed by stopInteraction.collectIsPressedAsState()
                        val stopScale by animateFloatAsState(
                            if (stopPressed) 0.90f else 1f,
                            spring(dampingRatio = 0.78f, stiffness = 450f),
                            label = "screen_stop_press",
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = stopScale
                                    scaleY = stopScale
                                }
                                .clip(CircleShape)
                                .background(OledBlack)
                                .border(2.5.dp, Color.White, CircleShape)
                                .testTag("screen_record_stop_button")
                                .semantics { contentDescription = stopLabel }
                                .clickable(
                                    interactionSource = stopInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = stopLabel,
                                ) {
                                    haptic()
                                    Controls.stopRecording(context, c)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Tints.Red),
                            )
                        }
                    }
                }
            }
            else -> {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val narrow = maxWidth < 260.dp
                    val stopSize = if (narrow) 42.dp else 52.dp
                    val secondarySize = if (narrow) 36.dp else 42.dp

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (kind == RecordingKind.VOICE) {
                            Row(
                                Modifier.weight(1f).clickable { openRecording() },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Ios.mic,
                                            kind.title,
                                            tint = IosRed,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            formatDuration(c.elapsed(now)),
                                            color = IosRed,
                                            fontSize = 14.sp,
                                            style = IslandType.tabularStyle(14.sp, FontWeight.SemiBold),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Text(
                                        if (paused) "${kind.title} · ${tr("Пауза", "Paused")}" else kind.title,
                                        color = Color.White,
                                        fontSize = if (narrow) 14.sp else 16.sp,
                                        style = IslandType.titleStyle(if (narrow) 14.sp else 16.sp, FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!narrow) {
                                    Spacer(Modifier.width(12.dp))
                                    ExpandedVoiceMemoWaveform(
                                        animate = s.liveEqualizer && !s.reduceEffects && !paused,
                                        paused = paused,
                                        modifier = Modifier.weight(1f).height(26.dp),
                                    )
                                }
                            }
                        } else {
                            Column(
                                Modifier.weight(1f).clickable { openRecording() },
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ScreenRecordBadge(
                                        size = 9.dp,
                                        animate = !s.reduceEffects,
                                        paused = paused,
                                        color = IosRed,
                                        contentDescription = kind.title,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        formatDuration(c.elapsed(now)),
                                        color = IosRed,
                                        fontSize = 14.sp,
                                        style = IslandType.tabularStyle(14.sp, FontWeight.SemiBold),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Text(
                                    if (paused) "${kind.title} · ${tr("Пауза", "Paused")}" else kind.title,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    style = IslandType.titleStyle(16.sp, FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(Modifier.width(if (narrow) 8.dp else 12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (pauseAction != null) {
                                RoundButton(
                                    icon = if (paused) Ios.play else Ios.pause,
                                    size = secondarySize,
                                    bg = IosRed.copy(alpha = 0.22f),
                                    fg = IosRed,
                                    iconScale = 0.46f,
                                    modifier = Modifier.semantics { contentDescription = pauseLabel },
                                ) {
                                    if (!Controls.send(context, pauseAction)) android.widget.Toast.makeText(context,
                                        if (paused) tr("Не удалось продолжить запись", "Couldn't resume recording")
                                        else tr("Не удалось приостановить запись", "Couldn't pause recording"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                            if (c.stop != null) {
                                IosRedStopButton(label = stopLabel, size = stopSize) {
                                    if (!Controls.send(context, c.stop)) android.widget.Toast.makeText(context,
                                        tr("Не удалось остановить запись", "Couldn't stop recording"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                RoundButton(
                                    icon = Ios.openExternal,
                                    size = stopSize,
                                    bg = IosDarkGrayControl,
                                    fg = Color.White,
                                    iconScale = 0.42f,
                                    modifier = Modifier.semantics { contentDescription = openLabel },
                                ) {
                                    openRecording()
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }
    // «Часы» — с кнопками, как свой таймер; другие приложения с отсчётом — просто время, нажатие открывает их
    if (c.key.startsWith(ClockScreenReader.KEY_PREFIX) || c.pause != null || c.resume != null || ClockApps.isClock(context, c.pkg)) {
        ClockChrono(c)
        return
    }
    val now = rememberWallNow(1_000, active = c.pausedMs == null)
    Row(Modifier.clickable { Controls.openApp(context, c.pkg) }, verticalAlignment = Alignment.CenterVertically) {
        AppIcon(c.icon, 46.dp, Ios.timer, IosOrange)
        Spacer(Modifier.width(14.dp))
        Text(c.title, color = IosOrange, fontSize = 15.sp, style = IslandType.titleStyle(15.sp, FontWeight.SemiBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(formatDuration(c.elapsed(now)), color = IosOrange, fontSize = 32.sp,
            style = IslandType.tabularStyle(32.sp, FontWeight.Light, (-0.4).sp), maxLines = 1)
    }
}

/**
 * Таймер и секундомер «Часов» — с теми же кнопками, что свои: пауза или продолжить и сброс.
 * Кнопки нажимают кнопки «Часов» (см. ClockControl); нажатие на время открывает приложение.
 */
@Composable
private fun ClockChrono(c: ChronoInfo) {
    val context = LocalContext.current
    val paused = c.pausedMs != null
    val now = rememberWallNow(if (c.countDown) 250 else 100, active = !paused)
    val value = c.elapsed(now)
    val color = IosOrange
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton(if (paused) Ios.play else Ios.pause, size = 48.dp, bg = color.copy(alpha = 0.22f), fg = color, iconScale = 0.48f) {
            ClockControl.toggle(context, c)
        }
        Spacer(Modifier.width(10.dp))
        RoundButton(if (c.countDown) Ios.close else Ios.refresh, size = 48.dp, bg = Color.White.copy(alpha = 0.18f),
            iconScale = if (c.countDown) 0.42f else 0.44f) {
            ClockControl.reset(context, c)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable { Controls.openApp(context, c.pkg) }, horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(c.icon, 15.dp, Ios.timer, color)
                Spacer(Modifier.width(5.dp))
                Text(if (paused) tr("Пауза", "Paused") else if (c.countDown) tr("Таймер", "Timer") else tr("Секундомер", "Stopwatch"),
                    color = color.copy(alpha = 0.85f), fontSize = 13.sp, style = IslandType.subtitleStyle(13.sp), maxLines = 1)
            }
            val text = if (c.countDown) formatDuration(value + 999) else formatDuration(value) + ",%d".format((value % 1000) / 100)
            Text(text, color = color, fontSize = 32.sp, style = IslandType.tabularStyle(32.sp, FontWeight.Light, (-0.4).sp),
                maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun ProgressExpanded(p: ProgressInfo, s: IslandSettings) {
    val context = LocalContext.current
    Column(Modifier.clickable { Controls.openApp(context, p.pkg) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(p.icon, 44.dp, p.transferIcon, Tints.Blue)
            Spacer(Modifier.width(14.dp))
            Text(p.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!p.indeterminate) {
                Spacer(Modifier.width(8.dp))
                Text("${(p.fraction * 100).toInt()}%", color = Tints.Blue, fontSize = 18.sp, style = Digits)
            }
        }
        Spacer(Modifier.height(14.dp))
        val time = if (p.indeterminate && !s.reduceEffects) rememberFxClock(true) else null
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).drawBehind {
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.15f), cornerRadius = radius)
            val width = size.width * if (p.indeterminate) 0.32f else p.fraction
            val offset = if (time != null) (size.width - width) * pingPong(time.value, 1_000) else 0f
            if (width > 0f) drawRoundRect(Tints.Blue, topLeft = Offset(offset, 0f),
                size = Size(width, size.height), cornerRadius = radius)
        })
        TransferRateDetails(p.transferDetails, s.showNetworkRate)
    }
}

/** Authentic iOS Maps/Live Activity expanded layout: crisp glyph, bold distance, secondary instruction, and full-card tap target. */
@Composable
private fun LiveExpanded(l: LiveInfo) {
    val context = LocalContext.current
    val tint = liveTint(l.kind)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                if (!Controls.send(context, l.open)) Controls.openApp(context, l.pkg)
                Controls.collapse()
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveGlyph(l, 36.dp, if (l.turn != null) Color.White else tint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (l.distance != null) {
                Text(
                    l.distance,
                    color = Color.White,
                    fontSize = 26.sp,
                    style = IslandType.tabularStyle(26.sp, FontWeight.Bold),
                    maxLines = 1,
                )
            } else {
                Text(
                    l.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    style = IslandType.titleStyle(20.sp, FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (l.text.isNotEmpty()) {
                Text(
                    l.text,
                    color = IslandSecondaryInk,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    style = IslandType.subtitleStyle(14.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val line = l.eta ?: l.sub.takeIf { it.isNotEmpty() }
            if (line != null) {
                Text(
                    line,
                    color = tint,
                    fontSize = 14.sp,
                    style = IslandType.tabularStyle(14.sp, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Minimalist "Y1: Camera Flanking" expanded idle island:
 * single-line header flanking the front camera cutout (live clock on left, short date + native iOS
 * filled battery capsule on right) above 3 slim monochrome white icon-only action pills.
 */
@Composable
internal fun IdleExpanded(s: IslandSettings, battery: BatteryInfo, sideCamera: Boolean = false) {
    val context = LocalContext.current
    val extras by com.akira.island.data.ExtrasRepo.state.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    var showTimerPicker by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (!expanded) showTimerPicker = false
    }
    val now = rememberWallNow(1000)
    val time = DateFormat.getTimeFormat(context).format(Date(now))
    val fullDatePattern = when (Lang.code) {
        "en" -> "EEEE, MMMM d"
        "pt" -> "EEEE, d 'de' MMMM"
        else -> "EEEE, d MMMM"
    }
    val fullDate = SimpleDateFormat(fullDatePattern, Lang.locale).format(Date(now))
        .replaceFirstChar { it.titlecase(Lang.locale) }
    val shortDatePattern = if (Lang.code == "en") "MMM d" else "d MMM"
    val shortDate = SimpleDateFormat(shortDatePattern, Lang.locale).format(Date(now)).trimEnd('.')
    val alarm by IslandBus.nextAlarm.collectAsState()
    val weatherInMenu = !extras.briefEnabled && extras.weatherEnabled && extras.weatherCity.isNotBlank() && !locked
    val scroll = rememberScrollState()

    AnimatedContent(
        targetState = showTimerPicker,
        transitionSpec = {
            val instant = s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT
            val enter = if (instant) fadeIn() else fadeIn(tween(175, easing = FastOutSlowInEasing)) +
                scaleIn(iosExpandSpring(s, settle = false), initialScale = 0.94f)
            val exit = if (instant) fadeOut() else fadeOut(tween(105))
            (enter togetherWith exit).using(
                SizeTransform(clip = true) { _, _ -> iosExpandSpring(s, settle = !targetState) }
            )
        },
        label = "idleControlOrTimer",
    ) { pickingTimer ->
        if (pickingTimer) {
            Box(Modifier.padding(top = if (sideCamera) 14.dp else cameraInset(s))) {
                IdleTimerPicker(
                    s = s,
                    compact = false,
                    onStarted = { showTimerPicker = false },
                )
            }
        } else {
            val topInset = when {
                extras.briefEnabled -> if (sideCamera) 16.dp else cameraInset(s)
                sideCamera -> 14.dp
                else -> (cameraInset(s) - 11.dp).coerceIn(12.dp, 20.dp)
            }
            Column(
                Modifier
                    .verticalScroll(scroll, enabled = scroll.maxValue > 0)
                    .padding(top = topInset)
                    .testTag("expanded-idle-menu"),
            ) {
                if (extras.briefEnabled) {
                    BriefPanel(s, extras, battery, now, time, fullDate, alarm)
                } else {
                    val cameraZone = compactGap(s).coerceAtLeast(36.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = time,
                                color = Color.White,
                                fontSize = 15.sp,
                                style = Digits.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(cameraZone))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = shortDate,
                                    color = Color.White.copy(alpha = 0.58f),
                                    fontSize = 12.5.sp,
                                    style = IslandType.subtitleStyle(12.5.sp, FontWeight.Normal),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (battery.level >= 0) {
                                    IosBatteryCapsulePill(
                                        level = battery.level,
                                        powerSave = powerSave,
                                        charging = battery.charging,
                                        modifier = Modifier.testTag("expanded-idle-battery-icon"),
                                    )
                                }
                            }
                        }
                    }
                }
                if (!extras.briefEnabled) PinnedShortcutRow()
                if (weatherInMenu) PanelWeather(s, extras, now)
                IdleExtras(s)
                val actions = if (extras.briefEnabled && locked) emptyList() else s.quickActions
                val alarmCreator = s.showAlarmCreator && !locked
                if (actions.isEmpty() && !alarmCreator) return@Column
                Spacer(Modifier.height(if (weatherInMenu) 8.dp else 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (alarmCreator) PillButton(Ios.alarm, tr("Новый будильник", "New alarm"),
                        bg = Color.White.copy(alpha = 0.11f), fg = Color.White, modifier = Modifier.fillMaxWidth(), compact = weatherInMenu) {
                        val intent = android.content.Intent(context, com.akira.island.ui.SystemAlarmActivity::class.java)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (runCatching { context.startActivity(intent) }.isSuccess) Controls.collapse()
                        else android.widget.Toast.makeText(context, tr("Не удалось открыть редактор будильника", "Could not open the alarm editor"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                    actions.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach {
                                QuickButton(
                                    a = it,
                                    context = context,
                                    modifier = Modifier.weight(1f),
                                    onTimerClick = { showTimerPicker = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Native iOS filled battery capsule pill with right terminal nub and centered bold digits. */
@Composable
private fun IosBatteryCapsulePill(
    level: Int,
    powerSave: Boolean,
    charging: Boolean,
    modifier: Modifier = Modifier,
) {
    val fill = when {
        powerSave -> Color(0xFFFFD60A)
        level <= 20 && !charging -> Color(0xFFFF453A)
        else -> Color(0xFF30D158)
    }
    val textColor = if (powerSave) Color(0xFF1C1C1E) else Color.White
    val clamped = level.coerceIn(0, 100)
    Row(
        modifier = modifier.semantics { contentDescription = "$clamped%" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp, 13.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$clamped",
                color = textColor,
                fontSize = 9.5.sp,
                lineHeight = 9.5.sp,
                style = Digits.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.width(1.5.dp))
        Box(
            modifier = Modifier
                .size(2.dp, 5.dp)
                .clip(RoundedCornerShape(topEnd = 1.5.dp, bottomEnd = 1.5.dp))
                .background(Color.White.copy(alpha = 0.42f)),
        )
    }
}

/** iOS 27 Dynamic Island horizontal tick-mark timer scrubber with long-press 15s precision zoom. */
@Composable
internal fun IdleTimerPicker(
    s: IslandSettings,
    compact: Boolean = false,
    onStarted: (() -> Unit)? = null,
) {
    val preview = LocalIslandPreview.current
    val density = LocalDensity.current
    val haptic = rememberHaptic()
    val pickerHaptics = rememberPickerHaptics()
    val tickSound = rememberPickerTickSound()
    val throttle = remember { PickerFeedbackThrottle() }
    val hapticsEnabled by rememberUpdatedState(s.haptics)
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    val initialMinutes = s.timerMinutes.coerceIn(1, 99)
    var selectedSeconds by remember { mutableIntStateOf(initialMinutes * 60) }
    var lastExternalMinutes by remember { mutableIntStateOf(initialMinutes) }
    val rawSeconds = remember { Animatable(selectedSeconds.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var isZoomed by remember { mutableStateOf(false) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    fun emitStepFeedback(stepSeconds: Int) {
        if (preview) return
        val major = isMajorTimerStep(stepSeconds)
        if (!throttle.shouldEmit(SystemClock.uptimeMillis(), major = major)) return
        if (hapticsEnabled) {
            pickerHaptics.perform(major = major)
        }
        tickSound.playIfNormal(major = major)
    }

    LaunchedEffect(s.timerMinutes) {
        val ext = s.timerMinutes.coerceIn(1, 99)
        if (ext != lastExternalMinutes && !isDragging) {
            lastExternalMinutes = ext
            selectedSeconds = ext * 60
            rawSeconds.snapTo(selectedSeconds.toFloat())
        }
    }

    val zoomProgress by animateFloatAsState(
        targetValue = if (isZoomed) 1f else 0f,
        animationSpec = if (s.reduceEffects) snap() else spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "timerDialZoom",
    )
    val zoomState by rememberUpdatedState(zoomProgress)

    val dialHeight = if (compact) 46.dp else 50.dp
    val dialLabelStyle = remember {
        TextStyle(
            fontFamily = IslandType.family,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
        )
    }

    Column(Modifier.fillMaxWidth().testTag("idle-timer-picker")) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(dialHeight)
                .testTag("timer-scrubber-dial")
                .pointerInput(s.reduceEffects) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        flingJob?.cancel()
                        flingJob = null
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                        var dragging = false
                        var zoomed = false
                        var dragSec = rawSeconds.value
                        var lastTickStep = selectedSeconds
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        val holdJob = scope.launch {
                            delay(350L)
                            zoomed = true
                            isZoomed = true
                            if (!preview && hapticsEnabled) {
                                pickerHaptics.perform(major = true)
                            }
                        }
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                IslandBus.lastTouch = SystemClock.elapsedRealtime()
                                val totalDx = change.position.x - down.position.x
                                val totalDy = change.position.y - down.position.y
                                if (!dragging) {
                                    if (!zoomed && abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                        holdJob.cancel()
                                        break
                                    }
                                    val slop = if (zoomed) touchSlop * 0.45f else touchSlop
                                    if (abs(totalDx) > slop) {
                                        if (!zoomed) holdJob.cancel()
                                        dragging = true
                                        isDragging = true
                                    }
                                }
                                if (dragging) {
                                    val deltaX = change.positionChange().x
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val pxPerMin = with(density) {
                                        val z = zoomState
                                        7.5.dp.toPx() + (30.dp.toPx() - 7.5.dp.toPx()) * z
                                    }
                                    val pxPerSec = pxPerMin / 60f
                                    val minSec = if (zoomed) 15f else 60f
                                    dragSec = (dragSec - deltaX / pxPerSec).coerceIn(minSec, 99f * 60f)
                                    scope.launch { rawSeconds.snapTo(dragSec) }
                                    val stepSec = if (zoomed) 15 else 60
                                    val minSnapped = if (zoomed) 15 else 60
                                    val snapped = ((dragSec / stepSec).roundToInt() * stepSec).coerceIn(minSnapped, 99 * 60)
                                    if (snapped != lastTickStep) {
                                        lastTickStep = snapped
                                        selectedSeconds = snapped
                                        emitStepFeedback(snapped)
                                    }
                                }
                            }
                        } finally {
                            holdJob.cancel()
                            val wasZoomed = zoomed
                            isZoomed = false
                            isDragging = false
                            if (dragging || wasZoomed) {
                                val finalStep = if (wasZoomed) 15 else 60
                                val minFinal = if (wasZoomed) 15 else 60
                                val pxPerMin = with(density) {
                                    val z = if (wasZoomed) 1f else 0f
                                    7.5.dp.toPx() + (30.dp.toPx() - 7.5.dp.toPx()) * z
                                }
                                val pxPerSec = pxPerMin / 60f
                                val velocitySec = -velocityTracker.calculateVelocity().x / pxPerSec
                                val shouldFling = !s.reduceEffects && !wasZoomed && abs(velocitySec) > 120f
                                if (shouldFling) {
                                    var flingStep = lastTickStep
                                    flingJob = scope.launch {
                                        rawSeconds.updateBounds(lowerBound = minFinal.toFloat(), upperBound = 99f * 60f)
                                        try {
                                            rawSeconds.animateDecay(
                                                initialVelocity = velocitySec,
                                                animationSpec = exponentialDecay(frictionMultiplier = 2.8f),
                                            ) {
                                                val snapped = ((value / finalStep).roundToInt() * finalStep).coerceIn(minFinal, 99 * 60)
                                                if (snapped != flingStep) {
                                                    flingStep = snapped
                                                    selectedSeconds = snapped
                                                    emitStepFeedback(snapped)
                                                }
                                            }
                                            val finalSnapped = ((rawSeconds.value / finalStep).roundToInt() * finalStep).coerceIn(minFinal, 99 * 60)
                                            if (finalSnapped != flingStep) {
                                                flingStep = finalSnapped
                                                selectedSeconds = finalSnapped
                                                emitStepFeedback(finalSnapped)
                                            }
                                            val mins = (finalSnapped / 60).coerceIn(1, 99)
                                            lastExternalMinutes = mins
                                            SettingsRepo.update { copy(timerMinutes = mins) }
                                            rawSeconds.animateTo(
                                                finalSnapped.toFloat(),
                                                spring(dampingRatio = 0.82f, stiffness = 500f),
                                            )
                                        } finally {
                                            rawSeconds.updateBounds(lowerBound = null, upperBound = null)
                                        }
                                    }
                                } else {
                                    val snapped = ((dragSec / finalStep).roundToInt() * finalStep).coerceIn(minFinal, 99 * 60)
                                    if (snapped != lastTickStep) {
                                        selectedSeconds = snapped
                                        emitStepFeedback(snapped)
                                    } else {
                                        selectedSeconds = snapped
                                    }
                                    val mins = (snapped / 60).coerceIn(1, 99)
                                    lastExternalMinutes = mins
                                    SettingsRepo.update { copy(timerMinutes = mins) }
                                    flingJob = scope.launch {
                                        if (s.reduceEffects) rawSeconds.snapTo(snapped.toFloat())
                                        else rawSeconds.animateTo(snapped.toFloat(), spring(dampingRatio = 0.82f, stiffness = 500f))
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Transparent,
                                0.16f to Color.White,
                                0.84f to Color.White,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                val z = zoomProgress
                val pxPerMin = 7.5.dp.toPx() + (30.dp.toPx() - 7.5.dp.toPx()) * z
                val pxPerSec = pxPerMin / 60f
                val centerX = size.width / 2f
                val centerSec = rawSeconds.value
                val triH = 5.dp.toPx()
                val tickBottom = size.height - triH - 4.dp.toPx()
                val barHeight = 23.dp.toPx()
                val subTickHeight = 21.dp.toPx() * z
                val oneMinLabelAlpha = ((z - 0.25f) / 0.65f).coerceIn(0f, 1f)

                val halfSpanSec = (centerX / pxPerSec) + 120f
                val startStep = ((centerSec - halfSpanSec) / 15f).toInt().coerceAtLeast(1)
                val endStep = ((centerSec + halfSpanSec) / 15f).toInt().coerceAtMost(99 * 4)

                for (step in startStep..endStep) {
                    val isMinute = step % 4 == 0
                    if (!isMinute && z < 0.05f) continue
                    val sec = step * 15f
                    val minute = step / 4
                    val isFiveMin = isMinute && minute % 5 == 0
                    val x = centerX + (sec - centerSec) * pxPerSec
                    if (x < -12.dp.toPx() || x > size.width + 12.dp.toPx()) continue

                    val distDp = abs(x - centerX) / density.density
                    val atOrBeforeCenter = sec <= centerSec + 7.5f
                    val isCenterBar = distDp < 3.75f
                    val radialAlpha = when {
                        isCenterBar -> 1f
                        atOrBeforeCenter -> (0.14f + 0.82f * (1f - distDp / 96f).coerceIn(0f, 1f).pow(1.1f)).coerceIn(0f, 1f)
                        else -> (0.08f + 0.52f * (1f - distDp / 72f).coerceIn(0f, 1f).pow(1.35f)).coerceIn(0f, 1f)
                    }
                    val tickColor = when {
                        isCenterBar -> lerp(Tints.Orange, Color.White, 0.55f)
                        !isMinute -> Tints.Orange.copy(alpha = (radialAlpha * z).coerceIn(0f, 1f))
                        else -> Tints.Orange.copy(alpha = radialAlpha)
                    }

                    val tickHeight = if (isMinute) barHeight else subTickHeight
                    val strokeW = if (isMinute) 3.2.dp.toPx() else 2.4.dp.toPx()
                    drawLine(
                        color = tickColor,
                        start = Offset(x, tickBottom - tickHeight),
                        end = Offset(x, tickBottom),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )

                    if (isMinute && minute >= 1) {
                        val labelAlpha = if (isFiveMin) 1f else oneMinLabelAlpha
                        if (labelAlpha > 0.03f) {
                            val labelProx = (1f - distDp / 90f).coerceIn(0f, 1f)
                            val labelTintAlpha = (0.16f + 0.80f * labelProx.pow(1.2f)) * labelAlpha
                            val labelColor = Tints.Orange.copy(alpha = labelTintAlpha.coerceIn(0f, 1f))
                            val measured = textMeasurer.measure(minute.toString(), style = dialLabelStyle.copy(color = labelColor))
                            val labelY = (tickBottom - barHeight - 4.dp.toPx() - measured.size.height).coerceAtLeast(0f)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(x - measured.size.width / 2f, labelY),
                            )
                        }
                    }
                }
            }

            // Crisp active center pointer triangle directly beneath the dial.
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val triW = 7.dp.toPx()
                val triH = 5.dp.toPx()
                val bottomY = size.height
                val path = Path().apply {
                    moveTo(cx, bottomY - triH)
                    lineTo(cx + triW / 2f, bottomY)
                    lineTo(cx - triW / 2f, bottomY)
                    close()
                }
                drawPath(path, color = Tints.Orange)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) {
                        haptic()
                        val mins = (selectedSeconds / 60).coerceIn(1, 99)
                        lastExternalMinutes = mins
                        SettingsRepo.update { copy(timerMinutes = mins) }
                        Controls.startTimerSeconds(selectedSeconds)
                        Controls.expand("timer")
                        onStarted?.invoke()
                    }
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .testTag("start-timer-button"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = tr("Старт", "Start Timer"),
                    color = Tints.Orange,
                    fontSize = 15.sp,
                    style = IslandType.titleStyle(15.sp, FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Text(
                text = formatDuration(selectedSeconds * 1000L),
                color = Tints.Orange,
                fontSize = if (compact) 28.sp else 34.sp,
                style = Digits.copy(fontWeight = FontWeight.Normal),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("timer-scrubber-readout"),
            )
        }
    }
}

@Composable
private fun QuickButton(
    a: QuickAction,
    context: Context,
    modifier: Modifier,
    onTimerClick: () -> Unit = { Controls.startTimer(SettingsRepo.current.timerMinutes) },
) {
    val haptic = rememberHaptic()
    val ringer by IslandBus.ringer.collectAsState()
    val dnd by IslandBus.dnd.collectAsState()
    val torch by IslandBus.torch.collectAsState()
    val icon = when (a) {
        QuickAction.STOPWATCH -> Ios.stopwatch
        QuickAction.FLASHLIGHT -> Ios.flashlight
        QuickAction.SCREENSHOT -> Ios.screenshot
        QuickAction.CAMERA -> Ios.camera
        QuickAction.LOCK -> Ios.lock
        QuickAction.TIMER -> Ios.timer
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> Ios.bellOff
            AudioManager.RINGER_MODE_VIBRATE -> Ios.vibrate
            else -> Ios.bell
        }
        QuickAction.DND -> Ios.moon
    }
    val label = when (a) {
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> tr("Без звука", "Silent")
            AudioManager.RINGER_MODE_VIBRATE -> tr("Вибрация", "Vibrate")
            else -> tr("Звонок", "Ring")
        }
        else -> a.short
    }
    val active = (a == QuickAction.FLASHLIGHT && torch.on) || (a == QuickAction.DND && dnd)
    val bg = if (active) Color.White else Color.White.copy(alpha = 0.11f)
    val fg = if (active) Color.Black else Color.White

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(bg)
            .semantics { contentDescription = label }
            .testTag("quick-action-${a.name.lowercase()}")
            .clickable(role = Role.Button) {
                haptic()
                when (a) {
                    QuickAction.STOPWATCH -> {
                        Controls.startStopwatch()
                        Controls.expand("stopwatch")
                    }
                    QuickAction.FLASHLIGHT -> {
                        if (torch.on) {
                            Controls.torchOff()
                        } else {
                            Controls.torchOn()
                            Controls.collapse()
                        }
                    }
                    QuickAction.SCREENSHOT -> Controls.screenshot()
                    QuickAction.CAMERA -> {
                        Controls.collapse()
                        Controls.openCamera(context)
                    }
                    QuickAction.LOCK -> {
                        Controls.collapse()
                        Controls.lockScreen()
                    }
                    QuickAction.TIMER -> onTimerClick()
                    QuickAction.RINGER -> Controls.cycleRinger(context)
                    QuickAction.DND -> Controls.toggleDnd(context)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp),
        )
    }
}


/** Disc rotation uses the shared screen-aware effects clock and stops on pause/reduced effects. */
@Composable
private fun PlayerArt(m: MediaInfo, s: IslandSettings, modifier: Modifier = Modifier) {
    if (s.vinylArt && s.vinylStyle == VinylStyle.RECORD) {
        BoxWithConstraints(modifier.size(56.dp), contentAlignment = Alignment.Center) {
            VinylRecord(m, s, minOf(maxWidth, maxHeight))
        }
        return
    }
    val rotating = s.vinylArt && m.playing && !s.reduceEffects
    val clock = rememberFxClock(rotating)
    Box(modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Art(m.art, 56.dp, if (s.vinylArt) 28.dp else 14.dp,
            Modifier.graphicsLayer { if (s.vinylArt) rotationZ = clock.value % 20_000L / 20_000f * 360f })
        if (s.vinylArt) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.Black))
    }
}

/**
 * Помещается ли текст с basicMarquee: [full] — его полная ширина (basicMarquee меряет без ограничения),
 * [box] — видимая ширина. Читается только при отрисовке, поэтому не вызывает рекомпозиции.
 */
@androidx.compose.runtime.Stable
internal class MarqueeOverflow {
    var full by androidx.compose.runtime.mutableIntStateOf(0)
    var box by androidx.compose.runtime.mutableIntStateOf(0)
    val overflowing: Boolean get() = box > 0 && full > box + 1
    val onTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = { full = it.size.width }
}

/** Один на текст; сбрасывается при смене текста. */
@Composable
internal fun rememberMarqueeOverflow(text: String): MarqueeOverflow = remember(text) { MarqueeOverflow() }

/**
 * Растворяющиеся края — только когда текст не помещается и бежит строкой: название, которое помещается
 * целиком, видно чётко от края до края. Стоит перед basicMarquee, чтобы мерить видимую ширину.
 */
internal fun Modifier.marqueeFade(overflow: MarqueeOverflow): Modifier = this
    .onSizeChanged { overflow.box = it.width }
    .graphicsLayer { compositingStrategy = if (overflow.overflowing) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithContent {
        drawContent()
        if (overflow.overflowing) {
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.04f to Color.White,
                0.96f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    }
