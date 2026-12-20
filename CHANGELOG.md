# Changelog

All notable changes are listed in this file. The version number is kept in sync between
`app/build.gradle.kts` (`versionName`) and `core/.../util/Version.kt` (`QtideVersion.MANIFEST`).

## 1.7.0 - 20.12.2026

Version `1.7.0` / `versionCode 26` (pre-release).

- **Library tab:** new Library root tab (Home, Library, Services, Connections) with a search
  field over every connected service, local library filters (All, Albums, Singles, Artists,
  Downloads) and a live download queue with progress, cancel and retry.
- **Downloads:** pick quality, Atmos, ALAC `.m4a`/`.alac` and Atmos `.m4a`/`.eac3` extensions,
  Wi-Fi-only downloads, the default Music/Qtide folder or any folder picked with the system
  picker. Files are saved as `Artist/Album (Year)/NN - Title.ext`, covers are cached offline
  and the queue survives restarts. Each downloaded file is tagged on the way in: title,
  artist, album, year, track/disc number and ISRC, the cover art is embedded, and lyrics
  (synced LRC when available, fetched from LRCLIB, NetEase, QQ Music, KuGou and lyrics.ovh)
  are written into the file.
- **In-app playback:** ExoPlayer + MediaSession with a mini player above the navigation bar
  and a full Now Playing page (seek, shuffle, repeat, queue). Downloaded files play locally;
  other songs stream through the connected service (Deezer/Apple/Amazon cache fills,
  Qobuz/Tidal proxy URLs).
- **Album, single, EP and artist pages:** cover header, Play / Download all, per-service
  availability with quality chips, numbered track lists, artist releases and popular songs.
- **Settings > Music:** download and streaming quality, Atmos switch, ALAC/Atmos extensions,
  Wi-Fi-only, library folder picker and folder scan.

## 1.6.0 - 20.12.2026

Version `1.6.0` / `versionCode 25` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Brand Stage cards (Services tab):** each service card now has a brand stage (service wash,
  brand glow, ghost letter, 56 dp tile with its brand shadow), the status pill, the account
  line, the quality chips in the brand ink and, on invite cards, a full-width sign-in CTA.
  Connected cards open a long-press quick menu (Verify account, Diagnostics, Sign out with
  confirmation) and the status pill spins while checking, flashes a tick for 1.9 s, then
  returns to "Connected".
- **Services tab layout:** the summary row shows the highest quality among connected accounts
  and a tonal "Verify all" pill; a segmented control filters "All" / "Connected" with counts;
  when no service is connected a guide card lists the services to connect.
- **Home (Ink Plate):** the services section is removed (services live only in the Services
  tab). The Discord and Support Qtide chips sit at the top, then one Ink Plate hero whose
  plate colour and corners follow the server state (running, stopped, starting, error) with
  the concentric rings, the ghost "Q", the status pill, the copyable address chip and the
  64 dp target plates. Below it the console sheet holds the uptime, the request/sent well,
  the live last-request ticker (service tile, name, quality) and the Start/Stop +
  Run-all-tests actions.
- **Update sheet:** the v2 sheet has a state-coloured header plate with the app icon, a
  release-notes card ("What's new" link, up to three notes), the striped progress bar with
  percent and bytes, the ready/failed line and the 56 dp main + 48 dp tonal sub buttons.
- **Service detail (Cover + Interleaved Page):** a brand cover (wash, ghost letter, 56 dp
  tile, service name over the account label, last check + status pill), an overlapping info
  sheet with Plan/Country bento tiles and role-coloured quality chips, boxless actions
  (filled "Verify account" + red outline "Sign out", or the problem note and full-width
  "Sign in") and pill accordions that open into panels (quality, recent activity, Apple
  devices link, diagnostics link); one accordion is open at a time.

## 1.5.3 - 20.12.2026

Version `1.5.3` / `versionCode 23` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Home cards:** the server card is more compact (status pill, target tiles, IP chip, three
  stats and Start/Stop + Run-all-tests in one tighter card) and the connected services below
  are cards instead of rows: one wide card on top when the count is odd, the rest two by two,
  so all five services fit on one screen.
- **Update sheet on Home:** an available, downloading or ready update now opens as a bottom
  sheet instead of an inline card; "Later" or a swipe hides it for that version and a state
  change (e.g. download finished) shows it again.
- **Services tab:** the same card grid as Home, with the summary and "Verify all" above it;
  each card shows the brand tile, the status pill and the last check (or "Sign in").
- **Add-ons tab:** a wide target card leads the page (brand tile, "Change", a switcher when
  several apps are selected, "Open <app>"); signed-in services sit in the same card grid and
  tapping one opens a bottom sheet with the copyable links (BitChord keeps its share code).
- **Service detail (account check centre):** rebuilt from cards: hero card with the account
  and status pill, an "Account details" card (plan, country, quality, last delivered, last
  check), an action card ("Verify account" + "Sign out", or the problem message and
  "Sign in"), and cards for Appel devices, the quality explainer, recent activity and
  diagnostics.
- **Settings:** the update entry is now embedded in the Settings root as a card with the
  Qtide app icon, version and live update status (tap opens the Updates page); About stays
  at the bottom and "General" no longer lists Updates.
- **Updates page:** a hero card with the app icon, name, version and status pill, the state
  card, the "What's new" notes and the auto-check / GitHub card.
- **Strings:** added the missing English/Turkish strings and fixed the Turkish LAN notes
  where Turkish characters had been replaced by "?".

## 1.5.2 - 20.12.2026

Version `1.5.2` / `versionCode 22` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Add-ons lists only signed-in services:** signed-out services no longer show up on the
  Add-ons tab; when none are signed in, a short note links to the Services tab.
- **Home top badges:** Join Discord and Support Qtide sit side by side at the very top of
  Home as compact Material 3 Expressive pills; the Support pill shows only "Support Qtide"
  (the bottom support card is gone).
- **Discord icon fix:** the mark's arc flags are spaced out so Android's path parser draws
  the Clyde properly instead of a garbled shape.

## 1.5.1 - 20.12.2026

Version `1.5.1` / `versionCode 21` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Quality badges everywhere:** the account quality row now shows only **Hi-Res**,
  **Lossless** and **Dolby Atmos** (lossy plans keep `MP3 320` / `MP3`) with BitChord's
  glyphs on the left: the lossless wave before Hi-Res and Lossless, Dolby's double-D before
  Dolby Atmos. The same badges appear in the onboarding service descriptions and on the
  website (index quality ladder and service cards, setup and troubleshooting pages).
  Summaries cached by older versions ("HiFi (FLAC)", "UHD/HD FLAC", "Hi-Res (up to
  24-bit/192 kHz)" ...) fold into the same words; Tydal now reports its quality summary too.
- **Detail row fix:** the label of a label/value row keeps its natural width and the value
  takes the remaining space, so "Account quality" no longer wraps one character per line.
- **Old service names in cached labels:** labels saved before 1.5.0 ("Qtide Qobuz · ...")
  are refreshed to the current names ("Qtide Kobuz · ...") when read.
- **Connected accounts first:** the Services tab lists signed-in (and checking) accounts at
  the top, in the usual service order inside each group.
- **Discord badge on Home:** a Material 3 Expressive tonal badge at the very top of Home
  ("Discord'a katıl" / "Join Discord") replaces the bottom Discord row.
