package com.akira.island.service

import org.junit.Assert.*
import org.junit.Test
import com.akira.island.core.RecordingKind

class RecordingNotificationsTest {
    @Test fun russianPauseIsNeverAStopAction() {
        assertTrue(isPauseRecordingAction("Приостановить запись"))
        assertFalse(isStopRecordingAction("Приостановить запись"))
        assertFalse(isFinishRecordingAction("com.google.android.apps.recorder", "Приостановить запись"))
        assertTrue(isStopRecordingAction("Остановить запись"))
    }
    @Test fun pixelRecorderMediaTokenDoesNotHideConfirmedLiveRecording() {
        assertEquals(RecordingKind.VOICE, classifyRecording("com.google.android.apps.recorder", "Recording", "00:12",
            false, false, hasElapsedTime = true, hasPauseAction = true, foregroundService = true, mediaNotification = true).kind)
        assertEquals(RecordingKind.VOICE, classifyRecording("com.google.android.apps.recorder", "Запись", "",
            false, false, hasPauseAction = true, mediaNotification = true).kind)
    }
    @Test fun pixelCurrentlyRecordingNeedsNoSaveButtonOrPersistentFlag() {
        val pkg = "com.google.android.apps.recorder"
        assertEquals(RecordingKind.VOICE, classifyRecording(pkg, "Currently recording", "00:07",
            false, false, hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).kind)
        assertEquals(RecordingKind.VOICE, classifyRecording(pkg, "Currently recording", "",
            false, false).kind)
        assertTrue(classifyRecording(pkg, "Listening exercise", "Currently recording\n00:07",
            false, false, hasElapsedTime = true, mediaNotification = true).recording)
        assertTrue(classifyRecording(pkg, "Currently recording • 00:07", "", false, false).recording)
    }
    @Test fun captureWorksForUnlistedRecorderPackagesAndExplicitAudioNotifications() {
        val oem = classifyRecording("com.vendor.voicerecorder", "Sprachrekorder", "00:07",
            false, false, hasElapsedTime = true, hasPauseAction = true)
        assertEquals(RecordingKind.VOICE, oem.kind)
        val thirdParty = classifyRecording("org.example.memo", "Memo", "Audio recording\n00:07",
            false, false, hasElapsedTime = true, hasPauseAction = true, hasRecordingAction = true, mediaNotification = true)
        assertEquals(RecordingKind.VOICE, thirdParty.kind)
        val generic = classifyRecording("org.example.memo", "Currently recording", "00:07",
            false, false, hasElapsedTime = true, hasPauseAction = true)
        assertEquals(RecordingKind.GENERIC, generic.kind)
        assertFalse(classifyRecording("org.example.memo", "Audio recording", "",
            false, false).recording)
        assertTrue(classifyRecording("org.example.music", "Audio recording", "00:07",
            true, false, hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).playback)
        assertFalse(isFinishRecordingAction("com.vendor.voicerecorder", "Save"))
    }
    @Test fun mediaDescriptionDoesNotTurnSavedAudioIntoCapture() {
        for (pkg in listOf("org.example.music", "com.google.android.apps.recorder")) {
            val saved = classifyRecording(pkg, "Interview", "Audio recording\n00:07", true, true,
                hasElapsedTime = true, hasPauseAction = true, mediaNotification = true)
            assertTrue(saved.playback)
            assertFalse(saved.recording)
        }
        assertTrue(classifyRecording("com.vendor.voicerecorder", "Recording", "00:07", true, false,
            hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).playback)
    }
    @Test fun cameraAndScreenEvidenceOverridesAnUnlistedRecorderPackageName() {
        val pkg = "com.vendor.camera.voicerecorder"
        assertTrue(isRecordingLayoutStatus("Screen recording"))
        assertTrue(isRecordingLayoutStatus("Recording video"))
        assertTrue(isRecordingLayoutStatus("Запись сохранена"))
        assertTrue(classifyRecording(pkg, "Recording video", "00:07", true, true).ignoreNotification)
        assertEquals(RecordingKind.SCREEN, classifyRecording(pkg, "Screen recording", "00:07", true, true).kind)
        assertEquals(RecordingKind.SCREEN, classifyRecording("com.vendor.voicerecorder", "Screen recording", "00:07", true, true).kind)
    }
    @Test fun savedRecorderPlaybackAndMusicAreNeverLiveCapture() {
        assertTrue(classifyRecording("com.google.android.apps.recorder", "Interview", "00:12",
            true, true, hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).playback)
        assertFalse(classifyRecording("com.google.android.apps.recorder", "Recording 12", "00:12",
            true, true, hasPauseAction = true, foregroundService = true, mediaNotification = true).recording)
        assertTrue(classifyRecording("com.google.android.apps.recorder", "Recording", "00:12",
            true, true, hasChronometer = true, hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).playback)
        assertFalse(classifyRecording("com.spotify.music", "Recording of the day", "00:12",
            true, true, hasPauseAction = true, mediaNotification = true).recording)
        assertFalse(classifyRecording("com.google.android.apps.recorder", "Playing recording", "00:12",
            true, true, hasPauseAction = true, foregroundService = true, mediaNotification = true).recording)
    }
    @Test fun liveRecorderSpecificActionsWorkWithoutPersistentNotificationFlags() {
        assertEquals(RecordingKind.VOICE, classifyRecording("com.google.android.apps.recorder", "Recorder", "",
            false, false, hasPauseAction = true, hasRecordingAction = true, mediaNotification = true).kind)
        assertFalse(classifyRecording("com.google.android.apps.recorder", "Recorder", "",
            false, false, hasPauseAction = true).recording)
    }
    @Test fun namedPixelRecordingWithPlainPauseAndSaveIsNotPlayback() {
        val recorder = "com.google.android.apps.recorder"
        val capture = classifyRecording(recorder, "Listening while paused", "", false, true,
            hasPauseAction = true, mediaNotification = true, hasSaveAction = true)
        assertEquals(RecordingKind.VOICE, capture.kind)
        assertFalse(capture.paused)
        assertTrue(classifyRecording(recorder, "Interview", "00:12", true, true,
            hasElapsedTime = true, hasPauseAction = true, mediaNotification = true).playback)
    }

