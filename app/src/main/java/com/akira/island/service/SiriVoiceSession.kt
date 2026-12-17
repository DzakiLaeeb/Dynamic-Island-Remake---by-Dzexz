package com.akira.island.service

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.akira.island.core.GeminiClient
import com.akira.island.core.GeminiStreamResult
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.SiriConfig
import com.akira.island.core.SiriErrorKind
import com.akira.island.core.SiriPhase
import com.akira.island.core.SiriScreenContext
import com.akira.island.core.SiriTurn
import com.akira.island.core.siriTr
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * Coordinates Android [SpeechRecognizer] voice capture, [SiriScreenReader] screen awareness,
 * and [GeminiClient] SSE streaming for the iOS 27 Siri AI Dynamic Island overlay.
 */
internal class SiriAiController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val voiceSession = SiriVoiceSession(context, mainHandler)
    private val ttsSpeaker = SiriTtsSpeaker(context)
    private val screenReader = (context as? AccessibilityService)?.let(::SiriScreenReader)
    private var watchPhaseJob: Job? = null
    private var watchTtsSettingJob: Job? = null
    private var queryJob: Job? = null
    private var streamJob: Job? = null
    private var clearBackdropJob: Job? = null
    private var screenCaptureSessionId: Long = 0L
    private var screenCaptureJob: Deferred<SiriScreenContext?>? = null

    fun start() {
        watchPhaseJob?.cancel()
        watchTtsSettingJob?.cancel()
        queryJob?.cancel()

        watchTtsSettingJob = scope.launch {
            SettingsRepo.state
                .map { it.siriSpeakResponse }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (!enabled) ttsSpeaker.stop()
                }
        }

        watchPhaseJob = scope.launch {
            var prevExpandedCard = false
            IslandBus.siriAi
                .map { state ->
                    if (state == null) null
                    else Triple(state.sessionId, state.phase, state.listenGeneration)
                }
                .distinctUntilChanged()
                .collect { key ->
                    if (key == null) {
                        prevExpandedCard = false
                        streamJob?.cancel()
                        streamJob = null
                        IslandBus.siriCapturingBackdrop.value = false
                        clearScreenCapture()
                        clearBackdropJob?.cancel()
                        clearBackdropJob = scope.launch {
                            delay(420L)
                            if (IslandBus.siriAi.value == null) {
                                IslandBus.siriBackdropBitmap.value = null
                            }
                        }
                        voiceSession.stop()
                        ttsSpeaker.stop()
                        return@collect
                    }
                    clearBackdropJob?.cancel()
                    clearBackdropJob = null
                    val (sessionId, phase, _) = key
                    if (phase == SiriPhase.LISTENING) {
                        streamJob?.cancel()
                        streamJob = null
                        ttsSpeaker.stop()
                        startScreenCapture(sessionId, waitForCardCollapse = prevExpandedCard)
                        voiceSession.startListening(sessionId)
                    } else {
                        voiceSession.stop()
                        if (phase == SiriPhase.ERROR) {
                            ttsSpeaker.stop()
                        }
                    }
                    prevExpandedCard = phase == SiriPhase.ANSWERING || phase == SiriPhase.ERROR
                }
        }

        queryJob = scope.launch {
            IslandBus.siriPendingQuery.collect { (sessionId, prompt) ->
                voiceSession.stop()
                launchGeminiStream(sessionId, prompt)
            }
        }
    }

    fun stop() {
        watchPhaseJob?.cancel()
        watchPhaseJob = null
        watchTtsSettingJob?.cancel()
        watchTtsSettingJob = null
        queryJob?.cancel()
        queryJob = null
        streamJob?.cancel()
        streamJob = null
        clearBackdropJob?.cancel()
        clearBackdropJob = null
        IslandBus.siriCapturingBackdrop.value = false
        IslandBus.siriBackdropBitmap.value = null
        clearScreenCapture()
        voiceSession.stop()
        ttsSpeaker.shutdown()
    }

    private fun startScreenCapture(sessionId: Long, waitForCardCollapse: Boolean) {
        clearBackdropJob?.cancel()
        clearBackdropJob = null
        screenCaptureJob?.cancel()
        screenCaptureJob = null
        screenCaptureSessionId = sessionId

        val reader = screenReader ?: run {
            IslandBus.siriCapturingBackdrop.value = false
            return
        }
        if (!IslandBus.screenOn.value ||
            IslandBus.locked.value ||
            IslandBus.keyguard.value
        ) {
            IslandBus.siriCapturingBackdrop.value = false
            return
        }

        val includeGeminiContext = SettingsRepo.current.siriScreenContext
        val shouldPauseOrbForBackdrop = !waitForCardCollapse && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        if (shouldPauseOrbForBackdrop) {
            IslandBus.siriCapturingBackdrop.value = true
        } else {
            IslandBus.siriCapturingBackdrop.value = false
        }

        screenCaptureJob = scope.async {
            if (shouldPauseOrbForBackdrop) {
                scope.launch {
                    delay(115L)
                    if (screenCaptureSessionId == sessionId) {
                        IslandBus.siriCapturingBackdrop.value = false
                    }
                }
            }
            try {
                if (waitForCardCollapse) {
                    if (!includeGeminiContext) return@async null
                    delay(180L)
                    runCatching {
                        reader.captureScreenContextAndBackdrop(includeGeminiContext = true)
                    }.getOrNull()?.context
                } else {
                    val res = runCatching {
                        reader.captureScreenContextAndBackdrop(includeGeminiContext = includeGeminiContext)
                    }.getOrNull()
                    if (res?.backdropBitmap != null &&
                        screenCaptureSessionId == sessionId &&
                        IslandBus.siriAi.value != null
                    ) {
                        IslandBus.siriBackdropBitmap.value = res.backdropBitmap
                    }
                    if (includeGeminiContext) res?.context else null
                }
            } finally {
                if (screenCaptureSessionId == sessionId) {
                    IslandBus.siriCapturingBackdrop.value = false
                }
            }
        }
    }

    private fun clearScreenCapture() {
        screenCaptureJob?.cancel()
        screenCaptureJob = null
        screenCaptureSessionId = 0L
        IslandBus.siriCapturingBackdrop.value = false
        screenReader?.clearCache()
    }

    private suspend fun awaitScreenContext(sessionId: Long): SiriScreenContext? {
        if (!SettingsRepo.current.siriScreenContext ||
            IslandBus.locked.value ||
            IslandBus.keyguard.value
        ) {
            return null
        }
        val job = screenCaptureJob ?: return null
        if (screenCaptureSessionId != sessionId) return null
        return withTimeoutOrNull(950L) {
            runCatching { job.await() }.getOrNull()
        }
    }

    private fun launchGeminiStream(sessionId: Long, prompt: String) {
        streamJob?.cancel()
        ttsSpeaker.stop()
        val settings = SettingsRepo.current
        val historySnapshot = IslandBus.siriHistory.value

        streamJob = scope.launch {
            val screenContext = awaitScreenContext(sessionId)
            val buffer = StringBuilder()
            val sentenceBuffer = SiriSentenceBuffer()
            val result = GeminiClient.streamGenerate(
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                history = historySnapshot,
                userPrompt = prompt,
                screenContext = screenContext,
                onChunk = { delta ->
                    buffer.append(delta)
                    val snapshot = buffer.toString()
                    val current = IslandBus.siriAi.value
                    if (current != null && current.sessionId == sessionId) {
                        IslandBus.siriAi.value = current.copy(
                            phase = SiriPhase.ANSWERING,
                            userQuery = prompt,
                            responseText = snapshot,
                            isStreaming = true,
                            errorMessage = null,
                            errorKind = null,
                        )
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                        if (SettingsRepo.current.siriSpeakResponse) {
                            for (sentence in sentenceBuffer.append(delta)) {
                                ttsSpeaker.speakSentence(sentence)
                            }
                        }
                    }
                },
            )

            val current = IslandBus.siriAi.value ?: return@launch
            if (current.sessionId != sessionId) return@launch

            when (result) {
                is GeminiStreamResult.Success -> {
                    val updatedHistory = (IslandBus.siriHistory.value +
                        SiriTurn("user", prompt) +
                        SiriTurn("model", result.fullText)).takeLast(SiriConfig.MAX_HISTORY_TURNS)
                    IslandBus.siriHistory.value = updatedHistory
                    IslandBus.siriAi.value = current.copy(
                        phase = SiriPhase.ANSWERING,
                        userQuery = prompt,
                        responseText = result.fullText,
                        isStreaming = false,
                        errorMessage = null,
                        errorKind = null,
                    )
                    IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    if (SettingsRepo.current.siriSpeakResponse) {
                        sentenceBuffer.flush()?.let { ttsSpeaker.speakSentence(it) }
                    } else {
                        sentenceBuffer.reset()
                    }
                }
                is GeminiStreamResult.Failure -> {
                    sentenceBuffer.reset()
                    ttsSpeaker.stop()
                    IslandBus.siriAi.value = current.copy(
                        phase = SiriPhase.ERROR,
                        userQuery = prompt,
                        isStreaming = false,
                        errorMessage = result.message,
                        errorKind = result.kind,
                    )
                }
            }
        }
    }
}

