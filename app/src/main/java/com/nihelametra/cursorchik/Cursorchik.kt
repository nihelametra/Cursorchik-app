package com.nihelametra.cursorchik

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.service.quicksettings.TileService.requestListeningState
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.compose.runtime.snapshotFlow
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import com.nihelametra.cursorchik.actions.BRIGHTNESS
import com.nihelametra.cursorchik.actions.CAMERA_APP
import com.nihelametra.cursorchik.actions.LOCK_SCREEN_CUSTOM
import com.nihelametra.cursorchik.actions.NO_ACTION
import com.nihelametra.cursorchik.actions.OPEN_APP
import com.nihelametra.cursorchik.actions.VOLUME
import com.nihelametra.cursorchik.interaction.ArmedDrag
import com.nihelametra.cursorchik.interaction.DragPoint
import com.nihelametra.cursorchik.interaction.DragReplay
import com.nihelametra.cursorchik.interaction.LONG_PRESS_REPLAY_DURATION_MS
import com.nihelametra.cursorchik.interaction.MultiTapSession
import com.nihelametra.cursorchik.interaction.QuickActionRegion
import com.nihelametra.cursorchik.interaction.calculateAverageStep
import com.nihelametra.cursorchik.interaction.constrainTriggerHeight
import com.nihelametra.cursorchik.interaction.isInsideViewport
import com.nihelametra.cursorchik.interaction.quickActionRegion
import com.nihelametra.cursorchik.interaction.shouldShowTriggers
import com.nihelametra.cursorchik.platform.getDisplayMetrics
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.service.SyncRenderer
import com.nihelametra.cursorchik.service.overlay.ControlOverlays
import com.nihelametra.cursorchik.settings.MAX_TRIGGERS_WIDTH
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.settings.SettingsState.pointerAcceleration
import com.nihelametra.cursorchik.settings.SettingsState.pointerSize
import com.nihelametra.cursorchik.settings.SettingsState.pointerSmoothness
import com.nihelametra.cursorchik.settings.SettingsState.triggerTransparency
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val TRIGGER_ANIMATION_DURATION = 400L
const val POINTER_MOVEMENT_THRESHOLD = 0.15f

/**
 * Owns service lifecycle, touch state, overlay resources, and gesture sequencing.
 * Keep hold timing and continuation callbacks here; extracted helpers must not outlive this service.
 */
