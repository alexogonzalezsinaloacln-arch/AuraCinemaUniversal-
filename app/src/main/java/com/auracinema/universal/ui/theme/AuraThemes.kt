package com.auracinema.universal.ui.theme

/**
 * Immutable semantic color palette. Values use Android ARGB ints.
 * Keep theme selection independent of Activities and rendering frameworks.
 */
data class AuraThemePalette(
    val id: String,
    val name: String,
    val background: Int,
    val surface: Int,
    val surfaceElevated: Int,
    val surfaceHero: Int,
    val surfaceFocused: Int,
    val gold: Int,
    val goldHighlight: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val borderSubtle: Int,
    val focusOutline: Int
)

/** Built-in palettes and safe fallback for unknown persisted identifiers. */
object AuraThemes {
    val CINEMA_GOLD = AuraThemePalette(
        id = "cinema_gold",
        name = "Cinema Gold",
        background = 0xFF08090B.toInt(),
        surface = 0xFF191B1F.toInt(),
        surfaceElevated = 0xFF24262B.toInt(),
        surfaceHero = 0xFF121316.toInt(),
        surfaceFocused = 0xFF302A20.toInt(),
        gold = 0xFFC9A96E.toInt(),
        goldHighlight = 0xFFF0D9A8.toInt(),
        textPrimary = 0xFFF4F0E7.toInt(),
        textSecondary = 0xFFA4A4A4.toInt(),
        borderSubtle = 0xFF45474C.toInt(),
        focusOutline = 0xFFF0D9A8.toInt()
    )

    val GRAPHITE = AuraThemePalette(
        id = "graphite",
        name = "Graphite",
        background = 0xFF101216.toInt(),
        surface = 0xFF20242A.toInt(),
        surfaceElevated = 0xFF2B3038.toInt(),
        surfaceHero = 0xFF191D23.toInt(),
        surfaceFocused = 0xFF303B48.toInt(),
        gold = 0xFF9DB8D3.toInt(),
        goldHighlight = 0xFFD6E7F7.toInt(),
        textPrimary = 0xFFF1F4F7.toInt(),
        textSecondary = 0xFFB0BAC5.toInt(),
        borderSubtle = 0xFF59636F.toInt(),
        focusOutline = 0xFFD6E7F7.toInt()
    )

    val HIGH_CONTRAST = AuraThemePalette(
        id = "high_contrast",
        name = "Alto contraste",
        background = 0xFF000000.toInt(),
        surface = 0xFF171717.toInt(),
        surfaceElevated = 0xFF252525.toInt(),
        surfaceHero = 0xFF101010.toInt(),
        surfaceFocused = 0xFF3A3000.toInt(),
        gold = 0xFFFFD84D.toInt(),
        goldHighlight = 0xFFFFFF99.toInt(),
        textPrimary = 0xFFFFFFFF.toInt(),
        textSecondary = 0xFFE0E0E0.toInt(),
        borderSubtle = 0xFF8A8A8A.toInt(),
        focusOutline = 0xFFFFFF00.toInt()
    )

    val ALL: List<AuraThemePalette> = listOf(CINEMA_GOLD, GRAPHITE, HIGH_CONTRAST)

    fun fromId(id: String?): AuraThemePalette =
        ALL.firstOrNull { it.id == id } ?: CINEMA_GOLD
}