- **Add-ons per app:** pick Mochy, BitChord or LastWave at the top of Add-ons and the
  services below show only that app's links (and guide); the rest of the behaviour is
  unchanged.
- README updated to the canonical quality words.

## 1.5.0 - 20.12.2026

Version `1.5.0` / `versionCode 20` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Qtide's own service names and icons:** the app UI, help, README and website now show the
  music services as **Deeza**, **Kobuz**, **Tydal**, **Appel Music** and **Amazin Music**
  (Appel ID, Appel devices, ...). Module manifests use `Qtide Deeza` ... `Qtide Amazin Music`,
  and every Mochy module icon and banner is an original letter tile published from the Qtide
  Pages site. Link slugs (`/deezer`, `/qobuz`, ...), manifest ids (`qtide-deezer`, ...) and the
  real sign-in hosts are unchanged, so existing Mochy, BitChord and LastWave links keep working.

## 1.4.9 - 20.12.2026

Version `1.4.9` / `versionCode 19` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Highest available quality for every request (quality is a floor, not a ceiling):**
  - The requested quality is now the minimum: Qobuz always starts at 24-bit/192 kHz
    (`27 → 7 → 6`) and Tidal `LOSSLESS` and above start at Hi-Res (`HI_RES_LOSSLESS →
    LOSSLESS → …`), stepping down only when the account, plan or the track's licence refuses
    a rung. `TrackMatcher` keeps the higher-resolution edition (`sampleRate`/`bitDepth`) on an
    ISRC collision and ranking tie-breaks by resolution.
  - No service ever advertises a tier it does not have: Deezer (no Hi-Res; top rung FLAC
    16-bit/44.1 kHz) and Amazon Music manifests/quality options never list Hi-Res, and Hi-Res
    or Atmos requests for Deezer are clamped to Lossless. Legacy third-party modules that still
    show a Hi-Res chip for Deezer are clamped server-side to Deezer's real top rung.
- **Qobuz account info and delivered stream:**
  - Sign-in stores the account quality summary (plan, e.g. Hi-Res up to 24-bit/192 kHz) and
    the service detail page shows it as **Account quality**, next to a new **Last delivered**
    row taken from server stats (format, bit depth and sample rate of the most recent stream,
    e.g. `24-bit · 192 kHz · FLAC`).
  - Every stream writes a `stream <service> requested=<tier> delivered="…" label="…"` line to
    the app log; `ServerStats.recordDelivered` keeps the last delivered stream per service.
- **Background survival (aggressive OEM battery savers: Vivo Funtouch/OriginOS, Xiaomi
  MIUI/HyperOS and similar):**
  - The server returns `START_STICKY` while the user wants it running (explicit stop and idle
    auto-stop clear the persisted `server_should_run` flag); foreground promotion is guarded
    against `ForegroundServiceStartNotAllowedException`. A 15-minute inexact watchdog
    (`AlarmManager.setAndAllowWhileIdle`) brings a killed server back even in Doze, and the
    boot receiver also restarts after an app update (`MY_PACKAGE_REPLACED`).
  - New **Battery protection** card on Home and **Settings → Server** (and direct battery
    request from the onboarding Permissions step): battery-optimization exemption,
    manufacturer-specific autostart/background screen (Xiaomi/Redmi/POCO, Vivo/iQOO,
    Oppo/Realme/OnePlus, Huawei/Honor, Samsung, Meizu, Asus; app-info fallback) and
    notifications, with a confirmation tick stored per build fingerprint and reset after a
    system update. Manifest adds `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and `<queries>` for
    the OEM settings packages.
  - Diagnostics gains a **System & background** section: battery exemption, notification
    state, free memory and app heap, and Android 11+ historical process exit reasons
    (`ActivityManager.getHistoricalProcessExitReasons`: reason, status, PSS/RSS, description).
    `onTrimMemory` levels are logged and these lines are added to the shared support report.
- Docs, in-app help (EN/TR) and troubleshooting updated for floor semantics, account quality /
  last delivered, stream log lines and the battery guide.

## 1.4.8 - 20.12.2026

Version `1.4.8` / `versionCode 18` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Amazon Music support (new service):** Amazon Music accounts can now be connected and
  served to **Mochy** (`/<K>/amazon`), **BitChord** (`/<K>/bc/amazon`) and **LastWave**
  (`/<K>/lw/amazon`), with their own manifest (`qtide-amazon`), brand glyph/icon, onboarding
  and service screens.
  - **Sign-in:** **Services → Amazon Music → Sign in** picks the marketplace (country
    defaulted from the device locale) and opens Amazon's own login page in a locked-down
    in-app browser (Amazon hosts and CDN/asset hosts over HTTPS only; file access, form
    saving and mixed content off; cookies and storage cleared when leaving). The
    `/ap/maplanding` callback is recognised only on an Amazon host and with the
    `openid.oa2.authorization_code=` parameter; the one-time code is exchanged for device
    credentials on a background thread. One Amazon account is active at a time; sign-out
    deletes the session.
  - **Credentials:** the OAuth session (device registration, access/refresh tokens) is stored
    only as the AES-GCM encrypted `amazon.credentials` secret (Android Keystore key) and is
    included in `.qtidebak` backup/restore; the in-process session and cached manifests are
    dropped on sign-out and after a restore.
  - **Quality:** `lossless` → UHD/HD FLAC, `high` → SD, `low` (Data saver) → LD,
    `atmos=auto` → `SPATIAL_ATMOS` (Dolby Atmos E-AC-3 JOC or 360 Reality Audio). The
    delivered codec, spatial mode and label are the real ones and feed ranking; a stereo
    fallback is reported honestly.
  - **Streams and downloads:** DASH manifests are resolved per track, the Widevine L3
    license is exchanged on the device (embedded generic `device.wvd` blob in
    `qtide_amazon_wv.py`, with the revocation/update note in its docstring, README, privacy
    note and third-party notices), CENC segments are decrypted and remuxed on the phone into
    one native file: `.flac` (UHD/HD FLAC), `.eac3` (Dolby Atmos), `.ac4` (360 Reality
    Audio), `.m4a` (AAC fallback), with matching `Content-Type`/`Content-Disposition`.
    Playback requests get a playable MP4 wrapper (`.m4a`, separate `:play` / `:atmos-play`
    cache entries).
  - **Implementation:** Python modules `qtide_amazon.py`, `qtide_amazon_api.py`,
    `qtide_amazon_media.py`, `qtide_amazon_remux.py`, `qtide_amazon_wv.py` behind the thin
    `AmazonEngine` / `ChaquopyAmazonEngine` / `AmazonClient` layer (same pattern as Apple
    Music); no new pip dependencies. Python tests live outside the app and were run locally
    (26/26 bridge/pipeline tests, remux validated against the TypeScript addon fixtures).
- **Port fallback and server port picker:**
  - If the configured port (default `8765`) is already in use, the server no longer fails:
    `LoopbackHttpServer` catches `BindException` and tries the next ports (`8766`, `8767`, …,
    up to 16 attempts), then binds the first free one. Other bind errors still propagate.
  - Home, the notification, **Add-ons** links, Diagnostics and the onboarding finish card
    all use the port that was really bound; the log notes `port … is in use; server moved
    to …`.
  - **Settings → Server → Advanced → Server port** sets the preferred port (1024–65535;
    other values are ignored/fall back to 8765). Saving restarts a running server and
    updates the links.
- **Docs and help:** README, Setup, Troubleshooting, Privacy note, Help pages (EN/TR), the
  website (`docs/index.html`, generated `setup.html`, `troubleshooting.html`,
  `privacy.html`), `docs/icon-sources.md` and `THIRD_PARTY_NOTICES.md` cover Amazon Music,
  the embedded Widevine L3 notice, port fallback and the port picker.
- **Tests:** new `AmazonClientTest`, `ManifestBuilderTest`/`QualityTest`/
  `LastWaveProtocolTest` Amazon cases, `AmazonWebPolicyTest`,
  `LoopbackHttpServerTest.candidatePortsWalkForwardAndStopAtTheConfiguredLimit` and
  `fallbackAttemptsZeroKeepsTheOldStrictBehaviourOnEphemeralBind`, the host/port update check
  in `MediaRouteTest`, and `SettingsIdleTest.serverPortDefaultsTo8765AndAcceptsOnlyUserPorts`.

## 1.4.7 - 20.12.2026

Version `1.4.7` / `versionCode 17` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Apple Music fill timing diagnostics:** every successful Apple cache fill now appends a
  non-secret `timing …` note to its `fill cache apple …` line, for example
  `— timing total=6036ms setup=…ms control=…ms segments=…ms(download=…ms finalize=…ms)
  verify=…ms describe=…ms other=…ms`. Phase meanings:
  - `setup` — Hiro runtime creation + run context (session/store load),
  - `control` — dispatch, master/playlist selection, content keys,
  - `segments` — download + decrypt + write of the HLS segments, split into `download`
    (time spent waiting for segment bytes) and `finalize` (fragmented-MP4 → faststart M4A
    rewrite),
  - `verify` / `describe` — artifact verification and format sniffing,
  - `other` — the remainder up to `total`.
  Timing wrappers are installed per download from `qtide_apple.py` and restored afterwards;
  no vendored `hiro/` file is modified. A failed fill clears the previous timing.
- **No playback/download behaviour changed** in this release; it exists so the next device
  log shows which Apple phase dominates the 3.7–11 s first-play wait seen in the 1.4.6 log
  (fills for 11–56 MB tracks took 3.7–11 s, and the first audio range request waits for the
  whole fill).
- **Tests:** `AppleClientTest.fillNoteReportsDownloadPhaseTimingAndClearsOnFailure`.

## 1.4.6 - 20.12.2026

Version `1.4.6` / `versionCode 16` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Idle auto-stop now applies with LAN sharing on or off:** in 1.4.5 it only ran while LAN
  sharing was enabled. It is now a separate **Idle auto-stop** section under
  **Settings → Server** (not tied to LAN sharing): default **30 minutes**, choices
  5 / 10 / 15 / 30 / 60 minutes or **Never**. Active requests, transfers, downloads and the
  wake lock keep the server running, each new request resets the timer, and on expiry the
  server stops, the foreground service stops and the notification is removed.
- **LAN links web page (`/`):** the local server now serves a small self-contained HTML page
  at `http://<lan-ip>:8765/` (e.g. `http://192.168.1.20:8765/`, and `http://127.0.0.1:8765/`
  on the phone). It lists every Mochy, BitChord and LastWave link for all four services plus
  the BitChord share codes, each with a **Copy** button, built from the validated `Host` of
  the request, and follows the app language (EN/TR). `/index.html` is an alias. Responses are
  `text/html; charset=utf-8` with `Cache-Control: no-store`, `Referrer-Policy: no-referrer`,
  `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` and a no-external-resource CSP.
  Host validation is unchanged (loopback names always, the phone's own LAN IPv4 only while
  LAN sharing binds `0.0.0.0`), but the page contains the `pathKey`: anyone on the same
  network who can open it gets the links, and Home + docs say so. The Home LAN warning now
  shows the page address.