    @Test fun knownRecorderWithTimeAndPauseDoesNotRequirePersistentFlags() {
        assertEquals(RecordingKind.VOICE, classifyRecording("com.sec.android.app.voicenote", "Voice Recorder", "00:12",
            false, false, hasElapsedTime = true, hasPauseAction = true).kind)
    }
    @Test fun recorderSaveIsAnExplicitFinishActionOnlyForTrustedRecorders() {
        assertTrue(isFinishRecordingAction("com.google.android.apps.recorder", "Сохранить"))
        assertTrue(isFinishRecordingAction("com.google.android.apps.recorder", "Save recording"))
        assertFalse(isFinishRecordingAction("example.files", "Save recording"))
        assertFalse(isFinishRecordingAction("com.google.android.apps.recorder", "Delete"))
        assertTrue(isSpecificRecordingAction("Pause recording"))
        assertFalse(isSpecificRecordingAction("Pause"))
    }
    @Test fun oemRecorderWithJustTimeAndPauseIsRecognized() {
        assertEquals(RecordingKind.VOICE, classifyRecording("com.sec.android.app.voicenote", "00:12", "", true, false,
            hasElapsedTime = true, hasPauseAction = true).kind)
        assertEquals(RecordingKind.VOICE, classifyRecording("com.miui.soundrecorder", "Диктофон", "00:12", false, false,
            hasElapsedTime = true, foregroundService = true).kind)
    }
    @Test fun cameraAndVideoCapturesAreExcludedWhileScreenRecordingRemainsSupported() {
        assertTrue(classifyRecording("com.sec.android.app.camera", "Recording video", "00:12", true, true).ignoreNotification)
        assertEquals(RecordingKind.SCREEN, classifyRecording("com.miui.screenrecorder", "Recording video", "00:12", true, true).kind)
        assertTrue(classifyRecording("example.capture", "Запись видео", "", true, true).ignoreNotification)
        assertTrue(classifyRecording("com.google.android.GoogleCamera", "Recording", "", true, false,
            hasChronometer = true).ignoreNotification)
        assertEquals(RecordingKind.SCREEN, classifyRecording("example.camera", "Screen recording", "00:12", true, true).kind)
        assertFalse(classifyRecording("example.download", "Downloading video recording", "", true, false,
            hasProgress = true).ignoreNotification)
        assertFalse(classifyRecording("example.camera", "Video recording.mp4", "35%", true, false,
            hasProgress = true).ignoreNotification)
    }
    @Test fun recorderPauseIsNotTreatedAsFinished() {
        val result = classifyRecording("com.google.android.apps.recorder", "Recording paused", "00:12", true, true, hasResumeAction = true)
        assertEquals(RecordingKind.VOICE, result.kind); assertTrue(result.paused)
    }
    @Test fun finishedRecordingsAndSavingWorkAreNotLiveRecording() {
        assertFalse(classifyRecording("com.miui.soundrecorder", "Recording saved", "00:12", true, true, hasElapsedTime = true).recording)
        assertFalse(classifyRecording("com.miui.screenrecorder", "Saving recording", "00:12", true, true, hasElapsedTime = true).recording)
        assertFalse(classifyRecording("com.android.camera", "Processing video", "", true, true, hasProgress = true).recording)
    }
    @Test fun systemUiTimersAndFileTransfersAreNotScreenRecordings() {
        assertFalse(classifyRecording("com.android.systemui", "Timer", "00:12", true, true, hasElapsedTime = true).recording)
        assertFalse(classifyRecording("com.miui.soundrecorder", "Uploading recording", "00:12", true, true, hasProgress = true).recording)
        assertFalse(classifyRecording("example.download", "Downloading video recording", "", true, true, hasProgress = true).recording)
    }
    @Test fun unknownRecorderUsesANeutralSymbolRatherThanGuessingAudio() {
        assertEquals(RecordingKind.GENERIC, classifyRecording("example.recorder", "Recording", "", true, true).kind)
        assertEquals(RecordingKind.VOICE, classifyRecording("example.recorder", "Audio recording", "00:12", true, false,
            hasElapsedTime = true).kind)
    }
    @Test fun tapToStopSystemRecorderNeedsNoActionButtons() {
        val match = classifyRecording("com.android.systemui", "Tap here to stop recording.", "00:01", true, false)
        assertTrue(match.recording); assertTrue(match.screen); assertTrue(match.stopOnTap)
    }
    @Test fun russianScreenRecordingIsDetected() {
        val match = classifyRecording("com.miui.screenrecorder", "Запись экрана", "Нажмите, чтобы остановить запись", true, false)
        assertTrue(match.screen); assertTrue(match.stopOnTap)
    }
    @Test fun aVoiceRecorderDoesNotHideTheScreen() {
        val match = classifyRecording("com.google.android.apps.recorder", "Recording", "00:12", true, true)
        assertTrue(match.recording); assertFalse(match.screen); assertFalse(match.stopOnTap)
    }
    @Test fun dismissedOrOrdinaryNotificationsCannotTriggerRecordingMode() {
        assertFalse(classifyRecording("com.android.systemui", "Recording saved", "Tap here to stop recording", false, false).recording)
        assertFalse(classifyRecording("com.example.player", "Record of the day", "", true, false).recording)
        assertFalse(classifyRecording("com.google.android.apps.maps", "Turn right", "Arrive 00:01", true, true).recording)
    }
    @Test fun knownRecorderWithLocalizedStopActionWorksWithoutEnglishText() {
        assertTrue(classifyRecording("com.oplus.screenrecorder", "正在录制", "", true, true).screen)
        assertTrue(isStopRecordingAction("Arrêter"))
    }
    @Test fun indonesianAndOemScreenRecordingAreDetected() {
        val sysUi = classifyRecording("com.android.systemui", "Merekam layar", "Ketuk untuk berhenti", true, false)
        assertTrue(sysUi.recording); assertTrue(sysUi.screen); assertTrue(sysUi.stopOnTap)
        val sentuh = classifyRecording("com.android.systemui", "Perekam layar", "Sentuh untuk menghentikan perekaman", true, false)
        assertTrue(sentuh.recording); assertTrue(sentuh.screen); assertTrue(sentuh.stopOnTap)
        val vivo = classifyRecording("com.vivo.screenrecorder", "Perekaman layar", "00:08", true, true)
        assertEquals(RecordingKind.SCREEN, vivo.kind)
    }
    @Test fun indonesianVoiceRecordingPhrasesAndGenericPillSuppressionWork() {
        val voice = classifyRecording("com.miui.soundrecorder", "Perekam Suara", "Sedang merekam suara", false, false)
        assertEquals(RecordingKind.VOICE, voice.kind)
        val bare = classifyRecording("com.coloros.soundrecorder", "Perekam Suara", "Menyiapkan...", false, false)
        assertFalse(bare.recording)
        assertTrue(shouldSuppressGenericRecorderPill(
            pkg = "com.coloros.soundrecorder",
            title = "Perekam Suara",
            text = "Menyiapkan...",
            ongoing = false,
            foregroundService = false,
            isMedia = false,
            hasProgress = false,
            match = bare,
        ))
        val saved = classifyRecording("com.coloros.soundrecorder", "Rekaman tersimpan", "00:15", false, false)
        assertTrue(saved.finished)
        assertFalse(shouldSuppressGenericRecorderPill(
            pkg = "com.coloros.soundrecorder",
            title = "Rekaman tersimpan",
            text = "00:15",
            ongoing = false,
            foregroundService = false,
            isMedia = false,
            hasProgress = false,
            match = saved,
        ))
        assertFalse(shouldSuppressGenericRecorderPill(
            pkg = "com.android.systemui",
            title = "USB debugging connected",
            text = "Tap to turn off",
            ongoing = true,
            foregroundService = false,
            isMedia = false,
            hasProgress = false,
            match = RecordingMatch(),
        ))
    }

