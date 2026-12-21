package com.auracinema.universal.feature.home

import com.auracinema.universal.core.catalog.AppCategory

/** User-facing Home sections; filtering policy remains in the shared domain layer. */
enum class HomeFilter(
    val label: String,
    val categories: Set<AppCategory>? = null,
    val favoritesOnly: Boolean = false
) {
    ALL("TODAS"),
    FAVORITES("FAVORITOS", favoritesOnly = true),
    CINEMA("CINE", setOf(AppCategory.STREAMING, AppCategory.VIDEO_PLAYER)),
    MUSIC("MÚSICA", setOf(AppCategory.MUSIC))
}
