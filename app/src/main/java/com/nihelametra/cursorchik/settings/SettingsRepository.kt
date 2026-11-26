package com.nihelametra.cursorchik.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.nihelametra.cursorchik.interaction.constrainTriggerHeight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Owns the single DataStore instance and application-lifetime preference writes. */
internal object SettingsRepository {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")
    private val preferenceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Persist an event value even when navigation disposes its originating screen. */
    fun <T> writeAsync(context: Context, key: Preferences.Key<T>, value: T) {
        val appContext = context.applicationContext
        preferenceScope.launch(Dispatchers.IO) {
            write(appContext, key, value)
        }
    }

    fun setLayoutOnRight(context: Context, onRight: Boolean) {
        SettingsState.layoutOnRight.value = onRight
        preferenceScope.launch {
            write(context.applicationContext, SettingsKeys.LAYOUT_ON_RIGHT, onRight)
        }
    }

    fun setLockScreenFade(context: Context, enabled: Boolean) {
        SettingsState.lockScreenFade.value = enabled
        preferenceScope.launch {
            write(context.applicationContext, SettingsKeys.LOCK_SCREEN_FADE, enabled)
        }
    }

    fun setTriggersEnabled(context: Context, enabled: Boolean) {
        SettingsState.triggersWereAdded.value = enabled
        val appContext = context.applicationContext
        preferenceScope.launch(Dispatchers.Default) {
            write(appContext, SettingsKeys.TRIGGERS_WERE_ADDED, enabled)
        }
    }

    suspend fun load(context: Context) {
        SettingsState.lockScreenFade.value = read(context, SettingsKeys.LOCK_SCREEN_FADE, false).first()
        SettingsState.layoutOnRight.value = read(context, SettingsKeys.LAYOUT_ON_RIGHT, false).first()
        SettingsState.triggersWereAdded.value = read(context, SettingsKeys.TRIGGERS_WERE_ADDED, SettingsState.triggersWereAdded.value).first()
        SettingsState.triggersQuantity.value = read(context, SettingsKeys.TRIGGERS_QUANTITY, SettingsState.triggersQuantity.value).first()
        SettingsState.triggerPortraitPosition.value = read(context, SettingsKeys.TRIGGER_PORTRAIT_POSITION, SettingsState.triggerPortraitPosition.value).first()
        SettingsState.triggerLandscapePosition.value = read(context, SettingsKeys.TRIGGER_LANDSCAPE_POSITION, SettingsState.triggerLandscapePosition.value).first()
        SettingsState.triggerPortraitHeight.value = constrainTriggerHeight(
            read(context, SettingsKeys.TRIGGER_PORTRAIT_HEIGHT, SettingsState.triggerPortraitHeight.value).first(),
            context.resources.displayMetrics.density
        )
        SettingsState.triggerLandscapeHeight.value = constrainTriggerHeight(
            read(context, SettingsKeys.TRIGGER_LANDSCAPE_HEIGHT, SettingsState.triggerLandscapeHeight.value).first(),
            context.resources.displayMetrics.density
        )
        SettingsState.triggerWidth.value = read(context, SettingsKeys.TRIGGER_WIDTH, SettingsState.triggerWidth.value).first()
        SettingsState.triggerLandscapeWidth.value = read(context, SettingsKeys.TRIGGER_LANDSCAPE_WIDTH, SettingsState.triggerLandscapeWidth.value).first()
        SettingsState.triggerTransparency.value = read(context, SettingsKeys.TRIGGER_TRANSPARENCY, SettingsState.triggerTransparency.value.toFloat()).first().toInt()
        SettingsState.pointerAcceleration.value = read(context, SettingsKeys.POINTER_ACCELERATION, SettingsState.pointerAcceleration.value).first()
        SettingsState.pointerSmoothness.value = read(context, SettingsKeys.POINTER_SMOOTHNESS, SettingsState.pointerSmoothness.value).first()
        SettingsState.pointerSize.value = read(context, SettingsKeys.POINTER_SIZE, SettingsState.pointerSize.value).first()
        SettingsState.pointerStyle.value = read(context, SettingsKeys.POINTER_STYLE, SettingsState.pointerStyle.value).first()
        SettingsState.invertPointerColors.value = read(context, SettingsKeys.INVERT_POINTER_COLORS, SettingsState.invertPointerColors.value).first()
        SettingsState.multiTapMode.value = read(context, SettingsKeys.MULTI_TAP_MODE, false).first()
        SettingsState.multiTapTimeout.floatValue = read(context, SettingsKeys.MULTI_TAP_TIMEOUT, 0f).first().coerceIn(0f, 10f)
        SettingsState.longTapDelay.value = read(context, SettingsKeys.LONG_TAP_DELAY, SettingsState.longTapDelay.value).first()
        SettingsState.useWithKeyboard.value = read(context, SettingsKeys.USE_WITH_KEYBOARD, SettingsState.useWithKeyboard.value).first()
        SettingsState.belowLeftAction.value = read(context, SettingsKeys.BELOW_LEFT_ACTION, SettingsState.belowLeftAction.value).first()
        SettingsState.belowRightAction.value = read(context, SettingsKeys.BELOW_RIGHT_ACTION, SettingsState.belowRightAction.value).first()
        SettingsState.aboveLeftAction.value = read(context, SettingsKeys.ABOVE_LEFT_ACTION, SettingsState.aboveLeftAction.value).first()
        SettingsState.aboveRightAction.value = read(context, SettingsKeys.ABOVE_RIGHT_ACTION, SettingsState.aboveRightAction.value).first()
        SettingsState.excludedApps.value = read(context, SettingsKeys.EXCLUDED_APPS, SettingsState.excludedApps.value).first()

        SettingsState.belowLeftPackage.value = read(context, SettingsKeys.BELOW_LEFT_PACKAGE, SettingsState.belowLeftPackage.value).first()
        SettingsState.belowRightPackage.value = read(context, SettingsKeys.BELOW_RIGHT_PACKAGE, SettingsState.belowRightPackage.value).first()
        SettingsState.aboveLeftPackage.value = read(context, SettingsKeys.ABOVE_LEFT_PACKAGE, SettingsState.aboveLeftPackage.value).first()
        SettingsState.aboveRightPackage.value = read(context, SettingsKeys.ABOVE_RIGHT_PACKAGE, SettingsState.aboveRightPackage.value).first()

        SettingsState.quickActionOnBoundaryCrossing.value = read(context, SettingsKeys.QUICK_ACTION_ON_BOUNDARY_CROSSING, SettingsState.quickActionOnBoundaryCrossing.value).first()
    }

