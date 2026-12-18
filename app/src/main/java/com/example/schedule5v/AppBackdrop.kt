package com.example.schedule5v

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity

/** Shared user-selected photo backdrop for all full-screen sections. */
object AppBackdrop {
    fun create(context: Context, light: Boolean, fallback: Drawable?): Drawable? {
        val rawUri = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            .getString(MainActivity.KEY_CUSTOM_WALLPAPER, null)
        if (rawUri.isNullOrBlank()) return fallback
        return try {
            val uri = android.net.Uri.parse(rawUri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (uri.scheme == "file") {
                BitmapFactory.decodeFile(uri.path, bounds)
            } else {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            }
            var sample = 1
            while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
            val bitmap = if (uri.scheme == "file") {
                BitmapFactory.decodeFile(uri.path, options)
            } else {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            } ?: return fallback
            val photo = BitmapDrawable(context.resources, bitmap).apply { gravity = Gravity.FILL }
            val dim = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(MainActivity.KEY_WALLPAPER_DIM, 60).coerceIn(30, 100)
            val alpha = (dim * 255 / 100) shl 24
            val scrim = ColorDrawable(if (light) alpha or 0x00FFFFFF else alpha or 0x00070A18)
            LayerDrawable(arrayOf(photo, scrim))
        } catch (_: Exception) {
            context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).edit()
                .remove(MainActivity.KEY_CUSTOM_WALLPAPER).apply()
            fallback
        }
    }
}