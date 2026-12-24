package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

/**
 * Track details via the own tolerant `next` parser.
 */
class TrackApi(
    private val next: NextEndpoint
) {
    suspend fun loadSong(songId: String): YtmSong {
        Logger.d("Track: loading song $songId")
        return next.loadSong(songId)
    }
}
