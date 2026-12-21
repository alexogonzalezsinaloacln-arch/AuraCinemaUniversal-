package com.auracinema.universal.core.cinema

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaCatalogRepositoryTest {
    private fun content(id: String, providerId: String, title: String = id) = CinemaContent(
        id = id,
        providerId = providerId,
        title = title,
        kind = CinemaContentKind.MOVIE,
        releaseYear = 2024
    )

    private fun registry(vararg providers: Pair<String, Set<CinemaProviderCapability>>) =
        InMemoryCinemaProviderRegistry().apply {
            providers.forEach { (id, capabilities) ->
                register(CinemaProviderRegistration(CinemaProvider(id, id), capabilities))
            }
        }

    private fun source(
        id: String,
        block: (CinemaProviderSearchRequest) -> List<CinemaContent>
    ) = object : CinemaProviderCatalogSource {
        override val providerId = id
        override fun search(request: CinemaProviderSearchRequest) = block(request)
    }

    @Test
    fun aggregatesOnlyRegisteredProvidersWithCatalogCapability() {
        val registry = registry(
            "alpha" to setOf(CinemaProviderCapability.CATALOG_SEARCH),
            "beta" to setOf(CinemaProviderCapability.CONTENT_DETAILS)
        )
        val repository = RegistryBackedCinemaCatalogRepository(
            registry,
            listOf(
                source("alpha") { listOf(content("1", "alpha", "Zeta")) },
                source("beta") { listOf(content("2", "beta", "Alpha")) },
                source("unregistered") { listOf(content("3", "unregistered")) }
            )
        )

        val result = repository.search(CinemaSearchRequest())

        assertEquals(listOf("Zeta"), result.page.items.map { it.title })
        assertTrue(result.providerFailures.isEmpty())
    }

    @Test
    fun combinesBeforeSortingDeduplicationAndPagination() {
        val registry = registry(
            "alpha" to setOf(CinemaProviderCapability.CATALOG_SEARCH),
            "beta" to setOf(CinemaProviderCapability.CATALOG_SEARCH)
        )
        val repository = RegistryBackedCinemaCatalogRepository(
            registry,
            listOf(
                source("alpha") {
                    listOf(content("same", "alpha", "Bravo"), content("a", "alpha", "Alpha"))
                },
                source("beta") {
                    listOf(content("same", "beta", "Charlie"), content("b", "beta", "Delta"))
                }
            )
        )

        val result = repository.search(CinemaSearchRequest(pageSize = 2))

        assertEquals(listOf("Alpha", "Bravo"), result.page.items.map { it.title })
        assertEquals(4, result.page.totalItems)
        assertTrue(result.page.hasMore)
    }

    @Test
    fun isolatesProviderExceptionsAndReturnsHealthyProviderResults() {
        val registry = registry(
            "broken" to setOf(CinemaProviderCapability.CATALOG_SEARCH),
            "healthy" to setOf(CinemaProviderCapability.CATALOG_SEARCH)
        )
        val repository = RegistryBackedCinemaCatalogRepository(
            registry,
            listOf(
                source("broken") { throw IllegalStateException("private adapter detail") },
                source("healthy") { listOf(content("1", "healthy")) }
            )
        )

        val result = repository.search(CinemaSearchRequest())

        assertEquals(listOf("healthy"), result.page.items.map { it.providerId })
        assertEquals(
            listOf(CinemaProviderFailure("broken", CinemaProviderFailureReason.SOURCE_ERROR)),
            result.providerFailures
        )
    }

    @Test
    fun rejectsResultsClaimingAnotherProviderIdentity() {
        val registry = registry(
            "alpha" to setOf(CinemaProviderCapability.CATALOG_SEARCH),
            "beta" to setOf(CinemaProviderCapability.CATALOG_SEARCH)
        )
        val repository = RegistryBackedCinemaCatalogRepository(
            registry,
            listOf(
                source("alpha") { listOf(content("spoof", "beta")) },
                source("beta") { listOf(content("valid", "beta")) }
            )
        )

        val result = repository.search(CinemaSearchRequest())

        assertEquals(listOf("valid"), result.page.items.map { it.id })
        assertEquals(
            listOf(CinemaProviderFailure("alpha", CinemaProviderFailureReason.INVALID_PROVIDER_CONTENT)),
            result.providerFailures
        )
    }

    @Test
    fun rejectsDuplicateSourceIds() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            RegistryBackedCinemaCatalogRepository(
                InMemoryCinemaProviderRegistry(),
                listOf(source("same") { emptyList() }, source("same") { emptyList() })
            )
        }
    }

    @Test
    fun forwardsNormalizedSearchFiltersWithoutProviderSpecificPagination() {
        val registry = registry("alpha" to setOf(CinemaProviderCapability.CATALOG_SEARCH))
        var received: CinemaProviderSearchRequest? = null
        val repository = RegistryBackedCinemaCatalogRepository(
            registry,
            listOf(source("alpha") {
                received = it
                listOf(content("1", "alpha"))
            })
        )

        repository.search(
            CinemaSearchRequest(
                query = "  drama ",
                kinds = setOf(CinemaContentKind.MOVIE),
                minimumYear = 2000,
                maximumYear = 2025,
                pageIndex = 3,
                pageSize = 7
            )
        )

        assertEquals("drama", received?.query)
        assertEquals(setOf(CinemaContentKind.MOVIE), received?.kinds)
        assertEquals(2000, received?.minimumYear)
        assertEquals(2025, received?.maximumYear)
    }
}
