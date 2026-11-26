@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import android.util.TypedValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.interaction.MAX_TRIGGER_HEIGHT_DP
import com.nihelametra.cursorchik.platform.getDisplayMetrics
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.settings.MAX_TRIGGERS_WIDTH
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.adaptiveContentPadding
import com.nihelametra.cursorchik.ui.components.settingsContentInsets

@Composable
fun TriggersSettings(isWidescreen: Boolean, scrollState: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current
    val maxHeight = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        MAX_TRIGGER_HEIGHT_DP,
        context.resources.displayMetrics
    )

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
        if (isWidescreen) {
            SettingSlider(
                key = SettingsKeys.TRIGGER_LANDSCAPE_POSITION,
                title = stringResource(R.string.triggers_landscape_position),
                default = SettingsState.triggerLandscapePosition.floatValue,
                range = 0f..context.getDisplayMetrics().heightPixels.toFloat() - SettingsState.triggerLandscapeHeight.floatValue,
                position = CardPosition.Top,
                action = {
                    SettingsState.triggerLandscapePosition.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
            SettingSlider(
                key = SettingsKeys.TRIGGER_LANDSCAPE_HEIGHT,
                title = stringResource(R.string.height_in_landscape),
                default = SettingsState.triggerLandscapeHeight.floatValue,
                range = 200f..maxHeight,
                position = CardPosition.Middle,
                action = {
                    SettingsState.triggerLandscapeHeight.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
            SettingSlider(
                key = SettingsKeys.TRIGGER_LANDSCAPE_WIDTH,
                title = stringResource(R.string.trigger_landscape_width),
                range = 20f..MAX_TRIGGERS_WIDTH,
                default = SettingsState.triggerLandscapeWidth.floatValue,
                position = CardPosition.Middle,
                action = {
                    SettingsState.triggerLandscapeWidth.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
        } else {
            SettingSlider(
                key = SettingsKeys.TRIGGER_PORTRAIT_POSITION,
                title = stringResource(R.string.trigger_portrait_position),
                default = SettingsState.triggerPortraitPosition.floatValue,
                range = 0f..context.getDisplayMetrics().heightPixels.toFloat() - SettingsState.triggerPortraitHeight.floatValue,
                position = CardPosition.Top,
                action = {
                    SettingsState.triggerPortraitPosition.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
            SettingSlider(
                key = SettingsKeys.TRIGGER_PORTRAIT_HEIGHT,
                title = stringResource(R.string.trigger_portrait_height),
                default = SettingsState.triggerPortraitHeight.floatValue,
                range = 200f..maxHeight,
                position = CardPosition.Middle,
                action = {
                    SettingsState.triggerPortraitHeight.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
            SettingSlider(
                key = SettingsKeys.TRIGGER_WIDTH,
                title = stringResource(R.string.trigger_width),
                range = 20f..MAX_TRIGGERS_WIDTH,
                default = SettingsState.triggerWidth.floatValue,
                position = CardPosition.Middle,
                action = {
                    SettingsState.triggerWidth.floatValue = it
                    ServiceSignals.mockTriggersUpdated.value = !ServiceSignals.mockTriggersUpdated.value
                },
                endAction = {
                    ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
                }
            )
        }
        SettingSlider(
            key = SettingsKeys.TRIGGER_TRANSPARENCY,
            title = stringResource(R.string.transparency),
            range = 0f..255f,
            default = SettingsState.triggerTransparency.intValue.toFloat(),
            position = CardPosition.Bottom,
            action = {
                SettingsState.triggerTransparency.intValue = it.toInt()
                ServiceSignals.triggersUpdated.value = !ServiceSignals.triggersUpdated.value
            },
        )
        Spacer(Modifier.height(bottomPadding))
    }
}
