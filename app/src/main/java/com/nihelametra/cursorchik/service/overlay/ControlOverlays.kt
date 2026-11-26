package com.nihelametra.cursorchik.service.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatTextView
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.platform.getDisplayMetrics
import kotlin.math.abs

/** Owned by the accessibility service; created only after its WindowManager is ready. */
internal class ControlOverlays(private val context: Context, private val windowManager: WindowManager) {
    private fun createControlOverlay(
        initialValueProvider: () -> Int,
        valueUpdater: (deltaY: Float, initialValue: Int) -> Int,
        stringResourceId: Int,
        valueTransformer: (value: Int) -> Int
    ): View {
        val initialValue = initialValueProvider()
        val message = createMessageOverlay()
        message.updateAnimation(0, valueTransformer(initialValue))
        message.alpha = 0f
        message.translationY = 100f
        message.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(200)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        val infoText = context.getString(stringResourceId)
        message.setText(infoText)
        return object : FrameLayout(context) {
            private var yPosition: Float = 0f

            fun removeOverlay() {
                yPosition = 0f
                message.animate()
                    .alpha(0f)
                    .translationY(100f)
                    .setDuration(200)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .withEndAction {
                        if (parent != null) {
                            windowManager.removeView(this)
                        }
                    }
                    .start()
            }

            @SuppressLint("ClickableViewAccessibility")
            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        yPosition = event.y
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val deltaY = event.y - yPosition
                        if (abs(deltaY) > 5) {
                            val newValue = valueUpdater(deltaY, initialValue)
                            message.updateAnimation(newValue - initialValue, valueTransformer(newValue))
                        }
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        removeOverlay()
                    }
                }
                return true
            }

            init {
                clipChildren = false
            }
        }.apply {
            requestFocus()
            setOnKeyListener { _, keyCode, _ ->
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    removeOverlay()
                    true
                } else false
            }

            val messageWidth = minOf(context.getDisplayMetrics().widthPixels, context.getDisplayMetrics().heightPixels) - 60
            val messageBottomMargin = if(context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 100 else 50
            val params = WindowManager.LayoutParams()
            params.format = PixelFormat.TRANSLUCENT
            params.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            params.width = context.getDisplayMetrics().widthPixels
            params.height = context.getDisplayMetrics().heightPixels
            params.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            this.layoutParams = params
            val messageLayoutParams = FrameLayout.LayoutParams(
                messageWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = (messageBottomMargin * context.resources.displayMetrics.density).toInt()
            }
            this.addView(message, messageLayoutParams)
        }
    }

    fun createBrightnessControlOverlay(): View {
        return createControlOverlay(
            initialValueProvider = { Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) },
            valueUpdater = { deltaY: Float, initial: Int -> changeBrightness(-deltaY, initial) },
            stringResourceId = R.string.brightness_info_overlay,
            valueTransformer = { it } // Brightness is already 0-255
        )
    }

    fun createVolumeControlOverlay(): View {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return createControlOverlay(
            initialValueProvider = { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) },
            valueUpdater = { deltaY: Float, initial: Int -> changeVolume(-deltaY, initial) },
            stringResourceId = R.string.volume_info_overlay,
            valueTransformer = { (it * 255) / maxVolume }
        )
    }

    private fun changeBrightness(deltaY: Float, initialBrightness: Int): Int {
        val currentBrightness = Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS
        )
        val newBrightness = (initialBrightness + (deltaY.toInt() / 3)).coerceIn(1, 255)
        if (newBrightness != currentBrightness) {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                newBrightness
            )
        }
        return newBrightness
    }

    private fun changeVolume(deltaY: Float, initialVolume: Int): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val newVolume = (initialVolume + (deltaY.toInt() / 16)).coerceIn(0, maxVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, AudioManager.FLAG_SHOW_UI)
        return newVolume
    }


    class MessageOverlayView(context: Context) : LinearLayout(context) {
        private val textView: AppCompatTextView = AppCompatTextView(context)
        private val circularProgressBar: CircularProgressBar

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            // Add padding so it's not edge to edge
            val padding = (16 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)

            textView.apply {
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
            }
            addView(textView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.0f))

            circularProgressBar = CircularProgressBar(context).apply {
                setMax(100)
                setProgress(100)
                val size = (48 * resources.displayMetrics.density).toInt()
                layoutParams = LayoutParams(size, size)
            }
            addView(circularProgressBar)
        }

        fun setText(message: String) {
            textView.text = message
            textView.visibility = VISIBLE
        }

        @Suppress("UNUSED_PARAMETER")
        fun updateAnimation(valueDelta: Int, value: Int) {
            // Convert value (0-255) to progress percentage (0-100)
            val progress = (value * 100 / 255).coerceIn(0, 100)
            circularProgressBar.setProgress(progress)
        }

        inner class CircularProgressBar(context: Context) : View(context) {
            private val paint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeWidth = 4 * resources.displayMetrics.density
                color = Color.WHITE
            }

            private val textPaint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                textSize = 18 * resources.displayMetrics.density
                color = Color.WHITE
            }

            private var max: Int = 100
            private var progress: Int = 0

            fun setMax(max: Int) {
                this.max = max
                invalidate()
            }

            fun setProgress(progress: Int) {
                this.progress = progress.coerceIn(0, max)
                invalidate()
            }

            override fun onDraw(canvas: Canvas) {
                val centerX = width / 2f
                val centerY = height / 2f
                val radius = Math.min(centerX, centerY) - paint.strokeWidth

                // Draw background ring (optional, for better visibility)
                val backgroundPaint = Paint().apply {
                    isAntiAlias = true
                    style = Paint.Style.STROKE
                    strokeWidth = paint.strokeWidth
                    color = Color.GRAY
                    alpha = 100
                }
                canvas.drawCircle(centerX, centerY, radius, backgroundPaint)

                // Draw progress ring (decreasing counter-clockwise)
                // Android canvas draws angles clockwise from 3 o'clock position
                // To go counter-clockwise, we use negative sweep angle
                val sweepAngle = (progress * 360 / max).toFloat()
                canvas.drawArc(
                    centerX - radius, centerY - radius,
                    centerX + radius, centerY + radius,
                    270f, // Start at 12 o'clock position
                    -sweepAngle, // Negative for counter-clockwise
                    false,
                    paint
                )

                // Draw progress text in center
                val text = "$progress"
                val textBounds = Rect()
                textPaint.getTextBounds(text, 0, text.length, textBounds)
                val textHeight = textBounds.height()
                canvas.drawText(text, centerX, centerY + textHeight / 2, textPaint)
            }

            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                // Make it square
                val size = Math.min(
                    MeasureSpec.getSize(widthMeasureSpec),
                    MeasureSpec.getSize(heightMeasureSpec)
                )
                val diameter = (48 * resources.displayMetrics.density).toInt()
                val finalSize = Math.max(size, diameter)
                setMeasuredDimension(finalSize, finalSize)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createMessageOverlay(): MessageOverlayView {
        return MessageOverlayView(context).apply {
            clipChildren = false
            clipToPadding = false
            val backgroundDrawable = GradientDrawable()
            backgroundDrawable.shape = GradientDrawable.RECTANGLE
            backgroundDrawable.setColor(Color.DKGRAY)
            val cornerRadius = 24 * context.resources.displayMetrics.density
            backgroundDrawable.cornerRadius = cornerRadius
            background = backgroundDrawable
            val padding = (16 * context.resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
    }


}
