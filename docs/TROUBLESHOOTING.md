# Qtide Troubleshooting

## Server and connection

### "Port 8765 is in use by another app" (PortBusy)
- Another app is holding port 8765. Close that app (or restart the phone) and start the server
  again in Qtide.
- The port cannot be changed; Mochy, BitChord and LastWave links are tied to this port.

### Server off / "Server stopped"
- Tap **Start server** on the server card on Home. The notification should show "Qtide is
  running".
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

### Mochy module does not open / "could not connect"
1. Is Qtide open and the server **Running**?
2. Is Mochy → **Settings → Security & privacy → Allow HTTP** on? (If off, Mochy cannot connect
   to `http://127.0.0.1:8765/...`.)
3. Is the link correct? It must look like `http://127.0.0.1:8765/<K>/deezer` and end with
   `/deezer`, `/qobuz` or `/tidal`. Open Qtide's **Add-ons** tab, expand the service and copy
   the **Mochy link** box.
4. Check Diagnostics → the relevant service tests (search/stream/Range) and the **Recent
   errors** list.

### LastWave addon does not connect
- The link must use the `/lw/` prefix: `http://127.0.0.1:8765/<K>/lw/deezer` (same for `qobuz`
  and `tidal`). The Mochy link (`.../<K>/deezer`) and the BitChord link (`.../<K>/bc/deezer`)
  are different and will not work in LastWave.
- On Android use **Provider Modules → Addon URL → Test connection**; on desktop use
  **Settings → Sources → Add addon**.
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

### Account is not connected / "Sign-in required again"
- On the service page choose **Sign in**, or **Sign out** and repeat the sign-in.
- Run **Verify account** on the service page; check Diagnostics → the relevant service tests
  and the **Recent errors** list (contains no secrets).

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
  the BitChord addon does not work without `/bc`.)
- Is the server **Running**? An old `.../bc/...` link stops working when `pathKey` changes; add
  it again from the **Add-ons** tab.

### Download fails
- Check the internet connection; the operation is retried automatically once. If disk space is
  low, free some up; **Settings → Data → Clear cache** makes room.
- Deezer downloads keep memory usage low even for big FLAC files; if the operation cannot finish
  in 120 seconds it returns "busy" (503) and can be retried afterwards.

## Playback and performance

### Track stalls / stops in the middle
- In Tidal DASH streams the segment URLs belong to the Tidal CDN and may expire; if long tracks
  stall, restart the track.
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
  highest supported step (CD FLAC or AAC). This is not an error.

## App and onboarding

### An app shows as "Not installed" in onboarding
- Tap **Scan again**; the list also rescans automatically when you return from the system
  settings. Qtide only queries the Mochy, BitChord and LastWave package names with `<queries>`
  (no full app list is requested).
- If the app still does not appear you can still select it manually; the links in the
  **Add-ons** tab work in any case.

### Onboarding says "Port 8765 is in use" or the server did not start in 3 seconds
- Close the other app and tap **Try again**. If you prefer, use **Finish anyway** to complete
  onboarding and start the server later from Home. Choices and accounts are kept.

### Reopening onboarding / changing settings
- **Settings → About → Show setup wizard again**: target apps, services and connected accounts
  are pre-filled; accounts are not deleted and a running server is not restarted.
- In the **Add-ons** tab, each service row lists one link box per selected target (Mochy,
  BitChord, LastWave). Tap **Target apps → Change** to choose which targets are shown; the
  round buttons above the list open the selected target apps, and the target choice is
  persistent.
- Other settings live on their own pages: **Settings → General** (theme, dynamic color,
  language, updates), **Settings → Server** (start switches, Diagnostics, Logs, log file,
  BitChord authentication), **Settings → Data** (cache, backup, privacy note) and
  **Settings → About** (help, donate, GitHub, setup wizard, version).

## General

### No internet
- Search and new track resolution do not work; previously downloaded tracks in the cache mostly
  keep playing. Errors return quickly as 502/504.

### Logs / support report
- Diagnostics → **Copy report** (the copy icon in the Results header) masks secrets; you can
  share the report safely. The **Logs** screen has copy, share and clear actions in its top bar.
  Still, if you do not want to share your account names, review the lines first.
