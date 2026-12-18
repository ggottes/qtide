package com.qtide.core.model

/** Describes the media behind a `/stream` answer. */
data class StreamMeta(
    val format: String,
    val codec: String,
    val container: String,
    val manifest: String = "none",
    val quality: String? = null,
    val sampleRate: Int? = null,
    val bitDepth: Int? = null,
    val bitrate: Int? = null,
    val contentType: String? = null,
    /** `STEREO` / `DOLBY_ATMOS` when the backend knows the mix. */
    val audioMode: String? = null,
    /** All modes the track was catalogued with (e.g. `DOLBY_ATMOS`). */
    val audioModes: List<String> = emptyList(),
    /** True when this rendition is a Dolby Atmos (E-AC-3 JOC) stream. */
    val atmos: Boolean? = null,
    /** Upstream quality tier (`HI_RES_LOSSLESS`, `LOSSLESS`, `DOLBY_ATMOS`). */
    val audioQuality: String? = null,
)