- **Docs:** README, Setup Guide, Troubleshooting, Privacy note, the site index and Help
  (EN/TR) describe the standalone idle auto-stop and the LAN links page.
- **Tests:** links page rendering (every service/target, share codes, EN/TR, HTML escaping,
  security headers), root route over loopback + LAN `Host` + `HEAD`/`index.html`, and the
  idle policy without a LAN flag.

## 1.4.5 - 20.12.2026

Version `1.4.5` / `versionCode 15` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **LAN sharing (optional, off by default):** **Settings → Server → LAN sharing** binds the
  local server to `0.0.0.0` (default stays `127.0.0.1`) and restarts it on change. The `Host`
  check keeps DNS-rebinding protection: loopback names are always accepted, and while bound to
  the wildcard the device's own current LAN IPv4 addresses are accepted too (cached 10 s);
  anything else gets `400 bad_host`. Every absolute URL in manifests, stream/DASH/segment
  responses is built from the validated `Host`, so Mochy `/`, BitChord `/bc/` and LastWave
  `/lw/` links work from desktop BitChord/LastWave on the same network. Home shows the LAN
  address with a copy button, a pathKey security warning and a no-network notice.
- **Idle auto-stop (LAN sharing only):** the server stops itself, removes its foreground
  notification and stops the service after **30 minutes** without requests (default). **Settings
  → Server → Stop server when idle** offers 5 / 10 / 15 / 30 / 60 minutes or Never. Active
  requests, transfers, downloads and the wake lock keep it running; a new request resets the
  timer. With LAN sharing off the server behaves as before.
- **APK size:** R8 minification + resource shrinking (`app/proguard-rules.pro`), no bundled
  `.pyc` sources, compressed native libraries and no Material Icons Extended dependency bring
  all three release APKs under 50 MB: universal **25.7 MB** (26,958,050 B), arm64-v8a
  **21.2 MB** (22,261,232 B), x86_64 **21.4 MB** (22,457,418 B), compared with 59.8 / 47.3 /
  47.4 MB before.
- **Explicit / clean editions:** fixed the ranking that wrote editions to the wrong list
  positions, widened the recognised markers (`Explicit`/`Dirty`/`Parental Advisory`/
  `Clean`/`Edited`/`Censored`/`Radio Edit`, bracket and dash forms), and made twin handling
  keep explicit/clean pairs (same title + main artist + duration ±2 s, or a shared ISRC)
  separate in search and merge while stripping edition markers from queries and titles.
- **Deezer quality diagnostics:** each cache fill logs one line in **Logs** (`cache <service>
  track=<id> quality=… file codec=… mime=… label=… bytes=… ms — <note>`), so it is visible
  whether the service granted the requested format or a lower one; Deezer `fillNote()` reports
  licence/served-format mismatches. Docs also explain BitChord's upgrade audition checks.
- **Docs parity:** README, Setup Guide, Troubleshooting, Privacy note, the generated HTML
  pages, the site index, Help (EN/TR) and the English/Turkish strings cover link formats,
  quality tables, native downloads, explicit policy, LAN sharing + idle auto-stop, the Home
  update card and Discord.
- **Tests:** `LocalHosts`/Host accept-reject and LAN URL generation, loopback URLs when LAN
  sharing is off, idle auto-stop policy (short timeout, activity reset, no stop during
  transfers or with the wake lock held, Never), idle setting choices, Deezer fill-note
  honesty and cache-fill logging. On-device checks (stop + notification removal, desktop
  smoke, R8 release smoke) are listed in the release notes.

## 1.4.4 - 20.12.2026

