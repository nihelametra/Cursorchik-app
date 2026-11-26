package com.nihelametra.cursorchik.interaction


// Android's gesture exclusion budget is a vertical total of 200 dp per screen edge.
const val MAX_TRIGGER_HEIGHT_DP = 200f

/** Preferences use pixels; cap both saved values and defaults using the current density. */
fun constrainTriggerHeight(heightPixels: Float, density: Float): Float =
    heightPixels.coerceIn(1f, (MAX_TRIGGER_HEIGHT_DP * density).coerceAtLeast(1f))
