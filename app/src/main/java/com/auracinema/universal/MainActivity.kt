package com.auracinema.universal

import android.app.Activity
import android.app.AlertDialog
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
import com.auracinema.universal.core.catalog.AppCategory
import com.auracinema.universal.core.catalog.AppCategoryClassifier
import com.auracinema.universal.core.catalog.AppCategoryOverrides
import com.auracinema.universal.core.catalog.AppDescriptor
import com.auracinema.universal.media.NowPlayingWidget
import com.auracinema.universal.ui.theme.AuraDesignTokens
import com.auracinema.universal.ui.theme.AuraViewStyles
import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes
import com.auracinema.universal.ui.theme.AuraDpadNavigation

/**
 * Lightweight Android TV launcher foundation.
 * The original system launcher and system components remain untouched.
 */
class MainActivity : Activity() {
    private var themePalette: AuraThemePalette = AuraThemes.CINEMA_GOLD
    private val gold: Int get() = themePalette.gold
    private val background: Int get() = themePalette.background
    private val surface: Int get() = themePalette.surface
    private val foreground: Int get() = themePalette.textPrimary
    private val muted: Int get() = themePalette.textSecondary
    private var cachedApps: List<AppEntry> = emptyList()
    private var searchQuery: String = ""
    private var searchInput: EditText? = null
    private var nowPlayingWidget: NowPlayingWidget? = null
    private var selectedHomeFilter: HomeFilter = HomeFilter.ALL
    private val navigationItems = mutableMapOf<HomeFilter, TextView>()

