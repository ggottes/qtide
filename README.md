<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/qtide-logo.png">
  <img src="docs/assets/qtide-logo-light.png" alt="Qtide" width="300">
</picture>

### Your music accounts, bridged to the apps you already use

Qtide is a standalone Android app that keeps your **Deezer**, **Qobuz** and **Tidal** accounts
on your phone and serves them to **Mochy**, **BitChord** and **LastWave** through a local server
running only on `127.0.0.1:8765`.

[![License](https://img.shields.io/badge/license-GPLv3-blue?style=for-the-badge&labelColor=0d1117)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&labelColor=0d1117&logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&labelColor=0d1117&logo=kotlin&logoColor=white)](#architecture)

[**Install**](#install) · [**Features**](#features) · [**Supported apps**](#supported-apps) · [**Privacy**](#privacy-and-security) · [**Docs**](#documentation) · [**Contributing**](#contributing)

<br>

<img src="docs/assets/apps/mochy.svg" alt="Mochy" width="56" height="56">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/apps/bitchord.svg" alt="BitChord" width="56" height="56">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/apps/lastwave.svg" alt="LastWave" width="56" height="56">

<sub><b>Mochy</b> &nbsp;·&nbsp; <b>BitChord</b> &nbsp;·&nbsp; <b>LastWave</b></sub>

<br><br>

<img src="docs/assets/services/deezer.svg" alt="Deezer" width="48" height="48">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/services/qobuz.svg" alt="Qobuz" width="48" height="48">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/services/tidal.svg" alt="Tidal" width="48" height="48">

<sub><b>Deezer</b> &nbsp;·&nbsp; <b>Qobuz</b> &nbsp;·&nbsp; <b>Tidal</b></sub>

</div>

---

> [!IMPORTANT]
> Qtide is an independent project and is not affiliated with, endorsed by or supported by Mochy,
> BitChord, LastWave, Deezer, Qobuz or Tidal. Qtide does not host or provide any content; it only
> bridges the streams of the services you are signed in to with your own accounts to apps
> running on your own device. Complying with the terms of service of your accounts is your
> responsibility.

---

<div align="center">

<h2><a id="features"></a>Features</h2>

</div>

<table>
  <tr>
    <td width="50%" valign="top">

#### Local bridge
- **Runs on your phone** — a foreground service serves a loopback-only HTTP server at
  `127.0.0.1:8765`; nothing is exposed to the internet or other devices.
- **One link per service, per app** — Mochy, BitChord and LastWave each get the link format
  they expect, with the same accounts and quality ladder behind them.
- **Private path key** — endpoints live under a random 32-character `pathKey` generated on
  first launch; requests with an unknown key get `404`.
- **No changes to the target apps** — Mochy, BitChord and LastWave connect as a module or
  addon and keep working as they are.

    </td>
    <td width="50%" valign="top">

#### Services & playback
- **Bring your own accounts** — connect any combination of Deezer, Qobuz and Tidal; each
  service is optional.
- **Full quality ladder** — FLAC/Hi-Res where your account and the track allow it, AAC/MP3
  fallbacks otherwise; Tidal Dolby Atmos and Hi-Res, Qobuz up to 24-bit, Deezer HiFi FLAC.
- **Search, stream and seek** — HTTP Range support for seeking, cached audio to replay without
  re-downloading, and BitChord downloads with on-the-fly Deezer decryption.
- **Never any previews** — 30-second preview responses are treated as errors, not played.

    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">

#### Accounts & security
- **Encrypted secrets** — ARL, Qobuz user token and Tidal tokens are stored with AES-GCM using
  a key held by Android Keystore; passwords are never stored.
- **Device-only data** — Android backup and device transfer are disabled; your sessions never
  leave the phone.
- **Masked logs** — logs and diagnostics hide passwords, tokens, ARL, `pathKey` and media
  tokens; screenshot protection (`FLAG_SECURE`) on sign-in screens.
- **No analytics, ads or tracking** — Qtide talks only to the service APIs you sign in to.

    </td>
    <td width="50%" valign="top">

#### Experience
- **Material 3 Expressive** — Home, Services and Connections tabs, Settings and Diagnostics,
  dynamic color on Android 12+, Light / Dark / System themes.
- **English & Türkçe** — onboarding starts with a language step; all strings are localized in
  both languages.
- **Diagnostics built in** — per-service search, stream, Range and auth tests, live server
  statistics, recent errors and a secret-masked support report.
- **Guided onboarding** — connect accounts, choose target apps, grant optional permissions and
  start the server in one flow.

    </td>
  </tr>
</table>

---

<div align="center">

<h2><a id="install"></a>Install</h2>

<a href="https://github.com/ggottes/qtide/releases">
  <img src="https://img.shields.io/badge/Download-Android%20APK-3DDC84?style=for-the-badge&labelColor=0d1117&logo=android&logoColor=white" alt="Download for Android">
</a>

</div>

Grab the latest signed APK from the [Releases](https://github.com/ggottes/qtide/releases) page.
Sideloading requires enabling **Install unknown apps** for the app you use to open the APK.

1. **Install Qtide** and open it.
2. Follow the onboarding wizard: choose your language, pick your target apps, select your
   services and sign in — or skip anything and do it later.
3. Open **Connections**, select a target app and copy its link for each service you use.
4. Add the link in **Mochy** (Settings → Modules → Add a module; turn on *Allow HTTP* first),
   **BitChord** (Settings → Sources → Add an addon) or **LastWave** (Provider Modules → Addon
   URL → Test connection).

Full step-by-step instructions, including sign-in help for each service:
**[Setup Guide](docs/SETUP.md)** · **Something not working?**
**[Troubleshooting](docs/TROUBLESHOOTING.md)**

### Requirements

- Android 8.0 (API 26) or newer
- At least one account on Deezer, Qobuz or Tidal
- **Mochy:** Settings → Security & privacy → **Allow HTTP** enabled
- **BitChord** or **LastWave** installed if you want to connect them (any combination works)

---

<div align="center">

<h2><a id="supported-apps"></a>Supported apps</h2>

</div>

| Target app | Link format | How to add it |
| --- | --- | --- |
| **Mochy** | `http://127.0.0.1:8765/<K>/<service>` | Mochy → Settings → Modules → Add a module |
| **BitChord** | `http://127.0.0.1:8765/<K>/bc/<service>` (+ share code) | BitChord → Settings → Sources → Add an addon |
| **LastWave** | `http://127.0.0.1:8765/<K>/lw/<service>` | Android: Provider Modules → Addon URL → Test connection · Desktop: Settings → Sources → Add addon |

`<service>` is `deezer`, `qobuz` or `tidal`; `<K>` is your local `pathKey`.
The `/health` endpoint needs no key and only reports that the server is running.

### Supported services

| Service | Sign-in | Highlights |
| --- | --- | --- |
| **Deezer** | E-mail + password, deezer.com page fallback or ARL | FLAC on HiFi accounts, MP3 fallback; in-app decryption for downloads |
| **Qobuz** | Embedded Qobuz page or user token | FLAC 16/44.1, up to 24-bit on Studio accounts |
| **Tidal** | Device code (link.tidal.com) or refresh token | FLAC/Hi-Res, Dolby Atmos via DASH, AAC fallback |

---

<div align="center">

<h2><a id="privacy-and-security"></a>Privacy and security</h2>

</div>

- **On-device only.** All account data and session keys stay in encrypted storage on the phone;
  the server binds to `127.0.0.1` and rejects any other `Host` header.
- **No cloud, no tracking.** No account creation, analytics, ads or third-party SDKs.
- **Strict transport.** Cleartext HTTP is allowed only for loopback (`127.0.0.1` / `localhost`);
  all outbound traffic uses HTTPS.
- **Safe sign-in.** Sign-in screens block screenshots and recordings; the Deezer password is
  never stored or logged, and Qobuz sign-in happens on Qobuz's own page inside a locked-down
  WebView.

Read the full [Privacy and Security Note](docs/PRIVACY.md).

---

<div align="center">

<h2><a id="documentation"></a>Documentation</h2>

</div>

- [Setup Guide](docs/SETUP.md) — install, onboarding, account sign-ins, Mochy / BitChord /
  LastWave setup and post-install checklist
- [Troubleshooting](docs/TROUBLESHOOTING.md) — server, account, addon, playback and cache issues
- [Privacy and Security](docs/PRIVACY.md) — what is stored, where, and how it is protected
- [Contributing](CONTRIBUTING.md) — development setup, coding and localization guidelines
- [Changelog](CHANGELOG.md) — version history

---

<div align="center">

<h2><a id="architecture"></a>Architecture</h2>

</div>

```
Mochy     ──┐
BitChord  ──┼──► http://127.0.0.1:8765/<K>/...  ──► :core  ──┬──► Deezer API / CDN
LastWave  ──┘        (this phone only)              server   ├──► Qobuz API
                                                    sources  ├──► Tidal API / CDN
                                                             └──► BitChord JWKS
```

- **`:core`** — pure Kotlin/JVM: loopback HTTP server and routing (`server/`), protocol and JSON
  builders (`protocol/`), service clients (`sources/deezer`, `sources/qobuz`, `sources/tidal`),
  BitChord signature verification (`auth/`) and shared utilities (`util/`, `net/`).
- **`:app`** — Android app: Jetpack Compose UI (`ui/`), foreground service and notification
  (`service/`), encrypted secret store (`data/`), Qobuz WebView sign-in (`web/`), target app
  detection and link generation (`util/`).
- **Streaming** — `/stream/<id>` resolves to a cached file, a proxied upstream URL or a Tidal
  DASH manifest (`.mpd`); large files are written to `AudioCache` as `.part` and renamed
  atomically. BitChord addon authentication verifies Ed25519 JWT + P-256 proof headers.
- **Build** — Kotlin, Jetpack Compose and Material 3 Expressive, Gradle wrapper included.

---

<div align="center">

<h2><a id="development"></a>Development</h2>

</div>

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

- **Signing:** `keystore.properties` is gitignored and holds `storeFile`, `storePassword`,
  `keyAlias` and `keyPassword`; without it the release APK is built unsigned. Never commit
  signing files, `local.properties` or build outputs.
- **Versioning:** bump `app/build.gradle.kts` `versionName`/`versionCode` together with
  `core/.../util/Version.kt` `QtideVersion.MANIFEST` and `HttpClient.USER_AGENT`.
- **Localization:** default strings are English in `app/src/main/res/values/strings.xml`;
  Turkish translations live in `app/src/main/res/values-tr/strings.xml` with identical keys and
  placeholders.

---

<div align="center">

<h2><a id="contributing"></a>Contributing</h2>

</div>

Contributions are welcome! Please read the [Contributing Guide](CONTRIBUTING.md) before opening
an issue or a pull request. Never include secrets, signing files or personal account data in
issues, logs or commits.

---

<div align="center">

<h2><a id="license"></a>License</h2>

Qtide is free software licensed under the **GNU General Public License v3.0 (GPLv3)**.
See [LICENSE](LICENSE) for the full text.

Brand names and logos of Mochy, BitChord, LastWave, Deezer, Qobuz and Tidal belong to their
respective owners and are used only to identify the supported apps and services. Qtide is not
affiliated with or endorsed by any of them.

</div>
