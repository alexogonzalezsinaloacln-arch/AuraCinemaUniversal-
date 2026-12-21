# AURA CINEMA — Performance and Quality Gates

Status: Proposed measurable engineering budgets. Baselines must be measured on named hardware before release claims.

## Performance principles
- No permanent polling loops.
- Lazy-load optional modules and large resources.
- Prefer platform APIs and small dependencies; exclude unused native libraries.
- Bound caches with LRU/size limits; never cache unbounded artwork or logs.
- Run I/O and image decoding off the main thread.
- Use lifecycle-aware observers; cancel work when screens/modules stop.
- HOME, installed-app listing, favorites and launch work offline.
- No network on every keypress; debounce, cancel stale work.

## Initial engineering budgets
Targets, not measured results:
- Cold start to interactive HOME: <= 2.5 s on reference device; report median and p95.
- D-pad local navigation: <= 100 ms p95.
- Idle CPU: < 1% average during a 5-minute stationary HOME test, excluding OS activity.
- Background wakeups: zero periodic wakeups unless a scheduled user feature is active.
- Memory: record PSS at startup, steady HOME, catalog and module transitions; initial target <= 100 MB steady-state PSS on reference hardware, revise only with evidence.
- Main-thread frame budget: no sustained frames > 16.7 ms at 60 Hz; report jank.
- Artwork cache: bounded disk quota and memory LRU; decode to rendered dimensions.
- Network: bounded timeout/retry, exponential backoff with jitter, cancellation on navigation away.

## Test layers
1. Unit: domain rules, module lifecycle, preferences, catalog trust states, capability negotiation.
2. Contract: every platform adapter and provider boundary.
3. UI: D-pad focus, Back, focus restoration, accessibility, empty/error/loading.
4. Integration: discovery/launch, native settings handoff, media session and permissions.
5. Security: dependency/secret scans, exported components, storage, TLS, update signatures.
6. Performance: cold/warm startup, navigation, PSS, CPU, jank, offline and process recreation.
7. Device: named device, firmware, OS, CPU ABI, memory class, route, test date and evidence.

## Release gates
No release candidate until critical/high defects are closed or mitigated; clean reproducible build succeeds; tests/static analysis pass; no secrets or unreviewed dependencies ship; data/permissions are documented; supported-device matrix is published; native Dolby/HDR/media paths are not regressed; update recovery is tested.

## Evidence labels
DESIGNED, IMPLEMENTED, AUTOMATED-TESTED, DEVICE-TESTED, RELEASE-VERIFIED. Never promote a feature without evidence.
