# Third-party notices

Qtide is licensed under the **GNU Affero General Public License v3.0** ([LICENSE](LICENSE)).
This file lists the third-party components included in, or distributed alongside, Qtide and
their licenses. The full license texts of bundled components are kept with the component (see
`app/src/main/python/licenses/`) or are available from the upstream projects.

## Embedded runtime and Apple Music bridge

Qtide embeds an unmodified copy of **Hiro** and its dependency **Kotone** to talk to Apple
Music on the device. Running the app does not contact any Qtide-operated server; the embedded
Python runtime only exists inside the app sandbox and connects to Apple Music directly.

| Component | Version | Source | License | Location |
| --- | --- | --- | --- | --- |
| Hiro | 0.1.0 | <https://github.com/SyngUp/Hiro> | AGPL-3.0-only | `app/src/main/python/hiro/` (unmodified; full text in `app/src/main/python/licenses/hiro-AGPL-3.0.txt`) |
| Kotone | 0.2.0 | WorldObservationLog | MIT | `app/src/main/python/kotone/` (unmodified; full text in `app/src/main/python/licenses/kotone-MIT.txt`) |
| Qtide Apple bridge | — | Original Qtide code | AGPL-3.0-only | `app/src/main/python/qtide_apple.py` |
| Qtide Amazon bridge | — | Original Qtide code | AGPL-3.0-only | `app/src/main/python/qtide_amazon*.py` |

**Amazon Music Widevine device credentials:** the Amazon bridge decrypts the service's own
Widevine L3 DASH streams on the device. It embeds a base64 L3 device blob (`device.wvd` in
`qtide_amazon_wv.py`, a public community/device credential, not a user account or a Qtide
server secret) so license requests work without a separate provisioning step. Widevine L3
devices can be revoked by the license server at any time; a revoked blob makes Amazon
license exchanges fail with a license/device error until the app ships an updated blob. The
file's docstring documents this risk and the update/replacement path. No user keys are
embedded; session credentials come only from the user's own Amazon sign-in and stay in the
encrypted on-device store. Widevine is a trademark of Google LLC; no Google Widevine SDK
code is bundled.

**Chaquopy** (Gradle plugin and Android runtime) embeds the Python interpreter and packages the
Python sources into the APK:

| Component | Version | Source | License |
| --- | --- | --- | --- |
| Chaquopy | 17.2.0 | <https://github.com/chaquo/chaquopy> | MIT |
| Python | 3.13 | <https://www.python.org/> | PSF-2.0 |

## Python packages bundled in the APK

Installed through Chaquopy pip (`app/build.gradle.kts`):

| Package | Version | License |
| --- | --- | --- |
| anyio | 4.16.0 | MIT |
| certifi | 2026.11.20 | MPL-2.0 |
| cffi | 1.17.1 | MIT |
| chaquopy-libffi | 3.3 | libffi license (MIT-style) |
| cryptography | 42.0.8 | Apache-2.0 OR BSD-3-Clause |
| h11 | 0.16.0 | MIT |
| h2 | 4.4.1 | MIT |
| hpack | 4.2.0 | MIT |
| httpcore | 1.0.9 | BSD-3-Clause |
| httpx | 0.29.0 | BSD-3-Clause |
| hyperframe | 6.1.0 | MIT |
| idna | 3.22 | BSD-3-Clause |
| loguru | 0.8.0 | MIT |
| pycparser | 3.12 | BSD-3-Clause |
| typing_extensions | 4.16.0 | PSF-2.0 |

These packages include their own license files in the installed distributions.

## Brand artwork and icons

- **Apple Music** glyph (`app/src/main/res/drawable/ic_brand_apple.xml`,
  `docs/assets/services/apple.svg`): Simple Icons
  <https://github.com/simple-icons/simple-icons/blob/develop/icons/applemusic.svg>, CC0 1.0.
  Used only to identify the service.
- **Amazon Music** glyph (`app/src/main/res/drawable/ic_brand_amazon.xml`,
  `docs/assets/services/amazon.svg`): Simple Icons
  <https://github.com/simple-icons/simple-icons/blob/develop/icons/amazonmusic.svg>, CC0 1.0.
  Used only to identify the service.
- **Tidal** and **Deezer** glyphs, Mochy, BitChord, Qobuz and LastWave marks: see
  [docs/icon-sources.md](docs/icon-sources.md) for each source and license.
- **Site fonts**: Anton, Instrument Serif and JetBrains Mono (SIL Open Font License 1.1);
  Roboto and Material Symbols via `md3e-web` (Apache License 2.0).

## Android and Kotlin libraries

Qtide builds on the Android Jetpack libraries (Compose, Material 3, Navigation, Activity,
Lifecycle, Core KTX, Browser), Kotlin, kotlinx.coroutines, kotlinx.serialization, OkHttp 5 and
BouncyCastle. They are distributed under Apache License 2.0 (or their respective open-source
licenses). Their notices are available from their upstream projects and are not modified by
Qtide.
