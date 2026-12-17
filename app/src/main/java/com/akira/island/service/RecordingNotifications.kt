package com.akira.island.service

import com.akira.island.core.RecordingKind
import java.util.Locale

internal data class RecordingMatch(
    val kind: RecordingKind? = null,
    val stopOnTap: Boolean = false,
    val paused: Boolean = false,
    val playback: Boolean = false,
    val finished: Boolean = false,
    val ignoreNotification: Boolean = false,
) {
    val recording get() = kind != null
    val screen get() = kind == RecordingKind.SCREEN
}

private val screenRecorders = setOf("com.miui.screenrecorder", "com.coloros.screenrecorder", "com.oplus.screenrecorder",
    "com.samsung.android.app.screenrecorder", "com.samsung.android.app.smartcapture", "com.huawei.screenrecorder",
    "com.hihonor.screenrecorder", "com.vivo.screenrecorder", "com.iqoo.screenrecorder", "com.oneplus.screenrecorder",
    "com.realme.screenrecorder", "com.nothing.screenrecorder", "com.transsion.screenrecorder",
    "com.asus.screenrecorder", "com.motorola.screenrecorder", "com.sonyericsson.screenrecorder",
    "com.android.systemui")
private val voiceRecorders = setOf("com.android.soundrecorder", "com.miui.soundrecorder", "com.coloros.soundrecorder",
    "com.oplus.soundrecorder", "com.sec.android.app.voicenote", "com.google.android.apps.recorder", "com.huawei.soundrecorder",
    "com.hihonor.soundrecorder", "com.android.bbksoundrecorder", "com.asus.soundrecorder", "com.transsion.soundrecorder",
    "com.samsung.android.app.voicenote", "com.vivo.soundrecorder", "com.realme.soundrecorder", "com.nothing.soundrecorder")
private val voiceRecorderComponents = setOf("soundrecorder", "voicerecorder", "voicenote", "audiorecorder")
private val cameraPackageParts = setOf("camera", "camera2", "camera3", "googlecamera", "snapcam", "opencamera")
private val recordingWords = listOf("record", "запис", "grava", "grab", "rekam", "aufnahme", "enregistr", "registraz",
    "nagryw", "kayıt", "đang ghi", "录", "錄", "録", "녹음", "녹화", "жазба", "жазып")
private val activeWords = listOf("recording", "идет запись", "запись экрана", "запись звука", "аудиозапись",
    "perekaman", "sedang merekam", "sedang merekam suara", "merekam suara", "merekam layar", "merekam",
    "rekam suara", "rekaman suara", "perekaman suara", "rekaman sedang berlangsung", "sedang direkam",
    "enregistrement en cours", "grabando", "gravando", "正在录", "正在錄", "녹음 중", "녹화 중")
private val pausedRecordingStatuses = setOf("recording paused", "audio recording paused", "запись приостановлена",
    "запис призупинено", "aufnahme pausiert", "enregistrement en pause", "grabación en pausa", "gravação pausada",
    "rekaman dijeda", "perekaman dijeda", "perekaman suara dijeda")
private val activeRecordingStatuses = pausedRecordingStatuses + setOf("currently recording", "recording in progress",
    "идет запись", "идет запись звука", "триває запис", "йде запис",
    "aufnahme läuft", "enregistrement en cours", "grabación en curso", "gravação em andamento", "registrazione in corso",
    "sedang merekam", "sedang merekam suara", "merekam suara", "merekam", "rekaman sedang berlangsung", "sedang direkam",
    "kayıt yapılıyor", "đang ghi âm", "正在录音", "正在錄音", "녹음 중", "録音中")
private val audioRecordingLabels = setOf("audio recording", "recording audio", "voice recording", "запись звука",
    "аудиозапись", "rekaman suara", "merekam suara", "perekaman suara")
private val liveTitles = audioRecordingLabels + setOf("recording", "recording paused", "запись", "запись приостановлена",
    "screen recording", "запись экрана", "enregistrement", "rekaman", "rekam layar", "perekaman layar", "perekam layar",
    "perekam suara")
