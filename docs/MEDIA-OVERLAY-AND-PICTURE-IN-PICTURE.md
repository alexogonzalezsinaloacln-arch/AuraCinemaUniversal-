# AURA Media Overlay — Background Audio and Minimized Video

Status: Product and platform contract. Implementation is scheduled after AURA CORE.

## 1. Persistent Now Playing widget

The global shell may display a compact Now Playing surface while the user browses HOME, apps, settings or other AURA modules.

Required states:
- Hidden when no active media session is exposed.
- Compact: artwork/icon, title, artist or app name, play/pause and next/previous only when supported.
- Expanded: progress and seek only when the active session exposes valid duration/position and transport callbacks.
- Focusable with D-pad; Back collapses the expanded widget before leaving the current screen.
- No polling loop. Subscribe to Android MediaSessionManager callbacks while the shell is visible; release the listener when the shell stops.
- Show the originating app and clearly distinguish unavailable controls.
- The widget controls an external player session; it does not take ownership of or duplicate audio playback.

Android integration boundary:
- Cross-app session discovery requires the user to grant Notification Listener access to AURA on supported Android versions/devices.
- Session metadata and transport controls vary by player. Some apps do not expose all controls.
- Audio playback must continue in the originating app/service; AURA must not keep a duplicate decoder alive.
- No forced interruption, volume takeover or hidden accessibility service.

## 2. Minimized video / PiP

The desired experience is a floating video window while the user searches apps, opens AURA screens or checks information.

Two distinct paths must never be conflated:

### A. External player PiP
- AURA may offer a clearly labelled "Minimize video" action only when the current player and OS expose a supported PiP handoff.
- The playback app must implement PiP and allow it for that content; the OS, device manufacturer, account tier and protected-content policy may restrict it.
- AURA cannot force an arbitrary third-party app into PiP, capture its protected surface, or guarantee playback after the user leaves that app.
- If PiP is unavailable, offer a safe return-to-player action and preserve the current task; do not show a fake floating window.

### B. AURA-owned playback surface
- For media that AURA itself is licensed and technically permitted to play, an in-app mini-player can dock as a small floating panel within the AURA interface.
- The mini-player must preserve playback position, support expand/restore/close, and obey audio focus and lifecycle.
- Protected DRM surfaces and external streaming apps are not embedded or mirrored inside AURA.

## 3. Performance and interaction requirements

- No permanent polling; event-driven media session updates.
- Artwork thumbnails are bounded and cached at display resolution.
- Pause artwork animation and visualizers when the widget is hidden.
- Use one shared overlay host; never create one overlay per module.
- Keep widget hit/focus targets TV-remote friendly.
- Restore focus to the control that opened the overlay.
- Test with supported media apps, unsupported apps, no session, stale session, seek unavailable, PiP unavailable, and process recreation.

## 4. Acceptance criteria

- Background audio widget appears only for a valid exposed session and disappears when it ends.
- Play/pause and track controls are enabled only when the session advertises them.
- No additional audio decoder or persistent polling task is created by AURA.
- External PiP is shown as available only after a real capability check/handoff.
- Internal mini-player works only for AURA-owned supported playback.
- No false promise that all streaming apps can be minimized.
- Memory, CPU, startup and navigation regressions remain within the performance budget.
