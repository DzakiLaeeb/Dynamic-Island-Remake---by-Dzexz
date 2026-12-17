package com.akira.island.island

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

internal const val SIRI_CHIME_SAMPLE_RATE = 44_100
internal const val SIRI_CHIME_DURATION_MS = 130

/**
 * Generates a soft, airy 2-tone rising Siri summon chime (~130 ms, B4 -> E5) as 16-bit mono PCM.
 * Padded cleanly to at least [minSamples] so Android's static AudioTrack plays reliably without clipping.
 */
internal fun generateSiriChimePcm(
    sampleRate: Int = SIRI_CHIME_SAMPLE_RATE,
    durationMs: Int = SIRI_CHIME_DURATION_MS,
    minSamples: Int = 0,
    volume: Float = 0.34f,
): ShortArray {
    val leadSamples = (sampleRate * 4) / 1000
    val bodySamples = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
    val totalSamples = maxOf(leadSamples + bodySamples + (sampleRate * 16) / 1000, minSamples)
    val clampedVol = volume.coerceIn(0f, 1f)
    val samples = ShortArray(totalSamples)

    // Note 1: B4 (~493.88 Hz) 0..64ms; Note 2: E5 (~659.25 Hz) 52..130ms (gentle overlap like iOS Siri)
    val f1 = 493.88
    val f2 = 659.25
    val note2StartSec = 0.052
    val totalSec = bodySamples.toDouble() / sampleRate

    for (i in 0 until bodySamples) {
        val t = i.toDouble() / sampleRate
        var mix = 0.0

        // First warm bell note
        if (t < 0.088) {
            val env1 = (t / 0.008).coerceAtMost(1.0) * exp(-t / 0.030)
            val tone1 = sin(2.0 * PI * f1 * t) + 0.22 * sin(2.0 * PI * (f1 * 2.0) * t) * exp(-t / 0.015)
            mix += (tone1 / 1.22) * env1 * 0.85
        }

        // Second higher airy note
        if (t >= note2StartSec) {
            val t2 = t - note2StartSec
            val env2 = (t2 / 0.009).coerceAtMost(1.0) * exp(-t2 / 0.042)
            val tone2 = sin(2.0 * PI * f2 * t2) + 0.26 * sin(2.0 * PI * (f2 * 2.0) * t2) * exp(-t2 / 0.018)
            mix += (tone2 / 1.26) * env2 * 1.0
        }

        // Smooth end fade so tail hits exact zero
        val remain = totalSec - t
        val endFade = if (remain < 0.014) (remain / 0.014).coerceIn(0.0, 1.0) else 1.0
        val value = (mix.coerceIn(-1.0, 1.0)) * endFade * clampedVol * Short.MAX_VALUE
        samples[leadSamples + i] = value.roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
    return samples
}

/**
 * Premium summon feedback when Siri enters LISTENING:
 * - Soft double-tap haptic via Vibrator (API 33+ USAGE_TOUCH so Accessibility overlays always vibrate)
 * - Soft 2-tone rising chime via AudioTrack (only when ringerMode == RINGER_MODE_NORMAL)
 */
internal class SiriSummonFeedback(
    private val view: View,
    context: Context,
    enabled: Boolean,
) {
    private val appCtx = context.applicationContext
    private val vibrator: Vibrator? = if (enabled) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()?.takeIf { runCatching { it.hasVibrator() }.getOrDefault(false) }
    } else null

    private val touchAttributes: VibrationAttributes? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
    } else null

    private val legacyAudioAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val summonEffect: VibrationEffect? = run {
        val v = vibrator ?: return@run null
        val supportsPrimitives = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching {
            v.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK,
            )
        }.getOrDefault(false)
        when {
            supportsPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 44)
                    .compose()
            }
            runCatching { v.hasAmplitudeControl() }.getOrDefault(false) -> {
                VibrationEffect.createWaveform(longArrayOf(0L, 14L, 44L, 20L), intArrayOf(0, 145, 0, 215), -1)
            }
            else -> {
                VibrationEffect.createWaveform(longArrayOf(0L, 14L, 44L, 18L), -1)
            }
        }
    }

    private val audioManager: AudioManager? = if (enabled) {
        runCatching { appCtx.getSystemService(AudioManager::class.java) }.getOrNull()
    } else null

    private val executor = if (enabled && audioManager != null) {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "siri-chime-audio").apply { isDaemon = true }
        }
    } else null

    private val released = AtomicBoolean(!enabled || audioManager == null)
    private var track: AudioTrack? = null

    init {
        executor?.execute {
            if (released.get()) return@execute
            runCatching {
                val minBytes = AudioTrack.getMinBufferSize(
                    SIRI_CHIME_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(0)
                val pcm = generateSiriChimePcm(minSamples = (minBytes + 1) / 2)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SIRI_CHIME_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val candidate = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                if (candidate.state == AudioTrack.STATE_INITIALIZED) {
                    if (candidate.write(pcm, 0, pcm.size) > 0) {
                        track = candidate
                    } else {
                        runCatching { candidate.release() }
                    }
                } else {
                    runCatching { candidate.release() }
                }
            }
        }
    }

    fun trigger(hapticsEnabled: Boolean) {
        if (hapticsEnabled) {
            performHaptic()
        }
        playChimeIfNormal()
    }

    private fun performHaptic() {
        val v = vibrator
        val effect = summonEffect
        if (v != null && effect != null) {
            val ok = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && touchAttributes != null) {
                    v.vibrate(effect, touchAttributes)
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(effect, legacyAudioAttrs)
                }
                true
            }.getOrDefault(false)
            if (ok) return
        }
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        runCatching {
            @Suppress("DEPRECATION")
            view.performHapticFeedback(flag, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
    }

    private fun playChimeIfNormal() {
        val exec = executor ?: return
        if (released.get()) return
        runCatching {
            exec.execute {
                if (released.get()) return@execute
                val am = audioManager ?: return@execute
                if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@execute
                val t = track ?: return@execute
                if (t.state != AudioTrack.STATE_INITIALIZED) return@execute
                runCatching {
                    if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                    t.setVolume(0.85f)
                    t.reloadStaticData()
                    t.play()
                }
            }
        }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        val exec = executor ?: return
        runCatching {
            exec.execute {
                val t = track
                track = null
                if (t != null) {
                    runCatching { if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop() }
                    runCatching { t.release() }
                }
            }
        }
        runCatching { exec.shutdown() }
    }
}

@Composable
internal fun rememberSiriSummonFeedback(): SiriSummonFeedback {
    val view = LocalView.current
    val context = LocalContext.current
    val preview = LocalIslandPreview.current
    val feedback = remember(view, context, preview) {
        SiriSummonFeedback(view, context, enabled = !preview)
    }
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }
    return feedback
}
