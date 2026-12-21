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

        assertTrue(resting is GradientDrawable)
        assertEquals(AuraThemes.GRAPHITE.surface, resting.color?.defaultColor)
        assertEquals(AuraThemes.GRAPHITE.surfaceFocused, focused.color?.defaultColor)
        assertEquals(
            AuraDesignTokens.Shape.TILE_RADIUS_DP * context.resources.displayMetrics.density,
            resting.cornerRadius,
            0.01f
        )
        assertNotSame(resting, focused)
    }
}
