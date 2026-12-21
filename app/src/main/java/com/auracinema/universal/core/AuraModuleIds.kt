package com.auracinema.universal.core

/** Canonical IDs and build order. IDs are stable integration contracts. */
object AuraModuleIds {
    const val CORE = "aura.core"
    const val DESIGN_SYSTEM = "aura.design"
    const val HOME = "aura.home"
    const val APP_CATALOG = "aura.app_catalog"
    const val MEDIA_ENGINE = "aura.media"
    const val CINEMA = "aura.cinema"
    const val AUDIO_ENGINE = "aura.audio"
    const val AMBIENT = "aura.ambient"
    const val CONNECT = "aura.connect"
    const val AI = "aura.ai"
    const val DISPLAY = "aura.display"
    const val SYSTEM = "aura.system"
    const val SECURITY = "aura.security"
    const val COMMUNITY = "aura.community"
    const val PLATFORM_ADAPTERS = "aura.platform"
    const val QUALITY = "aura.quality"

    val buildOrder: List<String> = listOf(
        CORE, DESIGN_SYSTEM, HOME, APP_CATALOG, MEDIA_ENGINE, CINEMA,
        AUDIO_ENGINE, AMBIENT, CONNECT, AI, DISPLAY, SYSTEM, SECURITY,
        COMMUNITY, PLATFORM_ADAPTERS, QUALITY
    )
}
