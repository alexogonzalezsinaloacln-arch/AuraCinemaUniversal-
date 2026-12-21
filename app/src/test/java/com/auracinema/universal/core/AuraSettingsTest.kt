package com.auracinema.universal.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuraSettingsTest {
    @Test
    fun missingSchemaMarkerMigratesToCurrentVersion() {
        assertEquals(1, AuraSettingsSchemaMigration.targetVersion(storedVersion = 0, currentVersion = 1))
    }

    @Test
    fun olderSchemaMigratesDirectlyToCurrentVersion() {
        assertEquals(3, AuraSettingsSchemaMigration.targetVersion(storedVersion = 1, currentVersion = 3))
    }

    @Test
    fun currentSchemaDoesNotNeedMigration() {
        assertNull(AuraSettingsSchemaMigration.targetVersion(storedVersion = 1, currentVersion = 1))
    }

    @Test
    fun newerSchemaIsNeverDowngraded() {
        assertNull(AuraSettingsSchemaMigration.targetVersion(storedVersion = 4, currentVersion = 3))
    }

    @Test(expected = IllegalArgumentException::class)
    fun currentSchemaVersionMustBePositive() {
        AuraSettingsSchemaMigration.targetVersion(storedVersion = 0, currentVersion = 0)
    }
}
