# AURA CINEMA — UX and Design System

Status: Product/interaction specification v1.6; shared search, app-tile and home D-pad styling implemented in the Android reference shell. PR #38 automated tests, Android Lint and debug APK packaging passed; the current media-navigation extension is awaiting CI and device accessibility review.

## Implemented design-token foundation (Module 01, partial)

The Android reference client now has a centralized, platform-neutral token contract at `app/src/main/java/com/auracinema/universal/ui/theme/AuraDesignTokens.kt`. It defines semantic Cinema Gold colors, spacing, minimum interactive-target size, corner radii, typography sizes and motion durations. The existing launcher shell consumes the semantic color tokens for its Cinema Gold surfaces, TV safe margin, typography scale and minimum search target. App tiles use shared focus surface, outline, border-width and scale-animation tokens. Automated tests check WCAG AA contrast (4.5:1) for primary and secondary text against the core surfaces, a 3:1 minimum for gold/focus indicators, and the 48 dp interactive-target baseline. Automated checks cover normal-text contrast, gold/focus contrast, minimum interactive target and focus-state token bounds.

The first reusable native-View primitive is now implemented at `ui/theme/AuraViewStyles.kt`: it creates a consistent focusable tile surface from semantic tokens, including resting/focused fill, outline and corner radius. The launcher app grid consumes this helper rather than maintaining its own tile drawable implementation. A Robolectric test verifies the resting/focused surface colors and radius. The native theme registry is implemented at `ui/theme/AuraThemes.kt` with Cinema Gold (default), Graphite and High Contrast palettes. The home screen exposes a D-pad-focusable theme selector and persists the selected palette in SharedPreferences. Theme chips now provide a high-contrast focus outline, fill change and restrained scale response; their interactive height meets the 48 dp target. Tile surfaces consume the active palette. Automated theme tests check WCAG text contrast (4.5:1) and focus-indicator contrast (3:1) across all built-in palettes. Reusable D-pad navigation is implemented in `ui/theme/AuraDpadNavigation.kt`: theme chips use explicit horizontal links, the last theme chip links down to search, search links down to the first app tile, and app tiles use an explicit grid graph with predictable vertical movement through partial rows; the first app row links upward to search. The search field now reuses the shared theme-aware focus surface, outline and reduced-motion-aware focus scaling. App tiles consume dedicated padding/label tokens, retain the shared focusable-tile surface, and expose one concise accessible action label while decorative child views are excluded from accessibility traversal. Robolectric tests validate directional IDs and edge behavior. System reduced-motion preference is honored for focus scaling. The hero, section rhythm, app tiles, icon sizing, controls and supporting text now consume named spacing/typography tokens rather than scattered literals. Now Playing consumes the active theme palette, semantic media spacing/typography tokens, shared elevated-card and focusable-control surfaces, reduced-motion-aware focus scaling, and remote targets at least 48 dp. Theme chips reuse the same focusable-control primitive. Robolectric tests have been added for media-widget palette, visibility, target dimensions and shared surfaces; execution remains pending. Robolectric regression tests cover the combined theme → search → app grid path and the no-results state. The home D-pad graph now continues from each column in the final application row into the visible, enabled Now Playing transport controls; when no apps match, search connects directly to the available media controls. The widget reports control availability changes so the home focus graph is rebuilt as media capabilities change. Tests cover the per-column handoff and media-control left/right order; execution is pending in the current CI run. Wallpaper customization, remaining cross-screen token rollout and hardware-validated focus traversal remain pending.

## Experience principles
- TV-first 10-foot interface; D-pad and voice/text alternatives.
- Cinema Gold default: deep black, champagne gold, graphite. Themes and wallpapers remain configurable.
- Clear hierarchy, readable typography, large focus targets, restrained motion.
- Every screen has visible focus, predictable Back behavior, and loading/empty/error states.
- Content imagery is optional and never blocks navigation.
- Avoid clutter, auto-playing previews, intrusive promotions and proprietary launcher ads.

## Global shell
Navigation: Inicio, Aplicaciones, Cine, Música, Ambiente, Audio, Dispositivos, Comunidad, Ajustes. Show time and concise system status only when available. Unavailable modules are hidden or disabled with an explanation according to user preference.

## HOME composition
- Hero: user-selected wallpaper or licensed/provider artwork; never require network imagery.
- Continue/Now Playing: only with a valid exposed media session.
- Favorites row: pinned launchable apps.
- Apps row: recent/installed launchable apps.
- Quick actions: search, audio route, ambient mode, native settings.
- Optional weather only with consent and configured provider.
- Downscale/cache artwork to display size; never decode full-resolution originals unnecessarily.

## App Catalog
Two distinct tabs: Instaladas (only discovered packages/activities) and Descubrir (sourced entries with publisher, official link, platform availability and verification date). Filters: Streaming, Música, Reproductores, Smart Home, Juegos, Herramientas, Otros. Search is local-first; debounce and cancel stale network requests.

## Module screen template
Title/status, primary action, capability/connection state, settings, diagnostics and concise limitation explanation. Advanced controls are grouped and hidden when unsupported.

## Remote and accessibility
- Comfortable focus targets; focus uses outline and contrast.
- No hover-only actions.
- Deterministic D-pad traversal.
- Back closes overlays before leaving a screen.
- Restore focus after returning from native settings/apps where possible.
- Voice enhances; it is never required.

## Motion and media
Short transitions; honor reduced-motion preference. No continuous parallax on low-memory devices. Pause animations, image rotation, network refresh and visualizers when not visible. Background visualizers require an explicitly active user mode.

## Responsive behavior
Scale tokens across 720p, 1080p and 4K without linear asset-memory growth. Prefer vector icons, small type scale and reusable components. Verify overscan-safe margins and focus visibility on real TVs.


## Restauración de foco (implementación inicial)

La actividad captura el foco al salir de primer plano y lo intenta restaurar al volver. La resolución prioriza la etiqueta estable del elemento (por ejemplo, el identificador de componente de una aplicación), usa el ID de vista como alternativa y dispone de controles visibles como fallback. La restauración automática se cubre con pruebas Robolectric; el recorrido con mando físico y el retorno desde cada aplicación siguen pendientes de validación en Xiaomi TV Box.