    @Test fun xiaomiIndonesianRecorderActiveAndPausedStatusesAreDetected() {
        val active = classifyRecording("com.miui.soundrecorder", "Perekam", "Merekam", true, false,
            hasChronometer = true, hasPauseAction = true)
        assertEquals(RecordingKind.VOICE, active.kind)
        assertFalse(active.paused)

        val paused = classifyRecording("com.miui.soundrecorder", "Perekam", "Rekaman Dijeda", true, false,
            hasResumeAction = true)
        assertEquals(RecordingKind.VOICE, paused.kind)
        assertTrue(paused.paused)
    }

    @Test fun voiceRecorderSuppressesAutoRingerNoticesDuringRecordingAndRecentTransition() {
        val voice = com.akira.island.core.ChronoInfo(
            key = "voice-key",
            pkg = "com.miui.soundrecorder",
            title = "Perekam",
            icon = null,
            base = 1_000L,
            countDown = false,
            postTime = 1_000L,
            recordingKind = RecordingKind.VOICE,
        )
        val screen = voice.copy(key = "screen-key", pkg = "com.miui.screenrecorder", recordingKind = RecordingKind.SCREEN)

        assertTrue(shouldSuppressVoiceRecorderRingerNotice(
            chrono = mapOf(voice.key to voice),
            lastVoiceTransitionAtMs = 0L,
            nowElapsedMs = 10_000L,
            nowWallMs = 5_000L,
        ))
        assertTrue(shouldSuppressVoiceRecorderRingerNotice(
            chrono = emptyMap(),
            lastVoiceTransitionAtMs = 9_000L,
            nowElapsedMs = 10_500L,
            nowWallMs = 5_000L,
        ))
        assertTrue(shouldSuppressVoiceRecorderRingerNotice(
            chrono = emptyMap(),
            lastVoiceTransitionAtMs = 0L,
            nowElapsedMs = 10_000L,
            foregroundPackage = "com.miui.soundrecorder",
            nowWallMs = 5_000L,
        ))
        assertFalse(shouldSuppressVoiceRecorderRingerNotice(
            chrono = mapOf(screen.key to screen),
            lastVoiceTransitionAtMs = 5_000L,
            nowElapsedMs = 10_000L,
            foregroundPackage = "com.android.launcher",
            nowWallMs = 5_000L,
        ))
        assertNotEquals(
            com.akira.island.island.Act.ChronoA(screen).id,
            com.akira.island.island.Act.ChronoA(voice).id,
        )
    }

    @Test fun screenRecordingStopWordsAndRemoteCandidatesMatchWithoutFalsePositives() {
        assertTrue(isStopRecordingAction("Akhiri"))
        assertTrue(isStopRecordingAction("Matikan"))
        assertTrue(isStopRecordingAction("Turn off"))
        assertTrue(isStopRecordingAction("End"))
        assertTrue(isStopRecordingAction("End recording"))
        assertFalse(isStopRecordingAction("Sending"))
        assertFalse(isStopRecordingAction("Second"))
        assertFalse(isStopRecordingAction("Suspend"))

        assertTrue(isRemoteStopCandidate("btn stop record"))
        assertTrue(isRemoteStopCandidate("btn end"))
        assertTrue(isRemoteStopCandidate("Akhiri perekaman"))
        assertFalse(isRemoteStopCandidate("btn pause"))
        assertFalse(isRemoteStopCandidate(""))

        assertTrue(isRemoteNonStopButton("btn pause"))
        assertTrue(isRemoteNonStopButton("ic mic"))
        assertFalse(isRemoteNonStopButton("btn stop"))
    }
}
