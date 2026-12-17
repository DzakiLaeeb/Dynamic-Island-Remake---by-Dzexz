package com.akira.island.core

import android.os.SystemClock
import android.view.Display
import androidx.compose.ui.graphics.ImageBitmap
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Общее состояние острова. Службы пишут сюда, капсула и приложение читают.
 * Всё живёт в одном процессе, поэтому хватает обычного синглтона.
 */
object IslandBus {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val serviceRunning = MutableStateFlow(false)
    val expanded = MutableStateFlow(false)
    /** id активности, которую пользователь выбрал (например, кликом по пузырю) */
    val focus = MutableStateFlow<String?>(null)
    val pinnedActivity = MutableStateFlow<String?>(null)
    /** Interactive queue of persistent activity IDs shown in the main capsule and side bubbles. */
    val activityOrder = MutableStateFlow<List<String>>(emptyList())
    /** True when the user swiped active compact activities aside into an empty idle pill. */
    val tucked = MutableStateFlow(false)

    val media = MutableStateFlow<MediaInfo?>(null)
    internal val overlayVisible = MutableStateFlow(false)
    val lyrics = MutableStateFlow<Lyrics?>(null)
    /** Как идёт поиск текста для трека с ключом first */
    val lyricsStatus = MutableStateFlow<Pair<String, LyricsStatus>?>(null)
    val progress = MutableStateFlow<Map<String, ProgressInfo>>(emptyMap())
    val chrono = MutableStateFlow<Map<String, ChronoInfo>>(emptyMap())
    val calls = MutableStateFlow<Map<String, CallInfo>>(emptyMap())
    /** Входящий звонок смахнули — в острове его нет, пока он не закончится или не станет разговором */
    val callHidden = MutableStateFlow(false)
    /** Что может сделать только сама служба спец. возможностей; без службы команда теряется */
    val commands = MutableSharedFlow<ServiceCommand>(extraBufferCapacity = 4)
    val live = MutableStateFlow<Map<String, LiveInfo>>(emptyMap())
    /** Экран оплаты телефоном на виду — «Оплата · К терминалу», пока не заплатили или не ушли (PayMonitor) */
    val payReady = MutableStateFlow<PayReady?>(null)
    /** Ближайший будильник любого приложения «Часы» */
    val nextAlarm = MutableStateFlow<AlarmInfo?>(null)
    /** Звонящие будильники и таймеры других приложений («Часы»): ключи их уведомлений */
    val ringingAlarms = MutableStateFlow<Set<String>>(emptySet())
    val torch = MutableStateFlow(TorchState())
    val timer = MutableStateFlow<TimerState?>(null)
    val stopwatch = MutableStateFlow<StopwatchState?>(null)
    val notice = MutableStateFlow<Notice?>(null)
    /** User expanded the compact notification to read it inside the island. */
    val messageDetail = MutableStateFlow(false)
    /** «История уведомлений»: показанные сообщения, которые ещё ждут в острове */
    val inbox = MutableStateFlow<List<InboxItem>>(emptyList())
    /** Идёт ввод ответа на уведомление: окну острова нужен фокус, чтобы показать клавиатуру */
    val reply = MutableStateFlow<ReplyState?>(null)
    /** iOS 27 Siri AI in Dynamic Island: active session state (null when hidden). */
    val siriAi = MutableStateFlow<SiriAiState?>(null)
    /** Short multi-turn conversation history kept while the Siri card remains open. */
    val siriHistory = MutableStateFlow<List<SiriTurn>>(emptyList())
    /** Pending typed/voice query dispatched from UI to the service-side Gemini controller. */
    val siriPendingQuery = MutableSharedFlow<Pair<Long, String>>(extraBufferCapacity = 4)
    /** Cropped top-screen snapshot used by Kyant0 AndroidLiquidGlass to refract the real screen behind Siri. */
    val siriBackdropBitmap = MutableStateFlow<ImageBitmap?>(null)
    /** Briefly true while AccessibilityService captures the unobstructed screen before pouring open Siri. */
    val siriCapturingBackdrop = MutableStateFlow(false)
    /** Обе оси наклона от -1 до 1, в координатах острова. */
    val glassTilt = MutableStateFlow(GlassTilt.Zero)
    /** До какого момента (elapsedRealtime) показывать пример активности — пока двигают ползунок ширины */
    val widthPreviewUntil = MutableStateFlow(0L)
    /** Человек читает или отвечает — уведомление не убирается по таймеру */
    val noticeHold = MutableStateFlow(false)
    val battery = MutableStateFlow(BatteryInfo())
    internal val chargingPulse = MutableStateFlow<ChargingPulse?>(null)
    internal val powerHideUntil = MutableStateFlow(0L)
    private var powerHideJob: Job? = null
    /** Режим звука (AudioManager.RINGER_MODE_*) и «Не беспокоить» — для кнопок раскрытого острова */
    val ringer = MutableStateFlow(2)
    val dnd = MutableStateFlow(false)
    val foregroundPackage = MutableStateFlow<String?>(null)
    /** Expanded notification shade/quick settings detected by the accessibility service. */
    val shadeOpen = MutableStateFlow(false)
    val landscape = MutableStateFlow(false)
    /** Поворот экрана для острова «У камеры»: −90 — камера слева, 90 — справа, 0 — портрет */
    val displayRotation = MutableStateFlow(0)
    /** На сколько градусов повёрнут остров в своём окне сейчас (0 — как обычно, сверху) */
    val contentRotation = MutableStateFlow(0)
    /** Вне часов «По расписанию» остров не показывается */
    val offSchedule = MutableStateFlow(false)
    /** Экран включён. Пока он погашен, датчик наклона и чтение экрана навигатора не работают — бережём батарею */
    val screenOn = MutableStateFlow(true)
    internal val displayState = MutableStateFlow(Display.STATE_UNKNOWN)
    internal val screenWakeRevision = MutableStateFlow(0L)
    /** Включено энергосбережение Android — с «Экономией заряда» остров без живых эффектов */
    val powerSave = MutableStateFlow(false)
    /** Телефон заблокирован PIN-кодом, графическим ключом или паролем: тексты сообщений и кнопки скрыты */
    val locked = MutableStateFlow(false)
    /** На экране — экран блокировки (с PIN-кодом или без): в капсуле замок, если он включён в «Событиях» */
    val keyguard = MutableStateFlow(false)
    /** Открыт экран «Размер и положение»: остров красный, чтобы подогнать его под камеру */
    val calibrating = MutableStateFlow(false)
    /** Играет та самая песня — остров празднует (пасхалка, Egg.kt) */
    val egg = MutableStateFlow(false)
    /** Последнее касание раскрытого острова — чтобы не сворачивать его из-под пальца */
    @Volatile
    var lastTouch = 0L

