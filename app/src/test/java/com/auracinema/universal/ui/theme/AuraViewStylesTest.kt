package com.auracinema.universal.ui.theme

import android.graphics.drawable.GradientDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AuraViewStylesTest {
    @Test
    fun focusableTileUsesTheSelectedThemePalette() {
        val context = RuntimeEnvironment.getApplication()
        val resting = AuraViewStyles.focusableTile(context, focused = false, palette = AuraThemes.GRAPHITE)
        val focused = AuraViewStyles.focusableTile(context, focused = true, palette = AuraThemes.GRAPHITE)

        assertEquals(AuraThemes.GRAPHITE.surface, resting.color?.defaultColor)
        assertEquals(AuraThemes.GRAPHITE.surfaceFocused, focused.color?.defaultColor)
        assertEquals(
            AuraDesignTokens.Shape.TILE_RADIUS_DP * context.resources.displayMetrics.density,
            resting.cornerRadius,
            0.01f
        )
        assertNotSame(resting, focused)
    }

    @Test
    fun focusableControlUsesSelectedAndFocusedStatesConsistently() {
        val context = RuntimeEnvironment.getApplication()
        val resting = AuraViewStyles.focusableControl(context, focused = false, palette = AuraThemes.GRAPHITE)
        val selected = AuraViewStyles.focusableControl(
            context, focused = false, palette = AuraThemes.GRAPHITE, selected = true
        )
        val focused = AuraViewStyles.focusableControl(context, focused = true, palette = AuraThemes.GRAPHITE)

        assertEquals(AuraThemes.GRAPHITE.surface, resting.color?.defaultColor)
        assertEquals(AuraThemes.GRAPHITE.surfaceFocused, selected.color?.defaultColor)
        assertEquals(AuraThemes.GRAPHITE.surfaceFocused, focused.color?.defaultColor)
        assertNotSame(resting, selected)
    }

    @Test
    fun mediaCardSurfaceUsesTheActivePalette() {
        val context = RuntimeEnvironment.getApplication()
        val card = AuraViewStyles.cardSurface(context, AuraThemes.HIGH_CONTRAST)

        assertEquals(AuraThemes.HIGH_CONTRAST.surfaceElevated, card.color?.defaultColor)
        assertEquals(
            AuraDesignTokens.Shape.CARD_RADIUS_DP * context.resources.displayMetrics.density,
            card.cornerRadius,
            0.01f
        )
        assertTrue(card is GradientDrawable)
    }
}
