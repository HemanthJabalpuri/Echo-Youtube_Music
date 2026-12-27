package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Artist
import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.item.YtmArtist

/**
 * Converts ytm-kt [YtmArtist] to Echo [Artist].
 */
class ArtistConverter {

    fun fromYtmArtist(
        artist: YtmArtist,
        quality: ThumbnailProvider.Quality
    ): Artist {
        return Artist(
            id = artist.id ?: "",
            name = artist.name?.usableArtistName() ?: "Unknown Artist",
            cover = artist.thumbnailProvider
                ?.getThumbnailUrl(quality)
                ?.toImageHolder(mapOf()),
            bio = artist.description,
            extras = emptyMap()
        )
    }
}
