package com.qtide.core.protocol

import com.qtide.core.model.Quality
import com.qtide.core.model.Service
import com.qtide.core.util.QtideVersion
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Builds the Mochy web-module manifest, the BitChord addon manifest and the LastWave
 * addon manifest. Mochy and BitChord option values/order are identical; labels and the
 * BitChord-only flags differ. Mochy never sees `allowDownloads`/`checkValidLossless`/
 * `bitchordAuth`, and those BitChord flags never leak into the LastWave manifest.
 */
object ManifestBuilder {
    private data class OptionSpec(val value: Quality, val mochyLabel: String, val bitChordLabel: String, val description: String? = null)

    private fun optionSpecs(service: Service): List<OptionSpec> = when (service) {
        Service.DEEZER -> listOf(
            OptionSpec(Quality.LOSSLESS, "Lossless", "Lossless (FLAC where available)", "FLAC on a HiFi plan; MP3 where Deezer has no FLAC"),
            OptionSpec(Quality.HIGH, "High", "High (MP3 320)", "MP3 320"),
            OptionSpec(Quality.LOW, "Data saver", "Data saver (MP3 128)", "MP3 128"),
        )
        Service.QOBUZ -> listOf(
            OptionSpec(Quality.HIRES, "Hi-Res", "Hi-Res (24-bit)", "24-bit Hi-Res FLAC where available"),
            OptionSpec(Quality.LOSSLESS, "Lossless", "Lossless (CD 16-bit)", "CD 16-bit FLAC"),
        )
        Service.TIDAL -> listOf(
            OptionSpec(Quality.HIRES, "Hi-Res", "Hi-Res (24-bit FLAC)", "24-bit FLAC (DASH) where available"),
            OptionSpec(Quality.LOSSLESS, "Lossless", "Lossless (CD FLAC)", "CD 16-bit FLAC"),
            OptionSpec(Quality.HIGH, "High", "High (AAC 320)", "AAC 320"),
            OptionSpec(Quality.LOW, "Data saver", "Data saver (AAC 96)", "AAC 96"),
        )
        Service.APPLE -> listOf(
            OptionSpec(Quality.HIRES, "Hi-Res", "Hi-Res (ALAC 24-bit)", "Hi-Res ALAC 24-bit where available, Dolby Atmos when enabled"),
            OptionSpec(Quality.LOSSLESS, "Lossless", "Lossless (ALAC 16-bit)", "Lossless ALAC 16-bit"),
            OptionSpec(Quality.HIGH, "High", "High (AAC 256)", "AAC 256 kbps"),
        )
        Service.AMAZON -> listOf(
            OptionSpec(Quality.LOSSLESS, "Lossless", "Lossless (UHD/HD FLAC)", "UHD/HD FLAC where available, Dolby Atmos when enabled"),
            OptionSpec(Quality.HIGH, "High", "High (SD)", "SD quality"),
            OptionSpec(Quality.LOW, "Data saver", "Data saver (LD)", "LD quality (low data)"),
        )
    }

    /** Sanity check: manifest option order equals [Quality.optionsFor]. */
    fun optionValues(service: Service): List<String> = optionSpecs(service).map { it.value.value }

    fun manifest(service: Service, bitChordPath: Boolean, bitchordAuth: Boolean = false): JsonObject {
        val specs = optionSpecs(service)
        return buildJsonObject {
            put("id", service.manifestId)
            put("name", service.displayName)
            put("version", QtideVersion.MANIFEST)
            put("description", service.description)
            put("author", "geisselgottes")
            put("resources", buildJsonArray {
                add(kotlinx.serialization.json.JsonPrimitive("search"))
                add(kotlinx.serialization.json.JsonPrimitive("stream"))
            })
            put("settings", buildJsonArray {
                add(buildJsonObject {
                    put("key", "quality")
                    put("type", "select")
                    put("label", if (bitChordPath) "Audio quality" else "Stream")
                    put("default", specs.first().value.value)
                    put("options", buildJsonArray {
                        for (spec in specs) {
                            add(buildJsonObject {
                                put("value", spec.value.value)
                                put("label", if (bitChordPath) spec.bitChordLabel else spec.mochyLabel)
                                if (!bitChordPath && spec.description != null) put("description", spec.description)
                            })
                        }
                    })
                })
            })
            if (bitChordPath) {
                put("allowDownloads", 1)
                put("checkValidLossless", 0)
                put("bitchordAuth", bitchordAuth)
            } else {
                // Mochy only loads artwork from hosts the manifest declares, and only resolves
                // icon/banner links it can reach (public HTTPS). The pictures are published with
                // the old module's public repository assets (see docs/icon-sources.md).
                put("icon", moduleIcon(service))
                put("banner", MODULE_BANNER)
                put("domains", buildJsonArray {
                    for (host in artworkDomains(service)) add(JsonPrimitive(host))
                })
            }
        }
    }

    /** Cover-art CDN hosts Mochy's traffic policy must allow for each service. */
    fun artworkDomains(service: Service): List<String> = when (service) {
        Service.DEEZER -> listOf("cdn-images.dzcdn.net", "e-cdns-images.dzcdn.net")
        Service.QOBUZ -> listOf("static.qobuz.com")
        Service.TIDAL -> listOf("resources.tidal.com")
        // Apple's catalogue artwork is served from the is1..is5-ssl.mzstatic.com CDN shards.
        Service.APPLE -> listOf(
            "is1-ssl.mzstatic.com",
            "is2-ssl.mzstatic.com",
            "is3-ssl.mzstatic.com",
            "is4-ssl.mzstatic.com",
            "is5-ssl.mzstatic.com",
        )
        // Amazon Music cover art (upgraded to the 1200 px variant by the media layer).
        Service.AMAZON -> listOf("m.media-amazon.com", "images-na.ssl-images-amazon.com")
    }

    /**
     * Public HTTPS base for the module pictures (Mochy rejects loopback/http icon links). The
     * art lives in the old module's public repository; `assets/brand` holds the recreated
     * set from tools/make-art.py (see docs/icon-sources.md).
     */
    const val ART_WEB_BASE: String = "https://cdn.jsdelivr.net/gh/ggottes/qtide-old@main/assets/brand"
    private const val MODULE_BANNER = "$ART_WEB_BASE/banner.png"

    /** Apple Music's module picture lives in Qtide's own Pages assets, not the old module. */
    const val APPLE_ICON: String = "https://ggottes.github.io/qtide/assets/mochy/icon-apple.png"

    /** Amazon Music's module picture, published with Qtide's own Pages assets like Apple's. */
    const val AMAZON_ICON: String = "https://ggottes.github.io/qtide/assets/mochy/icon-amazon.png"

    private fun moduleIcon(service: Service): String = when (service) {
        Service.APPLE -> APPLE_ICON
        Service.AMAZON -> AMAZON_ICON
        else -> "$ART_WEB_BASE/icon-${service.slug}.png"
    }

    /**
     * LastWave addon manifest: LastWave only reads `id`, `name`, `version`, `resources`
     * and `root`, and speaks its own quality vocabulary (`atmos`/`hi_res`/`lossless`/`high`)
     * chosen in the app rather than manifest settings. No Mochy settings block and no
     * BitChord flags are emitted.
     */
    fun lastWaveManifest(service: Service): JsonObject = buildJsonObject {
        put("id", service.manifestId)
        put("name", service.displayName)
        put("version", QtideVersion.MANIFEST)
        put("description", service.description)
        put("author", "geisselgottes")
        put("resources", buildJsonArray {
            add(JsonPrimitive("search"))
            add(JsonPrimitive("stream"))
        })
    }
}