private val elapsedSuffix = Regex("""[\s·•:–-]+\d{1,2}:\d{2}(?::\d{2})?(?:[.,]\d{1,3})?$""")
private val screenWords = listOf("screen", "экран", "layar", "tela", "pantalla", "écran", "bildschirm", "屏幕", "画面", "화면")
private val videoWords = listOf("video", "видео", "відео", "vídeo", "видеозапись", "動画", "视频", "影片", "동영상")
private val voiceWords = listOf("voice", "audio", "sound", "диктофон", "звука", "голоса", "аудио", "suara", "voix", "vocal", "เสียง", "녹음")
private val stopWords = listOf("стоп", "останов", "заверш", "stop", "finish", "turn off",
    "berhenti", "hentikan", "akhiri", "matikan", "selesai", "tutup", "parar", "detener",
    "тоқтату", "аяқтау", "beenden", "arrêter", "停止", "結束", "结束", "終了", "중지")
private val endWordRegex = Regex("""\bend\b""")
private val nonStopButtonWords = listOf("pause", "resume", "play", "start", "jeda", "lanjut",
    "пауза", "продолж", "mic", "audio", "sound", "cam", "setting", "hide", "collapse", "minimize",
    "暂停", "暫停", "继续", "繼續")
private val pauseWords = listOf("pause", "пауза", "приостанов", "призупин", "pausa", "pausier", "jeda", "暂停", "暫停", "一時停止", "일시")
private val resumeWords = listOf("resume", "продолж", "возобнов", "продовж", "fortsetz", "riprend", "retomar", "continuar", "lanjut",
    "reprendre", "继续", "繼續", "再開")
private val saveWords = listOf("save", "сохран", "готово", "done", "salvar", "simpan", "guardar", "enregistrer", "保存", "저장")
private val playbackWords = listOf("playing", "playback", "listening", "воспроизв", "прослуш", "reproduciendo", "reproduzindo", "pemutaran")
private val finishedWords = listOf("recording saved", "saved recording", "recording complete", "recording finished", "recording stopped",
    "saving recording", "processing recording", "запись сохраняется", "сохранение записи", "запись сохран", "запись заверш", "запись останов", "записано",
    "rekaman disimpan", "rekaman tersimpan", "rekaman selesai", "menyimpan rekaman", "perekaman selesai", "perekaman disimpan",
    "enregistrement terminé")
private val transferWords = listOf("download", "upload", "загруз", "скачив", "unduh", "mengunggah", "télécharg")

private fun String.normalized() = lowercase(Locale.ROOT).replace('ё', 'е')
private fun String.statusLabel(): String {
    val label = normalized().trim().trimEnd('.', '…').trimEnd()
    return if (':' in label) label.replace(elapsedSuffix, "").trimEnd() else label
}

internal fun isExplicitRecordingStatus(text: String) = text.statusLabel().let { it in activeRecordingStatuses || it in audioRecordingLabels }
internal fun isRecordingLayoutStatus(text: String) = text.statusLabel().let { label ->
    label in liveTitles || label in activeRecordingStatuses || finishedWords.any { label.startsWith(it) } ||
        recordingWords.any { it in label } && (screenWords.any { it in label } || videoWords.any { it in label })
}
private fun isCameraPackage(pkg: String) = pkg.normalized().split('.').any { it in cameraPackageParts }
internal fun isVoiceRecorderPackage(pkg: String) = pkg in voiceRecorders ||
    pkg.substringAfterLast('.') in voiceRecorderComponents && !isCameraPackage(pkg)
internal fun isDedicatedRecorderPackage(pkg: String) =
    (pkg in screenRecorders && pkg != "com.android.systemui") || isVoiceRecorderPackage(pkg)

