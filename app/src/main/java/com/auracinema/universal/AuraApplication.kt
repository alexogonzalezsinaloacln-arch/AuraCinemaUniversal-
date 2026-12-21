package com.auracinema.universal

import android.app.Application
import com.auracinema.universal.core.AuraCore

/** Initializes the lightweight application-scoped AURA composition root. */
class AuraApplication : Application() {
    lateinit var auraCore: AuraCore
        private set

    override fun onCreate() {
        super.onCreate()
        auraCore = AuraCore.get(applicationContext)
    }
}
