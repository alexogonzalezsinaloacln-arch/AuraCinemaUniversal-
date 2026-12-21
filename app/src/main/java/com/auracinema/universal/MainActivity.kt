package com.auracinema.universal

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.auracinema.universal.core.catalog.AppCatalogPolicy
import com.auracinema.universal.core.catalog.AppCategoryClassifier
import com.auracinema.universal.core.catalog.AppDescriptor
import com.auracinema.universal.media.NowPlayingWidget
import com.auracinema.universal.ui.theme.AuraDesignTokens

/**
 * Lightweight Android TV launcher foundation.
 * The original system launcher and system components remain untouched.
 */
class MainActivity : Activity() {
    private val gold = AuraDesignTokens.Colors.GOLD
    private val background = AuraDesignTokens.Colors.BACKGROUND
    private val surface = AuraDesignTokens.Colors.SURFACE
    private val foreground = AuraDesignTokens.Colors.TEXT_PRIMARY
    private val muted = AuraDesignTokens.Colors.TEXT_SECONDARY
    private var cachedApps: List<AppEntry> = emptyList()
    private var searchQuery: String = ""
    private var searchInput: EditText? = null
    private var nowPlayingWidget: NowPlayingWidget? = null

    private val favoritePreferences by lazy {
        getSharedPreferences("aura_home_preferences", MODE_PRIVATE)
    }

    private data class AppEntry(
        val resolveInfo: ResolveInfo,
        val component: ComponentName,
        val label: String,
        val descriptor: AppDescriptor
    )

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

    override fun onStart() {
        super.onStart()
        nowPlayingWidget?.startObserving()
    }

    override fun onStop() {
        nowPlayingWidget?.stopObserving()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
    }

