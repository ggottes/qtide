# Qtide Troubleshooting

## Server and connection

### "Port 8765 is in use by another app" (PortBusy)
- If the configured port (default 8765) is already taken, Qtide now moves to the next free
  port automatically (`8766`, `8767`, … up to 16 tries). The notification, Home, the
  **Add-ons** links and Diagnostics show the port that was really bound, and the app log has a
  `server moved to <port>` note. Use the links with that port (copy them again from
  **Add-ons**).
- **PortBusy** only appears when every one of those ports is taken too. Close the app holding
  them (or restart the phone) and start the server again in Qtide.
- To prefer a different port, set **Settings → Server → Advanced → Server port**
  (1024–65535). Saving restarts a running server; links saved earlier in Mochy, BitChord or
  LastWave must be copied again with the new port.

### Server off / "Server stopped"
- Tap **Start server** on the server card on Home. The notification should show "Qtide is
  running".
- The server stops by itself after the **Stop server when idle** timeout (default 30 minutes,
  with LAN sharing on or off) and the notification disappears: just start it again or open the
  track (active requests, transfers, downloads and the wake lock keep it running, and each new
  request resets the timer). Set it to **Never** under **Settings → Server → Idle auto-stop →
  Stop server when idle** if you want it always on.
- Make sure **Settings → Server → Start when the app opens** is on. If the server does not
  start by itself after a phone restart (experimental feature), opening Qtide once is enough.
- If battery optimization restricts Qtide: **Settings → About → Show setup wizard again** →
  repeat **Open battery settings** on the Permissions step, or System Settings → Battery →
  Qtide → Unrestricted.
- If the title or content sits under the system bar/notification panel: fully close and reopen
  the app; if the problem persists, note a screenshot (all screens are laid out inside safe
  areas by `QtideScaffold`).
- If the connection drops during long background playback: open Qtide and check that the server
  is **Running**; restart the track.

### LAN sharing: desktop BitChord / LastWave cannot connect
- Turn on **Settings → Server → Advanced → LAN sharing**. The server restarts, binds `0.0.0.0`
  and Home shows the LAN address (e.g. `192.168.1.20:8765`); links built while it is off use
  `127.0.0.1:8765`, which only works on the phone itself. Copy the links again with LAN sharing
  already on, or replace `127.0.0.1:8765` with the address on Home (the `/<K>/`, `/bc/` and
  `/lw/` parts stay the same).
- **Easiest way to get the links on another device:** open `http://<lan-ip>:8765/` in its
  browser (for example `http://192.168.1.20:8765/`). That HTML page lists every Mochy, BitChord
  and LastWave link plus the BitChord share codes, built from the address you opened it with,
  each with a **Copy** button. If the page does not open, the device is not on the same network
  or LAN sharing is still off.
- The other device must be on the same Wi‑Fi/Ethernet network (guest Wi‑Fi and AP/client
  isolation block device-to-device traffic), and the phone's IP must match the address shown on
  Home — after reconnecting to Wi‑Fi re-copy the link.
- A request with another `Host` header (a different hostname, IP or port) is rejected with
  `400 bad_host`; requests carrying a wrong or old `<K>` get `404`.
- The address disappears or the server stopped: the idle auto-stop (30 minutes by default) may
  have stopped the server. Start it again from Home; active playback/downloads keep it alive.
- Home shows a warning when LAN sharing is on: the links page and the links include the
  `pathKey`, so anyone on the same network who opens the page or has a link can stream through
  this phone. Keep LAN sharing off on public networks and turn it off when you no longer need
  it.

### Mochy module does not open / "could not connect"
1. Is Qtide open and the server **Running**?
2. Is Mochy → **Settings → Security & privacy → Allow HTTP** on? (If off, Mochy cannot connect
   to `http://127.0.0.1:8765/...`.)
3. Is the link correct? It must look like `http://127.0.0.1:8765/<K>/deezer` and end with one
   of `/deezer`, `/qobuz`, `/tidal`, `/apple` or `/amazon` (with LAN sharing on,
   `http://<lan-ip>:8765/<K>/deezer`; if the server fell back to another port, use the port
   shown on Home and in **Add-ons**; Mochy on the same phone keeps working with the LAN
   address too). Open Qtide's **Add-ons**
   tab, expand the service and copy the **Mochy link** box.
4. Check Diagnostics → the relevant service tests (search/stream/Range) and the **Recent
   errors** list.

