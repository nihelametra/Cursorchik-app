package com.nihelametra.cursorchik

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.nihelametra.cursorchik.actions.BRIGHTNESS
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.settings.SettingsKeys.ABOVE_LEFT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.ABOVE_RIGHT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.BELOW_LEFT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.BELOW_RIGHT_ACTION
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.settings.SettingsScreen
import com.nihelametra.cursorchik.ui.settings.SettingsUiState
import kotlinx.coroutines.launch

class SettingsActivity : ComponentActivity() {
    private var currentTabIndex = 0

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("currentTabIndex", currentTabIndex)
    }

    override fun onResume() {
        super.onResume()
        if (currentTabIndex == 0) ServiceSignals.isTriggersSettingsVisible.value = true

        SettingsUiState.pendingBrightnessActionKey?.let { key ->
            if (Settings.System.canWrite(this)) {
                lifecycleScope.launch {
                    SettingsRepository.write(this@SettingsActivity, key, BRIGHTNESS)
                    when (key) {
                        ABOVE_LEFT_ACTION -> SettingsState.aboveLeftAction.intValue = BRIGHTNESS
                        BELOW_LEFT_ACTION -> SettingsState.belowLeftAction.intValue = BRIGHTNESS
                        ABOVE_RIGHT_ACTION -> SettingsState.aboveRightAction.intValue = BRIGHTNESS
                        BELOW_RIGHT_ACTION -> SettingsState.belowRightAction.intValue = BRIGHTNESS
                    }
                }
            }
            SettingsUiState.pendingBrightnessActionKey = null
        }
    }

    override fun onPause() {
        super.onPause()
        if (currentTabIndex == 0) ServiceSignals.isTriggersSettingsVisible.value = false
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            currentTabIndex = it.getInt("currentTabIndex", 0)
        }
        lifecycleScope.launch {
            SettingsRepository.load(this@SettingsActivity)
        }
        enableEdgeToEdge()
        setContent {
            SettingsScreen(currentTabIndex) { currentTabIndex = it }
        }
    }
}
