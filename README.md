<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/qtide-logo.png?v=3">
  <img src="docs/assets/qtide-logo-light.png?v=3" alt="Qtide" width="320">
</picture>

### Your music accounts, bridged to the apps you already use

Qtide is a standalone Android app that keeps your **Deezer**, **Qobuz**, **Tidal**,
**Apple Music** and **Amazon Music** accounts on your phone and serves them to **Mochy**,
**BitChord** and **LastWave** through a local server on `127.0.0.1:8765` — loopback only by
default, with optional LAN sharing (`0.0.0.0`, Host-validated) from Settings. If port 8765
is already taken, the server automatically moves to the next free port.

[![Website](https://img.shields.io/badge/Website-ggottes.github.io%2Fqtide-0A0A0A?style=for-the-badge&labelColor=3D3D3D)](https://ggottes.github.io/qtide/)
[![License](https://img.shields.io/badge/license-AGPLv3-0A0A0A?style=for-the-badge&labelColor=0A0A0A)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B-0A0A0A?style=for-the-badge&labelColor=0A0A0A&logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0A0A0A?style=for-the-badge&labelColor=0A0A0A&logo=kotlin&logoColor=white)](#architecture)

[**Website**](https://ggottes.github.io/qtide/) · [**Install**](#install) · [**Features**](#features) · [**Supported apps**](#supported-apps) · [**Privacy**](#privacy-and-security) · [**Docs**](#documentation) · [**Contributing**](#contributing) · [**Disclaimer**](#disclaimer--legal)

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
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/services/apple.svg" alt="Apple Music" width="48" height="48">
&nbsp;&nbsp;&nbsp;&nbsp;
<img src="docs/assets/services/amazon.svg" alt="Amazon Music" width="48" height="48">

<sub><b>Deezer</b> &nbsp;·&nbsp; <b>Qobuz</b> &nbsp;·&nbsp; <b>Tidal</b> &nbsp;·&nbsp; <b>Apple Music</b> &nbsp;·&nbsp; <b>Amazon Music</b></sub>

</div>

---

> [!IMPORTANT]
> Qtide is an independent project and is not affiliated with, endorsed by or supported by Mochy,
> BitChord, LastWave, Deezer, Qobuz, Tidal, Apple Music or Amazon Music. Qtide does not host or
> provide any content; it only bridges the streams of the services you are signed in to with
> your own accounts to apps running on your own device. Complying with the terms of service of
> your accounts is your responsibility.

---

<div align="center">

<h2><a id="features"></a>Features</h2>

</div>

<table>
  <tr>
    <td width="50%" valign="top">

#### Local bridge
- **Runs on your phone** — a foreground service serves a loopback-only HTTP server at
  `127.0.0.1:8765`; nothing is exposed to the internet or other devices unless you turn on
  **Settings → Server → LAN sharing**.
- **LAN sharing (optional, off by default)** — when enabled the server binds `0.0.0.0`,
  accepts only `127.0.0.1`, `localhost` and this device's current LAN IPv4 address in the
  `Host` header (DNS rebinding protection stays on), and every link and media URL uses the
  LAN address shown on Home (e.g. `192.168.1.20:8765`). Open `http://<lan-ip>:8765/` in a
  browser on another device on the same network to see and copy every Mochy, BitChord and
  LastWave link. Desktop BitChord/LastWave on the same network can search, play and download.
  The page and the links contain your `pathKey`: anyone on that network who opens the page or
  has a link can stream through this phone, so only enable it on networks you trust.
- **Idle auto-stop** — the server and its notification stop after **30 minutes** without
  requests, with LAN sharing on or off. **Settings → Server → Idle auto-stop → Stop server
  when idle** offers 5 / 10 / 15 / 30 / 60 minutes or **Never**. Active requests, transfers,
  downloads and the wake lock keep it running, and any new request resets the timer.
- **Port fallback and server port** — if the configured port (default `8765`) is already in
  use, the server automatically tries the next free ports (`8766`, `8767`, …) instead of
  stopping; the notification, Home, Add-ons links and Diagnostics show the port that was
  really bound. **Settings → Server → Advanced → Server port** changes the preferred port
  (1024–65535) and restarts the server when it is running.
- **One link per service, per app** — Mochy, BitChord and LastWave each get the link format
  they expect, with the same accounts and quality ladder behind them.
- **Private path key** — endpoints live under a random 32-character `pathKey` generated on
  first launch; requests with an unknown key get `404`.
- **No changes to the target apps** — Mochy, BitChord and LastWave connect as a module or
  addon and keep working as they are.

    </td>
    <td width="50%" valign="top">

#### Services & playback
- **Bring your own accounts** — connect any combination of Deezer, Qobuz, Tidal, Apple Music
  and Amazon Music; each service is optional.
- **Full quality ladder** — FLAC/Hi-Res where your account and the track allow it, AAC/MP3
  fallbacks otherwise; Tidal Dolby Atmos and Hi-Res, Qobuz up to 24-bit, Deezer HiFi FLAC,
  Apple Music Hi-Res ALAC, Lossless and Dolby Atmos (E-AC-3), Amazon Music UHD/HD FLAC and
  Dolby Atmos (E-AC-3 JOC / 360 Reality Audio).
- **Search, stream and seek** — HTTP Range support for seeking, cached audio to replay without
  re-downloading, and downloads for every service (with on-the-fly Deezer decryption).
- **Explicit / clean editions** — search results keep both editions; **Settings → General →
  Explicit / clean versions** chooses **Explicit first** (default), **Clean first** or
  **No preference**, and explicit/clean query hints still win. Explicit-clean twins (same
  normalized title, main artist and duration ±2 s, or a shared ISRC) are kept apart, never
  merged into one row.
- **Apple device slots** — when Apple's 10-device limit blocks playback or downloads (3058),
  list the linked devices under **Services → Apple Music → Apple devices** and remove an old
  one after confirming. Device identifiers are never shown.
- **Never any previews** — 30-second preview responses are treated as errors, not played.

    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">

#### Accounts & security
- **Encrypted secrets** — ARL, Qobuz user token, Tidal tokens and Amazon Music OAuth session
  credentials are stored with AES-GCM using a key held by Android Keystore; passwords are
  never stored. The Apple Music session (Hiro)
  lives in the app-private `filesDir/apple_state/` directory, excluded from backups; sign-out
  clears the session and tokens but keeps the local device identity so the next sign-in reuses
  the same Apple device slot.
- **Device-only data** — Android backup and device transfer are disabled; your sessions never
  leave the phone.
- **Masked logs** — logs and diagnostics hide passwords, two-factor codes, tokens, ARL,
  `pathKey` and media tokens; screenshot protection (`FLAG_SECURE`) on sign-in screens.
- **No analytics, ads or tracking** — Qtide talks only to the service APIs you sign in to.

    </td>
    <td width="50%" valign="top">

#### Experience
- **Material 3 Expressive** — Home, Services and Add-ons tabs with a floating bottom bar,
  Settings categories that open full-screen pages (General, Server, Data, About) and
  Diagnostics, dynamic color on Android 12+, Light / Dark / System themes.
- **English & Türkçe** — onboarding starts with a language step; all strings are localized in
  both languages.
- **Diagnostics built in** — per-service search, stream, Range and auth tests, live server
  statistics, recent errors and a secret-masked support report.
- **Home update card** — Home watches the update state and shows a card when a release is
  available, downloading (with progress), ready to install or failed, with **Download**,
  **Cancel**, **Install** (opens the install-permission screen when needed), **Details** and
  **Later**. **Later** remembers the dismissed version in `settings.updateDismissedVersion`:
  the card stays hidden for that version and returns for a newer one; a finished download
  always keeps **Install** visible.
- **Guided onboarding** — seven steps: language, welcome, target apps, services, sign-in,
  optional permissions and a summary that starts the server.
- **Support the project** — the Donate page lists verified BTC, ETH, USDT, SOL and LTC
  addresses with one-tap copy; donations unlock nothing.

    </td>
  </tr>
</table>

---

<div align="center">

<h2><a id="install"></a>Install</h2>

<a href="https://github.com/ggottes/qtide/releases/latest/download/qtide_universal.apk">
  <img src="https://img.shields.io/badge/Download-Universal%20APK-0A0A0A?style=for-the-badge&labelColor=3D3D3D&logo=android&logoColor=white" alt="Download the universal APK">
</a>
<a href="https://github.com/ggottes/qtide/releases/latest/download/qtide_arm64-v8a.apk">
  <img src="https://img.shields.io/badge/Download-ARM64%20APK-0A0A0A?style=for-the-badge&labelColor=3D3D3D&logo=android&logoColor=white" alt="Download the ARM64 APK">
</a>
<a href="https://github.com/ggottes/qtide/releases/latest/download/qtide_x86_64.apk">
  <img src="https://img.shields.io/badge/Download-x86__64%20APK-0A0A0A?style=for-the-badge&labelColor=3D3D3D&logo=android&logoColor=white" alt="Download the x86_64 APK">
</a>

[**Download page**](https://ggottes.github.io/qtide/#download) · [**All releases**](https://github.com/ggottes/qtide/releases)

</div>

Grab the latest signed APK from the [Releases](https://github.com/ggottes/qtide/releases) page
(or the [download page](https://ggottes.github.io/qtide/#download)): `qtide_universal.apk` works
on every device and bundles every ABI, `qtide_arm64-v8a.apk` is the smaller arm64-only build and
`qtide_x86_64.apk` is the x86_64 build (emulators and x86_64 devices). All three release APKs
are under 50 MB. Sideloading requires enabling **Install unknown apps** for the app you use to
open the APK.

1. **Install Qtide** and open it.
2. Follow the onboarding wizard: choose your language, pick your target apps, select your
   services and sign in — or skip anything and do it later.
3. Open **Add-ons**, expand the service you use and copy its link box for each target app you
   selected (the target apps' round buttons at the top open the apps, and **Change** picks the
   targets).
4. Add the link in **Mochy** (Settings → Modules → Add a module; turn on *Allow HTTP* first),
   **BitChord** (Settings → Sources → Add an addon) or **LastWave** (Provider Modules → Addon
   URL → Test connection).

Full step-by-step instructions, including sign-in help for each service:
**[Setup Guide](https://ggottes.github.io/qtide/setup.html)** · **Something not working?**
**[Troubleshooting](https://ggottes.github.io/qtide/troubleshooting.html)**

### Requirements

- Android 8.0 (API 26) or newer on a **64-bit device** (`arm64-v8a` or `x86_64`; the embedded
  Python 3.13 runtime for Apple Music and Amazon Music no longer ships 32-bit ABIs)
- At least one account on Deezer, Qobuz, Tidal, Apple Music or Amazon Music
- **Mochy:** Settings → Security & privacy → **Allow HTTP** enabled
- **BitChord** or **LastWave** installed if you want to connect them (any combination works)
- **Optional LAN sharing:** another device on the same Wi-Fi/Ethernet network running desktop
  BitChord or LastWave, with **Settings → Server → LAN sharing** turned on in Qtide

---

<div align="center">

<h2><a id="supported-apps"></a>Supported apps</h2>

</div>

| Target app | Link format | How to add it |
| --- | --- | --- |
| **Mochy** | `http://127.0.0.1:8765/<K>/<service>` | Mochy → Settings → Modules → Add a module |
| **BitChord** | `http://127.0.0.1:8765/<K>/bc/<service>` (+ share code) | BitChord → Settings → Sources → Add an addon |
| **LastWave** | `http://127.0.0.1:8765/<K>/lw/<service>` | Android: Provider Modules → Addon URL → Test connection · Desktop: Settings → Sources → Add addon |

`<service>` is `deezer`, `qobuz`, `tidal`, `apple` or `amazon`; `<K>` is your local `pathKey`.
The `/health` endpoint needs no key and only reports that the server is running. The root
page `http://<host>:8765/` (no key in its URL) is a small HTML page listing every Mochy,
BitChord and LastWave link plus the BitChord share codes, built from the address you opened
it with — open `http://<lan-ip>:8765/` on a device in the same network to copy the links; the
page itself contains `<K>`, so keep LAN sharing off on untrusted networks.
With **LAN sharing** on, replace `127.0.0.1:8765` with the LAN address shown on Home (for
example `192.168.1.20:8765`): the path, `/bc/` and `/lw/` prefixes and the service slug stay
the same, so Mochy `/`, BitChord `/bc/` and LastWave `/lw/` links work from desktop BitChord
or LastWave on the same network.

### Supported services

| Service | Sign-in | Highlights |
| --- | --- | --- |
| **Deezer** | In-app browser sign-in (deezer.com); under **Other methods** e-mail + password or ARL | FLAC on HiFi accounts, MP3 fallback; in-app decryption for downloads |
| **Qobuz** | In-app browser sign-in (qobuz.com); under **Other methods** user token or app id:secret | FLAC 16/44.1, up to 24-bit on Studio accounts |
| **Tidal** | Device code (link.tidal.com); under **Other methods** refresh token | FLAC/Hi-Res, Dolby Atmos via DASH, AAC fallback |
| **Apple Music** | In-app Apple ID sign-in (e-mail + password + 6-digit 2FA code) | Hi-Res ALAC, Lossless and Dolby Atmos (E-AC-3) on the Hi-Res tier, AAC fallback |
| **Amazon Music** | Amazon mobile API OAuth: pick your marketplace, sign in on Amazon's own page in the in-app browser | UHD/HD FLAC (Lossless), Dolby Atmos (E-AC-3 JOC) / 360 Reality Audio, SD and LD fallbacks |

### Quality options and served formats

The quality is chosen by the app that requests the track (quality chip in Mochy, quality option
in BitChord, tier in LastWave); there is no separate quality setting in Qtide. The requested
quality is a **floor, not a ceiling**: Qtide requests the highest rung the service has at or
above it (Qobuz always tries 24-bit/192 kHz first even when the client asks for CD lossless;
Tidal lossless and above try Hi-Res first) and falls back step by step when the account, plan
or track does not allow it. A lower format than requested is reported with its real label,
MIME type, extension and metadata, never as a fake FLAC. Qtide also never advertises a tier a
service does not have — Deezer and Amazon Music offer no Hi-Res option (Deezer's top rung is
FLAC 16-bit/44.1 kHz; its API has no Hi-Res).

**Account info and delivered stream:** on a service's detail page the **Account quality** row
shows what the signed-in plan grants (e.g. Qobuz Hi-Res up to 24-bit/192 kHz) and the **Last
delivered** row shows what Qtide actually served for the most recent stream (format, bit depth
and sample rate, e.g. `24-bit · 192 kHz · FLAC`). The **Logs** screen records the same fact per
request as `stream <service> requested=<tier> delivered="24-bit · 192 kHz · FLAC" label="…"`.

| Service | Mochy / BitChord options | LastWave tiers | Served format (single file) |
| --- | --- | --- | --- |
| **Deezer** | Lossless (`lossless`), High (`high`), Data saver (`low`) | `lossless`, `high`, `low` | `lossless`: FLAC (`fLaC`, `.flac`) on a HiFi plan, otherwise the licence's real grant (MP3 320 / 128, `.mp3`) with the bytes sniffed and re-labelled if they disagree; `high`: MP3 320; `low`: MP3 128 |
| **Qobuz** | Hi-Res (`hires`), Lossless (`lossless`) | `hi_res`, `lossless` | FLAC 16/44.1 or Hi-Res 24-bit (`.flac`, header verified); other tiers fall back to lossless |
| **Tidal** | Hi-Res (`hires`), Lossless (`lossless`), High (`high`), Data saver (`low`) | `atmos`, `hi_res`, `lossless`, `high` | Hi-Res DASH FLAC remuxed to native `.flac` (`fLaC` + STREAMINFO + frames); Dolby Atmos `hi_res` + Atmos request as native `.eac3`; CD FLAC as `.flac`; High AAC 320 / Data saver AAC 96 |
| **Apple Music** | Hi-Res (`hires`), Lossless (`lossless`), High (`high`) | `atmos`, `hi_res`, `lossless`, `high` | Playback: playable MP4/fMP4 `.m4a` (`audio/mp4`, ALAC or E-AC-3 inside MP4, separate `:play` / `:atmos-play` cache entry) so players can seek; Lossless ALAC 16-bit, High AAC 256; Atmos only on Hi-Res when the track has it |
| **Amazon Music** | Lossless (`lossless`), High (`high`), Data saver (`low`) | `atmos`, `lossless`, `high`, `low` | `lossless`: UHD/HD FLAC (`.flac`) where the account and track have it; `high`: SD, `low`: LD; `atmos` (or an Atmos hint) requests `SPATIAL_ATMOS`: E-AC-3 JOC (`.eac3`) or 360 Reality Audio, reported with its real codec/mode, otherwise honest stereo fallback |

### Native downloads

Every cached response carries a real file extension and `Content-Type` plus
`Content-Disposition: attachment; filename="qtide-<trackId>.<ext>"`, so a download is always one
file with the right suffix.

- **Deezer, Qobuz, Tidal:** downloads and streams serve the same native single file — `.flac`
  for FLAC/Hi-Res (Tidal DASH segments are converted on the phone while streaming through the
  growing-file responder), `.eac3` for Tidal Dolby Atmos, `.m4a` for AAC, `.mp3` for MP3.
- **Apple Music:** BitChord and Mochy (and LastWave playback) receive the MP4/fMP4 wrapper
  (`.m4a`, `audio/mp4`) their players can seek and probe. An explicit LastWave download
  (`X-LW-Intent: download` header or `LastWave-Downloader` user agent) receives the native
  single-file formats: `.eac3` (`audio/eac3`) for Dolby Atmos and `.alac` (`audio/mp4`) for
  ALAC. Downloads never use a 30-second preview: a preview URL or preview-only response fails
  the job with `preview`.
- **Amazon Music:** downloads and streams are decrypted from the Widevine L3 DASH stream
  (CENC AES-CTR) and remuxed on the phone to a single native file: `.flac` for UHD/HD FLAC,
  `.eac3` for Dolby Atmos (E-AC-3 JOC), `.ac4` for 360 Reality Audio, `.m4a` for AAC
  fallbacks; playback requests get a playable MP4 wrapper (separate `:play` /
  `:atmos-play` cache entries). The delivered codec, mode and label are the real ones.
- **Explicit / clean versions:** both editions are returned by search; the preferred one is
  listed first per **Settings → General → Explicit / clean versions** and both stay available
  for playback and download.

### Home update card and Discord

- **Update card:** when a new release is published, Home shows it with **Download**, **Cancel**,
  **Install**, **Details** and **Later**; **Later** hides that version until a newer one is
  available, and a downloaded update keeps **Install** visible.
- **Discord:** [discord.gg/5W4s4s4f8m](https://discord.gg/5W4s4s4f8m) — the Home row and the
  site/docs footers open or copy the invite.

---

<div align="center">

<h2><a id="privacy-and-security"></a>Privacy and security</h2>

</div>

- **On-device only.** All account data and session keys stay on the phone: Deezer, Qobuz,
  Tidal and Amazon Music secrets in encrypted storage, the Apple Music session in app-private
  storage. The server
  binds to `127.0.0.1` and rejects any other `Host` header unless **LAN sharing** is enabled; in
  that mode it binds `0.0.0.0` and accepts only loopback names and this device's own LAN IPv4
  address (DNS rebinding protection stays on), and Home shows a warning that the links page and
  the links include the `pathKey`.
- **Idle auto-stop.** The server stops and the notification is removed after 30 minutes
  without requests, with LAN sharing on or off (5 / 10 / 15 / 30 / 60 minutes or Never under
  **Settings → Server → Idle auto-stop**); active requests, transfers, downloads and the wake
  lock keep it running.
- **No cloud, no tracking.** No account creation, analytics, ads or third-party SDKs.
- **Strict transport.** Qtide's own outbound traffic uses HTTPS; cleartext HTTP is used only for
  loopback (`127.0.0.1` / `localhost`). When LAN sharing is on, the local server answers cleartext
  HTTP on the phone's LAN address just like the loopback link does.
- **Safe sign-in.** Sign-in screens block screenshots and recordings; Deezer, Qobuz and
  Amazon Music sign-in open the services' own login pages in a locked-down in-app browser
  (only `deezer.com` / `qobuz.com` / Amazon hosts over HTTPS; file access is off and cookies
  are cleared when you leave). Apple Music signs in in-app with your Apple ID e-mail, password
  and (when Apple asks) 6-digit code through the embedded Hiro runtime; the password and code
  are never stored or logged. Amazon Music's password is only typed on Amazon's page and is
  never seen by Qtide.

Read the full [Privacy and Security Note](https://ggottes.github.io/qtide/privacy.html).

---

<div align="center">

<h2><a id="documentation"></a>Documentation</h2>

</div>

- [Setup Guide](https://ggottes.github.io/qtide/setup.html) — install, onboarding, account
  sign-ins, Mochy / BitChord / LastWave setup and post-install checklist
- [Troubleshooting](https://ggottes.github.io/qtide/troubleshooting.html) — server, account,
  addon, playback and cache issues
- [Privacy and Security](https://ggottes.github.io/qtide/privacy.html) — what is stored, where,
  and how it is protected
- [Website](https://ggottes.github.io/qtide/) — downloads, features and documentation
- [Discord community](https://discord.gg/5W4s4s4f8m) — news, help and release talk
- [Contributing](CONTRIBUTING.md) — development setup, coding and localization guidelines
- [Changelog](CHANGELOG.md) — version history

---

<div align="center">

<h2><a id="architecture"></a>Architecture</h2>

</div>

```
Mochy     ──┐
BitChord  ──┼──► http://127.0.0.1:8765/<K>/...  ──► :core  ──┬──► Deezer API / CDN
LastWave  ──┘   (loopback; LAN sharing: <lan-ip>:8765)  server   ├──► Qobuz API
                                                      sources  ├──► Tidal API / CDN
                                                               ├──► Apple Music API (embedded Hiro)
                                                               └──► BitChord JWKS
```

- **`:core`** — pure Kotlin/JVM: loopback HTTP server and routing (`server/`), protocol and JSON
  builders (`protocol/`), service clients (`sources/deezer`, `sources/qobuz`, `sources/tidal`,
  `sources/apple`), BitChord signature verification (`auth/`) and shared utilities (`util/`,
  `net/`). The local server validates the `Host` header (loopback names always, plus the LAN
  interface addresses only while LAN sharing binds `0.0.0.0`) and builds every absolute media
  URL from the validated `Host` of the request, so LAN clients get reachable URLs. The Apple
  client talks to the app through the `AppleEngine` interface so `:core` stays free of Android
  and Python dependencies.
- **`:app`** — Android app: Jetpack Compose UI (`ui/`), foreground service and notification
  (`service/`), encrypted secret store (`data/`), in-app browser sign-in for Deezer and Qobuz
  (`web/`), in-app Apple ID sign-in (`ui/signin/SignInApple*`), the Chaquopy Hiro bridge
  (`server/ChaquopyAppleEngine.kt`, `app/src/main/python/qtide_apple.py` with the vendored,
  unmodified `hiro/` and `kotone/` packages), target app detection and link generation (`util/`).
- **Streaming** — `/stream/<id>` resolves to a cached native file, a proxied upstream URL or a
  Tidal DASH manifest converted to a single native file (`.flac` or `.eac3`); large files are
  written to `AudioCache` as `.part` (with `.part.ready` for growing playback) and renamed
  atomically. Apple Music downloads run through Hiro straight into `AudioCache` (`.eac3` for
  Dolby Atmos, `.alac` for ALAC, `.m4a` for AAC; separate cache entries for Atmos). Apple
  playback requests use the playable MP4/fMP4 wrapper (`.m4a` / `audio/mp4`, separate `:play`
  cache entry) so players can seek and scrub; only explicit download requests
  (`X-LW-Intent: download`) get the native `.eac3`/`.alac` files. BitChord
  addon authentication verifies Ed25519 JWT + P-256 proof headers.
- **Build** — Kotlin, Jetpack Compose and Material 3 Expressive, Gradle wrapper included;
  Apple Music adds Chaquopy 17.2.0 with Python 3.13 and only 64-bit ABIs (`arm64-v8a`,
  `x86_64`).

---

<div align="center">

<h2><a id="development"></a>Development</h2>

</div>

```powershell
# JVM tests (server, protocols, service clients)
.\gradlew.bat :core:test

# Android unit tests
.\gradlew.bat :app:testDebugUnitTest

# Debug APK → app\build\outputs\apk\debug\app-universal-debug.apk
.\gradlew.bat :app:assembleDebug

# Release APKs → app\build\outputs\apk\release\app-universal-release.apk,
# app-arm64-v8a-release.apk and app-x86_64-release.apk (requires keystore.properties)
.\gradlew.bat :app:assembleRelease

# Lint
.\gradlew.bat :app:lintDebug
```

- **Embedded Python:** Apple Music support embeds Hiro (AGPL-3.0) through Chaquopy with
  Python 3.13. Point `python.buildPython` in `local.properties` (or `QTIDE_BUILD_PYTHON`) at a
  64-bit Python 3.13 interpreter; pip packages (`cryptography`, `httpx[http2]`, `loguru`) are
  resolved during the build, so the first build needs internet access. Only 64-bit ABIs
  (`arm64-v8a`, `x86_64`) are produced, so 32-bit devices are no longer supported. Do not edit
  the vendored `hiro/` and `kotone/` trees; Qtide's bridge is
  `app/src/main/python/qtide_apple.py`.
- **Signing:** `keystore.properties` is gitignored and holds `storeFile`, `storePassword`,
  `keyAlias` and `keyPassword`; without it the release APK is built unsigned. Never commit
  signing files, `local.properties` or build outputs.
- **Versioning:** bump `app/build.gradle.kts` `versionName`/`versionCode` together with
  `core/.../util/Version.kt` `QtideVersion.MANIFEST` and `HttpClient.USER_AGENT`.
- **Release builds:** R8 minification and resource shrinking are on (`proguard-rules.pro` keeps
  kotlinx.serialization, Chaquopy reflection and Compose entry points), `.pyc` sources are not
  bundled and native libraries are packaged compressed, so all three release APKs stay well
  under 50 MB.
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

<h2><a id="disclaimer--legal"></a>Disclaimer &amp; Legal</h2>

</div>

> [!WARNING]
> **Qtide is for personal, educational use only.** By downloading, installing or using Qtide
> you accept full responsibility for how you use it and for complying with all applicable laws
> and the terms of service of every app and service you connect.

- **No affiliation.** Qtide is an independent, community-made project. It is not affiliated
  with, endorsed by, sponsored by or supported by **Mochy**, **BitChord**, **LastWave**,
  **Deezer**, **Qobuz**, **Tidal**, **Apple Music**, **Amazon Music** or any of their parent
  companies or affiliates. Any live build, mirror or fork published by someone else is not
  associated with this repository.
- **No media hosting.** This repository does not contain, host, upload or distribute any
  copyrighted music, audio files, account credentials or streams. Qtide is not a content
  source: it only talks to the service APIs you are signed in to, using your own account, and
  passes the resulting audio to apps running on your own device.
- **Your accounts, your responsibility.** You need your own active accounts and subscriptions
  with Deezer, Qobuz, Tidal, Apple Music or Amazon Music; available quality, features and limits depend on
  your plan and region. You are solely responsible for keeping your credentials private and for
  using Qtide only with accounts you are entitled to use.
- **Terms of service and copyright.** Your use of Deezer, Qobuz, Tidal, Apple Music, Amazon
  Music, Mochy, BitChord and LastWave is governed by their own terms of service and privacy policies.
  Depending on your country, downloading, caching or converting audio may be restricted or
  illegal. Use Qtide only for content you are legally entitled to access, and respect the
  rights of artists, authors and rights holders.
- **Personal use only.** Audio downloaded or cached by Qtide or by BitChord through Qtide is
  stored only on your device and is intended for your private, personal use. Do not share,
  upload, redistribute, sell or make it publicly available. Do not use Qtide to distribute or
  pirate music.
- **No DRM bypassing for piracy.** Qtide does not exist to circumvent payments or unlock
  content you have not paid for; it is not a tool for mass downloading or redistribution of
  catalogues. Feature availability follows what your own account can legitimately access.
- **Third-party trademarks and components.** Names and logos of Mochy, BitChord, LastWave,
  Deezer, Qobuz, Tidal, Apple Music and Amazon Music are the property of their respective
  owners and are used only to identify the supported apps and services. Apple Music support
  embeds Hiro (AGPL-3.0-only) and Kotone (MIT) unmodified; Amazon Music support decrypts the
  service's own Widevine L3 stream on-device for your signed-in account. See
  [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- **No warranty and limitation of liability.** Qtide is provided **"as is"**, without warranty
  of any kind, express or implied, to the extent permitted by law (see the AGPLv3). The authors
  and contributors are not liable for any misuse, data loss, account restrictions, service
  changes, damages or legal consequences arising from the use or inability to use Qtide.
- **Rights holder notices.** If you are a rights holder and believe that content in this
  repository infringes your rights, please open an issue or contact the maintainer so it can
  be reviewed and, where appropriate, removed.

---

<div align="center">

<h2><a id="license"></a>License</h2>

Qtide is free software licensed under the **GNU Affero General Public License v3.0 (AGPLv3)**
because it embeds Hiro (AGPL-3.0-only). See [LICENSE](LICENSE) for the full text and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for bundled third-party components and their
licenses.

</div>
