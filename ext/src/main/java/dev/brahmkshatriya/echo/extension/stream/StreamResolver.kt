package dev.brahmkshatriya.echo.extension.stream

import dev.brahmkshatriya.echo.common.models.NetworkRequest
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.brahmkshatriya.echo.extension.utils.RetryUtils

/**
 * Resolves a YouTube video id to playable [Streamable.Media.Server] sources.
 */
class StreamResolver(
    private val extractor: NewPipeExtractor = NewPipeExtractor()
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
        val result = try {
            extractor.extract(videoId)
        } catch (e: Exception) {
            throw Exception(classifyError(e), e)
        }

        val sources: List<StreamFormat> = if (preferVideos) {
            val muxed = result.muxed
                .filter { maxVideoQuality == SettingsProvider.BEST_AVAILABLE || (it.height ?: 0) <= maxVideoQuality }
                .sortedByDescending { it.height ?: 0 }
            if (muxed.isNotEmpty()) muxed else result.audio
        } else {
            result.audio
        }

        if (sources.isEmpty()) {
            throw Exception("Failed to resolve streaming URLs for $videoId")
        }

        val httpSources = sources.map { format ->
            Streamable.Source.Http(
                request = NetworkRequest(url = format.url),
                type = Streamable.SourceType.Progressive,
                quality = format.bitrateKbps,
                title = format.label()
            )
        }

        Logger.d("Stream: $videoId -> ${httpSources.size} sources")
        return Streamable.Media.Server(httpSources, merged = false)
    }

    private fun StreamFormat.label(): String =
        if (height != null) {
            val fpsPart = fps?.takeIf { it > 0 }?.let { "${it}fps" } ?: ""
            "Video ${height}p$fpsPart"
        } else {
            "Audio $codec ${bitrateKbps}kbps"
        }

    private fun classifyError(e: Exception): String {
        val msg = e.message ?: "Unknown error"
        return when {
            msg.contains("age", true) || msg.contains("restricted", true) ->
                "Age-restricted content (Not playable at the moment)"
            msg.contains("geo", true) || msg.contains("region", true) || msg.contains("blocked", true) ->
                "Geo-blocked (Seems not available in your region)"
            msg.contains("unavailable", true) ->
                "Video unavailable"
            else -> msg
        }
    }
}
