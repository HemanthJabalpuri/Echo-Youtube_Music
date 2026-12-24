package dev.brahmkshatriya.echo.extension.api

import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.external.YoutubeVideoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stream format lookup via ytm-kt's VideoFormats endpoint.
 */
class StreamApi(
    private val api: YoutubeiApi
) {
    suspend fun getVideoFormats(
        videoId: String,
        includeNonDefault: Boolean = true,
        audioOnly: Boolean? = null
    ): Result<List<YoutubeVideoFormat>> = runCatching {
        withContext(Dispatchers.IO) {
            api.VideoFormats.getVideoFormats(
                id = videoId,
                include_non_default = includeNonDefault,
                filter = if (audioOnly == true) { f -> f.isAudioOnly() } else null
            ).getOrThrow()
        }
    }
}
