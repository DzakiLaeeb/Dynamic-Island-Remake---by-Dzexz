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

internal const val PICKER_TICK_SAMPLE_RATE = 44_100
internal const val PICKER_TICK_IMPULSE_MS = 5
internal const val PICKER_TICK_LEAD_MS = 2
internal const val PICKER_TICK_TOTAL_MS = 60
internal const val PICKER_FEEDBACK_THROTTLE_MS = 30L
internal const val PICKER_MAJOR_THROTTLE_MS = 16L

/** Returns true for major 5-minute marks (5:00, 10:00, ...) or the zero boundary. */
internal fun isMajorTimerStep(seconds: Int): Boolean = seconds == 0 || (seconds % 300 == 0)

/** Throttles rapid scrubber ticks while still letting major 5-minute detents land cleanly. */
internal class PickerFeedbackThrottle(
    private val minIntervalMs: Long = PICKER_FEEDBACK_THROTTLE_MS,
    private val majorMinIntervalMs: Long = PICKER_MAJOR_THROTTLE_MS,
) {
    private var lastEmitMs: Long = Long.MIN_VALUE

    fun shouldEmit(nowUptimeMs: Long, major: Boolean = false): Boolean {
        val threshold = if (major) majorMinIntervalMs else minIntervalMs
        if (lastEmitMs != Long.MIN_VALUE && nowUptimeMs - lastEmitMs < threshold) {
            return false
        }
        lastEmitMs = nowUptimeMs
        return true
    }

    fun reset() {
        lastEmitMs = Long.MIN_VALUE
    }
}

/**
 * Generates a 16-bit mono PCM mechanical tick (~5 ms damped ~1480 Hz impulse after a 2 ms lead-in)
 * padded to ~60 ms so Android's static AudioTrack mixer never rejects or clips the short transient.
 */
internal fun generatePickerTickPcm(
    sampleRate: Int = PICKER_TICK_SAMPLE_RATE,
    impulseMs: Int = PICKER_TICK_IMPULSE_MS,
    totalMs: Int = PICKER_TICK_TOTAL_MS,
    minSamples: Int = 0,
    frequencyHz: Double = 1480.0,
    volume: Float = 0.42f,
): ShortArray {
    val leadSamples = (sampleRate * PICKER_TICK_LEAD_MS) / 1000
    val impulseSamples = ((sampleRate * impulseMs) / 1000).coerceAtLeast(1)
    val totalSamples = maxOf((sampleRate * totalMs) / 1000, leadSamples + impulseSamples, minSamples)
    val clampedVolume = volume.coerceIn(0f, 1f)
    val samples = ShortArray(totalSamples)
    val attackSec = 0.00018
    val decayTauSec = 0.0012
    val fadeOutSamples = (impulseSamples / 5).coerceAtLeast(4)
    for (i in 0 until impulseSamples) {
        val t = i.toDouble() / sampleRate
        val attack = (t / attackSec).coerceAtMost(1.0)
        val decay = exp(-t / decayTauSec)
        val tailFade = if (i >= impulseSamples - fadeOutSamples) {
            ((impulseSamples - 1 - i).toDouble() / fadeOutSamples).coerceIn(0.0, 1.0)
        } else {
            1.0
        }
        val carrier = sin(2.0 * PI * frequencyHz * t) +
            0.35 * sin(2.0 * PI * (frequencyHz * 2.12) * t) * exp(-t / 0.00048)
        val sample = (carrier / 1.35) * attack * decay * tailFade * clampedVolume * Short.MAX_VALUE
        samples[leadSamples + i] = sample.roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
    return samples
}

/**
 * Pre-built Taptic-style haptic driver designed for Android Accessibility overlay windows.
 * Uses Vibrator directly with [VibrationAttributes.USAGE_TOUCH] (API 33+) so background/overlay
 * vibrations are never silently dropped by Android 13–16's WindowManager/VibratorManager policy.
 */
internal class PickerHaptics(
    private val view: View,
    context: Context,
    private val enabled: Boolean,
) {
    private val vibrator: Vibrator? = if (enabled) {
        runCatching {
            val appCtx = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()?.takeIf { runCatching { it.hasVibrator() }.getOrDefault(false) }
    } else null

    private val minorEffect: VibrationEffect?
    private val majorEffect: VibrationEffect?

    private val touchAttributes: VibrationAttributes? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
    } else null

    private val legacyAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    init {
        val v = vibrator
        if (v == null) {
            minorEffect = null
            majorEffect = null
        } else {
            val usePrimitives = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching {
                v.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                )
            }.getOrDefault(false)

            if (usePrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                minorEffect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.85f)
                    .compose()
                majorEffect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                    .compose()
            } else if (runCatching { v.hasAmplitudeControl() }.getOrDefault(false)) {
                minorEffect = VibrationEffect.createOneShot(14L, 155)
                majorEffect = VibrationEffect.createOneShot(24L, 240)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                minorEffect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                majorEffect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            } else {
                minorEffect = VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                majorEffect = VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
        }
    }

    fun perform(major: Boolean) {
        if (!enabled) return
        val v = vibrator
        val effect = if (major) majorEffect else minorEffect
        if (v != null && effect != null) {
            val ok = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && touchAttributes != null) {
                    v.vibrate(effect, touchAttributes)
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(effect, legacyAudioAttributes)
                }
                true
            }.getOrDefault(false)
            if (ok) return
        }
        val primary = if (major) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
        val performed = runCatching {
            @Suppress("DEPRECATION")
            view.performHapticFeedback(primary, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }.getOrDefault(false)
        if (!performed && major) {
            runCatching {
                @Suppress("DEPRECATION")
                view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
                )
            }
        }
    }
}

