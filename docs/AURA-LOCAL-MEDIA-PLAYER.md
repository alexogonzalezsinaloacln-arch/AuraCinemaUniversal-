# AURA Local Media Player — First UI Slice

Status: Android local-audio surface implemented in source; automated validation pending; physical TV validation not performed.

## Scope
- An AURA-owned activity opens the Android Storage Access Framework document picker for audio files.
- It accepts only the local URI schemes already allowed by AuraPlaybackSession: content, file and android.resource.
- The selected document's read permission is persisted when the provider supports persistable grants.
- Playback, pause, seek, duration and state are connected to the existing AuraPlaybackSession.
- Progress refresh runs every 500 ms only while the activity is resumed and the session is playing.
- Leaving the activity pauses playback; destroying it releases the player. This slice does not provide background playback.

## Explicit exclusions
- No network streams, playlists, video renderer, DRM, codecs guarantee, Dolby/Atmos/DTS/passthrough claims, external overlay or PiP.
- The activity does not request broad storage permissions.
- A provider that does not support persistable grants may provide only a temporary URI grant; reopening that item later is not guaranteed.

## Acceptance / validation
- Verify picker launch and URI grant handling in Robolectric/integration tests.
- Verify prepare, play, pause, seek, completion and error states through the session seam.
- Verify lifecycle pause/release and D-pad navigation.
- Install and test on Android TV hardware before claiming device support.
