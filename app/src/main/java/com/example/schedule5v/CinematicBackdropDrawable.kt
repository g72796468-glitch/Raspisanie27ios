package com.example.schedule5v

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max

/**
 * A lightweight, original cinematic city-at-dusk backdrop for the 5В interface.
 * Drawn in code so it stays sharp on every screen density and needs no network images.
 */
class CinematicBackdropDrawable(
    private val light: Boolean = false
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var drawableAlpha = 255
    private var phase = 0.5f

    fun setPhase(value: Float) {
        phase = value.coerceIn(0f, 1f)
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val save = canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.saveLayerAlpha(0f, 0f, w, h, drawableAlpha)

        val top = if (light) Color.rgb(225, 231, 248) else Color.rgb(7, 9, 22)
        val middle = if (light) Color.rgb(222, 214, 242) else Color.rgb(42, 24, 67)
        val bottom = if (light) Color.rgb(238, 230, 239) else Color.rgb(12, 14, 30)
        paint.shader = LinearGradient(0f, 0f, w * 0.22f, h, intArrayOf(top, middle, bottom), floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            w * 0.78f, h * 0.19f, max(w, h) * 0.62f,
            if (light) intArrayOf(0x66F4A8B8.toInt(), 0x22A78BCE.toInt(), 0x00000000.toInt())
            else intArrayOf(0x88F06B83.toInt(), 0x446F4AB4.toInt(), 0x00000000.toInt()),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        // Distant sunset disc and atmospheric halo.
        val sunX = w * 0.78f
        val sunY = h * 0.34f
        val sunR = w * (0.184f + 0.012f * phase)
        glowPaint.shader = RadialGradient(
            sunX, sunY, sunR * 1.65f,
            intArrayOf(0x44FFB48C.toInt(), 0x22F18AA7.toInt(), 0x00000000.toInt()),
            floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, sunY, sunR * 1.65f, glowPaint)
        paint.color = if (light) 0x33FFFFFF.toInt() else 0x22FFC0A6.toInt()
        canvas.drawCircle(sunX, sunY, sunR, paint)

        val horizon = h * 0.61f
        // Layered city silhouettes.
        drawSkyline(canvas, w, h, horizon + h * 0.035f, 0.72f, if (light) 0x1C4E4C73.toInt() else 0x663B285D.toInt())
        drawSkyline(canvas, w, h, horizon + h * 0.105f, 1f, if (light) 0x28504A70.toInt() else 0x99402B5C.toInt())

        // Perspective road / light trails create a subtle open-world depth cue.
        val road = Path().apply {
            moveTo(w * 0.39f, h)
            lineTo(w * 0.47f, horizon + h * 0.16f)
            lineTo(w * 0.61f, horizon + h * 0.16f)
            lineTo(w * 0.88f, h)
            close()
        }
        paint.shader = LinearGradient(0f, horizon, 0f, h,
            if (light) 0x1AFFFFFF.toInt() else 0x553B2D68.toInt(),
            if (light) 0x08FFFFFF.toInt() else 0x663C234E.toInt(),
            Shader.TileMode.CLAMP)
        canvas.drawPath(road, paint)
        paint.shader = null

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) 0x228A75B5.toInt() else 0x668D79E8.toInt()
            strokeWidth = max(1f, w * 0.0015f)
            style = Paint.Style.STROKE
        }
        canvas.drawLine(w * 0.53f, horizon + h * 0.17f, w * 0.50f, h, linePaint)
        linePaint.color = if (light) 0x22D18E9B.toInt() else 0x557A6DE0.toInt()
        canvas.drawLine(w * 0.59f, horizon + h * 0.17f, w * 0.82f, h, linePaint)
        canvas.drawLine(w * 0.48f, horizon + h * 0.17f, w * 0.20f, h, linePaint)

        // Fine horizon lines and restrained neon accents.
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) 0x337F6DAE.toInt() else 0x668E72F0.toInt()
            strokeWidth = max(1f, w * 0.002f)
        }
        canvas.drawLine(0f, horizon + h * 0.12f, w, horizon + h * 0.12f, accent)
        accent.color = if (light) 0x22E28BAA.toInt() else 0x557A5DE0.toInt()
        canvas.drawLine(w * 0.06f, horizon + h * 0.18f, w * 0.37f, horizon + h * 0.18f, accent)

        canvas.restoreToCount(save)
    }

    private fun drawSkyline(canvas: Canvas, width: Float, height: Float, base: Float, scale: Float, tint: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint }
        val buildings = listOf(
            0.00f to 0.16f, 0.07f to 0.24f, 0.15f to 0.13f, 0.22f to 0.31f,
            0.31f to 0.20f, 0.40f to 0.28f, 0.51f to 0.17f, 0.60f to 0.27f,
            0.71f to 0.19f, 0.80f to 0.29f, 0.91f to 0.16f
        )
        buildings.forEachIndexed { index, pair ->
            val x = width * pair.first
            val bw = width * (0.055f + (index % 3) * 0.012f)
            val bh = height * pair.second * scale
            canvas.drawRect(x, base - bh, x + bw, height, p)
            if (index % 2 == 0) {
                val antenna = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    strokeWidth = max(1f, width * 0.0018f)
                }
                canvas.drawLine(x + bw * 0.55f, base - bh, x + bw * 0.55f, base - bh - height * 0.035f, antenna)
            }
        }
        // Sparse window glints, deliberately low contrast behind app content.
        val window = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) 0x22FFFFFF.toInt() else 0x44E9B5FF.toInt()
        }
        for (i in 0..28) {
            val x = width * ((i * 37 % 97) / 100f)
            val y = base - height * (0.025f + (i % 7) * 0.012f) * scale
            canvas.drawRect(x, y, x + max(1f, width * 0.003f), y + max(1f, height * 0.004f), window)
        }
    }

    override fun setAlpha(alpha: Int) { drawableAlpha = alpha.coerceIn(0, 255); invalidateSelf() }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}