    fun <T> read(context: Context, key: Preferences.Key<T>, defaultValue: T): Flow<T> {
        return context.dataStore.data
            .map { preferences ->
                preferences[key] ?: defaultValue
            }
            .flowOn(Dispatchers.IO)
    }

    suspend fun <T> write(context: Context, key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    suspend fun removeUnknownKeys(context: Context) {
        val validKeys = setOf(
            SettingsKeys.LAYOUT_ON_RIGHT.name,
            SettingsKeys.TRIGGERS_QUANTITY.name,
            SettingsKeys.TRIGGER_PORTRAIT_POSITION.name,
            SettingsKeys.TRIGGER_LANDSCAPE_POSITION.name,
            SettingsKeys.TRIGGER_PORTRAIT_HEIGHT.name,
            SettingsKeys.TRIGGER_LANDSCAPE_HEIGHT.name,
            SettingsKeys.TRIGGER_WIDTH.name,
            SettingsKeys.TRIGGER_LANDSCAPE_WIDTH.name,
            SettingsKeys.TRIGGER_TRANSPARENCY.name,
            SettingsKeys.POINTER_ACCELERATION.name,
            SettingsKeys.POINTER_SMOOTHNESS.name,
            SettingsKeys.POINTER_SIZE.name,
            SettingsKeys.POINTER_STYLE.name,
            SettingsKeys.INVERT_POINTER_COLORS.name,
            SettingsKeys.MULTI_TAP_MODE.name,
            SettingsKeys.MULTI_TAP_TIMEOUT.name,
            SettingsKeys.LONG_TAP_DELAY.name,
            SettingsKeys.USE_WITH_KEYBOARD.name,
            SettingsKeys.BELOW_LEFT_ACTION.name,
            SettingsKeys.BELOW_RIGHT_ACTION.name,
            SettingsKeys.ABOVE_LEFT_ACTION.name,
            SettingsKeys.ABOVE_RIGHT_ACTION.name,
            SettingsKeys.EXCLUDED_APPS.name,
            SettingsKeys.BELOW_LEFT_PACKAGE.name,
            SettingsKeys.BELOW_RIGHT_PACKAGE.name,
            SettingsKeys.ABOVE_LEFT_PACKAGE.name,
            SettingsKeys.ABOVE_RIGHT_PACKAGE.name,
            SettingsKeys.TRIGGERS_WERE_ADDED.name,
            SettingsKeys.QUICK_ACTION_ON_BOUNDARY_CROSSING.name,
            SettingsKeys.LOCK_SCREEN_FADE.name
        )

        context.dataStore.edit { preferences ->
            val currentKeys = preferences.asMap().keys
            currentKeys.forEach { key ->
                if (key.name !in validKeys) {
                    preferences.remove(key)
                }
            }
        }
    }

}
