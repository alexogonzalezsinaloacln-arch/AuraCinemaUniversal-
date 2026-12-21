# AURA CINEMA — Module Specification

Status: Engineering contract v1.0. Scope definition; not a claim that every module is implemented.

## Runtime principles
- AURA CORE owns lifecycle, module registry, capability registry, settings, event routing, and diagnostics.
- Modules are feature packages, not independent always-running services. Load UI and code on demand; stop observers and release resources when inactive.
- Modules communicate through versioned interfaces/events, not direct implementation dependencies.
- Core launcher remains useful offline. Network-backed modules are optional.
- Platform APIs are accessed only through platform adapters.
- Unknown capabilities are unavailable until proven. Never infer codecs, channels, HDR, ARC/eARC, or system-wide effects from UI selections.
- No root requirement, firmware modification, disabling system packages, or hidden privilege escalation.

## Module contracts

### AURA CORE
Bootstrap, module registry, feature flags, capability snapshots, settings repository, event bus, error boundary, lifecycle coordination, diagnostics. No visual screens, continuous polling, or mandatory network dependency. Acceptance: deterministic startup, registration tests, safe optional-module failure.

### AURA HOME
Home screen, D-pad navigation, focus restoration, Back behavior, app drawer, favorites, search entry, clock, quick settings entry, themes. Acceptance: all controls reachable by remote; no focus traps; OS-based app launch; local persistence; graceful empty/loading/error states.

### AURA APP CATALOG
Separate Installed (discovered on device) and Discover (verified official-store/catalog metadata) trust states. Metadata includes publisher, source URL, platform, form factor, availability, verification date, remote suitability and limitations. Never invent installed apps or promise installability. Prefer official store flows; external installation requires explicit confirmation.

### AURA CINEMA / MEDIA
Content presentation contracts, metadata providers, artwork, watchlist, media-session cards and playback handoff. No pirated streams or redistribution of provider artwork/APKs. Provider terms, attribution, licensing and cache limits are mandatory. Provider failure never blocks HOME.

### AURA AUDIO ENGINE
Route/capability inspector; app-session DSP where public APIs permit; preamp; parametric/graphic EQ; limiter/clipping protection; presets; output profiles; diagnostics. Universal Output Manager models Bluetooth, analog AUX/RCA, USB DAC, HDMI ARC/eARC, optical/coaxial only where OS/device exposes usable route data/control.
Hard boundary: app-session processing is not system-wide processing. PCM DSP cannot process an opaque encoded passthrough bitstream. Channel layout, sample rate, bit depth, codec, Atmos/DTS, spatial/360 and passthrough claims require active-pipeline/device evidence. Report scope, route, negotiated format, permission, evidence and fallback. Never fabricate surround channels or override protected media paths.

### AURA AMBIENT
Themes, wallpapers, local image rotation, screensaver, ambient modes, scene scheduling, optional Surplife/smart-light adapter. User controls network/power behavior; no constant animation while backgrounded; device scenes require explicit authorization; unsupported bulb features are marked.

### AURA AI
Provider-neutral assistant interface; Gemini/Alexa integrations only through official APIs and permissions; voice/text command routing and intent confirmation. No always-on microphone by default; no plaintext credentials; destructive/device actions require confirmation.

### AURA CONNECT
Approved device discovery, account linking, smart-home integrations, local network controls and connection status. Explicit consent, least privilege, bounded retries/timeouts, disconnect/revoke controls.

### AURA SYSTEM / DEVICE CONTROL CENTER
Safe shortcuts to native settings, device/storage/network info where public APIs permit, permission status, capability report and diagnostics. Never pretend to control settings unavailable to third-party apps.

### AURA DISPLAY
Display capability report, resolution/refresh and HDR/colour metadata where exposed, safe display shortcuts. Do not override vendor picture pipeline or claim calibration accuracy without measurement.

### AURA COMMUNITY
Feature proposals, discussion, voting, moderation, public status and changelog. Abuse controls, privacy notice and transparent decisions; offline core unaffected.

### AURA SECURITY & UPDATE
Signed update metadata, integrity verification, dependency inventory, privacy controls, data export/deletion and security reporting. Verify signatures/hashes before install; no silent privileged updates; rollback/recovery plan; no embedded secrets.

## Module lifecycle
States: DISABLED, AVAILABLE, LOADING, ACTIVE, SUSPENDED, STOPPED, DEGRADED. Disabled modules register no periodic jobs. Errors produce actionable diagnostics. Modules request only declared capabilities.

## Free and Premium
Core launcher, installed-app discovery/launch, favorites, basic themes, essential navigation and safe settings access remain useful in Free. Premium may fund advanced personalization, DSP profiles, cloud sync, automation or integrations where real costs/features justify it. No artificial degradation of essentials.

## Definition of done
Implementation, API contract, permission review, unit/contract tests, remote accessibility, offline/error behavior, performance measurement, security review, documentation and supported-device evidence. Design-only is not completion.
