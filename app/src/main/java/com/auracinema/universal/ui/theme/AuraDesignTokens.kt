package com.auracinema.universal.ui.theme

/**
 * Platform-neutral semantic design tokens for the AURA Android reference client.
 *
 * Values are expressed in dp/sp or milliseconds and contain no Activity or View
 * references, so the design contract can be tested without a device.
 */
object AuraDesignTokens {
    object Colors {
        const val BACKGROUND: Int = 0xFF08090B.toInt()
        const val SURFACE: Int = 0xFF191B1F.toInt()
        const val SURFACE_ELEVATED: Int = 0xFF24262B.toInt()
        const val SURFACE_HERO: Int = 0xFF121316.toInt()
        const val SURFACE_FOCUSED: Int = 0xFF302A20.toInt()
        const val GOLD: Int = 0xFFC9A96E.toInt()
        const val GOLD_HIGHLIGHT: Int = 0xFFF0D9A8.toInt()
        const val TEXT_PRIMARY: Int = 0xFFF4F0E7.toInt()
        const val TEXT_SECONDARY: Int = 0xFFA4A4A4.toInt()
        const val BORDER_SUBTLE: Int = 0xFF303236.toInt()
        const val FOCUS_OUTLINE: Int = GOLD_HIGHLIGHT
    }

    object Spacing {
        const val XXS_DP = 4f
        const val XS_DP = 8f
        const val SM_DP = 12f
        const val MD_DP = 16f
        const val LG_DP = 24f
        const val XL_DP = 32f
        const val TV_SAFE_MARGIN_DP = 42f
        const val MIN_INTERACTIVE_TARGET_DP = 48f
        const val ROOT_BOTTOM_PADDING_DP = 20f
        const val HERO_HORIZONTAL_PADDING_DP = 28f
        const val HERO_VERTICAL_PADDING_DP = 18f
        const val HERO_HEIGHT_DP = 142f
        const val HERO_TOP_GAP_DP = 22f
        const val SECTION_TOP_GAP_DP = 20f
        const val CONTROL_GAP_DP = 10f
        const val HERO_TITLE_BOTTOM_GAP_DP = 6f
        const val APP_ICON_SIZE_DP = 38f
        const val APP_TILE_HEIGHT_DP = 100f
        const val MEDIA_WIDGET_HORIZONTAL_PADDING_DP = 14f
        const val MEDIA_WIDGET_VERTICAL_PADDING_DP = 9f
        const val MEDIA_CONTROL_SIZE_DP = MIN_INTERACTIVE_TARGET_DP
        const val MEDIA_CONTROL_GAP_DP = 6f
        const val MEDIA_CONTROL_HORIZONTAL_PADDING_DP = 10f
        const val MEDIA_CONTROL_VERTICAL_PADDING_DP = 8f
        const val SEARCH_HORIZONTAL_PADDING_DP = 14f
        const val SEARCH_VERTICAL_PADDING_DP = 8f
        const val APP_TILE_HORIZONTAL_PADDING_DP = 8f
        const val APP_TILE_VERTICAL_PADDING_DP = 10f
        const val APP_TILE_LABEL_TOP_GAP_DP = 8f
    }

    object Shape {
        const val CONTROL_RADIUS_DP = 8f
        const val CARD_RADIUS_DP = 12f
        const val TILE_RADIUS_DP = 10f
    }

    object Typography {
        const val FOOTNOTE_SP = 10f
        const val LABEL_SP = 11f
        const val CONTROL_SP = 12f
        const val APP_TITLE_SP = 13f
        const val BODY_SP = 14f
        const val SUBTITLE_SP = 15f
        const val TITLE_SP = 27f
        const val BRAND_SP = 25f
        const val MEDIA_KICKER_SP = 9f
        const val MEDIA_TITLE_SP = BODY_SP
        const val MEDIA_SUBTITLE_SP = LABEL_SP
        const val MEDIA_STATUS_SP = FOOTNOTE_SP
        const val MEDIA_ACTION_SP = 17f
        const val SEARCH_HINT_SP = BODY_SP
    }

    object Focus {
        const val BORDER_WIDTH_DP = 2f
        const val DEFAULT_BORDER_WIDTH_DP = 1f
        const val SCALE = 1.035f
        const val SCALE_DURATION_MS = 180L
    }

    object Motion {
        const val QUICK_MS = 120L
        const val STANDARD_MS = 180L
        const val EMPHASIS_MS = 240L
    }
}
