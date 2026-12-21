package com.auracinema.universal.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.View

/**
 * Applies focus motion while respecting Android's system animator setting.
 * If animations are disabled by the user, focus changes are immediate.
 */
object AuraMotion {
    fun resolveDuration(requestedDurationMs: Long, animationsEnabled: Boolean): Long {
        require(requestedDurationMs >= 0L) { "requestedDurationMs must not be negative" }
        return if (animationsEnabled) requestedDurationMs else 0L
    }

    fun animateScale(view: View, targetScale: Float, requestedDurationMs: Long) {
        require(targetScale > 0f) { "targetScale must be greater than zero" }
        val duration = resolveDuration(requestedDurationMs, areSystemAnimationsEnabled(view.context))
        view.animate().cancel()
        if (duration == 0L) {
            view.scaleX = targetScale
            view.scaleY = targetScale
        } else {
            view.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(duration)
                .start()
        }
    }

    private fun areSystemAnimationsEnabled(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) > 0f
            }.getOrDefault(true)
        }
    }
}
