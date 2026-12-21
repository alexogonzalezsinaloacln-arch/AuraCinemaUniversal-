package com.auracinema.universal.core.module

/**
 * Synchronized, on-demand module lifecycle coordinator.
 * Registration is passive; dependency validation runs before activation.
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

    /** Empty means the currently registered dependency graph is structurally valid. */
    @Synchronized
    fun validateGraph(): List<String> {
        val errors = mutableListOf<String>()
        entries.forEach { (id, entry) ->
            entry.module.descriptor.dependencies.filterNot { it in entries }.sorted()
                .forEach { dependency -> errors += "Module $id has missing dependency $dependency" }
        }
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        val cycles = mutableSetOf<String>()
        fun visit(id: String, path: MutableList<String>) {
            if (id in visited) return
            if (id in visiting) {
                val start = path.indexOf(id).coerceAtLeast(0)
                val cycle = (path.drop(start) + id).joinToString(" -> ")
                if (cycles.add(cycle)) errors += "Dependency cycle: $cycle"
                return
            }
            val entry = entries[id] ?: return
            visiting += id
            path += id
            entry.module.descriptor.dependencies.sorted().forEach { dependency ->
                if (dependency in entries) visit(dependency, path)
            }
            path.removeAt(path.lastIndex)
            visiting -= id
            visited += id
        }
        entries.keys.forEach { visit(it, mutableListOf()) }
        return errors
    }

    @Synchronized
    fun activate(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE) return entry.snapshot()
        require(entry.state != ModuleState.DISABLED) { "Module is disabled: $id" }
        require(entry.state != ModuleState.DEGRADED) {
            "Module is degraded and requires recovery or re-registration: $id"
        }
        val graphErrors = validateGraph()
        require(graphErrors.isEmpty()) { graphErrors.joinToString("; ") }
        val missingActive = entry.module.descriptor.dependencies.filter { entries[it]?.state != ModuleState.ACTIVE }
        require(missingActive.isEmpty()) { "Dependencies must be active before $id: ${missingActive.joinToString()}" }

        entry.state = ModuleState.LOADING
        entry.lastError = null
        return try {
            entry.module.onStart()
            entry.state = ModuleState.ACTIVE
            entry.snapshot()
        } catch (error: Exception) {
            runCatching { entry.module.onStop() }
            entry.state = ModuleState.DEGRADED
            entry.lastError = error.message ?: error::class.java.simpleName
            entry.snapshot()
        }
    }

    @Synchronized
    fun suspend(id: String): ModuleSnapshot {
        val entry = requireNotNull(entries[id]) { "Unknown module: $id" }
        if (entry.state == ModuleState.ACTIVE) {
            ensureNoActiveDependents(id)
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
            ensureNoActiveDependents(id)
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
        // Preserve diagnostic state; disabling must not erase an unresolved failure.
        if (entry.state == ModuleState.DEGRADED) return entry.snapshot()
        if (entry.state == ModuleState.ACTIVE || entry.state == ModuleState.SUSPENDED) {
            deactivate(id)
            // Do not hide a failed shutdown by reporting the module as disabled.
            if (entry.state != ModuleState.STOPPED) return entry.snapshot()
        }
        entry.state = ModuleState.DISABLED
        return entry.snapshot()
    }

    @Synchronized fun snapshot(id: String): ModuleSnapshot? = entries[id]?.snapshot()
    @Synchronized fun snapshots(): List<ModuleSnapshot> = entries.values.map { it.snapshot() }

    private fun ensureNoActiveDependents(id: String) {
        val dependents = entries.values
            .filter { it.state == ModuleState.ACTIVE && id in it.module.descriptor.dependencies }
            .map { it.module.descriptor.id }
        require(dependents.isEmpty()) {
            "Cannot stop $id while dependent modules are active: ${dependents.joinToString()}"
        }
    }

    private fun Entry.snapshot() = ModuleSnapshot(module.descriptor, state, lastError)
}
