package com.auracinema.universal.ui.theme

import android.content.Context
import android.graphics.drawable.GradientDrawable

/**
 * Shared native-View styling primitives for AURA's Android reference client.
 * Keeps focus treatment consistent without adding a UI framework dependency.
 */
object AuraViewStyles {
    /** Creates a fresh focusable tile surface using the active theme palette. */
    fun focusableTile(
        context: Context,
        focused: Boolean,
        palette: AuraThemePalette = AuraThemes.CINEMA_GOLD
    ): GradientDrawable {
        return surface(
            context = context,
            focused = focused,
            palette = palette,
            radiusDp = AuraDesignTokens.Shape.TILE_RADIUS_DP
        )
    }

    /** Elevated card surface for persistent media and utility widgets. */
    fun cardSurface(
        context: Context,
        palette: AuraThemePalette = AuraThemes.CINEMA_GOLD
    ): GradientDrawable {
        val density = context.resources.displayMetrics.density
        return GradientDrawable().apply {
            setColor(palette.surfaceElevated)
            cornerRadius = AuraDesignTokens.Shape.CARD_RADIUS_DP * density
            setStroke(
                (AuraDesignTokens.Focus.DEFAULT_BORDER_WIDTH_DP * density).toInt(),
                palette.borderSubtle
            )
        }
    }

    /** Shared surface for compact remote controls and selectable chips. */
    fun focusableControl(
        context: Context,
        focused: Boolean,
        palette: AuraThemePalette = AuraThemes.CINEMA_GOLD,
        selected: Boolean = false
    ): GradientDrawable {
        return surface(
            context = context,
            focused = focused || selected,
            palette = palette,
            radiusDp = AuraDesignTokens.Shape.CONTROL_RADIUS_DP
        )
    }

    private fun surface(
        context: Context,
        focused: Boolean,
        palette: AuraThemePalette,
        radiusDp: Float
    ): GradientDrawable {
        val density = context.resources.displayMetrics.density
        fun dp(value: Float): Int = (value * density).toInt()

        return GradientDrawable().apply {
            setColor(if (focused) palette.surfaceFocused else palette.surface)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(
                dp(
                    if (focused) AuraDesignTokens.Focus.BORDER_WIDTH_DP
                    else AuraDesignTokens.Focus.DEFAULT_BORDER_WIDTH_DP
                ),
                if (focused) palette.focusOutline else palette.borderSubtle
            )
        }
    }
}
