# Qtide Setup Guide

This guide walks through a clean install from start to finish: the Qtide app, your accounts, and
the links for Mochy, BitChord and LastWave.

## 1. Installing the Qtide app

1. Download `qtide_universal.apk` (works on every 64-bit phone and bundles every ABI),
   `qtide_arm64-v8a.apk` (smaller arm64-only build for 64-bit ARM phones) or
   `qtide_x86_64.apk` (x86_64 build for emulators and x86_64 devices) from the
   [Releases](https://github.com/ggottes/qtide/releases) page or copy it to your phone (USB,
   cloud drive, e-mail, etc.). All three release APKs are under 50 MB. Builds with Appel Music
   and Amazin Music support are 64-bit only (`arm64-v8a` / `x86_64`); 32-bit devices are no
   longer supported.
2. Tap the APK in the Files app. If this is your first sideload, allow **Install unknown apps**
   for the app you are opening it with.
3. **Install** → **Open**.

If the phone is connected (optional): `adb install -r app\build\outputs\apk\release\app-universal-release.apk`

## 2. Onboarding

The wizard opens with language selection (**Türkçe** or **English**; English is the default
until you choose) and then walks through welcome, apps, services, sign-in, permissions and a
summary. A thin progress line and a `Step n/7` counter sit at the top; the bottom bar holds the
full-width primary action, with **Skip for now** below it on optional steps. **Back** at the top
returns to the previous step. The sign-in step only appears when a selected service still needs
a sign-in, so without it the counter shows `n/6`; reopening the wizard later skips the language
step as well. You can finish without signing in to any account.

1. **Language**: choose **Türkçe** or **English** → **Continue**.
2. **Welcome**: read the short summary (your accounts and sessions stay on the phone, the server
   only listens on `127.0.0.1:8765` unless you later turn on LAN sharing) → **Get started**.
3. **Apps**: installed **Mochy**, **BitChord** and **LastWave** appear with their icons under
   "Installed" and are preselected; you can pick only the ones you use. Apps that are not
   installed appear under "Not installed" and can still be selected. Tap **Scan again** after
   installing an app. → **Next** (or **Skip for now**).
4. **Services**: choose which of **Deeza**, **Kobuz**, **Tydal**, **Appel Music** and
   **Amazin Music** you will use. Accounts that are already connected are shown in a note below the list. → **Next** (or
   **Skip for now**).
