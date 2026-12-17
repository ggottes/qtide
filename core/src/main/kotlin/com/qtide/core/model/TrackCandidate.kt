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
)
