package com.auracinema.universal.core.cinema

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaContentDetailsRepositoryTest {
    private fun content(id: String = "movie-1", providerId: String = "alpha") = CinemaContent(
        id = id,
        providerId = providerId,
        title = "Example title",
        kind = CinemaContentKind.MOVIE,
        overview = "A test synopsis",
        releaseYear = 2024
    )

    private fun registry(
        id: String = "alpha",
        capabilities: Set<CinemaProviderCapability> =
            setOf(CinemaProviderCapability.CONTENT_DETAILS)
    ) = InMemoryCinemaProviderRegistry().apply {
        register(CinemaProviderRegistration(CinemaProvider(id, id), capabilities))
    }

    private fun source(
        id: String = "alpha",
        block: (String) -> CinemaContent?
    ) = object : CinemaProviderContentDetailsSource {
        override val providerId = id
        override fun getDetails(contentId: String) = block(contentId)
    }

    @Test
    fun returnsDetailsFromRegisteredCapableProvider() {
        val expected = content()
        val repository = RegistryBackedCinemaContentDetailsRepository(
            registry(),
            listOf(source { requested -> if (requested == expected.id) expected else null })
        )

        val result = repository.getDetails("alpha", "movie-1")

        assertEquals(expected, result.content)
        assertNull(result.failure)
        assertTrue(result.isFound)
    }

    @Test
    fun returnsNotFoundWithoutReportingProviderFailure() {
        val repository = RegistryBackedCinemaContentDetailsRepository(
            registry(),
            listOf(source { null })
        )

        val result = repository.getDetails("alpha", "missing")

        assertNull(result.content)
        assertNull(result.failure)
        assertFalse(result.isFound)
    }

    @Test
    fun rejectsUnregisteredProvider() {
        val result = RegistryBackedCinemaContentDetailsRepository(
            InMemoryCinemaProviderRegistry(),
            emptyList()
        ).getDetails("unknown", "movie-1")

        assertEquals(
            CinemaContentDetailsFailureReason.PROVIDER_NOT_REGISTERED,
            result.failure?.reason
        )
    }

    @Test
    fun rejectsProviderWithoutDetailsCapability() {
        val result = RegistryBackedCinemaContentDetailsRepository(
            registry(capabilities = setOf(CinemaProviderCapability.CATALOG_SEARCH)),
            listOf(source { content() })
        ).getDetails("alpha", "movie-1")

        assertEquals(
            CinemaContentDetailsFailureReason.DETAILS_NOT_SUPPORTED,
            result.failure?.reason
        )
    }

    @Test
    fun distinguishesMissingAdapterFromMissingContent() {
        val result = RegistryBackedCinemaContentDetailsRepository(
            registry(),
            emptyList()
        ).getDetails("alpha", "movie-1")

        assertEquals(
            CinemaContentDetailsFailureReason.SOURCE_UNAVAILABLE,
            result.failure?.reason
        )
    }

    @Test
    fun rejectsContentWithMismatchedProviderOrContentIdentity() {
        val repository = RegistryBackedCinemaContentDetailsRepository(
            registry(),
            listOf(source { content(id = "other", providerId = "spoof") })
        )

        val result = repository.getDetails("alpha", "movie-1")

        assertEquals(
            CinemaContentDetailsFailureReason.INVALID_PROVIDER_CONTENT,
            result.failure?.reason
        )
    }

    @Test
    fun isolatesProviderExceptions() {
        val repository = RegistryBackedCinemaContentDetailsRepository(
            registry(),
            listOf(source { throw IllegalStateException("private adapter detail") })
        )

        val result = repository.getDetails("alpha", "movie-1")

        assertEquals(
            CinemaContentDetailsFailureReason.SOURCE_ERROR,
            result.failure?.reason
        )
    }

    @Test
    fun rejectsDuplicateDetailsSources() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            RegistryBackedCinemaContentDetailsRepository(
                registry(),
                listOf(source { null }, source { null })
            )
        }
    }
}
