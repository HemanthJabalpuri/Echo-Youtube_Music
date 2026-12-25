package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

/**
 * Track radio via ytm-kt's SongRadio endpoint (initial batch only).
 */
class RadioApi(
    private val api: YoutubeiApi
) {
    suspend fun getSongRadio(songId: String): List<YtmSong> {
        Logger.d("Radio: song=$songId")
        return api.SongRadio.getSongRadio(songId, null, emptyList()).getOrThrow().items
    }
}
