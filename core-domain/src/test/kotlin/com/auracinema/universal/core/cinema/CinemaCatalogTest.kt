package com.auracinema.universal.core.cinema

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaCatalogTest {
    private fun movie(
        id: String,
        title: String,
        provider: String = "provider-a",
        year: Int? = 2024
    ) = CinemaContent(
        id = id,
        providerId = provider,
        title = title,
        kind = CinemaContentKind.MOVIE,
        releaseYear = year,
        genres = setOf("Drama")
    )

    @Test
    fun validatesContentIdentityAndMetadata() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            movie("", "Title")
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            movie("id", "Title").copy(ratingOutOfTen = 10.1)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            movie("id", "Title").copy(runtimeMinutes = 0)
        }
    }

    @Test
    fun movieCannotContainSeriesSeasons() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            movie("id", "Film").copy(seasons = listOf(CinemaSeason(1)))
        }
    }

    @Test
    fun seriesAcceptsSeasonAndEpisodeMetadata() {
        val series = CinemaContent(
            id = "show-1",
            providerId = "provider-a",
            title = "AURA Stories",
            kind = CinemaContentKind.SERIES,
            seasons = listOf(
                CinemaSeason(
                    seasonNumber = 1,
                    episodes = listOf(CinemaEpisode("ep-1", "Pilot", 1, 42))
                )
            )
        )
        assertEquals(1, series.seasons.single().episodes.single().episodeNumber)
    }

    @Test
    fun rejectsDuplicateEpisodeNumbersAndSeasonNumbers() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            CinemaSeason(1, episodes = listOf(
                CinemaEpisode("ep-1", "One", 1),
                CinemaEpisode("ep-2", "Duplicate", 1)
            ))
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            CinemaContent(
                id = "show",
                providerId = "provider",
                title = "Series",
                kind = CinemaContentKind.SERIES,
                seasons = listOf(CinemaSeason(1), CinemaSeason(1, title = "Duplicate"))
            )
        }
    }

    @Test
    fun searchFiltersKindsYearsAndTextCaseInsensitively() {
        val source = listOf(
            movie("1", "The Quiet Sea", year = 2022),
            CinemaContent(
                id = "2",
                providerId = "provider-a",
                title = "A Quiet Night",
                kind = CinemaContentKind.SERIES,
                releaseYear = 2025
            ),
            movie("3", "Loud City", year = 2024)
        )
        val page = CinemaCatalogPolicy.search(
            source,
            CinemaSearchRequest(
                query = " QUIET ",
                kinds = setOf(CinemaContentKind.MOVIE),
                minimumYear = 2020,
                maximumYear = 2024
            )
        )
        assertEquals(listOf("1"), page.items.map { it.id })
        assertEquals(1, page.totalItems)
    }

    @Test
    fun yearFiltersExcludeUnknownYearsSymmetrically() {
        val source = listOf(
            movie("known", "Known year", year = 2020),
            movie("unknown", "Unknown year", year = null)
        )
        val minimumOnly = CinemaCatalogPolicy.search(source, CinemaSearchRequest(minimumYear = 2019))
        val maximumOnly = CinemaCatalogPolicy.search(source, CinemaSearchRequest(maximumYear = 2021))
        assertEquals(listOf("known"), minimumOnly.items.map { it.id })
        assertEquals(listOf("known"), maximumOnly.items.map { it.id })
    }

    @Test
    fun deduplicationChoosesSameRecordRegardlessOfSourceOrder() {
        val first = movie("same", "Zulu")
        val second = movie("same", "Alpha")
        val forward = CinemaCatalogPolicy.search(listOf(first, second), CinemaSearchRequest())
        val reverse = CinemaCatalogPolicy.search(listOf(second, first), CinemaSearchRequest())

        assertEquals(listOf("Alpha"), forward.items.map { it.title })
        assertEquals(forward.items, reverse.items)
        assertEquals(1, forward.totalItems)
    }

    @Test
    fun deduplicatesWithinProviderButKeepsSameIdAcrossProviders() {
        val source = listOf(
            movie("same", "Alpha", "provider-a"),
            movie("same", "Alpha duplicate", "provider-a"),
            movie("same", "Alpha elsewhere", "provider-b")
        )
        val page = CinemaCatalogPolicy.search(source, CinemaSearchRequest())
        assertEquals(2, page.totalItems)
        assertEquals(setOf("provider-a", "provider-b"), page.items.map { it.providerId }.toSet())
    }

    @Test
    fun paginationIsStableAndReportsMoreResults() {
        val source = listOf(movie("3", "Charlie"), movie("1", "Alpha"), movie("2", "Bravo"))
        val first = CinemaCatalogPolicy.search(source, CinemaSearchRequest(pageSize = 2))
        val second = CinemaCatalogPolicy.search(source, CinemaSearchRequest(pageIndex = 1, pageSize = 2))
        assertEquals(listOf("Alpha", "Bravo"), first.items.map { it.title })
        assertTrue(first.hasMore)
        assertEquals(listOf("Charlie"), second.items.map { it.title })
        assertFalse(second.hasMore)
        assertEquals(3, second.totalItems)
    }

    @Test
    fun validatesSearchAndPageBounds() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            CinemaSearchRequest(minimumYear = 2025, maximumYear = 2020)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            CinemaSearchRequest(pageSize = 101)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            CinemaCatalogPage(emptyList(), 0, 10, -1)
        }
    }

    @Test
    fun acceptsWellFormedHttpsAndRejectsMalformedHttpsUrls() {
        assertEquals("https://example.com/poster.jpg",
            CinemaArtwork("https://example.com/poster.jpg", ArtworkKind.POSTER).uri)
        listOf("https://", "https:///missing-host", "https://example.com:99999/path",
            "https://user:pass@example.com/path").forEach { invalid ->
            org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
                CinemaArtwork(invalid, ArtworkKind.POSTER)
            }
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            movie("id", "Title").copy(deepLink = "https://")
        }
    }
}
