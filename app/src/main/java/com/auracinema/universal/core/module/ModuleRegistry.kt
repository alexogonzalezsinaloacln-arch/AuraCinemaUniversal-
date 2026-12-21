package com.auracinema.universal.core.module

import java.util.Collections
import java.util.LinkedHashSet

/**
 * On-demand module lifecycle coordinator.
 *
 * Registry state is guarded by a short-lived lock. Module callbacks always run
 * outside that lock so snapshots and unrelated registry reads remain responsive.
 * A module in LOADING rejects competing lifecycle operations until its callback
 * completes; dependencies in LOADING also prevent their providers from stopping.
 */
class ModuleRegistry {
    private data class Entry(
        val module: AuraModule,
        val descriptor: ModuleDescriptor,
        var state: ModuleState = ModuleState.AVAILABLE,
        var lastError: String? = null
    )

    private val lock = Any()
    private val entries = linkedMapOf<String, Entry>()

    fun register(module: AuraModule) = synchronized(lock) {
        val sourceDescriptor = module.descriptor
        val id = sourceDescriptor.id
        require(id.matches(Regex("[a-z][a-z0-9_.-]*"))) { "Invalid module id: $id" }
        require(sourceDescriptor.dependencies.all { it.matches(Regex("[a-z][a-z0-9_.-]*")) }) {
            "Invalid module dependency id."
        }
        require(id !in sourceDescriptor.dependencies) { "A module cannot depend on itself." }
        require(id !in entries) { "Module already registered: $id" }
        // Snapshot the descriptor: a read-only Set interface does not prevent
        // mutation of a caller-owned MutableSet.
        val stableDescriptor = sourceDescriptor.copy(
            dependencies = Collections.unmodifiableSet(LinkedHashSet(sourceDescriptor.dependencies))
        )
        entries[id] = Entry(module, stableDescriptor)
    }

    /** Empty means the currently registered dependency graph is structurally valid. */
    fun validateGraph(): List<String> = synchronized(lock) { validateGraphLocked() }

    private fun validateGraphLocked(): List<String> {
        val errors = mutableListOf<String>()
        entries.forEach { (id, entry) ->
            entry.descriptor.dependencies.filterNot { it in entries }.sorted()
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
            entry.descriptor.dependencies.sorted().forEach { dependency ->
                if (dependency in entries) visit(dependency, path)
            }
            path.removeAt(path.lastIndex)
            visiting -= id
            visited += id
        }
        entries.keys.forEach { visit(it, mutableListOf()) }
        return errors
    }

    fun activate(id: String): ModuleSnapshot {
        val entry = synchronized(lock) {
            val candidate = requireNotNull(entries[id]) { "Unknown module: $id" }
            if (candidate.state == ModuleState.ACTIVE) return candidate.snapshot()
            requireNotLoading(candidate, id)
            require(candidate.state != ModuleState.DISABLED) { "Module is disabled: $id" }
            require(candidate.state != ModuleState.DEGRADED) {
                "Module is degraded and requires recovery or re-registration: $id"
            }
            val graphErrors = validateGraphLocked()
            require(graphErrors.isEmpty()) { graphErrors.joinToString("; ") }
            val missingActive = candidate.descriptor.dependencies.filter {
                entries[it]?.state != ModuleState.ACTIVE
            }
            require(missingActive.isEmpty()) {
                "Dependencies must be active before $id: ${missingActive.joinToString()}"
            }
            candidate.state = ModuleState.LOADING
            candidate.lastError = null
            candidate
        }

        try {
            entry.module.onStart()
        } catch (error: Throwable) {
            val cleanupFailure = runCatching { entry.module.onStop() }.exceptionOrNull()
            synchronized(lock) {
                entry.state = ModuleState.DEGRADED
                val original = error.message ?: error::class.java.simpleName
                entry.lastError = if (cleanupFailure == null) original else
                    "$original; cleanup failed: ${cleanupFailure.message ?: cleanupFailure::class.java.simpleName}"
            }
            if (error is Error) throw error
            return synchronized(lock) { entry.snapshot() }
        }

        return synchronized(lock) {
            check(entry.state == ModuleState.LOADING) { "Unexpected lifecycle state for $id." }
            entry.state = ModuleState.ACTIVE
            entry.snapshot()
        }
    }

