package com.nihelametra.cursorchik.interaction


import org.junit.Assert.assertEquals
import org.junit.Test

class TriggerHeightTest {
    @Test fun defaultPortraitHeightIsLimitedOnLowDensityTablet() {
        assertEquals(200f, constrainTriggerHeight(500f, 1f), 0f)
    }

    @Test fun legacySavedHeightIsLimitedAtCurrentDensity() {
        assertEquals(300f, constrainTriggerHeight(1200f, 1.5f), 0f)
        assertEquals(400f, constrainTriggerHeight(1200f, 2f), 0f)
    }

    @Test fun heightWithinGestureBudgetIsPreserved() {
        assertEquals(250f, constrainTriggerHeight(250f, 1.5f), 0f)
        assertEquals(500f, constrainTriggerHeight(500f, 3f), 0f)
    }

    @Test fun heightIsReevaluatedWhenDisplayDensityChanges() {
        assertEquals(500f, constrainTriggerHeight(500f, 3f), 0f)
        assertEquals(200f, constrainTriggerHeight(500f, 1f), 0f)
    }
}