Version `1.4.4` / `versionCode 14` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Apple Music playback regression fix (seek/scrub):** 1.4.1 had switched every Apple stream
  to the native file wrapper (`.eac3` raw elementary stream for Atmos, `.alac` for ALAC).
  LastWave/BitChord play raw E-AC-3 through Media3's `Ac3Extractor`, which cannot seek, and
  LastWave maps `.alac`/`.eac3` to the wrong MIME. Playback requests (no download intent) now
  fall back to the 1.4.0 MP4/fMP4 wrapper (`.m4a`, `audio/mp4`, E-AC-3 stays inside MP4, ALAC
  MP4 untouched) with a separate `:play` / `:atmos-play` cache entry, so seeking works again.
- **Apple Music download regression fix:** LastWave's Atmos download uses stream intent, so it
  now receives the real MP4/fMP4 `.m4a` it expects (previously the raw `.eac3` was saved as a
  broken `.m4a`); BitChord/Mochy downloads likewise get the MP4 wrapper their downloaders can
  probe. Explicit LastWave downloads (`X-LW-Intent: download` / `LastWave-Downloader` UA) keep
  the native single-file formats: `.eac3` (`audio/eac3`, `Content-Disposition` `.eac3`) for
  Atmos and `.alac` (`audio/mp4`, `.alac`) for ALAC, with `Content-Type` and filename suffix
  matching the actual bytes.
- **Tests:** playback vs native intent for Apple `resolveStream`/`cachedAudioFile` and the
  server round-trip (Atmos MP4 playback bytes, native E-AC-3 extraction, ALAC `.m4a` playback
  vs `.alac` download, headers/cache keys, cache reuse).

## 1.4.3 - 20.12.2026

Version `1.4.3` / `versionCode 13` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **BitChord quality upgrade fix (Deezer):** the Deezer cache fill now publishes
  `<part>.ready` with the full total as soon as the first decrypted stripe lands, so the
  local server answers the upgrade request through the growing-file responder right away
  instead of holding it until the whole FLAC/MP3 finished downloading (which exceeded the
  client's read timeout and made the "Upgrading Quality" badge vanish without an upgrade).
- **BitChord quality upgrade fix (Tidal):** native FLAC files assembled from DASH segments
  now carry the real 36-bit total sample count in STREAMINFO (filled from the
  representation's manifest duration when the init segment leaves it 0). A FLAC with
  `totalSamples = 0` reports no duration to the player, so the upgrade audition waited on
  an unknown length and timed out. Segment probes also retry once, accept servers that
  answer 200 with `Content-Length`, and time out after 10 s instead of 45 s, so the
  growing-file marker is written promptly.
- **BitChord quality upgrade fix (Apple):** stream answers use the quality traits from the
  track's search row, so a lossy-only track is no longer promised ALAC (the client's proof
  rejected the AAC fallback as "promised ALAC, decoder was handed audio/mp4a-latm"), and
  tracks without an Atmos trait are not answered with E-AC-3.
- **Stream JSON:** `/stream` responses now also include `mimeType` (the audio MIME type of
  the served rendition).
- **Tests:** Deezer ready-marker timing, Tidal FLAC total-samples fill, NativeAudio
  36-bit sample count round-trip, Apple lossy-only/Atmos stream honesty, stream `mimeType`.

## 1.4.2 - 19.12.2026

Version `1.4.2` / `versionCode 12` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Shared `TrackMatcher` (all services):** NFKC + Turkish-aware lowercase, diacritic folding,
  punctuation/apostrophe cleanup and whitespace normalization; extras parsed from brackets,
  brackets after a dash and inline (`feat/ft/featuring/with/&`, `remaster/remastered`, `radio
  edit/edit`, `live`, `instrumental`, `demo`, `mono/stereo`, `version`, `prod`, year tags).
  `feat` credits are kept as a secondary signal and titles score in two layers (full title and
  tag-stripped base). Queries expand into raw/cleaned/title-artist/base variants (at most 3
  parallel upstream calls inside a 10 s client budget) and results are merged by id then ISRC.
  Ranking combines normalized title/artist similarity, album, duration hint and ISRC bonus;
  wrong live/remix/instrumental/demo variants are dropped when the original is present.
- **Explicit policy setting:** Settings → General now offers Explicit-first (default),
  Clean-first and No preference; the search ranker applies it live, and explicit/clean query
  hints still win over the policy. Both editions stay in the results.
- **Home update card:** Home watches `updates.state` and shows the version being available,
  downloading (with progress), downloaded or failed, with Download, Cancel, Install (routes to
  the install permission screen when needed), Details (Updates screen) and Later. Later stores
  `settings.updateDismissedVersion`: the same version stays hidden while a newer release shows
  again, and a completed download is never hidden (Install stays visible). Home resume also
  triggers the daily update check when due.
- **Discord:** Home has a Discord community row (opens the invite externally, copy button) and
  the site/docs footers link the Discord invite; TR/EN strings added.
- **Tests:** matching matrix (feat variants, radio edit, `Artist - Song`, remastered Turkish
  titles, `&`/`and`, apostrophes, `Pt. 1`, Turkish characters, wrong live/remix elimination),
  three explicit policies, query expansion/dedupe, Home card transitions + Later persistence,
  Discord link.

## 1.4.1 - 19.12.2026

Version `1.4.1` / `versionCode 11` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Single-file downloads in real formats (all services):** `/stream` URLs carry the real
  extension (`.flac`, `.alac`, `.eac3`, `.m4a`, `.mp3`), every cached response sends
  `Content-Disposition: attachment; filename="qtide-<trackId>.<ext>"` with the matching
  `Content-Type` (Range requests included). Tidal Hi-Res DASH FLAC is remuxed into a native
  `.flac` file (`fLaC` + STREAMINFO + frames); Apple/Tidal Dolby Atmos is unwrapped from the
  MP4/fMP4 container into native `.eac3` (E-AC-3 JOC kept intact); Apple ALAC is validated
  (`alac` atom, bit depth and sample rate) and served as `.alac`; AAC stays `.m4a`, MP3 `.mp3`.
  Qobuz/Deezer FLAC headers are verified and the cache filename, metadata and URL stay
  consistent.
- **Streaming-friendly conversion:** DASH to single-file conversion streams through the
  growing-file responder (`.part` + `.part.ready`), so playback and Range requests can start
  before the whole track is assembled.
- **Deezer quality honesty:** the licence response's granted format is read and used for the
  label, MIME type, extension and cache metadata (FLAC requested but `MP3_320` granted is
  reported as MP3). Downloaded bytes are sniffed (`fLaC`, MPEG sync, ID3) and a mismatch is
  reported with the real format and bitrate. Search results no longer invent FLAC quality.
- **Explicit / clean editions:** version markers `(Explicit)`, `[Explicit]`, `(Clean)`,
  `(Edited)`, `(Censored)` and `(Radio Edit)` are parsed; `explicit`, `clean`, `sansürsüz`,
  `sansürlü` and `uncensored` hints are stripped from upstream queries. Explicit/clean twins
  (normalized title + main artist within ±2 s) are grouped with explicit first and clean kept
  behind it. Tidal dedupe keeps editions apart, Apple/Qobuz/Deezer/Tidal feed the explicit flag
  into the ranking, and the combined JSON writes `explicit: true/false` only when known.
- **Docs:** README, Troubleshooting and the site note native download formats and formats per
  service.

## 1.4.0 - 19.12.2026

Version `1.4.0` / `versionCode 10` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Apple Music:** new optional service backed by the vendored Hiro runtime through Chaquopy.
  In-app Apple ID sign-in (e-mail, password, six-digit two-factor code) without a browser;
  passwords and codes are never stored or logged. The session lives in the app-private
  `filesDir/apple_state/` directory and is excluded from backups.
- **Search and stream:** catalog search and playback in Hi-Res ALAC, Lossless ALAC, High (AAC)
  and Dolby Atmos (E-AC-3 JOC) on the Hi-Res tier; tracks are cached locally and served over
  the loopback server with Range support. Tracks are finalized as defragmented, faststart
  `.m4a` files so Media3-based clients play them; the first play waits for the cache fill to
  complete.
- **Downloads:** search/stream/download routes for `apple`; cached media is served with
  `Content-Disposition: attachment; filename="qtide-<trackId>.m4a"` so downloads are saved as
  playable `.m4a` files. A separate download monitor keeps long fills from blocking search and
  session calls.
- **Device slots:** when Apple's device limit blocks playback or downloads (`device_limit`,
  error 3058), **Services → Apple Music → Apple devices** lists the linked devices and removes
  an old slot after confirmation; identifiers are never shown.
