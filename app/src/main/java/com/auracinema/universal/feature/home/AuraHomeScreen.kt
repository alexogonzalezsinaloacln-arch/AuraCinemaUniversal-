package com.auracinema.universal.feature.home

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.auracinema.universal.BuildConfig
import com.auracinema.universal.media.NowPlayingWidget
import com.auracinema.universal.ui.theme.AuraDesignTokens
import com.auracinema.universal.ui.theme.AuraDpadNavigation
import com.auracinema.universal.ui.theme.AuraThemePalette
import com.auracinema.universal.ui.theme.AuraThemes

/**
 * Android presentation boundary for AURA HOME.
 *
 * Owns the Home view hierarchy and its remote-focusable controls. App discovery,
 * persistence, launch permissions and catalog policy remain in the host activity/domain.
 */
class AuraHomeScreen(
    private val activity: Activity,
    private val palette: AuraThemePalette,
    private val selectedFilter: () -> HomeFilter,
    private val onSearchChanged: (String) -> Unit,
    private val onFilterSelected: (HomeFilter) -> Unit,
    private val onThemeSelected: (AuraThemePalette) -> Unit,
    private val onCatalogModeSelected: (Boolean) -> Unit,
    private val onDiscoverCategorySelected: (String) -> Unit
) {
    val searchInput: EditText
    val appContainer: LinearLayout
    val nowPlayingWidget: NowPlayingWidget
    private val navigationItems = mutableMapOf<HomeFilter, TextView>()
    private val catalogTabItems = mutableMapOf<Boolean, TextView>()

    init {
        searchInput = EditText(activity).apply {
            id = View.generateViewId()
            hint = "Buscar aplicaciones…"
            setHintTextColor(palette.textSecondary)
            setTextColor(palette.textPrimary)
            textSize = 15f
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(palette.surface, dp(8)).apply {
                setStroke(dp(1), palette.borderSubtle)
            }
            contentDescription = "Buscar aplicaciones instaladas"
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onSearchChanged(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        }
        appContainer = LinearLayout(activity).apply {
            id = CONTENT_ID
            orientation = LinearLayout.VERTICAL
        }
        nowPlayingWidget = NowPlayingWidget(activity, palette)
    }

    fun build(): View {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            setPadding(dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP), dp(AuraDesignTokens.Spacing.LG_DP),
                dp(AuraDesignTokens.Spacing.TV_SAFE_MARGIN_DP), dp(20))
        }
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("AURA", AuraDesignTokens.Typography.BRAND_SP, palette.gold, true))
        header.addView(label(" CINEMA", AuraDesignTokens.Typography.BRAND_SP, palette.textPrimary, true))
        header.addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(label("UNIVERSAL  •  ${BuildConfig.VERSION_NAME}",
            AuraDesignTokens.Typography.LABEL_SP + 1f, palette.gold, true))
        root.addView(header)
        root.addView(buildThemePicker(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(12) })

        val hero = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(28), dp(18), dp(28), dp(18))
            background = rounded(palette.surfaceHero, dp(AuraDesignTokens.Shape.CARD_RADIUS_DP))
        }
        hero.addView(label("EXPERIENCIA DE ENTRETENIMIENTO", AuraDesignTokens.Typography.LABEL_SP, palette.gold, true))
        hero.addView(label("Tu cine. Tu música. Tu espacio.", AuraDesignTokens.Typography.TITLE_SP,
            palette.textPrimary, true).apply { setPadding(0, dp(10), 0, dp(6)) })
        hero.addView(label("Una plataforma abierta, modular y diseñada para tu pantalla.",
            AuraDesignTokens.Typography.BODY_SP, palette.textSecondary, false))
        root.addView(hero, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(142)).apply { topMargin = dp(22) })

        root.addView(label("TUS APLICACIONES", AuraDesignTokens.Typography.SUBTITLE_SP,
            palette.gold, true).apply { setPadding(0, dp(20), 0, dp(4)) })
        root.addView(label("Mantén pulsado OK para marcar favoritos o personalizar la categoría.",
            11f, palette.textSecondary, false).apply { setPadding(0, 0, 0, dp(8)) })
        root.addView(searchInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
        ).apply { bottomMargin = dp(10) })
        root.addView(buildCatalogNavigation(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })
        root.addView(buildCatalogTabs(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })

        val scroll = ScrollView(activity).apply { isFillViewport = false }
        scroll.addView(appContainer)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(nowPlayingWidget, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })
        root.addView(label("AURA CINEMA  •  EDICIÓN FUNDACIONAL", 10f, Color.GRAY, false).apply {
            gravity = Gravity.END
            setTextColor(palette.textSecondary)
            setPadding(0, dp(10), 0, 0)
        })
        return root
    }

    /**
     * Focusable empty state keeps the catalog reachable with a TV remote when
     * a search or section filter returns no installed applications.
     */
    fun createEmptyCatalogState(message: String): TextView = TextView(activity).apply {
        id = View.generateViewId()
        text = message
        textSize = 14f
        setTextColor(palette.textSecondary)
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(18), dp(16), dp(18), dp(16))
        minHeight = dp(88)
        isFocusable = true
        isFocusableInTouchMode = true
        contentDescription = message
        background = rounded(palette.surface, dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)).apply {
            setStroke(dp(1), palette.borderSubtle)
        }
        nextFocusUpId = searchInput.id
        setOnFocusChangeListener { view, focused ->
            view.background = rounded(
                if (focused) palette.surfaceFocused else palette.surface,
                dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)
            ).apply {
                setStroke(
                    dp(if (focused) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                    if (focused) palette.focusOutline else palette.borderSubtle
                )
            }
        }
    }

    fun updateNavigation() {
        navigationItems.forEach { (filter, view) -> styleNavigationItem(view, filter) }
    }

    fun updateCatalogTabs(discoverSelected: Boolean) {
        catalogTabItems.forEach { (discover, view) ->
            styleCatalogTab(view, discover, discover == discoverSelected)
        }
    }

    fun createDiscoverCategoryCard(
        title: String,
        description: String,
        onClick: () -> Unit
    ): View = TextView(activity).apply {
        text = "$title\\n$description\\nABRIR EN TIENDA OFICIAL  ›"
        textSize = 14f
        setTextColor(palette.textPrimary)
        setPadding(dp(18), dp(14), dp(18), dp(14))
        minHeight = dp(84)
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        isClickable = true
        contentDescription = "$title. $description. Buscar en la tienda oficial."
        background = rounded(palette.surface, dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)).apply {
            setStroke(dp(1), palette.borderSubtle)
        }
        setOnFocusChangeListener { view, focused ->
            view.background = rounded(
                if (focused) palette.surfaceFocused else palette.surface,
                dp(AuraDesignTokens.Shape.CARD_RADIUS_DP)
            ).apply {
                setStroke(
                    dp(if (focused) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                    if (focused) palette.focusOutline else palette.borderSubtle
                )
            }
        }
        setOnClickListener { onClick() }
    }

    
    private fun buildCatalogTabs(): View {
        val tabs = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = "Pestañas del catálogo"
        }
        listOf(false to "INSTALLED", true to "DISCOVER").forEach { (discover, title) ->
            val tab = TextView(activity).apply {
                text = title
                textSize = 12f
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                setPadding(dp(18), 0, dp(18), 0)
                contentDescription = if (discover) "Descubrir aplicaciones" else "Aplicaciones instaladas"
                setOnFocusChangeListener { view, _ ->
                    styleCatalogTab(view, discover, view.isSelected)
                }
                setOnClickListener { onCatalogModeSelected(discover) }
            }
            catalogTabItems[discover] = tab
            tabs.addView(tab, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
            ).apply { marginEnd = dp(8) })
        }
        AuraDpadNavigation.connectLinear(tabs.childrenViews())
        updateCatalogTabs(false)
        return tabs
    }

    private fun styleCatalogTab(view: View, discover: Boolean, selected: Boolean) {
        val emphasized = selected || view.hasFocus()
        (view as TextView).apply {
            isSelected = selected
            setTextColor(if (emphasized) palette.gold else palette.textSecondary)
            typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            background = rounded(
                if (emphasized) palette.surfaceFocused else palette.surface,
                dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)
            ).apply {
                setStroke(
                    dp(if (emphasized) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                    if (emphasized) palette.focusOutline else palette.borderSubtle
                )
            }
        }
    }

    private fun LinearLayout.childrenViews(): List<View> =
        (0 until childCount).map { getChildAt(it) }

    private fun buildThemePicker(): View {
        val selector = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = "Selector de tema visual"
        }
        selector.addView(label("TEMA", AuraDesignTokens.Typography.LABEL_SP, palette.textSecondary, true)
            .apply { setPadding(0, 0, dp(10), 0) })
        val chips = mutableListOf<View>()
        AuraThemes.ALL.forEach { option ->
            val selected = option.id == palette.id
            val chip = TextView(activity).apply {
                text = option.name
                textSize = 12f
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) option.gold else option.textSecondary)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = rounded(if (selected) option.surfaceFocused else option.surface,
                    dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)).apply {
                    setStroke(dp(if (selected) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                        if (selected) option.focusOutline else option.borderSubtle)
                }
                isFocusable = true
                isClickable = true
                contentDescription = "Cambiar tema a ${option.name}${if (selected) ", seleccionado" else ""}"
                setOnFocusChangeListener { view, focused ->
                    val emphasized = selected || focused
                    view.background = rounded(if (emphasized) option.surfaceFocused else option.surface,
                        dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)).apply {
                        setStroke(dp(if (emphasized) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                            if (emphasized) option.focusOutline else option.borderSubtle)
                    }
                    (view as TextView).apply {
                        setTextColor(if (emphasized) option.gold else option.textSecondary)
                        typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    }
                    val scale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
                    view.animate().scaleX(scale).scaleY(scale)
                        .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
                }
                setOnClickListener { onThemeSelected(option) }
            }
            chips.add(chip)
            selector.addView(chip, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(AuraDesignTokens.Spacing.MIN_INTERACTIVE_TARGET_DP)
            ).apply { marginEnd = dp(8) })
        }
        AuraDpadNavigation.connectLinear(chips)
        return selector
    }

    private fun buildCatalogNavigation(): View {
        val navigation = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            contentDescription = "Secciones del catálogo de aplicaciones"
        }
        val buttons = mutableListOf<View>()
        HomeFilter.values().forEach { filter ->
            val button = TextView(activity).apply {
                text = filter.label
                textSize = 12f
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                setPadding(dp(14), 0, dp(14), 0)
                contentDescription = "Mostrar ${filter.label.lowercase()}"
                setOnFocusChangeListener { view, _ -> styleNavigationItem(view as TextView, filter) }
                setOnClickListener { onFilterSelected(filter) }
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
        val selected = filter == selectedFilter()
        val focused = view.hasFocus()
        val emphasized = selected || focused
        view.setTextColor(if (emphasized) palette.gold else palette.textSecondary)
        view.typeface = if (emphasized) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        view.background = rounded(if (emphasized) palette.surfaceFocused else palette.surface,
            dp(AuraDesignTokens.Shape.CONTROL_RADIUS_DP)).apply {
            setStroke(dp(if (emphasized) AuraDesignTokens.Focus.BORDER_WIDTH_DP else 1f),
                if (emphasized) palette.focusOutline else palette.borderSubtle)
        }
        val scale = if (focused) AuraDesignTokens.Focus.SCALE else 1f
        view.animate().scaleX(scale).scaleY(scale)
            .setDuration(AuraDesignTokens.Focus.SCALE_DURATION_MS).start()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
    private fun dp(value: Float): Int = (value * activity.resources.displayMetrics.density).toInt()

    companion object { private const val CONTENT_ID = 0x00A001 }
}
