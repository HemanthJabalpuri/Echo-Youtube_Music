package dev.brahmkshatriya.echo.extension.converter

/**
 * Root facade over all ytm-kt -> Echo converters.
 */
class YTConverter {
    private val artistNameResolver = ArtistNameResolver()

    val artist = ArtistConverter()
    val album = AlbumConverter(artistNameResolver, artist)
    val track = TrackConverter(artistNameResolver, artist, album)
    val search = SearchConverter(track)
    val quickSearch = QuickSearchConverter()
    val related = RelatedConverter(track)
}