    private data class QueuedNotice(val notice: Notice, val revision: Long)
    // A burst of messages should not disappear behind a single long-lived card.
    private val queue = Channel<QueuedNotice>(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val messageRevisions = object : LinkedHashMap<String, Long>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?) = size > 256
    }

    init {
        scope.launch {
            for (queued in queue) {
                val n = queued.notice
                val key = n.message?.key
                fun removed() = key != null && (messageRevisions[key] ?: 0L) != queued.revision
                if (removed()) continue
                val s = SettingsRepo.current
                // «Задержка появления»; подтверждения того, что вы только что сделали (отправлено, оплачено), — сразу
                if (s.noticeDelayMs > 0 && n.style != NoticeStyle.SENT && n.style != NoticeStyle.PAY_DONE) delay(s.noticeDelayMs.toLong())
                if (removed()) continue
                messageDetail.value = false
                noticeHold.value = false
                notice.value = n
                val message = n.style == NoticeStyle.MESSAGE
                val duration = if (message && s.messageSeconds > 0) s.messageSeconds * 1000L else s.noticeDurationMs + n.extraMs
                // Уведомление уходит по времени или раньше, если его смахнули кликом
                withTimeoutOrNull(duration) { notice.first { it?.id != n.id } }
                // «Пока не смахнёте»: плашка ждёт, пока её не уберут; пришло следующее событие — уступает ему
                if (message && s.messageSeconds < 0 && notice.value?.id == n.id && waitingIsEmpty()) {
                    val seen = posted.value
                    combine(notice, posted) { cur, p -> cur?.id != n.id || p != seen }.first { it }
                }
                // Пока отвечают или листают переписку, карточка остаётся; потом ещё чуть-чуть
                while (notice.value?.id == n.id && noticeHold.value) {
                    combine(notice, noticeHold) { current, holding -> current?.id != n.id || !holding }.first { it }
                    if (notice.value?.id != n.id) break
                    val changed = withTimeoutOrNull(1500) {
                        combine(notice, noticeHold) { current, holding -> current?.id != n.id || holding }.first { it }
                    }
                    if (changed == null) break
                }
                if (notice.value?.id == n.id) notice.value = null
                // Короткая пауза между плашками, чтобы они не слипались, — но без заметного ожидания
                delay(110)
            }
        }
    }

    internal fun showChargingPulse(battery: BatteryInfo) {
        val duration = SettingsRepo.current.noticeDurationMs.coerceIn(1_500, 10_000)
        val pulse = ChargingPulse(battery.copy(charging = true), SystemClock.elapsedRealtime(), duration)
        chargingPulse.value = pulse
        scope.launch {
            delay(duration.toLong())
            chargingPulse.compareAndSet(pulse, null)
        }
    }

    internal fun triggerPowerConnectHide(durationMs: Long = POWER_CONNECT_HIDE_MS) {
        val until = SystemClock.elapsedRealtime() + durationMs
        powerHideUntil.value = until
        powerHideJob?.cancel()
        powerHideJob = scope.launch {
            delay(durationMs)
            if (powerHideUntil.value == until) powerHideUntil.value = 0L
        }
    }

    internal fun clearPowerConnectHide() {
        powerHideJob?.cancel()
        powerHideJob = null
        powerHideUntil.value = 0L
    }

    /** Сколько событий отправлено в очередь — по нему плашка «пока не смахнёте» узнаёт, что пришло следующее */
    private val posted = MutableStateFlow(0)

    fun post(n: Notice) {
        queue.trySend(QueuedNotice(n, n.message?.key?.let { messageRevisions[it] } ?: 0L))
        posted.value++
    }

    /** Invalidate queued copies too, so a notification dismissed in the shade cannot reappear later. */
    fun removeMessage(key: String) {
        messageRevisions[key] = (messageRevisions[key] ?: 0L) + 1L
        if (notice.value?.message?.key == key) {
            notice.value = null
            messageDetail.value = false
            noticeHold.value = false
            reply.value = null
        }
    }

    fun openSiriAi(startListening: Boolean = true) {
        expanded.value = false
        focus.value = null
        reply.value = null
        messageDetail.value = false
        noticeHold.value = false
        val current = siriAi.value
        val sessionId = current?.sessionId ?: SiriConfig.nextSessionId()
        if (current == null) {
            siriHistory.value = emptyList()
        }
        val nextGen = (current?.listenGeneration ?: 0) + 1
        siriAi.value = SiriAiState(
            phase = SiriPhase.LISTENING,
            userQuery = current?.userQuery.orEmpty(),
            partialSpeech = "",
            responseText = "",
            rmsLevel = 0f,
            errorMessage = null,
            errorKind = null,
            sessionId = sessionId,
            listenGeneration = nextGen,
        )
        lastTouch = SystemClock.elapsedRealtime()
    }

    fun closeSiriAi() {
        siriCapturingBackdrop.value = false
        siriAi.value = null
        siriHistory.value = emptyList()
    }

    fun submitSiriQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val current = siriAi.value ?: SiriAiState(phase = SiriPhase.THINKING, sessionId = SiriConfig.nextSessionId())
        val sessionId = if (current.sessionId == 0L) SiriConfig.nextSessionId() else current.sessionId
        siriAi.value = current.copy(
            phase = SiriPhase.THINKING,
            userQuery = clean,
            partialSpeech = clean,
            responseText = "",
            rmsLevel = 0f,
            errorMessage = null,
            errorKind = null,
            sessionId = sessionId,
        )
        lastTouch = SystemClock.elapsedRealtime()
        siriPendingQuery.tryEmit(sessionId to clean)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun waitingIsEmpty(): Boolean = queue.isEmpty
}

/** Команды службе: скриншот без острова, блокировка, выключение и прокрутка по явному жесту. */
enum class ServiceCommand { SCREENSHOT, LOCK, TURN_OFF, SCROLL_TOP, OPEN_NOTIFICATIONS }
