package com.auracinema.universal.ui.theme

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AuraDpadNavigationTest {
    @Test
    fun gridCreatesExplicitLinksAndHandlesShortFinalRow() {
        val context = RuntimeEnvironment.getApplication()
        val views = List(6) { View(context) }

        AuraDpadNavigation.connectGrid(views, columns = 4, upBoundaryId = 9001)

        assertEquals(views[1].id, views[0].nextFocusRightId)
        assertEquals(View.NO_ID, views[0].nextFocusLeftId)
        assertEquals(views[5].id, views[2].nextFocusDownId)
        assertEquals(views[5].id, views[3].nextFocusDownId)
        assertEquals(views[5].id, views[4].nextFocusRightId)
        assertEquals(View.NO_ID, views[5].nextFocusRightId)
        assertEquals(views[1].id, views[5].nextFocusUpId)
        assertEquals(9001, views[0].nextFocusUpId)
        assertTrueAllHaveIds(views)
    }

    @Test
    fun linearNavigationDoesNotWrapAtEdges() {
        val context = RuntimeEnvironment.getApplication()
        val views = List(3) { View(context) }

        AuraDpadNavigation.connectLinear(views)

        assertEquals(View.NO_ID, views.first().nextFocusLeftId)
        assertEquals(views[1].id, views.first().nextFocusRightId)
        assertEquals(views[1].id, views.last().nextFocusLeftId)
        assertEquals(View.NO_ID, views.last().nextFocusRightId)
    }

    @Test
    fun homeNavigationConnectsThemeSearchAndApplicationRegions() {
        val context = RuntimeEnvironment.getApplication()
        val themes = List(3) { View(context) }
        val search = View(context)
        val apps = List(5) { View(context) }

        AuraDpadNavigation.connectHomeNavigation(
            themeControls = themes,
            searchField = search,
            appTiles = apps,
            columns = 4
        )

        assertEquals(search.id, themes.last().nextFocusDownId)
        assertEquals(themes.last().id, search.nextFocusUpId)
        assertEquals(apps.first().id, search.nextFocusDownId)
        assertEquals(search.id, apps.first().nextFocusUpId)
        assertEquals(apps[4].id, apps[0].nextFocusDownId)
        assertEquals(View.NO_ID, apps.last().nextFocusDownId)
        assertTrueAllHaveIds(themes + listOf(search) + apps)
    }

    @Test
    fun homeNavigationKeepsSearchUsableWhenNoAppsMatch() {
        val context = RuntimeEnvironment.getApplication()
        val themes = List(2) { View(context) }
        val search = View(context)

        AuraDpadNavigation.connectHomeNavigation(
            themeControls = themes,
            searchField = search,
            appTiles = emptyList(),
            columns = 4
        )

        assertEquals(themes.last().id, search.nextFocusUpId)
        assertEquals(View.NO_ID, search.nextFocusDownId)
        assertEquals(search.id, themes.last().nextFocusDownId)
    }

    @Test
    fun homeNavigationContinuesFromApplicationGridIntoMediaControls() {
        val context = RuntimeEnvironment.getApplication()
        val search = View(context)
        val apps = List(5) { View(context) }
        val media = List(3) { View(context) }

        AuraDpadNavigation.connectHomeNavigation(
            themeControls = emptyList(),
            searchField = search,
            appTiles = apps,
            columns = 4,
            bottomControls = media
        )

        assertEquals(apps.first().id, search.nextFocusDownId)
        assertEquals(media.first().id, apps.last().nextFocusDownId)
        assertEquals(apps.last().id, media.first().nextFocusUpId)
        assertEquals(media[1].id, media[0].nextFocusRightId)
        assertEquals(View.NO_ID, media.last().nextFocusRightId)
        assertTrueAllHaveIds(listOf(search) + apps + media)
    }

    @Test
    fun emptyApplicationResultsConnectSearchDirectlyToMediaControls() {
        val context = RuntimeEnvironment.getApplication()
        val search = View(context)
        val media = List(2) { View(context) }

        AuraDpadNavigation.connectHomeNavigation(
            themeControls = emptyList(),
            searchField = search,
            appTiles = emptyList(),
            columns = 4,
            bottomControls = media
        )

        assertEquals(media.first().id, search.nextFocusDownId)
        assertEquals(search.id, media.first().nextFocusUpId)
    }

    @Test
    fun everyColumnInFinalApplicationRowCanMoveDownToMediaControls() {
        val context = RuntimeEnvironment.getApplication()
        val search = View(context)
        val apps = List(6) { View(context) }
        val media = List(3) { View(context) }

        AuraDpadNavigation.connectHomeNavigation(
            themeControls = emptyList(),
            searchField = search,
            appTiles = apps,
            columns = 4,
            bottomControls = media
        )

        assertEquals(media[0].id, apps[4].nextFocusDownId)
        assertEquals(media[1].id, apps[5].nextFocusDownId)
        assertEquals(apps[4].id, media[0].nextFocusUpId)
        assertEquals(apps[5].id, media[1].nextFocusUpId)
        assertEquals(apps[5].id, media[2].nextFocusUpId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridRejectsZeroColumns() {
        AuraDpadNavigation.connectGrid(emptyList(), columns = 0)
    }

    private fun assertTrueAllHaveIds(views: List<View>) {
        views.forEach { assertNotEquals(View.NO_ID, it.id) }
    }
}
