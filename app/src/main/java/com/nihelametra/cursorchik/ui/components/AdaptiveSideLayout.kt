package com.nihelametra.cursorchik.ui.components

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import kotlin.math.abs
import kotlin.math.roundToInt

private val LocalAdaptiveContent = compositionLocalOf { false }

/** The outer layout owns edge clearance; settings pages keep their portrait padding. */
@Composable
fun Modifier.adaptiveContentPadding(): Modifier =
    if (LocalAdaptiveContent.current) this else universalTriggerPadding()

/** Adaptive screens already apply these insets around both content and rail. */
@Composable
fun settingsContentInsets(): PaddingValues =
    if (LocalAdaptiveContent.current) PaddingValues(32.dp)
    else WindowInsets.safeDrawing.asPaddingValues()

/**
 * Positions intact content and rail blocks using physical coordinates. Neither layout direction
 * nor the composition order changes when switching sides, preserving controls and scroll state.
 * Callers apply system insets and trigger clearance to the outer modifier, once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSideLayout(
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = 400.dp,
    navigationRail: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(context) {
        SettingsRepository.read(context, SettingsKeys.LAYOUT_ON_RIGHT, false).collect {
            SettingsState.layoutOnRight.value = it
        }
    }
    val onRight = SettingsState.layoutOnRight.value
    val adaptive = isWideScreen()
    val sideTransition = updateTransition(onRight, label = "LayoutSide")
    val controlsProgress = sideTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 420, easing = EaseOutCubic) },
        label = "ControlsSlide"
    ) { if (it) 1f else 0f }
    val railProgress = sideTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 300, easing = EaseOutCubic) },
        label = "RailSlide"
    ) { if (it) 1f else 0f }
    val magnetProgress = sideTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 360, easing = LinearEasing) },
        label = "MagnetSide"
    ) { if (it) 1f else 0f }
    CompositionLocalProvider(LocalAdaptiveContent provides adaptive) {
        Layout(
            modifier = modifier,
            content = {
                Box(Modifier.fillMaxSize(), content = content)
                if (adaptive && navigationRail != null) Box { navigationRail() }
                if (adaptive) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text(stringResource(if (onRight) R.string.move_layout_left else R.string.move_layout_right)) } },
                        state = rememberTooltipState()
                    ) {
                        FilledTonalIconButton(
                            colors = appTonalIconButtonColors().copy(
                                containerColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                contentColor = settingsSurfaceColor(),
                            ),
                            modifier = Modifier.size(48.dp).graphicsLayer {
                                // Shrink on the old edge, change edges at zero scale, then grow.
                                val scale = FastOutSlowInEasing.transform(abs(2f * magnetProgress.value - 1f))
                                scaleX = scale
                                scaleY = scale
                            },
                            onClick = {
                                val newSide = !SettingsState.layoutOnRight.value
                                SettingsRepository.setLayoutOnRight(context, newSide)
                            }
                        ) {
                            Icon(
                                painterResource(R.drawable.magnet),
                                modifier = Modifier.graphicsLayer {
                                    // The opening faces inward; rotate while hidden at the side change.
                                    rotationZ = if (magnetProgress.value >= 0.5f) 90f else -90f
                                },
                                contentDescription = stringResource(
                                    if (onRight) R.string.move_layout_left else R.string.move_layout_right
                                )
                            )
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val gap = 12.dp.roundToPx()
            val button = if (adaptive) measurables.last().measure(
                Constraints.fixed(48.dp.roundToPx(), 48.dp.roundToPx())
            ) else null
            val rail = if (adaptive && navigationRail != null) measurables[1].measure(
                Constraints(maxWidth = 96.dp.roundToPx(), maxHeight = height)
            ) else null
            val railSpace = rail?.let { it.width + gap } ?: 0
            val buttonSpace = button?.let { it.width + gap } ?: 0
            val contentWidth = if (adaptive) {
                minOf(contentMaxWidth.roundToPx(), (width - railSpace - buttonSpace).coerceAtLeast(0))
            } else width
            val body = measurables.first().measure(Constraints.fixed(contentWidth, height))
            layout(width, height) {
                val bodyStart = railSpace
                val bodyEnd = width - contentWidth - railSpace
                val bodyX = if (adaptive) {
                    (bodyStart + (bodyEnd - bodyStart) * controlsProgress.value).roundToInt()
                } else 0
                body.place(bodyX, 0)
                rail?.place(
                    ((width - rail.width) * railProgress.value).roundToInt(),
                    ((height - rail.height) / 2).coerceAtLeast(0)
                )
                button?.place(
                    if (magnetProgress.value >= 0.5f) 0 else width - button.width,
                    ((height - button.height) / 2).coerceAtLeast(0)
                )
            }
        }
    }
}