    fun suspend(id: String): ModuleSnapshot {
        val entry = synchronized(lock) {
            val candidate = requireNotNull(entries[id]) { "Unknown module: $id" }
            requireNotLoading(candidate, id)
            if (candidate.state != ModuleState.ACTIVE) return candidate.snapshot()
            ensureNoActiveDependentsLocked(id)
            candidate.state = ModuleState.LOADING
            candidate.lastError = null
            candidate
        }
        return stopOutsideLock(entry, ModuleState.SUSPENDED)
    }

    fun deactivate(id: String): ModuleSnapshot {
        val entryToStop = synchronized(lock) {
            val candidate = requireNotNull(entries[id]) { "Unknown module: $id" }
            requireNotLoading(candidate, id)
            when (candidate.state) {
                ModuleState.ACTIVE -> {
                    ensureNoActiveDependentsLocked(id)
                    candidate.state = ModuleState.LOADING
                    candidate.lastError = null
                    candidate
                }
                ModuleState.SUSPENDED -> {
                    ensureNoActiveDependentsLocked(id)
                    candidate.state = ModuleState.STOPPED
                    candidate.lastError = null
                    return candidate.snapshot()
                }
                else -> return candidate.snapshot()
            }
        }
        return stopOutsideLock(entryToStop, ModuleState.STOPPED)
    }

    fun disable(id: String): ModuleSnapshot {
        val entryToStop = synchronized(lock) {
            val candidate = requireNotNull(entries[id]) { "Unknown module: $id" }
            requireNotLoading(candidate, id)
            when (candidate.state) {
                ModuleState.DEGRADED -> return candidate.snapshot()
                ModuleState.ACTIVE -> {
                    ensureNoActiveDependentsLocked(id)
                    candidate.state = ModuleState.LOADING
                    candidate.lastError = null
                    candidate
                }
                ModuleState.SUSPENDED, ModuleState.AVAILABLE, ModuleState.STOPPED -> {
                    candidate.state = ModuleState.DISABLED
                    candidate.lastError = null
                    return candidate.snapshot()
                }
                else -> return candidate.snapshot()
            }
        }
        return stopOutsideLock(entryToStop, ModuleState.DISABLED)
    }

    fun snapshot(id: String): ModuleSnapshot? = synchronized(lock) { entries[id]?.snapshot() }

    fun snapshots(): List<ModuleSnapshot> = synchronized(lock) {
        entries.values.map { it.snapshot() }
    }

    private fun stopOutsideLock(entry: Entry, successState: ModuleState): ModuleSnapshot {
        try {
            entry.module.onStop()
        } catch (error: Throwable) {
            synchronized(lock) {
                entry.state = ModuleState.DEGRADED
                entry.lastError = error.message ?: error::class.java.simpleName
            }
            if (error is Error) throw error
            return synchronized(lock) { entry.snapshot() }
        }
        return synchronized(lock) {
            entry.state = successState
            entry.lastError = null
            entry.snapshot()
        }
    }

    private fun requireNotLoading(entry: Entry, id: String) {
        check(entry.state != ModuleState.LOADING) {
            "Module lifecycle operation already in progress: $id"
        }
    }

    private fun ensureNoActiveDependentsLocked(id: String) {
        // LOADING dependents may be completing onStart() or onStop(); stopping
        // their provider during either transition would violate dependency order.
        val dependents = entries.values
            .filter {
                (it.state == ModuleState.ACTIVE || it.state == ModuleState.LOADING) &&
                    id in it.descriptor.dependencies
            }
            .map { it.descriptor.id }
        require(dependents.isEmpty()) {
            "Cannot stop $id while dependent modules are active or transitioning: ${dependents.joinToString()}"
        }
    }

    private fun Entry.snapshot() = ModuleSnapshot(descriptor, state, lastError)
}
