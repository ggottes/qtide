# Qtide Privacy and Security Note

## Where is the data?

- **All account information and session keys stay only on this phone.**
- The server listens only on the loopback interface (`127.0.0.1:8765`); it cannot be reached
  from other devices or from the internet. If the Host header is not `127.0.0.1:<port>` or
  `localhost:<port>`, the request is rejected (400).
- The app has no account creation, analytics, ads or third-party tracking. No data is sent to
  the developer or to any other server.

## Stored secrets

| Secret | Where | How it is protected |
| --- | --- | --- |
| Deezer session key (ARL) | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Qobuz user token | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Tidal refresh token / access token | Private on-device storage | AES-GCM encrypted with an Android Keystore key |
| Deezer password | **Never stored anywhere** | Sent to Deezer only at sign-in time, never logged |
| `pathKey` (link key) | Settings | Random 32 characters; requests with an unknown key get 404 |
| Audio cache | The app's private cache folder | This device only; deleted when the app is uninstalled / cache is cleared |

- Android backup and device transfer are disabled: `allowBackup=false`, `dataExtractionRules`
  and `fullBackupContent` exclude all app data. Secrets do not move to cloud backup or a new
  device.
- **Sign out** on the service page deletes the saved tokens and account labels; the relevant
  endpoints behave as if there were no sign-in (`/search` empty, `/stream` 404 `signed_out`).
- **Clear cache** deletes all downloaded audio files from disk.

## Network traffic

- The on-device network security config allows plain HTTP only for `127.0.0.1` and `localhost`;
  all other connections require HTTPS. Certificate verification uses the system default; user
  certificates are not accepted.
- The server connects outward only for the required service APIs:
  - Deezer API and media CDN (sign-in verification, search, track info, licence, audio file)
  - Qobuz API (sign-in token exchange/verification, search, track info, signed file URL, audio file)
  - Tidal API and media CDN (device-code sign-in, search, playback info, DASH/BTS streaming)
  - BitChord's JWKS endpoint when BitChord addon authentication is enabled (public keys only)
- Deezer and Qobuz sign-in open the services' own login pages in an embedded WebView: only
  `https` `deezer.com` / `*.deezer.com` and `qobuz.com` / `*.qobuz.com` addresses are allowed;
  file/content access and mixed content are disabled, form data is not saved, and cookies (and
  Qobuz web storage) are cleared and the view destroyed when the screen is left. Your Deezer
  and Qobuz passwords are never seen or stored by Qtide.

## Logs and diagnostics

- Logs and Diagnostics reports mask passwords, tokens, ARL, refresh tokens, `pathKey` and media
  tokens (`LogMasker` / `RequestLogMasker`).
- Server error responses and diagnostic lines never echo secret values; the BitChord verifier
  does not write the request's token/proof into its response.
- Writing to a log file is off by default and the file lives in the app's private folder.
- Error records ("Recent errors") keep at most a few short lines; they contain no account data.

## About app credentials

The client IDs/constants used by the Deezer, Qobuz and Tidal clients (e.g. the Deezer app key,
the Qobuz app pair, the Tidal client pair) are **app credentials required for the app to talk to
the services**, not user secrets. No information about user accounts appears in the code,
repository, documentation or logs.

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