/**
 * Main-thread Android [SpeechRecognizer] wrapper feeding live RMS level and partial speech
 * directly into [IslandBus.siriAi].
 */
internal class SiriVoiceSession(
    private val context: Context,
    private val mainHandler: Handler,
) {
    private var recognizer: SpeechRecognizer? = null
    private var activeSessionId: Long = 0L
    private var smoothedRms: Float = 0f

    fun startListening(sessionId: Long) {
        mainHandler.post {
            stopInternal()
            val state = IslandBus.siriAi.value
            if (state == null || state.sessionId != sessionId || state.phase != SiriPhase.LISTENING) return@post

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                IslandBus.siriAi.value = state.copy(
                    phase = SiriPhase.ERROR,
                    rmsLevel = 0f,
                    errorKind = SiriErrorKind.MIC_PERMISSION,
                    errorMessage = siriTr(
                        "Для голосового ввода нужен доступ к микрофону. Разрешите его в настройках Siri AI.",
                        "Microphone permission is required for voice input. Grant it in Siri AI settings.",
                        "Izin mikrofon diperlukan untuk input suara. Aktifkan di pengaturan Siri AI.",
                    ),
                )
                return@post
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                IslandBus.siriAi.value = state.copy(
                    phase = SiriPhase.ERROR,
                    rmsLevel = 0f,
                    errorKind = SiriErrorKind.SPEECH_UNAVAILABLE,
                    errorMessage = siriTr(
                        "Распознавание речи недоступно на этом устройстве.",
                        "Speech recognition is unavailable on this device.",
                        "Pengenalan suara tidak tersedia di perangkat ini.",
                    ),
                )
                return@post
            }

            activeSessionId = sessionId
            smoothedRms = 0f

            val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context.applicationContext) }.getOrNull()
            if (sr == null) {
                IslandBus.siriAi.value = state.copy(
                    phase = SiriPhase.ERROR,
                    rmsLevel = 0f,
                    errorKind = SiriErrorKind.SPEECH_UNAVAILABLE,
                    errorMessage = siriTr(
                        "Не удалось запустить распознавание речи.",
                        "Could not start speech recognition.",
                        "Gagal memulai pengenalan suara.",
                    ),
                )
                return@post
            }
            recognizer = sr

            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    updateListening(sessionId) { copy(rmsLevel = 0.12f) }
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    smoothedRms = smoothedRms * 0.55f + normalized * 0.45f
                    updateListening(sessionId) { copy(rmsLevel = smoothedRms) }
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    updateListening(sessionId) { copy(rmsLevel = 0f) }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotEmpty()) {
                        updateListening(sessionId) { copy(partialSpeech = text) }
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (activeSessionId != sessionId) return
                    val current = IslandBus.siriAi.value ?: return
                    if (current.sessionId != sessionId || current.phase != SiriPhase.LISTENING) return
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .takeUnless { it.isNullOrEmpty() }
                        ?: current.partialSpeech.trim()
                    stopInternal()
                    if (spoken.isNotEmpty()) {
                        IslandBus.submitSiriQuery(spoken)
                    } else {
                        IslandBus.siriAi.value = current.copy(
                            phase = SiriPhase.ERROR,
                            rmsLevel = 0f,
                            errorKind = SiriErrorKind.UNKNOWN,
                            errorMessage = siriTr(
                                "Речь не распознана. Нажмите, чтобы сказать снова.",
                                "Didn't catch that. Tap to speak again.",
                                "Suara tidak terdengar. Ketuk untuk bicara lagi.",
                            ),
                        )
                    }
                }

                override fun onError(error: Int) {
                    if (activeSessionId != sessionId) return
                    val current = IslandBus.siriAi.value ?: return
                    if (current.sessionId != sessionId || current.phase != SiriPhase.LISTENING) return
                    stopInternal()

                    // If we already captured partial speech before silence/timeout, send it to Gemini.
                    val fallbackSpeech = current.partialSpeech.trim()
                    if ((error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH) &&
                        fallbackSpeech.isNotEmpty()
                    ) {
                        IslandBus.submitSiriQuery(fallbackSpeech)
                        return
                    }

                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            IslandBus.siriAi.value = current.copy(
                                phase = SiriPhase.ERROR,
                                rmsLevel = 0f,
                                errorKind = SiriErrorKind.MIC_PERMISSION,
                                errorMessage = siriTr(
                                    "Нет доступа к микрофону. Разрешите его в настройках Siri AI.",
                                    "Microphone access denied. Enable it in Siri AI settings.",
                                    "Akses mikrofon ditolak. Aktifkan di pengaturan Siri AI.",
                                ),
                            )
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                        -> {
                            IslandBus.siriAi.value = current.copy(
                                phase = SiriPhase.ERROR,
                                rmsLevel = 0f,
                                errorKind = SiriErrorKind.NO_INTERNET,
                                errorMessage = siriTr(
                                    "Ошибка сети при распознавании речи.",
                                    "Network error during voice recognition.",
                                    "Koneksi bermasalah saat mengenali suara.",
                                ),
                            )
                        }
                        SpeechRecognizer.ERROR_CLIENT -> Unit
                        else -> {
                            IslandBus.siriAi.value = current.copy(
                                phase = SiriPhase.ERROR,
                                rmsLevel = 0f,
                                errorKind = SiriErrorKind.UNKNOWN,
                                errorMessage = siriTr(
                                    "Речь не распознана. Нажмите, чтобы сказать снова.",
                                    "Didn't catch that. Tap to speak again.",
                                    "Suara tidak terdengar. Ketuk untuk bicara lagi.",
                                ),
                            )
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag())
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            val started = runCatching { sr.startListening(intent) }.isSuccess
            if (!started) {
                stopInternal()
                IslandBus.siriAi.value = state.copy(
                    phase = SiriPhase.ERROR,
                    rmsLevel = 0f,
                    errorKind = SiriErrorKind.SPEECH_UNAVAILABLE,
                    errorMessage = siriTr(
                        "Не удалось запустить голосовой ввод.",
                        "Could not start voice recognition.",
                        "Tidak dapat memulai pengenalan suara.",
                    ),
                )
            }
        }
    }

    fun stop() {
        mainHandler.post { stopInternal() }
    }

    private fun stopInternal() {
        activeSessionId = 0L
        smoothedRms = 0f
        recognizer?.let { sr ->
            runCatching { sr.cancel() }
            runCatching { sr.destroy() }
        }
        recognizer = null
    }

    private fun updateListening(sessionId: Long, transform: com.akira.island.core.SiriAiState.() -> com.akira.island.core.SiriAiState) {
        if (activeSessionId != sessionId) return
        val current = IslandBus.siriAi.value ?: return
        if (current.sessionId != sessionId || current.phase != SiriPhase.LISTENING) return
        IslandBus.siriAi.value = current.transform()
    }

    private fun speechLocaleTag(): String = when (Lang.code) {
        "id" -> "id-ID"
        "ru" -> "ru-RU"
        "en" -> "en-US"
        "pt" -> "pt-BR"
        "fr" -> "fr-FR"
        "es" -> "es-ES"
        "tr" -> "tr-TR"
        "uk" -> "uk-UA"
        "kk" -> "kk-KZ"
        else -> Locale.getDefault().toLanguageTag().ifBlank { "id-ID" }
    }
}
