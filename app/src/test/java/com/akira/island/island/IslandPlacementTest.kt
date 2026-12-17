package com.akira.island.island

import com.akira.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.unit.dp
import com.akira.island.core.BatteryInfo

class IslandPlacementTest {
    @Test fun idleAndActiveCapsulesUseTheirOwnHeightWhenPlacingTheSecondActivity() {
        val settings = IslandSettings(fineHeight = 287, activeExtra = 12)
        assertEquals(28.7f, compactCapsuleHeight(Act.Idle, settings).value, 0.001f)
        assertEquals(40.7f, compactCapsuleHeight(Act.ChargingA(BatteryInfo(75)), settings).value, 0.001f)
    }

    @Test fun twoActivityPairCentersCombinedFootprintOnScreen() {
        val rightBubble = islandPlacement(400, 128, 128, 32, 38, 12, 0, left = false)
        assertEquals(200 - 19, rightBubble.bodyX + 128 / 2)
        assertEquals(400, rightBubble.bodyX + rightBubble.bubbleX + 32)

        val leftBubble = islandPlacement(400, 128, 128, 32, 38, 12, 0, left = true)
        assertEquals(200 + 19, leftBubble.bodyX + 128 / 2)
        assertEquals(400, leftBubble.bubbleX + leftBubble.bodyX + 128)
    }

    @Test fun expandingOverTheBubbleKeepsItsAnchorOnEitherSide() {
        val shift = 38 / 2
        for (left in listOf(false, true)) {
            val compact = islandPlacement(400, 128, 128, 32, 38, 12, 0, left)
            for (w in listOf(130, 168, 234, 380, 420, 365)) {
                val frame = islandPlacement(400, w, 128, 32, 38, 12, 0, left)
                assertEquals(compact.bubbleX, frame.bubbleX)
                if (w <= 400 - 2 * (12 + shift)) {
                    val expectedCenter = if (left) 200 + shift else 200 - shift
                    assertEquals(expectedCenter, frame.bodyX + w / 2)
                } else if (w <= 400 - 24) {
                    assertTrue(frame.bodyX >= 12)
                    assertTrue(frame.bodyX + w <= 388)
                }
            }
        }
    }

    @Test fun offsetLeavesRoomForTheBubbleAndNegativeSpringOvershootIsClamped() {
        val right = islandPlacement(400, 120, 120, 32, 38, 12, 400, false)
        assertEquals(388, right.bubbleX + 32)
        val left = islandPlacement(400, 120, 120, 32, 38, 12, -400, true)
        assertEquals(12, left.bubbleX)
        assertEquals(islandPlacement(400, 360, 120, 32, 0, 12, 0, true),
            islandPlacement(400, 360, 120, 32, -7, 12, 0, true))
    }

    @Test fun reservedBubbleSpaceKeepsLongTrackLabelsAndBothBubblePositionsOnScreen() {
        val width = 360
        val pad = 12
        val bubble = 37
        val slot = bubble + 6
        val shift = slot / 2
        val body = islandBodyWidthLimit(width, pad, slot)
        for (left in listOf(false, true)) {
            val result = islandPlacement(width, body, body, bubble, slot, pad, 0, left)
            val expectedCenter = if (left) width / 2 + shift else width / 2 - shift
            assertEquals(expectedCenter, result.bodyX + body / 2)
            assertTrue(result.bodyX >= pad)
            assertTrue(result.bodyX + body <= width - pad)
            assertTrue(result.bubbleX >= pad)
            assertTrue(result.bubbleX + bubble <= width - pad)
        }
    }

    @Test fun expandedPlacementIsOptInAndLeavesCompactIdleAtTheCamera() {
        val normal = IslandSettings()
        val below = normal.copy(expandBelowStatusBar = true)
        assertFalse(shouldDropBelowStatusBar(Act.Idle, true, normal))
        assertFalse(shouldDropBelowStatusBar(Act.Idle, false, below))
        assertTrue(shouldDropBelowStatusBar(Act.Idle, true, below))
    }

    @Test fun splitActivityUsesSlimmerConfigurableWidth() {
        val settings = IslandSettings(width = 104, activeWidth = 80, splitActiveWidth = 24, cameraGap = 34)
        assertEquals(80.dp, effectiveActiveWidthDp(settings, split = false))
        assertEquals(24.dp, effectiveActiveWidthDp(settings, split = true))
        assertEquals(184.dp, singleSidePillWidth(settings, 34.dp, split = false))
        assertEquals(128.dp, singleSidePillWidth(settings, 34.dp, split = true))
        val zeroSplit = settings.copy(splitActiveWidth = 0)
        assertEquals(104.dp, singleSidePillWidth(zeroSplit, 34.dp, split = true))
        assertEquals(52.dp, effectiveActiveWidthDp(settings, split = false, splitProgress = 0.5f))
        assertEquals(156.dp, singleSidePillWidth(settings, 34.dp, split = false, splitProgress = 0.5f))
    }

    @Test fun lockPillHasStandaloneCompactWidthIndependentOfActivityWidths() {
        val base = IslandSettings(width = 104, height = 31, activeExtra = 6, activeWidth = 40, splitActiveWidth = 24, cameraGap = 34)
        val wideActivity = base.copy(activeWidth = 90, splitActiveWidth = 10)
        val activeH = IosCompactHeight
        val glyph = (activeH * 0.54f).coerceAtLeast(18.dp)
        assertEquals(130.dp, lockPillWidth(base, activeH, glyph, 34.dp))
        assertEquals(130.dp, lockPillWidth(wideActivity, activeH, glyph, 34.dp))
    }

