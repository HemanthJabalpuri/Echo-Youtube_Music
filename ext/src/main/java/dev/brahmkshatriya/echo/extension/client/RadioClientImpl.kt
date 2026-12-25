package dev.brahmkshatriya.echo.extension.client

import dev.brahmkshatriya.echo.common.clients.RadioClient
import dev.brahmkshatriya.echo.common.models.EchoMediaItem
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeed
import dev.brahmkshatriya.echo.common.models.Radio
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.extension.api.YTApi
import dev.brahmkshatriya.echo.extension.converter.YTConverter
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.utils.Logger

/**
 * Implements Echo's [RadioClient] for tracks only.
 */
class RadioClientImpl(
    private val api: YTApi,
    private val converter: YTConverter,
    private val settings: SettingsProvider
) : RadioClient {

    override suspend fun loadRadio(radio: Radio): Radio = radio

    override suspend fun loadTracks(radio: Radio): Feed<Track> {
        if (!settings.enableRadio) return emptyList<Track>().toFeed()

        val songId = radio.extras["songId"] ?: return emptyList<Track>().toFeed()

        Logger.d("Radio: loadTracks song=$songId")
        val songs = api.radio.getSongRadio(songId)
        val tracks = converter.radio.fromYtmSongs(songs, settings.thumbnailQuality, excludeTrackId = songId)
        return tracks.toFeed()
    }

    override suspend fun radio(item: EchoMediaItem, context: EchoMediaItem?): Radio {
        if (item !is Track) throw Exception("Radio is only supported for tracks")
        Logger.d("Radio: create for ${item.id}")
        return converter.radio.createRadio(item)
    }

}
