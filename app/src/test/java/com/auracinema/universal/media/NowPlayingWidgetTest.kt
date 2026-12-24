package com.auracinema.universal.media

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import com.auracinema.universal.ui.theme.AuraDesignTokens
import com.auracinema.universal.ui.theme.AuraThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NowPlayingWidgetTest {
    @Test
    fun widgetUsesTheActiveThemeAndStartsHidden() {
        val context = RuntimeEnvironment.getApplication()
        val widget = NowPlayingWidget(context, AuraThemes.GRAPHITE)
        val background = widget.background as GradientDrawable

        assertEquals(View.GONE, widget.visibility)
        assertEquals(AuraThemes.GRAPHITE.surfaceElevated, background.color?.defaultColor)
        assertEquals(4, widget.childCount)
    }

    @Test
    fun widgetExposesTransportControlsInRemoteNavigationOrder() {
        val context = RuntimeEnvironment.getApplication()
        val widget = NowPlayingWidget(context, AuraThemes.CINEMA_GOLD)
        val controls = widget.focusableControls()

        assertEquals(3, controls.size)
        assertEquals(widget.getChildAt(1).id, controls[0].id)
        assertEquals(controls[1].id, controls[0].nextFocusRightId)
        assertEquals(controls[2].id, controls[1].nextFocusRightId)
        assertEquals(View.NO_ID, controls[2].nextFocusRightId)
    }

    @Test
    fun transportControlsExposeStableSemanticFocusTags() {
        val context = RuntimeEnvironment.getApplication()
        val widget = NowPlayingWidget(context, AuraThemes.CINEMA_GOLD)
        val controls = widget.focusableControls()

        assertEquals("now-playing:previous", controls[0].tag)
        assertEquals("now-playing:play-pause", controls[1].tag)
        assertEquals("now-playing:next", controls[2].tag)
    }

    @Test
    fun transportControlsMeetTheMinimumRemoteTargetSize() {
        val context = RuntimeEnvironment.getApplication()
        val widget = NowPlayingWidget(context, AuraThemes.CINEMA_GOLD)
        val minimum = (AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP *
            context.resources.displayMetrics.density).toInt()

        for (index in 1 until widget.childCount) {
            val control = widget.getChildAt(index) as TextView
            assertTrue(control.isFocusable)
            assertTrue(control.minWidth >= minimum)
            assertTrue(control.minHeight >= minimum)
        }
    }

    @Test
    fun transportControlsUseTheSharedFocusedSurface() {
        val context = RuntimeEnvironment.getApplication()
        val widget = NowPlayingWidget(context, AuraThemes.HIGH_CONTRAST)
        val control = widget.getChildAt(1) as TextView
        val background = control.background as GradientDrawable

        assertEquals(AuraThemes.HIGH_CONTRAST.surface, background.color?.defaultColor)
        assertTrue(control.contentDescription.isNotBlank())
    }
}
