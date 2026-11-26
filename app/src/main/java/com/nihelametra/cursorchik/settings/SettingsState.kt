package com.nihelametra.cursorchik.settings

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.nihelametra.cursorchik.actions.NO_ACTION
import kotlinx.coroutines.flow.MutableStateFlow

// Live values shared by the UI and service; persistence is owned by SettingsRepository.
internal object SettingsState {
    val layoutOnRight = mutableStateOf(false)
    val multiTapMode = mutableStateOf(false)
    val multiTapTimeout = mutableFloatStateOf(0f)
    val lockScreenFade = mutableStateOf(false)
    val triggersWereAdded = MutableStateFlow(false)
    val triggersQuantity = mutableStateOf("both")
    val triggerPortraitPosition = mutableFloatStateOf(50f)
    val triggerLandscapePosition = mutableFloatStateOf(50f)
    val triggerPortraitHeight = mutableFloatStateOf(500f)
    val triggerLandscapeHeight = mutableFloatStateOf(250f)
    val triggerWidth = mutableFloatStateOf(40f)
    val triggerLandscapeWidth = mutableFloatStateOf(30f)
    val triggerTransparency = mutableIntStateOf(125)
    val pointerAcceleration = mutableFloatStateOf(5f)
    val pointerSmoothness = mutableFloatStateOf(10f)
    val pointerSize = mutableFloatStateOf(150f)
    val pointerStyle = mutableStateOf(0)
    val invertPointerColors = mutableStateOf(false)
    val longTapDelay = mutableFloatStateOf(600f)
    val useWithKeyboard = mutableStateOf(true)
    val belowLeftAction = mutableIntStateOf(NO_ACTION)
    val belowRightAction = mutableIntStateOf(NO_ACTION)
    val aboveLeftAction = mutableIntStateOf(NO_ACTION)
    val aboveRightAction = mutableIntStateOf(NO_ACTION)
    val excludedApps = mutableStateOf(setOf<String>())
    val belowLeftPackage = mutableStateOf("")
    val belowRightPackage = mutableStateOf("")
    val aboveLeftPackage = mutableStateOf("")
    val aboveRightPackage = mutableStateOf("")
    val quickActionOnBoundaryCrossing = mutableStateOf(false)
}
