package com.auracinema.universal.core.cinema

/**
 * Search input sent to one provider. Pagination is intentionally omitted:
 * the repository paginates once, after combining all provider results.
 */
data class CinemaProviderSearchRequest(
    val query: String,
    val kinds: Set<CinemaContentKind>,
    val minimumYear: Int?,
    val maximumYear: Int?
)

/** Adapter boundary for an authorized provider catalog metadata source. */
interface CinemaProviderCatalogSource {
    val providerId: String
    fun search(request: CinemaProviderSearchRequest): List<CinemaContent>
}

enum class CinemaProviderFailureReason {
    SOURCE_UNAVAILABLE,
    SOURCE_ERROR,
    INVALID_PROVIDER_CONTENT
}

data class CinemaProviderFailure(
    val providerId: String,
    val reason: CinemaProviderFailureReason
)

data class CinemaCatalogSearchResult(
    val page: CinemaCatalogPage,
    val providerFailures: List<CinemaProviderFailure>
) {
    init {
        require(providerFailures.map { it.providerId }.distinct().size == providerFailures.size) {
            "Provider failures must be unique."
        }
    }
}

/** Aggregates registered, catalog-capable providers into one deterministic page. */
interface CinemaCatalogRepository {
    fun search(request: CinemaSearchRequest): CinemaCatalogSearchResult
}

/**
 * Registry-backed repository. Provider failures are isolated so one unavailable
 * metadata source cannot prevent other registered sources from returning results.
 *
 * This class performs no networking and makes no assumptions about playback rights.
 */
class RegistryBackedCinemaCatalogRepository(
    private val registry: CinemaProviderRegistry,
    sources: List<CinemaProviderCatalogSource>
) : CinemaCatalogRepository {
    private val sourcesByProviderId: Map<String, CinemaProviderCatalogSource>

    init {
        require(sources.all { it.providerId.isNotBlank() }) {
            "Provider source ids must not be blank."
        }
        require(sources.map { it.providerId }.distinct().size == sources.size) {
            "Only one catalog source may be registered per provider id."
        }
        sourcesByProviderId = sources.associateBy { it.providerId }
    }

    override fun search(request: CinemaSearchRequest): CinemaCatalogSearchResult {
        val providerRequest = CinemaProviderSearchRequest(
            query = request.query.trim(),
            kinds = request.kinds.toSet(),
            minimumYear = request.minimumYear,
            maximumYear = request.maximumYear
        )
        val combined = mutableListOf<CinemaContent>()
        val failures = mutableListOf<CinemaProviderFailure>()

        registry.supporting(CinemaProviderCapability.CATALOG_SEARCH)
            .sortedBy { it.provider.id }
            .forEach { registration ->
                val providerId = registration.provider.id
                val source = sourcesByProviderId[providerId]
                if (source == null) {
                    failures += CinemaProviderFailure(
                        providerId,
                        CinemaProviderFailureReason.SOURCE_UNAVAILABLE
                    )
                    return@forEach
                }
                try {
                    val results = source.search(providerRequest)
                    if (results.any { it.providerId != providerId }) {
                        failures += CinemaProviderFailure(
                            providerId,
                            CinemaProviderFailureReason.INVALID_PROVIDER_CONTENT
                        )
                    } else {
                        combined += results
                    }
                } catch (_: Exception) {
                    failures += CinemaProviderFailure(
                        providerId,
                        CinemaProviderFailureReason.SOURCE_ERROR
                    )
                }
            }

        return CinemaCatalogSearchResult(
            page = CinemaCatalogPolicy.search(combined, request),
            providerFailures = failures
        )
    }
}
