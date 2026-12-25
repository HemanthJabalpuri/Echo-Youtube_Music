package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Radio
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

/**
 * Converts ytm-kt song radio data to Echo models.
 */
class RadioConverter(
    private val trackConverter: TrackConverter,
    private val settings: SettingsProvider
) {
    fun createRadio(track: Track): Radio = Radio(
        id = "ytm_radio_${track.id}",
        title = "Radio: ${track.title}",
        extras = mapOf("songId" to track.id)
    )

    fun fromYtmSongs(
        songs: List<YtmSong>,
        quality: ThumbnailProvider.Quality,
        excludeTrackId: String
    ): List<Track> =
        songs
            .filter { it.id != excludeTrackId }
            .filterSongs(settings.includeVideoResults)
            .map { trackConverter.fromYtmSong(it, quality) }
}