    private enum class HomeFilter(
        val label: String,
        val categories: Set<AppCategory>? = null,
        val favoritesOnly: Boolean = false
    ) {
        ALL("TODAS"),
        FAVORITES("FAVORITOS", favoritesOnly = true),
        CINEMA("CINE", setOf(AppCategory.STREAMING, AppCategory.VIDEO_PLAYER)),
        MUSIC("MÚSICA", setOf(AppCategory.MUSIC))
    }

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
        val themeId = getSharedPreferences(THEME_PREFERENCES, MODE_PRIVATE)
            .getString(KEY_SELECTED_THEME, AuraThemes.CINEMA_GOLD.id)
        themePalette = AuraThemes.fromId(themeId)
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
        root.addView(buildThemePicker(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) })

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
        root.addView(label("Mantén pulsado OK para marcar favoritos o personalizar la categoría.",
            11f, muted, false).apply { setPadding(0, 0, 0, dp(8)) })

        searchInput = EditText(this).apply {
            id = View.generateViewId()
            hint = "Buscar aplicaciones…"
            setHintTextColor(muted)
            setTextColor(this@MainActivity.foreground)
            textSize = 15f
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(AuraDesignTokens.Spacing.MD_DP - 2f), dp(AuraDesignTokens.Spacing.XS_DP), dp(AuraDesignTokens.Spacing.MD_DP - 2f), dp(AuraDesignTokens.Spacing.XS_DP))
            background = rounded(surface, dp(8)).apply {
                setStroke(dp(1), themePalette.borderSubtle)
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
        root.addView(buildCatalogNavigation(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8f) })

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
            setTextColor(muted)
            setPadding(0, dp(10), 0, 0)
        })
        return root
    }

    private fun buildThemePicker(): View {
        val selector = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = "Selector de tema visual"
        }
        selector.addView(label("TEMA", AuraDesignTokens.Typography.LABEL_SP, muted, true).apply {
            setPadding(0, 0, dp(10), 0)
        })
        val themeChips = mutableListOf<View>()
        AuraThemes.ALL.forEach { option ->
            val selected = option.id == themePalette.id
            val chip = TextView(this).apply {
                text = option.name
                textSize = 12f
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) option.gold else option.textSecondary)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = rounded(
                    if (selected) option.surfaceFocused else option.surface,
                    dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)
                ).apply {
                    setStroke(
                        dp(if (selected) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                        if (selected) option.focusOutline else option.borderSubtle
                    )
                }
                isFocusable = true
                isClickable = true
                contentDescription = "Cambiar tema a ${option.name}${if (selected) ", seleccionado" else ""}"
                setOnFocusChangeListener { view, focused ->
                    val emphasized = selected || focused
                    view.background = rounded(
                        if (emphasized) option.surfaceFocused else option.surface,
                        dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)
                    ).apply {
                        setStroke(
                            dp(if (focused || selected) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                            if (focused || selected) option.focusOutline else option.borderSubtle
                        )
                    }
                    val focusedChip = view as TextView
                    focusedChip.setTextColor(if (emphasized) option.gold else option.textSecondary)
                    focusedChip.typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    val targetScale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                    view.animate().scaleX(targetScale).scaleY(targetScale)
                        .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
                }
                setOnClickListener {
                    getSharedPreferences(THEME_PREFERENCES, MODE_PRIVATE).edit()
                        .putString(KEY_SELECTED_THEME, option.id)
                        .apply()
                    recreate()
                }
            }
            themeChips.add(chip)
            selector.addView(chip, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
            ).apply { marginEnd = dp(8) })
        }
        AuraDpadNavigation.connectLinear(themeChips)
        return selector
    }

    private fun buildCatalogNavigation(): View {
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = "Secciones del catálogo de aplicaciones"
        }
        val buttons = mutableListOf<View>()
        HomeFilter.values().forEach { filter ->
            val button = TextView(this).apply {
                text = filter.label
                textSize = 12f
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                setPadding(dp(14), 0, dp(14), 0)
                contentDescription = "Mostrar ${filter.label.lowercase()}"
                setOnFocusChangeListener { view, _ -> styleNavigationItem(view as TextView, filter) }
                setOnClickListener {
                    selectedHomeFilter = filter
                    updateCatalogNavigation()
                    renderApps()
                }
            }
            navigationItems[filter] = button
            buttons.add(button)
            navigation.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
            ).apply { marginEnd = dp(8) })
            styleNavigationItem(button, filter)
        }
        AuraDpadNavigation.connectLinear(buttons)
        return navigation
    }

    private fun styleNavigationItem(view: TextView, filter: HomeFilter) {
        val selected = filter == selectedHomeFilter
        val focused = view.hasFocus()
        val emphasized = selected || focused
        view.setTextColor(if (emphasized) themePalette.gold else muted)
        view.typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        view.background = rounded(
            if (emphasized) themePalette.surfaceFocused else surface,
            dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)
        ).apply {
            setStroke(
                dp(if (emphasized) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                if (emphasized) themePalette.focusOutline else themePalette.borderSubtle
            )
        }
        val scale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
        view.animate().scaleX(scale).scaleY(scale)
            .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
    }

    private fun updateCatalogNavigation() {
        navigationItems.forEach { (filter, view) -> styleNavigationItem(view, filter) }
    }

    private fun refreshApps() {
        cachedApps = discoverApps()
        renderApps()
    }

    private fun renderApps() {
        val container = findViewById<LinearLayout>(CONTENT_ID) ?: return
        val previouslyFocusedKey = (container.findFocus()?.tag as? String)
        val restoreCatalogFocus = container.hasFocus()
        val appsById = cachedApps.associateBy { it.descriptor.id }
        val apps = AppCatalogPolicy.filterAndSort(
            apps = cachedApps.map { it.descriptor },
            query = searchQuery,
            favoriteIds = favoritePreferences.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty(),
            categories = selectedHomeFilter.categories,
            favoritesOnly = selectedHomeFilter.favoritesOnly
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

        val appTiles = mutableListOf<View>()
        apps.chunked(4).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { app ->
                val key = app.component.flattenToString()
                val isFavorite = favorites.contains(key)
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    background = AuraViewStyles.focusableTile(this@MainActivity, focused = false, palette = themePalette)
                    isFocusable = true
                    isClickable = true
                    isLongClickable = true
                    tag = key
                    contentDescription = (if (isFavorite) "Favorito. " else "") + "Abrir ${app.label}. Mantén pulsado para cambiar favorito."
                    setOnClickListener { launchApp(app.component) }
                    setOnLongClickListener {
                        showAppOptions(app, key)
                        true
                    }
                    setOnFocusChangeListener { view, focused ->
                        view.background = AuraViewStyles.focusableTile(this@MainActivity, focused, palette = themePalette)
                        val targetScale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                        view.animate().scaleX(targetScale).scaleY(targetScale)
                            .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
                    }
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(app.resolveInfo.loadIcon(packageManager))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                appTiles.add(tile)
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
        AuraDpadNavigation.connectGrid(appTiles, columns = 4, upBoundaryId = searchInput?.id)
        val focusTarget = previouslyFocusedKey?.let { container.findViewWithTag<View>(it) }
            ?: (container.getChildAt(0) as? ViewGroup)?.getChildAt(0)
        if (restoreCatalogFocus || (searchInput?.hasFocus() != true && window.decorView.findFocus() == null)) {
            focusTarget?.requestFocus()
        }
    }

    private fun discoverApps(): List<AppEntry> {
        val launcherIntents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val overrides = categoryOverrides()
        return launcherIntents.flatMap { intent ->
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.exported }
            .map { info ->
                val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                val appLabel = info.loadLabel(packageManager).toString()
                val id = component.flattenToString()
                AppEntry(
                    resolveInfo = info,
                    component = component,
                    label = appLabel,
                    descriptor = AppDescriptor(
                        id = id,
                        packageName = info.activityInfo.packageName,
                        activityName = info.activityInfo.name,
                        title = appLabel,
                        category = overrides[id] ?: AppCategoryClassifier.classify(info.activityInfo.packageName, appLabel)
                    )
                )
            }
            .distinctBy { it.component.flattenToString() }
    }

    private fun categoryOverrides(): Map<String, AppCategory> =
        AppCategoryOverrides.decode(
            favoritePreferences.getStringSet(KEY_CATEGORY_OVERRIDES, emptySet())?.toSet().orEmpty()
        )

    private fun showAppOptions(app: AppEntry, key: String) {
        val isFavorite = key in favoritePreferences.getStringSet(KEY_FAVORITES, emptySet()).orEmpty()
        val options = arrayOf(
            if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
            "Cambiar categoría",
            "Restablecer categoría automática"
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val updated = favoritePreferences.getStringSet(KEY_FAVORITES, emptySet())
                            ?.toMutableSet() ?: mutableSetOf()
                        if (!updated.add(key)) updated.remove(key)
                        favoritePreferences.edit().putStringSet(KEY_FAVORITES, updated).apply()
                        refreshApps()
                    }
                    1 -> showCategoryPicker(app, key)
                    2 -> {
                        val updated = categoryOverrides().toMutableMap().apply { remove(key) }
                        favoritePreferences.edit()
                            .putStringSet(KEY_CATEGORY_OVERRIDES, AppCategoryOverrides.encode(updated))
                            .apply()
                        refreshApps()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showCategoryPicker(app: AppEntry, key: String) {
        val categories = AppCategory.values()
        val labels = categories.map { categoryLabel(it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Categoría de ${app.label}")
            .setItems(labels) { _, which ->
                val updated = categoryOverrides().toMutableMap().apply { put(key, categories[which]) }
                favoritePreferences.edit()
                    .putStringSet(KEY_CATEGORY_OVERRIDES, AppCategoryOverrides.encode(updated))
                    .apply()
                refreshApps()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun categoryLabel(category: AppCategory): String = when (category) {
        AppCategory.STREAMING -> "Streaming"
        AppCategory.MUSIC -> "Música"
        AppCategory.VIDEO_PLAYER -> "Reproductores"
        AppCategory.SMART_HOME -> "Smart Home"
        AppCategory.GAMES -> "Juegos"
        AppCategory.TOOLS -> "Herramientas"
        AppCategory.OTHER -> "Otros"
    }

    private fun launchApp(component: ComponentName) {
        val intent = Intent(Intent.ACTION_MAIN).setComponent(component)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            refreshApps()
        }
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
        private const val KEY_CATEGORY_OVERRIDES = "category_overrides"
        private const val THEME_PREFERENCES = "aura_theme_preferences"
        private const val KEY_SELECTED_THEME = "selected_theme"
    }
}
