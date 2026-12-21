# Android App Discovery and Favorites

## Package visibility

The Android client declares only two launcher intent queries in the manifest:
- `ACTION_MAIN` + `CATEGORY_LEANBACK_LAUNCHER`
- `ACTION_MAIN` + `CATEGORY_LAUNCHER`

It does not request broad `QUERY_ALL_PACKAGES` visibility. This is a least-privilege approach for the launcher catalog and avoids claiming access to unrelated installed packages. The system's own launcher and packages are not disabled, modified, or removed.

## Discovery and launch behavior

The reference client queries both TV and standard launcher activities, removes its own activity, excludes non-exported activities, and de-duplicates by component rather than package. This permits applications that expose more than one launchable activity to remain discoverable.

Launching uses an explicit component with `ACTION_MAIN`. If the app is removed, disabled, or otherwise unavailable between discovery and selection, the launcher refreshes its catalog rather than crashing.

## Favorites

Favorites are stored locally in app-private SharedPreferences. They are keyed by flattened component name, not display label, so renaming an app does not change its favorite identity. A defensive copy is used when updating the stored set.

In this prototype, long-pressing the OK/select action on an app tile toggles its favorite state. Favorites are sorted before other apps and marked with a star. This is a first implementation, not yet a complete favorites-management screen.

## Validation still required

- Run CI on the current commit and inspect Android Lint output.
- Test app discovery against TV-only, phone-style, sideloaded, disabled, and multi-activity apps.
- Verify D-pad focus, long-press behavior, scrolling, and accessibility on a physical TV device.
- Verify coexistence with the system launcher and HOME selection flow on supported Android TV versions.
- Review Google Play policy and distribution implications before any public store release.

No physical-device validation is claimed by this document.


## Shared catalog policy

The shared domain catalog now models each launchable activity with a stable component id, package/activity identifiers, title, category, and source. Search normalization, case-insensitive matching, de-duplication, and favorite-first ordering live in the platform-neutral catalog policy. Android adapts discovered launcher activities into this model.

The package classifier is intentionally only a category hint. It does not prove the app is TV-compatible, available in a region, installable, or licensed. See [AURA APP CATALOG](AURA-APP-CATALOG.md) for the separate future Discover feed and installation policy.
