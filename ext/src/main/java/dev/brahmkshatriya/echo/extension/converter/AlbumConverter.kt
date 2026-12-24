package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Album
import dev.brahmkshatriya.echo.common.models.Date
import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmPlaylist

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
            id = playlist.id,
            title = playlist.name ?: "Unknown",
            isExplicit = false,
            cover = playlist.thumbnail_provider?.getThumbnailUrl(quality)?.toImageHolder(mapOf()),
            artists = artistNameResolver.resolve(playlist.artists)
                .map { artistConverter.fromYtmArtist(it, quality) },
            trackCount = playlist.item_count?.toLong(),
            releaseDate = playlist.year?.let { parseYearString(it) },
            label = null,
            duration = playlist.total_duration?.toLong(),
            description = playlist.description
        )
    }
}

private fun parseYearString(yearValue: Any): Date? {
    val yearStr = yearValue.toString()
    return try {
        if (yearStr.length >= 10 && yearStr.all { it.isDigit() }) {
            Date(yearStr.toLong())
        } else {
            Date(yearStr.toInt())
        }
    } catch (e: Exception) {
        try {
            Date(yearStr.toInt())
        } catch (e: Exception) {
            null
        }
    }
}
