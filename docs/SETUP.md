# Qtide Setup Guide

This guide walks through a clean install from start to finish: the Qtide app, your accounts, and
the links for Mochy, BitChord and LastWave.

## 1. Installing the Qtide app

1. Download `app-release.apk` from the [Releases](https://github.com/ggottes/qtide/releases) page
   or copy it to your phone (USB, cloud drive, e-mail, etc.).
2. Tap the APK in the Files app. If this is your first sideload, allow **Install unknown apps**
   for the app you are opening it with.
3. **Install** → **Open**.

If the phone is connected (optional): `adb install -r app\build\outputs\apk\release\app-release.apk`

## 2. Onboarding

The wizard starts with language selection (**English** by default, **Türkçe** available) and then
walks through apps, services, sign-in, permissions and a summary. A progress line and
`Step n of 6` / `Step n of 7` counter sit at the top; **Back** / **Next** are at the bottom and
moves you through the steps in order. You can use **Skip for now** to skip optional steps, and you
can finish without signing in to any account.

1. **Language** → choose **English** or **Türkçe** → **Next**.
2. **Welcome** → read the short summary → **Get started**.
3. **Apps**: installed **Mochy**, **BitChord** and **LastWave** appear with their icons under
   "Installed" and are preselected; you can pick only the ones you use. Apps that are not
   installed appear under "Not installed" and can still be selected. Tap **Scan again** after
   installing an app. → **Next**.
4. **Services**: choose which of **Deezer**, **Qobuz** and **Tidal** you will use. Accounts that
   are already connected are preselected. → **Next**.
5. **Sign-in**: the selected services open in order; each sign-in screen shows how many are left
   and has **Skip for now**. After a successful sign-in the account is saved and verified, and
   the next service opens.
6. **Permissions**: **Grant notification permission** (Android 13+, shows "Qtide is running"
   while the server runs) and **Open battery settings** → set Qtide to "Unrestricted" / "Not
   optimized" (recommended for long background playback). Both are optional; statuses update
   live. → **Next**.
7. **Summary**: review your choices → **Start server and finish**. Qtide starts the server and
   waits up to 3 seconds for **Running**. If port 8765 is busy, an error occurs or it times out,
   **Try again** and **Finish anyway** are offered.
8. The Home screen should show **Server running** for `127.0.0.1:8765`. The notification is titled
   "Qtide is running" with the static line "127.0.0.1:8765 · Serving your apps" and only
   **Restart** and **Stop** actions.
9. If the server is off, start it with **Start server** on Home; while running, the server
   actions are available. Settings has **Start when the app opens** (on by default) and
   the experimental **Start on device boot** option. **Settings → Help & troubleshooting** has
   searchable answers for common issues and copies a masked diagnostics report.

To reopen onboarding later: **Settings → Advanced → Show onboarding again**. Existing choices
are pre-filled; finishing does not restart a running server and never deletes accounts.

## 3. Account sign-ins

Open the **Services** tab and choose **Sign in** on the service you want to connect. Sign-in
screens are blocked from screenshots and screen recording with `FLAG_SECURE`.

### 3.1 Deezer

1. **Services → Deezer → Sign in**.
2. Enter your e-mail and password → **Sign in**. The password is never stored anywhere; only the
   session key (ARL) is stored encrypted on the device.
3. You should see "Connected · <account> · <plan> · <country>".
4. If two or three attempts fail (e.g. 2FA/captcha), the app suggests the **Advanced: sign in
   with ARL** section: on a computer go to `deezer.com` → F12 → Application → Cookies → copy
   the `arl` value and paste it → **Save with ARL**. You can also use **Sign in on deezer.com
   instead** to complete verification in Deezer's own page.
5. If your plan is not HiFi, the server falls back to MP3 quality. 30-second previews are never
   used.

### 3.2 Qobuz

1. **Services → Qobuz → Sign in**.
2. Use the embedded **Sign in with Qobuz** view; sign-in happens on Qobuz's own page. Only
   `qobuz.com` HTTPS pages are allowed; the token is captured automatically when the callback
   URL is caught. Qtide never sees your password.
3. If Qobuz shows an "at least 1024 pixels wide" warning or the embedded view does not open,
   sign in to Qobuz in your browser, copy your `X-User-Auth-Token` from the web player's network
   requests, paste it into the **Qobuz user token** field in Qtide's advanced section → **Save**.
4. In the advanced section you can optionally enter your own `app id:secret` pair; if left blank
   the fixed app pair is used.

### 3.3 Tidal

1. **Services → Tidal → Sign in**.
2. **Get Tidal code** → a large code appears on screen → **Open Tidal** (or go to
   `link.tidal.com` in a browser) → confirm the code.
3. Qtide polls for confirmation; sign-in completes automatically after confirmation.
4. If the code expires, **Get new code**. You can also paste a refresh token from the advanced
   section.

## 4. Mochy setup (Mochy is not modified)

1. Mochy → **Settings → Security & privacy → Allow HTTP** → turn it on.
2. Open the **Connections** tab in Qtide; with target **Mochy** selected, copy the service's
   **Mochy link** (`http://127.0.0.1:8765/<K>/deezer`, `.../qobuz`, `.../tidal`).
3. Mochy → **Settings → Modules → Add a module** → paste the link. Mochy fetches
   `manifest.json` itself; the module is added as **Qtide Deezer**, **Qtide Qobuz** or
   **Qtide Tidal**.
4. Open the module, pick the quality chip (e.g. `Lossless`, `Hi-Res`, `High`, `Data saver`),
   search for a track → play. The first FLAC is prepared within a few seconds; seeking works.
5. Repeat steps 2–4 for Qobuz and Tidal.

## 5. BitChord setup

1. In the **Connections** tab of Qtide select target **BitChord**; copy the service's
   **BitChord link** (`http://127.0.0.1:8765/<K>/bc/deezer`, `.../bc/qobuz`, `.../bc/tidal`) or
   the **Share code**.
2. BitChord → **Settings → Sources → Add an addon** → paste the link/code you copied.
3. BitChord runs a health check on the source; a `Qtide Deezer` row appears.
4. Choose the source's quality option: `Lossless (FLAC where available)` (recommended),
   `High (MP3 320)`, `Data saver (MP3 128)`.
5. Search → play. To download: track menu → **Download** (quality selection) → the file lands
   in BitChord's download folder.
6. Repeat the same steps for Qobuz and Tidal (`.../bc/qobuz`, `.../bc/tidal`).

### BitChord authentication (experimental)

Settings → Advanced → **BitChord authentication (experimental)** is off by default. When on,
`/bc/...` search/stream requests verify the signature headers BitChord sends (Ed25519 JWT +
P-256 proof); Mochy and LastWave links are unaffected. If your BitChord version does not send
these headers on loopback requests, keep the flag off. The **BitChord auth test** line in
Diagnostics checks the `bitchordAuth` field in the manifest and whether the unauthenticated
request returns 401/200.

## 6. LastWave setup

1. In the **Connections** tab of Qtide select target **LastWave**; copy the service's
   **LastWave link** (`http://127.0.0.1:8765/<K>/lw/deezer`, `.../lw/qobuz`, `.../lw/tidal`).
2. LastWave does not need any special network permission: its security config already allows
   cleartext loopback (`127.0.0.1` / `localhost`).
3. **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → add the link.
   **Desktop:** LastWave → **Settings → Sources → Add addon** → paste the link.
4. LastWave requests `manifest.json`, `search` and `stream` from Qtide; quality values map to
   `atmos`, `hi_res`, `lossless` and `high`.
5. Search → play. Repeat the steps for Qobuz and Tidal (`.../lw/qobuz`, `.../lw/tidal`).

## 7. Post-install checklist

- [ ] Qtide is open, Home shows **Running · 127.0.0.1:8765**
- [ ] The notification shows "Qtide is running"
- [ ] Deezer / Qobuz / Tidal accounts are "Connected"
- [ ] **Allow HTTP** is on in Mochy
- [ ] Modules are added in Mochy (**Qtide Deezer**, **Qtide Qobuz**, **Qtide Tidal**)
- [ ] Addons are added in BitChord and LastWave
- [ ] Search + play + seeking work on every service
- [ ] Download works in BitChord
- [ ] Diagnostics → **Copy report** can produce a report for support when needed
