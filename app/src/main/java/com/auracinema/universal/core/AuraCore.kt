package com.auracinema.universal.core

import android.content.Context
import com.auracinema.universal.core.events.AuraEventBus
import com.auracinema.universal.core.module.AuraModule
import com.auracinema.universal.core.module.ModuleRegistry
import java.util.ArrayList
import java.util.Collections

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
    val capabilities = CapabilityRegistry()
    val diagnostics = AuraDiagnostics()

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
        reports[report.id] = immutableCopy(report)
    }

    @Synchronized
    fun get(id: CapabilityId): CapabilityReport? = reports[id]?.let(::immutableCopy)

    @Synchronized
    fun snapshot(): List<CapabilityReport> =
        Collections.unmodifiableList(reports.values.map(::immutableCopy))

    private fun immutableCopy(report: CapabilityReport): CapabilityReport =
        report.copy(
            constraints = Collections.unmodifiableList(ArrayList(report.constraints))
        )
}
