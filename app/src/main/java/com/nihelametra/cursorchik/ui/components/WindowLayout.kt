package com.nihelametra.cursorchik.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

@Composable
fun Modifier.widerDialog(): Modifier {
    val isLandscape = isWideScreen()
    return if (isLandscape) {
        this.fillMaxWidth(0.9f)
    } else {
        this
    }
}

@Composable
fun widerDialogProperties(): DialogProperties {
    return DialogProperties(usePlatformDefaultWidth = !isWideScreen())
}

@Composable
fun heightFraction(fraction: Float): Dp {
    require(fraction in 0f..1f)
    return with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() * fraction
    }
}

@Composable
fun isWideScreen(): Boolean {
    val size = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val width = with(density) { size.width.toDp() }
    val height = with(density) { size.height.toDp() }
    return width >= 600.dp || (width >= 480.dp && width > height)
}
