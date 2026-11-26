package com.nihelametra.cursorchik.ui.settings

import androidx.datastore.preferences.core.Preferences

// Process-local coordination when returning from the system permission screen.
internal object SettingsUiState {
    var pendingBrightnessActionKey: Preferences.Key<Int>? = null
}