internal fun shouldSuppressGenericRecorderPill(
    pkg: String,
    title: String,
    text: String,
    ongoing: Boolean,
    foregroundService: Boolean,
    isMedia: Boolean,
    hasProgress: Boolean,
    match: RecordingMatch,
): Boolean {
    if (isMedia || hasProgress || match.finished || match.playback) return false
    if (match.recording) return true
    val combined = "$title\n$text".normalized()
    if (pkg == "com.android.systemui") {
        return (ongoing || foregroundService) && recordingWords.any { it in combined } && !finishedWords.any { it in combined }
    }
    return isDedicatedRecorderPackage(pkg)
}

internal fun isScreenRecorderPackage(pkg: String) = pkg in screenRecorders

internal fun isStopRecordingAction(title: String) = title.normalized().let { t ->
    // «Приостановить запись» contains «останов», but its action is Pause, never Stop.
    !pauseWords.any { it in t } && !resumeWords.any { it in t } &&
        (stopWords.any { it in t } || endWordRegex.containsMatchIn(t))
}

internal fun isRemoteStopCandidate(label: String): Boolean = label.normalized().let { t ->
    t.isNotBlank() && isStopRecordingAction(t) && !isRemoteNonStopButton(t)
}

internal fun isRemoteNonStopButton(label: String): Boolean = label.normalized().let { t ->
    !isStopRecordingAction(t) && nonStopButtonWords.any { it in t }
}
internal fun isPauseRecordingAction(title: String) = title.normalized().let { t -> pauseWords.any { it in t } }
internal fun isResumeRecordingAction(title: String) = title.normalized().let { t -> resumeWords.any { it in t } }
/** Save/Done ends a recording in Recorder, but must not become a destructive Stop action in arbitrary apps. */
internal fun isSaveRecordingAction(pkg: String, title: String) =
    pkg in voiceRecorders && title.normalized().let { t -> saveWords.any { it in t } }

internal fun isFinishRecordingAction(pkg: String, title: String) =
    isStopRecordingAction(title) || isSaveRecordingAction(pkg, title)

internal fun isSpecificRecordingAction(title: String): Boolean = title.normalized().let { t ->
    recordingWords.any { it in t } && (isStopRecordingAction(t) || isPauseRecordingAction(t) || isResumeRecordingAction(t))
}

