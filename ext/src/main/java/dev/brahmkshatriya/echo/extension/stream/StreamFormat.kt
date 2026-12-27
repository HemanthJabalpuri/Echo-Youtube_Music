package dev.brahmkshatriya.echo.extension.stream

data class StreamFormat(
    val url: String,
    val itag: Int,
    val bitrateKbps: Int,
    val codec: String,
    val height: Int? = null,
    val fps: Int? = null
)
