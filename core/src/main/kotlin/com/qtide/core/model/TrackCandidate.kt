package com.qtide.core.model

/** One search result row, shared by the Mochy and BitChord JSON shapes. */
data class TrackCandidate(
    val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val durationSec: Double? = null,
    val isrc: String? = null,
    val artworkUrl: String? = null,
    val format: String? = null,
    val audioQuality: String? = null,
    /** `STEREO` / `DOLBY_ATMOS` when the catalogue exposes the row's mix. */
    val audioMode: String? = null,
    /** Every audio mode the catalogue lists for the row (e.g. `DOLBY_ATMOS`). */
    val audioModes: List<String> = emptyList(),
    /** True when this row is an immersive (Dolby Atmos) catalogue entry. */
    val atmos: Boolean? = null,
)
