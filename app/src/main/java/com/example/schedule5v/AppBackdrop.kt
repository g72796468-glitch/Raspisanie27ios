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
            val bitmap = context.contentResolver.openInputStream(android.net.Uri.parse(rawUri))
                ?.use { BitmapFactory.decodeStream(it) } ?: return fallback
            val photo = BitmapDrawable(context.resources, bitmap).apply { gravity = Gravity.FILL }
            val scrim = ColorDrawable(if (light) 0x55FFFFFF else 0x99070A18.toInt())
            LayerDrawable(arrayOf(photo, scrim))
        } catch (_: Exception) {
            context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE).edit()
                .remove(MainActivity.KEY_CUSTOM_WALLPAPER).apply()
            fallback
        }
    }
}