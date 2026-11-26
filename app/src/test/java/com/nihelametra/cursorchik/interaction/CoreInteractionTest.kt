package com.nihelametra.cursorchik.interaction


import org.junit.Assert.*
import org.junit.Test

class CoreInteractionTest {
    @Test fun tapCoordinatesMustBeStrictlyInsideTheScreen() {
        assertTrue(isInsideViewport(1f, 1f, 400, 800))
        assertTrue(isInsideViewport(399f, 799f, 400, 800))
        for ((x, y) in listOf(0f to 400f, 400f to 400f, 200f to 0f, 200f to 800f,
            -1f to 400f, 401f to 400f, 200f to -1f, 200f to 801f)) {
            assertFalse("($x, $y)", isInsideViewport(x, y, 400, 800))
        }
    }

    @Test fun longTapAllowsSmallMovementWithoutBecomingADrag() {
        assertFalse(requiresDrag(100f, 100f, 100f, 100f))
        assertFalse(requiresDrag(100f, 100f, 110f, 90f))
    }

    @Test fun dragStartsBeyondThresholdInEitherDirectionOnEitherAxis() {
        for ((x, y) in listOf(111f to 100f, 89f to 100f, 100f to 111f, 100f to 89f)) {
            assertTrue(requiresDrag(100f, 100f, x, y))
        }
    }

    @Test fun quickActionsMapAllFourRegions() {
        assertEquals(QuickActionRegion.ABOVE_LEFT, region(199f, -21f))
        assertEquals(QuickActionRegion.ABOVE_RIGHT, region(200f, -21f))
        assertEquals(QuickActionRegion.BELOW_LEFT, region(199f, 821f))
        assertEquals(QuickActionRegion.BELOW_RIGHT, region(200f, 821f))
    }

    @Test fun quickActionsRespectPointerSizeBufferAndIgnoreSideOnlyCrossing() {
        for ((x, y) in listOf(100f to -20f, 100f to 820f, 100f to 400f,
            -30f to 400f, 430f to 400f)) {
            assertNull(region(x, y))
        }
    }

    @Test fun quickActionsUseCurrentScreenDimensions() {
        assertEquals(QuickActionRegion.BELOW_LEFT, quickActionRegion(300f, 421f, 800, 400, 20f))
        assertNull(quickActionRegion(300f, 421f, 400, 800, 20f))
    }

    @Test fun exclusionsOverrideKeyboardCompatibility() {
        for (keyboard in listOf(false, true)) for (compatible in listOf(false, true)) {
            assertFalse(shouldShowTriggers(true, true, true, keyboard, compatible))
        }
    }

    @Test fun keyboardHidesTriggersOnlyWhenCompatibilityIsDisabled() {
        assertFalse(shouldShowTriggers(true, true, false, true, false))
        assertTrue(shouldShowTriggers(true, true, false, true, true))
        assertTrue(shouldShowTriggers(true, true, false, false, false))
        assertTrue(shouldShowTriggers(true, true, false, false, true))
    }

    @Test fun disabledTriggersAndScreenOffAlwaysHideTriggers() {
        assertFalse(shouldShowTriggers(false, true, false, false, true))
        assertFalse(shouldShowTriggers(true, false, false, false, true))
    }

    @Test fun multiTapWaitsForEachActionBeforeAcceptingAnotherSwipe() {
        val session = MultiTapSession()
        assertFalse(session.active)
        val first = session.beginAction()
        assertTrue(session.active)
        assertTrue(session.actionPending)
        assertTrue(session.completeAction(first))
        assertTrue(session.active)
        assertFalse(session.actionPending)
        val next = session.beginAction()
        assertFalse(session.completeAction(first))
        assertTrue(session.actionPending)
        assertTrue(session.completeAction(next))
        assertFalse(session.completeAction(next))
    }

    @Test fun dismissedMultiTapCannotBeRestoredByAnOldGestureCallback() {
        val session = MultiTapSession()
        val token = session.beginAction()
        session.clear()
        assertFalse(session.active)
        assertFalse(session.actionPending)
        assertFalse(session.completeAction(token))
        val next = session.beginAction()
        assertFalse(session.completeAction(token))
        assertTrue(session.completeAction(next))
    }

    @Test fun onlyTheCurrentUnfinishedMultiTapActionIsPending() {
        val session = MultiTapSession()
        val first = session.beginAction()
        assertTrue(session.isActionPending(first))
        session.clear()
        assertFalse(session.isActionPending(first))
        val next = session.beginAction()
        assertFalse(session.isActionPending(first))
        assertTrue(session.isActionPending(next))
        assertTrue(session.completeAction(next))
        assertFalse(session.isActionPending(next))
    }

    @Test fun multiTapShowsWaitingOnlyForTheCurrentLongGesture() {
        val session = MultiTapSession()
        val tap = session.beginAction()
        assertFalse(session.longGesturePending)
        assertTrue(session.completeAction(tap))

        val longGesture = session.beginAction(longGesture = true)
        assertTrue(session.longGesturePending)
        assertFalse(session.completeAction(tap))
        assertTrue(session.longGesturePending)
        assertTrue(session.completeAction(longGesture))
        assertFalse(session.longGesturePending)

        session.beginAction(longGesture = true)
        session.clear()
        assertFalse(session.longGesturePending)
    }

    @Test fun armedDragIgnoresJitterAndKeepsOnlyTheFinalEndpoint() {
        val drag = ArmedDrag()
        drag.begin(100f, 100f)
        drag.record(110f, 90f)
        assertNull(drag.replay())
        drag.record(120f, 100f)
        drag.record(150f, 100f)
        val replay = drag.replay()!!
        assertEquals(DragPoint(100f, 100f), replay.start)
        assertEquals(DragPoint(150f, 100f), replay.end)
    }

    @Test fun curvedMovementReplaysOnlyTheStartAndEnd() {
        val drag = ArmedDrag()
        drag.begin(100f, 100f)
        drag.record(150f, 100f)
        drag.record(150f, 150f)
        drag.record(100f, 150f)
        val replay = drag.replay()!!
        assertEquals(DragPoint(100f, 100f), replay.start)
        assertEquals(DragPoint(100f, 150f), replay.end)
        drag.clear()
        assertNull(drag.replay())
        assertEquals(DragPoint(100f, 150f), replay.end) // A dispatched snapshot survives cleanup.
    }

    @Test fun returningToTheStartHasNoStraightDragToReplay() {
        val drag = ArmedDrag()
        drag.begin(100f, 100f)
        drag.record(150f, 100f)
        drag.record(100f, 100f)
        assertNull(drag.replay())
    }

    @Test fun dragDurationIsFixedForShortAndLongDistances() {
        val drag = ArmedDrag()
        drag.begin(100f, 100f)
        drag.record(112f, 100f)
        val shortDrag = drag.replay()!!
        drag.begin(100f, 100f)
        drag.record(900f, 700f)
        val longDrag = drag.replay()!!
        assertEquals(500L, shortDrag.durationMs)
        assertEquals(shortDrag.durationMs, longDrag.durationMs)
    }

    @Test fun aNewHoldDiscardsTheOldEndpoints() {
        val drag = ArmedDrag()
        drag.begin(100f, 100f)
        drag.record(120f, 100f)
        assertNotNull(drag.replay())
        drag.begin(200f, 200f)
        assertNull(drag.replay())
    }

    private fun region(x: Float, y: Float) = quickActionRegion(x, y, 400, 800, 20f)
}
