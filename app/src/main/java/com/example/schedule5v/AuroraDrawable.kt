package com.example.schedule5v

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft animated aurora background. Motion stays behind interactive UI.
 */
class AuroraDrawable : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f

    fun setPhase(value: Float) {
        phase = value.coerceIn(0f, 1f)
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat().coerceAtLeast(1f)
        val height = bounds.height().toFloat().coerceAtLeast(1f)
        paint.shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(Color.rgb(7, 9, 20), Color.rgb(19, 14, 39), Color.rgb(8, 14, 29)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(bounds, paint)

        val angle = phase * (Math.PI * 2.0)
        drawGlow(
            canvas,
            width * (0.18f + 0.10f * sin(angle).toFloat()),
            height * (0.18f + 0.08f * cos(angle * 0.8).toFloat()),
            width * 0.78f,
            intArrayOf(Color.argb(82, 116, 65, 224), Color.argb(34, 86, 66, 190), Color.TRANSPARENT)
        )
        drawGlow(
            canvas,
            width * (0.92f - 0.12f * cos(angle * 0.7).toFloat()),
            height * (0.58f + 0.12f * sin(angle).toFloat()),
            width * 0.72f,
            intArrayOf(Color.argb(62, 48, 113, 204), Color.argb(25, 68, 74, 164), Color.TRANSPARENT)
        )
        drawGlow(
            canvas,
            width * (0.48f + 0.08f * sin(angle * 0.55).toFloat()),
            height * 0.98f,
            width * 0.90f,
            intArrayOf(Color.argb(46, 155, 74, 197), Color.argb(18, 110, 63, 160), Color.TRANSPARENT)
        )
        paint.shader = null
    }

    private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, colors: IntArray) {
        paint.shader = RadialGradient(
            x, y, radius, colors, floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, radius, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
