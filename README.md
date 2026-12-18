# Qtide

Qtide is a standalone Android app that serves your Deezer / Qobuz / Tidal accounts to **Mochy**
and **BitChord** through a **local server running on your own phone** (`127.0.0.1:8765`).
No code changes are made to Mochy; all accounts and sign-ins live inside Qtide. The server
listens only on the device's loopback interface and is not exposed to the internet.

> Websites and apps stream audio from their own infrastructure. Qtide is not a content source;
> it only bridges the streams of the services you are signed in to with your own accounts to
> Mochy/BitChord running on your device. Complying with the terms of service of your accounts
> and the services is the user's responsibility.

## Requirements

- Android 8.0 (API 26) or newer phone
- If you use Mochy: **Settings → Security & privacy → Allow HTTP** must be on
- If you use BitChord: the BitChord Android app (Settings → Sources → Add an addon)
- An active Deezer, Qobuz or Tidal account (each service is optional)

## Installation

1. Copy `app-release.apk` to your phone (USB, drive, e-mail, etc.).
2. Files → tap the APK → "Allow from unknown sources" → Install.
3. Open the app and follow the 6-step onboarding wizard: Welcome → target apps (installed
   **Mochy** / **BitChord** preselected) → services (Deezer, Qobuz, Tidal) → sign-in queue →
   permissions (notifications + battery) → summary and **Start server and finish**. You can
   skip steps with **Skip for now**; you can reopen onboarding later via **Settings → Show
   onboarding again** (accounts are not deleted).
4. On the Home screen you should see **Running · 127.0.0.1:8765**.
5. Sign in to your accounts from the service rows on **Home** or from Settings → services.
6. If Mochy has old Qtide zip modules, remove them; use **Settings → Modules → Add a module**
   to add the **Mochy link** you copied from the **Connections** tab.
7. In BitChord, use **Settings → Sources → Add an addon** to add the **BitChord link** (or
   share code) you copied from the **Connections** tab.

Detailed steps: [docs/KURULUM.md](docs/KURULUM.md)

## Link scheme

On the Home screen three things can be copied for each service:

| Type | Format | Use |
| --- | --- | --- |
| Mochy link | `http://127.0.0.1:8765/<K>/<service>` | Mochy → Add a module (`deezer`, `qobuz`, `tidal`) |
| BitChord link | `http://127.0.0.1:8765/<K>/bc/<service>` | BitChord → Add an addon |
| Share code | `bitchord-addon://...` / base64url blob | Can be pasted into BitChord instead of the link |

- `<K>` is the persistent `pathKey` generated on first launch (32 characters). Requests with
  an unknown `<K>` return 404, so other apps cannot guess the search/stream endpoints.
- The module names are **Qtide Deezer**, **Qtide Qobuz**, **Qtide Tidal**.
- The `/health` endpoint does not require `<K>`; it only reports that the server is running.

## What can you do?

- **Search + play**: search for tracks in Mochy and BitChord, pick the quality chip/option,
  play; seeking (HTTP Range) is supported.
- **Download (BitChord)**: track menu → Download; the file lands in BitChord's download
  folder. Deezer downloads are fetched in 8 MB chunks and decrypted on the fly if needed.
- **Quality**: the request is determined by the app; the server drops to the highest step it
  supports (e.g. MP3 if Deezer is not HiFi; FLAC first on Tidal, otherwise AAC).
- **Diagnostics**: search/stream/Range tests for each service, recent errors, logs (masked).
- **Interface**: bottom tab bar with **Home** (server hero card + service rows),
  **Connections** (Mochy | BitChord target picker, links, share code, copy guide) and
  **Settings**; Material 3 Expressive design, System/Light/Dark theme and Android 12+ dynamic
  color.
- **Settings**: theme and dynamic color, auto-start, experimental start on device boot, cache
  limit and "Clear cache", log file, experimental BitChord authentication, show onboarding
  again.

## Architecture summary

```
Mochy ──┐                                              ┌─► Deezer API / CDN
        ├─► http://127.0.0.1:8765/<K>/...  ─► :core ──┼─► Qobuz API
BitChord┘      (this phone only)              server    ├─► Tidal API / CDN
                                             sources   └─► BitChord JWKS
```

- `:core` (pure Kotlin/JVM): protocol (`protocol/`), loopback HTTP server and routing
  (`server/`), service clients (`sources/deezer`, `sources/qobuz`, `sources/tidal`),
  BitChord verifier (`auth/`), shared helpers (`util/`, `net/`).
- `:app` (Android): Compose UI (`ui/`), foreground service and notification (`service/`),
  encrypted secret store (`data/`), Qobuz WebView sign-in (`web/`), link generation (`util/`).
- A `/stream/<id>` request returns a resolution from the backend: `Cached` (file on disk),
  `Proxy` (stream from the upstream URL) or `Dash` (Tidal MPD). Large files are first written
  to `AudioCache` as a `.part` file and then renamed atomically.
- The foreground service (`LocalServerService`) keeps the server alive; a partial wake lock
  is renewed while requests continue. The server recovers automatically when the app is
  closed and reopened.

## Security and privacy

- Secrets (ARL, Qobuz user token, Tidal refresh token) are stored only on the device, encrypted
  with AES-GCM using an Android Keystore key; they are excluded from backup and device
  transfer.
- The server listens only on `127.0.0.1`; the network security config allows cleartext only
  for `127.0.0.1` and `localhost`, all other traffic is HTTPS.
- Logs and Diagnostics output mask passwords/tokens/ARL/`pathKey` values.
- Sign-in screens block screenshots with `FLAG_SECURE`; the Deezer password is never stored
  or logged anywhere.
- Deezer/Qobuz/Tidal client constants in the code are **app credentials**, not user secrets;
  no user-specific information appears in the code, docs or logs.

Details: [docs/GIZLILIK.md](docs/GIZLILIK.md)

## Troubleshooting

Common cases (port 8765 busy, "Outdated addon", server stopped, Allow HTTP, old zip module,
Qobuz "1024 pixels" warning, Tidal code expiry, etc.):
[docs/SORUN-GIDERME.md](docs/SORUN-GIDERME.md)

## Development

Project root: `qtide-app`.

```powershell
# JVM tests (server, protocols, service clients)
.\gradlew.bat :core:test

# Android unit tests
.\gradlew.bat :app:testDebugUnitTest

# Debug APK → app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:assembleDebug

# Release APK → app\build\outputs\apk\release\app-release.apk (requires keystore.properties)
.\gradlew.bat :app:assembleRelease

# Lint
.\gradlew.bat :app:lintDebug
```

- Release signing material does not go into the repo: `keystore.properties` (gitignored)
  holds `storeFile`, `storePassword`, `keyAlias`, `keyPassword`; if the file is missing, the
  release APK is built unsigned.
- Version: bump `app/build.gradle.kts` `versionName`/`versionCode` together with
  `core/.../util/Version.kt` `QtideVersion.MANIFEST` and `HttpClient.USER_AGENT`.
- Change history: [CHANGELOG.md](CHANGELOG.md)
- The `docs/` folder in the old `qtide` repository belongs to the legacy code module; the new
  app lives in this repo (`qtide-app`).