### LastWave addon does not connect
- The link must use the `/lw/` prefix: `http://127.0.0.1:8765/<K>/lw/deezer` (same for `qobuz`,
  `tidal`, `apple` and `amazon`). The Mochy link (`.../<K>/deezer`) and the BitChord link
  (`.../<K>/bc/deezer`) are different and will not work in LastWave.
- On Android use **Provider Modules → Addon URL → Test connection**; on desktop use
  **Settings → Sources → Add addon**. Desktop LastWave needs LAN sharing on and the LAN address
  in the link (see [LAN sharing](#lan-sharing-desktop-bitchord--lastwave-cannot-connect)).
- LastWave accepts loopback HTTP; if the connection still fails, check that Qtide's server is
  **Running** and copy the link again (see [Unknown pathKey / 404](#unknown-pathkey--404)).

### Unknown `pathKey` / 404
- The `<K>` may have changed while copying the link, or app data may have been cleared
  (`pathKey` is regenerated after a reinstall). Copy the link from Qtide's **Add-ons** tab
  again and update the module/addon in Mochy, BitChord or LastWave.

## Accounts

### Deezer sign-in fails
The sign-in screen shows what happened on every error and at which stage it stopped; the
**Stage / Code** line under the message is enough for support (it contains no secrets).

| Shown on screen | Meaning / what to do |
| --- | --- |
| "Incorrect email or password." (Code 160) | Wrong e-mail or password. Check the password with the eye icon and re-enter it; after 3 password failures the ARL path is suggested. |
| "Deezer refused the sign-in (code 150)." | Deezer refused this client form (hash/aid mismatch). Use **Sign in with Deezer** on the in-app page, or **Other methods → Sign in with ARL**. |
| "Deezer asked for verification (captcha)…" | Deezer bot protection is active. Use **Sign in with Deezer** (in-app login page) or **Other methods → Sign in with ARL**. |
| "Could not reach the Deezer sign-in server (connect.deezer.com)…" | The network/private DNS is blocking `connect.deezer.com`. Use **Sign in with Deezer** or an ARL instead. |
| "Deezer saw too many attempts…" (Code 429) | Wait a few minutes and try again. |
| "Deezer sign-in timed out…" | The connection is slow; try again or use **Sign in with Deezer**. |

- **Sign in with Deezer** (main path): Deezer's own login page opens in the in-app browser;
  you complete e-mail/password, captcha and two-step verification on the page. When sign-in
  finishes, the session is captured and verified automatically. Social sign-in with
  Google/Apple/Facebook may not work in this view; use the ARL method for those accounts.
  Deezer cookies are deleted from the device when you leave the page.
- **Other methods → Sign in with email and password**: only the session key (ARL) is stored
  encrypted on the device; the password is never stored or logged.
- **Other methods → Sign in with ARL**: on a computer go to `deezer.com` → F12 → Application →
  Cookies → copy the `arl` value and paste it.
- If it says "Sign-in required again": Services → Deezer → **Sign in** (or sign in with a new
  ARL).
- If the plan is not HiFi, MP3 is returned instead of FLAC; this is not an error.
- 30-second previews are never used; a preview response is reported as an error.
- `account` logs contain only `deezer login: stage=… result=failed code=…` lines; e-mail,
  password, hash, `sid`, token or ARL are never written to logs.

### Qobuz: login page does not open / token errors
- The main path is **Sign in with Qobuz**: Qobuz's own login page opens in the in-app browser
  and the session is captured when sign-in finishes. If the page does not open or Qobuz shows
  a warning, use the token method:
- Sign in to Qobuz in your phone's or computer's browser, open the web player's developer tools
  → Network, copy the `X-User-Auth-Token` request header value, then open **Other methods →
  Paste token** and paste it into the **Qobuz user token** field → **Save**.
- If it says "Qobuz did not accept this token", copy the token again (make sure it is complete
  and has no trailing newline).

### Tidal code expired / confirmation page did not open
- Tap **Get new code**. Enter the code at `link.tidal.com` and confirm it; Qtide checks for
  confirmation itself. The code must be used within a few minutes.
- After confirming, wait a few seconds; "Waiting for approval" disappears and the account
  becomes connected.
- Alternative: open **Other methods → Paste refresh token** and paste a refresh token.

### Apple Music sign-in fails / asks for a code
Apple Music signs in inside the app (no browser or WebView). Enter your Apple ID e-mail and
password; when Apple asks, a 6-digit **Verification code** field appears. The password and code
are sent only to Apple through the embedded Hiro runtime and are never stored or logged.

| Shown on screen | Meaning / what to do |
| --- | --- |
| "Apple did not accept this Apple ID or password." | Check the Apple ID and password. If 2FA is on, make sure the app is allowed to prompt for a code. |
| "Enter the 6-digit verification code." / "Apple did not accept the verification code." | Enter the 6 digits from the trusted Apple device before they expire; tap **Verify code** again to request a new code. |
| "This Apple ID already has too many devices signed in." | Apple's 10-device limit is reached. Open **Services → Apple Music → Apple devices** and remove an old device, then try again. |
| "Could not reach Apple." | Check the internet connection; captive portals and private DNS can block Apple's sign-in endpoints. |
| "Could not save the session on this device." | Free some storage and try again. |

- A successful sign-in stores only the account label, region and plan summary in Qtide
  settings. Hiro's session stays in the app's private `filesDir/apple_state/` folder and is
  excluded from `.qtidebak` backups. After restoring a backup, sign in to Apple Music again.
- **Sign out** on the Apple Music service page clears the saved session files and cached tokens
  but keeps this phone's local device identity (`device.json`), so signing in again reuses the
  same Apple device slot instead of using a new one. The next search or stream returns
  `signed_out` until you sign in again.

### Apple Music playback or download fails: device limit reached (3058)
- When Apple reports that the account has no free device slot, playback and downloads fail with
  `device_limit` (HTTP 502; the error body carries only the code) instead of a generic upstream
  error. Apple allows up to 10 devices per Apple ID for playback and downloads.
- Open **Services → Apple Music → Apple devices** to see the devices linked to the account.
  Remove a device you no longer use to free a slot; every removal asks for confirmation. This
  phone (marked **This device**) and devices still in Apple's removal cooldown (shown with the
  remaining days) have no Remove action. Qtide never shows device identifiers.
- If the screen says Apple requires a fresh sign-in, or removal fails with `reauth` / Apple
  5008: sign out and sign in again, then retry right away.
- If the device cannot be removed from Qtide, manage the same list in Apple's own apps (Apple
  Music or Apple TV app on a Mac, or Settings on an iPhone/iPad) as described in Apple Support
  118412, then retry playback.

### Apple Music search empty / stream fails / quality lower than expected
- "Sign-in required again" or a 404 `signed_out`: open **Services → Apple Music → Sign in**.
  Sessions can expire or be invalidated by Apple.
- Hi-Res falls back to Lossless or AAC when the track or your Apple Music subscription does not
  offer a higher tier — this is not an error. Lossless always asks for ALAC where available;
  High returns AAC 256.
- Dolby Atmos (E-AC-3) is used only on the **Hi-Res** tier, and only for tracks that carry an
  Atmos variant; **Lossless** and **High** ignore the Atmos hint.
- Apple Music links use `/apple` (`.../<K>/apple`, `.../<K>/bc/apple`, `.../<K>/lw/apple`).
  The first play or download of a track can take a few seconds while Hiro resolves it.
- Apple Music support needs a **64-bit device** (`arm64-v8a` or `x86_64`). Builds with the
  embedded Python runtime cannot be installed on 32-bit phones.
- If the server error is `device_limit` (3058), see
  [Apple Music playback or download fails: device limit reached (3058)](#apple-music-playback-or-download-fails-device-limit-reached-3058).

### Amazon Music sign-in fails / login page does not finish
- On **Services → Amazon Music → Sign in**, pick the **Marketplace** (the Amazon Music
  country your account uses), then **Continue with Amazon**. Amazon's own login page opens in
  the in-app browser; Qtide never sees your password.
- Complete the sign-in and any verification step. When Amazon returns to
  `/ap/maplanding?...openid.oa2.authorization_code=...`, the one-time code is captured and
  exchanged for device credentials automatically. If you land on the Amazon Music home page
  instead, go back once or start the sign-in again.
- Only Amazon marketplace hosts and their asset/CDN hosts over HTTPS are allowed in that
  browser; other links open in your normal browser.
- The session is stored encrypted on the device only (`amazon.credentials`). One Amazon
  account can be active at a time; **Sign out** deletes it. After restoring a `.qtidebak`
  backup, the session is rebuilt on first use.
- "Could not sign in with Amazon" messages mean: wrong/unavailable marketplace → choose
  another one; authorization expired or rejected → start again; unreachable → check the
  internet connection; storage failure → free some space and retry.

### Amazon Music playback or download fails
- Amazon Music streams are Widevine L3 DASH streams; the license is exchanged on the phone
  with the embedded L3 device blob and the CENC segments are decrypted and remuxed to one
  native file on-device.
- If Amazon's license service reports a device limit or a blocked device, remove an old
  device from your Amazon Music account and sign in again. A revoked embedded L3 blob makes
  license exchanges fail until a Qtide update ships a new one.
- **Lossless** maps to UHD/HD FLAC, **High** to SD and **Data saver** to LD; an Atmos request
  asks for `SPATIAL_ATMOS` (Dolby Atmos E-AC-3 JOC or 360 Reality Audio) and falls back to
  stereo when the track or your plan has no spatial version. The codec, mode and label
  reported are the real ones.
- Downloads are single native files: `.flac` (UHD/HD FLAC), `.eac3` (Dolby Atmos), `.ac4`
  (360 Reality Audio), `.m4a` (AAC fallback). Playback uses a playable MP4 wrapper (`.m4a`,
  `audio/mp4`).
- Amazon Music links use `/amazon` (`.../<K>/amazon`, `.../<K>/bc/amazon`,
  `.../<K>/lw/amazon`) and need a **64-bit device** (`arm64-v8a` or `x86_64`).

### Account is not connected / "Sign-in required again"
- On the service page choose **Sign in**, or **Sign out** and repeat the sign-in.
- Run **Verify account** on the service page; check Diagnostics → the relevant service tests
  and the **Recent errors** list (contains no secrets). Apple Music and Amazon Music have no
  Diagnostics row; use **Verify account** and the service page status instead.

## BitChord

### "Outdated addon"
- BitChord shows this note when it considers the addon manifest (or verification format) too
  old. Upgrade Qtide to the current version, remove the addon and add it again with the current
  link/share code from Qtide.
- The manifest cache can be kept for up to 10 minutes; adding the addon again bypasses the
  cache.
- **Settings → Server → Advanced → BitChord authentication (experimental)** should only be
  enabled if your BitChord version sends signature headers. The Diagnostics → **BitChord auth
  test** line shows what is going on: the manifest `bitchordAuth` field and the unauthenticated
  search request are expected to return 200 (flag off) or 401 `missing` (flag on).

### BitChord search finds nothing / does not play
- Is the BitChord link in the form `.../<K>/bc/deezer`? (The Mochy link is `.../<K>/deezer`;
  the BitChord addon does not work without `/bc`.) With LAN sharing on and BitChord on a
  desktop, the link must use the phone's LAN address instead of `127.0.0.1:8765` (see
  [LAN sharing](#lan-sharing-desktop-bitchord--lastwave-cannot-connect)).
- Is the server **Running**? An old `.../bc/...` link stops working when `pathKey` changes; add
  it again from the **Add-ons** tab.

### Quality stays low / "Upgrading quality" disappears without an upgrade
- The quality chip is a floor, not a ceiling: Qtide always requests the highest rung the
  service has at or above it (Qobuz 24-bit/192 kHz first, Tidal Hi-Res first for lossless and
  above) and only steps down when the account, plan or the track's licence refuses. Deezer
  has no Hi-Res tier (top rung: FLAC 16-bit/44.1 kHz) and Qtide's Deezer link never offers a
  Hi-Res option; if a third-party module still shows "Hi-Res" for Deezer, that is the old
  module's setting, not Qtide — the server clamps the request to Deezer's highest real rung.
- Open the service's detail page: **Account quality** shows what the signed-in plan grants
  and **Last delivered** shows what Qtide really served last (e.g. `24-bit · 192 kHz · FLAC`
  or `16-bit · 44.1 kHz · FLAC`). If the last delivered stream is lower than the account
  quality, the track itself is only available at that quality (plan, region or rights).
- Qtide serves the real format the service grants. Open **Logs** and find the `stream
  <service> requested=<tier> delivered="…" label="…"` line (one per stream) and the fill line
  `cache <service> track=<id> quality=…` (written once per cache fill):
  - `file codec=flac mime=audio/flac label=CD · FLAC bytes=…` means Qtide delivered FLAC.
    If BitChord still does not upgrade, the client's audition rejected it (length, decoder MIME
    or buffer coverage); the BitChord log line `upgrade dropped before it was heard:` or
    `upgrade timeout for … waitingFor=…` says which check failed.
  - `file codec=mp3 … label=MP3 320`, `blob …` or a note like `the licence granted FLAC but
    the file is MP3 320`: the service itself granted a lower format or served different bytes.
    Qtide labels the result honestly (label, MIME, extension) instead of faking FLAC; there is
    nothing to upgrade to for that account, region or track.
  - `failed ServiceException: stream_unavailable` / `upstream_error` and a note like
    `Deezer refused a full file: …`: the licence call refused every step (plan, region or
    rights); the note carries the non-secret reason.
- A track shorter than about 12 seconds cannot fill the client's 12-second upgrade prebuffer,
  and a very slow connection can miss BitChord's 25-second audition window.
- The replacement's duration must be within BitChord's length tolerance of the track being
  played; a different master or cut is rejected by the client on purpose.

### Explicit or clean version is listed first (or missing)
- Search keeps both editions and orders them by **Settings → General → Explicit / clean
  versions**: **Explicit first** (default), **Clean first** or **No preference**.
- Typing `explicit`, `clean`, `sansürsüz`, `sansürlü` or `uncensored` in the search query
  overrides the setting for that search. Markers like `(Explicit)`, `(Clean)`, `(Edited)`,
  `(Censored)`, `(Radio Edit)`, `- Explicit` and `- Clean Version` are stripped from the
  upstream query and from the title comparison.
- Explicit and clean twins are matched by title, main artist and duration ±2 s (or a shared
  ISRC); if a service returns an edition with a different title or no edition marker, only
  that edition exists in the results.

### Download fails
- Check the internet connection; the operation is retried automatically once. If disk space is
  low, free some up; **Settings → Data → Clear cache** makes room.
- Deezer downloads keep memory usage low even for big FLAC files; if the operation cannot finish
  in 120 seconds it returns "busy" (503) and can be retried afterwards.

### Downloaded file has the wrong extension or format
- Every cached file is served with the real extension and `Content-Type`:
  `.flac` for Deezer/Qobuz/Tidal FLAC and Hi-Res (Tidal DASH is assembled into one native FLAC)
  and Amazon Music UHD/HD FLAC, `.eac3` for Tidal, Amazon Music and LastWave-download Apple
  Dolby Atmos, `.ac4` for Amazon Music 360 Reality Audio, `.alac` for LastWave-download Apple
  ALAC, `.m4a` for AAC / Apple and Amazon playback, `.mp3` for MP3.
- Apple Music playback (and BitChord/Mochy downloads) use the seekable MP4/fMP4 `.m4a`
  wrapper; only an explicit LastWave download (`X-LW-Intent: download` or
  `LastWave-Downloader` user agent) receives native `.eac3` / `.alac`. Amazon Music playback
  gets a playable MP4 wrapper (`.m4a`, `audio/mp4`); downloads get the native file.
- A FLAC request that arrives as MP3 bytes is reported and saved as MP3 (`.mp3`), never as a
  broken `.flac`; the `cache …` line in **Logs** shows what was delivered.

## Playback and performance

### Track stalls / stops in the middle
- Tidal DASH tracks are converted on the phone into a single native file (`.flac` or `.eac3`)
  before playback and download; the first play or download can take a few seconds on long
  tracks while that conversion finishes, then seeking works normally. If long tracks stall,
  restart the track.
- If the server is busy (e.g. several downloads + playback at once) a request may return 503
  `busy`; it recovers on its own after a few seconds.
- If playback stops while the screen is locked, check the battery optimization exemption and the
  notification permission.

### Cache is full / I want to free space
- **Settings → Data → Storage**: shows the limit in MB, file count and used space. When the
  limit is exceeded, the oldest unused files are deleted.
- **Clear cache** deletes all downloaded audio; the track is downloaded again on the next
  playback.

### Tidal "Hi-Res" track drops to CD
- If your account does not support Hi-Res or the track is not Hi-Res, the server uses the
  highest supported step (CD FLAC or AAC). This is not an error. The service detail page's
  **Last delivered** row shows the exact format that was served.

### App killed in the background / server stops after the screen turns off
- Qtide's server is a foreground service with an ongoing notification. Opening the app,
  starting the server or streaming marks it as "should run": if the system kills the process,
  Android's sticky restart brings the service back, a 15-minute watchdog alarm
  (`AlarmManager.setAndAllowWhileIdle`, no exact-alarm permission needed) checks it again even
  in Doze, and the server comes back after a reboot or an app update. An explicit **Stop** or
  the idle auto-stop clears that flag, so Qtide does not fight your choice.
- Many phone makers (Vivo Funtouch/OriginOS, Xiaomi MIUI/HyperOS, Oppo/Realme/OnePlus,
  Huawei/Honor, Samsung, Meizu, Asus) also run their own battery/saver that ignores Android's
  rules and kills or freezes background apps. Home and **Settings → Server** show a **Battery
  protection** card until it is done: allow Qtide under battery optimization, allow it in the
  manufacturer's autostart/background list (the card opens the right screen when it knows
  your phone brand), keep notifications on, then tap **Done**. The tick is tied to the build
  fingerprint and comes back after a system update, because updates reset those whitelists.
- If the server still disappears, open **Diagnostics → System & background**: it shows the
  battery exemption and notification state, the device's free memory and the app's heap, and
  on Android 11+ the last process exit reasons (`LOW_MEMORY`, `EXCESSIVE_RESOURCE_USAGE`,
  `FREEZER`, `SIGNALED`, `USER_STOPPED`, `CRASH`...) with time, PSS/RSS memory and status.
  `LOW_MEMORY` / `EXCESSIVE_RESOURCE_USAGE` with an OEM device usually means the maker's
  battery manager killed it — complete the Battery protection card and lock the app in the
  recent-apps screen if your ROM offers that. The same lines are included in the shared
  support report.

### Apple Music track drops to Lossless or AAC
- See [Apple Music search empty / stream fails / quality lower than expected](#apple-music-search-empty--stream-fails--quality-lower-than-expected):
  the highest variant comes from the track and your own subscription; Atmos applies only on the
  Hi-Res tier.

## App and onboarding

### An app shows as "Not installed" in onboarding
- Tap **Scan again**; the list also rescans automatically when you return from the system
  settings. Qtide only queries the Mochy, BitChord and LastWave package names with `<queries>`
  (no full app list is requested).
- If the app still does not appear you can still select it manually; the links in the
  **Add-ons** tab work in any case.

### Onboarding says "Port 8765 is in use" or the server did not start in 3 seconds
- If the preferred port (default 8765) is busy, the server automatically moves to the next
  free port (`8766`, `8767`, …, up to 16 tries) and onboarding finishes with the real port
  shown on Home. **Try again** / **Finish anyway** are offered only when the server could not
  bind at all (every candidate port busy), another error occurs or it times out.
- You can also change the preferred port under **Settings → Server → Advanced → Server port**
  (1024–65535); **Finish anyway** still lets you complete onboarding and start the server
  later from Home. Choices and accounts are kept.

### Reopening onboarding / changing settings
- **Settings → About → Show setup wizard again**: target apps, services and connected accounts
  are pre-filled; accounts are not deleted and a running server is not restarted.
- In the **Add-ons** tab, each service row lists one link box per selected target (Mochy,
  BitChord, LastWave). Tap **Target apps → Change** to choose which targets are shown; the
  round buttons above the list open the selected target apps, and the target choice is
  persistent.
- Other settings live on their own pages: **Settings → General** (theme, dynamic color,
  language, updates, explicit/clean versions), **Settings → Server** (start switches, **Idle
  auto-stop**, Diagnostics, Logs, log file, and under **Advanced**: LAN sharing and BitChord
  authentication), **Settings → Data** (cache, backup, privacy note) and **Settings → About**
  (help, donate, GitHub, setup wizard, version).
- **Home update card:** when a new version is available it shows **Download**, **Cancel**,
  **Install**, **Details** and **Later**. **Later** hides that version until a newer release
  appears; a finished download keeps **Install** visible. If **Install** asks for permission,
  allow installing unknown apps for Qtide and return to the card.
- **Discord:** the **Discord community** row on Home opens
  [discord.gg/5W4s4s4f8m](https://discord.gg/5W4s4s4f8m); the site and docs footers link it
  too.

## General

### No internet
- Search and new track resolution do not work; previously downloaded tracks in the cache mostly
  keep playing. Errors return quickly as 502/504.

### Logs / support report
- Diagnostics → **Copy report** (the copy icon in the Results header) masks secrets; you can
  share the report safely. The **Logs** screen has copy, share and clear actions in its top bar.
  Still, if you do not want to share your account names, review the lines first.
