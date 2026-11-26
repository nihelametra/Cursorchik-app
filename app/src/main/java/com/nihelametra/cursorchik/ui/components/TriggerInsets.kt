package com.nihelametra.cursorchik.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.settings.MAX_TRIGGERS_WIDTH

@Composable
fun Modifier.universalTriggerPadding(
    start: Boolean = true,
    end: Boolean = true
): Modifier {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()

    val triggerPadding = with(density) { MAX_TRIGGERS_WIDTH.toDp() + 4.dp }

    val startPadding = maxOf(safeDrawing.calculateStartPadding(layoutDirection) + 10.dp, triggerPadding)
    val endPadding = maxOf(safeDrawing.calculateEndPadding(layoutDirection) + 10.dp, triggerPadding)

    val unifiedPadding = maxOf(startPadding, endPadding)

    return this.padding(
        start = if (start) unifiedPadding else 0.dp,
        end = if (end) unifiedPadding else 0.dp
    )
}