    @Test fun dualPlacementFlanksCenteredMainCapsuleSymmetricallyForThreeActivities() {
        val dual = dualIslandPlacement(
            width = 400,
            body = 140,
            compact = 140,
            rightBubble = 42,
            rightSlot = 48,
            rightProgress = 1f,
            leftBubble = 36,
            leftSlot = 42,
            leftProgress = 1f,
            pad = 12,
            offset = 0,
        )
        // Main capsule remains centered at width / 2 (200px) when both sides have active bubbles.
        assertEquals(200, dual.bodyX + 140 / 2)
        assertEquals(130 + 140 + 6, dual.rightBubbleX)
        assertEquals(130 - 6 - 36, dual.leftBubbleX)

        // When only one bubble is active, dualIslandPlacement matches islandPlacement shift behavior.
        val rightOnly = dualIslandPlacement(
            width = 400,
            body = 128,
            compact = 128,
            rightBubble = 32,
            rightSlot = 38,
            rightProgress = 1f,
            leftBubble = 0,
            leftSlot = 0,
            leftProgress = 0f,
            pad = 12,
            offset = 0,
        )
        val legacyRight = islandPlacement(400, 128, 128, 32, 38, 12, 0, left = false)
        assertEquals(legacyRight.bodyX, rightOnly.bodyX)
        assertEquals(legacyRight.bubbleX, rightOnly.rightBubbleX)
    }

    @Test fun threeActivityLayoutUsesDedicatedWidthAndOvalBubbleMultiplier() {
        val settings = IslandSettings(width = 104, activeWidth = 80, splitActiveWidth = 24, threeActiveWidth = 12, cameraGap = 34)
        assertEquals(12.dp, effectiveActiveWidthDp(settings, split = true, dualSplit = true))
        assertEquals(18.dp, effectiveActiveWidthDp(settings, split = true, dualSplit = false, dualProgress = 0.5f))
        assertEquals(116.dp, singleSidePillWidth(settings, 34.dp, split = true, dualSplit = true))
        assertEquals(122.dp, singleSidePillWidth(settings, 34.dp, split = true, dualSplit = false, dualProgress = 0.5f))
        assertEquals(40.dp, bubbleWidthFor(40.dp, oval = false))
        assertEquals(48.8f, bubbleWidthFor(40.dp, oval = true).value, 0.001f)
    }

    @Test fun twoActivityHorizontalOffsetShiftsMainCapsuleAndBubbleTogetherWithConstantGap() {
        val base = islandPlacement(400, 128, 128, 32, 38, 12, offset = 0, left = false)
        val shiftedRight = islandPlacement(400, 128, 128, 32, 38, 12, offset = 18, left = false)
        val shiftedLeft = islandPlacement(400, 128, 128, 32, 38, 12, offset = -18, left = false)

        assertEquals(base.bodyX + 18, shiftedRight.bodyX)
        assertEquals(base.bubbleX + 18, shiftedRight.bubbleX)
        assertEquals(base.bodyX - 18, shiftedLeft.bodyX)
        assertEquals(base.bubbleX - 18, shiftedLeft.bubbleX)

        val baseGap = base.bubbleX - (base.bodyX + 128)
        val rightGap = shiftedRight.bubbleX - (shiftedRight.bodyX + 128)
        val leftGap = shiftedLeft.bubbleX - (shiftedLeft.bodyX + 128)
        assertEquals(6, baseGap)
        assertEquals(baseGap, rightGap)
        assertEquals(baseGap, leftGap)

        assertEquals(0, IslandSettings().splitOffsetXDp)
        assertEquals(0, IslandSettings().splitLeftWidth)
    }

    @Test fun twoActivityLeftExtensionStretchesLeftWhileAnchoringRightEdgeAndBubble() {
        val base = dualIslandPlacement(
            width = 400,
            body = 128,
            compact = 128,
            rightBubble = 32,
            rightSlot = 38,
            rightProgress = 1f,
            leftBubble = 0,
            leftSlot = 0,
            leftProgress = 0f,
            pad = 12,
            offset = 0,
            leftExtra = 0,
        )
        val extended = dualIslandPlacement(
            width = 400,
            body = 168,
            compact = 168,
            rightBubble = 32,
            rightSlot = 38,
            rightProgress = 1f,
            leftBubble = 0,
            leftSlot = 0,
            leftProgress = 0f,
            pad = 12,
            offset = 0,
            leftExtra = 40,
        )

        assertEquals(base.bodyX - 40, extended.bodyX)
        assertEquals(base.bodyX + 128, extended.bodyX + 168)
        assertEquals(base.rightBubbleX, extended.rightBubbleX)

        val settings = IslandSettings(width = 104, activeWidth = 80, splitActiveWidth = 24, splitLeftWidth = 40, threeActiveWidth = 12, cameraGap = 34)
        assertEquals(0.dp, effectiveSplitLeftWidthDp(settings, split = false))
        assertEquals(40.dp, effectiveSplitLeftWidthDp(settings, split = true))
        assertEquals(0.dp, effectiveSplitLeftWidthDp(settings, split = true, dualSplit = true))
        assertEquals(64.dp, effectiveActiveWidthDp(settings, split = true))
        assertEquals(168.dp, singleSidePillWidth(settings, 34.dp, split = true))
    }
}
