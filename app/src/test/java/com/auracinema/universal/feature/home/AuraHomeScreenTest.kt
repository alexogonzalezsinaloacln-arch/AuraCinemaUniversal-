package com.auracinema.universal.feature.home

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import com.auracinema.universal.ui.theme.AuraThemes

@RunWith(RobolectricTestRunner::class)
class AuraHomeScreenTest {
    @Test
    fun buildsHomeHierarchyWithSearchCatalogAndNowPlaying() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {}
        )

        val root = screen.build()

        assertNotNull(root)
        assertNotNull(screen.searchInput)
        assertNotNull(screen.appContainer)
        assertNotNull(screen.nowPlayingWidget)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,
            screen.searchInput.layoutParams.width)
        assertTrue(screen.searchInput.isSingleLine)
        assertEquals(View.GONE, screen.nowPlayingWidget.visibility)
    }

    @Test
    fun navigationContainsAllHomeSectionsAndIsRemoteFocusable() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {}
        )

        val root = screen.build() as LinearLayout
        val nav = root.getChildAt(6) as LinearLayout

        assertEquals(4, nav.childCount)
        for (index in 0 until nav.childCount) {
            assertTrue(nav.getChildAt(index).isFocusable)
        }
    }
}
