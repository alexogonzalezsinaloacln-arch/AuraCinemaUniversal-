package com.auracinema.universal.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class AuraDesignTokensTest {
    @Test
    fun semanticTextColorsMeetWcagAaForNormalText() {
        val backgrounds = listOf(
            AuraDesignTokens.Colors.BACKGROUND,
            AuraDesignTokens.Colors.SURFACE,
            AuraDesignTokens.Colors.SURFACE_ELEVATED
        )
        val foregrounds = listOf(
            AuraDesignTokens.Colors.TEXT_PRIMARY,
            AuraDesignTokens.Colors.TEXT_SECONDARY
        )

        backgrounds.forEach { background ->
            foregrounds.forEach { foreground ->
                assertTrue(
                    "Insufficient text contrast: ${contrastRatio(foreground, background)}",
                    contrastRatio(foreground, background) >= 4.5
                )
            }
        }
    }

    @Test
    fun cinemaGoldAndFocusOutlineRemainVisibleOnCoreSurfaces() {
        val backgrounds = listOf(
            AuraDesignTokens.Colors.BACKGROUND,
            AuraDesignTokens.Colors.SURFACE,
            AuraDesignTokens.Colors.SURFACE_ELEVATED,
            AuraDesignTokens.Colors.SURFACE_FOCUSED
        )

        backgrounds.forEach { background ->
            assertTrue(contrastRatio(AuraDesignTokens.Colors.GOLD, background) >= 3.0)
            assertTrue(contrastRatio(AuraDesignTokens.Colors.FOCUS_OUTLINE, background) >= 3.0)
        }
    }

    @Test
    fun spacingTypographyAndMotionTokensArePositiveAndOrdered() {
        assertTrue(AuraDesignTokens.Spacing.XXS_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.XS_DP > AuraDesignTokens.Spacing.XXS_DP)
        assertTrue(AuraDesignTokens.Spacing.SM_DP > AuraDesignTokens.Spacing.XS_DP)
        assertTrue(AuraDesignTokens.Spacing.MD_DP > AuraDesignTokens.Spacing.SM_DP)
        assertTrue(AuraDesignTokens.Spacing.LG_DP > AuraDesignTokens.Spacing.MD_DP)
        assertTrue(AuraDesignTokens.Spacing.XL_DP > AuraDesignTokens.Spacing.LG_DP)
        assertTrue(AuraDesignTokens.Spacing.HERO_HEIGHT_DP > AuraDesignTokens.Spacing.APP_TILE_HEIGHT_DP)
        assertTrue(AuraDesignTokens.Spacing.APP_ICON_SIZE_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.ROOT_BOTTOM_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.SECTION_TOP_GAP_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.CONTROL_GAP_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_WIDGET_HORIZONTAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_WIDGET_VERTICAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_CONTROL_SIZE_DP >= AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_CONTROL_GAP_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_CONTROL_HORIZONTAL_PADDING_DP >= 0f)
        assertTrue(AuraDesignTokens.Spacing.MEDIA_CONTROL_VERTICAL_PADDING_DP >= 0f)
        assertTrue(AuraDesignTokens.Spacing.SEARCH_HORIZONTAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.SEARCH_VERTICAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.APP_TILE_HORIZONTAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.APP_TILE_VERTICAL_PADDING_DP > 0f)
        assertTrue(AuraDesignTokens.Spacing.APP_TILE_LABEL_TOP_GAP_DP > 0f)
        assertTrue(AuraDesignTokens.Typography.FOOTNOTE_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.LABEL_SP > AuraDesignTokens.Typography.FOOTNOTE_SP)
        assertTrue(AuraDesignTokens.Typography.CONTROL_SP > AuraDesignTokens.Typography.LABEL_SP)
        assertTrue(AuraDesignTokens.Typography.APP_TITLE_SP > AuraDesignTokens.Typography.CONTROL_SP)
        assertTrue(AuraDesignTokens.Typography.MEDIA_KICKER_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.MEDIA_TITLE_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.MEDIA_SUBTITLE_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.MEDIA_STATUS_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.MEDIA_ACTION_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.SEARCH_HINT_SP > 0f)
        assertTrue(AuraDesignTokens.Typography.BODY_SP > AuraDesignTokens.Typography.LABEL_SP)
        assertTrue(AuraDesignTokens.Typography.TITLE_SP > AuraDesignTokens.Typography.BODY_SP)
        assertTrue(AuraDesignTokens.Motion.QUICK_MS > 0L)
        assertTrue(AuraDesignTokens.Motion.STANDARD_MS >= AuraDesignTokens.Motion.QUICK_MS)
        assertTrue(AuraDesignTokens.Motion.EMPHASIS_MS >= AuraDesignTokens.Motion.STANDARD_MS)
    }

    @Test
    fun interactiveTargetMeetsMinimumTouchSize() {
        assertTrue(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP >= 48f)
        assertTrue(AuraDesignTokens.Focus.BORDER_WIDTH_DP >= 2f)
        assertTrue(AuraDesignTokens.Focus.SCALE > 1f)
        assertTrue(AuraDesignTokens.Focus.SCALE_DURATION_MS > 0L)
    }

    private fun contrastRatio(foreground: Int, background: Int): Double {
        val first = relativeLuminance(foreground)
        val second = relativeLuminance(background)
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92
            else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
