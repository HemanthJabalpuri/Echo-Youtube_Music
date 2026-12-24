package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.common.models.Track
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

import dev.brahmkshatriya.echo.extension.utils.Logger

/**
 * Converts ytm-kt [YtmSong] (track details) to Echo [Track].
 */
class TrackConverter(
    private val artistNameResolver: ArtistNameResolver,
    private val artistConverter: ArtistConverter,
    private val albumConverter: AlbumConverter
) {
    fun fromYtmSong(
        song: YtmSong,
        quality: ThumbnailProvider.Quality,
        fallback: Track? = null
    ): Track {
        val album = song.album?.let { albumConverter.fromYtmPlaylist(it, quality) } ?: fallback?.album

        val resolvedArtists = artistNameResolver.resolve(song.artists, knownArtists = song.album?.artists)
            .map { artistConverter.fromYtmArtist(it, quality) }
        val artists = resolvedArtists
            .takeIf { list -> list.any { it.name.isUsableArtistName() } }
            ?: fallback?.artists
            ?: resolvedArtists

        val cover = song.thumbnail_provider?.getThumbnailUrl(quality)?.toImageHolder(crop = true)
            ?: getCover(song.id, quality)

        val extras = mutableMapOf<String, String>().apply {
            fallback?.extras?.let { putAll(it) }
            put("videoId", song.id)
            put("availability", "public")
            put("trackType", Track.Type.Song.name)
            song.lyrics_browse_id?.let { put("lyricsId", it) }
            song.related_browse_id?.let { put("relatedId", it) }
        }

Logger.d(
    "TrackConverter: id=${song.id}, name=${song.name}, " +
        "artists=${song.artists?.size}, album=${song.album?.name}, " +
        "duration=${song.duration}, lyricsId=${song.lyrics_browse_id}, " +
        "relatedId=${song.related_browse_id}"
)

        return Track(
            id = song.id,
            title = song.name ?: fallback?.title ?: "Unknown",
            type = Track.Type.Song,
            artists = artists,
            cover = cover,
            album = album,
            duration = song.duration ?: fallback?.duration,
            plays = null,
            releaseDate = album?.releaseDate ?: fallback?.releaseDate,
            isExplicit = song.is_explicit,
            isPlayable = Track.Playable.Yes,
            isRadioSupported = false,
            isFollowable = false,
            isSaveable = true,
            isLikeable = true,
            isHideable = true,
            isShareable = true,
            extras = extras,
            streamables = listOf(
                Streamable.server(
                    id = "youtube_music_${song.id}",
                    quality = 128,
                    title = "YouTube Music",
                    extras = mapOf("videoId" to song.id)
                )
            )
        )
    }
}
