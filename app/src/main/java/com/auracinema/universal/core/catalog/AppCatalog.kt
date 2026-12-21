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

/** Package classification is a UI hint only, never a compatibility guarantee. */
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
        "com.google.android.youtube.tvmusic" to AppCategory.MUSIC,
        "com.google.android.youtube.tv" to AppCategory.VIDEO_PLAYER,
        "com.plexapp.android" to AppCategory.VIDEO_PLAYER,
        "org.xbmc.kodi" to AppCategory.VIDEO_PLAYER,
        "com.google.android.apps.chromecast.app" to AppCategory.SMART_HOME,
        "com.amazon.dee.app" to AppCategory.SMART_HOME
    )

    fun classify(packageName: String): AppCategory =
        packageCategories[packageName] ?: when {
            packageName.contains("game", ignoreCase = true) -> AppCategory.GAMES
            packageName.contains("poweramp", ignoreCase = true) ||
                packageName.contains("vlc", ignoreCase = true) -> AppCategory.VIDEO_PLAYER
            else -> AppCategory.OTHER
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
