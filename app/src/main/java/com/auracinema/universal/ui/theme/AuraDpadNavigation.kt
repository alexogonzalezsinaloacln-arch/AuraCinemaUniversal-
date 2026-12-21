package com.auracinema.universal.ui.theme

import android.view.View

/**
 * Assigns explicit Android focus IDs for remote-control navigation.
 * Missing neighbors are intentionally left unset so focus cannot wrap unexpectedly.
 */
object AuraDpadNavigation {
    fun connectLinear(views: List<View>) {
        views.forEachIndexed { index, view ->
            ensureId(view)
            view.nextFocusLeftId = views.getOrNull(index - 1)?.let(::ensureId) ?: View.NO_ID
            view.nextFocusRightId = views.getOrNull(index + 1)?.let(::ensureId) ?: View.NO_ID
        }
    }

    /**
     * Connects a row-major grid. For a shorter adjacent row, vertical movement
     * selects the nearest existing column instead of losing focus.
     */
    fun connectGrid(views: List<View>, columns: Int, upBoundaryId: Int? = null) {
        require(columns > 0) { "columns must be greater than zero" }
        views.forEachIndexed { index, view ->
            ensureId(view)
            val row = index / columns
            val column = index % columns
            view.nextFocusLeftId = if (column > 0) ensureId(views[index - 1]) else View.NO_ID
            view.nextFocusRightId = if (column < columns - 1 && index + 1 < views.size) {
                ensureId(views[index + 1])
            } else {
                View.NO_ID
            }

            view.nextFocusUpId = if (row == 0) {
                upBoundaryId ?: View.NO_ID
            } else {
                val previousRowStart = (row - 1) * columns
                val previousRowSize = minOf(columns, views.size - previousRowStart)
                ensureId(views[previousRowStart + minOf(column, previousRowSize - 1)])
            }

            val nextRowStart = (row + 1) * columns
            view.nextFocusDownId = if (nextRowStart >= views.size) {
                View.NO_ID
            } else {
                val nextRowSize = minOf(columns, views.size - nextRowStart)
                ensureId(views[nextRowStart + minOf(column, nextRowSize - 1)])
            }
        }
    }

    /**
     * Connects the home screen's three focus regions as one predictable remote path:
     * theme chips -> search field -> row-major application grid.
     */
    fun connectHomeNavigation(
        themeControls: List<View>,
        searchField: View,
        appTiles: List<View>,
        columns: Int,
        bottomControls: List<View> = emptyList()
    ) {
        require(columns > 0) { "columns must be greater than zero" }
        connectLinear(themeControls)
        val searchId = ensureId(searchField)
        val lastThemeControl = themeControls.lastOrNull()
        if (lastThemeControl != null) {
            lastThemeControl.nextFocusDownId = searchId
            searchField.nextFocusUpId = ensureId(lastThemeControl)
        } else {
            searchField.nextFocusUpId = View.NO_ID
        }
        val firstBottomControl = bottomControls.firstOrNull()?.let(::ensureId)
        searchField.nextFocusDownId = appTiles.firstOrNull()?.let(::ensureId)
            ?: firstBottomControl ?: View.NO_ID
        connectGrid(appTiles, columns = columns, upBoundaryId = searchId)
        connectLinear(bottomControls)
        val lastApp = appTiles.lastOrNull()
        if (firstBottomControl != null && appTiles.isNotEmpty()) {
            val lastRowStart = ((appTiles.size - 1) / columns) * columns
            val lastRow = appTiles.drop(lastRowStart)
            lastRow.forEachIndexed { column, tile ->
                tile.nextFocusDownId = ensureId(bottomControls[minOf(column, bottomControls.lastIndex)])
            }
            bottomControls.forEachIndexed { index, control ->
                val matchingApp = lastRow.getOrNull(minOf(index, lastRow.lastIndex))
                control.nextFocusUpId = matchingApp?.let(::ensureId) ?: searchId
            }
        } else if (firstBottomControl != null) {
            bottomControls.forEach { it.nextFocusUpId = searchId }
        }
    }

    private fun ensureId(view: View): Int {
        if (view.id == View.NO_ID) view.id = View.generateViewId()
        return view.id
    }
}
