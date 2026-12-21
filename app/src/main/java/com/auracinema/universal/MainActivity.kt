package com.auracinema.universal

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.auracinema.universal.core.catalog.AppCatalogPolicy
import com.auracinema.universal.core.catalog.AppCategory
import com.auracinema.universal.core.catalog.AppCategoryClassifier
import com.auracinema.universal.core.catalog.AppCategoryOverrides
import com.auracinema.universal.core.catalog.AppDescriptor
import com.auracinema.universal.ui.theme.AuraDesignTokens
import com.auracinema.universal.ui.theme.AuraViewStyles
import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes
import com.auracinema.universal.ui.theme.AuraDpadNavigation
import com.auracinema.universal.feature.home.AuraHomeScreen
import com.auracinema.universal.feature.home.HomeFilter
import com.auracinema.universal.media.AuraMediaAccess
import com.auracinema.universal.media.AuraPlayerActivity

/**
 * Lightweight Android TV launcher foundation.
 * The original system launcher and system components remain untouched.
 */
class MainActivity : Activity() {
    private var themePalette: AuraThemePalette = AuraThemes.CINEMA_GOLD
    private val background: Int get() = themePalette.background
    private val foreground: Int get() = themePalette.textPrimary
    private val muted: Int get() = themePalette.textSecondary
    private var cachedApps: List<AppEntry> = emptyList()
    private var searchQuery: String = ""
    private lateinit var homeScreen: AuraHomeScreen
    private var selectedHomeFilter: HomeFilter = HomeFilter.ALL
    private var isDiscoverMode: Boolean = false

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
        homeScreen = AuraHomeScreen(
            activity = this,
            palette = themePalette,
            selectedFilter = { selectedHomeFilter },
            onSearchChanged = { query ->
                searchQuery = query
                renderApps()
            },
            onFilterSelected = { filter ->
                selectedHomeFilter = filter
                homeScreen.updateNavigation()
                renderApps()
            },
            onThemeSelected = { option ->
                getSharedPreferences(THEME_PREFERENCES, MODE_PRIVATE).edit()
                    .putString(KEY_SELECTED_THEME, option.id)
                    .apply()
                recreate()
            },
            onCatalogModeSelected = { discover ->
                isDiscoverMode = discover
                homeScreen.updateCatalogTabs(discover)
                renderApps()
            },
            onDiscoverCategorySelected = ::openStoreSearch
        )
        val homeRoot = homeScreen.build() as LinearLayout
        mediaPlayerButton = buildMediaPlayerButton()
        mediaAccessButton = buildMediaAccessButton()
        homeRoot.addView(mediaPlayerButton, homeRoot.childCount - 1)
        homeRoot.addView(mediaAccessButton, homeRoot.childCount - 1)
        mediaPlayerButton.nextFocusUpId = homeScreen.searchInput.id
        mediaAccessButton.nextFocusLeftId = mediaPlayerButton.id
        mediaPlayerButton.nextFocusRightId = mediaAccessButton.id
        setContentView(homeRoot)
    }

    override fun onStart() {
        super.onStart()
        homeScreen.nowPlayingWidget.startObserving()
    }

    override fun onStop() {
        homeScreen.nowPlayingWidget.stopObserving()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
        updateMediaAccessStatus()
    }

    private lateinit var mediaAccessButton: TextView
    private lateinit var mediaPlayerButton: TextView

    private fun buildMediaPlayerButton(): TextView = TextView(this).apply {
        id = View.generateViewId()
        text = "ABRIR REPRODUCTOR AURA"
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        isFocusable = true
        isClickable = true
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = AuraViewStyles.focusableTile(this@MainActivity, focused = false, palette = themePalette)
        contentDescription = "Abrir reproductor local de audio AURA"
        setOnFocusChangeListener { view, focused ->
            view.background = AuraViewStyles.focusableTile(this@MainActivity, focused, palette = themePalette)
        }
        setOnClickListener {
            startActivity(Intent(this@MainActivity, AuraPlayerActivity::class.java))
        }
    }

    private fun buildMediaAccessButton(): TextView = TextView(this).apply {
        id = View.generateViewId()
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        isFocusable = true
        isClickable = true
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = AuraViewStyles.focusableTile(this@MainActivity, focused = false, palette = themePalette)
        contentDescription = "Configurar acceso de controles multimedia"
        setOnFocusChangeListener { view, focused ->
            view.background = AuraViewStyles.focusableTile(this@MainActivity, focused, palette = themePalette)
        }
        setOnClickListener {
            if (!AuraMediaAccess.openSettings(this@MainActivity)) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Acceso multimedia")
                    .setMessage("Abre Ajustes > Acceso especial de aplicaciones > Acceso a notificaciones y activa AURA CINEMA.")
                    .setPositiveButton("Entendido", null)
                    .show()
            }
        }
    }

    private fun updateMediaAccessStatus() {
        if (!::mediaAccessButton.isInitialized) return
        val granted = AuraMediaAccess.isNotificationAccessGranted(this)
        mediaAccessButton.text = if (granted) {
            "ACCESO MULTIMEDIA ACTIVADO  •  GESTIONAR"
        } else {
            "ACTIVAR CONTROLES MULTIMEDIA"
        }
        mediaAccessButton.contentDescription = if (granted) {
            "Acceso a sesiones multimedia activado. Abrir ajustes."
        } else {
            "Activar acceso a sesiones multimedia. Se abrirán los ajustes del sistema."
        }
    }

    private fun refreshApps() {
        cachedApps = discoverApps()
        renderApps()
    }

    private fun renderApps() {
        val container = homeScreen.appContainer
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

        if (isDiscoverMode) {
            val categories = filterDiscoverCategories(
                DISCOVER_CATEGORIES,
                searchQuery
            )
            if (categories.isEmpty()) {
                val emptyState = homeScreen.createEmptyCatalogState(
                    if (searchQuery.isBlank()) "No hay categorías disponibles."
                    else "No hay categorías que coincidan con «$searchQuery»."
                )
                container.addView(emptyState)
                if (restoreCatalogFocus ||
                    (!homeScreen.searchInput.hasFocus() && window.decorView.findFocus() == null)
                ) {
                    emptyState.requestFocus()
                }
                return
            }
            categories.forEach { category ->
                container.addView(
                    homeScreen.createDiscoverCategoryCard(category.title, category.description),
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                )
            }
            val categoryCards = (0 until container.childCount).map { container.getChildAt(it) }
            AuraDpadNavigation.connectLinear(categoryCards)
            categoryCards.forEach { it.nextFocusUpId = homeScreen.searchInput.id }
            if (restoreCatalogFocus ||
                (!homeScreen.searchInput.hasFocus() && window.decorView.findFocus() == null)
            ) {
                categoryCards.firstOrNull()?.requestFocus()
            }
            return
        }

        if (apps.isEmpty()) {
            val message = if (searchQuery.isBlank()) "No se encontraron aplicaciones disponibles."
                else "No hay aplicaciones que coincidan con «$searchQuery»."
            val emptyState = homeScreen.createEmptyCatalogState(message)
            container.addView(emptyState)
            if (restoreCatalogFocus ||
                (!homeScreen.searchInput.hasFocus() && window.decorView.findFocus() == null)
            ) {
                emptyState.requestFocus()
            }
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
        AuraDpadNavigation.connectGrid(appTiles, columns = 4, upBoundaryId = homeScreen.searchInput.id)
        val focusTarget = previouslyFocusedKey?.let { container.findViewWithTag<View>(it) }
            ?: (container.getChildAt(0) as? ViewGroup)?.getChildAt(0)
        if (restoreCatalogFocus || (!homeScreen.searchInput.hasFocus() && window.decorView.findFocus() == null)) {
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

    private fun openStoreSearch(category: String) {
        val query = "Android TV $category"
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            android.net.Uri.parse("market://search?q=" + android.net.Uri.encode(query))
        )
        try {
            startActivity(marketIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                android.net.Uri.parse(
                    "https://play.google.com/store/search?q=" + android.net.Uri.encode(query) + "&c=apps"
                )
            )
            try {
                startActivity(webIntent)
            } catch (_: Exception) {
                AlertDialog.Builder(this)
                    .setTitle("Tienda no disponible")
                    .setMessage("No se pudo abrir Google Play en este dispositivo. Puedes consultar la tienda oficial desde un navegador.")
                    .setPositiveButton("Entendido", null)
                    .show()
            }
        }
    }

    private fun launchApp(component: ComponentName) {
        val intent = Intent(Intent.ACTION_MAIN).setComponent(component)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            refreshApps()
        }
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
        private val DISCOVER_CATEGORIES = listOf(
            DiscoverCategory("Streaming", "Películas, series y televisión"),
            DiscoverCategory("Música", "Reproductores y servicios de audio"),
            DiscoverCategory("Reproductores", "Reproductores de vídeo y formatos locales"),
            DiscoverCategory("Smart Home", "Control de hogar y dispositivos conectados"),
            DiscoverCategory("Juegos", "Juegos compatibles con Android TV"),
            DiscoverCategory("Herramientas", "Utilidades y aplicaciones para tu pantalla")
        )

        private const val KEY_FAVORITES = "favorite_components"
        private const val KEY_CATEGORY_OVERRIDES = "category_overrides"
        private const val THEME_PREFERENCES = "aura_theme_preferences"
        private const val KEY_SELECTED_THEME = "selected_theme"
    }
}

internal data class DiscoverCategory(val title: String, val description: String)

internal fun filterDiscoverCategories(
    categories: List<DiscoverCategory>,
    query: String
): List<DiscoverCategory> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isEmpty()) return categories
    return categories.filter { category ->
        category.title.contains(normalizedQuery, ignoreCase = true) ||
            category.description.contains(normalizedQuery, ignoreCase = true)
    }
}
