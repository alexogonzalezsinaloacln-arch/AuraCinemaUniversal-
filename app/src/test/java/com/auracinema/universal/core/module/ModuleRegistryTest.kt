package com.auracinema.universal.core.module

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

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

    @Test fun invalidDependencyIdIsRejectedAtRegistrationEvenIfSetWasMutated() {
        val dependencies = mutableSetOf("base")
        val descriptor = ModuleDescriptor("feature", dependencies = dependencies)
        dependencies += "Invalid ID"
        val registry = ModuleRegistry()
        val error = runCatching { registry.register(FakeModule(descriptor)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun selfDependencyIsRejected() {
        val error = runCatching {
            ModuleDescriptor("feature", dependencies = setOf("feature"))
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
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

    @Test fun degradedModuleCannotBeReactivatedWithoutRecovery() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("unstable"), failOnStart = true))
        assertEquals(ModuleState.DEGRADED, registry.activate("unstable").state)
        val error = runCatching { registry.activate("unstable") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun disablingDegradedModulePreservesDiagnosticState() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("unstable"), failOnStart = true))
        registry.activate("unstable")
        val result = registry.disable("unstable")
        assertEquals(ModuleState.DEGRADED, result.state)
        assertEquals("start failed", result.lastError)
    }

    @Test fun failedShutdownCannotBeReportedAsDisabled() {
        val module = object : AuraModule {
            override val descriptor = ModuleDescriptor("broken_shutdown")
            override fun onStart() {}
            override fun onStop() { error("stop failed") }
        }
        val registry = ModuleRegistry()
        registry.register(module)
        registry.activate("broken_shutdown")
        val result = registry.disable("broken_shutdown")
        assertEquals(ModuleState.DEGRADED, result.state)
        assertEquals("stop failed", result.lastError)
    }

    @Test fun registeredDependenciesCannotBeChangedByOriginalMutableSet() {
        val registry = ModuleRegistry()
        val dependencies = mutableSetOf("base")
        registry.register(FakeModule(ModuleDescriptor("feature", dependencies = dependencies)))
        dependencies.clear()
        dependencies += "unexpected"
        assertTrue(registry.validateGraph().any { it.contains("missing dependency base") })
        registry.register(FakeModule(ModuleDescriptor("base")))
        assertTrue(registry.validateGraph().isEmpty())
        assertEquals(ModuleState.ACTIVE, registry.activate("base").state)
        assertEquals(ModuleState.ACTIVE, registry.activate("feature").state)
    }

    @Test fun snapshotDependencySetIsReadOnly() {
        val registry = ModuleRegistry()
        registry.register(FakeModule(ModuleDescriptor("feature", dependencies = setOf("base"))))
        val snapshot = requireNotNull(registry.snapshot("feature"))
        val mutation = runCatching {
            (snapshot.descriptor.dependencies as MutableSet<String>).add("injected")
        }.exceptionOrNull()
        assertTrue(mutation is UnsupportedOperationException)
        assertEquals(setOf("base"), registry.snapshot("feature")?.descriptor?.dependencies)
    }

    @Test fun snapshotsRemainAvailableWhileModuleCallbackIsBlocked() {
        val registry = ModuleRegistry()
        val startEntered = CountDownLatch(1)
        val releaseStart = CountDownLatch(1)
        registry.register(object : AuraModule {
            override val descriptor = ModuleDescriptor("slow")
            override fun onStart() {
                startEntered.countDown()
                check(releaseStart.await(3, TimeUnit.SECONDS))
            }
            override fun onStop() {}
        })

        val starter = Thread { registry.activate("slow") }
        starter.start()
        try {
            assertTrue(startEntered.await(2, TimeUnit.SECONDS))
            assertEquals(ModuleState.LOADING, registry.snapshot("slow")?.state)
            val competingOperation = runCatching { registry.suspend("slow") }.exceptionOrNull()
            assertTrue(competingOperation is IllegalStateException)
        } finally {
            releaseStart.countDown()
            starter.join(2_000)
        }
        assertFalse(starter.isAlive)
        assertEquals(ModuleState.ACTIVE, registry.snapshot("slow")?.state)
    }

    @Test fun providerCannotStopWhileDependentIsStarting() {
        val registry = ModuleRegistry()
        val dependentStartEntered = CountDownLatch(1)
        val releaseDependentStart = CountDownLatch(1)
        registry.register(FakeModule(ModuleDescriptor("base")))
        registry.register(object : AuraModule {
            override val descriptor = ModuleDescriptor("feature", dependencies = setOf("base"))
            override fun onStart() {
                dependentStartEntered.countDown()
                check(releaseDependentStart.await(3, TimeUnit.SECONDS))
            }
            override fun onStop() {}
        })
        registry.activate("base")

        val starter = Thread { registry.activate("feature") }
        starter.start()
        try {
            assertTrue(dependentStartEntered.await(2, TimeUnit.SECONDS))
            val stopError = runCatching { registry.suspend("base") }.exceptionOrNull()
            assertTrue(stopError is IllegalArgumentException)
            assertEquals(ModuleState.ACTIVE, registry.snapshot("base")?.state)
        } finally {
            releaseDependentStart.countDown()
            starter.join(2_000)
        }
        assertFalse(starter.isAlive)
        assertEquals(ModuleState.ACTIVE, registry.snapshot("feature")?.state)
    }

    @Test fun fatalStartFailureDoesNotLeaveModuleLoading() {
        val registry = ModuleRegistry()
        var cleanupCalls = 0
        registry.register(object : AuraModule {
            override val descriptor = ModuleDescriptor("fatal")
            override fun onStart() { throw AssertionError("fatal start failure") }
            override fun onStop() { cleanupCalls++ }
        })

        val error = runCatching { registry.activate("fatal") }.exceptionOrNull()
        assertTrue(error is AssertionError)
        assertEquals(1, cleanupCalls)
        assertEquals(ModuleState.DEGRADED, registry.snapshot("fatal")?.state)
        assertEquals("fatal start failure", registry.snapshot("fatal")?.lastError)
    }
}
