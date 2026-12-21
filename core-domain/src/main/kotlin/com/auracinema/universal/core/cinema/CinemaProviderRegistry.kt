package com.auracinema.universal.core.cinema

/**
 * Features a provider explicitly exposes to AURA.
 *
 * A capability is a statement about supported metadata/catalog operations only;
 * it does not grant playback, subscription, or DRM rights.
 */
enum class CinemaProviderCapability {
    CATALOG_SEARCH,
    CONTENT_DETAILS,
    ARTWORK,
    AVAILABILITY,
    PROVIDER_DEEP_LINKS
}

/** Immutable registration snapshot for a provider and its declared capabilities. */
class CinemaProviderRegistration(
    val provider: CinemaProvider,
    capabilities: Set<CinemaProviderCapability>
) {
    private val declaredCapabilities = capabilities.toSet()

    val capabilities: Set<CinemaProviderCapability>
        get() = declaredCapabilities.toSet()

    fun supports(capability: CinemaProviderCapability): Boolean =
        capability in declaredCapabilities
}

/** Provider registry contract; implementations must return stable snapshots. */
interface CinemaProviderRegistry {
    fun register(registration: CinemaProviderRegistration): Boolean
    fun unregister(providerId: String): Boolean
    fun find(providerId: String): CinemaProviderRegistration?
    fun all(): List<CinemaProviderRegistration>
    fun supporting(capability: CinemaProviderCapability): List<CinemaProviderRegistration>
}

/**
 * Thread-safe in-memory registry for built-in and test providers.
 * Duplicate IDs are rejected instead of silently replacing a provider.
 */
class InMemoryCinemaProviderRegistry : CinemaProviderRegistry {
    private val registrations = linkedMapOf<String, CinemaProviderRegistration>()

    @Synchronized
    override fun register(registration: CinemaProviderRegistration): Boolean {
        val id = registration.provider.id
        if (id in registrations) return false
        registrations[id] = CinemaProviderRegistration(
            provider = registration.provider,
            capabilities = registration.capabilities
        )
        return true
    }

    @Synchronized
    override fun unregister(providerId: String): Boolean =
        registrations.remove(providerId) != null

    @Synchronized
    override fun find(providerId: String): CinemaProviderRegistration? =
        registrations[providerId]?.let {
            CinemaProviderRegistration(it.provider, it.capabilities)
        }

    @Synchronized
    override fun all(): List<CinemaProviderRegistration> =
        registrations.values
            .sortedBy { it.provider.id }
            .map { CinemaProviderRegistration(it.provider, it.capabilities) }

    @Synchronized
    override fun supporting(
        capability: CinemaProviderCapability
    ): List<CinemaProviderRegistration> =
        registrations.values
            .filter { it.supports(capability) }
            .sortedBy { it.provider.id }
            .map { CinemaProviderRegistration(it.provider, it.capabilities) }
}
