# Contributing to Qtide

Thanks for your interest in improving Qtide! Bug reports, fixes, documentation updates and
translations are all welcome.

## Before you start

- Qtide is an independent Android app. It is not affiliated with, endorsed by or supported by
  Mochy, BitChord, LastWave, Deeza, Kobuz, Tydal or Appel Music.
- **Never commit secrets or personal data:** no `keystore.properties`, `local.properties`,
  `*.jks` / `*.keystore` files, APKs, account e-mails, passwords, two-factor codes, ARL
  cookies, Appel Music sessions (`apple_state/`), user tokens, refresh tokens or `pathKey` values.
  Signing material and local SDK paths belong outside the repository.
- By contributing, you agree that your contributions are licensed under the
  [GNU Affero General Public License v3.0](LICENSE). Bundled third-party components (notably
  Hiro under AGPL-3.0) remain under their own licenses; see
  [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Reporting a bug

Open an issue with:

- Qtide version (Settings → About), Android version and phone model
- which target app (Mochy, BitChord or LastWave) and which service (Deeza, Kobuz, Tydal or
  Appel Music) is affected
- clear steps to reproduce and what you expected to happen
- a **Diagnostics → Copy report** output (the copy icon in the Results header) if relevant — the
  report masks secrets, but review it once before posting
- screenshots or screen recordings where useful (sign-in screens block capture by design)

## Development setup

Requirements: JDK 17+, Android SDK (compile SDK and build tools from the Gradle configuration),
Git, and **Python 3.13** (64-bit) for the embedded Appel Music bridge. Point Chaquopy at it with
`python.buildPython=C:/path/to/python.exe` in `local.properties` or the `QTIDE_BUILD_PYTHON`
environment variable (defaults to `python` on PATH). Project root: `qtide-app`.

```powershell
# JVM tests (server, protocols, service clients)
.\gradlew.bat :core:test

# Android unit tests
.\gradlew.bat :app:testDebugUnitTest

# Debug APK → app\build\outputs\apk\debug\app-universal-debug.apk
.\gradlew.bat :app:assembleDebug

# Release APKs → app\build\outputs\apk\release\app-universal-release.apk and
# app-arm64-v8a-release.apk (requires local keystore.properties; unsigned if missing)
.\gradlew.bat :app:assembleRelease

# Android lint
.\gradlew.bat :app:lintDebug
```

Before opening a pull request, run at least:

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

## Project layout

- `core/` — pure Kotlin/JVM module: loopback HTTP server and routing (`server/`), protocol and
  JSON builders (`protocol/`), service clients (`sources/deezer`, `sources/qobuz`,
  `sources/tidal`, `sources/apple`), BitChord verification (`auth/`) and shared utilities
  (`util/`, `net/`).
- `app/` — Android app: Jetpack Compose UI (`ui/`), foreground service and notification
  (`service/`), encrypted secret storage (`data/`), in-app browser sign-in for Deeza and Kobuz
  and in-app Appel ID sign-in (`web/`, `ui/signin/`), the Chaquopy Hiro bridge
  (`server/ChaquopyAppleEngine.kt`), target app definitions and link generation (`util/`).
  `app/src/main/python/` holds the vendored, unmodified `hiro/` and `kotone/` packages and the
  Qtide bridge `qtide_apple.py`; never edit the vendored trees, and keep them free of
  `__pycache__` before committing.
- `docs/` — user documentation in English, the GitHub Pages site (`docs/index.html`,
  `docs/setup.html`, `docs/troubleshooting.html`, `docs/privacy.html`) and brand assets under
  `docs/assets/`. The three documentation pages are generated from `docs/SETUP.md`,
  `docs/TROUBLESHOOTING.md` and `docs/PRIVACY.md` with `node tools/build-site-docs.mjs`; edit
  the Markdown files and re-run the script instead of editing the HTML by hand. The site is a
  black-and-white editorial layout with hand-written CSS and JavaScript; only the Roboto body
  font and Material Symbols icons come from `materialwebunofficial.github.io` (GitHub Pages),
  next to the self-hosted display fonts under `docs/assets/fonts/`.

## Coding guidelines

- Follow the existing Kotlin style and package structure; keep changes focused and small.
- UI work follows the Material 3 Expressive design used in the app: consistent spacing,
  Material Symbols Rounded icons (no emojis), one emphasized surface per screen, flat lists with
  dividers instead of nested cards.
- Add or update unit tests for behavior changes in `core/` and `app/`. Tests must not require real
  accounts, network access or secrets.
- Keep secrets out of logs, error messages and diagnostics. Use the existing masking helpers
  (`LogMasker`, `RequestLogMasker`) when adding log output.
- Do not log or persist passwords, verification codes or account secrets; account secrets stay
  encrypted on-device with the existing storage layer (Appel Music's Hiro session stays in the
  app-private `filesDir/apple_state/` directory and is excluded from backups).

## Localization

- User-facing text lives in string resources, never hardcoded in Compose/Kotlin code.
- `app/src/main/res/values/strings.xml` is the default **English** source of truth.
- `app/src/main/res/values-tr/strings.xml` holds the **Turkish** translations.
- Every new or changed string must be added to **both** files with the same resource key and the
  same format placeholders (for example `%1$s`, `%1$d`). Keep brand names (Mochy, BitChord,
  LastWave, Deeza, Kobuz, Tydal, Appel Music, Qtide) untranslated.

## Pull requests

1. Fork the repository and create a branch from `main` (`fix/...`, `feat/...`, `docs/...`).
2. Make your change, add tests, and update `README.md`, `docs/` or `CHANGELOG.md` if behavior
   or setup steps change.
3. Run the tests, lint and a debug build; make sure they pass.
4. Open a pull request describing the problem, the solution, and how you verified it. Link the
   related issue if there is one.

Maintainers may ask for changes or squash commits to keep history readable. Commit messages are
short and descriptive; English or Turkish is fine.

## Adding or updating a brand logo

Service and target app logos live in `docs/assets/` for documentation and as vector drawables
(`app/src/main/res/drawable/ic_brand_*.xml`) in the app. Use the official SVG sources listed in
the design documentation, keep them in sync between both places, and do not use raster logos in
the UI.

## Code of conduct

Be respectful and constructive. Harassment, personal attacks and content that violates the law
are not tolerated. This is a small community project maintained in spare time; please be patient
with reviews and responses.
