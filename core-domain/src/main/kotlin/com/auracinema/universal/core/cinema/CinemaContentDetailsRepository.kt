package com.auracinema.universal.core.cinema

/** Adapter boundary for an authorized provider's metadata/details endpoint. */
interface CinemaProviderContentDetailsSource {
    val providerId: String
    fun getDetails(contentId: String): CinemaContent?
}

enum class CinemaContentDetailsFailureReason {
    PROVIDER_NOT_REGISTERED,
    DETAILS_NOT_SUPPORTED,
    SOURCE_UNAVAILABLE,
    SOURCE_ERROR,
    INVALID_PROVIDER_CONTENT
}

data class CinemaContentDetailsFailure(
    val providerId: String,
    val reason: CinemaContentDetailsFailureReason
)

/** A missing content item is distinct from an adapter/provider failure. */
data class CinemaContentDetailsResult(
    val content: CinemaContent? = null,
    val failure: CinemaContentDetailsFailure? = null
) {
    init {
        require(content == null || failure == null) {
            "A details result cannot contain both content and a failure."
        }
    }

    val isFound: Boolean
        get() = content != null
}

/** Provider-neutral contract for requesting a single movie or series details record. */
interface CinemaContentDetailsRepository {
    fun getDetails(providerId: String, contentId: String): CinemaContentDetailsResult
}

/**
 * Resolves details only through a registered provider that declares CONTENT_DETAILS.
 * This layer does not perform network requests or infer playback permissions.
 */
class RegistryBackedCinemaContentDetailsRepository(
    private val registry: CinemaProviderRegistry,
    sources: List<CinemaProviderContentDetailsSource>
) : CinemaContentDetailsRepository {
    private val sourcesByProviderId: Map<String, CinemaProviderContentDetailsSource>

    init {
        require(sources.all { it.providerId.isNotBlank() }) {
            "Provider source ids must not be blank."
        }
        require(sources.map { it.providerId }.distinct().size == sources.size) {
            "Only one details source may be registered per provider id."
        }
        sourcesByProviderId = sources.associateBy { it.providerId }
    }

    override fun getDetails(providerId: String, contentId: String): CinemaContentDetailsResult {
        require(providerId.isNotBlank()) { "Provider id must not be blank." }
        require(contentId.isNotBlank()) { "Content id must not be blank." }

        val registration = registry.find(providerId)
            ?: return failed(providerId, CinemaContentDetailsFailureReason.PROVIDER_NOT_REGISTERED)
        if (!registration.supports(CinemaProviderCapability.CONTENT_DETAILS)) {
            return failed(providerId, CinemaContentDetailsFailureReason.DETAILS_NOT_SUPPORTED)
        }
        val source = sourcesByProviderId[providerId]
            ?: return failed(providerId, CinemaContentDetailsFailureReason.SOURCE_UNAVAILABLE)

        return try {
            val content = source.getDetails(contentId) ?: return CinemaContentDetailsResult()
            if (content.providerId != providerId || content.id != contentId) {
                failed(providerId, CinemaContentDetailsFailureReason.INVALID_PROVIDER_CONTENT)
            } else {
                CinemaContentDetailsResult(content = content)
            }
        } catch (_: Exception) {
            failed(providerId, CinemaContentDetailsFailureReason.SOURCE_ERROR)
        }
    }

    private fun failed(
        providerId: String,
        reason: CinemaContentDetailsFailureReason
    ) = CinemaContentDetailsResult(
        failure = CinemaContentDetailsFailure(providerId, reason)
    )
}
