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
class AuroraDrawable(private val theme: Int = 0) : Drawable() {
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
            backgroundColors(),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(bounds, paint)

        val angle = phase * (Math.PI * 2.0)
        drawGlow(
            canvas,
            width * (0.18f + 0.10f * sin(angle).toFloat()),
            height * (0.18f + 0.08f * cos(angle * 0.8).toFloat()),
            width * 0.78f,
            glowColors(0)
        )
        drawGlow(
            canvas,
            width * (0.92f - 0.12f * cos(angle * 0.7).toFloat()),
            height * (0.58f + 0.12f * sin(angle).toFloat()),
            width * 0.72f,
            glowColors(1)
        )
        drawGlow(
            canvas,
            width * (0.48f + 0.08f * sin(angle * 0.55).toFloat()),
            height * 0.98f,
            width * 0.90f,
            glowColors(2)
        )
        paint.shader = null
    }

    private fun backgroundColors(): IntArray = when (theme) {
        1 -> intArrayOf(Color.rgb(5, 14, 26), Color.rgb(7, 31, 48), Color.rgb(5, 18, 34))
        2 -> intArrayOf(Color.rgb(24, 7, 20), Color.rgb(43, 13, 35), Color.rgb(22, 8, 25))
        3 -> intArrayOf(Color.rgb(5, 19, 16), Color.rgb(10, 35, 29), Color.rgb(5, 20, 17))
        4 -> intArrayOf(Color.BLACK, Color.rgb(5, 5, 8), Color.BLACK)
        5 -> intArrayOf(Color.rgb(5, 8, 14), Color.rgb(10, 14, 23), Color.rgb(4, 7, 12))
        6 -> intArrayOf(Color.BLACK, Color.BLACK, Color.BLACK)
        7 -> intArrayOf(Color.rgb(248, 249, 253), Color.rgb(239, 241, 250), Color.rgb(251, 252, 255))
        else -> intArrayOf(Color.rgb(7, 9, 20), Color.rgb(19, 14, 39), Color.rgb(8, 14, 29))
    }

    private fun glowColors(layer: Int): IntArray {
        val rgb = when (theme) {
            1 -> intArrayOf(Color.rgb(32, 164, 220), Color.rgb(28, 102, 175), Color.rgb(58, 190, 210))[layer]
            2 -> intArrayOf(Color.rgb(230, 72, 150), Color.rgb(190, 52, 125), Color.rgb(244, 110, 170))[layer]
            3 -> intArrayOf(Color.rgb(40, 190, 128), Color.rgb(24, 128, 100), Color.rgb(92, 210, 145))[layer]
            4 -> intArrayOf(Color.rgb(70, 70, 82), Color.rgb(42, 42, 52), Color.rgb(88, 88, 100))[layer]
            5 -> intArrayOf(Color.rgb(40, 48, 62), Color.rgb(28, 35, 48), Color.rgb(55, 62, 76))[layer]
            6 -> intArrayOf(Color.rgb(12, 12, 14), Color.rgb(8, 8, 10), Color.rgb(16, 16, 18))[layer]
            7 -> intArrayOf(Color.rgb(190, 174, 255), Color.rgb(164, 207, 255), Color.rgb(249, 190, 220))[layer]
            else -> intArrayOf(Color.rgb(116, 65, 224), Color.rgb(48, 113, 204), Color.rgb(155, 74, 197))[layer]
        }
        return intArrayOf(Color.argb(72, Color.red(rgb), Color.green(rgb), Color.blue(rgb)),
            Color.argb(25, Color.red(rgb), Color.green(rgb), Color.blue(rgb)), Color.TRANSPARENT)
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
