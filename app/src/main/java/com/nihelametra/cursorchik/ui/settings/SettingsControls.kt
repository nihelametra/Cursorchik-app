@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.SettingsCard
import kotlinx.coroutines.launch

@Composable
fun SettingSwitch(
    default: Boolean,
    key: Preferences.Key<Boolean>,
    title: String,
    info: String? = null,
    position: CardPosition = CardPosition.Single,
    action: (v: Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val state = rememberSaveable { mutableStateOf(default) }
    val scope = rememberCoroutineScope()

    SettingsCard(
        position = position,
        onClick = {
            state.value = !state.value
            scope.launch {
                action(state.value)
                SettingsRepository.write(context, key, state.value)
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                info?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
            }
            Switch(
                checked = state.value,
                onCheckedChange = null
            )
        }
    }
}


/**
 * Draws a rect with four independent corner radii using Path + arcTo.
 * Used instead of drawRoundRect so adjacent segments can have different
 * corner sizes (e.g. the active track is pill-shaped on the outside
 * and small on the inside that meets the thumb gap).
 */
private fun DrawScope.drawRoundedSegment(
    color: Color,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    topStart: Float,
    topEnd: Float,
    bottomEnd: Float,
    bottomStart: Float,
) {
    // Clamp every radius so it never exceeds half the smaller side,
    // otherwise arcTo would receive a negative rect and throw.
    val maxR = (minOf(right - left, bottom - top) / 2f).coerceAtLeast(0f)
    val ts = topStart.coerceIn(0f, maxR)
    val te = topEnd.coerceIn(0f, maxR)
    val be = bottomEnd.coerceIn(0f, maxR)
    val bs = bottomStart.coerceIn(0f, maxR)

    val path = Path().apply {
        // Start just past the top-left arc, on the top edge.
        moveTo(left + ts, top)
        // Top edge to top-right arc start.
        lineTo(right - te, top)
        // Top-right corner.
        arcTo(
            rect = Rect(right - 2f * te, top, right, top + 2f * te),
            startAngleDegrees = 270f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
        // Right edge.
        lineTo(right, bottom - be)
        // Bottom-right corner.
        arcTo(
            rect = Rect(right - 2f * be, bottom - 2f * be, right, bottom),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
        // Bottom edge.
        lineTo(left + bs, bottom)
        // Bottom-left corner.
        arcTo(
            rect = Rect(left, bottom - 2f * bs, left + 2f * bs, bottom),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
        // Left edge.
        lineTo(left, top + ts)
        // Top-left corner.
        arcTo(
            rect = Rect(left, top, left + 2f * ts, top + 2f * ts),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
        close()
    }
    drawPath(path = path, color = color)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingSlider(
    key: Preferences.Key<Float>,
    title: String,
    info: String? = null,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    default: Float,
    enabled: Boolean = true,
    updateImmediately: Boolean = false,
    position: CardPosition = CardPosition.Single,
    action: (v: Float) -> Unit = {},
    endAction: (v: Float) -> Unit = {}
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    var targetValue by rememberSaveable { mutableFloatStateOf(default) }

    val animatedValue by animateFloatAsState(
        targetValue = targetValue,
        animationSpec = if (isDragged || updateImmediately) snap() else tween(durationMillis = 400, easing = EaseOutCubic),
        label = "SliderAnimation"
    )

    LaunchedEffect(animatedValue) {
        if (!isDragged && !updateImmediately) {
            action(animatedValue)
            if (animatedValue == targetValue) {
                SettingsRepository.writeAsync(context, key, targetValue)
                endAction(targetValue)
            }
        }
    }

    SettingsCard(position = position) {
        Text(text = title)
        info?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
        Row(
            modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {

                Slider(
                    value = if (updateImmediately) targetValue else animatedValue,
                    valueRange = range,
                    enabled = enabled,
                    steps = steps,
                    interactionSource = interactionSource,
                    onValueChange = { value ->
                        targetValue = value
                        if (isDragged || updateImmediately) {
                            action(value)
                        }
                    },
                    onValueChangeFinished = {
                        SettingsRepository.writeAsync(context, key, targetValue)
                        endAction(targetValue)
                    },
                )
            }
        }
    }
}
