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

/*
package dev.brahmkshatriya.echo.extension.stream

import dev.brahmkshatriya.echo.common.models.NetworkRequest
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.extension.api.StreamApi
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.brahmkshatriya.echo.extension.utils.RetryUtils
import dev.toastbits.ytmkt.model.YtmVideoFormat
import dev.toastbits.ytmkt.model.external.YtmVideoFormatItagMeta
import kotlinx.coroutines.delay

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
                .filter { format ->
                    val contentType = format.contentType()
                    contentType?.hasAudio == true && contentType.hasVideo
                }
                .filter { format ->
                    maxVideoQuality == SettingsProvider.BEST_AVAILABLE ||
                        (extractHeight(format.mimeType) ?: 0) <= maxVideoQuality
                }
                .sortedByDescending { extractHeight(it.mimeType) ?: 0 }

            val playableMuxed = pickPlayable(muxed)
            if (playableMuxed.isNotEmpty()) {
                Logger.d("Stream: $videoId -> ${playableMuxed.size} muxed sources")
                return toServerMedia(playableMuxed, isVideo = true)
            }
        }

        val audio = allFormats
            .filter { it.mimeType.contains("audio", ignoreCase = true) }
            .sortedWith(
                compareByDescending<YtmVideoFormat> { it.mimeType.contains("opus", ignoreCase = true) }
                    .thenByDescending { it.bitrate }
            )

        val playableAudio = pickPlayable(audio)
        if (playableAudio.isEmpty()) {
            throw Exception("No playable audio streams for $videoId")
        }

        Logger.d("Stream: $videoId -> ${playableAudio.size} audio sources")
        return toServerMedia(playableAudio, isVideo = false)
    }

    /** Probes each format's URL; returns only those that don't 403. */
    private suspend fun pickPlayable(formats: List<YtmVideoFormat>): List<YtmVideoFormat> {
        if (formats.isEmpty()) return emptyList()
        delay(1500)  // let freshly-extracted URLs "age" a moment
        return formats.filter { format ->
            val url = format.url ?: return@filter false
            streamApi.isUrlPlayable(url)
        }
    }

    private fun YtmVideoFormat.contentType(): YtmVideoFormatItagMeta.ContentType? =
        itag?.let { YtmVideoFormatItagMeta.of(it)?.contentType }

    private fun toServerMedia(
        formats: List<YtmVideoFormat>,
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
*/
