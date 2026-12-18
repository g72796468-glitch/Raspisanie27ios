package com.example.schedule5v

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.Spinner

/**
 * Shared motion language for the 5В screens: short, soft entrances and tactile press feedback.
 * Animations are skipped when the system has disabled animator animations.
 */
object UiMotion {
    private val spring = Interpolator { t ->
        (1.0 - kotlin.math.exp(-7.2 * t) * kotlin.math.cos(10.5 * t)).toFloat()
    }

    fun open(activity: Activity, intent: Intent) {
        activity.startActivity(intent)
        activity.overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit)
    }

    fun close(activity: Activity) {
        activity.finish()
        activity.overridePendingTransition(R.anim.screen_pop_enter, R.anim.screen_pop_exit)
    }

    private fun animationsEnabled(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()

    fun enter(view: View, delayMs: Long = 0L, distanceDp: Int = 16, durationMs: Long = 480L) {
        if (!animationsEnabled()) {
            view.alpha = 1f
            view.translationY = 0f
            view.translationX = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        val density = view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = distanceDp * density
        view.scaleX = 0.975f
        view.scaleY = 0.975f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(delayMs.coerceAtMost(360L))
            .setDuration(durationMs)
            .setInterpolator(spring)
            .start()
    }

    fun cascade(container: ViewGroup, startDelayMs: Long = 35L, stepMs: Long = 48L) {
        if (!animationsEnabled()) return
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)
            if (child.visibility == View.VISIBLE) {
                enter(child, startDelayMs + index * stepMs, 13, 440L)
            }
        }
    }

    fun press(view: View, haptic: Boolean = true) {
        if (!view.isClickable || view is EditText || view is CompoundButton || view is Spinner) return
        view.isHapticFeedbackEnabled = haptic
        view.setOnTouchListener { target, event ->
            if (animationsEnabled()) {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (haptic) target.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        target.animate().cancel()
                        target.animate().scaleX(0.975f).scaleY(0.975f)
                            .setDuration(105L).setInterpolator(DecelerateInterpolator()).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                        target.animate().scaleX(1f).scaleY(1f)
                            .setDuration(360L).setInterpolator(spring).start()
                    }
                }
            }
            false
        }
    }

    fun installPressFeedback(root: View, haptic: Boolean = true) {
        if (root.isClickable) press(root, haptic)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) installPressFeedback(root.getChildAt(index), haptic)
        }
    }
}
