package com.auracinema.universal.core

import android.content.Context
import com.auracinema.universal.core.events.AuraEventBus
import com.auracinema.universal.core.module.AuraModule
import com.auracinema.universal.core.module.ModuleRegistry

/**
 * Process-wide composition root for AURA.
 *
 * CORE owns shared infrastructure only. Feature modules are registered by
 * the application composition layer and activated on demand by navigation.
 * Construct once from Application.onCreate(); do not retain an Activity.
 */
class AuraCore private constructor(context: Context) {
    val events = AuraEventBus()
    val modules = ModuleRegistry()
    val settings = AuraSettings(context.applicationContext)
    val capabilities = CapabilityRegistry()\n    val diagnostics = AuraDiagnostics()

    fun register(module: AuraModule) = modules.register(module)

    companion object {
        @Volatile private var instance: AuraCore? = null

        fun get(context: Context): AuraCore =
            instance ?: synchronized(this) {
                instance ?: AuraCore(context.applicationContext).also { instance = it }
            }
    }
}

/** Central, factual registry. Unknown capabilities remain unavailable. */
class CapabilityRegistry {
    private val reports = LinkedHashMap<CapabilityId, CapabilityReport>()

    @Synchronized
    fun update(report: CapabilityReport) {
        reports[report.id] = report.copy(constraints = report.constraints.toList())
    }

    @Synchronized
    fun get(id: CapabilityId): CapabilityReport? = reports[id]?.let { it.copy(constraints = it.constraints.toList()) }

    @Synchronized
    fun snapshot(): List<CapabilityReport> = reports.values.map { it.copy(constraints = it.constraints.toList()) }
}