class Cursorchik : AccessibilityService() {
    private var triggers = mutableListOf<View>()
    private var mockTriggers = mutableListOf<View>()
    private lateinit var syncRenderer: SyncRenderer
    private lateinit var controlOverlays: ControlOverlays
    private lateinit var windowManager: WindowManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var serviceHandler: Handler
    private lateinit var pointer: View
    private lateinit var pointerDrawable: Drawable
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.Main.immediate)
    private var accessibilityConnected = false
    private var overlaysInitialized = false
    private lateinit var rippleDrawable: Drawable
    private var leftTriggerAlpha = 0
    private var rightTriggerAlpha = 0
    private var mockTriggerAlpha = 0
    private var triggerScale = 1f
    private var isMockTriggerVisible = false
    private var rippleRadius = 1f
    private var rippleAlpha = 255
    private var pointerScale = 1f
    private val rippleAnimator = createRippleAnimator()
    private var pointerPosX = 0f
    private var pointerPosY = 0f
    private var longTapX = 0f
    private var longTapY = 0f
    private val armedDrag = ArmedDrag()
    private var pointerGesturePending = false
    private var singleTapReplayPending = false
    private var moveEventX = 0f
    private var moveEventY = 0f
    private var belowThreshold = false
    private var shouldPerformLongTap = false
    private var longTapRunnableStatus = false
    private var quickActionPerformed = false
    private var drawRipple = false
    private val longTapRunnable = Runnable {
        rippleAnimator.start()
        longTapX = pointerPosX
        longTapY = pointerPosY
        armedDrag.begin(longTapX, longTapY)
        if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "armed at $longTapX,$longTapY")
        pointer.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        shouldPerformLongTap = true
    }

    private val pointerPath =
        ArrayList<Pair<Float, Float>>(pointerSmoothness.floatValue.toInt())
    private var averageStep = Pair(0f, 0f)

    private lateinit var flashingAnimation: ValueAnimator

    private var isInteractive = true
    private var triggersActive = false
    private var triggerInteractionActive = false
    private var triggerDisableGeneration = 0L

    private var multiTapTrigger: View? = null
    private val multiTapSession = MultiTapSession()
    private var multiTapTimeoutDeadline = 0L
    private var multiTapTimeoutDuration = 0L
    private val multiTapTimeoutRunnable = Runnable {
        if (multiTapSession.active && !multiTapSession.actionPending && !triggerInteractionActive) {
            clearTriggerInteraction()
        }
    }

    private fun cancelMultiTapTimeout() {
        if (::serviceHandler.isInitialized) serviceHandler.removeCallbacks(multiTapTimeoutRunnable)
        multiTapTimeoutDeadline = 0L
        if (::pointer.isInitialized) pointer.invalidate()
    }

    private fun restartMultiTapTimeout() {
        cancelMultiTapTimeout()
        val seconds = SettingsState.multiTapTimeout.floatValue
        if (seconds > 0f && SettingsState.multiTapMode.value && multiTapSession.active &&
            !multiTapSession.actionPending && !triggerInteractionActive && ::serviceHandler.isInitialized
        ) {
            multiTapTimeoutDuration = (seconds * 1000).toLong().coerceAtLeast(1L)
            multiTapTimeoutDeadline = SystemClock.uptimeMillis() + multiTapTimeoutDuration
            serviceHandler.postAtTime(multiTapTimeoutRunnable, multiTapTimeoutDeadline)
            if (::pointer.isInitialized) pointer.postInvalidateOnAnimation()
        }
    }

    private var blackOverlay: View? = null

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isInteractive = false
                    removeBlackOverlay()
                    updateTriggerVisibility()
                }

                Intent.ACTION_SCREEN_ON -> {
                    isInteractive = true
                    // Waking restores visibility after AOD, not a new enable action.
                    updateTriggerVisibility(animateActivation = false)
                }
            }
        }
    }


    override fun onDestroy() {
        serviceJob.cancel()
        accessibilityConnected = false
        triggerDisableGeneration++
        removeServiceOverlays()
        ServiceSignals.serviceEnabled.value = false
        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: Exception) {
            // Not registered or already unregistered
        }
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        triggerDisableGeneration++
        clearTriggerInteraction()
        updateTriggerVisibility()
        if (triggers.any { it.parent != null }) {
            updateTriggers()
            triggers.forEach { animateTriggersAlpha(it) }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        accessibilityConnected = true
        ServiceSignals.serviceEnabled.value = true
        updateTriggerVisibility()
        if (overlaysInitialized) {
            updateTriggers()
            if (ServiceSignals.isTriggersSettingsVisible.value) showMockTriggers()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        accessibilityConnected = false
        ServiceSignals.serviceEnabled.value = false
        triggerDisableGeneration++
        removeServiceOverlays()
        pointerGesturePending = false
        return super.onUnbind(intent)
    }

    private fun removeServiceOverlays() {
        clearTriggerInteraction()
        triggersActive = false
        if (!overlaysInitialized) return
        flashingAnimation.cancel()
        isMockTriggerVisible = false
        (triggers + mockTriggers).forEach {
            if (it.parent != null) windowManager.removeViewImmediate(it)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, filter)

        serviceScope.launch {
            withContext(Dispatchers.IO) { SettingsRepository.load(this@Cursorchik) }
            serviceHandler = Handler(Looper.getMainLooper())
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            controlOverlays = ControlOverlays(this@Cursorchik, windowManager)
            keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
            pointer = createPointer()
            addTriggers()
            addMockTriggers()

            flashingAnimation = ValueAnimator.ofInt(255, 55).apply {
                duration = 500
                startDelay = 300
                interpolator = LinearInterpolator()
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener {
                    mockTriggerAlpha = it.animatedValue as Int
                    triggers.forEach { t ->
                        t.invalidate()
                    }
                    mockTriggers.forEach { t ->
                        t.invalidate()
                    }
                }
            }

            syncRenderer = SyncRenderer {
                if (pointerPath.size >= pointerSmoothness.floatValue) {
                    pointerPath.removeAt(0)
                    averageStep = calculateAverageStep(pointerPath, pointerSmoothness.floatValue)
                }
                pointerPath.add(Pair(moveEventX, moveEventY))
                pointerPosX += averageStep.first * pointerAcceleration.floatValue
                pointerPosY += averageStep.second * pointerAcceleration.floatValue
                if (!isPointerInsideViewport()) {
                    serviceHandler.removeCallbacks(longTapRunnable)
                    longTapRunnableStatus = false
                    shouldPerformLongTap = false
                    // Smoothing can carry the pointer over a boundary between touch events.
                    // Keep tracking the finger so it can bring the pointer back inside.
                    if (!quickActionPerformed && SettingsState.quickActionOnBoundaryCrossing.value) {
                        performQuickAction()
                    }
                }
                if (shouldPerformLongTap) {
                    armedDrag.record(pointerPosX, pointerPosY)
                }
                pointer.invalidate()
            }

            overlaysInitialized = true
            updateTriggerVisibility()
            if (accessibilityConnected && ServiceSignals.isTriggersSettingsVisible.value) showMockTriggers()
            launch {
                snapshotFlow { SettingsState.pointerStyle.value to SettingsState.invertPointerColors.value }.collect {
                    updatePointerAppearance()
                }
            }
            launch { ServiceSignals.triggersUpdated.collect { updateTriggers() } }
            launch { ServiceSignals.mockTriggersUpdated.collect { mockTriggers.forEach { it.invalidate() } } }
            launch {
                ServiceSignals.isTriggersSettingsVisible.collect { visible ->
                    if (visible && accessibilityConnected) showMockTriggers() else hideMockTriggers()
                }
            }
            launch {
                SettingsState.triggersWereAdded.collect {
                    withContext(Dispatchers.Main) {
                        updateTriggerVisibility()
                    }
                    requestListeningState(this@Cursorchik, ComponentName(this@Cursorchik, CursorchikTile::class.java))
                }
            }
        }

    }

    private fun swipeUpToUnlock(onDone: () -> Unit) {
        val displayMetrics = resources.displayMetrics
        val height = displayMetrics.heightPixels
        val width = displayMetrics.widthPixels

        val swipePath = Path()
        swipePath.moveTo(width / 2f, height * 0.8f)
        swipePath.lineTo(width / 2f, height * 0.2f)

        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(swipePath, 100, 300))

        dispatchGesture(gestureBuilder.build(), object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                super.onCompleted(gestureDescription)
                onDone()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                super.onCancelled(gestureDescription)
                onDone()
            }
        }, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return

        // The keyboard can open or close without an application window state change.
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return

        val activeAppPackage = windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .find { it.isFocused || it.isActive }
            ?.root?.packageName?.toString()
            ?: event.packageName?.toString()

        if (ServiceSignals.serviceEnabled.value) {
            updateTriggerVisibility(activeAppPackage)
        }
    }

    private fun showMockTriggers() {
        if (!accessibilityConnected || !overlaysInitialized || isMockTriggerVisible) return
        isMockTriggerVisible = true
        serviceHandler.post {
            if (!accessibilityConnected || !isMockTriggerVisible) return@post
            mockTriggers.forEach {
                if (it.parent == null) windowManager.addView(it, it.layoutParams)
                it.visibility = View.VISIBLE
            }
        }
        mockTriggersAnimation(0, 255)
        flashingAnimation.start()
    }

    private fun updateTriggerVisibility(
        currentPackage: String? = null,
        animateActivation: Boolean = true
    ) {
        if (!accessibilityConnected || !overlaysInitialized) return
        if (!SettingsState.triggersWereAdded.value || !isInteractive) {
            setTriggersActive(false)
            return
        }

        val activeAppPackage = currentPackage ?: windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .find { it.isFocused || it.isActive }
            ?.root?.packageName?.toString()

        val isExcluded = SettingsState.excludedApps.value.contains(activeAppPackage)
        val isKeyboardActive = if (!SettingsState.useWithKeyboard.value) {
            windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        } else false

        setTriggersActive(
            active = shouldShowTriggers(
                triggersEnabled = SettingsState.triggersWereAdded.value,
                interactive = isInteractive,
                excluded = isExcluded,
                keyboardOpen = isKeyboardActive,
                useWithKeyboard = SettingsState.useWithKeyboard.value
            ),
            animateActivation = animateActivation
        )
    }

    // Manual toggles and temporary exclusions share the same activation path.
    // Keep the saved manual choice intact so leaving an exclusion can restore it.
    private fun setTriggersActive(active: Boolean, animateActivation: Boolean = true) {
        val becomingActive = active && !triggersActive && animateActivation
        if (!active && triggersActive) triggerDisableGeneration++
        triggersActive = active
        if (!active) clearTriggerInteraction()
        triggers.forEach {
            it.isEnabled = active
            if (active && it.parent == null) {
                it.visibility = View.GONE
                windowManager.addView(it, it.layoutParams)
            }
            it.visibility = if (active) View.VISIBLE else View.GONE
            if (becomingActive) animateTriggersAlpha(it)
        }
    }

    private fun clearTriggerInteraction() {
        // Hide before resetting the timer restores full opacity.
        if (::pointer.isInitialized) pointer.visibility = View.GONE
        // Clear this before hiding a trigger, which can produce ACTION_CANCEL.
        cancelMultiTapTimeout()
        multiTapSession.clear()
        singleTapReplayPending = false
        stopPointerMotion()
        removeMultiTapTrigger()
        if (!pointerGesturePending) setEdgeTriggersTouchable(true)
        if (::pointer.isInitialized && pointer.parent != null) windowManager.removeViewImmediate(pointer)
    }

    private fun stopPointerMotion() {
        triggerInteractionActive = false
        if (::serviceHandler.isInitialized) serviceHandler.removeCallbacks(longTapRunnable)
        longTapRunnableStatus = false
        shouldPerformLongTap = false
        averageStep = Pair(0f, 0f)
        moveEventX = 0f
        moveEventY = 0f
        pointerPath.clear()
        armedDrag.clear()
        if (::syncRenderer.isInitialized) syncRenderer.stop()
    }

    private fun removeMultiTapTrigger() {
        val trigger = multiTapTrigger
        multiTapTrigger = null
        if (trigger?.parent != null) windowManager.removeViewImmediate(trigger)
    }

    private fun setTriggerTouchable(trigger: View, touchable: Boolean) {
        val params = trigger.layoutParams as WindowManager.LayoutParams
        val flags = if (touchable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        if (params.flags == flags) return
        params.flags = flags
        if (trigger.parent != null) windowManager.updateViewLayout(trigger, params)
    }

    private fun setEdgeTriggersTouchable(touchable: Boolean) {
        triggers.forEach { setTriggerTouchable(it, touchable) }
    }

    private fun finishMultiTapAction(token: Long) {
        val longGesture = multiTapSession.longGesturePending
        if (!multiTapSession.completeAction(token)) return
        if (!SettingsState.multiTapMode.value || !canPerformTriggerAction() || !isPointerInsideViewport()) {
            clearTriggerInteraction()
            return
        }
        val trigger = multiTapTrigger
        if (trigger != null) {
            setTriggerTouchable(trigger, true)
        } else {
            multiTapTrigger = createTrigger(Gravity.LEFT, fullScreen = true).also {
                windowManager.addView(it, it.layoutParams)
            }
        }
        restartMultiTapTimeout()
        if (longGesture) pointer.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
    }

    private fun canPerformTriggerAction(): Boolean {
        updateTriggerVisibility()
        return triggersActive
    }

    private fun hideMockTriggers() {
        if (!isMockTriggerVisible) return
        isMockTriggerVisible = false
        mockTriggers.forEach { it.visibility = View.GONE }
        flashingAnimation.pause()
        mockTriggersAnimation(mockTriggerAlpha, 0)
    }

    override fun onInterrupt() {
        triggerDisableGeneration++
        clearTriggerInteraction()
    }

    private fun updatePointerAppearance() {
        val drawable = when {
            SettingsState.pointerStyle.value == 1 && SettingsState.invertPointerColors.value -> R.drawable.arrow_inverted
            SettingsState.pointerStyle.value == 1 -> R.drawable.arrow
            SettingsState.invertPointerColors.value -> R.drawable.circle_inverted
            else -> R.drawable.circle
        }
        pointerDrawable = ContextCompat.getDrawable(this@Cursorchik, drawable)!!
        if (::pointer.isInitialized) pointer.invalidate()
    }

    private fun createPointer(): View {
        updatePointerAppearance()
        rippleDrawable = ContextCompat.getDrawable(this@Cursorchik, R.drawable.ripple)!!
        val waitDrawable = ContextCompat.getDrawable(this, R.drawable.cursor_wait)!!

        return object : View(this) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                val size = pointerSize.floatValue.toInt()
                canvas.save()
                canvas.translate(pointerPosX, pointerPosY)
                pointerDrawable.let {
                    it.setBounds(-size / 2, -size / 2, size / 2, size / 2)
                    if (drawRipple) {
                        val rippleSize = rippleRadius.toInt() * 2
                        rippleDrawable.setBounds(-rippleSize / 2, -rippleSize / 2, rippleSize / 2, rippleSize / 2)
                        rippleDrawable.alpha = rippleAlpha
                        rippleDrawable.draw(canvas)
                    }
                    canvas.save()
                    canvas.scale(pointerScale, pointerScale)
                    it.alpha = if (multiTapTimeoutDeadline > 0L) {
                        // Follow the timer's clock even when system animations are disabled.
                        val remaining = (multiTapTimeoutDeadline - SystemClock.uptimeMillis()).coerceAtLeast(0L)
                        val progress = (remaining.toFloat() / multiTapTimeoutDuration).coerceIn(0f, 1f)
                        if (remaining > 0L) postInvalidateOnAnimation()
                        (255 * progress).toInt()
                    } else {
                        255
                    }
                    it.draw(canvas)
                    canvas.restore()
                }
                canvas.restore()
                if (singleTapReplayPending || multiTapSession.longGesturePending) {
                    val badgeSize = (size * 0.38f).toInt()
                    val left = (pointerPosX + size * 0.16f).toInt()
                        .coerceIn(0, (width - badgeSize).coerceAtLeast(0))
                    val top = (pointerPosY - size * 0.44f).toInt()
                        .coerceIn(0, (height - badgeSize).coerceAtLeast(0))
                    waitDrawable.setBounds(left, top, left + badgeSize, top + badgeSize)
                    waitDrawable.draw(canvas)
                }
            }
        }.apply {
            val params = WindowManager.LayoutParams()
            params.format = PixelFormat.TRANSLUCENT
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            // The cursor is drawn in screen coordinates, including the system bars.
            params.setFitInsetsTypes(0)
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            this.layoutParams = params
        }
    }

    private fun createRippleAnimator(): ValueAnimator {
        val releaseInterpolator = DecelerateInterpolator(1.5f)
        return ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450L
            addUpdateListener { animator ->
                val elapsed = (animator.currentPlayTime.toFloat() / duration).coerceIn(0f, 1f)
                val isReleasing = elapsed >= 0.25f
                val releaseProgress = if (isReleasing) {
                    ((elapsed - 0.25f) / 0.65f).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val progress = releaseInterpolator.getInterpolation(releaseProgress)
                drawRipple = isReleasing
                val rippleDiameter = pointerSize.floatValue * (1.15f + progress * 1.25f)
                rippleRadius = rippleDiameter / 2f
                rippleAlpha = (255 * (1f - progress * progress)).toInt()
                val easedScaleProgress = if (isReleasing) {
                    releaseProgress * releaseProgress * (3f - 2f * releaseProgress)
                } else {
                    val pressProgress = (elapsed / 0.25f).coerceIn(0f, 1f)
                    pressProgress * pressProgress * (3f - 2f * pressProgress)
                }
                pointerScale = if (isReleasing) {
                    0.88f + 0.12f * easedScaleProgress
                } else {
                    1f - 0.12f * easedScaleProgress
                }
                pointer.invalidate()
            }

            this.doOnEnd {
                rippleRadius = 1F
                rippleAlpha = 255
                pointerScale = 1f
                drawRipple = false
                if (::pointer.isInitialized) pointer.invalidate()
            }
        }
    }

    private fun mockTriggersAnimation(from: Int, to: Int) {
        ValueAnimator.ofInt(from, to).apply {
            duration = 200
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                mockTriggerAlpha = it.animatedValue as Int
                triggers.forEach { t ->
                    t.invalidate()
                }
                mockTriggers.forEach { t ->
                    t.invalidate()
                }
            }
        }.start()
    }

    private fun updateTriggers() {
        if (!SettingsState.multiTapMode.value && multiTapSession.active) clearTriggerInteraction()
        restartMultiTapTimeout()
        var position: Int
        var triggerHeight: Int
        var triggerWidth: Int
        leftTriggerAlpha = triggerTransparency.intValue
        rightTriggerAlpha = triggerTransparency.intValue
        if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
            position = SettingsState.triggerPortraitPosition.floatValue.toInt()
            triggerHeight = constrainTriggerHeight(SettingsState.triggerPortraitHeight.floatValue, resources.displayMetrics.density).toInt()
            triggerWidth = SettingsState.triggerWidth.floatValue.toInt()
        } else {
            position = SettingsState.triggerLandscapePosition.floatValue.toInt()
            triggerHeight = constrainTriggerHeight(SettingsState.triggerLandscapeHeight.floatValue, resources.displayMetrics.density).toInt()
            triggerWidth = SettingsState.triggerLandscapeWidth.floatValue.toInt()
        }
        triggers.forEach { trigger ->
            val params = trigger.layoutParams as WindowManager.LayoutParams
            params.y = (getDisplayMetrics().heightPixels - triggerHeight - position).coerceAtLeast(0)
            params.height = triggerHeight
            params.width = triggerWidth
            val exclusionRect = Rect(0, 0, triggerWidth, triggerHeight)
            if (trigger.parent != null) windowManager.updateViewLayout(trigger, params)
            trigger.systemGestureExclusionRects = listOf(exclusionRect)
            trigger.invalidate()
        }
        mockTriggers.forEach { mockTrigger ->
            if (mockTrigger.isAttachedToWindow) {
                val params = mockTrigger.layoutParams as WindowManager.LayoutParams
                params.height = getDisplayMetrics().heightPixels
                params.width = MAX_TRIGGERS_WIDTH.toInt()
                params.y = 0
                windowManager.updateViewLayout(mockTrigger, params)
            }
            mockTrigger.invalidate()
        }
    }

    private fun addTriggers(quantity: String = "both") {
        if (quantity == "left" || quantity == "both") triggers.add(createTrigger(Gravity.LEFT))
        if (quantity == "right" || quantity == "both") triggers.add(createTrigger(Gravity.RIGHT))
    }

    private fun addMockTriggers(quantity: String = "both") {
        if (quantity == "left" || quantity == "both") mockTriggers.add(createMockTrigger(Gravity.LEFT))
        if (quantity == "right" || quantity == "both") mockTriggers.add(createMockTrigger(Gravity.RIGHT))
    }

    private fun createMockTrigger(gravity: Int): View {
        val fillPaint = Paint().apply {
            color = Color.RED
            style = Paint.Style.FILL
            isAntiAlias = true
        }


        val path = Path()
        val radii = if (gravity == Gravity.LEFT) {
            floatArrayOf(
                0f, 0f,
                50F, 50F,
                50F, 50F,
                0f, 0f
            )
        } else {
            floatArrayOf(
                50F, 50F,
                0F, 0F,
                0f, 0F,
                50F, 50F
            )
        }

        return object : View(this) {
            val outerRect = RectF()

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                var position: Int
                var triggerHeight: Int
                var triggerWidth: Int
                if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
                    position = SettingsState.triggerPortraitPosition.floatValue.toInt()
                    triggerHeight = constrainTriggerHeight(SettingsState.triggerPortraitHeight.floatValue, resources.displayMetrics.density).toInt()
                    triggerWidth = SettingsState.triggerWidth.floatValue.toInt()
                } else {
                    position = SettingsState.triggerLandscapePosition.floatValue.toInt()
                    triggerHeight = constrainTriggerHeight(SettingsState.triggerLandscapeHeight.floatValue, resources.displayMetrics.density).toInt()
                    triggerWidth = SettingsState.triggerLandscapeWidth.floatValue.toInt()
                }

                val top = (height - triggerHeight - position).coerceAtLeast(0)
                val left = if (gravity == Gravity.LEFT) 0f else (width - triggerWidth).toFloat()
                val right = if (gravity == Gravity.LEFT) triggerWidth.toFloat() else width.toFloat()
                outerRect.set(left, top.toFloat(), right, (top + triggerHeight).toFloat())

                canvas.save()
                canvas.scale(triggerScale, triggerScale, outerRect.centerX(), outerRect.centerY())
                path.reset()
                path.addRoundRect(outerRect, radii, Path.Direction.CW)
                fillPaint.alpha = mockTriggerAlpha
                canvas.drawPath(path, fillPaint)
                canvas.restore()
                path.reset()
            }
        }.apply {
            val params = WindowManager.LayoutParams()
            params.format = PixelFormat.TRANSLUCENT
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            params.width = MAX_TRIGGERS_WIDTH.toInt()
            params.height = getDisplayMetrics().heightPixels
            params.y = 0
            params.gravity = gravity or Gravity.TOP
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            this.layoutParams = params
        }
    }


    private fun createTrigger(
        gravity: Int,
        fullScreen: Boolean = false
    ): View {
        val fillPaint = Paint().apply {
            color = Color.GRAY
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val path = Path()
        val radii = if (gravity == Gravity.LEFT) {
            floatArrayOf(
                0f, 0f,
                50F, 50F,
                50F, 50F,
                0f, 0f
            )
        } else {
            floatArrayOf(
                50F, 50F,
                0F, 0F,
                0f, 0F,
                50F, 50F
            )
        }

        return object : View(this) {
            val outerRect = RectF()

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (fullScreen) return
                outerRect.set(0f, 0f, width.toFloat(), height.toFloat())

                canvas.save()
                canvas.scale(triggerScale, triggerScale, width / 2f, height / 2f)

                path.reset()
                path.addRoundRect(outerRect, radii, Path.Direction.CW)
                fillPaint.alpha = if (gravity == Gravity.LEFT) leftTriggerAlpha else rightTriggerAlpha
                canvas.drawPath(path, fillPaint)
            }


            @SuppressLint("ClickableViewAccessibility")
            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {

                    MotionEvent.ACTION_DOWN -> {
                        if (!canPerformTriggerAction() || pointerGesturePending || multiTapSession.actionPending || triggerInteractionActive) return true
                        // Only the full-screen trigger can receive touches during a multi-tap session.
                        val resume = multiTapSession.active
                        if (fullScreen != resume || (resume && multiTapTrigger !== this)) return true
                        cancelMultiTapTimeout()
                        triggerInteractionActive = true
                        // The current stream keeps its target; injected touches must pass through.
                        setEdgeTriggersTouchable(false)
                        if (fullScreen) setTriggerTouchable(this, false)
                        moveEventX = event.rawX
                        moveEventY = event.rawY
                        if (!resume) {
                            pointerPosX = if (gravity == Gravity.LEFT) event.rawX - 100f else event.rawX + 100
                            pointerPosY = event.rawY
                            val metrics = getDisplayMetrics()
                            val params = pointer.layoutParams as WindowManager.LayoutParams
                            params.width = metrics.widthPixels
                            params.height = metrics.heightPixels
                            pointer.visibility = View.VISIBLE
                            windowManager.addView(pointer, params)
                        }
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        longTapRunnableStatus = false
                        shouldPerformLongTap = false
                        quickActionPerformed = false
                        if (resume) {
                            longTapRunnableStatus = true
                            serviceHandler.postDelayed(longTapRunnable, SettingsState.longTapDelay.floatValue.toLong())
                        }
                        syncRenderer.start()
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        if (!triggerInteractionActive || !triggersActive) return true
                        moveEventX = event.rawX
                        moveEventY = event.rawY
                        belowThreshold =
                            POINTER_MOVEMENT_THRESHOLD > abs(averageStep.first) && POINTER_MOVEMENT_THRESHOLD > abs(
                                averageStep.second
                            )
                        if (belowThreshold &&
                            !longTapRunnableStatus &&
                            !shouldPerformLongTap &&
                            isPointerInsideViewport()
                        ) {
                            longTapRunnableStatus = true
                            serviceHandler.postDelayed(
                                longTapRunnable,
                                SettingsState.longTapDelay.floatValue.toLong()
                            )
                        } else if (!belowThreshold && longTapRunnableStatus) {
                            longTapRunnableStatus = false
                            serviceHandler.removeCallbacks(longTapRunnable)
                        } else if (!isPointerInsideViewport()) {
                            serviceHandler.removeCallbacks(longTapRunnable)
                            shouldPerformLongTap = false
                            longTapRunnableStatus = false
                        }

                        return true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        if (triggerInteractionActive) clearTriggerInteraction()
                        return true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!triggerInteractionActive || !canPerformTriggerAction()) return true
                        serviceHandler.removeCallbacks(longTapRunnable)
                        val dismiss = !fullScreen && !shouldPerformLongTap &&
                            isCoordsInTriggerBounds(this, event.rawX, event.rawY)
                        val insideViewport = isPointerInsideViewport()
                        val keepPointer = SettingsState.multiTapMode.value && insideViewport && !dismiss
                        val longTap = shouldPerformLongTap
                        val keepSingleTapForReplay = longTap && insideViewport && !keepPointer
                        armedDrag.record(pointerPosX, pointerPosY)
                        val dragReplay = armedDrag.replay()
                        stopPointerMotion()
                        // Receivers became untouchable on ACTION_DOWN and stay that way
                        // until the injected gesture finishes.
                        val token = if (keepPointer) multiTapSession.beginAction(longTap) else null
                        singleTapReplayPending = keepSingleTapForReplay
                        if (singleTapReplayPending || multiTapSession.longGesturePending) pointer.invalidate()
                        pointerGesturePending = longTap || !dismiss
                        val onFinished: () -> Unit = {
                            pointerGesturePending = false
                            if (token != null) {
                                finishMultiTapAction(token)
                            } else if (singleTapReplayPending) {
                                clearTriggerInteraction()
                            }
                            if (!multiTapSession.active) setEdgeTriggersTouchable(true)
                        }
                        if (longTap) {
                            performLongTap(longTapX, longTapY, pointerPosX, pointerPosY, dragReplay, onFinished)
                        } else if (dismiss) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            animateTriggersAlpha(this)
                        } else {
                            performTap(pointerPosX, pointerPosY, onFinished)
                        }
                        if (!isPointerInsideViewport() && !quickActionPerformed) performQuickAction()
                        if (!keepPointer && !keepSingleTapForReplay) clearTriggerInteraction()
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            val params = WindowManager.LayoutParams()
            val position = SettingsState.triggerPortraitPosition.floatValue.toInt()
            val height = constrainTriggerHeight(SettingsState.triggerPortraitHeight.floatValue, resources.displayMetrics.density).toInt()

            params.format = PixelFormat.TRANSLUCENT
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            params.width = SettingsState.triggerWidth.floatValue.toInt()
            params.height = height
            params.y = (getDisplayMetrics().heightPixels - height - position).coerceAtLeast(0)
            params.gravity = gravity or Gravity.TOP
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            if (fullScreen) {
                params.width = getDisplayMetrics().widthPixels
                params.height = getDisplayMetrics().heightPixels
                params.x = 0
                params.y = 0
                params.gravity = Gravity.TOP or Gravity.LEFT
            }
            this.layoutParams = params
            val exclusionRect = Rect(0, 0, this.layoutParams.width, this.layoutParams.height)
            this.systemGestureExclusionRects = listOf(exclusionRect)
        }
    }

    private fun animateTriggersAlpha(trigger: View) {
        ValueAnimator.ofInt(triggerTransparency.intValue, 255).apply {
            this.duration = TRIGGER_ANIMATION_DURATION
            repeatMode = ValueAnimator.REVERSE
            interpolator = DecelerateInterpolator()
            repeatCount = 1
            addUpdateListener {
                leftTriggerAlpha = it.animatedValue as Int
                rightTriggerAlpha = it.animatedValue as Int
                trigger.invalidate()
            }
        }.start()
    }

    private fun isCoordsInTriggerBounds(trigger: View, x: Float, y: Float): Boolean {
        val location = IntArray(2)
        trigger.getLocationOnScreen(location)

        val rect = Rect(
            location[0],
            location[1],
            location[0] + trigger.width,
            location[1] + trigger.height
        )

        return rect.contains(x.toInt(), y.toInt())
    }

    private fun dispatchPointerGesture(
        stroke: GestureDescription.StrokeDescription,
        onCompleted: () -> Unit,
        onFinished: () -> Unit
    ) {
        val submittedAt = SystemClock.uptimeMillis()
        if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "dispatch $submittedAt duration=${stroke.duration} held=${stroke.willContinue()}")
        val accepted = dispatchGesture(
            GestureDescription.Builder().addStroke(stroke).build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription) {
                    if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "completed $submittedAt after ${SystemClock.uptimeMillis() - submittedAt}ms")
                    onCompleted()
                }
                override fun onCancelled(gestureDescription: GestureDescription) {
                    if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "cancelled $submittedAt after ${SystemClock.uptimeMillis() - submittedAt}ms")
                    onFinished()
                }
            },
            null
        )
        if (!accepted) {
            if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "rejected $submittedAt")
            onFinished()
        }
    }

    private fun performTap(x: Float, y: Float, onFinished: () -> Unit = {}) {
        if (!canPerformTriggerAction() || !isPointerInsideViewport(x, y)) {
            onFinished()
            return
        }
        val path = Path().apply { moveTo(x, y) }
        dispatchPointerGesture(
            GestureDescription.StrokeDescription(path, 0, 100), onFinished, onFinished
        )
    }

    private fun performLongTap(
        fromX: Float, fromY: Float, toX: Float, toY: Float,
        replay: DragReplay?, onFinished: () -> Unit = {}
    ) {
        val start = replay?.start ?: DragPoint(fromX, fromY)
        val end = replay?.end ?: DragPoint(toX, toY)
        if (!canPerformTriggerAction() || !isPointerInsideViewport(start.x, start.y) ||
            !isPointerInsideViewport(end.x, end.y)) {
            onFinished()
            return
        }
        if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "replay ${start.x},${start.y} -> ${end.x},${end.y} duration=${replay?.durationMs ?: 0}")
        val startPath = Path().apply { moveTo(start.x, start.y) }
        if (replay == null) {
            dispatchPointerGesture(
                GestureDescription.StrokeDescription(startPath, 0, LONG_PRESS_REPLAY_DURATION_MS),
                onFinished, onFinished
            )
            return
        }
        val movePath = Path().apply {
            moveTo(start.x, start.y)
            lineTo(end.x, end.y)
        }
        val generation = triggerDisableGeneration
        val holdDuration = LONG_PRESS_REPLAY_DURATION_MS
        val holdStartedAt = SystemClock.uptimeMillis()
        val startStroke = GestureDescription.StrokeDescription(startPath, 0, holdDuration, true)
        dispatchPointerGesture(startStroke, onCompleted = {
            serviceScope.launch {
                // A motionless continuing stroke may complete as soon as DOWN is injected:
                // Android removes duplicate MOVE events and has no UP to wait for. Keep
                // the finger down for real elapsed time before continuing the stroke.
                delay((holdDuration - (SystemClock.uptimeMillis() - holdStartedAt)).coerceAtLeast(0L))
                if (!accessibilityConnected) {
                    onFinished()
                    return@launch
                }
                // End the held stroke even if triggers were disabled during the wait.
                val canMove = canPerformTriggerAction() && generation == triggerDisableGeneration
                if (BuildConfig.DEBUG) Log.d("CursorchikGesture", "continue after ${SystemClock.uptimeMillis() - holdStartedAt}ms move=$canMove")
                val endStroke = startStroke.continueStroke(
                    if (canMove) movePath else startPath,
                    0, if (canMove) replay.durationMs else 1L, false
                )
                dispatchPointerGesture(endStroke, onFinished, onFinished)
            }
        }, onFinished = onFinished)
    }


    private fun isPointerInsideViewport(x: Float = pointerPosX, y: Float = pointerPosY): Boolean {
        val metrics = getDisplayMetrics()
        return isInsideViewport(x, y, metrics.widthPixels, metrics.heightPixels)
    }

    private fun performQuickAction() {
        val metrics = getDisplayMetrics()
        when (quickActionRegion(pointerPosX, pointerPosY, metrics.widthPixels, metrics.heightPixels, pointerSize.floatValue)) {
            QuickActionRegion.ABOVE_LEFT -> performGlobalOrCustomAction(SettingsState.aboveLeftAction.intValue, SettingsState.aboveLeftPackage.value)
            QuickActionRegion.ABOVE_RIGHT -> performGlobalOrCustomAction(SettingsState.aboveRightAction.intValue, SettingsState.aboveRightPackage.value)
            QuickActionRegion.BELOW_LEFT -> performGlobalOrCustomAction(SettingsState.belowLeftAction.intValue, SettingsState.belowLeftPackage.value)
            QuickActionRegion.BELOW_RIGHT -> performGlobalOrCustomAction(SettingsState.belowRightAction.intValue, SettingsState.belowRightPackage.value)
            null -> Unit
        }
    }

    private fun performGlobalOrCustomAction(action: Int, packageName: String = "") {
        if (!canPerformTriggerAction()) return
        val generation = triggerDisableGeneration
        when (action) {
            NO_ACTION -> return
            CAMERA_APP -> {
                val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                this.startActivity(intent)
            }

            BRIGHTNESS -> {
                val brightnessOverlay = controlOverlays.createBrightnessControlOverlay()
                windowManager.addView(brightnessOverlay, brightnessOverlay.layoutParams)
            }

            VOLUME -> {
                val volumeOverlay = controlOverlays.createVolumeControlOverlay()
                windowManager.addView(volumeOverlay, volumeOverlay.layoutParams)
            }

            LOCK_SCREEN_CUSTOM -> {
                if (SettingsState.lockScreenFade.value) {
                    showBlackOverlay {
                        if (canPerformTriggerAction() && generation == triggerDisableGeneration) {
                            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                        }
                    }
                } else {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                }
            }

            OPEN_APP -> {
                if (packageName.isNotEmpty()) {
                    val intent = packageManager.getLaunchIntentForPackage(packageName)
                    intent?.let {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

                        if (keyguardManager.isKeyguardLocked) {
                            swipeUpToUnlock {
                                if (canPerformTriggerAction() && generation == triggerDisableGeneration) {
                                    startActivity(it)
                                }
                            }
                        } else {
                            startActivity(it)
                        }
                    }
                }
            }

            else -> performGlobalAction(action)
        }
        quickActionPerformed = true
    }

    private fun showBlackOverlay(onAnimationEnd: () -> Unit = {}) {
        if (blackOverlay != null) return
        blackOverlay = View(this).apply {
            setBackgroundColor(Color.BLACK)
            alpha = 0f
            val params = WindowManager.LayoutParams()
            params.format = PixelFormat.TRANSLUCENT
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            params.width = getDisplayMetrics().widthPixels
            params.height = getDisplayMetrics().heightPixels
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            this.layoutParams = params
        }
        windowManager.addView(blackOverlay, blackOverlay?.layoutParams)

        blackOverlay?.animate()
            ?.alpha(1f)
            ?.setDuration(200)
            ?.withEndAction {
                serviceHandler.postDelayed({
                    onAnimationEnd()
                }, 100)
            }
            ?.start()

        serviceHandler.postDelayed({ removeBlackOverlay() }, 5000)
    }

    private fun removeBlackOverlay() {
        blackOverlay?.let {
            if (it.parent != null) {
                try {
                    windowManager.removeView(it)
                } catch (e: Exception) {
                    // Ignore
                }
            }
            blackOverlay = null
        }
    }
}
