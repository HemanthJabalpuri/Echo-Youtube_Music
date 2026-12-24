package dev.brahmkshatriya.echo.extension.stream

/**
 * A resolved media format from NewPipe (audio-only or video-only/muxed).
 */
data class StreamFormat(
    val url: String,
    val itag: Int,
    val bitrateKbps: Int,
    val codec: String,
    val height: Int? = null,
    val fps: Int? = null
)
