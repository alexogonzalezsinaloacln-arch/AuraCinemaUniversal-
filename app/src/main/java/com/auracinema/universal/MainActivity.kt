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
import com.auracinema.universal.ui.theme.AuraViewStyles
import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes
import com.auracinema.universal.ui.theme.AuraDpadNavigation
import com.auracinema.universal.ui.theme.AuraMotion
import com.auracinema.universal.ui.theme.AuraFocusRestoration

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
    private var themeChipViews: List<View> = emptyList()
    private var appTileViews: List<View> = emptyList()
    private var nowPlayingWidget: NowPlayingWidget? = null
    private var pendingFocusSnapshot: AuraFocusRestoration.Snapshot? = null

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
        if (savedInstanceState != null) {
            pendingFocusSnapshot = AuraFocusRestoration.Snapshot(savedInstanceState.getString(STATE_FOCUS_TAG), savedInstanceState.getInt(STATE_FOCUS_ID, View.NO_ID))
        }
    }

    override fun onStart() {
        super.onStart()
        nowPlayingWidget?.startObserving()
    }

    override fun onStop() {
        captureCurrentFocus()
        nowPlayingWidget?.stopObserving()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // Android may save state before onStop(); capture here as well to avoid stale focus.
        captureCurrentFocus()
        pendingFocusSnapshot?.let { snapshot ->
            snapshot.stableTag?.let { outState.putString(STATE_FOCUS_TAG, it) }
            outState.putInt(STATE_FOCUS_ID, snapshot.viewId)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        refreshApps()

        // A normal first launch or a simple pause/resume has no saved target: do not steal focus.
        val snapshot = pendingFocusSnapshot ?: return
        window.decorView.post {
            if (pendingFocusSnapshot !== snapshot) return@post
            val root = findViewById<View>(android.R.id.content) ?: return@post
            val fallback = appTileViews + listOfNotNull(searchInput) + themeChipViews +
                nowPlayingWidget?.focusableControls().orEmpty()
            AuraFocusRestoration.restore(root, snapshot, fallback)
            // Consume once, even if every candidate disappeared, to avoid repeated focus jumps.
            pendingFocusSnapshot = null
        }
    }

    private fun captureCurrentFocus() {
        val contentRoot = findViewById<View>(android.R.id.content) ?: return
        pendingFocusSnapshot = AuraFocusRestoration.capture(contentRoot) ?: pendingFocusSnapshot
    }

    private fun buildHome(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(
                dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP),
                dp(AuraDesignTokens.Spacing.LG_DP),
                dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP),
                dp(AuraDesignTokens.Spacing.ROOT_BOTTOM_PADDING_DP)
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
        ).apply { topMargin = dp(AuraDesignTokens.Spacing.SM_DP) })

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(AuraDesignTokens.Spacing.HERO_HORIZONTAL_PADDING_DP), dp(AuraDesignTokens.Spacing.HERO_VERTICAL_PADDING_DP), dp(AuraDesignTokens.Spacing.HERO_HORIZONTAL_PADDING_DP), dp(AuraDesignTokens.Spacing.HERO_VERTICAL_PADDING_DP))
            setBackground(rounded(AuraDesignTokens.Colors.SURFACE_HERO, dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)))
        }
        hero.addView(label("EXPERIENCIA DE ENTRETENIMIENTO", AuraDesignTokens.Typography.LABEL_SP, gold, true))
        hero.addView(label("Tu cine. Tu música. Tu espacio.", AuraDesignTokens.Typography.TITLE_SP, foreground, true).apply {
            setPadding(0, dp(AuraDesignTokens.Spacing.CONTROL_GAP_DP), 0, dp(AuraDesignTokens.Spacing.HERO_TITLE_BOTTOM_GAP_DP))
        })
        hero.addView(label("Una plataforma abierta, modular y diseñada para tu pantalla.",
            AuraDesignTokens.Typography.BODY_SP, muted, false))
        root.addView(hero, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(AuraDesignTokens.Spacing.HERO_HEIGHT_DP)).apply { topMargin = dp(AuraDesignTokens.Spacing.HERO_TOP_GAP_DP) })

        root.addView(label("TUS APLICACIONES", AuraDesignTokens.Typography.SUBTITLE_SP, gold, true).apply {
            setPadding(0, dp(AuraDesignTokens.Spacing.SECTION_TOP_GAP_DP), 0, dp(AuraDesignTokens.Spacing.XXS_DP))
        })
        root.addView(label("Mantén pulsado OK sobre una aplicación para añadirla o quitarla de favoritos.",
            AuraDesignTokens.Typography.LABEL_SP, muted, false).apply { setPadding(0, 0, 0, dp(AuraDesignTokens.Spacing.XS_DP)) })

        searchInput = EditText(this).apply {
            id = View.generateViewId()
            // Stable identity lets focus restoration survive Activity recreation.
            tag = SEARCH_FOCUS_TAG
            hint = "Buscar aplicaciones…"
            setHintTextColor(muted)
            setTextColor(this@MainActivity.foreground)
            textSize = AuraDesignTokens.Typography.SEARCH_HINT_SP
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            minHeight = dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
            setPadding(
                dp(AuraDesignTokens.Spacing.SEARCH_HORIZONTAL_PADDING_DP),
                dp(AuraDesignTokens.Spacing.SEARCH_VERTICAL_PADDING_DP),
                dp(AuraDesignTokens.Spacing.SEARCH_HORIZONTAL_PADDING_DP),
                dp(AuraDesignTokens.Spacing.SEARCH_VERTICAL_PADDING_DP)
            )
            background = AuraViewStyles.focusableControl(
                this@MainActivity, focused = false, palette = themePalette
            )
            contentDescription = "Buscar aplicaciones instaladas"
            setOnFocusChangeListener { view, focused ->
                view.background = AuraViewStyles.focusableControl(
                    this@MainActivity, focused = focused, palette = themePalette
                )
                AuraMotion.animateScale(
                    view,
                    if (focused) AuraDesignTokens.Focus.SCALE else 1f,
                    AuraDesignTokens.Focus.SCALE_DURATION_MS
                )
            }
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
            ViewGroup.LayoutParams.MATCH_PARENT, dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
        ).apply { bottomMargin = dp(AuraDesignTokens.Spacing.CONTROL_GAP_DP) })
        refreshHomeNavigation()

        val scroll = ScrollView(this).apply { isFillViewport = false }
        val appList = LinearLayout(this).apply {
            id = CONTENT_ID
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        nowPlayingWidget = NowPlayingWidget(this, themePalette) {
            refreshHomeNavigation()
        }
        root.addView(nowPlayingWidget, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(AuraDesignTokens.Spacing.CONTROL_GAP_DP) })
        refreshHomeNavigation()

        root.addView(label("AURA CINEMA  •  EDICIÓN FUNDACIONAL", AuraDesignTokens.Typography.FOOTNOTE_SP, Color.GRAY, false).apply {
            gravity = Gravity.END
            setTextColor(muted)
            setPadding(0, dp(AuraDesignTokens.Spacing.CONTROL_GAP_DP), 0, 0)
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
            setPadding(0, 0, dp(AuraDesignTokens.Spacing.CONTROL_GAP_DP), 0)
        })
        val themeChips = mutableListOf<View>()
        AuraThemes.ALL.forEach { option ->
            val selected = option.id == themePalette.id
            val chip = TextView(this).apply {
                // Theme selection recreates the Activity; retain the focused theme by semantic ID.
                tag = THEME_FOCUS_TAG_PREFIX + option.id
                text = option.name
                textSize = AuraDesignTokens.Typography.CONTROL_SP
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) option.gold else option.textSecondary)
                gravity = Gravity.CENTER
                setPadding(dp(AuraDesignTokens.Spacing.SM_DP), dp(AuraDesignTokens.Spacing.XS_DP), dp(AuraDesignTokens.Spacing.SM_DP), dp(AuraDesignTokens.Spacing.XS_DP))
                background = AuraViewStyles.focusableControl(
                    this@MainActivity, focused = false, palette = option, selected = selected
                )
                isFocusable = true
                isClickable = true
                contentDescription = "Cambiar tema a ${option.name}${if (selected) ", seleccionado" else ""}"
                setOnFocusChangeListener { view, focused ->
                    val emphasized = selected || focused
                    view.background = AuraViewStyles.focusableControl(
                        this@MainActivity, focused = focused, palette = option, selected = selected
                    )
                    val focusedChip = view as TextView
                    focusedChip.setTextColor(if (emphasized) option.gold else option.textSecondary)
                    focusedChip.typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    val targetScale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                    AuraMotion.animateScale(view, targetScale, AuraDesignTokens.Focus.SCALE_DURATION_MS)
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
            ).apply { marginEnd = dp(AuraDesignTokens.Spacing.XS_DP) })
        }
        themeChipViews = themeChips
        return selector
    }

    private fun refreshApps() {
        cachedApps = discoverApps()
        renderApps()
    }

    private fun renderApps() {
        val container = findViewById<LinearLayout>(CONTENT_ID) ?: return
        // Capture focus before replacing app rows: search, theme chips and Now Playing live
        // outside this container and must not lose focus during an app-list refresh.
        val focusBeforeRender = findViewById<View>(android.R.id.content)?.findFocus()
        val focusWasInAppGrid = container.hasFocus()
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
            appTileViews = emptyList()
            val message = if (searchQuery.isBlank()) "No se encontraron aplicaciones disponibles."
                else "No hay aplicaciones que coincidan con «$searchQuery»."
            container.addView(label(message, AuraDesignTokens.Typography.BODY_SP, muted, false))
            refreshHomeNavigation()
            // If the focused app disappeared and the grid is now empty, move focus to
            // the search control instead of leaving the remote without a visible owner.
            if (focusWasInAppGrid) searchInput?.requestFocus()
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
                    setPadding(
                        dp(AuraDesignTokens.Spacing.APP_TILE_HORIZONTAL_PADDING_DP),
                        dp(AuraDesignTokens.Spacing.APP_TILE_VERTICAL_PADDING_DP),
                        dp(AuraDesignTokens.Spacing.APP_TILE_HORIZONTAL_PADDING_DP),
                        dp(AuraDesignTokens.Spacing.APP_TILE_VERTICAL_PADDING_DP)
                    )
                    minimumHeight = dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
                    background = AuraViewStyles.focusableTile(this@MainActivity, focused = false, palette = themePalette)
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
                        view.background = AuraViewStyles.focusableTile(this@MainActivity, focused, palette = themePalette)
                        val targetScale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                        AuraMotion.animateScale(view, targetScale, AuraDesignTokens.Focus.SCALE_DURATION_MS)
                    }
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(app.resolveInfo.loadIcon(packageManager))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                appTiles.add(tile)
                tile.addView(icon, LinearLayout.LayoutParams(dp(AuraDesignTokens.Spacing.APP_ICON_SIZE_DP), dp(AuraDesignTokens.Spacing.APP_ICON_SIZE_DP)))
                tile.addView(TextView(this).apply {
                    text = (if (isFavorite) "★ " else "") + app.label
                    textSize = AuraDesignTokens.Typography.APP_TITLE_SP
                    setTextColor(this@MainActivity.foreground)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setPadding(0, dp(AuraDesignTokens.Spacing.APP_TILE_LABEL_TOP_GAP_DP), 0, 0)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(AuraDesignTokens.Spacing.APP_ICON_SIZE_DP)))
                row.addView(tile, LinearLayout.LayoutParams(0, dp(AuraDesignTokens.Spacing.APP_TILE_HEIGHT_DP), 1f).apply {
                    setMargins(dp(AuraDesignTokens.Spacing.XXS_DP), dp(AuraDesignTokens.Spacing.XXS_DP), dp(AuraDesignTokens.Spacing.XXS_DP), dp(AuraDesignTokens.Spacing.XXS_DP))
                })
            }
            repeat(4 - group.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(AuraDesignTokens.Spacing.APP_TILE_HEIGHT_DP), 1f))
            }
            container.addView(row)
        }
        appTileViews = appTiles
        refreshHomeNavigation()
        val focusTarget = previouslyFocusedKey?.let { container.findViewWithTag<View>(it) }
            ?: (container.getChildAt(0) as? ViewGroup)?.getChildAt(0)
        if (previouslyFocusedKey != null) {
            // Preserve the same app when it still exists. If it disappeared, use a visible
            // grid fallback; if the grid is empty, the search control owns focus instead.
            val focusRestored = focusTarget?.requestFocus() == true
            if (AuraFocusRestoration.shouldUseGridFallback(
                    focusWasInAppGrid = focusWasInAppGrid,
                    focusWasRestored = focusRestored
                )) {
                appTileViews.firstOrNull()?.requestFocus() ?: searchInput?.requestFocus()
            }
        } else if (focusWasInAppGrid) {
            appTileViews.firstOrNull()?.requestFocus() ?: searchInput?.requestFocus()
        } else if (AuraFocusRestoration.shouldRequestInitialFocus(
                hasExistingFocus = focusBeforeRender != null,
                hasPendingSnapshot = pendingFocusSnapshot != null
            )) {
            // Only the first unfocused render should choose a default tile. Refreshes must not
            // steal focus from theme controls, search, media controls or a pending restore.
            focusTarget?.requestFocus()
        }
    }

    private fun refreshHomeNavigation() {
        val search = searchInput ?: return
        AuraDpadNavigation.connectHomeNavigation(
            themeControls = themeChipViews,
            searchField = search,
            appTiles = appTileViews,
            columns = APP_GRID_COLUMNS,
            bottomControls = nowPlayingWidget?.takeIf { it.visibility == View.VISIBLE }
                ?.focusableControls().orEmpty()
        )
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
        private const val APP_GRID_COLUMNS = 4
        private const val KEY_FAVORITES = "favorite_components"
        private const val THEME_PREFERENCES = "aura_theme_preferences"
        private const val KEY_SELECTED_THEME = "selected_theme"
        private const val STATE_FOCUS_TAG = "aura_focus_tag"
        private const val STATE_FOCUS_ID = "aura_focus_id"
        private const val SEARCH_FOCUS_TAG = "search:apps"
        private const val THEME_FOCUS_TAG_PREFIX = "theme:"
    }
}
