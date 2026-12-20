# Qtide Privacy and Security Note

## Where is the data?

- **All account information and session keys stay only on this phone.**
- The server listens only on the loopback interface (`127.0.0.1:8765` by default; if that
  port is already in use it moves to the next free port and the real port is shown in the app;
  the preferred port can be changed under **Settings → Server → Advanced → Server port**); it
  cannot be reached from other devices or from the internet. If the Host header is not `127.0.0.1:<port>` or
  `localhost:<port>`, the request is rejected (400). Opening `http://127.0.0.1:8765/` in the
  phone's browser shows an HTML page with all add-on links (the page contains the `pathKey`).
- **LAN sharing (optional, off by default):** when you enable **Settings → Server → Advanced →
  LAN sharing**, the server binds `0.0.0.0` and accepts the `Host` header only for `127.0.0.1`,
  `localhost` and this device's own current LAN IPv4 address; any other Host is rejected (400
  `bad_host`), so DNS rebinding protection stays on. Links then use the LAN address (e.g.
  `192.168.1.20:8765`) and include the `pathKey`, and the web links page at
  `http://<lan-ip>:8765/` lists every add-on link (including the `pathKey`) to anyone on the
  same network who opens it. Anyone on that network who opens the page or has a link can stream
  through this device; the app shows a warning on Home while LAN sharing is on. Turn LAN sharing
  off to return to loopback-only.
- **Idle auto-stop (LAN sharing on or off):** **Settings → Server → Idle auto-stop → Stop server
  when idle** stops the server, removes its notification and stops the service after the chosen
  timeout (default 30 minutes; 5 / 10 / 15 / 30 / 60 minutes or Never) when no request, transfer,
  download or wake lock is active.
- The app has no account creation, analytics, ads or third-party tracking. No data is sent to
  the developer or to any other server.

## Stored secrets

| Secret | Where | How it is protected |
| --- | --- | --- |
| Deezer session key (ARL) | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Qobuz user token | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Tidal refresh token / access token | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Apple Music session and device identity (Hiro: `session.json`, `store.json`, `account.json`, `device.json`, `adi*.pb`) | Private app storage `filesDir/apple_state/` | App-private sandbox, excluded from backups; sign-out clears the session files and tokens but keeps the device identity |
| Amazon Music OAuth session credentials (device registration, access/refresh tokens) | Private on-device storage (`amazon.credentials` secret) | AES-GCM encrypted with an Android Keystore key; in-process sessions and cached manifests are dropped on sign-out and after a backup restore |
| Deezer password, Apple ID password, 2FA codes, Amazon password | **Never stored anywhere** | Used only at sign-in time, never logged |
| `pathKey` (link key) | Settings | Random 32 characters; requests with an unknown key get 404 |
| Audio cache | The app's private cache folder | This device only; deleted when the app is uninstalled / cache is cleared |

- Android backup and device transfer are disabled: `allowBackup=false`, `dataExtractionRules`
  and `fullBackupContent` exclude all app data. Secrets do not move to cloud backup or a new
  device.
- **Sign out** on the service page deletes the saved tokens and account labels; the relevant
  endpoints behave as if there were no sign-in (`/search` empty, `/stream` 404 `signed_out`).
  For Apple Music, sign-out clears the session files (`session.json`, `store.json`,
  `account.json`) and cached tokens in `filesDir/apple_state/`, but keeps the local device
  identity (`device.json`, `identity.json`, `adi*.pb`) so the next sign-in reuses this phone's
  Apple device slot instead of using another one. Restoring a `.qtidebak` backup removes the
  whole folder, so Apple Music always asks for a new sign-in after a restore.
- For Amazon Music, sign-out deletes the encrypted `amazon.credentials` secret (and the
  session kept in memory); the next request behaves as signed out. A `.qtidebak` backup may
  restore those credentials, but the in-process session and cached manifests are always
  dropped after a restore and rebuilt on first use.
- **Apple device slots** on the Apple Music service page lists the devices linked to the
  signed-in Apple ID and lets you remove one you no longer use when Apple's 10-device limit is
  reached. Removal sends only the selected device's identifier to Apple; identifiers are never
  shown in the app or written to logs.
- **Clear cache** deletes all downloaded audio files from disk.

## Network traffic

- The on-device network security config allows Qtide's own plain HTTP connections only for
  `127.0.0.1` and `localhost`; all other connections require HTTPS. Certificate verification
  uses the system default; user certificates are not accepted. The inbound local server answers
  plain HTTP on the loopback interface, or on the device's LAN address while LAN sharing is on.