    private fun buildHome(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(
                dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP),
                dp(AuraDesignTokens.Spacing.LG_DP),
                dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP),
                dp(20f)
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("AURA", AuraDesignTokens.Typography.BRAND_SP, gold, true))
        header.addView(label(" CINEMA", AuraDesignTokens.Typography.BRAND_SP, foreground, true))
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(label("UNIVERSAL  •  ${BuildConfig.VERSION_NAME}", AuraDesignTokens.Typography.LABEL_SP + 1f, gold, true))
        root.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(18), dp(28), dp(18))
            setBackground(rounded(AuraDesignTokens.Colors.SURFACE_HERO, dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)))
        }
        hero.addView(label("EXPERIENCIA DE ENTRETENIMIENTO", AuraDesignTokens.Typography.LABEL_SP, gold, true))
        hero.addView(label("Tu cine. Tu música. Tu espacio.", AuraDesignTokens.Typography.TITLE_SP, foreground, true).apply {
            setPadding(0, dp(10), 0, dp(6))
        })
        hero.addView(label("Una plataforma abierta, modular y diseñada para tu pantalla.",
            AuraDesignTokens.Typography.BODY_SP, muted, false))
        root.addView(hero, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(142)).apply { topMargin = dp(22) })

        root.addView(label("TUS APLICACIONES", AuraDesignTokens.Typography.SUBTITLE_SP, gold, true).apply {
            setPadding(0, dp(20), 0, dp(4))
        })
        root.addView(label("Mantén pulsado OK sobre una aplicación para añadirla o quitarla de favoritos.",
            11f, muted, false).apply { setPadding(0, 0, 0, dp(8)) })

        searchInput = EditText(this).apply {
            hint = "Buscar aplicaciones…"
            setHintTextColor(muted)
            setTextColor(this@MainActivity.foreground)
            textSize = 15f
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(AuraDesignTokens.Spacing.MD_DP - 2f), dp(AuraDesignTokens.Spacing.XS_DP), dp(AuraDesignTokens.Spacing.MD_DP - 2f), dp(AuraDesignTokens.Spacing.XS_DP))
            background = rounded(surface, dp(8)).apply {
                setStroke(dp(1), Color.rgb(58, 60, 64))
            }
            contentDescription = "Buscar aplicaciones instaladas"
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    renderApps()
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        }
        root.addView(searchInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)).apply { bottomMargin = dp(10f) })

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val appList = LinearLayout(this).apply {
            id = CONTENT_ID
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        nowPlayingWidget = NowPlayingWidget(this)
        root.addView(nowPlayingWidget, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })

        root.addView(label("AURA CINEMA  •  EDICIÓN FUNDACIONAL", 10f, Color.GRAY, false).apply {
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        })
        return root
    }

    private fun refreshApps() {
        cachedApps = discoverApps()
        renderApps()
    }

    private fun renderApps() {
        val container = findViewById<LinearLayout>(CONTENT_ID) ?: return
        val previouslyFocusedKey = (container.findFocus()?.tag as? String)
        val appsById = cachedApps.associateBy { it.descriptor.id }
        val apps = AppCatalogPolicy.filterAndSort(
            apps = cachedApps.map { it.descriptor },
            query = searchQuery,
            favoriteIds = favoritePreferences.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()
        ).mapNotNull { appsById[it.id] }
        val favorites = favoritePreferences.getStringSet(KEY_FAVORITES, emptySet())
            ?.toSet().orEmpty()
        container.removeAllViews()

        if (apps.isEmpty()) {
            val message = if (searchQuery.isBlank()) "No se encontraron aplicaciones disponibles."
                else "No hay aplicaciones que coincidan con «$searchQuery»."
            container.addView(label(message, 14f, muted, false))
            return
        }

        apps.chunked(4).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { app ->
                val key = app.component.flattenToString()
                val isFavorite = favorites.contains(key)
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    background = tileBackground(false)
                    isFocusable = true
                    isClickable = true
                    isLongClickable = true
                    tag = key
                    contentDescription = (if (isFavorite) "Favorito. " else "") + "Abrir ${app.label}. Mantén pulsado para cambiar favorito."
                    setOnClickListener { launchApp(app.component) }
                    setOnLongClickListener {
                        val updated = favoritePreferences.getStringSet(KEY_FAVORITES, emptySet())
                            ?.toMutableSet() ?: mutableSetOf()
                        if (!updated.add(key)) updated.remove(key)
                        favoritePreferences.edit().putStringSet(KEY_FAVORITES, updated).apply()
                        refreshApps()
                        true
                    }
                    setOnFocusChangeListener { view, focused ->
                        view.background = tileBackground(focused)
                        val targetScale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                        view.animate().scaleX(targetScale).scaleY(targetScale)
                            .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
                    }
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(app.resolveInfo.loadIcon(packageManager))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                tile.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
                tile.addView(TextView(this).apply {
                    text = (if (isFavorite) "★ " else "") + app.label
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
        val focusTarget = previouslyFocusedKey?.let { container.findViewWithTag<View>(it) }
            ?: (container.getChildAt(0) as? ViewGroup)?.getChildAt(0)
        if (searchInput?.hasFocus() != true) focusTarget?.requestFocus()
    }

    private fun discoverApps(): List<AppEntry> {
        val launcherIntents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        return launcherIntents.flatMap { intent ->
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.exported }
            .map { info ->
                AppEntry(
                    resolveInfo = info,
                    component = ComponentName(info.activityInfo.packageName, info.activityInfo.name),
                    label = info.loadLabel(packageManager).toString(),
                    descriptor = AppDescriptor(
                        id = ComponentName(info.activityInfo.packageName, info.activityInfo.name).flattenToString(),
                        packageName = info.activityInfo.packageName,
                        activityName = info.activityInfo.name,
                        title = info.loadLabel(packageManager).toString(),
                        category = AppCategoryClassifier.classify(info.activityInfo.packageName)
                    )
                )
            }
            .distinctBy { it.component.flattenToString() }
    }

    private fun launchApp(component: ComponentName) {
        val intent = Intent(Intent.ACTION_MAIN).setComponent(component)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            refreshApps()
        }
    }

    private fun tileBackground(focused: Boolean): GradientDrawable {
        val drawable = rounded(
            if (focused) AuraDesignTokens.Colors.SURFACE_FOCUSED else surface,
            dp(AuraDesignTokens.Shape.TILE_RADIUS_DP)
        )
        drawable.setStroke(
            dp(if (focused) AuraDesignTokens.Focus.BORDER_WIDTH_DP else AuraDesignTokens.Focus.DEFAULT_BORDER_WIDTH_DP),
            if (focused) AuraDesignTokens.Colors.FOCUS_OUTLINE else AuraDesignTokens.Colors.BORDER_SUBTLE
        )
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

    private fun dp(value: Int): Int = dp(value.toFloat())

    private fun dp(value: Float): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val CONTENT_ID = 0x00A001
        private const val KEY_FAVORITES = "favorite_components"
    }
}
