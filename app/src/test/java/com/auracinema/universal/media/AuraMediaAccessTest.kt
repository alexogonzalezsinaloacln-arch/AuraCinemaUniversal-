package com.auracinema.universal.media

import android.content.ComponentName
import android.provider.Settings
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuraMediaAccessTest {
    private val context = RuntimeEnvironment.getApplication()

    @After
    fun clearEnabledListeners() {
        Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            null
        )
    }

    @Test
    fun accessIsFalseWhenNoNotificationListenerIsEnabled() {
        Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            ""
        )

        assertFalse(AuraMediaAccess.isNotificationAccessGranted(context))
    }

    @Test
    fun accessRequiresTheExactAuraListenerComponent() {
        val other = ComponentName("com.example.other", "com.example.other.Listener")
        Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            other.flattenToString()
        )
        assertFalse(AuraMediaAccess.isNotificationAccessGranted(context))

        val aura = ComponentName(context, AuraMediaNotificationListener::class.java)
        Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            listOf(other.flattenToString(), aura.flattenToString()).joinToString(":")
        )
        assertTrue(AuraMediaAccess.isNotificationAccessGranted(context))
    }

    @Test
    fun settingsIntentTargetsNotificationListenerSettings() {
        assertTrue(
            AuraMediaAccess.settingsIntent().action ==
                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
        )
    }
}
