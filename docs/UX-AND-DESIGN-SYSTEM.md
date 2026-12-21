# AURA CINEMA — UX and Design System

Status: Product/interaction specification v1.1; implementation baseline in progress.

## Implemented design-token foundation (Module 01, partial)

The Android reference client now has a centralized, platform-neutral token contract at `app/src/main/java/com/auracinema/universal/ui/theme/AuraDesignTokens.kt`. It defines semantic Cinema Gold colors, spacing, minimum interactive-target size, corner radii, typography sizes and motion durations. The existing launcher shell consumes the semantic color tokens for its Cinema Gold surfaces, TV safe margin, typography scale and minimum search target. App tiles use shared focus surface, outline, border-width and scale-animation tokens. Automated tests check WCAG AA contrast (4.5:1) for primary and secondary text against the core surfaces, a 3:1 minimum for gold/focus indicators, and the 48 dp interactive-target baseline. Automated checks cover normal-text contrast, gold/focus contrast, minimum interactive target and focus-state token bounds.

The first reusable native-View primitive is now implemented at `ui/theme/AuraViewStyles.kt`: it creates a consistent focusable tile surface from semantic tokens, including resting/focused fill, outline and corner radius. The launcher app grid consumes this helper rather than maintaining its own tile drawable implementation. A Robolectric test verifies the resting/focused surface colors and radius. The native theme registry is implemented at `ui/theme/AuraThemes.kt` with Cinema Gold (default), Graphite and High Contrast palettes. The home screen exposes a D-pad-focusable theme selector and persists the selected palette in SharedPreferences. Theme chips now provide a high-contrast focus outline, fill change and restrained scale response; their interactive height meets the 48 dp target. Tile surfaces consume the active palette. Automated theme tests check WCAG text contrast (4.5:1) and focus-indicator contrast (3:1) across all built-in palettes. Reusable D-pad navigation is implemented in `ui/theme/AuraDpadNavigation.kt`: theme chips use explicit horizontal links, and app tiles use an explicit grid graph with predictable vertical movement through partial rows; the first app row links upward to search. Robolectric tests validate directional IDs and edge behavior. Wallpaper customization and hardware-validated focus traversal remain pending.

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


## AURA HOME — catalog navigation increment

The Android reference client exposes four remote-focusable catalog sections: All, Favorites, Cinema (streaming/video-player categories) and Music. Section selection composes with case-insensitive search and the existing favorite-first ordering. Favorites remain local to the device. Explicit linear D-pad links are assigned to the section controls. When the app list refreshes while one of its tiles has focus, the matching tile is restored when possible; changing a section leaves focus on the navigation control. This increment does not yet implement the shared global overlay host or claim hardware-validated remote behavior.

## AURA APP CATALOG — classification increment

The shared Android catalog classifier now uses normalized package IDs first and the visible application label as a fallback. Known Poweramp package IDs classify as Music; SmartTube and common video-player package patterns classify as Video Player. Unknown packages and unverified labels remain Other rather than being assigned a guessed category. This is only a navigation hint: it does not assert app compatibility, playback support or safety. Exact package IDs for device-specific apps such as Tizen Cobalto remain pending capture from a real device inventory.


## AURA APP CATALOG — user category management increment

The Android reference client offers a long-press options dialog for each installed app: toggle favorite, assign one of the seven catalog categories, or restore automatic classification. Overrides are keyed by installed component ID and persisted locally in the existing home preferences; no account or network access is required. The native selectable dialog can be operated with a TV remote. Automated policy tests cover serialization, malformed preference entries, override application, category filtering and reset behavior. The separate Installed/Discover catalog tabs and official-store discovery remain pending.
