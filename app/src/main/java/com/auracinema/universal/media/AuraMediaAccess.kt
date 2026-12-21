package com.auracinema.universal.media

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Explicit user-controlled entry point for cross-app media session access.
 * AURA never enables notification access silently or reads notification text.
 */
object AuraMediaAccess {
    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_NOTIFICATION_LISTENERS
        ).orEmpty()
        val expected = ComponentName(context, AuraMediaNotificationListener::class.java)
        return enabledListeners.split(':').any { flattened ->
            ComponentName.unflattenFromString(flattened) == expected
        }
    }

    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun openSettings(activity: Activity): Boolean =
        runCatching {
            activity.startActivity(settingsIntent())
            true
        }.getOrDefault(false)
}
