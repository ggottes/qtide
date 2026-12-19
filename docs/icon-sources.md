# Icon sources

All interface icons are Android vector drawables converted from SVG/vector sources; no raster
PNG icons are used inside the app. Brand glyphs live in `ic_brand_*` and are tinted inside
`BrandTile`. Generic icons live in `ic_symbol_*` and come from Material Symbols Rounded
(24 dp, weight 400, viewport 960, Apache License 2.0). Each drawable keeps its source URL and
license note in a comment at the top of the file.

## Qtide brand art

The Qtide mark is original artwork: a ring with a play triangle in its counter and a wave tail
running out at 45 degrees. There is one logo everywhere: the white mark centred on the ink
tile (`#0A0A0A`), with the wordmark lockup setting `QTIDE` in Anton (SIL OFL, bundled at
`tools/fonts/Anton-Regular.ttf`) beside the same mark. Everything is drawn by
`tools/make-art.py` (needs `skia-python` and the Windows Segoe UI fonts) so the pictures can
be regenerated and reviewed:

| Output | Used for |
| --- | --- |
| `res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `ic_launcher_background.xml` | Adaptive launcher icon (`mipmap-anydpi-v26/ic_launcher*.xml`): white mark on the ink tile, same geometry as the script |
| `docs/assets/qtide-icon.png` (512²) | App icon: launcher icon preview, README header, Open Graph image |
| `docs/assets/qtide-logo.png` / `qtide-logo-light.png` (497×160, transparent) | README and website wordmark for dark / light backgrounds |
| `docs/favicon.svg` | Website favicon - the same mark on the ink tile |
| `docs/assets/mochy/icon-{deezer,qobuz,tidal,apple,pool}.png` (512²) | Mochy web-module icons |
| `docs/assets/mochy/banner.png` (1200×600) | Mochy web-module banner (bottom third kept calm) |

Mochy rejects loopback or plain-HTTP icon links, so the module manifest points at the copies
published under `assets/brand/` in the public `ggottes/qtide-old` repository through jsDelivr
(`ManifestBuilder.ART_WEB_BASE`). The `docs/assets/mochy` files are copied there (and over the
old module's `assets/icons`, `assets/banner` and `assets/qtide-logo.png` paths) when the art
changes. Service glyphs in the module icons come from `docs/assets/services/*.svg` below. The
exception is the Apple Music module icon, which is served from the public Qtide site itself
(`https://ggottes.github.io/qtide/assets/mochy/icon-apple.png`, `APPLE_ICON` in
`ManifestBuilder`), because `ggottes/qtide-old` is left untouched.

## Brand logos

| Brand | Source SVG / vector | License / note | Target file |
| --- | --- | --- | --- |
| Mochy | `realidkroo/Mochy-Music`: `docs/assets/img/logo.svg` (official site favicon; three-stroke play mark) | GPL-3.0 repository; brand logo used only to identify the app | `res/drawable/ic_brand_mochy.xml` |
| BitChord | `kushagrasinghx/BitChord`: `app/src/main/assets/Logo.svg` (alternate: `LogoTransparent.svg`; site: `logo-mark.svg`) | GPL-3.0 repository; brand logo | `res/drawable/ic_brand_bitchord.xml` |
| Deezer | Simple Icons `icons/deezer.svg` | CC0 1.0; brand logo used only to identify the service | `res/drawable/ic_brand_deezer.xml` |
| Tidal | Simple Icons `icons/tidal.svg` | CC0 1.0; brand logo | `res/drawable/ic_brand_tidal.xml` |
| Apple Music | Simple Icons `icons/applemusic.svg` | CC0 1.0; brand logo | `res/drawable/ic_brand_apple.xml` |
| Qobuz | Wikimedia Commons `File:Qobuz qbz icon.svg` | Public domain (Qobuz) | `res/drawable/ic_brand_qobuz.xml` |
| LastWave | `Clash-Projects/LastWave-native`: `assets/lastwave_logo.svg` (app icon geometry `ic_launcher_logo.xml` / `ic_lastwave_logo_mono.xml`) | Open-source repository; brand logo | `res/drawable/ic_brand_lastwave.xml` |

Rules:

- Simple Icons has no Qobuz entry (404), so Qobuz comes from the official icon SVG on Wikimedia.
- Mochy and BitChord use the official SVGs listed above; the original mark geometry is kept and
  scaled to a 24 dp viewBox inside `BrandTile`.
- SVG viewBoxes are normalized to `24×24`; single-color paths use `#FF000000` and are tinted with
  the theme role in `BrandTile`. The stroke-based Mochy logo is converted to a vector drawable
  whose stroke/fill are tinted the same way so it stays readable at 24 dp.
- Target app icons (Mochy, BitChord, LastWave) are not launcher icons; they appear only inside
  `BrandTile` in the interface. All `ic_brand_*` files are regenerated from their SVG sources.
- Donate page coins use the `ic_coin_*` drawables (BTC, ETH, USDT, SOL, LTC).

## Material Symbols Rounded

Generic icons are bundled as `res/drawable/ic_symbol_<name>.xml` from the Material Symbols
Rounded family (Outlined style), source `https://fonts.google.com/icons`
(`google/material-design-icons`), Apache License 2.0.

| Purpose | Symbol | Purpose | Symbol |
| --- | --- | --- | --- |
| Home tab | `home` | Services tab | `graphic_eq` |
| Add-ons tab | `extension` | Diagnostics | `bug_report` |
| Settings | `settings` | Back / next | `chevron_right` |
| Server start | `play_arrow` | Server stop | `stop` |
| Diagnostics tests | `science` | Copy | `content_copy` |
| Copied / done | `check` | Done / signed in | `check_circle` |
| Expand | `keyboard_arrow_down` | Close / clear | `close` |
| Update / download | `download` | Export / import | `upload` |
| Save report | `save` | Share | `share` |
| Delete / clear | `delete` | Search | `search` |
| Show / hide password | `visibility` / `visibility_off` | Support / donate | `favorite` |
| Wallet / donate | `account_balance_wallet` | Info | `info` |
| Warning | `warning` | Error | `error` |
| Radio selected | `radio_button_checked` | Radio unselected / pending | `radio_button_unchecked` |
| Locked / privacy | `lock` | Notifications | `notifications` |
| Battery | `battery_charging_full` | Target apps | `apps` |
| Logs | `terminal` | Help | `help` |
| Security / data | `shield` | Open external | `open_in_new` |
| Refresh / rescan | `refresh` | Verified | `verified` |

New icons must come from the same family (Material Symbols Rounded) and be added to this table.
Emoji and hand-drawn custom icons are not used. The `[DOT]` status dot (`StatusPill`) and the
wavy progress indicator (`CircularWavyProgressIndicator`) are state/progress indicators, not
icons.
