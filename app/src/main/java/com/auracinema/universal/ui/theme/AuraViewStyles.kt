package com.auracinema.universal.ui.theme

import android.content.Context
import android.graphics.drawable.GradientDrawable

/**
 * Shared native-View styling primitives for AURA's Android reference client.
 * Keeps focus treatment consistent without adding a UI framework dependency.
 */
object AuraViewStyles {
    /**
     * Creates the standard focusable tile surface in its focused or resting state.
     * The returned drawable is a fresh instance and can safely be assigned to a View.
     */
    fun focusableTile(context: Context, focused: Boolean): GradientDrawable {
        val density = context.resources.displayMetrics.density
        fun dp(value: Float): Int = (value * density).toInt()

        return GradientDrawable().apply {
            setColor(
                if (focused) AuraDesignTokens.Colors.SURFACE_FOCUSED
                else AuraDesignTokens.Colors.SURFACE
            )
            cornerRadius = dp(AuraDesignTokens.Shape.TILE_RADIUS_DP).toFloat()
            setStroke(
                dp(
                    if (focused) AuraDesignTokens.Focus.BORDER_WIDTH_DP
                    else AuraDesignTokens.Focus.DEFAULT_BORDER_WIDTH_DP
                ),
                if (focused) AuraDesignTokens.Colors.FOCUS_OUTLINE
                else AuraDesignTokens.Colors.BORDER_SUBTLE
            )
        }
    }
}
