# Support & Troubleshooting

Arfox is an independent browser project built on Firefox for Android (Fenix, Android Components, and GeckoView). It is **not** an official Mozilla or Ardia product, so please do not contact Mozilla or Ardia support for Arfox-specific issues.

- **Project site:** https://over-engineer-org.github.io/arfox-pages/
- **Source & issues:** https://github.com/over-engineer-org/arfox/issues
- **Release notes:** [What's New in Arfox](whats-new.md)

## Frequently Asked Questions

### Updating over an older build
Signed `0.1.0`–`0.2.4` APKs share the same persistent release signing key, so installing a newer `0.2.x` APK updates in place without clearing your tabs, logins, or bookmarks. If Android blocks an update from an old `debug` build (`org.mozilla.fenix.debug` or early unsigned/debug `com.overengineer.arfox`), back up your data or sign in to Sync before switching packages.

### Seeing the new 5-step onboarding
Onboarding only runs on first setup. If you already completed onboarding on an earlier build and want to walk through the Material You 5-step flow again, clear app storage in Android Settings (note: this resets local browsing data unless synced).

### Switching between Material You and Brass / preset colors
Open **Settings → Customize → Appearance**:
- **You** follows your Android 12+ wallpaper colors dynamically (including surfaces and container tones).
- **Brass** restores Arfox's Mystical Western terracotta/amber accents.
- Pick from 11 presets plus **Theme** (`System` / `Light` / `Dark` / `Black`) and **Surface style** (`Standard` / `Soft` / `Rich` / `AMOLED`).

### Connecting Firefox or Zen Sync
Arfox keeps Firefox's native Mozilla Account / Sync stack:
1. Open **Settings → Sign in to sync** (or **Sync & media** during onboarding).
2. Sign in with your Mozilla Account or choose **Scan QR** and pair from **Zen Browser** or **Firefox** on desktop.

### Full-page scrolling screenshots
Open any webpage, tap **`•••`** in the bottom dock, and choose **Full-page screenshot**. Arfox captures the page with GeckoView's built-in full-page API and saves a PNG to `Pictures/Arfox`, showing a **Share** Snackbar when finished.

### Background audio playback
Toggle **Settings → Customize → Playback → Background audio playback** (enabled by default). Arfox pairs Fenix's existing `MediaSessionService` notification/audio-focus service with a lightweight built-in Page Visibility extension (`arfox-background-play`) covering YouTube, YouTube Music, Vimeo, Twitch, Dailymotion, SoundCloud, and Spotify.

### Performance & low-RAM devices
Under **Settings → Customize → Performance**, all optional tweaks start off except telemetry opt-outs:
- **Reduce CSS blur**, **Stop animated images**, **Reduce animations**, **Disable WebGL**, and **Cap frame rate at 30 fps** apply live GeckoView user preferences.
- **Lower RAM mode** disables site isolation (Fission) after an app restart. Only enable it if you need lower memory usage and understand the reduced cross-site process isolation.
- Pull-to-refresh is automatically disabled on YouTube Shorts, Instagram/Facebook Reels, and TikTok feeds so vertical swipes are not interrupted.

### Telemetry on upgraded installs
Fresh installs default all telemetry, usage pings, experiments, rollouts, and crash uploads to **off**. If you upgraded directly from `0.1.0` or `0.1.1` without clearing data, double-check **Settings → Data collection** because `pref_key_daily_usage_ping` used `persistDefaultIfNotExists = true` in those earlier builds.

## Reporting a Bug

When filing an issue at https://github.com/over-engineer-org/arfox/issues, please include:

1. **Arfox version and build number** (from **Settings → About Arfox**, e.g. `0.2.4 (Build #8)`).
2. **Android version & device model / ROM** (e.g. Android 17).
3. **Steps to reproduce** and whether it happens in normal tabs, private tabs, or links opened from another app (Custom Tabs).
4. **Screenshots, screen recording, or crash stack trace** (you can also view recent crashes locally in **Settings → About Arfox → Crashes**). Avoid pasting private URLs, cookies, or passwords.