@Composable
internal fun rememberPickerHaptics(): PickerHaptics {
    val view = LocalView.current
    val context = LocalContext.current
    val preview = LocalIslandPreview.current
    return remember(view, context, preview) {
        PickerHaptics(view, context, enabled = !preview)
    }
}

/**
 * Off-main-thread static [AudioTrack] tick player that respects system ringer mode
 * (only audible in [AudioManager.RINGER_MODE_NORMAL]) and cleans up cleanly on dispose.
 */
internal class PickerTickSound(context: Context?, enabled: Boolean) {
    private val audioManager: AudioManager? = if (enabled) {
        runCatching { context?.applicationContext?.getSystemService(AudioManager::class.java) }.getOrNull()
    } else null
    private val executor = if (enabled && audioManager != null) {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "picker-tick-audio").apply { isDaemon = true }
        }
    } else null
    private val released = AtomicBoolean(!enabled || audioManager == null)
    private val pending = AtomicBoolean(false)
    @Volatile
    private var nextMajor = false
    private var track: AudioTrack? = null

    init {
        executor?.execute {
            if (released.get()) return@execute
            runCatching {
                val minBytes = AudioTrack.getMinBufferSize(
                    PICKER_TICK_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(0)
                val pcm = generatePickerTickPcm(minSamples = (minBytes + 1) / 2)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(PICKER_TICK_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val candidate = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                if (candidate.state == AudioTrack.STATE_INITIALIZED) {
                    val written = candidate.write(pcm, 0, pcm.size)
                    if (written > 0) {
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

    fun playIfNormal(major: Boolean = false) {
        val exec = executor ?: return
        if (released.get()) return
        nextMajor = major
        if (!pending.compareAndSet(false, true)) return
        runCatching {
            exec.execute {
                pending.set(false)
                if (released.get()) return@execute
                val am = audioManager ?: return@execute
                if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@execute
                val isMajor = nextMajor
                val t = track
                val mediaVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1)
                if (t != null && t.state == AudioTrack.STATE_INITIALIZED && mediaVol > 0) {
                    runCatching {
                        if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            t.stop()
                        }
                        t.setVolume(if (isMajor) 1.0f else 0.72f)
                        t.reloadStaticData()
                        t.play()
                    }
                } else {
                    runCatching {
                        am.playSoundEffect(AudioManager.FX_KEY_CLICK, if (isMajor) 0.45f else 0.30f)
                    }
                }
            }
        }.onFailure {
            pending.set(false)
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
                    runCatching {
                        if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                    }
                    runCatching { t.release() }
                }
            }
        }
        runCatching { exec.shutdown() }
    }
}

@Composable
internal fun rememberPickerTickSound(): PickerTickSound {
    val context = LocalContext.current
    val preview = LocalIslandPreview.current
    val player = remember(context, preview) { PickerTickSound(context, enabled = !preview) }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    return player
}
