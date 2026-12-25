package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.ImageHolder
import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong
import dev.toastbits.ytmkt.model.external.mediaitem.YtmMediaItem

/**
 * Trims and rejects placeholder artist names.
 */
internal fun String?.usableArtistName(): String? = this?.takeIf { it.isUsableArtistName() }

/**
 * True if this string is a non-empty, non-placeholder artist name.
 */
internal fun String.isUsableArtistName(): Boolean {
    val trimmed = trim()
    return trimmed.isNotEmpty() &&
        !trimmed.equals("unknown", ignoreCase = true) &&
        !trimmed.equals("unknown artist", ignoreCase = true)
}

/**
 * Fallback thumbnail by quality for a video id.
 */
internal fun getCover(
    id: String,
    quality: ThumbnailProvider.Quality
): ImageHolder.NetworkRequestImageHolder {
    return when (quality) {
        ThumbnailProvider.Quality.LOW -> "https://img.youtube.com/vi/$id/mqdefault.jpg"
        ThumbnailProvider.Quality.HIGH -> "https://img.youtube.com/vi/$id/maxresdefault.jpg"
    }.toImageHolder(crop = true)
}

internal fun List<YtmMediaItem>.filterSongs(includeVideos: Boolean): List<YtmSong> =
    filterIsInstance<YtmSong>().filter { includeVideos || it.type != YtmSong.Type.VIDEO }
