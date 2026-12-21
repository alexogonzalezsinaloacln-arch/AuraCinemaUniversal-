package com.auracinema.universal.feature.home

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import com.auracinema.universal.ui.theme.AuraThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuraHomeScreenTest {
    @Test
    fun buildsHomeHierarchyWithSearchCatalogAndNowPlaying() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.GRAPHITE,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = {}
        )

        screen.build()
        val widgetBackground = screen.nowPlayingWidget.background as GradientDrawable
        assertEquals(AuraThemes.GRAPHITE.surface, widgetBackground.color?.defaultColor)

        assertNotNull(screen.searchInput)
        assertNotNull(screen.appContainer)
        assertNotNull(screen.nowPlayingWidget)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, screen.searchInput.layoutParams.width)
        assertTrue(screen.searchInput.isSingleLine)
        assertEquals(View.GONE, screen.nowPlayingWidget.visibility)
    }

    @Test
    fun emptyCatalogStateRemainsFocusableAndReturnsUpToSearch() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = {}
        )

        screen.build()
        val emptyState = screen.createEmptyCatalogState("No hay aplicaciones disponibles")

        assertTrue(emptyState.isFocusable)
        assertEquals(screen.searchInput.id, emptyState.nextFocusUpId)
        assertEquals("No hay aplicaciones disponibles", emptyState.text)
        assertNotNull(emptyState.background)
    }


    @Test
    fun installedAndDiscoverTabsAreVisibleAndRemoteFocusable() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = {}
        )
        val root = screen.build() as LinearLayout
        val tabs = root.getChildAt(7) as LinearLayout

        assertEquals(2, tabs.childCount)
        assertTrue(tabs.getChildAt(0).isFocusable)
        assertTrue(tabs.getChildAt(1).isFocusable)
        assertEquals("INSTALLED", (tabs.getChildAt(0) as android.widget.TextView).text)
        assertEquals("DISCOVER", (tabs.getChildAt(1) as android.widget.TextView).text)
    }

    @Test
    fun discoverCategoryCardIsFocusableAndInvokesStoreHandoff() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val screen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = {}
        )
        var selectedCategory: String? = null
        val callbackScreen = AuraHomeScreen(
            activity = activity,
            palette = AuraThemes.CINEMA_GOLD,
            selectedFilter = { HomeFilter.ALL },
            onSearchChanged = {},
            onFilterSelected = {},
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = { selectedCategory = it }
        )
        val card = callbackScreen.createDiscoverCategoryCard("Música", "Audio")

        assertTrue(card.isFocusable)
        card.performClick()
        assertEquals("Música", selectedCategory)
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
            onThemeSelected = {},
            onCatalogModeSelected = {},
            onDiscoverCategorySelected = {}
        )

        val root = screen.build() as LinearLayout
        val navigation = root.getChildAt(6) as LinearLayout

        assertEquals(4, navigation.childCount)
        for (index in 0 until navigation.childCount) {
            assertTrue(navigation.getChildAt(index).isFocusable)
        }
    }
}
