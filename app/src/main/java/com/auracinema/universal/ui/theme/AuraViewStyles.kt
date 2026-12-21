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
        val density = context.resources.displayMetrics.density
        fun dp(value: Float): Int = (value * density).toInt()

        return GradientDrawable().apply {
            setColor(if (focused) palette.surfaceFocused else palette.surface)
            cornerRadius = dp(AuraDesignTokens.Shape.TILE_RADIUS_DP).toFloat()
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
