package com.auracinema.universal.core.cinema

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CinemaProviderRegistryTest {
    private fun registration(
        id: String,
        capabilities: Set<CinemaProviderCapability> = emptySet()
    ) = CinemaProviderRegistration(
        provider = CinemaProvider(id = id, displayName = id.uppercase()),
        capabilities = capabilities
    )

    @Test
    fun registersAndFindsProviderByStableId() {
        val registry = InMemoryCinemaProviderRegistry()
        val provider = registration("provider-a")

        assertTrue(registry.register(provider))
        assertEquals("PROVIDER-A", registry.find("provider-a")?.provider?.displayName)
    }

    @Test
    fun rejectsDuplicateIdsWithoutReplacingOriginal() {
        val registry = InMemoryCinemaProviderRegistry()
        assertTrue(registry.register(registration("same")))
        assertFalse(registry.register(registration("same", setOf(CinemaProviderCapability.ARTWORK))))

        assertTrue(registry.find("same")?.capabilities?.isEmpty() == true)
        assertEquals(1, registry.all().size)
    }

    @Test
    fun returnsProvidersInDeterministicIdOrder() {
        val registry = InMemoryCinemaProviderRegistry()
        registry.register(registration("z-provider"))
        registry.register(registration("a-provider"))

        assertEquals(listOf("a-provider", "z-provider"), registry.all().map { it.provider.id })
    }

    @Test
    fun filtersProvidersByDeclaredCapability() {
        val registry = InMemoryCinemaProviderRegistry()
        registry.register(registration("search", setOf(CinemaProviderCapability.CATALOG_SEARCH)))
        registry.register(registration("art", setOf(CinemaProviderCapability.ARTWORK)))
        registry.register(registration("both", setOf(
            CinemaProviderCapability.CATALOG_SEARCH,
            CinemaProviderCapability.ARTWORK
        )))

        assertEquals(
            listOf("both", "search"),
            registry.supporting(CinemaProviderCapability.CATALOG_SEARCH).map { it.provider.id }
        )
    }

    @Test
    fun registrationDefensivelyCopiesCapabilitySet() {
        val mutable = mutableSetOf(CinemaProviderCapability.ARTWORK)
        val registration = registration("provider", mutable)
        mutable.clear()

        assertTrue(registration.supports(CinemaProviderCapability.ARTWORK))
        assertEquals(setOf(CinemaProviderCapability.ARTWORK), registration.capabilities)
    }

    @Test
    fun unregisterRemovesProviderAndUnknownIdsAreSafe() {
        val registry = InMemoryCinemaProviderRegistry()
        registry.register(registration("provider"))

        assertTrue(registry.unregister("provider"))
        assertFalse(registry.unregister("missing"))
        assertNull(registry.find("provider"))
        assertTrue(registry.all().isEmpty())
    }
}
