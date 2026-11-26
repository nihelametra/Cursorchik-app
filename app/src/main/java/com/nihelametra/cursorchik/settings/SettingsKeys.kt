package com.nihelametra.cursorchik.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

// These names and value types are the on-device storage format. Keep them stable.
internal object SettingsKeys {
    val LAYOUT_ON_RIGHT = booleanPreferencesKey("layout_on_right")
    val TRIGGERS_QUANTITY = stringPreferencesKey("triggers quantity")
    val TRIGGER_PORTRAIT_POSITION = floatPreferencesKey("Trigger portrait position")
    val TRIGGER_LANDSCAPE_POSITION = floatPreferencesKey("Trigger landscape position")
    val TRIGGER_PORTRAIT_HEIGHT = floatPreferencesKey("Trigger portrait height")
    val TRIGGER_LANDSCAPE_HEIGHT = floatPreferencesKey("Trigger landscape height")
    val TRIGGER_WIDTH = floatPreferencesKey("Trigger width")
    val TRIGGER_LANDSCAPE_WIDTH = floatPreferencesKey("Trigger landscape width")
    val TRIGGER_TRANSPARENCY = floatPreferencesKey("Trigger transparency")
    val POINTER_ACCELERATION = floatPreferencesKey("Pointer velocity")
    val POINTER_SMOOTHNESS = floatPreferencesKey("Pointer smoothness")
    val POINTER_SIZE = floatPreferencesKey("Pointer size")
    val POINTER_STYLE = intPreferencesKey("Pointer style")
    val INVERT_POINTER_COLORS = booleanPreferencesKey("Invert pointer colors")
    val MULTI_TAP_MODE = booleanPreferencesKey("Multi tap mode")
    val MULTI_TAP_TIMEOUT = floatPreferencesKey("Multi tap timeout")
    val LONG_TAP_DELAY = floatPreferencesKey("Long tap delay")
    val USE_WITH_KEYBOARD = booleanPreferencesKey("Use with keyboard")
    val BELOW_LEFT_ACTION = intPreferencesKey("Below left action")
    val BELOW_RIGHT_ACTION = intPreferencesKey("Below right action")
    val ABOVE_LEFT_ACTION = intPreferencesKey("Above left action")
    val ABOVE_RIGHT_ACTION = intPreferencesKey("Above right action")
    val EXCLUDED_APPS = stringSetPreferencesKey("Excluded apps")
    val QUICK_ACTION_ON_BOUNDARY_CROSSING = booleanPreferencesKey("Perform immediately")
    val LOCK_SCREEN_FADE = booleanPreferencesKey("lock_screen_fade")
    val BELOW_LEFT_PACKAGE = stringPreferencesKey("Below left package")
    val BELOW_RIGHT_PACKAGE = stringPreferencesKey("Below right package")
    val ABOVE_LEFT_PACKAGE = stringPreferencesKey("Above left package")
    val ABOVE_RIGHT_PACKAGE = stringPreferencesKey("Above right package")
    val TRIGGERS_WERE_ADDED = booleanPreferencesKey("Triggers were added")
}