- **Sign-out:** clears only the Apple session and token files; the local device identity is
  kept so the next sign-in reuses the same device slot.
- **64-bit builds:** Chaquopy Python 3.13 ships only 64-bit native libraries, so Qtide now
  targets 64-bit devices (`arm64-v8a`, `x86_64`); release artifacts are `qtide_universal.apk`,
  `qtide_arm64-v8a.apk` and `qtide_x86_64.apk`.
- **Licensing:** the project is now licensed under the GNU Affero General Public License v3.0
  (`LICENSE`), with `THIRD_PARTY_NOTICES.md` covering the bundled AGPL-3.0 Hiro/Kotone
  components.
- **Docs and site:** README, Setup Guide, Troubleshooting, Privacy note, Contributing and the
  GitHub Pages site document Apple Music, device slots, the 64-bit requirement and the
  license; new Apple Music icon and site assets.

## 1.3.2 - 18.12.2026

Version `1.3.2` / `versionCode 9` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Mockup refresh:** all screens follow the approved mockups: floating bottom navigation bar,
  Home with server status card and statistics, Services list and service detail, sign-in
  screens, Settings, Updates, Backup & restore, Help, Diagnostics, Logs, Donate and the
  onboarding wizard.
- **Sign-in:** Deezer and Qobuz open the service's own login page in the in-app browser; e-mail
  + password, ARL, user token and app id:secret live under **Other methods**. Tidal keeps the
  device code with a refresh token under **Other methods**.
- **Settings:** the screen is a short grouped list; General, Server, Data and About open as
  full-screen sub-pages (appearance, language, updates, startup switches, diagnostics, logs,
  cache, backups, privacy, help, donate, GitHub and setup wizard).
- **Add-ons:** the "Connections" tab is now **Add-ons** / **Eklentiler**; target apps are round
  open buttons with a **Change** picker, services are collapsible rows and each link box copies
  with one tap.
- **Onboarding:** seven steps (language, welcome, apps, services, sign-in, permissions,
  summary); Türkçe is listed first; the sign-in step highlights the next service; permissions
  show live status pills; the summary rows for Apps and Services jump back to those steps.
- **Home, Services and Services detail:** refreshed layouts, status pills, activity list and
  quality explanation.
- **Updates:** one morphing lifecycle card (available → downloading → ready to install) with
  release notes and a GitHub link.
- **Backup & restore:** emphasized export card, import block and a "What's in a backup?"
  expandable summary.
- **Help:** rounded search field, accordion topics, search snippets and rewritten help docs
  (EN/TR).
- **Diagnostics:** status line, test blocks, copy/save/share/clear result actions, recent
  errors, server statistics accordion and reset confirmation.
- **Logs:** copy, share and clear actions moved to the top bar; search field stays.
- **Donate:** five verified addresses (BTC, ETH, USDT, SOL, LTC) with one-tap copy boxes, a
  USDT network warning and a plain footnote; no QR codes.
- **Playback fix (Tidal Hi-Res and Dolby Atmos):** DASH manifests are rewritten to point at
  the loopback server and every initialization/media segment is proxied by Qtide
  (`/audio/<token>/d/<index>`, Range/HEAD aware), so apps that sandbox add-on traffic by host
  allowlist no longer block Tidal's signed CDN hosts ("stream interrupted") and Dolby Atmos
  streams play. Signed upstream URLs never reach the client; expired signatures are
  re-resolved transparently on 403/410.
- **Album artwork and metadata:** Tidal's bare cover UUIDs are expanded to
  `resources.tidal.com` image URLs; Deezer tries every `cover` size and Qobuz falls back from
  the track image to the album image and smaller sizes; plain-HTTP cover links are upgraded to
  HTTPS. Search results now also return `albumArtworkURL` (alias of `artworkURL` for Mochy and
  BitChord), `explicit`, `bitDepth` and `sampleRate` where the catalogue provides them. Mochy
  manifests declare the cover CDNs in `domains` plus public HTTPS `icon` and `banner` links.
- **Brand art:** new Qtide mark (ring, play triangle, wave tail), new adaptive launcher icon
  (violet gradient + white mark + monochrome layer), recreated Mochy module icons and banner,
  and refreshed README logos, all reproducible with `tools/make-art.py`.
- **Docs and cleanup:** README, Setup Guide, Troubleshooting, Privacy note and Contributing
  updated for Add-ons, browser sign-in and the Settings sub-pages; unused drawables removed.
- **Release:** the repository is public and ships GitHub Releases with three signed APKs:
  `qtide_universal.apk` (every bundled ABI), `qtide_arm64-v8a.apk` (arm64-v8a split) and
  `qtide_x86_64.apk` (x86_64 split). The in-app updater prefers the universal asset.

## 1.3.1 - 18.12.2026

Version `1.3.1` / `versionCode 8` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
`HttpClient.USER_AGENT`).

- **Connections:** shows every selected target app (Mochy, BitChord, LastWave) instead of a
  single target selector; each service lists one labelled link/code row per selected target
  plus "Open <app>" shortcuts for installed targets. Home "Copy links" copies all selected
  targets.
- **Fixes:** diagnostics searches parse full responses (90 s timeout) and results survive
  rotation; service detail keeps Sign out and shows per-service activity on account errors;
  onboarding retry no longer matches a stale server error; settings switches and cache
  steppers update live and cache limits trim immediately; backup restore stores secrets
  atomically and reapplies the restored language; update download cancel race and
  "install unknown apps" handoff; help search flash and intro search; log clear removes log
  files; Tidal device-code retry after network errors; Deezer WebView Close cancels sign-in.

## 1.3.0 - 18.12.2026

UI redesign phases 2–10 (`qtide-ui-tasarim-plani.md`): the app moves to the new Material 3
Expressive design system, adds LastWave target support, richer diagnostics/logs, a Help center,
encrypted backups, update checking and a crypto donation page. The `/<K>/<svc>` and
`/<K>/bc/<svc>` protocols, account storage and `pathKey` are unchanged; existing accounts,
settings and cache are kept. UI strings default to English with Turkish (`values-tr`)
maintained at full key parity (548 keys each).

