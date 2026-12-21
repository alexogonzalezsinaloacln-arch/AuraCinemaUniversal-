package com.auracinema.universal.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
    fun eachThemeMeetsTextAndFocusContrastThresholds() {
        AuraThemes.ALL.forEach { theme ->
            assertTrue("${theme.name}: primary text on background", contrastRatio(theme.textPrimary, theme.background) >= 4.5)
            assertTrue("${theme.name}: primary text on surface", contrastRatio(theme.textPrimary, theme.surface) >= 4.5)
            assertTrue("${theme.name}: secondary text on background", contrastRatio(theme.textSecondary, theme.background) >= 4.5)
            assertTrue("${theme.name}: secondary text on surface", contrastRatio(theme.textSecondary, theme.surface) >= 4.5)
            assertTrue("${theme.name}: focus outline", contrastRatio(theme.focusOutline, theme.surfaceFocused) >= 3.0)
        }
    }

    private fun contrastRatio(first: Int, second: Int): Double {
        fun luminance(color: Int): Double {
            fun channel(shift: Int): Double {
                val value = ((color shr shift) and 0xFF) / 255.0
                return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }
        val firstLuminance = luminance(first)
        val secondLuminance = luminance(second)
        return (maxOf(firstLuminance, secondLuminance) + 0.05) /
            (minOf(firstLuminance, secondLuminance) + 0.05)
    }
}
