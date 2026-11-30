package com.mayank.eyesinteractive.hook

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.Choreographer
import com.mayank.eyesinteractive.ui.theme.LiveIconStyle
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 60/120fps hardware-synchronized Drawable injected directly into Launcher3 / OnePlus Launcher
 * BubbleTextView icons for Eyes Interactive (and previewed inside the Studio).
 */
class LiveEyesIconDrawable(
    style: LiveIconStyle = LiveIconStyle.TRACKING_EYES
) : Drawable(), Choreographer.FrameCallback {

    var iconStyle: LiveIconStyle = style
        set(value) {
            field = value
            invalidateSelf()
        }

    private var isAnimating = false
    private val bgRect = RectF()
    private val pillRect = RectF()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(46, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val scleraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 249, 255)
        style = Paint.Style.FILL
    }
    private val irisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(10, 132, 255)
        style = Paint.Style.FILL
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(9, 13, 24)
        style = Paint.Style.FILL
    }
    private val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
    }

    fun startAnimation() {
        if (isAnimating) return
        isAnimating = true
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopAnimation() {
        isAnimating = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (visible) startAnimation() else stopAnimation()
        return changed
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isAnimating) return
        invalidateSelf()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return

        val size = min(b.width(), b.height()).toFloat()
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val half = size * 0.46f
        val corner = size * 0.24f

        bgRect.set(cx - half, cy - half, cx + half, cy + half)
        bgPaint.shader = LinearGradient(
            bgRect.left, bgRect.top, bgRect.right, bgRect.bottom,
            intArrayOf(Color.rgb(14, 27, 58), Color.rgb(24, 51, 102), Color.rgb(7, 13, 28)),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(bgRect, corner, corner, bgPaint)

        borderPaint.strokeWidth = (size * 0.025f).coerceAtLeast(1.5f)
        borderPaint.shader = LinearGradient(
            bgRect.left, bgRect.top, bgRect.right, bgRect.bottom,
            intArrayOf(Color.argb(200, 255, 255, 255), Color.argb(50, 100, 210, 255), Color.argb(140, 10, 132, 255)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(bgRect, corner, corner, borderPaint)

        when (iconStyle) {
            LiveIconStyle.TRACKING_EYES -> drawTrackingEyes(canvas, cx, cy, size)
            LiveIconStyle.PRECISION_ANALOG_CLOCK -> drawPrecisionClock(canvas, cx, cy, size)
            LiveIconStyle.ORBIT_GLASS -> drawOrbitGlass(canvas, cx, cy, size)
        }
    }

    private fun drawTrackingEyes(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val nowMs = SystemClock.uptimeMillis()
        val lookAngle = (nowMs / 1000.0) * 1.4
        val lookX = (cos(lookAngle) * size * 0.032f).toFloat()
        val lookY = (sin(lookAngle * 0.7) * size * 0.022f).toFloat()

        // Smooth natural blink every ~3.8 seconds
        val blinkCycle = (nowMs % 3800L)
        val eyeOpenScale = when {
            blinkCycle < 90L -> 1f - (blinkCycle / 90f) * 0.88f
            blinkCycle < 180L -> 0.12f + ((blinkCycle - 90L) / 90f) * 0.88f
            else -> 1f
        }

        val pillW = size * 0.72f
        val pillH = size * 0.34f
        pillRect.set(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)

        val eyeOffset = size * 0.165f
        val eyeRadius = size * 0.105f

        listOf(cx - eyeOffset, cx + eyeOffset).forEach { ex ->
            canvas.save()
            canvas.scale(1f, eyeOpenScale, ex, cy)
            canvas.drawCircle(ex, cy, eyeRadius, scleraPaint)
            canvas.drawCircle(ex + lookX, cy + lookY, eyeRadius * 0.56f, irisPaint)
            canvas.drawCircle(ex + lookX, cy + lookY, eyeRadius * 0.27f, pupilPaint)
            canvas.drawCircle(
                ex + lookX - eyeRadius * 0.18f,
                cy + lookY - eyeRadius * 0.18f,
                eyeRadius * 0.16f,
                specularPaint
            )
            canvas.restore()
        }
    }

    private fun drawPrecisionClock(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val cal = Calendar.getInstance()
        val millis = cal.get(Calendar.MILLISECOND)
        val seconds = cal.get(Calendar.SECOND) + millis / 1000f
        val minutes = cal.get(Calendar.MINUTE) + seconds / 60f
        val hours = (cal.get(Calendar.HOUR) % 12) + minutes / 60f

        val dialRadius = size * 0.35f
        canvas.drawCircle(cx, cy, dialRadius, pillPaint)

        // Hour markers
        handPaint.color = Color.argb(180, 255, 255, 255)
        handPaint.strokeWidth = size * 0.016f
        for (i in 0 until 12) {
            val angle = (i * 30.0) * PI / 180.0
            val rIn = dialRadius * if (i % 3 == 0) 0.78f else 0.86f
            val rOut = dialRadius * 0.94f
            canvas.drawLine(
                cx + (sin(angle) * rIn).toFloat(),
                cy - (cos(angle) * rIn).toFloat(),
                cx + (sin(angle) * rOut).toFloat(),
                cy - (cos(angle) * rOut).toFloat(),
                handPaint
            )
        }

        // Hour hand
        drawClockHand(canvas, cx, cy, hours * 30f, dialRadius * 0.52f, size * 0.036f, Color.WHITE)
        // Minute hand
        drawClockHand(canvas, cx, cy, minutes * 6f, dialRadius * 0.76f, size * 0.024f, Color.rgb(220, 232, 255))
        // Sweep second hand (60fps smooth)
        drawClockHand(canvas, cx, cy, seconds * 6f, dialRadius * 0.84f, size * 0.013f, Color.rgb(255, 159, 10))
        canvas.drawCircle(cx, cy, size * 0.025f, specularPaint)
    }

    private fun drawOrbitGlass(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val angle = (SystemClock.uptimeMillis() % 4000L) / 4000f * 360f
        val r = size * 0.30f

        handPaint.color = Color.argb(130, 100, 210, 255)
        handPaint.style = Paint.Style.STROKE
        handPaint.strokeWidth = size * 0.025f
        canvas.drawCircle(cx, cy, r, handPaint)

        val rad = angle * PI / 180.0
        val ox = cx + (cos(rad) * r).toFloat()
        val oy = cy + (sin(rad) * r).toFloat()
        canvas.drawCircle(cx, cy, size * 0.11f, irisPaint)
        canvas.drawCircle(ox, oy, size * 0.055f, specularPaint)
        handPaint.style = Paint.Style.FILL
    }

    private fun drawClockHand(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        degrees: Float,
        length: Float,
        width: Float,
        color: Int
    ) {
        val rad = degrees * PI / 180.0
        handPaint.color = color
        handPaint.strokeWidth = width
        canvas.drawLine(
            cx,
            cy,
            cx + (sin(rad) * length).toFloat(),
            cy - (cos(rad) * length).toFloat(),
            handPaint
        )
    }

    override fun setAlpha(alpha: Int) {
        bgPaint.alpha = alpha
        scleraPaint.alpha = alpha
        irisPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bgPaint.colorFilter = colorFilter
        irisPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