### Navigation, Home and onboarding
- **Shell and Home:** bottom tabs Home / Connections / Settings with a 600 dp centered content
  column, single emphasized HERO surface per page, staggered entrance animations and flat
  list rows. Home shows the server hero with live stats (uptime, requests, bytes sent),
  target selection, a 2×2 quick-action grid, accent-colored service rows and account health.
- **Account health and notifications:** lightweight per-account health checks (last check,
  cooldown, batch verify) and notification actions limited to Restart / Stop.
- **Onboarding:** dynamic 6/7-step flow with a language step (English / Türkçe, always shown
  in their own language), flat step progress and the single emphasized action card.

### Targets and services
- **LastWave support:** new target routes/protocol handling and UI alongside Mochy and
  BitChord; supported services are Deezer, Qobuz and Tidal.
- **Diagnostics & Logs:** flat grouped tests with a single result action group, stream/range
  diagnostics, log level filters, search, copy and "save log to file".

### Help, backup, updates and donations
- **Help center:** searchable, expandable topics parsed from bundled English/Turkish
  markdown, with a "Still need help?" card that opens GitHub or copies a diagnostics report.
- **Encrypted backup (`.qtidebak`):** export and two-step import over settings, accounts and
  secrets. Envelope `qtide-backup` v1, PBKDF2-HMAC-SHA256 (210 000 iterations), AES-256-GCM
  with bound AAD; health state resets and the server restarts after a restore.
- **Updates:** Settings → Updates checks `ggottes/qtide` GitHub Releases (at most once per
  24 h on launch, can be turned off), shows release notes, streams the APK to
  `files/updates/` with progress/cancel, verifies SHA-256 (or size) and hands it to the
  system installer via FileProvider and `REQUEST_INSTALL_PACKAGES`. A dismissible banner on
  Home and an emphasized Settings row surface available updates. With the repository private
  (no releases yet) the check ends in a friendly "Could not check for updates" state.
- **Donate:** "Support Qtide" page with configurable crypto addresses (`DonationConfig`),
  full-address copy boxes, a network warning and a voluntary-donation footnote. No payments
  happen in the app; blank addresses are hidden.

### Version and tests
- Version `1.3.0` / `versionCode 7` (`app/build.gradle.kts`, `QtideVersion.MANIFEST`,
  `HttpClient.USER_AGENT`); Settings shows `Version 1.3.0 (7)`.
- New tests: `UpdateRepositoryTest` (release JSON parsing, 404 vs. error, draft/prerelease
  skip, asset/digest selection, version comparison) and `DonationConfigTest`;
  `:core:test`, `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug` green.

## 1.2.0 - 18.12.2026

Tidal Hi-Res playback fix and Dolby Atmos support. Mochy code, the `/<K>/<svc>` and
`/<K>/bc/<svc>` protocol, manifest `quality` options, account/token storage, `pathKey`,
settings and cache are unchanged; new protocol fields are additive. Plan: `14-tidal-atmos.md`.

### Tidal Hi-Res fix
- **Hi-Res client pair:** `TidalAuth.HIRES_SECRET` fixed to the canonical 44-character public
  value (the previous 45-character value made token exchange fall back to 400, silently
  dropping to the CD token → the Hi-Res rung became AAC 256). Token mapping: `HI_RES*`/`HIGH`
  → Hi-Res token, `LOSSLESS`/`LOW` → CD token; OpenAPI `trackManifests` uses the Hi-Res token.
- **Catalog modes:** `/v1/tracks/{id}` is read both as a top-level object and as the legacy
  `data` array; `audioModes`/`audioMode`/`audioQuality` feed the ladder (`HIRES_LOSSLESS`+`LOSSLESS`,
  `LOSSLESS`, `STEREO`, `DOLBY_ATMOS`).
- **Codec-aware DASH:** `TidalDash` parses XML safely (DOCTYPE/entities disabled), rejects
  `ContentProtection`, reads namespace-prefixed tags, AdaptationSet inheritance and the
  representation id pattern (`FLAC…,rate,depth`); picks `codec`/`sampleRate`/`bitDepth`/`channels`
  from the best audio representation. The tag and `codec` now report the real codec (`flac`,
  `eac3-joc`, `aac`, `alac`); legacy Hi-Res DASH streams (no codec attribute) are treated as
  FLAC with a Hi-Res grant. Relative `<BaseURL>`/`initialization`/`media` values are converted
  to absolute URLs; DASH is served via `/audio/<token>.mpd`, `data:` URLs are never written to
  the response.
- **OpenAPI Hi-Res fallback:** if the standard rung cannot deliver any FLAC for a Hi-Res
  request, `trackManifests` `FLAC_HIRES`/`FLAC` (data-URI DASH) is tried; `DOWNLOAD` → `PLAYBACK`,
  retry on `PREREQUISITE_MISSING`/403/404/405, `PREVIEW` refusal, 401 asset-not-ready
  (`subStatus 4005` / "not ready") retry and a one-time session refresh are applied.

### Dolby Atmos (Tidal)
- `/stream?atmos=auto|on|1|true` (BitChord `auto`, Mochy mix chip) + if the track has a
  `DOLBY_ATMOS` catalog entry, OpenAPI `trackManifests` is fetched with `formats=EAC3_JOC` for
  E-AC-3 JOC DASH; the data-URI is decoded with strict base64/size/UTF-8 rules. Response:
  `format: "dash"`, `codec: "eac3-joc"`, `container: "mp4"`, `manifest: "dash"`,
  `quality: "Dolby Atmos · E-AC-3 JOC"`, `audioQuality/audioMode: "DOLBY_ATMOS"`,
  `audioModes: ["DOLBY_ATMOS"]`, `atmos: true`.
- If there is no Atmos mix, the manifest cannot be fetched or is DRM-protected, or `atmos` is
  off, playback falls back to the normal stereo rung (no error). `CLIENT_NOT_ENTITLED`/4022 is a
  permanent refusal, 429 rate-limit → stereo fallback.
- `audioMode`, `audioModes`, `atmos` fields added to `/search` rows; an Atmos row carries
  `format: "eac3-joc"`, `audioQuality: "DOLBY_ATMOS"`, `audioMode: "DOLBY_ATMOS"`,
  `audioModes: ["DOLBY_ATMOS"]`, `atmos: true`. Stereo/Atmos twins stay separate; duplicate
  catalog rows of the same mix (title+artist+duration+quality+mode) are deduplicated.
- Additive `audioQuality`, `audioMode`, `audioModes`, `atmos` fields added to the `/stream`
  response (omitted when absent). No `atmos` setting is defined in the manifest; BitChord adds
  `atmos=auto` itself if the device supports it, the `quality` options (`hires,lossless,high,low`)
  stay the same.
- `ServiceBackend.resolveStream(trackId, quality, atmosWanted)` defaults to the legacy 2-argument
  method; Deezer/Qobuz/Dummy are unaffected.

### Diagnostics and version
- Diagnostics → Tidal Search output shows track/Atmos/Hi-Res counts and the first row's
  quality/mode/atmos info; the Tidal Stream test uses `atmos=auto` and shows
  `audioQuality`/`audioMode`/`audioModes`/`atmos` and the namespace-prefixed `BaseURL` count
  (never contains token/account values).
