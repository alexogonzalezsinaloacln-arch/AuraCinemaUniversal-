package com.auracinema.universal.media

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational

/**
 * PiP entry point for video surfaces owned by AURA.
 *
 * This helper deliberately does not attempt to force another app into PiP.
 * Third-party apps must implement their own Android PiP handoff.
 */
object AuraPictureInPicture {
    fun isSupported(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    fun enter(
        activity: Activity,
        width: Int = 16,
        height: Int = 9
    ): Boolean {
        if (!isSupported(activity) || activity.isInPictureInPictureMode) return false
        if (width <= 0 || height <= 0) return false

        return runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(width, height))
                .build()
            activity.enterPictureInPictureMode(params)
        }.getOrDefault(false)
    }

    fun updateAspectRatio(activity: Activity, width: Int, height: Int): Boolean {
        if (!isSupported(activity) || width <= 0 || height <= 0) return false
        return runCatching {
            activity.setPictureInPictureParams(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(width, height))
                    .build()
            )
            true
        }.getOrDefault(false)
    }
}
