package com.auracinema.universal.media

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes

/** Compact, remote-friendly Now Playing widget for AURA screens. */
class NowPlayingWidget(
    context: Context,
    private val palette: AuraThemePalette = AuraThemes.CINEMA_GOLD
) : LinearLayout(context) {
    private val gold = palette.gold
    private val foregroundColor = palette.textPrimary
    private val muted = palette.textSecondary
    private val title = TextView(context)
    private val subtitle = TextView(context)
    private val status = TextView(context)
    private val playPause = actionButton("▶", "Reproducir o pausar")
    private val previous = actionButton("◀|", "Anterior")
    private val next = actionButton("|▶", "Siguiente")
    private var subscription: AutoCloseable? = null
    private var latest: MediaSessionSnapshot? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(9), dp(14), dp(9))
        background = rounded(palette.surface, dp(12))
        visibility = View.GONE

        val identity = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        identity.addView(TextView(context).apply {
            text = "AURA  •  NOW PLAYING"
            textSize = 9f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
        })
        title.apply {
            textSize = 14f
            setTextColor(foregroundColor)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        }
        subtitle.apply {
            textSize = 11f
            setTextColor(muted)
            maxLines = 1
        }
        status.apply {
            textSize = 10f
            setTextColor(muted)
            maxLines = 1
        }
        identity.addView(title)
        identity.addView(subtitle)
        identity.addView(status)
        addView(identity, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        previous.setOnClickListener { if (latest?.canSkipPrevious == true) MediaSessionHub.skipPrevious() }
        playPause.setOnClickListener { if (latest?.canPlayPause == true) MediaSessionHub.playPause() }
        next.setOnClickListener { if (latest?.canSkipNext == true) MediaSessionHub.skipNext() }
        addView(previous, actionParams())
        addView(playPause, actionParams())
        addView(next, actionParams())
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

    private fun render(session: MediaSessionSnapshot?) {
        latest = session
        if (session == null) {
            visibility = View.GONE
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
    }

    private fun actionButton(symbol: String, description: String) = TextView(context).apply {
        text = symbol
        contentDescription = description
        textSize = 17f
        gravity = Gravity.CENTER
        setTextColor(foregroundColor)
        isFocusable = true
        isClickable = true
        background = rounded(palette.surfaceElevated, dp(8))
        setPadding(dp(10), dp(8), dp(10), dp(8))
        setOnFocusChangeListener { view, focused ->
            view.background = rounded(
                if (focused) palette.surfaceFocused else palette.surfaceElevated,
                dp(8)
            )
        }
    }

    private fun actionParams() = LayoutParams(dp(48), dp(42)).apply {
        marginStart = dp(6)
    }

    private fun formatTime(milliseconds: Long?): String {
        if (milliseconds == null || milliseconds < 0L) return "--:--"
        val totalSeconds = milliseconds / 1000L
        return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
