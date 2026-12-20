## Server and connection

### "Port 8765 is in use by another app"
- If the configured port (default 8765) is already taken, Qtide moves to the next free port automatically (`8766`, `8767`, …, up to 16 tries). Home, the notification, the **Add-ons** links and Diagnostics show the port that was really bound; copy the links again from **Add-ons**.
- **PortBusy** only appears when all of those ports are taken too. Close the app holding them (or restart the phone) and start the server again in Qtide.
- To prefer another port, set **Settings → Server → Advanced → Server port** (1024–65535). Saving restarts a running server; links already saved in Mochy, BitChord or LastWave must be copied again with the new port.

### Server keeps stopping
- Tap **Start server** on Home. The notification should show "Qtide is running".
- Make sure **Settings → Server → Start when the app opens** is on.
- The server stops itself after the **Stop server when idle** timeout (default 30 minutes, LAN sharing on or off) and the notification is removed; start it again from Home or let a new request arrive. Set it to **Never** if you want it always on. Active requests, transfers, downloads and the wake lock keep it running.
- If the system kills the app while the server should be running, Qtide asks Android to restart it (sticky service), a 15-minute watchdog alarm retries even in Doze, and it comes back after a reboot or app update. **Diagnostics → System & background** shows the last exit reasons (e.g. `LOW_MEMORY`), free memory and the battery exemption state.
- If battery optimization restricts Qtide: complete the **Battery protection** card on Home or under **Settings → Server** — allow Qtide under battery optimization, allow it in your phone maker's autostart/background list (the card opens the right screen for Xiaomi/Redmi/POCO, Vivo/iQOO, Oppo/Realme/OnePlus, Huawei/Honor, Samsung, Meizu and Asus), keep notifications on, then tap **Done**. It reappears after a system update. The card can also be opened from the setup wizard's Permissions step (**Open battery settings**).
- If the connection drops during long background playback, open Qtide and check that the server is **Running**; restart the track.

### LAN sharing: desktop BitChord / LastWave cannot connect
- Turn on **Settings → Server → Advanced → LAN sharing**. The server restarts on `0.0.0.0` and Home shows this device's LAN address (e.g. `192.168.1.20:8765`). Links copied while it was off use `127.0.0.1:8765`, which only works on the phone itself.
- **Links page:** open `http://<lan-ip>:8765/` in the other device's browser (e.g. `http://192.168.1.20:8765/`). It lists every Mochy, BitChord and LastWave link (and BitChord share codes) built from that address, each with **Copy**.
- Copy the links again with LAN sharing on, or replace `127.0.0.1:8765` with the address on Home; the `/<K>/`, `/bc/` and `/lw/` parts stay the same. Both devices must be on the same Wi‑Fi/Ethernet network; re-copy after the phone reconnects.
- Requests with another `Host` header get `400 bad_host`. The links page and the links contain your `pathKey`: anyone on the same network who opens the page or has a link can stream through this phone. Keep LAN sharing off on public Wi‑Fi.

### Unknown path key / 404
- The path key in the link may have changed while copying, or app data may have been cleared (`pathKey` is regenerated after a reinstall).
- Copy the link from Qtide's **Add-ons** tab again and update the module or addon in Mochy, BitChord or LastWave.

### Track stalls or stops in the middle
- In Tidal DASH streams the segment URLs belong to the Tidal CDN and may expire; restart the track.
- If the server is busy (e.g. several downloads and playback at once) a request may return 503 `busy`; it recovers on its own after a few seconds.
- If playback stops while the screen is locked, check the battery optimization exemption and the notification permission.

### Tidal "Hi-Res" track drops to CD
- If your account does not support Hi-Res or the track is not Hi-Res, the server uses the highest supported step (CD FLAC or AAC). This is not an error.

## Accounts

### Deezer sign-in fails
- On the Deezer sign-in screen tap **Sign in with Deezer**: Deezer's own page opens and the session is captured automatically once you finish.
- If Google/Apple/Facebook sign-in does not work on that page, or sign-in is refused, use **Other methods**: sign in with email and password or paste an ARL. For an ARL, open `deezer.com` on a computer → F12 → Application → Cookies → copy the `arl` value and paste it.
- 30-second previews are never used; if your plan is not HiFi, MP3 is returned instead of FLAC.

### Qobuz: token or app id/secret
- The main path is **Sign in with Qobuz**, which opens Qobuz's own page and captures the session when you finish.
- Alternative: sign in at `qobuz.com` in a browser, open the web player's developer tools → Network, copy the `X-User-Auth-Token` request header value and paste it under **Other methods → Paste token**.

