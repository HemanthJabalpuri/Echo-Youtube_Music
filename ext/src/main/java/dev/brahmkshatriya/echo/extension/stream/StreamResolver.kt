package dev.brahmkshatriya.echo.extension.stream

import dev.brahmkshatriya.echo.common.models.NetworkRequest
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.extension.api.StreamApi
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.brahmkshatriya.echo.extension.utils.RetryUtils
import dev.toastbits.ytmkt.model.external.YoutubeVideoFormat

/**
 * Resolves a YouTube video id to playable [Streamable.Media.Server] sources
 * using ytm-kt's VideoFormats endpoint.
 */
class StreamResolver(
    private val streamApi: StreamApi
) {
    suspend fun resolve(
        videoId: String,
        preferVideos: Boolean,
        maxVideoQuality: Int
    ): Streamable.Media {
        Logger.d("Stream: resolving $videoId (preferVideos=$preferVideos, maxQuality=$maxVideoQuality)")
        return RetryUtils.retryWithBackoff(
            maxRetries = 3,
            initialDelay = 1000L,
            maxDelay = 10000L
        ) {
            resolveInternal(videoId, preferVideos, maxVideoQuality)
        }
    }

    private suspend fun resolveInternal(
        videoId: String,
        preferVideos: Boolean,
        maxVideoQuality: Int
    ): Streamable.Media {
        val allFormats = streamApi.getVideoFormats(videoId).getOrThrow()

        if (preferVideos) {
            val muxed = allFormats
                .filter { !it.isAudioOnly() && it.mimeType.contains("video", ignoreCase = true) }
                .filter { format ->
                    maxVideoQuality == SettingsProvider.BEST_AVAILABLE ||
                        (extractHeight(format.mimeType) ?: 0) <= maxVideoQuality
                }
                .sortedByDescending { extractHeight(it.mimeType) ?: 0 }

            if (muxed.isNotEmpty()) {
                Logger.d("Stream: $videoId -> ${muxed.size} muxed sources")
                return toServerMedia(muxed, isVideo = true)
            }
        }

        val audio = allFormats
            .filter { it.isAudioOnly() }
            .sortedWith(
                compareByDescending<YoutubeVideoFormat> { it.mimeType.contains("opus", ignoreCase = true) }
                    .thenByDescending { it.bitrate }
            )

        if (audio.isEmpty()) {
            throw Exception("No audio streams available for $videoId")
        }

        Logger.d("Stream: $videoId -> ${audio.size} audio sources")
        return toServerMedia(audio, isVideo = false)
    }

    private fun toServerMedia(
        formats: List<YoutubeVideoFormat>,
        isVideo: Boolean
    ): Streamable.Media.Server {
        val sources = formats.mapNotNull { format ->
            val url = format.url ?: return@mapNotNull null
            val qualityKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0
            Streamable.Source.Http(
                request = NetworkRequest(url = url),
                type = Streamable.SourceType.Progressive,
                quality = qualityKbps,
                title = if (isVideo) {
                    val h = extractHeight(format.mimeType)
                    if (h != null) "Video ${h}p" else "Video"
                } else {
                    "Audio ${format.mimeType} ${qualityKbps}kbps"
                },
                isVideo = isVideo
            )
        }
        if (sources.isEmpty()) {
            throw Exception("No valid stream URLs available")
        }
        return Streamable.Media.Server(sources, merged = false)
    }

    private fun extractHeight(mimeType: String): Int? =
        Regex("(\\d+)p").find(mimeType)?.groupValues?.get(1)?.toIntOrNull()
}
