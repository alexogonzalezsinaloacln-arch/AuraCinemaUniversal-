package com.auracinema.universal.core.module

/**
 * A feature module is passive until explicitly activated by the user or host.
 * Implementations must release listeners, jobs and media resources in onStop().
 */
interface AuraModule {
    val descriptor: ModuleDescriptor
    fun onStart()
    fun onStop()
}

data class ModuleDescriptor(
    val id: String,
    val version: Int = 1,
    val dependencies: Set<String> = emptySet(),
    val optional: Boolean = true
) {
    init {
        require(id.matches(Regex("[a-z][a-z0-9_.-]*"))) { "Invalid module id: $id" }
        require(version > 0) { "Module version must be positive." }
        require(dependencies.all { it.matches(ID_PATTERN) }) { "Invalid module dependency id." }
        require(id !in dependencies) { "A module cannot depend on itself." }
    }

    companion object {
        private val ID_PATTERN = Regex("[a-z][a-z0-9_.-]*")
    }
}

enum class ModuleState {
    DISABLED, AVAILABLE, LOADING, ACTIVE, SUSPENDED, STOPPED, DEGRADED
}

data class ModuleSnapshot(
    val descriptor: ModuleDescriptor,
    val state: ModuleState,
    val lastError: String? = null
)