### Tidal code expired / confirmation page did not open
- Tap **Get new code**. Enter the code at `link.tidal.com` in your browser and approve it; Qtide checks for approval itself. The code must be used within a few minutes.
- Alternative: paste a refresh token under **Other methods**.

### Amazon Music sign-in fails / the login page does not finish
- On **Services → Amazon Music → Sign in**, pick the marketplace (country) your Amazon Music account uses, then **Continue with Amazon**. Amazon's own login page opens in the in-app browser; Qtide never sees your password.
- Finish the Amazon sign-in and any verification step (OTP/2FA). When Amazon returns to its `/ap/maplanding` page after the sign-in, the one-time code is captured automatically; if you land on the Amazon Music home page, tap back once or start the sign-in again.
- The stored session is encrypted on the device (`amazon.credentials`) and only one Amazon account can be active at a time. **Sign out** deletes it.
- Four "Could not sign in with Amazon" messages: a country/marketplace problem → choose another marketplace; an expired or rejected authorization → start again; a network error → check the internet connection; a storage error → free some space and try again.

### Amazon Music playback or download fails
- Amazon Music streams are Widevine L3 DASH streams. The license is exchanged on the device with the embedded L3 device blob; if Amazon's license server reports that the device is blocked or the limit is reached, remove an old device in your Amazon Music account and sign in again. A revoked L3 blob needs an app update (see **Help → About** for the version).
- **Lossless** asks for UHD/HD FLAC, **High** maps to SD and **Data saver** maps to LD; an Atmos request asks for `SPATIAL_ATMOS` (Dolby Atmos E-AC-3 JOC or 360 Reality Audio) and falls back to stereo when the track or your plan has no spatial version. The delivered codec, mode and label are the real ones.
- Downloads and streams are single native files: `.flac` (UHD/HD FLAC), `.eac3` (Dolby Atmos), `.ac4` (360 Reality Audio), `.m4a` (AAC fallback). Playback uses a playable MP4 wrapper (`.m4a`, `audio/mp4`).
- Amazon Music links use `/amazon` (`.../<K>/amazon`, `.../<K>/bc/amazon`, `.../<K>/lw/amazon`) and need a 64-bit device (`arm64-v8a` or `x86_64`).
- Amazon Music has no Diagnostics row; use **Verify account** on its service page and check **Recent errors**.

### Account is not "Connected" / "Sign-in required again"
- On the service page choose **Sign in** again, or **Sign out** and repeat the sign-in.
- Run **Verify account** on the service page; check **Diagnostics** for the service tests and the **Recent errors** section (it contains no secrets).

## Apps and add-ons

### Mochy does not connect
- Mochy → **Settings → Security & privacy → Allow HTTP** must be on.
- In Qtide's **Add-ons** tab select **Mochy** and copy the link: `http://127.0.0.1:8765/<K>/deezer` (also `/qobuz`, `/tidal`, `/apple` and `/amazon`). With LAN sharing on, the LAN address shown on Home works the same way (and if the server moved to a fallback port, use the port shown in **Add-ons**).
- Add it in Mochy → **Settings → Modules → Add a module**.

### BitChord does not connect
- In the **Add-ons** tab select **BitChord** and copy the **BitChord link** (`.../<K>/bc/deezer`) or the **Share code**.
- Add it in BitChord → **Settings → Sources → Add an addon**. The link does not work without `/bc`.

### LastWave does not connect
- LastWave uses the `/lw/` prefix: `http://127.0.0.1:8765/<K>/lw/deezer` (same for `qobuz`, `tidal`, `apple` and `amazon`). Mochy and BitChord links will not work in LastWave.
- In the **Add-ons** tab select **LastWave** and copy the service link.
- **Android:** LastWave → **Provider Modules → Addon URL → Test connection** → paste the link.
- **Desktop:** LastWave → **Settings → Sources → Add addon** → paste the link; turn on LAN sharing first and use the LAN address shown on Home.
- LastWave accepts loopback HTTP; if the connection still fails, check that Qtide's server is **Running** and copy the link again.

### Downloaded file has the wrong extension or format
- Every cached file is served with its real extension and `Content-Type`: `.flac` for Deezer/Qobuz/Tidal FLAC and Hi-Res (Tidal DASH becomes one native FLAC) and for Amazon Music UHD/HD FLAC, `.eac3` for Tidal, Amazon Music and LastWave-download Apple Dolby Atmos, `.ac4` for Amazon Music 360 Reality Audio, `.alac` for LastWave-download Apple ALAC, `.m4a` for AAC / Apple and Amazon playback, `.mp3` for MP3.
- Apple Music playback and BitChord/Mochy downloads get the seekable MP4/fMP4 `.m4a` wrapper; only an explicit LastWave download (`X-LW-Intent: download` or `LastWave-Downloader` user agent) gets native `.eac3` / `.alac`. Amazon Music playback gets a playable MP4 wrapper (`.m4a`, `audio/mp4`); downloads get the native file.
- If Deezer grants MP3 instead of FLAC, the file is labelled and saved as `.mp3`, never as a broken `.flac`.