- Tidal service descriptions mention Dolby Atmos.
- **Mochy package name:** the target app inventory and `<queries>` use `com.mochy.mochymusic`
  (with `.profileable`, `.debug` variants) for Mochy; Mochy did not show as installed because
  of the wrong `com.mochyy.mochymusic`.
- Version `1.2.0` / `versionCode 6` (`QtideVersion.MANIFEST`, `HttpClient.USER_AGENT`).

### Localization
- The UI now defaults to English (`res/values/strings.xml`); Turkish is kept for Turkish-locale
  devices (`res/values-tr/strings.xml`). Hardcoded user-visible texts (Deezer/Tidal sign-in
  errors, Diagnostics tests and report lines) were moved to string resources.
- Deezer sign-in failures now carry a structured `DeezerFailure` reason from `:core`; the app
  maps it to localized strings. Core diagnostics texts were translated to English.
- `README.md`, `CHANGELOG.md` and the files under `docs/` were translated to English (file
  names and links are unchanged).

### Tests
- New: `TidalAtmosTest` (9 tests), `TidalDashTest` extensions, search twin/deduplication,
  client pair length/uniqueness, JSON additive fields, `atmos` query routing.
- `:core:test` 241 tests (1 live test skipped), `:app:testDebugUnitTest` 43 tests;
  `:app:assembleDebug`, `:app:assembleRelease` (signed, v2, same certificate), `:app:lintDebug`
  0 errors / 17 warnings.

## 1.1.0 - 18.12.2026

Material 3 Expressive UI refresh, new navigation and 6-step onboarding. Mochy code, the
`/<K>/<svc>` and `/<K>/bc/<svc>` protocol, account storage format, `pathKey`, settings and
cache are unchanged; existing accounts are kept after the update. Includes the Deezer hotfix
(`1.0.1`).

### UI and navigation (ui-1 … ui-7)
- **System bars / edge-to-edge (ui-1):** every screen uses `QtideScaffold` + a Material 3 top
  bar; title, content, Snackbar, bottom action bar and keyboard never sit under the status bar,
  cutout, navigation bar or notification panel (gesture + 3-button).
- **Design system (ui-2):** `QtideTheme` (`MaterialExpressiveTheme`, `MotionScheme.expressive()`),
  Qtide brand palette + Android 12+ dynamic color (can be turned off), System/Light/Dark theme
  mode, expressive typography/shapes, shared components (`ExpressiveTopBar`, `StatusPill`,
  `BrandTile`, `SettingRow`/`SwitchRow`, `ActionCard`, `EmptyState`, `LoadingState`,
  `StepProgress`, `StepperRow`), 5 brand glyphs and an adaptive launcher icon, Snackbar instead
  of Toast.
- **Bottom tab navigation (ui-3):** `ShortNavigationBar` with **Home / Connections / Settings**;
  the bottom bar is shown only on root tabs. The `manual` route and placeholder sign-in screen
  were removed.
- **Connections tab (ui-3):** Mochy | BitChord `ButtonGroup` picker; only the selected target's
  links (Mochy link or BitChord link + share code), copy Snackbar, "How to add?" expandable
  guide, server-off warning and "Open Mochy" / "Open BitChord" buttons when installed. Links are
  now copied only here (and in Diagnostics).
- **Service detail (ui-3):** brand tile + status pill, account card (when connected **Verify
  account** with the real `ServiceBackend.verify`; confirmed **Sign out / remove account** in
  the overflow menu), expandable "How is quality selected?" and "Recent activity" (last 5
  requests).
- **Settings (ui-3):** Appearance (theme + dynamic color), Server, Cache (confirmed clear +
  Snackbar), Diagnostics & logs, Advanced (BitChord authentication, show onboarding again),
  About (version, GitHub, in-app privacy note). Start/Stop live only on Home.
- **Diagnostics and Logs (ui-3):** collapsible service sections, `CircularWavyProgressIndicator`
  on the running button while a test runs, "Recent errors" and "Recent log (50)" cards; the last
  10 WARN/ERROR lines are appended to the report (masked).
- **Home (ui-4):** only three sections — server hero card (Stopped: **Start server**, Starting:
  `LoadingIndicator`, Running: **Stop** + `SplitButton` menu [Restart, Diagnostics, Server
  settings], PortBusy/Error: **Try again**; inline hint if notifications are off), three compact
  service rows (**Sign in** if not signed in, chevron when connected) and a connections shortcut.
  If no target is selected, **Select** opens the target picker page; the setup card closes when
  copying is done or via **Hide**.
- **Target app inventory (ui-5):** `TargetApps` + `<queries>` (7 packages, no
  `QUERY_ALL_PACKAGES`): Mochy (`com.mochyy.mochymusic`, `.profileable`, `.debug`) and BitChord
  (`com.music.bitchord`, `.benchmark`, `com.dev.bitchord`, `.benchmark`) in preference order
  release > profileable > debug > benchmark. `TargetPickerSheet` lists installed apps with their
  real icon under "Installed" and the rest under "Not installed"; the choice is persisted as
  `target_mochy` / `target_bitchord`; the Connections default target comes from the saved
  choice and shows a note if not installed.
- **Onboarding wizard (ui-6):** 6 steps — Welcome (privacy note) → Which apps? (installed/not
  installed sections, real icons, **Scan again**, **Skip for now**; installed ones preselected) →
  Which services? (multi-select, connected accounts "Connected") → Sign-in queue (existing
  sign-in screens in onboarding mode: "Sign-in 1/2 · Deezer" row + **Skip for now**; after
  sign-in the account is verified as saved) → Permissions (notifications + battery, live status
  and refresh) → Summary & start server (waits up to 3 s for Running; **Try again** and **Finish
  anyway** on PortBusy/error/timeout). The step and skipped services survive rotation/process
  death via `SavedStateHandle`; re-running from Settings pre-fills the selections, does not
  restart a running server and never deletes accounts. Pure logic is tested with `OnboardingPlan`
  + `OnboardingPlanTest`.
- **Polish (ui-7):** dead string cleanup, font 200% / contrast / touch target review,
  documentation updates, version `1.1.0` / `versionCode 4` (`QtideVersion.MANIFEST`,
  `HttpClient.USER_AGENT`).

### Tests
- `:core:test` 223 tests (1 live test skipped), `:app:testDebugUnitTest` 42 tests (including
  `TargetAppsTest` + `OnboardingPlanTest`); `:app:lintDebug` 0 errors, 17 warnings.

## 1.0.1 - 18.12.2026

Deezer e-mail/password sign-in fix (hotfix). Mochy code, the `/<K>/<svc>` protocol, account
storage format and existing accounts are unchanged.

### Deezer sign-in (deezer-1 … deezer-4)
- `DeezerAuth.login` was split into three stages (`AUTH_PAGE` → `PASSWORD_CHECK` → `ARL_FETCH`);
  each refusal returns as a `DeezerLoginResult.Failed` with stage, numeric code, retryable,
  captcha and web-fallback-suggestion flags. Messages are fixed text; they never contain the
  password, md5, hash, token, `sid`, URL or raw Deezer/IOException text.
- `DeezerCookieJar`: all cookies set by `auth.php`/`user_auth.php` (`sid`, `dzr_uniq_id`,
  `_abck`, `bm_sz`, …) are collected case-insensitively and forwarded to later stages.
