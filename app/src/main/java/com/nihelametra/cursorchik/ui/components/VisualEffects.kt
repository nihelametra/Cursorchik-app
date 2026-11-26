package com.nihelametra.cursorchik.ui.components

import android.os.Build
import androidx.compose.animation.core.EaseOutExpo
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.SettingsActivity
import com.nihelametra.cursorchik.ui.settings.ActionsDialogMenu

fun Modifier.gradientOverlay(
    topHeight: Dp = 16.dp,
    bottomHeight: Dp = 16.dp,
    scrollState: ScrollState? = null,
    overlayColor: Color? = null,
    steepness: Float = 0.0f
): Modifier {
    val startFadeOffset = steepness.coerceIn(0f, 1f)
    val fadeColor = overlayColor ?: Color.Black
    val blendMode = if (overlayColor == null) BlendMode.DstOut else BlendMode.SrcOver
    // Isolate the content so the fade reveals the artwork behind it.
    val layer = if (overlayColor == null) {
        graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    } else {
        this
    }

    return layer.drawWithContent {
        drawContent()

        val topPx = topHeight.toPx().coerceAtMost(size.height)
        val bottomPx = bottomHeight.toPx().coerceAtMost(size.height)

        val canScroll = scrollState == null || scrollState.maxValue > 0
        val showTop = canScroll && (scrollState == null || scrollState.value > 0)
        val showBottom = canScroll && (scrollState == null || (scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue))

        if (showTop && topPx > 0) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to fadeColor,
                    startFadeOffset to fadeColor,
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = topPx
                ),
                size = Size(size.width, topPx),
                blendMode = blendMode,
            )
        }

        if (showBottom && bottomPx > 0) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    (1f - startFadeOffset) to fadeColor,
                    1f to fadeColor,
                    startY = size.height - bottomPx,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - bottomPx),
                size = Size(size.width, bottomPx),
                blendMode = blendMode,
            )
        }
    }
}

/**
 * CompositionLocal that broadcasts whether any modal bottom sheet in the
 * composition tree is currently open. Owners (SettingsActivity) provide a
 * MutableState<Boolean>; leaf composables (ActionsDialogMenu) mutate it.
 */
val LocalModalSheetVisible = compositionLocalOf { mutableStateOf(false) }

/**
 * Applies a blur effect (Android 12+) or a dim fallback (Android 11 and below)
 * to the receiver when [enabled] is true. The radius/alpha animates smoothly.
 *
 * Uses different durations for the enter and exit transitions so the backdrop
 * de-blurs quickly when the sheet starts dismissing (preventing the blur from
 * lingering after the sheet is visually gone) and fades in slightly slower
 * to match the sheet's enter animation.
 *
 * @param enabled whether the backdrop should be blurred/dimmed
 * @param radius blur radius in dp (Android 12+); ignored on older APIs
 * @param fallbackAlpha alpha of the dim scrim on devices without blur support
 * @param enterDurationMillis duration of the blur-in animation
 * @param exitDurationMillis duration of the blur-out animation (should be
 *   shorter than the sheet's exit duration so the blur clears first)
 */
@Composable
fun Modifier.backdropBlur(
    enabled: Boolean,
    radius: Dp = 24.dp,
    fallbackAlpha: Float = 0.2f,
    enterDurationMillis: Int = 400,
    exitDurationMillis: Int = 200
): Modifier {
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val targetRadius = if (enabled && supportsBlur) radius else 0.dp
    val targetAlpha = if (enabled && !supportsBlur) fallbackAlpha else 0f

    val blurInSpec = remember {
        keyframes<Dp> {
            durationMillis = 400
            radius.at(250).using(EaseOutExpo)
        }
    }
    val blurOutSpec = remember {
        keyframes<Dp> {
            durationMillis = 400
            0.dp.at(250).using(EaseOutExpo)
        }
    }

    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = if (targetRadius > 0.dp) blurInSpec else blurOutSpec,
        label = "BackdropBlurRadius"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(
            durationMillis = if (targetAlpha > 0f) enterDurationMillis else exitDurationMillis
        ),
        label = "BackdropScrimAlpha"
    )

    return this
        .then(if (supportsBlur) Modifier.blur(animatedRadius) else Modifier)
        .then(
            if (!supportsBlur && animatedAlpha > 0f) {
                Modifier.drawBehind { drawRect(Color.Black.copy(alpha = animatedAlpha)) }
            } else {
                Modifier
            }
        )
}
