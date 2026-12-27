package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.model.item.YtmSong
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints

/**
 * Track details via ytm-kt's LoadSong endpoint.
 */
class TrackApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun loadSong(songId: String): YtmSong {
        Logger.d("Track: loading song $songId")
        val loadSong = endpoints.LoadSong
            ?: throw Exception("LoadSong endpoint not available")
        return loadSong.loadSong(songId).getOrThrow()
    }
}
