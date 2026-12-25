# Still Launcher

A minimal, calm, **100% offline** Android home screen launcher built with zero third-party dependencies, zero permissions, and zero tracking.

## Privacy & Security Guarantees

You don't have to take our word for it — both the source code and the automated GitHub Actions build enforce these guarantees:

- **Zero `<uses-permission>` entries** — no `INTERNET`, no `ACCESS_NETWORK_STATE`, no location, no contacts, no storage, no `QUERY_ALL_PACKAGES`.
- **Physically unable to phone home** — without `INTERNET`, Android blocks all network traffic at the OS level.
- **Zero third-party libraries** — pure Android SDK (`android.*`) in Java 17; no analytics, ads, crash reporters, or binary blobs.
- **No cloud backup** — `android:allowBackup="false"`, `android:fullBackupContent="false"`.
- **No background services** — battery & package listeners run only while the launcher is visible.
- **CI-audited APKs** — GitHub Actions runs `aapt2 dump permissions` and fails the build if any permission ever appears.

On Android 11–15, `<queries>` is declared strictly for launchable apps (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) and standard system actions (Dialer, Camera, Clock, Calendar).

## Features

- **Calm Home Screen**: Locale-aware clock (`TextClock`, tap → Clock), date (tap → Calendar), optional battery percentage, and up to **8 pinned favorite apps** positioned in the thumb zone.
- **Fast A–Z App Drawer**:
  - Instant accent-insensitive search (prefix matches ranked first)
  - Optional **auto-launch** when typing narrows down to a single match
  - Right-side **A–Z quick-jump** touch strip
  - Ergonomic bottom search bar that floats cleanly above the keyboard
- **Gestures**:
  - **Swipe Up** → App drawer
  - **Swipe Down** → Notification shade *(falls back to drawer search if blocked by OEM)*
  - **Swipe Left** → Camera *(toggleable)*
  - **Swipe Right** → Phone / Dialer *(toggleable)*
  - **Long-press** anywhere on Home (or tap `⋯`) → Settings
  - **Long-press** any app → Pin/Unpin, Reorder, Hide/Unhide, or System App Info
- **3 High-Contrast Themes**: OLED Black (`#000000`), Soft Slate, and Warm Paper Light — with automatic system bar icon contrast and Android 13+ monochrome themed icon support.
- **Edge-to-Edge**: Proper `WindowInsets` handling for notches, gesture bars, and keyboard across Android 8.0–15 (API 26–35).
- **Tiny Footprint**: ~45 KB signed APK, near-zero RAM (text-only UI, no cached app icon bitmaps), instant cold start.

## Download & Install (Mobile)

1. Open the **Releases** page (or **Actions → Build APK → `still-launcher-apk`** artifact).
2. Download `still-launcher-v1.0.0.apk` to your Android phone (Android 8.0 or newer).
3. Tap the downloaded APK and allow **Install unknown apps** for your browser/file manager if prompted.
4. Open **Still** → tap **`⋯` (Settings)** → **Set as default launcher**.

*(Optional: verify integrity with `sha256sum -c still-launcher-v1.0.0.apk.sha256`.)*

## Building Yourself

### Option 1: Offline SDK build (zero downloads needed)

Requires only JDK 17+ and Android SDK platform `android-35` + `build-tools 35.0.0`:

```bash
./scripts/build-local.sh
```

Output: `build/local-apk/still-launcher-v1.0.0.apk` (signed, zipaligned, and permission-audited).

### Option 2: Gradle (R8 minified + resource-shrunk)

```bash
gradle assembleRelease
```

## Release Signing with GitHub Secrets (Recommended for Seamless Updates)

By default, GitHub Actions signs the optimized release APK with a debug keystore so anyone can install it immediately. To sign future updates with your own permanent key:

1. Generate a keystore locally (keep it private, **never** commit it):
   ```bash
   keytool -genkeypair -v -keystore release.jks -alias still \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Base64-encode it:
   ```bash
   base64 -w 0 release.jks
   ```
3. Add these GitHub repository **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS`
   - `KEY_PASSWORD`
4. Push a tag (e.g. `git tag v1.0.1 && git push origin v1.0.1`) to build and publish a signed GitHub Release automatically.

## License

[MIT](LICENSE)
