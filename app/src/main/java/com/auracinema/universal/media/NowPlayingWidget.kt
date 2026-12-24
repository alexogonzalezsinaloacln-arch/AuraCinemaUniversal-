package com.auracinema.universal.media

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.auracinema.universal.ui.theme.AuraDesignTokens
import com.auracinema.universal.ui.theme.AuraMotion
import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes
import com.auracinema.universal.ui.theme.AuraViewStyles
import com.auracinema.universal.ui.theme.AuraDpadNavigation

/** Compact, theme-aware and remote-friendly Now Playing widget for AURA screens. */
class NowPlayingWidget(
    context: Context,
    private val palette: AuraThemePalette = AuraThemes.CINEMA_GOLD,
    private val onFocusableControlsChanged: (() -> Unit)? = null
) : LinearLayout(context) {
    private val title = TextView(context)
    private val subtitle = TextView(context)
    private val status = TextView(context)
    private val playPause = actionButton("▶", "Reproducir o pausar", "now-playing:play-pause")
    private val previous = actionButton("◀|", "Pista anterior", "now-playing:previous")
    private val next = actionButton("|▶", "Pista siguiente", "now-playing:next")
    private var subscription: AutoCloseable? = null
    private var latest: MediaSessionSnapshot? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(
            dp(AuraDesignTokens.Spacing.MEDIA_WIDGET_HORIZONTAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_WIDGET_VERTICAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_WIDGET_HORIZONTAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_WIDGET_VERTICAL_PADDING_DP)
        )
        background = AuraViewStyles.cardSurface(context, palette)
        visibility = View.GONE
        isFocusable = false
        contentDescription = "Reproductor multimedia actual"

        val identity = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = false
        }
        identity.addView(TextView(context).apply {
            text = "AURA  •  NOW PLAYING"
            textSize = AuraDesignTokens.Typography.MEDIA_KICKER_SP
            setTextColor(palette.gold)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        })
        title.apply {
            textSize = AuraDesignTokens.Typography.MEDIA_TITLE_SP
            setTextColor(palette.textPrimary)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        subtitle.apply {
            textSize = AuraDesignTokens.Typography.MEDIA_SUBTITLE_SP
            setTextColor(palette.textSecondary)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        status.apply {
            textSize = AuraDesignTokens.Typography.MEDIA_STATUS_SP
            setTextColor(palette.textSecondary)
            maxLines = 1
        }
        identity.addView(title)
        identity.addView(subtitle)
        identity.addView(status)
        addView(identity, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        previous.setOnClickListener {
            if (latest?.canSkipPrevious == true) MediaSessionHub.skipPrevious()
        }
        playPause.setOnClickListener {
            if (latest?.canPlayPause == true) MediaSessionHub.playPause()
        }
        next.setOnClickListener {
            if (latest?.canSkipNext == true) MediaSessionHub.skipNext()
        }
        addView(previous, actionParams())
        addView(playPause, actionParams())
        addView(next, actionParams())
        updateControlNavigation()
    }

    fun startObserving() {
        if (subscription != null) return
        subscription = MediaSessionHub.observe(MediaSessionObserver { sessions ->
            post { render(sessions.firstOrNull()) }
        })
    }

    fun stopObserving() {
        subscription?.close()
        subscription = null
    }

    /** Visible, enabled controls in their rendered left-to-right order. */
    fun focusableControls(): List<View> =
        listOf(previous, playPause, next).filter { it.visibility == View.VISIBLE && it.isEnabled }

    private fun updateControlNavigation() {
        AuraDpadNavigation.connectLinear(focusableControls())
        onFocusableControlsChanged?.invoke()
    }

    private fun render(session: MediaSessionSnapshot?) {
        latest = session
        if (session == null) {
            visibility = View.GONE
            updateControlNavigation()
            return
        }
        visibility = View.VISIBLE
        title.text = session.title?.takeIf { it.isNotBlank() } ?: "Reproducción activa"
        subtitle.text = listOfNotNull(session.artist, session.album).joinToString(" · ")
            .ifBlank { session.packageName }
        status.text = (if (session.isPlaying) "REPRODUCIENDO" else "EN PAUSA") +
            (session.durationMs?.let { "  •  ${formatTime(session.positionMs)} / ${formatTime(it)}" } ?: "")
        playPause.text = if (session.isPlaying) "Ⅱ" else "▶"
        playPause.isEnabled = session.canPlayPause
        previous.visibility = if (session.canSkipPrevious) View.VISIBLE else View.GONE
        next.visibility = if (session.canSkipNext) View.VISIBLE else View.GONE
        previous.isEnabled = session.canSkipPrevious
        next.isEnabled = session.canSkipNext
        updateControlNavigation()
    }

    private fun actionButton(symbol: String, description: String, stableTag: String) = TextView(context).apply {
        tag = stableTag
        text = symbol
        contentDescription = description
        textSize = AuraDesignTokens.Typography.MEDIA_ACTION_SP
        gravity = Gravity.CENTER
        setTextColor(palette.textPrimary)
        minWidth = dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_SIZE_DP)
        minHeight = dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_SIZE_DP)
        isFocusable = true
        isClickable = true
        background = AuraViewStyles.focusableControl(context, focused = false, palette = palette)
        setPadding(
            dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_HORIZONTAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_VERTICAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_HORIZONTAL_PADDING_DP),
            dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_VERTICAL_PADDING_DP)
        )
        setOnFocusChangeListener { view, focused ->
            view.background = AuraViewStyles.focusableControl(context, focused, palette)
            AuraMotion.animateScale(
                view,
                if (focused) AuraDesignTokens.Focus.SCALE else 1f,
                AuraDesignTokens.Focus.SCALE_DURATION_MS
            )
        }
    }

    private fun actionParams() = LayoutParams(
        dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_SIZE_DP),
        dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_SIZE_DP)
    ).apply {
        marginStart = dp(AuraDesignTokens.Spacing.MEDIA_CONTROL_GAP_DP)
    }

    private fun formatTime(milliseconds: Long?): String {
        if (milliseconds == null || milliseconds < 0L) return "--:--"
        val totalSeconds = milliseconds / 1000L
        return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    private fun dp(value: Float): Int =
        (value * resources.displayMetrics.density).toInt()
}
