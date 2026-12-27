package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.item.YtmSong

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
        val songId: String = song.id ?: fallback?.id
            ?: throw IllegalArgumentException("YtmSong has no id and no fallback provided")

        val album = song.album?.let { albumConverter.fromYtmPlaylist(it, quality) } ?: fallback?.album

        val resolvedArtists = artistNameResolver.resolve(song.artists, knownArtists = song.album?.artists)
            .map { artistConverter.fromYtmArtist(it, quality) }
        val artists = resolvedArtists
            .takeIf { list -> list.any { it.name.isUsableArtistName() } }
            ?: fallback?.artists
            ?: resolvedArtists

        val cover = song.thumbnailProvider?.getThumbnailUrl(quality)?.toImageHolder(crop = true)
            ?: getCover(songId, quality)

        val extras = mutableMapOf<String, String>().apply {
            fallback?.extras?.let { putAll(it) }
            put("videoId", songId)
            put("availability", "public")
            put("trackType", Track.Type.Song.name)
            song.lyricsBrowseId?.let { put("lyricsId", it) }
            song.relatedBrowseId?.let { put("relatedId", it) }
        }

        Logger.d(
            "TrackConverter: id=$songId, name=${song.name}, " +
                "artists=${song.artists?.size}, album=${song.album?.name}, " +
                "duration=${song.duration}, lyricsId=${song.lyricsBrowseId}, " +
                "relatedId=${song.relatedBrowseId}"
        )

        return Track(
            id = songId,
            title = song.name ?: fallback?.title ?: "Unknown",
            type = Track.Type.Song,
            artists = artists,
            cover = cover,
            album = album,
            duration = song.duration?.inWholeMilliseconds ?: fallback?.duration,
            plays = null,
            releaseDate = album?.releaseDate ?: fallback?.releaseDate,
            isExplicit = song.isExplicit,
            isRadioSupported = true,
            extras = extras,
            streamables = listOf(
                Streamable.server(
                    id = "youtube_music_$songId",
                    quality = 128,
                    title = "YouTube Music",
                    extras = mapOf("videoId" to songId)
                )
            )
        )
    }
}
