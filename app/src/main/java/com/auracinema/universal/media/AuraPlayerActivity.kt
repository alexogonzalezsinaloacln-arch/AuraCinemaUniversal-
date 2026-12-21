package com.auracinema.universal.media

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.auracinema.universal.audio.AuraPlaybackSession
import com.auracinema.universal.audio.AuraPlaybackState

/**
 * First AURA-owned local audio surface. Playback is foreground-only in this
 * slice: leaving the activity pauses and destroying it releases the player.
 */
class AuraPlayerActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var session: AuraPlaybackSession? = null
    private var resumed = false
    private var destroyed = false
    private var draggingSeek = false

    private lateinit var status: TextView
    private lateinit var title: TextView
    private lateinit var playPause: TextView
    private lateinit var progress: SeekBar
    private lateinit var elapsed: TextView
    private lateinit var duration: TextView

    private val progressTick = object : Runnable {
        override fun run() {
            if (!resumed || destroyed) return
            renderProgress()
            if (session?.state() == AuraPlaybackState.PLAYING) {
                handler.postDelayed(this, PROGRESS_INTERVAL_MS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = COLOR_BACKGROUND
        window.navigationBarColor = COLOR_BACKGROUND
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        setContentView(buildPlayerScreen())
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        scheduleProgress()
    }

    override fun onStop() {
        resumed = false
        handler.removeCallbacks(progressTick)
        if (session?.state() == AuraPlaybackState.PLAYING) session?.pause()
        super.onStop()
    }

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        session?.close()
        session = null
        super.onDestroy()
    }

    @Deprecated("Uses the platform document picker for API 23 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_OPEN_AUDIO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if ((data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some document providers grant a temporary read-only URI.
            } catch (_: UnsupportedOperationException) {
                // The provider may not support persistable grants.
            }
        }
        openLocalAudio(uri)
    }

    private fun buildPlayerScreen(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(48), dp(28), dp(48), dp(28))
            setBackgroundColor(COLOR_BACKGROUND)
        }
        root.addView(label("AURA  •  MEDIA ENGINE", 13f, COLOR_GOLD, true))
        title = label("REPRODUCTOR LOCAL", 27f, COLOR_TEXT, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(10))
        }
        root.addView(title)
        status = label("Selecciona un archivo de audio del dispositivo.", 15f, COLOR_MUTED, false).apply {
            gravity = Gravity.CENTER
        }
        root.addView(status)
        root.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(label("00:00", 12f, COLOR_MUTED, false).also { elapsed = it })
            progress = SeekBar(this@AuraPlayerActivity).apply {
                max = 1
                isEnabled = false
                contentDescription = "Posición de reproducción"
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(seekBar: SeekBar) { draggingSeek = true }
                    override fun onStopTrackingTouch(seekBar: SeekBar) {
                        draggingSeek = false
                        session?.seekTo(seekBar.progress.toLong())
                        renderProgress()
                    }
                    override fun onProgressChanged(seekBar: SeekBar, value: Int, fromUser: Boolean) = Unit
                })
            }
            addView(progress, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(12)
            })
            addView(label("--:--", 12f, COLOR_MUTED, false).also { duration = it })
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply {
            topMargin = dp(18)
        })
        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(action("ABRIR AUDIO", "Seleccionar archivo de audio") {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "audio/*"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, REQUEST_OPEN_AUDIO)
            })
            playPause = action("REPRODUCIR", "Reproducir o pausar") { togglePlayback() }.apply {
                isEnabled = false
            }
            addView(playPause)
        }
        root.addView(controls, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(64)
        ).apply { topMargin = dp(22) })
        root.addView(label(
            "Solo archivos locales autorizados. La reproducción se pausa al salir de esta pantalla.",
            11f, COLOR_MUTED, false
        ).apply { gravity = Gravity.CENTER; setPadding(0, dp(22), 0, 0) })
        return root
    }

    private fun openLocalAudio(uri: Uri) {
        session?.close()
        session = null
        handler.removeCallbacks(progressTick)
        title.text = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "ARCHIVO DE AUDIO"
        status.text = "PREPARANDO…"
        progress.progress = 0
        progress.max = 1
        progress.isEnabled = false
        playPause.isEnabled = false
        playPause.text = "REPRODUCIR"
        val opened = AuraPlaybackSession.open(
            context = this,
            uri = uri,
            onStateChanged = { state ->
                runOnUiThread {
                    if (destroyed) return@runOnUiThread
                    renderState(state)
                }
            }
        )
        if (opened == null) {
            status.text = "No se pudo abrir el archivo. Comprueba el acceso y el formato."
            title.text = "REPRODUCCIÓN NO DISPONIBLE"
            return
        }
        session = opened
        renderState(opened.state())
    }

    private fun togglePlayback() {
        val active = session ?: return
        val accepted = if (active.state() == AuraPlaybackState.PLAYING) {
            active.pause()
        } else {
            active.play()
        }
        if (!accepted) status.text = "No se pudo iniciar la reproducción o el audio está ocupado."
        renderState(active.state())
    }

    private fun renderState(state: AuraPlaybackState) {
        status.text = when (state) {
            AuraPlaybackState.PREPARING -> "PREPARANDO ARCHIVO…"
            AuraPlaybackState.READY -> "LISTO PARA REPRODUCIR"
            AuraPlaybackState.PLAYING -> "REPRODUCIENDO"
            AuraPlaybackState.PAUSED -> "EN PAUSA"
            AuraPlaybackState.COMPLETED -> "REPRODUCCIÓN FINALIZADA"
            AuraPlaybackState.ERROR -> "ERROR DE REPRODUCCIÓN"
            AuraPlaybackState.RELEASED -> "REPRODUCTOR CERRADO"
        }
        playPause.text = if (state == AuraPlaybackState.PLAYING) "PAUSAR" else "REPRODUCIR"
        playPause.isEnabled = state in setOf(
            AuraPlaybackState.READY, AuraPlaybackState.PLAYING,
            AuraPlaybackState.PAUSED, AuraPlaybackState.COMPLETED
        )
        progress.isEnabled = state in setOf(
            AuraPlaybackState.READY, AuraPlaybackState.PLAYING,
            AuraPlaybackState.PAUSED, AuraPlaybackState.COMPLETED
        )
        renderProgress()
        scheduleProgress()
    }

    private fun renderProgress() {
        val active = session ?: return
        val total = active.durationMs() ?: return
        val position = active.positionMs() ?: 0L
        progress.max = total.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        if (!draggingSeek) progress.progress = position.coerceIn(0L, progress.max.toLong()).toInt()
        elapsed.text = formatTime(position)
        duration.text = formatTime(total)
    }

    private fun scheduleProgress() {
        handler.removeCallbacks(progressTick)
        if (resumed && session?.state() == AuraPlaybackState.PLAYING) {
            handler.postDelayed(progressTick, PROGRESS_INTERVAL_MS)
        }
    }

    private fun action(textValue: String, description: String, click: () -> Unit) =
        TextView(this).apply {
            text = textValue
            contentDescription = description
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(COLOR_TEXT)
            setPadding(dp(22), dp(12), dp(22), dp(12))
            isFocusable = true
            isClickable = true
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(COLOR_SURFACE)
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), COLOR_GOLD)
            }
            setOnFocusChangeListener { view, focused ->
                view.alpha = if (focused) 1f else 0.82f
            }
            setOnClickListener { click() }
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun formatTime(ms: Long): String {
        val seconds = (ms.coerceAtLeast(0L) / 1000L)
        return "%d:%02d".format(seconds / 60L, seconds % 60L)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_OPEN_AUDIO = 7101
        private const val PROGRESS_INTERVAL_MS = 500L
        private const val COLOR_BACKGROUND = 0xFF08090B.toInt()
        private const val COLOR_SURFACE = 0xFF202328.toInt()
        private const val COLOR_GOLD = -2708625
        private const val COLOR_TEXT = 0xFFF4F1EA.toInt()
        private const val COLOR_MUTED = 0xFFAAA7A0.toInt()
    }
}
