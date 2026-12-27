package dev.brahmkshatriya.echo.extension.api

import dev.toastbits.ytmkt.model.YtmVideoFormat
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stream format lookup via ytm-kt's VideoFormats endpoint.
 */
class StreamApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun getVideoFormats(videoId: String): Result<List<YtmVideoFormat>> = runCatching {
        val endpoint = endpoints.VideoFormats
            ?: throw Exception("VideoFormats endpoint not available")
        withContext(Dispatchers.IO) {
            endpoint.getVideoFormats(videoId).getOrThrow()
        }
    }

    /**
     * Probes a stream URL with a tiny range request.
     * Returns false only on a definite 403; unknown/network errors assume playable
     * (so we don't drop formats that ExoPlayer might still play).
     */
    suspend fun isUrlPlayable(url: String): Boolean = runCatching {
        val response = endpoints.api.client.get(url) {
            header(HttpHeaders.Range, "bytes=0-1")
        }
        when (response.status.value) {
            in 200..299 -> true
            403 -> false
            else -> true
        }
    }.getOrElse { true }
}
