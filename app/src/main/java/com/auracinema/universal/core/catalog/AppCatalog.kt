package com.auracinema.universal.core.catalog

/** Shared, platform-neutral description of an app a platform adapter can launch. */
data class AppDescriptor(
    val id: String,
    val packageName: String,
    val activityName: String,
    val title: String,
    val category: AppCategory,
    val source: AppSource = AppSource.INSTALLED
) {
    init {
        require(id.isNotBlank()) { "App id must not be blank." }
        require(packageName.isNotBlank()) { "Package name must not be blank." }
        require(activityName.isNotBlank()) { "Activity name must not be blank." }
        require(title.isNotBlank()) { "App title must not be blank." }
    }
}

enum class AppSource { INSTALLED, OFFICIAL_STORE, VERIFIED_EXTERNAL }
enum class AppCategory { STREAMING, MUSIC, VIDEO_PLAYER, SMART_HOME, GAMES, TOOLS, OTHER }

/**
 * Classification is a best-effort catalog hint, not a compatibility or safety guarantee.
 * Unknown apps deliberately remain OTHER instead of being guessed into a feature category.
 */
object AppCategoryClassifier {
    private val packageCategories = mapOf(
        "com.netflix.ninja" to AppCategory.STREAMING,
        "com.netflix.mediaclient" to AppCategory.STREAMING,
        "com.amazon.amazonvideo.livingroom" to AppCategory.STREAMING,
        "com.disney.disneyplus" to AppCategory.STREAMING,
        "com.hbo.hbonow" to AppCategory.STREAMING,
        "com.wbd.stream" to AppCategory.STREAMING,
        "com.apple.atve.androidtv.appletv" to AppCategory.STREAMING,
        "com.spotify.tv.android" to AppCategory.MUSIC,
        "com.spotify.music" to AppCategory.MUSIC,
        "com.amazon.mp3" to AppCategory.MUSIC,
        "com.maxmpz.audioplayer" to AppCategory.MUSIC,
        "com.google.android.youtube.tvmusic" to AppCategory.MUSIC,
        "com.google.android.youtube.tv" to AppCategory.VIDEO_PLAYER,
        "com.teamsmart.videomanager.tv" to AppCategory.VIDEO_PLAYER,
        "com.plexapp.android" to AppCategory.VIDEO_PLAYER,
        "org.xbmc.kodi" to AppCategory.VIDEO_PLAYER,
        "com.google.android.apps.chromecast.app" to AppCategory.SMART_HOME,
        "com.amazon.dee.app" to AppCategory.SMART_HOME
    )

    fun classify(packageName: String, appLabel: String? = null): AppCategory {
        val normalizedPackage = packageName.trim().lowercase()
        packageCategories[normalizedPackage]?.let { return it }

        val packageHint = when {
            "poweramp" in normalizedPackage || "audioplayer" in normalizedPackage ||
                "spotify" in normalizedPackage || "deezer" in normalizedPackage ||
                "tidal" in normalizedPackage || "music" in normalizedPackage -> AppCategory.MUSIC
            "smarttube" in normalizedPackage || "youtube" in normalizedPackage ||
                "vlc" in normalizedPackage || "video" in normalizedPackage ||
                "plex" in normalizedPackage || "kodi" in normalizedPackage -> AppCategory.VIDEO_PLAYER
            "netflix" in normalizedPackage || "disney" in normalizedPackage ||
                "primevideo" in normalizedPackage || "stream" in normalizedPackage -> AppCategory.STREAMING
            "game" in normalizedPackage -> AppCategory.GAMES
            else -> null
        }
        if (packageHint != null) return packageHint

        val normalizedLabel = appLabel.orEmpty().trim().lowercase()
        return when {
            normalizedLabel.contains("poweramp") || normalizedLabel.contains("spotify") ||
                normalizedLabel.contains("deezer") || normalizedLabel.contains("tidal") ||
                normalizedLabel == "music" || normalizedLabel.contains("música") -> AppCategory.MUSIC
            normalizedLabel.contains("smarttube") || normalizedLabel == "vlc" ||
                normalizedLabel.contains("video player") || normalizedLabel == "kodi" ||
                normalizedLabel == "plex" -> AppCategory.VIDEO_PLAYER
            normalizedLabel.contains("netflix") || normalizedLabel.contains("disney+") ||
                normalizedLabel.contains("prime video") || normalizedLabel.contains("streaming") ->
                AppCategory.STREAMING
            normalizedLabel.contains("game") || normalizedLabel.contains("juego") -> AppCategory.GAMES
            else -> AppCategory.OTHER
        }
    }
}

/** Deterministic search, de-duplication, and favorite ordering shared by clients. */
object AppCatalogPolicy {
    fun filterAndSort(
        apps: List<AppDescriptor>,
        query: String,
        favoriteIds: Set<String>,
        categories: Set<AppCategory>? = null,
        favoritesOnly: Boolean = false
    ): List<AppDescriptor> {
        val normalizedQuery = query.trim()
        return apps.asSequence()
            .filter { normalizedQuery.isEmpty() || it.title.contains(normalizedQuery, ignoreCase = true) }
            .filter { categories == null || it.category in categories }
            .filter { !favoritesOnly || it.id in favoriteIds }
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<AppDescriptor> { it.id in favoriteIds }
                    .thenBy { it.title.lowercase() }
                    .thenBy { it.id }
            )
            .toList()
    }
}


/** Stable, local-only user category overrides for installed app IDs. */
object AppCategoryOverrides {
    private const val SEPARATOR = "\t"

    fun encode(overrides: Map<String, AppCategory>): Set<String> =
        overrides.entries.filter { it.key.isNotBlank() }
            .map { (id, category) -> "$id$SEPARATOR${category.name}" }.toSet()

    fun decode(values: Set<String>): Map<String, AppCategory> =
        values.mapNotNull { entry ->
            val separatorIndex = entry.lastIndexOf(SEPARATOR)
            if (separatorIndex <= 0 || separatorIndex == entry.lastIndex) null
            else {
                val id = entry.substring(0, separatorIndex)
                val category = runCatching {
                    AppCategory.valueOf(entry.substring(separatorIndex + SEPARATOR.length))
                }.getOrNull()
                category?.let { id to it }
            }
        }.toMap()

    fun apply(apps: List<AppDescriptor>, overrides: Map<String, AppCategory>): List<AppDescriptor> =
        apps.map { app -> overrides[app.id]?.let { app.copy(category = it) } ?: app }
}
