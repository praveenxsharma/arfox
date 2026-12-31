# ARFOX for Android

**ARFOX** (`com.overengineer.arfox`) is an independent Android browser fork based on **Firefox for Android** (Fenix, Android Components, and **GeckoView**). It pairs Firefox's engine, **Firefox / Zen Sync**, **WebExtensions**, and **Enhanced Tracking Protection** with an **Ardia-inspired floating bottom dock**, **Material You / M3 Expressive** theming, and a physics-first **motion system**.

- **Website:** https://over-engineer-org.github.io/arfox-pages/
- **GitHub Organization:** https://github.com/over-engineer-org/arfox
- **Current Release:** `0.2.4` (`Build #8`, `arm64-v8a`, based on Firefox `164.0a1`)

> ARFOX is an independent project — not affiliated with, sponsored by, or endorsed by Mozilla or Ardia.

---

## Highlights

- **Ardia-inspired floating chrome:** 3-part bottom dock (`[tabs] [domain + •••] [+]`) on web pages, matching edge-to-edge `TabPreview` during horizontal tab swipes, compact scroll-to-pill morph, floating `CircleShape` Custom Tab bar (with BAL-safe Share & fallback), 3-part floating Find on Page, and a full-width half-height draggable `•••` menu with unified rounded geometry.
- **Material You & expressive theming:** Dynamic wallpaper-derived surfaces (`You`, default on Android 12+), Mystical Western **Brass** and 9 additional accent presets, `System` / `Light` / `Dark` / `Black` modes, `Standard` / `Soft` / `Rich` / `AMOLED` surface styles, and a live preview inside both the 5-step onboarding and **Settings → Customize**.
- **Handcrafted motion (`ArfoxMotion`):** Shared M3 Expressive springs, emphasized Bezier curves, GPU-only press-scale feedback, `HorizontalPager` parallax/scale/alpha transitions, rotating menu chevrons, and cached-frame 120 Hz scroll-pill updates.
- **Privacy & zero-telemetry defaults:** Telemetry, daily usage pings, studies/experiments, rollouts, sponsored Home shortcuts, Pocket recommendations, and automatic crash report submission are all **off by default** at both the Android and GeckoView layers. Signed release builds exclude LeakCanary and ship with `SENTRY_TOKEN = null` and `ADJUST_TOKEN = null`.
- **Full-page scrolling screenshot:** Built into the browser `•••` menu using GeckoView's `EngineView.captureFullPage()`, saving PNGs to `Pictures/Arfox` with a *Share* action.
- **Background audio playback:** Toggleable clean-room MPL-2.0 WebExtension (`arfox-background-play`) paired with Fenix's `MediaSessionService` so YouTube, YouTube Music, Vimeo, Twitch, Dailymotion, SoundCloud, and Spotify keep playing when backgrounded or locked.
- **Revamped Customization & Performance controls:** Only supported controls remain — Appearance, Address bar position, Gestures, Menu customization, Playback, and optional live Gecko toggles (CSS blur, animated images, reduced motion, WebGL, 30 fps cap, optional Fission disable) plus automatic pull-to-refresh disable on Shorts/Reels/TikTok.
- **5-step interactive onboarding:** Welcome → Make it yours → Bar & search (all search engines with real icons) → Sync & media → Ready.

---

## Documentation

| Page | Description |
| --- | --- |
| [Docs Hub](docs/index.md) | Full index of user and engineering docs |
| [What's New](docs/whats-new.md) | Changelog & SHA-256 / MD5 checksums for `0.1.0`–`0.2.4` |
| [Support & FAQ](docs/support.md) | Upgrading, Sync/Zen pairing, onboarding reset, screenshots, bug reports |
| [Privacy Notice](docs/privacy.md) | Exact telemetry-off defaults, local data, and built-in extension scope |
| [Know Your Rights](docs/your-rights.md) | MPL-2.0 freedoms, trademark & independence notices |
| [Features & Architecture](docs/features-and-architecture.md) | Source map for every ARFOX subsystem and build/signing notes |
| [Maintenance Guide](MAINTENANCE.md) | Pinned vs. stable upstream updates, provenance, and rollback |
| [Legal Release Gate](docs/legal-release-gate.md) | Pre-publication attribution and licensing checklist |

---

## Building

This repository contains the `mobile/android/` overlay applied on top of the exact pinned upstream Mozilla Firefox source (`1d566c853d13bc359b833886e31de753c657e107`). It is **not** a standalone Mozilla source tree.

### GitHub Actions (CI)
Use **Actions → Build Fenix** (see [`.github/workflows/build.yml`](.github/workflows/build.yml)):
- **pinned** mode rebuilds against the exact imported Firefox revision.
- **stable** mode attempts to rebase the overlay delta onto the resolved Firefox for Android stable tag and fails closed on conflicts or mismatches.

### Local signed release builds
Local `0.1.0`–`0.2.4` APKs are built against a synced Mozilla checkout using a persistent RSA-4096 v2 keystore kept outside Git (enabling in-place upgrades). On 8 GB RAM hosts, use a two-pass Gradle build (`compileReleaseKotlin`, stop the Kotlin daemon, then `assembleRelease`) with `-PdisableOptimization -Pksp.incremental=false -x lintVitalRelease`. For public releases, run with R8 minification, resource shrinking, and lint enabled on CI or higher-RAM hardware.

---

## Source map

| Path | Responsibility |
| --- | --- |
| `mobile/android/fenix/` | Fenix app: Home, browser chrome, `TabPreview`, tab tray, onboarding, settings, menu providers, background audio extension, and full-page screenshot. |
| `mobile/android/android-components/` | Reusable UI & motion (`ArfoxMotion`, `ArfoxThemePalette`), floating dock & Custom Tab pill (`compose/browser-toolbar`), unified menu sheet (`compose/menu`), and Find on Page layout. |
| `mobile/android/` | Android overlay applied to the pinned upstream Firefox source. |
| `docs/` | User-facing About pages, release notes, feature map, and acceptance docs. |
| `tools/ci/` | Source/toolchain pinning, CI checks, and APK provenance generation. |

---

## Licensing & Attribution

- ARFOX and inherited Mozilla source files are licensed under **[MPL-2.0](LICENSE)**.
- Supplemental Apache-2.0 and upstream attribution is recorded in **[NOTICE](NOTICE)** and [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt).
- Ardia and ClintGecko were referenced strictly for design and UX direction; no GPLv3 code is copied into ARFOX.
- Complete the **[Legal Release Gate](docs/legal-release-gate.md)** before wide public binary distribution or store listings.
