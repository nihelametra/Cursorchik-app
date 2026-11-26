package com.nihelametra.cursorchik.interaction

import org.junit.Assert.assertEquals
import org.junit.Test

class PointerSmoothingTest {
    @Test fun noMovementProducesNoStep() {
        assertStep(0f, 0f, emptyList(), 10f)
        assertStep(0f, 0f, listOf(20f to 40f), 10f)
        assertStep(0f, 0f, listOf(20f to 40f, 20f to 40f), 10f)
    }

    @Test fun smallMovementKeepsTheExistingDamping() {
        // With a delta of 3, the denominator is 15 - 3 = 12.
        assertStep(0.25f, -0.25f, listOf(10f to 10f, 13f to 7f), 10f)
    }

    @Test fun largeMovementUsesTheConfiguredMinimumDamping() {
        assertStep(3f, -2f, listOf(0f to 0f, 30f to -20f), 10f)
        assertStep(6f, -4f, listOf(0f to 0f, 30f to -20f), 5f)
    }

    @Test fun pathReturningToItsStartHasNoNetStep() {
        assertStep(0f, 0f, listOf(0f to 0f, 30f to -40f, 0f to 0f), 10f)
    }

    @Test fun intermediateSamplesPreserveNetDisplacement() {
        assertStep(3f, -2f, listOf(0f to 0f, 5f to -3f, 30f to -20f), 10f)
    }

    private fun assertStep(x: Float, y: Float, samples: List<Pair<Float, Float>>, smoothness: Float) {
        val result = calculateAverageStep(samples, smoothness)
        assertEquals(x, result.first, 0.00001f)
        assertEquals(y, result.second, 0.00001f)
    }
}
