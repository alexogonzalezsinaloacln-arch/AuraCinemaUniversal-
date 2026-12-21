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
    @Test fun dependencyCyclesAreReported() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("alpha", dependencies = setOf("beta"))))
        registry.register(FakeModule(ModuleDescriptor("beta", dependencies = setOf("alpha"))))
        assertTrue(registry.validateGraph().any { it.contains("Dependency cycle") })
    }

    @Test fun activeDependencyCannotStopWhileDependentIsActive() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("base")))
        registry.register(FakeModule(ModuleDescriptor("feature", dependencies = setOf("base"))))
        registry.activate("base")
        registry.activate("feature")
        val error = runCatching { registry.suspend("base") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertEquals(ModuleState.ACTIVE, registry.snapshot("base")?.state)
    }

    @Test fun failedStartAttemptsBestEffortCleanup() {
        val registry = ModuleRegistry()
        val module = FakeModule(ModuleDescriptor("unstable"), failOnStart = true)
        registry.register(module)
        registry.activate("unstable")
        assertEquals(1, module.stops)
    }

}
