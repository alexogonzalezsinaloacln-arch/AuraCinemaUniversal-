package com.auracinema.universal.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertEquals
import org.junit.Test

class AuraThemesTest {
    @Test
    fun exposesThreeDistinctBuiltInThemes() {
        assertEquals(3, AuraThemes.ALL.size)
        assertEquals(
            listOf("cinema_gold", "graphite", "high_contrast"),
            AuraThemes.ALL.map { it.id }
        )
        assertNotEquals(AuraThemes.CINEMA_GOLD.background, AuraThemes.GRAPHITE.background)
        assertNotEquals(AuraThemes.GRAPHITE.textPrimary, AuraThemes.HIGH_CONTRAST.textPrimary)
    }

    @Test
    fun unknownOrMissingThemeFallsBackToCinemaGold() {
        assertSame(AuraThemes.CINEMA_GOLD, AuraThemes.fromId(null))
        assertSame(AuraThemes.CINEMA_GOLD, AuraThemes.fromId("not-a-theme"))
    }

    @Test
    fun eachThemeHasVisibleFocusAndReadableTextTokens() {
        AuraThemes.ALL.forEach { theme ->
            assertNotEquals(theme.surface, theme.surfaceFocused)
            assertNotEquals(theme.textPrimary, theme.background)
            assertNotEquals(theme.focusOutline, theme.surfaceFocused)
        }
    }
}
