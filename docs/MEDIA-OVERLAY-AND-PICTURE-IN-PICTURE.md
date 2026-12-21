# AURA Media Overlay — Background Audio and Minimized Video

Status: First Android implementation slice committed; full visual integration and device validation remain in progress.

## 1. Persistent Now Playing widget

The global AURA shell displays a compact Now Playing surface while the user browses AURA screens.

Implemented foundation:
- `AuraMediaNotificationListener` observes active Android media sessions through `MediaSessionManager`.
- `MediaSessionHub` publishes event-driven snapshots and capability-gated transport commands.
- `NowPlayingWidget` renders title, artist/album, playback state, duration/position when exposed, and supported previous/play-pause/next controls.
- `MainActivity` attaches the widget to the HOME shell and subscribes only between `onStart` and `onStop`.
- The originating application remains responsible for playback. AURA does not create a second decoder or audio stream.

User permission and privacy:
- Cross-app media-session discovery requires the user to explicitly enable AURA under Android Notification Access settings.
- The service uses this privileged binding only to obtain media sessions; it does not inspect or display notification message contents.
- Metadata and transport actions vary by player. Unsupported controls remain hidden or disabled.
- If permission is not granted, or no valid session is exposed, the widget remains hidden.

## 2. Minimized video / Picture-in-Picture

Two paths must never be conflated.

### A. External player PiP
- AURA cannot force an arbitrary third-party application into PiP.
- The external player must implement Android PiP and explicitly enter PiP itself; content, DRM, account tier, OS and vendor policy may restrict it.
- AURA must never capture, mirror or re-host a protected third-party video surface.
- If the external player does not expose PiP, AURA must offer a return-to-player path rather than a fake mini-window.

### B. AURA-owned playback surface
- `AuraPictureInPicture` provides a system capability check and PiP entry/update helper for video activities owned by AURA on Android 8.0/API 26 or newer.
- AURA-owned playback still needs a real player surface, lifecycle handling, media controls, aspect-ratio updates and device testing before the feature is considered complete.
- A separate in-app docked mini-player may be used while navigating AURA screens; it must preserve playback position and obey audio focus.
- DRM playback is supported only through an authorized player and supported DRM surface; protected content is never copied into an overlay.

## 3. Performance and interaction requirements

- No permanent polling; use session callbacks.
- Subscribe to media metadata only while the AURA shell is visible.
- Bound artwork thumbnails to display size; defer artwork loading until the UI design is integrated.
- Pause artwork animation and visualizers when hidden.
- Use one shared overlay host, never one overlay per module.
- Keep focus targets TV-remote friendly and restore focus after overlays close.
- Do not request the system draw-over-other-apps permission for the in-shell widget.
- Background playback belongs to the originating app/service.

## 4. Acceptance criteria

- Widget appears only for a valid exposed media session and hides when sessions disappear.
- Transport controls are available only when the active session advertises the corresponding action.
- No duplicate audio decoder or permanent polling task is created by AURA.
- PiP capability is checked on the actual device before presenting an enabled action.
- External PiP is never claimed unless the external player supports and performs the handoff.
- AURA-owned PiP is not production-ready until an AURA-owned player surface is integrated and tested.
- Validate on Android TV/Google TV hardware, including unsupported players, no session, stale session, seek unavailable, PiP unavailable, process recreation, and D-pad navigation.
