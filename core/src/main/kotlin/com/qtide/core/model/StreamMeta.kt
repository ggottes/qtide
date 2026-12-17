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
)
