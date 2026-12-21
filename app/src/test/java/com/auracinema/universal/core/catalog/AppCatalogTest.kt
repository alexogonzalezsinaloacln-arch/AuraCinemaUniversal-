package com.auracinema.universal.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCatalogTest {
    private fun app(id: String, title: String, packageName: String = "example.$id") =
        AppDescriptor(id, packageName, "$packageName.MainActivity", title,
            AppCategoryClassifier.classify(packageName, title))

    @Test
    fun knownStreamingAndMusicPackagesAreCategorized() {
        assertEquals(AppCategory.STREAMING, AppCategoryClassifier.classify("com.netflix.ninja"))
        assertEquals(AppCategory.MUSIC, AppCategoryClassifier.classify("com.spotify.tv.android"))
        assertEquals(AppCategory.MUSIC, AppCategoryClassifier.classify("com.maxmpz.audioplayer"))
    }

    @Test
    fun smartTubeAndVlcAreVideoPlayers() {
        assertEquals(
            AppCategory.VIDEO_PLAYER,
            AppCategoryClassifier.classify("com.teamsmart.videomanager.tv")
        )
        assertEquals(AppCategory.VIDEO_PLAYER, AppCategoryClassifier.classify("org.example.vlc.player"))
    }

    @Test
    fun classificationUsesVisibleLabelWhenPackageIsNotKnown() {
        assertEquals(AppCategory.MUSIC, AppCategoryClassifier.classify("org.example.player", "Poweramp"))
        assertEquals(
            AppCategory.VIDEO_PLAYER,
            AppCategoryClassifier.classify("org.example.tv", "SmartTube")
        )
    }

    @Test
    fun unknownPackagesAndUnverifiedLabelsRemainOther() {
        assertEquals(AppCategory.OTHER, AppCategoryClassifier.classify("org.example.unknown"))
        assertEquals(
            AppCategory.OTHER,
            AppCategoryClassifier.classify("org.example.cobalto", "Tizen Cobalto")
        )
    }

    @Test
    fun searchIsCaseInsensitiveAndTrimsWhitespace() {
        val result = AppCatalogPolicy.filterAndSort(
            listOf(app("netflix", "Netflix"), app("spotify", "Spotify")), "  NET ", emptySet())
        assertEquals(listOf("netflix"), result.map { it.id })
    }

    @Test
    fun favoritesSortBeforeOtherAppsAndTitlesSortAlphabetically() {
        val apps = listOf(app("z", "Zeta"), app("b", "Beta"), app("a", "Alpha"))
        val result = AppCatalogPolicy.filterAndSort(apps, "", setOf("z", "b"))
        assertEquals(listOf("b", "z", "a"), result.map { it.id })
    }

    @Test
    fun categoryFilterKeepsOnlyRequestedCategories() {
        val apps = listOf(
            app("netflix", "Netflix", "com.netflix.ninja"),
            app("spotify", "Spotify", "com.spotify.tv.android"),
            app("tool", "Tool", "org.example.tool")
        )
        val result = AppCatalogPolicy.filterAndSort(
            apps, "", emptySet(), categories = setOf(AppCategory.STREAMING, AppCategory.VIDEO_PLAYER)
        )
        assertEquals(listOf("netflix"), result.map { it.id })
    }

    @Test
    fun favoritesOnlyFilterExcludesNonFavoritesAndCombinesWithSearch() {
        val apps = listOf(app("netflix", "Netflix"), app("prime", "Prime Video"))
        val result = AppCatalogPolicy.filterAndSort(
            apps, "video", setOf("prime"), favoritesOnly = true
        )
        assertEquals(listOf("prime"), result.map { it.id })
        assertTrue(AppCatalogPolicy.filterAndSort(
            apps, "", emptySet(), favoritesOnly = true
        ).isEmpty())
    }


    @Test
    fun categoryOverridesRoundTripAndIgnoreMalformedEntries() {
        val overrides = mapOf("com.example/.Main" to AppCategory.MUSIC, "com.example/.Video" to AppCategory.VIDEO_PLAYER)
        val encoded = AppCategoryOverrides.encode(overrides) + setOf("malformed", "bad\\tUNKNOWN_CATEGORY")
        assertEquals(overrides, AppCategoryOverrides.decode(encoded))
    }

    @Test
    fun userCategoryOverrideChangesFilteringAndCanBeReset() {
        val installed = listOf(app("player", "Poweramp", "com.maxmpz.audioplayer"))
        val moved = AppCategoryOverrides.apply(installed, mapOf("player" to AppCategory.TOOLS))
        assertEquals(AppCategory.TOOLS, moved.single().category)
        assertTrue(AppCatalogPolicy.filterAndSort(moved, "", emptySet(), categories = setOf(AppCategory.MUSIC)).isEmpty())
        assertEquals(AppCategory.MUSIC, AppCategoryOverrides.apply(installed, emptyMap()).single().category)
    }

    @Test
    fun duplicateIdsAreRemoved() {
        val result = AppCatalogPolicy.filterAndSort(
            listOf(app("same", "First"), app("same", "Second")), "", emptySet())
        assertEquals(1, result.size)
        assertTrue(result.single().title == "First")
    }
}
