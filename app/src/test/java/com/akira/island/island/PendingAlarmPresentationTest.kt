package com.akira.island.island

import androidx.compose.ui.graphics.Color
import com.akira.island.core.AlarmInfo
import com.akira.island.core.CallInfo
import com.akira.island.core.MediaInfo
import com.akira.island.core.TimerState
import org.junit.Assert.*
import org.junit.Test

class PendingAlarmPresentationTest {
    private val alarm = Act.AlarmA(AlarmInfo(123456L, null, null))
    private val other = Act.InboxA(emptyList())
    private val media = Act.MediaA(
        MediaInfo(
            key = "m1",
            pkg = "m",
            title = "Song",
            artist = "Artist",
            album = null,
            art = null,
            accent = Color.White,
            durationMs = 180_000L,
            positionMs = 0L,
            positionTime = 0L,
            speed = 1f,
            playing = true,
            canSeek = true,
        )
    )
    private val timer = Act.TimerA(TimerState(totalMs = 60_000L, endAt = 60_000L))
    private val ringingTimer = Act.TimerA(TimerState(totalMs = 60_000L, endAt = 0L, ringing = true))
    private val incomingCall = Act.CallA(
        CallInfo(
            key = "c1",
            pkg = "phone",
            name = "Alice",
            avatar = null,
            incoming = true,
            base = 0L,
            postTime = 0L,
            answer = null,
            decline = null,
            hangUp = null,
            open = null,
        )
    )

    @Test fun alarmAloneLeavesTheCapsuleIdleAndUsesTheBubble() {
        assertEquals(Act.Idle, primaryWithPendingAlarm(listOf(alarm), false, null))
        assertEquals(alarm, secondaryWithPendingAlarm(listOf(alarm), Act.Idle))
        assertNull(tertiaryWithPendingAlarm(listOf(alarm), Act.Idle, alarm))
    }
    @Test fun explicitAlarmSelectionOpensItsCardUntilCollapse() {
        assertEquals(alarm, primaryWithPendingAlarm(listOf(alarm), true, "alarm"))
        assertEquals(Act.Idle, primaryWithPendingAlarm(listOf(alarm), false, "alarm"))
        assertEquals(Act.Idle, primaryWithPendingAlarm(listOf(alarm), true, "idle"))
    }
    @Test fun otherActivitiesKeepTheirPriorityAndAreNotDuplicated() {
        assertEquals(other, primaryWithPendingAlarm(listOf(alarm, other), false, null))
        assertEquals(alarm, secondaryWithPendingAlarm(listOf(alarm, other), other))
        assertNull(secondaryWithPendingAlarm(listOf(other), other))
    }
    @Test fun noAlarmPreservesTheExistingFallback() {
        assertEquals(Act.Idle, primaryWithPendingAlarm(emptyList(), false, null))
        assertEquals(other, primaryWithPendingAlarm(listOf(other), false, null))
        assertEquals(other, secondaryWithPendingAlarm(listOf(alarm, other), alarm))
    }

    @Test fun queueOrderPreservesRelativeOrderAndAppendsNewIds() {
        val initial = reconcileActivityOrder(emptyList(), listOf(media.id, timer.id, other.id))
        assertEquals(listOf(media.id, timer.id, other.id), initial)

        val droppedMiddle = reconcileActivityOrder(initial, listOf(media.id, other.id))
        assertEquals(listOf(media.id, other.id), droppedMiddle)

        val reAdded = reconcileActivityOrder(droppedMiddle, listOf(timer.id, media.id, other.id))
        assertEquals(listOf(media.id, other.id, timer.id), reAdded)
    }

    @Test fun urgentActivitiesJumpToFrontOfQueue() {
        val base = listOf(media.id, other.id)
        val withCall = reconcileActivityOrder(base, listOf(media.id, other.id, incomingCall.id), urgentFrontId = incomingCall.id)
        assertEquals(listOf(incomingCall.id, media.id, other.id), withCall)

        val withRing = reconcileActivityOrder(base, listOf(media.id, other.id, ringingTimer.id), urgentFrontId = ringingTimer.id)
        assertEquals(listOf(ringingTimer.id, media.id, other.id), withRing)
    }

    @Test fun swapAndCycleOrderRotateAndSwapActivities() {
        val activeIds = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), swapActivityOrder(activeIds, activeIds, 0, 1))
        assertEquals(listOf("c", "b", "a"), swapActivityOrder(activeIds, activeIds, 0, 2))
        assertEquals(listOf("b", "c", "a"), cycleActivityOrder(activeIds, activeIds))
    }

    @Test fun tertiaryWithPendingAlarmPicksThirdDistinctActivity() {
        val acts = listOf(media, timer, other)
        assertEquals(other, tertiaryWithPendingAlarm(acts, media, timer))
        assertNull(tertiaryWithPendingAlarm(listOf(media, timer), media, timer))
        assertNull(tertiaryWithPendingAlarm(listOf(alarm, media), media, alarm))
    }
}

