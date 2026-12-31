# What's New in Arfox

Release notes for **Arfox for Android** (`com.overengineer.arfox`), an independent browser fork based on Firefox for Android (Fenix, Android Components, and GeckoView).

- **Website:** https://over-engineer-org.github.io/arfox-pages/
- **Repository:** https://github.com/over-engineer-org/arfox
- **Upstream engine pin:** Mozilla Firefox `164.0a1` (`1d566c853d13bc359b833886e31de753c657e107`)

> All `0.1.0`–`0.2.4` signed release APKs share the same persistent release signing certificate (SHA-256 `899285e9eb2d1f08a8bee83feae408ca9457354c5199e22cfb70ee5411d7eb6a`), so newer builds install directly over older `0.1.x`/`0.2.x` builds without uninstalling.

---

## 0.2.4 (Build #8)

- **Custom Tab Share button fixed:** Passes Android 14–17 background activity start options (`MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS` on API 36+, `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` on API 34–35) when invoking calling apps' `PendingIntent` action buttons, and falls back to Arfox's built-in Share sheet if a `"share"` `PendingIntent` fails or is canceled.
- **Consistent tab-swipe transition:** Updated `TabPreview` to render edge-to-edge using the same floating 3-part bottom dock (`TabCounter`, `NewTab`, `Menu`) instead of flashing Fenix's legacy toolbar and bottom navigation bar during horizontal swipes. Cancelled overlapping animations on rapid back-and-forth swipes and waited one frame before dissolving the preview over `120ms`.
- **Shared `ArfoxMotion` physics system:** Added M3 Expressive springs, emphasized Bezier curves, and GPU-only press-scale feedback across:
  - Expandable 3-dot menu sections (replaced `LinearEasing` with size/effects springs and a rotating `0° ↔ 180°` chevron).
  - 3-dot menu bottom sheet entrance, flick-to-dismiss, and drag-alpha damping (replaced `OvershootInterpolator` with emphasized curves).
  - Circular `+` extension action buttons (tactile spring press-scale).
  - Scrolled URL pill morph (cached frame state to skip redundant idle-frame writes, asymmetric cubic-out curve).
  - Bottom dock loading wash and hairline progress bar (smooth spring progress and fade-out instead of abrupt popping).
  - Onboarding pager (`graphicsLayer` parallax/scale/alpha, `beyondViewportPageCount = 1`) and appearance picker (spring-pop swatches, animated check badges, press-scale pills).
- **Preview URL fix:** Replaced placeholder `arfox.browser` in the appearance preview dock with `over-engineer-org.github.io/arfox-pages`.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,689,628` bytes (`148M`) |
| SHA-256 | `871f95219136239a5941ab6bed9aa4221c637652cf90533bcf1d9ec0a97e789b` |
| MD5 | `50c28ebe39ce4594cec56cfb1a096883` |

---

## 0.2.3 (Build #7)

- **Detach crash fixed:** Deferred `ArfoxScrolledUrlPill` removal using `container.post` inside `onViewDetachedFromWindow` to prevent the `ViewGroup.dispatchDetachedFromWindow()` `NullPointerException` when leaving or replacing browser tabs.
- **Floating Custom Tab bar:** Replaced the edge-to-edge cuboidal bar, boxed inner field, and top hairline divider in `FullDisplayToolbar` with a single floating `CircleShape` capsule with an inset rounded `2dp` progress bar.
- **Unified menu expansion geometry:** Flattened expanded menu header bottom corners to `4dp`, rounded the final child item (e.g., *Discover more extensions*) to `20dp` with consistent `2dp` gaps, and replaced vertical dividers + flat `+` buttons with circular `36dp` tonal pill buttons.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,684,720` bytes (`148M`) |
| SHA-256 | `76af6d4aa4deae159e2c49e5786f71baa028baf7fe48801f6fff5468715a59dd` |
| MD5 | `08762ff1479a9f2ad23b3518279f6bc8` |

---

## 0.2.2 (Build #6)

- **3-dot menu press-and-drag fixed:** Added direct vertical `Modifier.draggable` handling across the full-width top handle and sticky header/footer bars, excluded those zones from `detectLongPress` so holding either end no longer hijacks drags into the customize popup, and lowered `HIDING_FRICTION` from `0.9f` to `0.25f`.
- **Customize appearance picker restored:** Migrated `ArfoxAppearancePreference` to extend Fenix's `ComposePreference` (`FrameLayout` host + `DisposeOnViewTreeLifecycleDestroyed`) so it measures and stays alive reliably inside `PreferenceFragmentCompat`'s `RecyclerView`.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,698,484` bytes (`148M`) |
| SHA-256 | `851b2b82f0b9187a321600c0f019b3840948a5022aa1896c1d60911bfdfff636` |
| MD5 | `537c21c5a445fe88ea54448f1bf878af` |

---

## 0.2.1 (Build #5)

- **Full Material You surfaces:** `Dynamic` (Material You) now applies the entire `dynamicLightColorScheme` / `dynamicDarkColorScheme` (including `surface`, `background`, and all `surfaceContainer*` tonal roles), is placed first as **You**, and is the default palette on Android 12+. Added subtle tonal container tinting for **Brass** (preserving pure black on OLED).
- **Material 3 Expressive onboarding & picker:** Rebuilt both screens with borderless tonal containers, grouped `24dp` / `4dp` list geometry, tonal icon wells, a 4-quadrant Material You swatch, segmented pill tracks, a 5-bar step indicator, and sans-serif display/body hierarchy with optical tracking.
- **Full search engine list with icons:** Switched onboarding Step 3 from `availableSearchEngines.take(5)` (hidden/un-added shortcuts only) to `searchEngines.filter { it.type != SearchEngine.Type.APPLICATION }`, rendering every engine's real bitmap icon inside a `34dp` rounded white plate with M3 radio buttons.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,693,732` bytes (`148M`) |
| SHA-256 | `e21a3feb704bf4825e3dc78f07056a6df53c5e5a335574c3218532590a62863e` |
| MD5 | `9bb676bc5da147fb388f32b3b35bf18f` |

