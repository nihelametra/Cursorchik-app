package com.nihelametra.cursorchik.interaction

import kotlin.math.abs

internal const val MAX_SMOOTHNESS = 15F

internal fun calculateAverageStep(steps: List<Pair<Float, Float>>, smoothness: Float): Pair<Float, Float> {
    var totalDeltaX = 0f
    var totalDeltaY = 0f

    for (i in 1 until steps.size) {
        val deltaX = steps[i].first - steps[i - 1].first
        val deltaY = steps[i].second - steps[i - 1].second
        totalDeltaX += deltaX
        totalDeltaY += deltaY
    }

    val avgDeltaX = totalDeltaX / (MAX_SMOOTHNESS - abs(totalDeltaX)).coerceIn(smoothness, MAX_SMOOTHNESS)
    val avgDeltaY = totalDeltaY / (MAX_SMOOTHNESS - abs(totalDeltaY)).coerceIn(smoothness, MAX_SMOOTHNESS)
    return Pair(avgDeltaX, avgDeltaY)
}
