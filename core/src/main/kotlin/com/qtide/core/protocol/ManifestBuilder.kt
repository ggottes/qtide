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
            }
        }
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