### Quality stays low / "Upgrading quality" disappears without an upgrade
- The requested quality is a floor, not a ceiling: Qtide always starts from the highest rung the service has at or above it (Qobuz tries 24-bit/192 kHz first, Tidal tries Hi-Res first for lossless and above) and steps down only when the account, plan or the track's licence refuses. Deezer has no Hi-Res tier (top rung: FLAC 16-bit/44.1 kHz) and Qtide's Deezer link never offers Hi-Res; an old module still showing "Hi-Res" for Deezer is the module's own setting and the server clamps it to Deezer's real top rung.
- Open the service's detail page: **Account quality** shows what the signed-in plan grants and **Last delivered** shows what Qtide really served last (e.g. `24-bit · 192 kHz · FLAC` or `16-bit · 44.1 kHz · FLAC`). If last delivered is lower than the account quality, the track itself is only available at that quality (plan, region or rights).
- Open **Logs** and find the `stream <service> requested=<tier> delivered="…" label="…"` line written per stream and the fill line `cache <service> track=<id> quality=…`: `file codec=flac … label=CD · FLAC bytes=…` means Qtide delivered FLAC; a `mp3` line or a note like `the licence granted FLAC but the file is MP3 320` means the service itself granted a lower format (plan, region or rights) and Qtide labelled it honestly.
- If the fill line says FLAC but BitChord still does not upgrade, BitChord's own log (`upgrade dropped before it was heard` / `upgrade timeout`) shows which audition check failed (duration tolerance, decoder MIME or buffer coverage).
- A track shorter than about 12 seconds cannot fill the 12-second upgrade prebuffer.

### Explicit or clean version is listed first (or missing)
- **Settings → General → Explicit / clean versions** sets the order: **Explicit first** (default), **Clean first** or **No preference**. Both editions stay in the results.
- Typing `explicit`, `clean`, `sansürsüz`, `sansürlü` or `uncensored` in the query overrides the setting for that search. Markers like `(Explicit)`, `(Clean)`, `(Edited)`, `(Censored)`, `(Radio Edit)`, `- Explicit` and `- Clean Version` are recognised.

### An app shows as "Not installed"
- Tap **Scan again**; the list also rescans when you return from the system settings. Qtide only checks the Mochy, BitChord and LastWave package names.
- You can still select the app manually; the links in the Add-ons tab work in any case.

### Reopening the setup wizard / changing settings
- **Settings → About → Show setup wizard again**: target apps, services and accounts are pre-filled; accounts are not deleted and a running server is not restarted.
- Switch between Mochy | BitChord | LastWave in the Add-ons tab to see only the links for the target you want.

## BitChord

### "Outdated addon"
- Upgrade Qtide to the current version, remove the addon in BitChord and add it again with the current link or share code from Qtide.
- **Settings → Server → Advanced → BitChord authentication (experimental)** should only be turned on if your BitChord version sends signature headers. The **BitChord auth test** in Diagnostics shows the manifest flag and what the unauthenticated search returns (200 when off, 401 `missing` when on).

### Search finds nothing / does not play
- Is the BitChord link in the form `.../<K>/bc/deezer`? Is the server **Running**? An old link stops working when `pathKey` changes; add it again.

## Privacy and data

### What is stored on this device?
- Settings, accounts and sessions live only on this phone; session keys and the link key are stored encrypted. Qtide has no analytics, ads or tracking.
- **Logs** shows recent activity with secrets always masked; **Settings → Server → Write to log file** keeps a log file for troubleshooting.

### Cache is full / I want to free space
- **Settings → Data → Storage** shows the cache usage and limits. When the limit is exceeded, the oldest unused files are deleted.
- **Settings → Data → Clear cache** deletes all downloaded audio; the track is downloaded again on the next playback.

### Backups
- **Settings → Data → Backup & restore** exports a password-protected `.qtidebak` file with settings, accounts, sessions and the link key. Cache and logs are not included.
- The backup password cannot be recovered; without it the file cannot be opened. Importing a backup replaces current settings and accounts.

### Logs / support report
- **Diagnostics** (Home top bar or **Settings → Server**) runs manifest, search, stream and auth tests; the icons in the **Results** header copy, save, share or clear the report.
- **Logs** lists every line with a level filter and search; secrets are always masked.
- **Help → Copy diagnostics report** copies the app version, device, server state and recent masked errors; you can attach it to a GitHub issue.