---

## 0.2.0 (Build #4)

- **All telemetry disabled by default:** `isTelemetryEnabled`, `isDailyUsagePingEnabled`, `isExperimentationEnabled`, and `isRolloutsEnabled` default to `false`; `crashReportChoice` defaults to `Never`. Fixed inverted `toolkit.telemetry.coverage.opt-out` / `toolkit.coverage.opt-out` Gecko prefs (now `true`) and added missing Gecko telemetry-off prefs in `ArfoxPerformancePrefs`. Sentry and Adjust tokens remain `null` in local builds.
- **Expressive theming & revamped Customization:** Added 11 accent presets (including Material You), 4 theme modes (`System`/`Light`/`Dark`/`Black`), surface tint intensity (`Standard`/`Soft`/`Rich`/`AMOLED`), and a live mini-dock preview. Removed unsupported stock Fenix toolbar/shortcut/icon pickers from **Settings → Customize**.
- **Performance tweaks:** Added optional Gecko toggles (`Reduce CSS blur`, `Stop animated images`, `Reduce animations`, `Disable WebGL`, `Cap frame rate at 30 fps`, and optional `Lower RAM mode` disabling Fission with restart notice; Fission stays ON by default), plus pull-to-refresh disabled automatically on Shorts/Reels/TikTok feeds.
- **Background audio playback:** Bundled clean-room MPL-2.0 built-in WebExtension (`arfox-background-play`) using `Document.prototype` / `document.wrappedJSObject` visibility descriptors alongside Fenix's existing `MediaSessionService`, with a toggle in Customize and Onboarding.
- **Full-page scrolling screenshot:** Added *Full-page screenshot* to the browser `•••` menu using GeckoView's `EngineView.captureFullPage()`, saving PNGs to `Pictures/Arfox` with a *Share* Snackbar and safe `MediaStore` cleanup.
- **5-step interactive onboarding:** Welcome → Make it yours → Bar & search → Sync & media → Ready.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,677,844` bytes (`148M`) |
| SHA-256 | `ef7c85e52a95e62e5639b1539d384243006886f1cc4594194df55c0e49b2ac3b` |
| MD5 | `8b5ee2bb4f8e35c58897236f1b6511cd` |

---

## 0.1.1 (Build #3)

- Fixed scrolled URL pill `extractWebDomain()` parsing for plain `String` URLs, reveal timing, and bottom margin.
- Added a `10dp` floating gap between search suggestions and the search capsule.
- Renamed *"Firefox Suggest"* header label to *"Suggestions"*.
- Improved About Arfox spacing, typography (serif title + monospace build block), formatted build timestamp, and brand accent tinting.
- Redesigned Find on Page into a 3-part floating layout (`[←]`, `[Find on Page  1/5]`, `[^ v]`).

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,606,136` bytes (`148M`) |
| SHA-256 | `a3c106f069282ad5a427869073c253b98c3793973b112dda02eb2f1cc3f55be8` |
| MD5 | `2f3385295888499aac4c20612f032fc1` |

---

## 0.1.0 (Build #2)

- First true signed `release` APK (`com.overengineer.arfox`), removing LeakCanary, `Uninstall, why?`, and `debug build` markers.
- Switched to own ARFOX versioning with *Based on Firefox* attribution in About and redirected About links to `over-engineer-org` docs.
- Applied Mystical Western launcher icon, adaptive/monochrome icons, and empty-state illustrations.
- Split bottom dock into 3 parts on web pages with a minimal warm pill loading wash and `2dp` hairline.
- Switched Tab Search to in-place bottom search, Settings search bar to bottom, 3-dot menu to full-width half-height scrollable sheet, and New Tab action to open the keyboard immediately.
- Disabled sponsored Home shortcuts, Pocket recommendations, and sponsored suggestions by default; hid app icon picker and rating prompt.

| Field | Value |
| --- | --- |
| ABI | `arm64-v8a` |
| Size | `155,601,454` bytes (`148M`) |
| SHA-256 | `dbb91d12f4cc7953674a197a3e7366738baad938842198d80235a3f37675c1c1` |
| MD5 | `ccee0593c516ab40cf8a869463d18bca` |

---

## Build notes

- Local test APKs `0.1.0`–`0.2.4` were compiled with `-PdisableOptimization -x lintVitalRelease` to fit an 8 GB RAM build host. Public releases built on CI or higher-RAM runners should enable R8 minification, resource shrinking, and lint verification.
- JVM unit tests were not re-run for the `0.1.0`–`0.2.4` local iteration sequence.
