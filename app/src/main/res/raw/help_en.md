## Server and connection

### "Port 8765 is in use by another app"
- Another app is holding port 8765. Close that app (or restart the phone) and start the server again in Qtide.
- The port cannot be changed; Mochy, BitChord and LastWave links are tied to this port.

### Server keeps stopping
- Tap **Start server** on Home. The notification should show "Qtide is running".
- Make sure Settings → **Start when the app opens** is on.
- If battery optimization restricts Qtide: Settings → Advanced → **Show onboarding again** → repeat **Open battery settings** on the Permissions step, or System Settings → Battery → Qtide → Unrestricted.
- If the connection drops during long background playback, open Qtide and check that the server is **Running**; restart the track.

### Unknown path key / 404
- The path key in the link may have changed while copying, or app data may have been cleared (`pathKey` is regenerated after a reinstall).
- Copy the link from Qtide's **Connections** tab again and update the module or addon in Mochy, BitChord or LastWave.

## Accounts

### Deezer sign-in fails
- Check your e-mail and password with the eye icon and try again.
- If Deezer asks for verification (captcha) or refuses the sign-in, use **Sign in from the Deezer page** and complete the steps on the page.
- After 3 failed password attempts Qtide suggests the **Advanced: sign in with ARL** method: on a computer open `deezer.com` → F12 → Application → Cookies → copy the `arl` value and paste it.
- 30-second previews are never used; if your plan is not HiFi, MP3 is returned instead of FLAC.

### Qobuz: "at least 1024 pixels wide" warning / embedded sign-in does not open
- Sign in to Qobuz in your phone's or computer's browser, open the web player's developer tools → Network, copy the `X-User-Auth-Token` request header value, paste it into the **Qobuz user token** field in Qtide's advanced section → **Save**.

### Tidal code expired / confirmation page did not open
- Tap **Get new code**. Enter the code at `link.tidal.com` and confirm it; Qtide checks for confirmation itself. The code must be used within a few minutes.
- Alternative: paste a refresh token from the advanced section.

### Account is not "Connected" / "Sign-in required again"
- On the service page choose **Remove account** and sign in again.
- Check Diagnostics → the relevant service tests and the **Recent errors** section (it contains no secrets).

## Apps and links

### Mochy does not connect
- Mochy → **Settings → Security & privacy → Allow HTTP** must be on.
- In Qtide's **Connections** tab select **Mochy** and copy the link: `http://127.0.0.1:8765/<K>/deezer` (also `/qobuz` and `/tidal`).
- Add it in Mochy → **Settings → Modules → Add a module**.

### BitChord does not connect
- In the **Connections** tab select **BitChord** and copy the **BitChord link** (`.../<K>/bc/deezer`) or the **Share code**.
- Add it in BitChord → **Settings → Sources → Add an addon**. The link does not work without `/bc`.

### LastWave does not connect
- LastWave uses the `/lw/` prefix: `http://127.0.0.1:8765/<K>/lw/deezer` (same for `qobuz` and `tidal`). Mochy and BitChord links will not work in LastWave.
- In the **Connections** tab select **LastWave** and copy the service link.
- **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → paste the link.
- **Desktop:** LastWave → **Settings → Sources → Add addon** → paste the link.
- LastWave accepts loopback HTTP; if the connection still fails, check that Qtide's server is **Running** and copy the link again.

## BitChord

### "Outdated addon"
- Upgrade Qtide to the current version, remove the addon in BitChord and add it again with the current link or share code from Qtide.
- Settings → **BitChord authentication (experimental)** should only be turned on if your BitChord version sends signature headers. The **BitChord auth test** in Diagnostics shows the manifest flag and what the unauthenticated search returns (200 when off, 401 `missing` when on).

### Search finds nothing / does not play
- Is the BitChord link in the form `.../<K>/bc/deezer`? Is the server **Running**? An old link stops working when `pathKey` changes; add it again.

## Playback and performance

### Track stalls or stops in the middle
- In Tidal DASH streams the segment URLs belong to the Tidal CDN and may expire; restart the track.
- If the server is busy (e.g. several downloads and playback at once) a request may return 503 `busy`; it recovers on its own after a few seconds.
- If playback stops while the screen is locked, check the battery optimization exemption and the notification permission.

### Cache is full / I want to free space
- Settings → Data & storage shows the cache usage and limits. When the limit is exceeded, the oldest unused files are deleted.
- Settings → Data & storage → **Clear cache** deletes all downloaded audio; the track is downloaded again on the next playback.

### Tidal "Hi-Res" track drops to CD
- If your account does not support Hi-Res or the track is not Hi-Res, the server uses the highest supported step (CD FLAC or AAC). This is not an error.

## App and onboarding

### An app shows as "Not installed"
- Tap **Scan again**; the list also rescans when you return from the system settings. Qtide only checks the Mochy, BitChord and LastWave package names.
- You can still select the app manually; the links in the Connections tab work in any case.

### Reopening onboarding / changing settings
- Settings → Advanced → **Show onboarding again**: target apps, services and accounts are pre-filled; accounts are not deleted and a running server is not restarted.
- Switch between Mochy | BitChord | LastWave in the Connections tab to see only the links for the target you want.

## Logs and support

### Logs / support report
- **Diagnostics** runs manifest, search, stream and auth tests; the icons in the **Results** header copy, save, share or clear the report.
- **Logs** lists every line with a level filter and search; secrets are always masked.
- **Help → Copy diagnostics report** copies the app version, device, server state and recent masked errors; you can attach it to a GitHub issue.
