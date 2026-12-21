package com.auracinema.universal

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** First runnable AURA CINEMA TV shell; framework-only to keep the baseline lightweight. */
class MainActivity : Activity() {
    private val gold = Color.rgb(201, 169, 110)
    private val background = Color.rgb(8, 9, 11)
    private val panel = Color.rgb(25, 27, 31)
    private val textColor = Color.rgb(244, 240, 231)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        window.statusBarColor = background
        window.navigationBarColor = background
        setContentView(buildHome())
    }

    private fun buildHome(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(background)
            setPadding(dp(42), dp(26), dp(42), dp(24))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("AURA", 25f, gold, true))
        header.addView(label("  CINEMA", 25f, textColor, true))
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(label("UNIVERSAL  •  ${BuildConfig.VERSION_NAME}", 12f, gold, false))
        root.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(20), dp(28), dp(20))
            setBackgroundColor(Color.rgb(18, 19, 22))
        }
        hero.addView(label("EXPERIENCIA DE ENTRETENIMIENTO", 12f, gold, true))
        hero.addView(label("Tu cine. Tu música. Tu espacio.", 27f, textColor, true).apply {
            setPadding(0, dp(12), 0, dp(8))
        })
        hero.addView(label("Una plataforma abierta, modular y diseñada para tu pantalla.", 15f, Color.LTGRAY, false))
        root.addView(hero, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)).apply {
            topMargin = dp(24)
        })
        root.addView(label("TUS APLICACIONES", 15f, gold, true).apply {
            setPadding(0, dp(24), 0, dp(12))
        })

        val scroll = ScrollView(this)
        val apps = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = (packageManager.queryIntentActivities(leanback, 0) +
            packageManager.queryIntentActivities(launcher, 0))
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        if (activities.isEmpty()) {
            apps.addView(label("No se encontraron aplicaciones disponibles.", 14f, Color.LTGRAY, false))
        } else {
            activities.chunked(4).forEach { group ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                group.forEach { info ->
                    val title = info.loadLabel(packageManager).toString()
                    val tile = TextView(this).apply {
                        text = title
                        textSize = 15f
                        setTextColor(textColor)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        maxLines = 2
                        setPadding(dp(10), dp(12), dp(10), dp(12))
                        setBackgroundColor(panel)
                        isFocusable = true
                        contentDescription = "Abrir $title"
                        setOnClickListener {
                            packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let(::startActivity)
                        }
                        setOnFocusChangeListener { view, focused ->
                            view.setBackgroundColor(if (focused) Color.rgb(65, 55, 39) else panel)
                        }
                    }
                    row.addView(tile, LinearLayout.LayoutParams(0, dp(76), 1f).apply {
                        setMargins(dp(4), dp(4), dp(4), dp(4))
                    })
                }
                repeat(4 - group.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(76), 1f)) }
                apps.addView(row)
            }
        }
        scroll.addView(apps)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(label("AURA CINEMA  •  EDICIÓN FUNDACIONAL", 10f, Color.GRAY, false).apply {
            gravity = Gravity.END
            setPadding(0, dp(12), 0, 0)
        })
        return root
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
