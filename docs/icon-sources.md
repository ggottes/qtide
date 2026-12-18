# Icon sources

All interface icons are Android vector drawables converted from SVG/vector sources; no raster
PNG icons are used. Brand glyphs live in `ic_brand_*` and are tinted inside `BrandTile`.
Generic icons live in `ic_symbol_*` and come from Material Symbols Rounded (24 dp, weight 400,
viewport 960, Apache License 2.0). Each drawable keeps its source URL and license note in a
comment at the top of the file.

## Brand logos

| Brand | Source SVG / vector | License / note | Target file |
| --- | --- | --- | --- |
| Mochy | `realidkroo/Mochy-Music`: `docs/assets/img/logo.svg` (official site favicon; three-stroke play mark) | GPL-3.0 repository; brand logo used only to identify the app | `res/drawable/ic_brand_mochy.xml` |
| BitChord | `kushagrasinghx/BitChord`: `app/src/main/assets/Logo.svg` (alternate: `LogoTransparent.svg`; site: `logo-mark.svg`) | GPL-3.0 repository; brand logo | `res/drawable/ic_brand_bitchord.xml` |
| Deezer | Simple Icons `icons/deezer.svg` | CC0 1.0; brand logo used only to identify the service | `res/drawable/ic_brand_deezer.xml` |
| Tidal | Simple Icons `icons/tidal.svg` | CC0 1.0; brand logo | `res/drawable/ic_brand_tidal.xml` |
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

## Material Symbols Rounded

Generic icons are bundled as `res/drawable/ic_symbol_<name>.xml` from the Material Symbols
Rounded family (Outlined style unless noted), source `https://fonts.google.com/icons`
(`google/material-design-icons`), Apache License 2.0.

| Purpose | Symbol | Purpose | Symbol |
| --- | --- | --- | --- |
| Home tab | `home` / `home_filled` | Services tab | `graphic_eq` / `graphic_eq_filled` |
| Connections tab | `link` / `link_filled` | Back | `arrow_back` |
| Diagnostics | `bug_report` | Settings | `settings` |
| Server start | `play_arrow` | Server stop | `stop` |
| Verify account | `verified_user` | Diagnostics tests | `science` |
| Copy | `content_copy` | Copied / done | `check` / `check_circle` |
| Next / detail | `chevron_right` | Expand / collapse | `keyboard_arrow_down` / `keyboard_arrow_up` |
| Update / download | `download` | Export | `upload` |
| Install | `install_mobile` | Delete / clear | `delete` |
| Save | `save` | Share | `share` |
| Search | `search` | Visibility | `visibility` / `visibility_off` |
| Donate / support | `favorite` | QR | `qr_code_2` |
| Info | `info` | Warning | `warning` |
| Error | `error` | Checked | `check_circle` |
| Unchecked | `radio_button_unchecked` | Locked | `lock` |
| Notifications | `notifications` | Battery | `battery_charging_full` |
| Language | `translate` | Theme | `palette` |
| Target apps | `apps` | Wallet | `account_balance_wallet` |
| Terminal / logs | `terminal` | Help | `help` |
| Security / backup | `shield` | Open external | `open_in_new` |
| Refresh / rescan | `refresh` | Close | `close` |
| Verified | `verified` | Crypto / donate | `currency_bitcoin` |

New icons must come from the same family (Material Symbols Rounded) and be added to this table.
Emoji and hand-drawn custom icons are not used. The `[DOT]` status dot (`StatusPill`) and the
wavy progress indicator (`CircularWavyProgressIndicator`) are state/progress indicators, not
icons.
