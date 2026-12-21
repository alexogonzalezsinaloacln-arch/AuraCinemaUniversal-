package com.auracinema.universal.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuraSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clearPreferences() {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun cleanPreferences() {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun missingSchemaMarkerMigratesWithoutLosingExistingSettings() {
        val legacy = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        legacy.edit().putString("theme_id", "midnight").putBoolean("reduce_motion", true).commit()

        AuraSettings(context)

        assertEquals(1, legacy.getInt("settings_schema_version", 0))
        assertEquals("midnight", legacy.getString("theme_id", null))
        assertTrue(legacy.getBoolean("reduce_motion", false))
    }

    @Test
    fun settingsPersistAcrossInstances() {
        val first = AuraSettings(context)
        first.themeId = "cinema_gold_custom"
        first.reduceMotion = true
        first.animationsEnabled = false
        first.screensaverEnabled = false

        val reloaded = AuraSettings(context)
        assertEquals("cinema_gold_custom", reloaded.themeId)
        assertTrue(reloaded.reduceMotion)
        assertFalse(reloaded.animationsEnabled)
        assertFalse(reloaded.screensaverEnabled)
    }

    @Test
    fun onboardingCompletionPersistsAcrossInstances() {
        assertTrue(AuraSettings(context).shouldShowOnboarding)
        AuraSettings(context).completeOnboarding()
        assertFalse(AuraSettings(context).shouldShowOnboarding)
    }

    @Test
    fun futureSchemaVersionIsNotDowngraded() {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        preferences.edit().putInt("settings_schema_version", 99).commit()

        AuraSettings(context)

        assertEquals(99, preferences.getInt("settings_schema_version", 0))
    }

    @Test
    fun invalidThemeIdIsRejected() {
        val settings = AuraSettings(context)
        assertTrue(runCatching { settings.themeId = "Invalid Theme" }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun migrationPolicyDoesNotDowngradeNewerSchema() {
        assertNull(AuraSettingsSchemaMigration.targetVersion(storedVersion = 4, currentVersion = 3))
    }

    companion object {
        private const val PREFERENCES_NAME = "aura_core_settings_v1"
    }
}
