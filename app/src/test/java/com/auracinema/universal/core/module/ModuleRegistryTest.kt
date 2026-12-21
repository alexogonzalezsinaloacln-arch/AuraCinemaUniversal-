package com.auracinema.universal.core.module

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleRegistryTest {
    private class FakeModule(
        override val descriptor: ModuleDescriptor,
        private val failOnStart: Boolean = false
    ) : AuraModule {
        var starts = 0
        var stops = 0
        override fun onStart() {
            starts++
            if (failOnStart) error("start failed")
        }
        override fun onStop() { stops++ }
    }

    @Test fun activatesOnlyOnDemandAndStopsCleanly() {
        val registry = ModuleRegistry()
        val module = FakeModule(ModuleDescriptor("audio"))
        registry.register(module)
        assertEquals(ModuleState.AVAILABLE, registry.snapshot("audio")?.state)
        assertEquals(ModuleState.ACTIVE, registry.activate("audio").state)
        assertEquals(1, module.starts)
        assertEquals(ModuleState.STOPPED, registry.deactivate("audio").state)
        assertEquals(1, module.stops)
    }

    @Test fun missingDependencyPreventsActivation() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("cinema", dependencies = setOf("media_session"))))
        val error = runCatching { registry.activate("cinema") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun optionalModuleFailureIsContained() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("ambient"), failOnStart = true))
        val result = registry.activate("ambient")
        assertEquals(ModuleState.DEGRADED, result.state)
        assertEquals("start failed", result.lastError)
    }
}
