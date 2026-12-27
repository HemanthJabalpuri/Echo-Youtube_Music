package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Album
import dev.brahmkshatriya.echo.common.models.Date
import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.item.YtmPlaylist

/**
 * Converts ytm-kt [YtmPlaylist] to Echo [Album] (used for track album info).
 */
class AlbumConverter(
    private val artistNameResolver: ArtistNameResolver,
    private val artistConverter: ArtistConverter
) {
    fun fromYtmPlaylist(
        playlist: YtmPlaylist,
        quality: ThumbnailProvider.Quality
    ): Album {
        return Album(
            id = playlist.id ?: "",
            title = playlist.name ?: "Unknown",
            isExplicit = false,
            cover = playlist.thumbnailProvider?.getThumbnailUrl(quality)?.toImageHolder(mapOf()),
            artists = artistNameResolver.resolve(playlist.artists)
                .map { artistConverter.fromYtmArtist(it, quality) },
            trackCount = playlist.itemCount?.toLong(),
            releaseDate = playlist.year?.let { Date(it.toLong()) },
            label = null,
            duration = playlist.totalDuration?.inWholeMilliseconds,
            description = playlist.description
        )
    }
}
