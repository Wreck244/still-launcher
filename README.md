# Still Launcher

Minimal, calm, **100% offline** Android home screen launcher — built with pure Android SDK (`android.*`), zero third-party dependencies, zero `INTERNET` permission, and zero tracking.

## Two Releases — Pick the One You Want

| Edition | Tag | Permissions | Size | Best For |
|---|---|---|---|---|
| **Still Lite** (Crash Fix) | [`v1.0.1`](https://github.com/Wreck244/still-launcher/releases/tag/v1.0.1) | **0 permissions** | ~32 KB | Ultra-minimal text-only launcher with Android 13/14 crash fixes |
| **Still Full** | [`v2.0.0`](https://github.com/Wreck244/still-launcher/releases/tag/v2.0.0) | Optional `PACKAGE_USAGE_STATS` + optional lock-only `LockService` (**no `INTERNET`**) | ~50 KB | Fonts, icons, wallpaper scrim, double-tap lock, screen time, freeze manager & quick tools |

> Tested for Android 8.0–15 (API 26–35) including **Lava Blaze 2 5G** (Android 13/14).

## What's Fixed in `v1.0.1` Lite & `v2.0.0` Full
- Moved `applyToWindow()` system bar styling **after** `setContentView()` and guarded `WindowInsetsController` against pre-decor crashes on OEM Android 12–14 builds.
- Wrapped dynamic `BroadcastReceiver` registration (`ACTION_BATTERY_CHANGED`, `ACTION_PACKAGE_*`) with safe `RECEIVER_NOT_EXPORTED` / `RECEIVER_EXPORTED` fallback.
- Guarded `PackageManager.queryIntentActivities()` and `loadLabel()` against malformed system apps.
- Safer R8 keep rules preserving Activity constructors and line numbers.
- Added local-only **`CrashGuard`** that records any unexpected error privately (never sent online) and shows a copyable diagnostic dialog on next launch.

## `v2.0.0` Full Features (100% Offline)
- **6 Built-in Fonts** — Clean Sans, Light Thin, Bold Medium, Condensed, Classic Serif, Minimal Mono (zero downloads).
- **App Icons Mode** — Toggle between **Text-only**, **Color Icons**, and **Minimal Monochrome Icons** (bounded 4 MB LRU cache loaded lazily off the UI thread).
- **Wallpaper Mode & Dim Scrim** — Show your real system wallpaper behind Home with 20%–80% readability tint, plus 1-tap **Set Wallpaper** picker and **5 themes** (OLED Black, Soft Slate, Warm Paper, Midnight Navy, Forest Dark).
- **Double-Tap to Lock** — Optional zero-content Accessibility service (`LockService`, `canRetrieveWindowContent="false"`, zero events) that only calls `lockScreen()`.
- **Screen Time & App Usage** — Offline **Today** & **Last 7 Days** usage bars powered by Android's local `UsageStatsManager`, plus optional daily badge under the clock.
- **Freeze & Battery Manager** — Tracks your bookmarked background-restricted apps (`❄`), with 1-tap jumps to **Force stop / Battery → Restricted** and Android **Battery Saver** settings.
- **Daily Focus Note & 3 Clock Styles** — Classic, Stacked two-line, and Compact clocks; battery pill with bar; optional focus reminder on Home.
- **Quick Tools Sheet** — Zero-permission **Flashlight toggle**, Lock screen, Screen Time, Freeze Manager, Set Wallpaper, Wi-Fi / Bluetooth / Display / Battery Saver shortcuts.
- **Custom App Rename, Swipe Apps & Recents** — Rename any app locally, choose custom left/right swipe apps, and view recent apps chips at the top of the drawer.
- **Offline Backup / Restore** — Export/import all settings as JSON via clipboard (no storage permission or cloud).

## Privacy & Security Guarantees
- **NO `INTERNET` permission** — physically blocked from network access by Android OS.
- **NO analytics, ads, trackers, or third-party SDKs**.
- **NO location, contacts, SMS, camera, microphone, or storage permissions**.
- **NO cloud backup** (`allowBackup="false"`, `fullBackupContent="false"`).
- **CI-audited APKs** — GitHub Actions runs `lintRelease`, `apksigner verify`, and `aapt2 dump permissions` on every release.

## Install on Android
1. Download the APK from [Releases](https://github.com/Wreck244/still-launcher/releases).
2. Tap to install (allow **Install unknown apps** if prompted).
3. Open **Still** → tap **`⋯`** → **Set as default launcher**.

### Optional `v2.0.0` Setup
- **Double-Tap to Lock:** Settings → *Double-tap to lock* → enable **Still Double-Tap Lock** in Accessibility.
- **Screen Time:** Settings → *Screen time & app usage* → allow **Usage access** for Still.
- **Freeze Background Apps:** Settings → *Freeze & battery manager* → pick any heavy app → tap **Force stop** / **Battery → Restricted**.

## Build & Test Locally

```bash
./scripts/build-local.sh
```

Pure Java 17 + Android SDK (`android-35`, `build-tools 35.0.0`) — no downloads required.

## License

[MIT](LICENSE)
