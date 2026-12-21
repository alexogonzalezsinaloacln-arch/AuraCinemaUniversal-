# AURA First-Run Welcome Experience

Status: Product and CORE integration contract; visual implementation follows the canonical module sequence.

## Product intent

The first launch should feel like entering a premium entertainment ecosystem, not opening a conventional launcher. It takes inspiration from the clarity and pacing of a premium device setup flow while keeping AURA's own visual identity and interaction model.

## First-run sequence

1. **Identity reveal** — deep graphite/black canvas; AURA symbol and AURA CINEMA wordmark appear with a restrained champagne-gold light reveal.
2. **Immersive welcome** — subtle depth, drifting particles or a slow light field; concise welcome copy. Motion is atmospheric, never distracting.
3. **Quick setup** — language, visual theme, motion preference and optional permissions/integrations explained in plain language. No permission is requested before its feature is introduced; optional access can be skipped and configured later.
4. **Ready transition** — short branded transition into AURA HOME.

The flow is D-pad/remote-first, supports Back, visible focus, Skip where safe, and a clear completion state. Users can replay the welcome from Settings.

## Motion and media policy

- Preferred implementation: lightweight native/vector animation and layered gradients; no continuously decoded video.
- Optional cinematic video may be used only as a short, locally packaged, device-appropriate asset with a static/animated fallback. It must not stream on first launch or block setup.
- Honor system reduced-motion preference and AURA's reduce-motion setting; provide a near-static presentation.
- Respect lifecycle: pause animation when the activity is stopped; release media resources immediately.
- Keep assets resolution-appropriate and bounded. Measure cold start, memory and frame pacing on reference TV hardware before approval.
- No external network dependency, account sign-in, tracking, or special permission is required to view the welcome.

## CORE contract

CORE owns only the versioned first-run completion state, not UI rendering or animation playback. The current onboarding version is stored in app-private preferences. A fresh install shows it; completion or skip records the version; ordinary app updates do not replay it. Increment the onboarding version only when a deliberately new mandatory first-run flow is introduced. A Settings action may replay the experience without clearing completion state.

The current implementation exposes `AuraSettings.shouldShowOnboarding` and `completeOnboarding()`. UI routing belongs to the appropriate presentation module after CORE is stable.

## Acceptance criteria

- First install enters onboarding before HOME.
- Completing or skipping it enters HOME and subsequent launches bypass onboarding.
- Replaying from Settings does not reset unrelated preferences.
- Remote navigation, focus restoration, Back behavior and accessibility labels work.
- Reduced motion disables/shortens movement; low-memory devices use the static fallback.
- No video/network startup delay and no permission prompts bundled into a generic accept-all step.
- Unit and device tests cover first install, completion, skip, app update and replay.
