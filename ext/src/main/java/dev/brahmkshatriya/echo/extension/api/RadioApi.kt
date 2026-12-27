package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.model.item.YtmSong
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints

/**
 * Track radio via ytm-kt's SongRadio endpoint (initial batch only).
 */
class RadioApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun getSongRadio(songId: String): List<YtmSong> {
        Logger.d("Radio: song=$songId")
        val radio = endpoints.SongRadio
            ?: throw Exception("SongRadio endpoint not available")
        return radio.getSongRadio(
            songId = songId,
            continuation = null,
            filters = emptyList()
        ).getOrThrow().items
    }
}
