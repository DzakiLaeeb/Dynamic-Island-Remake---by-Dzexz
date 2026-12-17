package com.akira.island.island

import com.akira.island.core.Tints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PickerFeedbackAndTimerIconTest {
    @Test
    fun tickSoundBufferHasSafeStaticPaddingAndCrispDampedImpulse() {
        val pcm = generatePickerTickPcm()
        assertEquals(2646, pcm.size)

        val leadSamples = (PICKER_TICK_SAMPLE_RATE * PICKER_TICK_LEAD_MS) / 1000
        val impulseSamples = (PICKER_TICK_SAMPLE_RATE * PICKER_TICK_IMPULSE_MS) / 1000
        assertEquals(0, pcm.take(leadSamples).maxOf { abs(it.toInt()) })

        val impulse = pcm.slice(leadSamples until leadSamples + impulseSamples)
        val peak = impulse.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible non-zero tick impulse, got peak=$peak", peak > 4_000)
        assertTrue("Expected refined volume <= 50% full scale, got peak=$peak", peak <= (Short.MAX_VALUE * 0.50).toInt())

        val impulseTailPeak = impulse.takeLast(8).maxOf { abs(it.toInt()) }
        assertTrue("Expected smooth exponential decay at impulse end", impulseTailPeak < peak / 4)
        assertEquals(0, pcm.drop(leadSamples + impulseSamples).maxOf { abs(it.toInt()) })

        val larger = generatePickerTickPcm(minSamples = 4096)
        assertEquals(4096, larger.size)
    }

    @Test
    fun majorTimerStepsHighlightZeroAndFiveMinuteMarksOnly() {
        assertTrue(isMajorTimerStep(0))
        assertTrue(isMajorTimerStep(5 * 60))
        assertTrue(isMajorTimerStep(10 * 60))
        assertTrue(isMajorTimerStep(15 * 60))
        assertTrue(isMajorTimerStep(60 * 60))

        assertFalse(isMajorTimerStep(15))
        assertFalse(isMajorTimerStep(60))
        assertFalse(isMajorTimerStep(2 * 60))
        assertFalse(isMajorTimerStep(4 * 60))
        assertFalse(isMajorTimerStep(5 * 60 + 15))
    }

    @Test
    fun feedbackThrottleDropsBurstsFasterThanMinimumIntervalAndPrioritizesMajorMarks() {
        val throttle = PickerFeedbackThrottle(minIntervalMs = 30L, majorMinIntervalMs = 16L)
        assertTrue(throttle.shouldEmit(1_000L, major = false))
        assertFalse(throttle.shouldEmit(1_010L, major = false))
        assertFalse(throttle.shouldEmit(1_029L, major = false))
        assertTrue(throttle.shouldEmit(1_030L, major = false))
        assertFalse(throttle.shouldEmit(1_045L, major = true))
        assertTrue(throttle.shouldEmit(1_046L, major = true))
    }

    @Test
    fun timerTintColorSwitchesToRedAtOrBelowTenSecondsUnlessRinging() {
        assertEquals(Tints.Orange, timerTintColor(leftMs = 60_000L, ringing = false))
        assertEquals(Tints.Orange, timerTintColor(leftMs = 10_001L, ringing = false))
        assertEquals(Tints.Red, timerTintColor(leftMs = 10_000L, ringing = false))
        assertEquals(Tints.Red, timerTintColor(leftMs = 3_500L, ringing = false))
        assertEquals(Tints.Red, timerTintColor(leftMs = 0L, ringing = false))
        assertEquals(Tints.Orange, timerTintColor(leftMs = 0L, ringing = true))
    }
}
