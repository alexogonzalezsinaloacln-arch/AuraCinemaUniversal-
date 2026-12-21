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

    @Test(expected = IllegalArgumentException::class)
    fun gridRejectsZeroColumns() {
        AuraDpadNavigation.connectGrid(emptyList(), columns = 0)
    }

    private fun assertTrueAllHaveIds(views: List<View>) {
        views.forEach { assertNotEquals(View.NO_ID, it.id) }
    }
}
