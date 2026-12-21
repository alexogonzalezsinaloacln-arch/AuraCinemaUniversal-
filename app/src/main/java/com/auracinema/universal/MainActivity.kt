package com.auracinema.universal

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Lightweight Android TV launcher foundation.
 * This screen does not replace or disable the device's original system components.
 */
class MainActivity : Activity() {
    private val gold = Color.rgb(201, 169, 110)
    private val background = Color.rgb(8, 9, 11)
    private val surface = Color.rgb(25, 27, 31)
    private val foreground = Color.rgb(244, 240, 231)
    private val muted = Color.rgb(164, 164, 164)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(buildHome())
    }

    override fun onResume() {
        super.onResume()
        // Refresh the installed-app list whenever the user returns from another app.
        val content = findViewById<LinearLayout>(CONTENT_ID)
        if (content != null) {
            content.removeAllViews()
            populateApps(content)
        }
    }

    private fun buildHome(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(dp(42), dp(24), dp(42), dp(20))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("AURA", 25f, gold, true))
        header.addView(label(" CINEMA", 25f, foreground, true))
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(label("UNIVERSAL  •  ${BuildConfig.VERSION_NAME}", 12f, gold, true))
        root.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(18), dp(28), dp(18))
            setBackground(rounded(Color.rgb(18, 19, 22), dp(12)))
        }
        hero.addView(label("EXPERIENCIA DE ENTRETENIMIENTO", 12f, gold, true))
        hero.addView(label("Tu cine. Tu música. Tu espacio.", 27f, foreground, true).apply {
            setPadding(0, dp(10), 0, dp(6))
        })
        hero.addView(label("Una plataforma abierta, modular y diseñada para tu pantalla.",
            14f, muted, false))
        root.addView(hero, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(142)).apply { topMargin = dp(22) })

        root.addView(label("TUS APLICACIONES", 15f, gold, true).apply {
            setPadding(0, dp(20), 0, dp(10))
        })

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val appList = LinearLayout(this).apply {
            id = CONTENT_ID
            orientation = LinearLayout.VERTICAL
        }
        populateApps(appList)
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        root.addView(label("AURA CINEMA  •  EDICIÓN FUNDACIONAL", 10f, Color.GRAY, false).apply {
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        })
        return root
    }

    private fun populateApps(container: LinearLayout) {
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = (packageManager.queryIntentActivities(leanback, 0) +
            packageManager.queryIntentActivities(standard, 0))
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        if (resolved.isEmpty()) {
            container.addView(label("No se encontraron aplicaciones disponibles.",
                14f, muted, false))
            return
        }

        resolved.chunked(4).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val appName = resolveInfo.loadLabel(packageManager).toString()
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    background = tileBackground(false)
                    isFocusable = true
                    isClickable = true
                    contentDescription = "Abrir $appName"
                    setOnClickListener {
                        val intent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_LAUNCHER)
                            component = ComponentName(activityInfo.packageName, activityInfo.name)
                        }
                        try {
                            startActivity(intent)
                        } catch (_: Exception) {
                            // An app may have been removed or disabled since the list was drawn.
                            populateApps(container.apply { removeAllViews() })
                        }
                    }
                    setOnFocusChangeListener { view, focused ->
                        view.background = tileBackground(focused)
                        view.scaleX = if (focused) 1.035f else 1f
                        view.scaleY = if (focused) 1.035f else 1f
                    }
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(resolveInfo.loadIcon(packageManager))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                tile.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
                tile.addView(TextView(this).apply {
                    text = appName
                    textSize = 13f
                    setTextColor(this@MainActivity.foreground)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setPadding(0, dp(8), 0, 0)
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(38)))
                row.addView(tile, LinearLayout.LayoutParams(0, dp(100), 1f).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                })
            }
            repeat(4 - group.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(100), 1f))
            }
            container.addView(row)
        }
    }

    private fun tileBackground(focused: Boolean): GradientDrawable {
        val drawable = rounded(if (focused) Color.rgb(48, 42, 32) else surface, dp(10))
        drawable.setStroke(dp(if (focused) 2 else 1),
            if (focused) gold else Color.rgb(48, 50, 54))
        return drawable
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val CONTENT_ID = 0x00A001
    }
}