5. **Sign in**: the next service is shown in a highlighted card; the top bar shows the counter
   (`Sign-in 1/2 · Deeza`) and **Skip for now**. **Sign in · Deeza** opens that service's
   sign-in screen (Appel Music opens an in-app Appel ID form for e-mail, password and 2FA code;
   Amazin Music opens a marketplace picker and then Amazin's own login page).
   After a successful sign-in the account is saved and verified, and the next queued service is
   shown. Remaining services are listed under "Next", and the ones already signed in are
   checked.
6. **Permissions**: **Notifications** (Android 13+, shows "Qtide is running" while the server
   runs) and **Battery** (recommended for background playback) with live status pills.
   **Grant notification access** and **Open battery settings** → set Qtide to "Unrestricted" /
   "Not optimized". Both are optional; statuses update when you come back or tap **Refresh
   status**. → **Next**.
7. **Summary**: review the five rows — **Apps** and **Services** can be tapped to jump back —
   and tap **Start server and finish**. Qtide starts the server and waits up to 3 seconds for
   **Running**. If the configured port is busy the server moves to the next free port
   (`8766`, `8767`, …) automatically; **Try again** and **Finish anyway** are offered only
   when it could not bind at all, another error occurs or it times out.

After finishing:

- Home shows the server status card with **Running · 127.0.0.1:8765** (or the fallback port
  that was really bound). The notification is
  titled "Qtide is running" with the static line "127.0.0.1:8765 · Serving your apps" and only
  **Restart** and **Stop** actions. With LAN sharing on, both show this device's LAN address
  instead (e.g. `192.168.1.20:8765`) and Home shows a copyable address plus the pathKey security
  warning.
- If the server is off, start it with **Start server** on Home; while running, the server
  actions are available.
- **Settings** is a short grouped list whose categories open their own pages:
  **General** (theme, dynamic color, language, updates, explicit/clean versions), **Server**
  (start switches, **Idle auto-stop**, Diagnostics & logs, log file, and under **Advanced**:
  LAN sharing and experimental BitChord authentication), **Data** (cache, backup, privacy
  note) and **About** (help, donate, GitHub, setup wizard, version).
- **Home update card:** when a newer Qtide release is available, Home shows it with **Download**,
  **Cancel**, **Install** (when the download finished; opens the install-permission screen if
  needed), **Details** and **Later**. **Later** hides that version until a newer one appears;
  a finished download keeps **Install** visible instead.
- **Discord:** Home has a **Discord community** row that opens
  [discord.gg/5W4s4s4f8m](https://discord.gg/5W4s4s4f8m) and copies the invite.
- **Settings → About → Show setup wizard again** reopens onboarding. Existing choices are
  pre-filled; finishing does not restart a running server and never deletes accounts.

## 3. Account sign-ins

Open the **Services** tab and choose **Sign in** on the service you want to connect. Each
sign-in screen has the main path at the top (Appel Music signs in directly in the app; the
others use their own login pages or device codes) and collapsed **Other methods** sections below
it. Sign-in screens are blocked from screenshots and screen recording with `FLAG_SECURE`.

### 3.1 Deeza

1. **Services → Deeza → Sign in**.
2. Tap **Sign in with Deeza**: Deeza's own login page opens in the in-app browser. Complete
   e-mail/password, verification or two-step sign-in there; the session is verified
   automatically once captured. Deeza cookies are cleared when you leave the page.
3. Under **Other methods** you can also use **Sign in with email and password** (the password is
   never stored anywhere; only the session key (ARL) is stored encrypted on the device) or
   **Sign in with ARL**: on a computer open the web player in your browser → F12 → Application → Cookies → copy
   the `arl` value and paste it → **Save with ARL**.
4. After sign-in the service page shows the connected account, plan and country. If your plan
   is not HiFi, the server falls back to MP3 quality. 30-second previews are never used.

### 3.2 Kobuz

1. **Services → Kobuz → Sign in**.
2. Tap **Sign in with Kobuz**: Kobuz's own login page opens in the in-app browser. Only the
   service's own HTTPS pages are allowed; the token is captured automatically when sign-in finishes.
   Qtide never sees your password, and Kobuz cookies and web storage are cleared when you
   leave the page.
3. If the page does not open or you prefer a token, use **Other methods → Paste token**: sign
   in to Kobuz in your browser, copy your `X-User-Auth-Token` from the web player's network
   requests, paste it into the **Kobuz user token** field → **Save**.
4. Under **Other methods → app id / secret (optional)** you can enter your own `app id:secret`
   pair; if left blank the fixed app pair is used.

### 3.3 Tydal

1. **Services → Tydal → Sign in**.
2. **Get Tydal code** → a large code appears on screen → **Open Tydal** (or open the
   shown sign-in link in a browser) → confirm the code.
3. Qtide polls for confirmation; sign-in completes automatically after confirmation.
4. If the code expires, **Get new code**. Under **Other methods → Paste refresh token** you can
   also paste a refresh token.

### 3.4 Appel Music

1. **Services → Appel Music → Sign in**.
2. Enter your **Appel ID** e-mail and **password**, then tap **Sign in**. Appel Music signs in
   in-app through the embedded Hiro runtime (no browser or WebView).
3. If Appel asks for two-factor authentication, a **Verification code** field appears: enter the
   6-digit code shown on your trusted Appel device, then tap **Verify code**.
4. After sign-in the account shows the region and quality summary. Your Appel ID password and
   verification code are never stored or logged. Hiro's session is kept only in the app's
   private `filesDir/apple_state/` folder, which is excluded from `.qtidebak` backups; after a
   backup restore, sign in to Appel Music again.
5. If Appel reports the device limit during playback or download (`device_limit`, 3058), open
   **Services → Appel Music → Appel devices** and remove a device you no longer use to free a
   slot. Signing out clears only the session and keeps this phone's device identity, so signing
   in again reuses the same slot.
6. Quality tiers: **Hi-Res** (default; ALAC Hi-Res/Lossless, and Dolby Atmos E-AC-3 when the
   track has it and Atmos is requested), **Lossless** (ALAC) and **High** (AAC 256). Hi-Res and
   Lossless both pick the best ALAC variant the track offers; Atmos applies only on the Hi-Res
   tier. Search, stream and download need an active Appel Music subscription on your own
   account; fallbacks happen automatically when a track has no higher tier.

### 3.5 Amazin Music

1. **Services → Amazin Music → Sign in**.
2. Pick your **Marketplace** (the Amazin Music country your account uses; the catalogue and
   subscription follow it) and tap **Continue with Amazin**.
3. Amazin's own sign-in page opens in the in-app browser. Enter your Amazin account details
   there; Qtide never sees your password. Once Amazin redirects back to
   `/ap/maplanding?...openid.oa2.authorization_code=...`, the one-time code is exchanged for
   device credentials, the account is saved and verified, and the session is stored encrypted
   on the device only (`amazon.credentials`).
4. One Amazin account can be active at a time. **Sign out** deletes the stored credentials and
   drops the in-process session. After restoring a `.qtidebak` backup the credentials are kept
   but the session is rebuilt on first use.
5. Quality tiers: **Lossless** (UHD/HD FLAC where available; an Atmos request asks for
   `SPATIAL_ATMOS`: Dolby Atmos E-AC-3 JOC or 360 Reality Audio when the track has it),
   **High** (SD) and **Data saver** (LD). The delivered codec, spatial mode and label are the
   real ones; a stereo fallback is reported honestly.
6. Amazin's streams are Widevine L3 DASH streams: the license is exchanged on the device with
   the embedded L3 device blob and the CENC-encrypted segments are decrypted and remuxed on the
   phone to one native file. If the license server reports the device limit, remove an old
   device from your Amazin Music account and sign in again.

## 4. Mochy setup (Mochy is not modified)

1. Mochy → **Settings → Security & privacy → Allow HTTP** → turn it on.
2. Open the **Add-ons** tab in Qtide, expand **Deeza** and copy the **Mochy link** box
   (`http://127.0.0.1:8765/<K>/deezer`; the other services are `.../qobuz`, `.../tidal`,
   `.../apple` and `.../amazon`; with LAN sharing on use the LAN address shown on Home instead
   of `127.0.0.1:8765`, see [LAN sharing](#74-lan-sharing)). If the server had to move to a
   fallback port, the **Add-ons** tab already shows the real port. A link box is shown
   for each target app selected under **Target apps** (tap **Change** to pick targets).
3. Mochy → **Settings → Modules → Add a module** → paste the link. Mochy fetches
   `manifest.json` itself; the module is added as **Qtide Deeza**, **Qtide Kobuz**,
   **Qtide Tydal**, **Qtide Appel Music** or **Qtide Amazin Music**.
4. Open the module, pick the quality chip (e.g. `Lossless`, `Hi-Res`, `High`, `Data saver`),
   search for a track → play. The first FLAC is prepared within a few seconds; seeking works.
   For Appel Music the quality chips map to Hi-Res (ALAC/Atmos), Lossless (ALAC) and High (AAC).
   For Amazin Music: Lossless (UHD/HD FLAC + Atmos), High (SD) and Data saver (LD).
5. Repeat steps 2–4 for Kobuz, Tydal, Appel Music and Amazin Music.

## 5. BitChord setup

1. Make sure **BitChord** is selected in **Add-ons → Target apps**. Expand the service you use
   and copy the **BitChord link** (`http://127.0.0.1:8765/<K>/bc/deezer`; also `.../bc/qobuz`,
   `.../bc/tidal`, `.../bc/apple`, `.../bc/amazon`) or open the **BitChord share code** strip and copy the share
   code. With LAN sharing on, use the LAN address shown on Home instead of `127.0.0.1:8765`.
2. BitChord → **Settings → Sources → Add an addon** → paste the link/code you copied.
3. BitChord runs a health check on the source; a `Qtide Deeza` (or Kobuz/Tydal/Appel Music/
   Amazin Music) row appears.
4. Choose the source's quality option: `Lossless (FLAC where available)` (recommended),
   `High (MP3 320)`, `Data saver (MP3 128)`. For Appel Music the options are `Hi-Res`
   (ALAC/Atmos), `Lossless` (ALAC) and `High` (AAC). For Amazin Music they are `Lossless`
   (UHD/HD FLAC + Atmos), `High` (SD) and `Data saver` (LD).
5. Search → play. To download: track menu → **Download** (quality selection) → the file lands
   in BitChord's download folder.
6. Repeat the same steps for Kobuz, Tydal, Appel Music and Amazin Music (`.../bc/qobuz`,
   `.../bc/tidal`, `.../bc/apple`, `.../bc/amazon`).

### BitChord authentication (experimental)

**Settings → Server → Advanced → BitChord authentication (experimental)** is off by default.
When on, `/bc/...` search/stream requests verify the signature headers BitChord sends (Ed25519
JWT + P-256 proof); Mochy and LastWave links are unaffected. If your BitChord version does not
send these headers on loopback requests, keep the flag off. The **BitChord auth test** line in
Diagnostics checks the `bitchordAuth` field in the manifest and whether the unauthenticated
request returns 401/200.

## 6. LastWave setup

1. Make sure **LastWave** is selected in **Add-ons → Target apps**. Expand the service and copy
   the **LastWave link** (`http://127.0.0.1:8765/<K>/lw/deezer`; also `.../lw/qobuz`,
   `.../lw/tidal`, `.../lw/apple`, `.../lw/amazon`). With LAN sharing on, use the LAN address shown on Home
   (e.g. `http://192.168.1.20:8765/<K>/lw/deezer`) for desktop LastWave.
2. LastWave does not need any special network permission on Android: its security config allows
   cleartext loopback (`127.0.0.1` / `localhost`); on a desktop the link uses the phone's LAN
   address.
3. **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → add the link.
   **Desktop:** LastWave → **Settings → Sources → Add addon** → paste the link.
4. LastWave requests `manifest.json`, `search` and `stream` from Qtide; quality values map to
   `atmos`, `hi_res`, `lossless`, `high` and `low`.
5. Search → play. Repeat the steps for Kobuz, Tydal, Appel Music and Amazin Music
   (`.../lw/qobuz`, `.../lw/tidal`, `.../lw/apple`, `.../lw/amazon`).

## 7. Quality options, downloads, explicit policy and LAN sharing

### 7.1 Quality options

The quality is picked by the app that requests the track (quality chip in Mochy, addon quality
option in BitChord, tier in LastWave); Qtide has no separate quality setting. The requested
quality is a floor, not a ceiling: the server starts from the highest rung the service has at
or above the request (Kobuz always tries 24-bit/192 kHz first, Tydal lossless and above try
Hi-Res first), steps down only when the account, plan or track refuses, and reports the real
format if it falls back. Deeza and Amazin Music never show a Hi-Res option — those services
have no Hi-Res tier in Qtide (Deeza tops out at FLAC 16-bit/44.1 kHz). The service detail
page shows **Account quality** (what the plan grants) and **Last delivered** (what was really
served, e.g. `24-bit · 192 kHz · FLAC`); the **Logs** screen has a `stream <service>
requested=<tier> delivered="…" label="…"` line for every stream.

| Service | Mochy / BitChord options | LastWave tiers | Served format |
| --- | --- | --- | --- |
| Deeza | `Lossless`, `High`, `Data saver` | `lossless`, `high`, `low` | FLAC (`.flac`) on a HiFi plan; otherwise MP3 320 / 128 (`.mp3`) exactly as granted and sniffed |
| Kobuz | `Hi-Res`, `Lossless` | `hi_res`, `lossless` | FLAC 16/44.1 or Hi-Res 24-bit (`.flac`) |
| Tydal | `Hi-Res`, `Lossless`, `High`, `Data saver` | `atmos`, `hi_res`, `lossless`, `high` | Hi-Res DASH FLAC remuxed to native `.flac`; Dolby Atmos as native `.eac3`; CD FLAC `.flac`; AAC 320 / 96 |
| Appel Music | `Hi-Res`, `Lossless`, `High` | `atmos`, `hi_res`, `lossless`, `high` | Playback `.m4a` MP4/fMP4 wrapper; Lossless ALAC 16-bit, High AAC 256; Atmos E-AC-3 only on Hi-Res when the track has it |
| Amazin Music | `Lossless`, `High`, `Data saver` | `atmos`, `lossless`, `high`, `low` | Lossless: UHD/HD FLAC (`.flac`); High: SD, Data saver: LD; Atmos request: E-AC-3 JOC (`.eac3`) or 360 Reality Audio (`.ac4`), otherwise stereo fallback; real codec/mode reported |

### 7.2 Native downloads

Every cached response carries the real extension, `Content-Type` and
`Content-Disposition: attachment; filename="qtide-<trackId>.<ext>"`, so every app saves one file
with the correct suffix.

- **Deeza / Kobuz / Tydal:** downloads and streams are the same native file: `.flac` for FLAC
  and Hi-Res (Tydal DASH is converted on the phone while streaming), `.eac3` for Tydal Dolby
  Atmos, `.m4a` for AAC, `.mp3` for MP3.
- **Appel Music:** BitChord and Mochy downloads and all playback get the seekable MP4/fMP4
  wrapper (`.m4a`, `audio/mp4`); an explicit LastWave download (`X-LW-Intent: download` or
  `LastWave-Downloader` user agent) gets `.eac3` (`audio/eac3`) for Atmos or `.alac`
  (`audio/mp4`) for ALAC.
- **Amazin Music:** downloads and streams are decrypted from the Widevine L3 DASH stream and
  remuxed to one native file: `.flac` for UHD/HD FLAC, `.eac3` for Dolby Atmos (E-AC-3 JOC),
  `.ac4` for 360 Reality Audio, `.m4a` for AAC fallbacks; playback requests get a playable MP4
  wrapper (`.m4a`, `audio/mp4`, separate `:play` / `:atmos-play` cache entries).
- 30-second previews are never played or saved; a preview response fails the job with
  `preview`.

### 7.3 Explicit / clean versions

Search keeps both explicit and clean editions of a track. **Settings → General → Explicit /
clean versions** sets which one is listed first: **Explicit first** (default), **Clean first**
or **No preference**. Typing a hint in the query (`explicit`, `clean`, `sansürsüz`, `sansürlü`,
`uncensored`) wins over the setting. Markers such as `(Explicit)`, `[Explicit]`, `(Clean)`,
`(Edited)`, `(Censored)`, `(Radio Edit)` and `- Explicit` / `- Clean Version` are recognised,
and twins (same title, main artist and duration ±2 s, or the same ISRC) are kept as separate
rows.

### 7.4 LAN sharing

- **Settings → Server → Advanced → LAN sharing** is **off by default**. Turning it on restarts
  the server on `0.0.0.0`; turning it off returns it to `127.0.0.1`. The `Host` header must be
  a loopback name (`127.0.0.1`, `localhost`) or this device's own LAN IPv4 address; anything
  else gets `400 bad_host`.
- With LAN sharing on, Home shows the LAN address (e.g. `192.168.1.20:8765`) and a copy button.
  Replace `127.0.0.1:8765` in the Mochy, BitChord and LastWave links with that address; the
  path, `/bc/`, `/lw/` prefixes and service slug are unchanged. Desktop BitChord and LastWave
  on the same network can search, play and download.
- **Web links page:** open `http://<lan-ip>:8765/` (for example `http://192.168.1.20:8765/`)
  in a browser on another device on the same network. The small HTML page lists every Mochy,
  BitChord and LastWave link plus the BitChord share codes, built from the address you opened
  it with, each with a **Copy** button. The same page is at `http://127.0.0.1:8765/` on the
  phone (with or without LAN sharing).
- **Security warning:** the links page and the links contain your `pathKey`. Anyone on the
  same network who opens the page or has a link can stream through this phone. Enable LAN
  sharing only on networks you trust; keep it off on public Wi-Fi.

### 7.5 Idle auto-stop and port fallback

- **Settings → Server → Idle auto-stop → Stop server when idle:** the server stops itself,
  removes its notification and stops the foreground service after **30 minutes** without
  requests. Choose 5 / 10 / 15 / 30 / 60 minutes or **Never**.
- Applies with LAN sharing on or off. Active requests, transfers, downloads and the wake lock
  keep it running, and each new request resets the timer. After an automatic stop, start the
  server again from Home (or open a track).
- **Port fallback:** the server tries the configured port first (default `8765`). If it is
  already in use it automatically tries the next ports (`8766`, `8767`, …, 16 attempts) and
  runs on the first one that was free; the notification, Home, Add-ons links and Diagnostics
  show that real port. If all attempts fail the server reports **PortBusy**.
- **Server port:** **Settings → Server → Advanced → Server port** changes the preferred port
  (1024–65535). Saving restarts a running server and updates every link in **Add-ons**; links
  already saved in Mochy/BitChord/LastWave must be re-copied with the new port.

## 8. Post-install checklist

- [ ] Qtide is open, Home shows **Server running** for `127.0.0.1:8765` (or the LAN address
      when LAN sharing is on)
- [ ] The notification shows "Qtide is running"
- [ ] Deeza / Kobuz / Tydal / Appel Music / Amazin Music accounts show as connected
- [ ] **Allow HTTP** is on in Mochy
- [ ] Modules are added in Mochy (**Qtide Deeza**, **Qtide Kobuz**, **Qtide Tydal**,
      **Qtide Appel Music**, **Qtide Amazin Music**)
- [ ] Addons are added in BitChord and LastWave
- [ ] Search + play + seeking work on every service
- [ ] Download works in BitChord (and from LastWave
      [with a download intent](#72-native-downloads))
- [ ] Explicit / clean ordering matches **Settings → General → Explicit / clean versions**
- [ ] **Settings → Server → Idle auto-stop** is set as you want (30 minutes by default)
- [ ] **Settings → Server → Advanced → Server port** is the port you want (default 8765;
      fallback ports 8766+ are used automatically when it is busy)
- [ ] If LAN sharing is on: links use the LAN address, `http://<lan-ip>:8765/` lists the links,
      and desktop BitChord/LastWave work
- [ ] Diagnostics → **Copy report** (copy icon in the Results header) can produce a report for
      support when needed