- The server connects outward only for the required service APIs:
  - Deezer API and media CDN (sign-in verification, search, track info, licence, audio file)
  - Qobuz API (sign-in token exchange/verification, search, track info, signed file URL, audio file)
  - Tidal API and media CDN (device-code sign-in, search, playback info, DASH/BTS streaming)
  - Apple Music API and media CDN (sign-in and 2FA through the embedded Hiro runtime, search,
    track info, ALAC/E-AC-3/AAC download)
  - Amazon Music mobile API, catalogue/CDN and Widevine license service (OAuth sign-in,
    marketplace catalogue search, DASH manifest/segments, license exchange; decrypt/remux
    happens on the device)
  - BitChord's JWKS endpoint when BitChord addon authentication is enabled (public keys only)
- Deezer and Qobuz sign-in open the services' own login pages in an embedded WebView: only
  `https` `deezer.com` / `*.deezer.com` and `qobuz.com` / `*.qobuz.com` addresses are allowed;
  file/content access and mixed content are disabled, form data is not saved, and cookies (and
  Qobuz web storage) are cleared and the view destroyed when the screen is left. Your Deezer
  and Qobuz passwords are never seen or stored by Qtide.
- Amazon Music sign-in picks a marketplace and opens Amazon's own `/ap/signin` page in an
  embedded WebView: only Amazon marketplace hosts and their asset/CDN hosts over `https` are
  allowed, file/content access and mixed content are disabled, form data is not saved, and
  cookies plus web storage are cleared and the view destroyed when the screen is left. The
  Amazon password is never seen or stored by Qtide; the `/ap/maplanding` callback carries a
  one-time authorization code that is exchanged and stored only as the encrypted
  `amazon.credentials` blob.
- Apple Music sign-in happens inside the app's own form (Apple ID e-mail, password and 6-digit
  two-factor code) and calls Apple through the embedded Python Hiro runtime (Chaquopy); there
  is no WebView for Apple Music. The password and code are held only in memory for that request
  and are never written to storage, logs or crash reports. Tidal sign-in uses the device-code
  flow on `link.tidal.com`.

## Logs and diagnostics

- Logs and Diagnostics reports mask passwords, verification codes, tokens, ARL, refresh tokens,
  `pathKey` and media tokens (`LogMasker` / `RequestLogMasker`). Cache-fill lines (`cache
  <service> track=<id> …`) contain only the track id, requested tier, served codec/MIME/label,
  byte count and a non-secret format note. The only response that intentionally contains the
  `pathKey` is the root web links page (`/`), served only to hosts the server already accepts
  with `Cache-Control: no-store` and `Referrer-Policy: no-referrer`.
- Server error responses and diagnostic lines never echo secret values; the BitChord verifier
  does not write the request's token/proof into its response.
- Writing to a log file is off by default and the file lives in the app's private folder.
- Error records ("Recent errors") keep at most a few short lines; they contain no account data.

## About app credentials

The client IDs/constants used by the Deezer, Qobuz, Tidal, Apple and Amazon clients (e.g. the
Deezer app key, the Qobuz app pair, the Tidal client pair, Amazon's mobile API constants,
Hiro's embedded tokens and the embedded Widevine L3 device blob in `qtide_amazon_wv.py`)
are **app credentials required for the app to talk to the services**, not user secrets. The
Widevine blob identifies a generic L3 device, not a person; it can be revoked by the license
server and may be replaced in a later release (see `THIRD_PARTY_NOTICES.md`). No information
about user accounts appears in the code, repository, documentation or logs.

## Permissions

| Permission | Why |
| --- | --- |
| `INTERNET` | Access to service APIs and media CDNs |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the server alive as a foreground service |
| `POST_NOTIFICATIONS` | Show the persistent notification while the server is running (Android 13+) |
| `WAKE_LOCK` | Keep the CPU awake while a request is in flight |
| `RECEIVE_BOOT_COMPLETED` | Only when the experimental "Start on device boot" option is on |

## User responsibility

Qtide does not provide content; it only bridges the streams of the services you are signed in to
with your own accounts to Mochy, BitChord or LastWave on your own device. Complying with the
services' terms of service is the user's responsibility. Use the app only for content you are
legally entitled to.

## Embedded components

Apple Music support embeds unmodified Hiro (AGPL-3.0-only) and Kotone (MIT) through Chaquopy
(Python 3.13). Qtide is therefore licensed under AGPL-3.0; see
[THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) for the bundled components and their
licenses. The embedded runtime runs only inside the app and connects directly to Apple Music
and Amazon Music, never to a Qtide-operated server. Amazon Music support embeds a Widevine L3
device blob (a generic device credential, not a user secret or Google SDK code) inside
`qtide_amazon_wv.py`; it can be revoked by the license server and replaced in an app update.
