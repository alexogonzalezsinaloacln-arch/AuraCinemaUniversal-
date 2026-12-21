package com.auracinema.universal.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Small, versioned settings store for global AURA preferences.
 * Writes are asynchronous; values are namespaced and have safe defaults.
 */
class AuraSettings(context: Context) {
    private val preferences: SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val storedSchemaVersion = preferences.getInt(KEY_SCHEMA_VERSION, 0)

    /**
     * Older app versions must not write settings created by a newer schema.
     * Reads remain available with this version's known defaults.
     */
    val isReadOnlyForFutureSchema: Boolean = storedSchemaVersion > SCHEMA_VERSION

    init {
        val storedVersion = storedSchemaVersion
        val migrationTarget = AuraSettingsSchemaMigration.targetVersion(
            storedVersion = storedVersion,
            currentVersion = SCHEMA_VERSION
        )
        if (migrationTarget != null) {
            // Version 0 had no schema marker; its existing keys remain valid in v1.
            // Future schema versions are never downgraded or rewritten.
            preferences.edit().putInt(KEY_SCHEMA_VERSION, migrationTarget).apply()
        }
    }

    var themeId: String
        get() = preferences.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
        set(value) {
            checkWritable()
            require(value.matches(Regex("[a-z][a-z0-9_.-]*")))
            preferences.edit().putString(KEY_THEME, value).apply()
        }

    var reduceMotion: Boolean
        get() = preferences.getBoolean(KEY_REDUCE_MOTION, false)
        set(value) {
            checkWritable()
            preferences.edit().putBoolean(KEY_REDUCE_MOTION, value).apply()
        }

    var animationsEnabled: Boolean
        get() = preferences.getBoolean(KEY_ANIMATIONS, true)
        set(value) {
            checkWritable()
            preferences.edit().putBoolean(KEY_ANIMATIONS, value).apply()
        }

    /** True when the current first-run onboarding version has been completed or skipped. */
    val shouldShowOnboarding: Boolean
        get() = preferences.getInt(KEY_ONBOARDING_COMPLETED_VERSION, 0) < CURRENT_ONBOARDING_VERSION

    fun completeOnboarding() {
        checkWritable()
        preferences.edit()
            .putInt(KEY_ONBOARDING_COMPLETED_VERSION, CURRENT_ONBOARDING_VERSION)
            .apply()
    }

    var screensaverEnabled: Boolean
        get() = preferences.getBoolean(KEY_SCREENSAVER, true)
        set(value) {
            checkWritable()
            preferences.edit().putBoolean(KEY_SCREENSAVER, value).apply()
        }

    private fun checkWritable() {
        check(!isReadOnlyForFutureSchema) {
            "Settings are read-only because they were created by a newer AURA schema."
        }
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val CURRENT_ONBOARDING_VERSION = 1
        private const val PREFERENCES_NAME = "aura_core_settings_v1"
        private const val KEY_SCHEMA_VERSION = "settings_schema_version"
        private const val KEY_THEME = "theme_id"
        private const val KEY_REDUCE_MOTION = "reduce_motion"
        private const val KEY_ANIMATIONS = "animations_enabled"
        private const val KEY_SCREENSAVER = "screensaver_enabled"
        private const val KEY_ONBOARDING_COMPLETED_VERSION = "onboarding_completed_version"
        private const val DEFAULT_THEME = "cinema_gold"
    }
}

/** Pure version policy so migration decisions can be unit-tested without Android runtime APIs. */
internal object AuraSettingsSchemaMigration {
    fun targetVersion(storedVersion: Int, currentVersion: Int): Int? {
        require(currentVersion >= 1) { "Current schema version must be positive." }
        return if (storedVersion < currentVersion) currentVersion else null
    }
}
