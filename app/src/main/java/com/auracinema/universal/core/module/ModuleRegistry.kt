package com.auracinema.universal.core.module

/**
 * Synchronized, on-demand module lifecycle coordinator.
 * It performs no polling, scheduling or background work of its own.
 */
class ModuleRegistry {
    private data class Entry(
        val module: AuraModule,
        var state: ModuleState = ModuleState.AVAILABLE,
        var lastError: String? = null
    )

    private val entries = linkedMapOf<String, Entry>()

    @Synchronized
    fun register(module: AuraModule) {
        val id = module.descriptor.id
        require(id !in entries) { "Module already registered: $id" }
        entries[id] = Entry(module)
    }

    @Synchronized
    fun activate(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE) return entry.snapshot()
        require(entry.state != ModuleState.DISABLED) { "Module is disabled: $id" }

        val missing = entry.module.descriptor.dependencies.filter { dependency ->
            entries[dependency]?.state != ModuleState.ACTIVE
        }
        require(missing.isEmpty()) { "Dependencies are not active: ${missing.joinToString()}" }

        entry.state = ModuleState.LOADING
        entry.lastError = null
        return try {
            entry.module.onStart()
            entry.state = ModuleState.ACTIVE
            entry.snapshot()
        } catch (error: Exception) {
            entry.state = ModuleState.DEGRADED
            entry.lastError = error.message ?: error::class.java.simpleName
            entry.snapshot()
        }
    }

    @Synchronized
    fun suspend(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE) {
            try {
                entry.module.onStop()
                entry.state = ModuleState.SUSPENDED
                entry.lastError = null
            } catch (error: Exception) {
                entry.state = ModuleState.DEGRADED
                entry.lastError = error.message ?: error::class.java.simpleName
            }
        }
        return entry.snapshot()
    }

    @Synchronized
    fun deactivate(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE || entry.state == ModuleState.SUSPENDED) {
            try {
                if (entry.state == ModuleState.ACTIVE) entry.module.onStop()
                entry.state = ModuleState.STOPPED
                entry.lastError = null
            } catch (error: Exception) {
                entry.state = ModuleState.DEGRADED
                entry.lastError = error.message ?: error::class.java.simpleName
            }
        }
        return entry.snapshot()
    }

    @Synchronized
    fun disable(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE || entry.state == ModuleState.SUSPENDED) {
            deactivate(id)
        }
        entry.state = ModuleState.DISABLED
        return entry.snapshot()
    }

    @Synchronized
    fun snapshot(id: String): ModuleSnapshot? = entries[id]?.snapshot()

    @Synchronized
    fun snapshots(): List<ModuleSnapshot> = entries.values.map { it.snapshot() }

    private fun Entry.snapshot() = ModuleSnapshot(module.descriptor, state, lastError)
}
