package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.extension.service.SettingsProvider

/**
 * Root facade over all ytm-kt -> Echo converters.
 */
class YTConverter(
    private val settings: SettingsProvider
) {
    private val artistNameResolver = ArtistNameResolver()

    val artist = ArtistConverter()
    val album = AlbumConverter(artistNameResolver, artist)
    val track = TrackConverter(artistNameResolver, artist, album)
    val search = SearchConverter(track, settings)
    val related = RelatedConverter(track, settings)
    val quickSearch = QuickSearchConverter()
    val radio = RadioConverter(track, settings)
}
