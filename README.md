# AURA CINEMA UNIVERSAL

**A universal, modular entertainment experience for televisions and streaming devices.**

AURA CINEMA is a multi-brand, multi-platform product initiative. It is not limited to Xiaomi, Android TV, or Google TV. The project aims to provide a premium, configurable cinema interface while respecting the capabilities, security model, performance limits, and media pipeline of each supported device.

> **Project status:** Early Android TV reference-client prototype. The AURA CORE software baseline is implemented. Revision `e83fc7fad3ffe7839dcd35d3ada6f5a721cf322b` passed unit tests, Android Lint, and debug APK packaging in GitHub Actions. Its debug APK is a development artifact, not a production release. Phone-based smoke testing and Android TV reference-device validation remain pending; this is not a production launcher.

## Product principles

- **Universal by design:** shared product concepts with platform-specific clients and adapters.
- **Device-aware:** capabilities are detected and used only when the operating system and hardware expose them.
- **Cinema Gold identity:** deep black, champagne gold, and graphite; themes and wallpapers remain customizable.
- **Performance first:** responsive remote navigation, bounded memory use, graceful degradation, and low background activity.
- **Media integrity:** preserve native audio/video paths and avoid unsupported claims about codecs, HDR, Dolby, DTS, HDMI ARC, or passthrough.
- **Security first:** least privilege, secure updates, dependency review, no embedded secrets, and explicit permission boundaries.
- **User-respecting:** no forced disabling of Google TV/Xiaomi components, no unauthorized firmware changes, and no bundled modified APKs.
- **Community-led evolution:** transparent proposals, discussion, voting, moderation, and roadmap decisions through AURA COMMUNITY.

## Product areas

1. **AURA HOME** — launcher shell, app discovery, favorites, search, remote-first navigation.
2. **AURA CINEMA** — cinematic discovery and presentation; catalog and metadata integrations are subject to provider rights and availability.
3. **AURA AUDIO ENGINE** — lightweight audio control and device-aware processing, subject to platform APIs and audio-route capabilities.
4. **AURA AMBIENT** — themes, wallpapers, ambient scenes, and screensaver experiences.
5. **AURA CONNECT** — integrations with supported assistants, smart lighting, and home devices, with explicit user authorization.
6. **AURA COMMUNITY** — feature proposals, feedback, voting, moderation, and transparent status.
7. **AURA SERVICES** — optional shared backend services, update metadata, and integrations; Cloudflare is an infrastructure option, not a platform dependency.

## Architecture

The intended architecture separates:
- shared domain models, product rules, and presentation contracts;
- platform clients and operating-system adapters;
- hardware capability detection and media-route adapters;
- optional backend services and provider integrations.

See [Architecture](docs/ARCHITECTURE.md), [Platform strategy](docs/PLATFORM-STRATEGY.md), [Security](docs/SECURITY.md), [Android app discovery](docs/ANDROID-APP-DISCOVERY.md), [device capability model](docs/DEVICE-CAPABILITY-MODEL.md), and [Roadmap](docs/ROADMAP.md).

## Initial implementation strategy

The first reference client is Android TV / Google TV, including validation on the Xiaomi TV Box S (3rd Gen). This is a validation target, not a restriction on the product. Additional TV operating systems and CPU architectures require their own feasibility assessment, SDK review, and adapter implementation.

## Engineering status

| Area | Status |
|---|---|
| Product and architecture baseline | Documented |
| AURA CORE software foundation | Implemented; automated tests, lint and debug APK packaging passed |
| Android TV / Google TV client | AURA HOME catalog sections and filters implemented in source; automated CI and physical-device validation pending |
| Universal platform adapters | Planned |
| AURA AUDIO ENGINE | Requirements documented; not implemented |
| Cloud/backend services | Not implemented |
| Automated tests and CI | Passing for the latest verified AURA CORE revision |
| Release signing and update pipeline | Not configured |
| Production readiness | Not established |

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) before proposing changes. Security issues must be reported privately; see [Security](docs/SECURITY.md).

## License

No open-source license has been selected yet. Until a license is added, all rights remain with the copyright holder; do not assume permission to reuse, redistribute, or commercially exploit this repository.