/** Use the recorder's notification to distinguish capture from playback of a saved file. */
internal fun classifyRecording(
    pkg: String, title: String, text: String, ongoing: Boolean, hasStopAction: Boolean,
    hasChronometer: Boolean = false, hasElapsedTime: Boolean = false, hasPauseAction: Boolean = false,
    hasResumeAction: Boolean = false, foregroundService: Boolean = false, hasProgress: Boolean = false,
    mediaNotification: Boolean = false, hasRecordingAction: Boolean = false, hasSaveAction: Boolean = false,
): RecordingMatch {
    val heading = title.statusLabel()
    val status = text.normalized()
    val combined = "$heading $status"
    val recordWords = recordingWords.any { it in combined }
    val knownScreen = pkg in screenRecorders && (pkg != "com.android.systemui" || recordWords)
    val screen = knownScreen || screenWords.any { it in combined }
    val video = recordWords && videoWords.any { it in combined }
    val trustedVoice = pkg in voiceRecorders
    val knownVoice = trustedVoice || !screen && !video && isVoiceRecorderPackage(pkg)
    val known = knownScreen || knownVoice
    val pauseOrResume = hasPauseAction || hasResumeAction
    val voiceControls = knownVoice && (hasRecordingAction || hasSaveAction && pauseOrResume)
    val reportedSession = status.lineSequence().any { it.statusLabel() in activeRecordingStatuses }
    val currentStatus = reportedSession || !mediaNotification && status.lineSequence().any { it.statusLabel() in audioRecordingLabels }
    val currentTitle = heading in activeRecordingStatuses || !mediaNotification && heading in audioRecordingLabels
    // When recording controls or a live status identify an active recording, the title can be any file name.
    val description = if (voiceControls || knownVoice && reportedSession) status else combined
    if (finishedWords.any { it in description }) return RecordingMatch(finished = true)
    val explicitActive = activeWords.any { it in combined } || heading in
        setOf("запись", "аудиозапись", "enregistrement", "rekaman", "録音", "녹음")
    val tapStop = recordWords && isStopRecordingAction(combined) &&
        listOf("tap", "touch", "нажм", "коснит", "tocar", "ketuk", "sentuh", "tekan", "appuyez").any { it in combined }
    // Recorder can use MediaStyle for its recording service as well as for playing saved files.
    // A media token is not a recording veto, and generic playback Pause/Stop is not recording evidence.
    val playback = (knownVoice || mediaNotification) && !voiceControls &&
        playbackWords.any { it in description } && !hasRecordingAction
    if (playback) return RecordingMatch(playback = true)
    val liveTitle = heading in liveTitles
    val liveStatus = if (mediaNotification) reportedSession || status.lineSequence().any { it.statusLabel() in liveTitles }
        else activeWords.any { it in status }
    val controls = hasStopAction || hasPauseAction || hasResumeAction
    val timing = hasChronometer || hasElapsedTime
    val ongoingEvidence = ongoing || foregroundService || controls || timing
    val audio = voiceWords.any { it in combined }
    val transfer = transferWords.any { it in description }
    if (!known && !transfer && (ongoing || foregroundService || controls || hasChronometer)) {
        val camera = !screen && (recordWords || timing) && (!hasProgress || hasChronometer || hasRecordingAction) &&
            isCameraPackage(pkg)
        if (camera || !screen && (!hasProgress || hasRecordingAction) && video && (!mediaNotification || hasRecordingAction)) {
            return RecordingMatch(ignoreNotification = true)
        }
    }

    // Recorder may expose only its current status and one action. A media title needs another live
    // signal because it can also be the name of a saved recording.
    val captureStatus = (currentStatus || currentTitle) && when {
        knownVoice -> !mediaNotification || !hasStopAction && ongoingEvidence
        knownScreen -> false
        audio -> ongoingEvidence && (!mediaNotification || hasRecordingAction || reportedSession && !hasStopAction)
        else -> !mediaNotification && timing && pauseOrResume
    }
    val voiceStatus = (liveTitle || liveStatus) && (!mediaNotification || trustedVoice && !hasStopAction)
    val confirmedCapture = voiceControls || captureStatus || !known && hasRecordingAction && timing || knownVoice &&
        (voiceStatus && (controls || timing) || !mediaNotification && timing && pauseOrResume)
    if (mediaNotification && !tapStop && !hasRecordingAction && !confirmedCapture && !(knownScreen && (liveTitle || liveStatus))) {
        return RecordingMatch(playback = true)
    }
    if (!ongoing && !foregroundService && !confirmedCapture && !(known && controls && (explicitActive || hasRecordingAction))) return RecordingMatch()
    if (!tapStop && (transfer ||
            hasProgress && (!known || !explicitActive && !hasChronometer && !hasPauseAction && !hasResumeAction))) return RecordingMatch()
    val recording = tapStop || confirmedCapture || known && (explicitActive || timing || controls) ||
        recordWords && controls || explicitActive && timing
    if (!recording) return RecordingMatch()
    val kind = when {
        knownScreen -> RecordingKind.SCREEN
        knownVoice -> RecordingKind.VOICE
        screen -> RecordingKind.SCREEN
        audio -> RecordingKind.VOICE
        else -> RecordingKind.GENERIC
    }
    return RecordingMatch(kind, tapStop, paused = hasResumeAction && !hasPauseAction ||
        listOf("paused", "пауза", "приостановлена", "приостановлено", "en pause", "dijeda").any { it in description } ||
        status.lineSequence().any { it.statusLabel() in pausedRecordingStatuses } ||
        !voiceControls && !currentStatus && heading.statusLabel() in pausedRecordingStatuses)
}
