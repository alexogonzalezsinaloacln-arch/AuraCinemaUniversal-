package com.auracinema.universal.core.cinema

/**
 * Provider-neutral cinema metadata contracts.
 *
 * These types describe catalog data only. They do not fetch streams, bypass DRM,
 * infer subscription rights, or imply that a provider permits playback integration.
 */
enum class CinemaContentKind { MOVIE, SERIES }
enum class CinemaAvailability { AVAILABLE, UPCOMING, UNAVAILABLE, UNKNOWN }
enum class ArtworkKind { POSTER, BACKDROP, LOGO }

data class CinemaProvider(
    val id: String,
    val displayName: String,
    val websiteUrl: String? = null
) {
    init {
        require(id.isNotBlank()) { "Provider id must not be blank." }
        require(displayName.isNotBlank()) { "Provider display name must not be blank." }
        require(websiteUrl == null || websiteUrl.startsWith("https://")) {
            "Provider website must use HTTPS."
        }
    }
}

data class CinemaArtwork(
    val uri: String,
    val kind: ArtworkKind,
    val width: Int? = null,
    val height: Int? = null
) {
    init {
        require(uri.startsWith("https://")) { "Artwork URI must use HTTPS." }
        require(width == null || width > 0) { "Artwork width must be positive." }
        require(height == null || height > 0) { "Artwork height must be positive." }
    }
}

data class CinemaEpisode(
    val id: String,
    val title: String,
    val episodeNumber: Int,
    val runtimeMinutes: Int? = null
) {
    init {
        require(id.isNotBlank()) { "Episode id must not be blank." }
        require(title.isNotBlank()) { "Episode title must not be blank." }
        require(episodeNumber > 0) { "Episode number must be positive." }
        require(runtimeMinutes == null || runtimeMinutes > 0) {
            "Episode runtime must be positive."
        }
    }
}

data class CinemaSeason(
    val seasonNumber: Int,
    val title: String? = null,
    val episodes: List<CinemaEpisode> = emptyList()
) {
    init {
        require(seasonNumber > 0) { "Season number must be positive." }
        require(title == null || title.isNotBlank()) { "Season title must not be blank." }
        require(episodes.map { it.id }.distinct().size == episodes.size) {
            "Episode ids must be unique within a season."
        }
        require(episodes.map { it.episodeNumber }.distinct().size == episodes.size) {
            "Episode numbers must be unique within a season."
        }
    }
}

data class CinemaContent(
    val id: String,
    val providerId: String,
    val title: String,
    val kind: CinemaContentKind,
    val availability: CinemaAvailability = CinemaAvailability.UNKNOWN,
    val overview: String? = null,
    val releaseYear: Int? = null,
    val runtimeMinutes: Int? = null,
    val ratingOutOfTen: Double? = null,
    val genres: Set<String> = emptySet(),
    val artwork: List<CinemaArtwork> = emptyList(),
    val seasons: List<CinemaSeason> = emptyList(),
    val deepLink: String? = null
) {
    init {
        require(id.isNotBlank()) { "Content id must not be blank." }
        require(providerId.isNotBlank()) { "Provider id must not be blank." }
        require(title.isNotBlank()) { "Content title must not be blank." }
        require(releaseYear == null || releaseYear in 1888..2200) {
            "Release year is outside the supported range."
        }
        require(runtimeMinutes == null || runtimeMinutes > 0) {
            "Runtime must be positive."
        }
        require(ratingOutOfTen == null || ratingOutOfTen.isFinite() && ratingOutOfTen in 0.0..10.0) {
            "Rating must be between 0 and 10."
        }
        require(overview == null || overview.isNotBlank()) { "Overview must not be blank." }
        require(genres.none { it.isBlank() }) { "Genres must not contain blank values." }
        require(seasons.map { it.seasonNumber }.distinct().size == seasons.size) {
            "Season numbers must be unique."
        }
        require(kind == CinemaContentKind.SERIES || seasons.isEmpty()) {
            "Movies cannot contain seasons."
        }
        require(deepLink == null || deepLink.startsWith("https://")) {
            "Provider deep links must use HTTPS."
        }
    }
}

data class CinemaSearchRequest(
    val query: String = "",
    val kinds: Set<CinemaContentKind> = emptySet(),
    val minimumYear: Int? = null,
    val maximumYear: Int? = null,
    val pageIndex: Int = 0,
    val pageSize: Int = 20
) {
    init {
        require(minimumYear == null || minimumYear in 1888..2200)
        require(maximumYear == null || maximumYear in 1888..2200)
        require(minimumYear == null || maximumYear == null || minimumYear <= maximumYear) {
            "Minimum year cannot exceed maximum year."
        }
        require(pageIndex >= 0) { "Page index cannot be negative." }
        require(pageSize in 1..100) { "Page size must be between 1 and 100." }
    }
}

data class CinemaCatalogPage(
    val items: List<CinemaContent>,
    val pageIndex: Int,
    val pageSize: Int,
    val totalItems: Int
) {
    init {
        require(pageIndex >= 0)
        require(pageSize in 1..100)
        require(totalItems >= 0)
        require(items.size <= pageSize) { "Page contains more items than pageSize." }
    }

    val hasMore: Boolean
        get() = (pageIndex + 1L) * pageSize < totalItems
}

/** Deterministic local filtering, provider-scoped de-duplication and pagination. */
object CinemaCatalogPolicy {
    fun search(
        source: List<CinemaContent>,
        request: CinemaSearchRequest
    ): CinemaCatalogPage {
        val query = request.query.trim()
        val filtered = source.asSequence()
            .distinctBy { it.providerId to it.id }
            .filter { content ->
                query.isEmpty() ||
                    content.title.contains(query, ignoreCase = true) ||
                    content.overview.orEmpty().contains(query, ignoreCase = true) ||
                    content.genres.any { it.contains(query, ignoreCase = true) }
            }
            .filter { request.kinds.isEmpty() || it.kind in request.kinds }
            .filter { content ->
                val year = content.releaseYear
                (request.minimumYear == null && request.maximumYear == null) ||
                    (year != null &&
                        (request.minimumYear == null || year >= request.minimumYear) &&
                        (request.maximumYear == null || year <= request.maximumYear))
            }
            .sortedWith(compareBy<CinemaContent> { it.title.lowercase() }
                .thenBy { it.providerId }
                .thenBy { it.id })
            .toList()

        val start = (request.pageIndex.toLong() * request.pageSize)
            .coerceAtMost(filtered.size.toLong()).toInt()
        val end = (start + request.pageSize).coerceAtMost(filtered.size)
        return CinemaCatalogPage(
            items = filtered.subList(start, end),
            pageIndex = request.pageIndex,
            pageSize = request.pageSize,
            totalItems = filtered.size
        )
    }
}