- Redirects are followed manually: at most 3 hops, only HTTPS `deezer.com`/`*.deezer.com`;
  cookies from every hop are collected and `Authorization` is never sent to a different host.
  `HttpClient.get` gained a backwards-compatible `followRedirects` option.
- Error mapping: `error.code` 160 / `authenticate user failed` → "Incorrect email or password.",
  150 / `wrong hash` → code 150 + web fallback suggestion; captcha, HTTP 429, network/TLS/timeout
  and HTML challenges are handled separately. In stage 3, `error` is checked before `results` is
  read and the ARL shape is validated.
- Sign-in screen: stage labels ("Opening Deezer session…", "Checking email/password…",
  "Getting token…"), stage/code line under the error, show/hide password, autocorrect and
  auto-capitalization disabled on the e-mail and password keyboards; total timeout 45 seconds.
  The ARL suggestion counts only real password refusals (network/timeout/captcha do not count).
- Safe diagnostics: `account` logs contain only `stage=… result=failed code=… exception=Class`
  metadata; the last warnings/errors are appended to the Diagnostics report.
- **Sign in from the Deezer page** (WebView fallback): Deezer's own login page opens in-app
  (`FLAG_SECURE`, autofill off, only HTTPS `deezer.com` links stay inside, others open in the
  browser); the `arl` cookie captured from `www.deezer.com` goes through the existing
  verify/store path. The WebView is destroyed on exit, its history and Deezer cookies are
  cleared; Qobuz cookies are untouched.
- Version `1.0.1` / `versionCode 3` (`QtideVersion.MANIFEST`, `HttpClient.USER_AGENT`).

## 1.0.0 - 18.12.2026

First stable release: Deezer, Qobuz and Tidal accounts are served to Mochy and BitChord through
a local server on the phone itself (`127.0.0.1:8765`). No code changes are made to Mochy; all
accounts and sign-ins live inside the Qtide app.

### Phase 0 — Preparation and project skeleton
- Two-module Gradle project: `:core` (pure Kotlin/JVM) + `:app` (Android, Jetpack Compose Material3).
- `com.qtide.app`, minSdk 26, compileSdk/targetSdk 36.

### Phase 1 — Local HTTP server + dummy service
- HTTP/1.1 server bound to loopback only (`127.0.0.1`); Host, path and method checks.
- Protocol skeleton: manifest, search, stream, `/audio/<token>`, `/health`; end-to-end tests with
  a dummy backend.

### Phase 2 — App shell and security
- Onboarding (notification permission, battery optimization, start server), home screen,
  settings, log screen.
- Foreground service + persistent notification; link copying; log masking; `pathKey` persistence.
- Secrets stored encrypted with AES-GCM using an Android Keystore key; `allowBackup=false` and
  backup exclusion rules.

### Phase 3 — Shared infrastructure and protocol layer
- `ServiceBackend` contract, `SecretSource` (live secret reading), quality ladder structures.
- `UpstreamProxy`: 206 relay, slicing an upstream 200, 416, single re-resolve on 401/403/404/410,
  429 `Retry-After`, 504.
- `DownloadJobs`: single job per key, 2 workers, 32-queue, one IO retry, 120 s timeout.
- `TokenManager` (expiring media tokens), `AudioCache` (LRU disk cache, atomic `.part` write),
  `Router`/`Handlers`.

### Phase 4 — Qobuz
- `QobuzAuth`: in-app token exchange, verification, callback URL check.
- `QobuzClient`: search, track info, signed file URL, quality ladder, FLAC metadata.
- Sign-in screen: embedded WebView (only `qobuz.com` HTTPS), browser + paste-token fallback,
  `FLAG_SECURE`.

### Phase 5 — Deezer
- `DeezerAuth`: e-mail/password session (password never stored/logged), ARL fallback.
- `Blowfish` + `DeezerDownloader`: 8 MB Range chunks, decrypting 6144-byte stripes, FLAC/MP3_320/MP3_128/MP3_MISC ladder, preview refusal.
- Sign-in screen: e-mail/password, timeout and ARL suggestion after 3 failures, `FLAG_SECURE`,
  autofill and copying disabled.
- Deezer tests and "Recent errors" list on the Diagnostics screen.

### Phase 6 — Qobuz end-to-end verification
- Tests and diagnostic buttons for Qobuz streaming, Mochy/BitChord links and error cases.

### Phase 7 — Tidal
- `TidalAuth`: device-code sign-in (link.tidal.com confirmation), refresh token exchange, country info.
- `TidalClient`: search, quality ladder filtered by `audioModes`, DASH/BTS streaming, FLAC priority, AAC fallbacks.
- `TidalDash`: absolutizing relative `BaseURL`/`media`/`initialization` addresses.
- Sign-in screen: large user code, opening with Custom Tab, interval polling, `slow_down`,
  cancel, new code, paste-refresh-token fallback.

### Phase 8 — BitChord authentication
- `BitChordAddonAuth`: JWKS cache (1 hour, refreshed every 5 minutes for an unknown `kid`),
  Ed25519 (EdDSA) JWT verification, `v1.<ms>.<r||s>` P-256 proof verification, 401
  `WWW-Authenticate: BitChord ...` / 503 `unavailable` responses.
- `/bc/...` search/stream endpoints depend on the `bitchord_auth_enabled` flag; Mochy links,
  manifests and `/audio/...` are unaffected.
- "BitChord authentication (experimental)" in Settings (off by default) and "BitChord auth test"
  in Diagnostics.

### Phase 9 — Resilience, security and performance
- Server limits: 8 workers, 32 queue (503 `busy` + `Retry-After` when full), 8 KiB request line,
  16 KiB headers, 64 headers (431 if exceeded), 256-character search query, 64-character track id.
- `DownloadJobs.shutdownNow()` cancels pending jobs; `TokenManager` holds at most 500 tokens
  (expired and oldest entries are evicted).
- Deezer downloads are now written chunk by chunk to a `.part` file instead of a single in-memory
  buffer, and decryption happens while streaming (low RAM peak even for 25–100 MB FLAC).
- Foreground service: `PARTIAL_WAKE_LOCK` renewed while requests continue, `START_NOT_STICKY`;
  the server recovers automatically when the app opens; "Start on device boot (experimental)"
  option (`BOOT_COMPLETED`).
- `Range` behaviour documented: single range, first range for multi-range, `bytes=-N`, 416 for
  unsatisfiable ranges.
- Load tests: 200 sequential Range requests, 16 parallel Range requests, 8 parallel readers +
  concurrent Deezer download.
- Security audit: secret/log scan, backup exclusion, loopback-only cleartext network, WebView
  origin restrictions, `FLAG_SECURE` on sign-in screens.

### Known limitations
- The server listens only on this phone (`127.0.0.1:8765`); the port cannot be changed.
- `Settings → Security & privacy → Allow HTTP` must be on in Mochy; without HTTP permission Mochy
  cannot connect to the loopback address.
- Old Qtide zip (code) modules are not used in this architecture and must be removed from Mochy.
- In Tidal DASH streams the segment URLs belong to the Tidal CDN and may expire; if long tracks
  stall, restart the track (there is no segment proxy yet).
- BitChord addon authentication is experimental: if the real BitChord version does not add
  signature headers to loopback requests, the flag must stay off.
- Live account tests (Deezer/Qobuz/Tidal/BitChord) need account details and therefore do not run
  in automated tests; they are verified by the user on the phone.
