package com.nihelametra.cursorchik.interaction

import kotlin.math.abs

// Keep these decisions independent of Android so they can run in local unit tests.
internal fun isInsideViewport(x: Float, y: Float, width: Int, height: Int): Boolean =
    x > 0 && x < width && y > 0 && y < height

internal fun requiresDrag(fromX: Float, fromY: Float, toX: Float, toY: Float): Boolean =
    abs(toX - fromX) > 10f || abs(toY - fromY) > 10f

internal enum class QuickActionRegion { ABOVE_LEFT, ABOVE_RIGHT, BELOW_LEFT, BELOW_RIGHT }

internal fun quickActionRegion(
    x: Float, y: Float, width: Int, height: Int, pointerSize: Float
): QuickActionRegion? {
    // Match the service's integer midpoint and strict boundary comparisons.
    val left = x < width / 2
    return when {
        y < -pointerSize -> if (left) QuickActionRegion.ABOVE_LEFT else QuickActionRegion.ABOVE_RIGHT
        y > height + pointerSize -> if (left) QuickActionRegion.BELOW_LEFT else QuickActionRegion.BELOW_RIGHT
        else -> null
    }
}

internal fun shouldShowTriggers(
    triggersEnabled: Boolean,
    interactive: Boolean,
    excluded: Boolean,
    keyboardOpen: Boolean,
    useWithKeyboard: Boolean
): Boolean = triggersEnabled && interactive && !excluded && (!keyboardOpen || useWithKeyboard)

// Tokens prevent a completed gesture from reviving a session after it was dismissed.
internal class MultiTapSession {
    private enum class Gesture { TAP, LONG_TAP_OR_DRAG }

    var active = false
        private set
    private var pendingGesture: Gesture? = null
    private var generation = 0L
    val actionPending: Boolean get() = pendingGesture != null
    val longGesturePending: Boolean get() = pendingGesture == Gesture.LONG_TAP_OR_DRAG

    fun beginAction(longGesture: Boolean = false): Long {
        active = true
        pendingGesture = if (longGesture) Gesture.LONG_TAP_OR_DRAG else Gesture.TAP
        return ++generation
    }

    fun isActionPending(token: Long): Boolean = active && actionPending && token == generation

    fun completeAction(token: Long): Boolean {
        if (!isActionPending(token)) return false
        pendingGesture = null
        return true
    }

    fun clear() {
        active = false
        pendingGesture = null
        generation++
    }
}

internal const val LONG_PRESS_REPLAY_DURATION_MS = 1000L
internal const val DRAG_MOVEMENT_DURATION_MS = 500L

// Only the endpoints are needed to replay an armed drag as a straight line.
internal data class DragPoint(val x: Float, val y: Float)
internal data class DragReplay(val start: DragPoint, val end: DragPoint) {
    val durationMs: Long get() = DRAG_MOVEMENT_DURATION_MS
}

internal class ArmedDrag {
    private var start: DragPoint? = null
    private var end: DragPoint? = null

    fun begin(x: Float, y: Float) {
        clear()
        start = DragPoint(x, y)
    }

    fun record(x: Float, y: Float) {
        val start = start ?: return
        if (!requiresDrag(start.x, start.y, x, y) && end == null) return
        end = DragPoint(x, y)
    }

    fun replay(): DragReplay? {
        val start = start ?: return null
        val end = end ?: return null
        // A path that returns to its start has no straight-line movement to replay.
        if (!requiresDrag(start.x, start.y, end.x, end.y)) return null
        return DragReplay(start, end)
    }

    fun clear() {
        start = null
        end = null
    }
}
