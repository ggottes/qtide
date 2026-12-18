# Qtide Setup Guide

This guide walks through a clean install from start to finish: the Qtide app, accounts, Mochy
links, BitChord addons and cleaning up old modules.

## 1. Installing the Qtide app

1. Copy `app-release.apk` to your phone (to the `Download` folder via USB, Google Drive, e-mail
   to yourself, WhatsApp, etc.).
2. Tap the APK in the Files app. If this is your first install, enable **Settings → Allow from
   unknown sources** (or "Allow from this source").
3. **Install** → **Open**.

If the phone is connected (optional): `adb install -r app\build\outputs\apk\release\app-release.apk`

## 2. Onboarding

The wizard has 6 steps; a step counter and progress line are at the top, **Back** / next buttons
at the bottom. Steps can be skipped with **Skip for now**; you can finish without signing in to
any account.

1. **Welcome** → you can read the privacy note (in-app summary) → **Get started**.
2. **Apps**: installed **Mochy** and **BitChord** appear with their real icons under
   "Installed" and are preselected; you can pick only one or deselect them. Apps that are not
   installed appear under "Not installed". If you installed the app later, tap **Scan again**
   (the list also rescans when you return to the screen). → **Next** (or **Skip for now**).
3. **Services**: multi-select which of Deezer, Qobuz, Tidal you will use; accounts that were
   already connected come preselected with a "Connected" badge. → **Next**.
4. **Sign-in**: the selected services open in order; each sign-in screen has a
   "Sign-in 1/2 · Deezer" row and **Skip for now**. After a successful sign-in the account is
   verified as saved and the next service is opened; when all are done, the permissions step
   follows.
5. **Permissions**: **Grant notification permission** (Android 13+, shows "Qtide is running" in
   the notification while the server runs) and **Open battery settings** → set Qtide to
   "Unrestricted" / "Not optimized" (recommended for long background playback). Statuses update
   live; both are optional. → **Next**.
6. **Summary**: shows an overview of your choices. **Start server and finish** starts the server
   and waits up to 3 seconds for **Running**. If port 8765 is busy, an error occurs or it times
   out, **Try again** and **Finish anyway** are offered.
7. The Home screen should show **Running · 127.0.0.1:8765**. The notification shows "Qtide is
   running · 127.0.0.1:8765 · Serving Mochy and BitChord".
8. If the server is off, start it with **Start server** on the Home screen; while running,
   **Stop** and the menu with **Restart / Diagnostics / Server settings** are available.
   Settings has **Start when the app opens** (on by default) and the experimental **Start on
   device boot** options.

To reopen onboarding later: **Settings → Advanced → Show onboarding again**. Existing choices
are pre-filled; **Save and finish** does not restart a running server and never deletes
accounts.

## 3. Account sign-ins

Go to the sign-in screen from the service row on **Home** (**Sign in** if not signed in) or
from the relevant service detail. Sign-in screens are blocked from screenshots and screen
recording with `FLAG_SECURE`.

### 3.1 Deezer

1. Service row on Home → **Sign in**.
2. Enter your e-mail and password → **Sign in**. The password is never stored anywhere; only the
   session key (ARL) is stored encrypted on the device.
3. You should see "Connected · <account> · <plan> · <country>".
4. If two or three attempts fail (e.g. 2FA/captcha), the app suggests the **Advanced: sign in
   with ARL** section: on a computer go to `deezer.com` → F12 → Application → Cookies → copy
   the `arl` value and paste it → **Save with ARL**.
5. If your plan is not HiFi, the server falls back to MP3 quality. 30-second previews are never
   used.

### 3.2 Qobuz

1. Service row on Home → **Sign in**.
2. Use the embedded **Sign in with Qobuz** view; sign-in happens on Qobuz's own page. Only
   `qobuz.com` HTTPS pages are allowed; the token is captured automatically when the callback
   URL is caught.
3. If you get an "at least 1024 pixels wide" warning or the embedded view does not open:
   **Open in browser** → `https://ggottes.github.io/qtide/qobuz.html` → sign in to Qobuz → copy
   the token shown on the page, paste it into the **Qobuz user token** field in Qtide → **Save**.
4. In the advanced section you can optionally enter your own `app id:secret` pair; if left blank
   the fixed app pair is used.

### 3.3 Tidal

1. Service row on Home → **Sign in**.
2. **Get Tidal code** → a large code appears on screen → **Open Tidal** (or go to
   `link.tidal.com` in a browser) → confirm the code.
3. Qtide polls for confirmation; sign-in completes automatically after confirmation.
4. If the code expires, **Get new code**. You can also paste a refresh token from the advanced
   section.

## 4. Mochy setup (Mochy is not modified)

1. Mochy → **Settings → Security & privacy → Allow HTTP** → turn it on.
2. If old **Qtide Deezer / Qtide Qobuz / Qtide Tidal** zip (code) modules are installed:
   Mochy → **Settings → Modules** → the module → remove it. These zips are not used in the new
   architecture.
3. Open the **Connections** tab in Qtide; with target **Mochy** selected, copy the service's
   **Mochy link** (`http://127.0.0.1:8765/<K>/deezer`, `.../qobuz`, `.../tidal`).
4. Mochy → **Settings → Modules → Add a module** → paste the link. Mochy fetches
   `manifest.json` itself; the module is added as **Qtide Deezer**, **Qtide Qobuz** or
   **Qtide Tidal**.
5. Open the module, pick the quality chip (e.g. `Lossless`, `Hi-Res`, `High`, `Data saver`),
   search for a track → play. The first FLAC is prepared within a few seconds; seeking works.
6. Repeat steps 3–5 for Qobuz and Tidal.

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
P-256 proof); Mochy links are unaffected. If your real BitChord version does not send these
headers on loopback requests, keep the flag off. The **BitChord auth test** line in the
Diagnostics screen checks the `bitchordAuth` field in the manifest and whether the
unauthenticated request returns 401/200.

## 6. Cleaning up old modules and rollback

- Old zip modules (`Qtide Deezer/Qobuz/Tidal` code modules) are removed from Mochy; only the web
  modules added from a link remain.
- If you want to keep them in an archive you do not need to delete the files; they have no
  effect unless installed in Mochy. If the new architecture cannot be used, the old zip can be
  reinstalled (but the old module works within 10 MB / HTTPS limits and cannot play 25 MB FLAC).

## 7. Post-install checklist

- [ ] Qtide is open, Home shows **Running · 127.0.0.1:8765**
- [ ] The notification shows "Qtide is running"
- [ ] Deezer / Qobuz / Tidal accounts are "Connected"
- [ ] **Allow HTTP** is on in Mochy and old zip modules are removed
- [ ] 3 modules (`Qtide Deezer`, `Qtide Qobuz`, `Qtide Tidal`) are added in Mochy
- [ ] 3 addons are added in BitChord
- [ ] Search + play + seeking work on every service
- [ ] Download works in BitChord
- [ ] Diagnostics → **Copy report** can produce a report for support when needed
