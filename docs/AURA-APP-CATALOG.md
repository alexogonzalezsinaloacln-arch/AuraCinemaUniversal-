# AURA APP CATALOG

## Product contract

AURA APP CATALOG has two distinct surfaces:

1. **Installed** — applications the current platform adapter has actually discovered and can attempt to launch.
2. **Discover** — applications listed by an official store integration or a curated, attributable catalog source. A listing is not proof that the app is installable on the current device.

The catalog must never invent installed apps, pretend an external listing is installed, or promise compatibility based only on a brand name.

## Categories

The shared domain model currently defines Streaming, Music, Video player, Smart home, Games, Tools, and Other. Package-name classification is a best-effort display hint. It must remain conservative and must not grant capabilities or compatibility.

Examples intended for future discovery entries include Netflix, Spotify, Prime Video, Disney+, Apple TV, YouTube, Plex, Kodi, VLC, SmartTube, Poweramp, Google Home, Alexa, and Surplife. Their presence in a future catalog must be sourced, platform-specific, and clearly labeled. The current Android launcher discovers installed launchable activities; it does not yet provide a remote online store catalog.

## Installation and distribution rules

- Prefer official store detail pages and their native installation flow.
- Google Play availability must be checked for the current device/account/region by the store itself; do not infer it from a package name.
- Never download or redistribute proprietary app APKs from unofficial mirrors.
- External APK installation, if added, must use a verified publisher/source, display signer/version/source information, require explicit user confirmation, and rely on the platform's normal user-authorized install flow.
- Do not bypass Android package installer, device policy, DRM, licensing, or store restrictions.
- Do not request broad package visibility unless a documented platform requirement and policy review justify it.
- Do not scrape store listings or logos in violation of provider terms. Store integrations must use approved APIs, links, or user-facing intents.

## Compatibility model

Each future discovery item should include:
- publisher and canonical store/source link;
- target platform and device form factor;
- installation method and availability state;
- minimum OS/API requirements where known;
- remote-control and TV-layout suitability evidence;
- last verification timestamp and source;
- limitations, regional restrictions, and subscription/payment notes where applicable.

Possible states: INSTALLED, AVAILABLE_IN_OFFICIAL_STORE, NOT_AVAILABLE_FOR_DEVICE, EXTERNAL_SOURCE_REQUIRES_REVIEW, UNKNOWN. Unknown is never presented as installable.

## Current implementation status

- Android client: discovers installed launchable activities using scoped package visibility.
- Domain: platform-neutral app descriptor, categories, conservative package classifier, case-insensitive search, de-duplication, and favorite-first ordering.
- Not implemented yet: remote Discover feed, Google Play API/store integration, external APK installer, cloud catalog, app update management, device compatibility verification.
- Physical Android TV / Google TV testing remains required.
