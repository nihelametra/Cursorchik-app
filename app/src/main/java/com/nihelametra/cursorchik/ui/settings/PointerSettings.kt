@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.HowToUseActivity
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.interaction.MAX_SMOOTHNESS
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.SettingsCard
import com.nihelametra.cursorchik.ui.components.adaptiveContentPadding
import com.nihelametra.cursorchik.ui.components.appSegmentedButtonColors
import com.nihelametra.cursorchik.ui.components.appTonalButtonColors
import com.nihelametra.cursorchik.ui.components.settingsContentInsets
import com.nihelametra.cursorchik.ui.tutorial.TutorialLesson
import kotlinx.coroutines.launch

@Composable
fun CursorSettings(scrollState: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pointerType = remember { mutableIntStateOf(SettingsState.pointerStyle.value) }
    val options = listOf(stringResource(R.string.circle), stringResource(R.string.arrow))
    val contentInsets = settingsContentInsets()
    val topPadding = contentInsets.calculateTopPadding()
    val bottomPadding = contentInsets.calculateBottomPadding()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .adaptiveContentPadding()
    ) {
        Spacer(Modifier.height(topPadding))
        SettingsCard(position = CardPosition.Top) {
            Text(stringResource(R.string.tap_mode))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                val modes = listOf(
                    stringResource(R.string.single_tap_mode_label),
                    stringResource(R.string.multi_tap_mode_label)
                )
                modes.forEachIndexed { index, label ->
                    val multiTap = index == 1
                    SegmentedButton(
                        colors = appSegmentedButtonColors(),
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        selected = SettingsState.multiTapMode.value == multiTap,
                        onClick = {
                            SettingsState.multiTapMode.value = multiTap
                            ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                            scope.launch {
                                SettingsRepository.write(context, SettingsKeys.MULTI_TAP_MODE, multiTap)
                            }
                        }
                    ) {
                        Text(label)
                    }
                }
            }
            AnimatedContent(
                targetState = SettingsState.multiTapMode.value,
                modifier = Modifier.padding(top = 8.dp),
                transitionSpec = {
                    (fadeIn(tween(180, delayMillis = 90)) togetherWith fadeOut(tween(90)))
                        .using(SizeTransform { _, _ -> tween(270, easing = EaseOutCubic) })
                },
                label = "TapModeExplanation"
            ) { multiTap ->
                Text(
                    text = stringResource(
                        if (multiTap) R.string.multi_tap_mode_info
                        else R.string.single_tap_mode_info
                    ),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            AnimatedVisibility(
                visible = SettingsState.multiTapMode.value,
                enter = expandVertically(
                    animationSpec = tween(270, easing = EaseOutCubic),
                    expandFrom = Alignment.Top
                ) + fadeIn(tween(180, delayMillis = 90)),
                exit = shrinkVertically(
                    animationSpec = tween(270, easing = EaseOutCubic),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(tween(180))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(context, HowToUseActivity::class.java).apply {
                                putExtra(HowToUseActivity.EXTRA_INITIAL_PAGE, TutorialLesson.MultiTap.ordinal)
                                putExtra(HowToUseActivity.EXTRA_LOCK_PAGE, true)
                            }
                            context.startActivity(intent)
                        },
                        colors = appTonalButtonColors(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(stringResource(R.string.how_it_works))
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = SettingsState.multiTapMode.value,
            enter = expandVertically(
                animationSpec = tween(270, easing = EaseOutCubic),
                expandFrom = Alignment.Top
            ) + fadeIn(tween(180, delayMillis = 90)),
            exit = shrinkVertically(
                animationSpec = tween(270, easing = EaseOutCubic),
                shrinkTowards = Alignment.Top
            ) + fadeOut(tween(180))
        ) {
            SettingSlider(
                key = SettingsKeys.MULTI_TAP_TIMEOUT,
                title = stringResource(R.string.multi_tap_timeout),
                info = if (SettingsState.multiTapTimeout.floatValue == 0f) {
                    stringResource(R.string.multi_tap_timeout_disabled)
                } else {
                    stringResource(R.string.multi_tap_timeout_seconds, SettingsState.multiTapTimeout.floatValue.toInt())
                },
                range = 0f..10f,
                steps = 9,
                default = SettingsState.multiTapTimeout.floatValue,
                enabled = SettingsState.multiTapMode.value,
                updateImmediately = true,
                position = CardPosition.Middle,
                action = { SettingsState.multiTapTimeout.floatValue = it },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                },
            )
        }
        SettingsCard(position = CardPosition.Middle) {
            Text(stringResource(R.string.style))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                options.forEachIndexed { index, label ->
                    SegmentedButton(
                        colors = appSegmentedButtonColors(),
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        onClick = {
                            pointerType.intValue = index
                            SettingsState.pointerStyle.value = index
                            scope.launch {
                                SettingsRepository.write(context, SettingsKeys.POINTER_STYLE, index)
                            }
                        },
                        selected = index == pointerType.intValue,
                    ) {
                        Text(label)
                    }
                }
            }
        }
        SettingSwitch(
            default = SettingsState.invertPointerColors.value,
            key = SettingsKeys.INVERT_POINTER_COLORS,
            title = stringResource(R.string.invert_pointer_colors),
            info = stringResource(R.string.invert_pointer_colors_info),
            position = CardPosition.Middle,
            action = { SettingsState.invertPointerColors.value = it },
        )
        SettingSlider(
            key = SettingsKeys.POINTER_SIZE,
            title = stringResource(R.string.size),
            range = 100f..200f,
            steps = 8,
            default = SettingsState.pointerSize.floatValue,
            position = CardPosition.Middle,
            action = { SettingsState.pointerSize.floatValue = it },
        )

        SettingSlider(
            key = SettingsKeys.POINTER_ACCELERATION,
            title = stringResource(R.string.acceleration),
            range = 2f..10f,
            steps = 8,
            default = SettingsState.pointerAcceleration.floatValue,
            position = CardPosition.Middle,
            action = {
                SettingsState.pointerAcceleration.floatValue = it
            },
        )

        SettingSlider(
            key = SettingsKeys.POINTER_SMOOTHNESS,
            title = stringResource(R.string.smoothness),
            range = 4f..MAX_SMOOTHNESS,
            steps = 8,
            default = SettingsState.pointerSmoothness.floatValue,
            position = CardPosition.Middle,
            action = {
                SettingsState.pointerSmoothness.floatValue = it
            },
        )

        SettingSlider(
            key = SettingsKeys.LONG_TAP_DELAY,
            title = stringResource(R.string.long_tap_delay),
            range = 200f..1000f,
            steps = 8,
            default = SettingsState.longTapDelay.floatValue,
            position = CardPosition.Bottom,
            action = {
                SettingsState.longTapDelay.floatValue = it
            },
        )
        Spacer(Modifier.height(bottomPadding))
    }
}
