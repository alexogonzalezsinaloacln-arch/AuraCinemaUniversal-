package com.auracinema.universal

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoverCategoryFilterTest {
    private val categories = listOf(
        DiscoverCategory("Streaming", "Películas, series y televisión"),
        DiscoverCategory("Música", "Reproductores y servicios de audio"),
        DiscoverCategory("Reproductores", "Reproductores de vídeo y formatos locales"),
        DiscoverCategory("Smart Home", "Control de hogar y dispositivos conectados"),
        DiscoverCategory("Juegos", "Juegos compatibles con Android TV"),
        DiscoverCategory("Herramientas", "Utilidades y aplicaciones para tu pantalla")
    )

    @Test
    fun blankQueryReturnsAllCategoriesInOriginalOrder() {
        assertEquals(categories, filterDiscoverCategories(categories, "  "))
    }

    @Test
    fun queryMatchesCategoryTitleIgnoringCase() {
        assertEquals(
            listOf(categories[3]),
            filterDiscoverCategories(categories, "sMaRt hOmE")
        )
    }

    @Test
    fun queryMatchesCategoryDescription() {
        assertEquals(
            listOf(categories[0]),
            filterDiscoverCategories(categories, "series")
        )
    }

    @Test
    fun unmatchedQueryReturnsNoCategories() {
        assertEquals(emptyList<DiscoverCategory>(), filterDiscoverCategories(categories, "podcasts xyz"))
    }
}
