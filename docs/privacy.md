# Privacy Notice

**Last updated:** 2026-12-31
**Applies to:** Arfox for Android (`com.overengineer.arfox`), `0.2.0`–`0.2.4`

Arfox is an independent open-source browser based on Firefox for Android (Fenix + Android Components + GeckoView). Its privacy design is simple: **optional telemetry, experiments, rollouts, sponsored content, and automatic crash reporting are turned off by default.**

## What Arfox turns off by default

### App-level defaults (`Settings.kt` & XML preferences)
- **Technical and interaction data (`isTelemetryEnabled`):** `false`
- **Daily usage ping (`isDailyUsagePingEnabled`):** `false` (inherits from `isTelemetryEnabled`)
- **Studies / experiments (`isExperimentationEnabled`):** `false` (inherits from `isTelemetryEnabled`)
- **Remote improvements / rollouts (`isRolloutsEnabled`):** `false` (and XML `defaultValue="false"`)
- **Marketing telemetry (`isMarketingTelemetryEnabled`):** `false`
- **Crash report submission (`crashReportChoice`):** `Never`
- **Sponsored Home shortcuts & Pocket recommendations:** `false`
- **Debug leak tooling:** LeakCanary is completely absent from signed release builds.
- **Third-party crash / attribution SDK tokens:** `SENTRY_TOKEN` and `ADJUST_TOKEN` are `null` in local builds.

> Note for upgraders from `0.1.0` / `0.1.1`: because `pref_key_daily_usage_ping` persisted its default on first read in earlier builds, verify **Settings → Data collection** if you upgraded in place without clearing app storage.

### GeckoView-level defaults (`ArfoxPerformancePrefs.kt`)
On runtime startup, Arfox sets user prefs disabling Mozilla health report upload, data submission, usage upload, unified/archive/new-profile/shutdown/update/BHR/first-shutdown telemetry pings, activity-stream & ping-centre telemetry, SERP event telemetry categorization, unsubmitted crash checks, Shield/Normandy studies, Nimbus rollout loading, and menu event telemetry, and sets `toolkit.telemetry.coverage.opt-out` and `toolkit.coverage.opt-out` to `true`.

## Data stored locally on your device

All normal browsing state stays on your device unless you enable Sync or share something manually:
- Open tabs, history, bookmarks, downloads, and site permissions
- Saved logins/passwords and autofill data
- Your chosen appearance palette, toolbar layout, and performance toggles
- Full-page screenshots you explicitly capture (saved to `Pictures/Arfox` via Android `MediaStore`)

You can clear browsing data anytime from **Settings → Delete browsing data**, remove individual screenshots in your gallery app, or wipe everything by clearing Arfox app storage.

## Built-in background audio extension

Arfox ships one small clean-room built-in WebExtension (`arfox-background-play`) to stop media sites from pausing playback when backgrounded or locked:
- Runs locally at `document_start` on YouTube, YouTube Music, YouTube No-Cookie, Vimeo, Twitch, Dailymotion, SoundCloud, and Spotify.
- Only overrides Page Visibility descriptors (`hidden`, `visibilityState`, `webkitHidden`, `webkitVisibilityState`) and stops `visibilitychange` propagation in the page context.
- Makes **zero** external network requests, stores **no** browsing data, and can be disabled anytime in **Settings → Customize → Playback**.

## Optional upstream Firefox services

Because Arfox uses Firefox's Android components and GeckoView engine, some features contact external services **when you use or enable them**:
- **Search engine & search suggestions:** Queries go to the search engine you select (e.g., Google, DuckDuckGo, Bing, Wikipedia).
- **Firefox / Zen Sync (Mozilla Accounts):** Optional. Only connects if you sign in or scan a pairing QR code. Sync data is handled by Mozilla under Mozilla's account terms and end-to-end encryption model.
- **Extensions (AMO):** Optional. Installing or updating add-ons contacts Mozilla's add-on directory.
- **Websites you visit:** Subject to each site's own privacy practices, protected by Firefox's Enhanced Tracking Protection.
- **DNS-over-HTTPS / Safe Browsing:** Follow upstream Firefox for Android settings you configure.
- **In-app About links:** Open documentation pages hosted on GitHub (`over-engineer-org/arfox`).

## Independent project notice

Arfox does not operate its own analytics backend, ad network, or telemetry collection server. For source-level verification, inspect the repository at https://github.com/over-engineer-org/arfox.
