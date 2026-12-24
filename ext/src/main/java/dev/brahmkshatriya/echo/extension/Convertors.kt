package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.models.Album
import dev.brahmkshatriya.echo.common.models.Artist
import dev.brahmkshatriya.echo.common.models.Date
import dev.brahmkshatriya.echo.common.models.EchoMediaItem
import dev.brahmkshatriya.echo.common.models.ImageHolder
import dev.brahmkshatriya.echo.common.models.ImageHolder.Companion.toImageHolder
import dev.brahmkshatriya.echo.common.models.NetworkRequest
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.common.models.Track.Type
import dev.brahmkshatriya.echo.common.models.Track.Playable
import dev.brahmkshatriya.echo.extension.YoutubeExtension.Companion.ENGLISH
import dev.brahmkshatriya.echo.extension.YoutubeExtension.Companion.SINGLES
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.MediaItemLayout
import dev.toastbits.ytmkt.model.external.mediaitem.YtmArtist
import dev.toastbits.ytmkt.model.external.mediaitem.YtmMediaItem
import dev.toastbits.ytmkt.model.external.mediaitem.YtmPlaylist
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong
import sh.syk.kmpresources.library.model.Locale
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json

suspend fun YtmPlaylist.toAlbum(
    single: Boolean = false,
    quality: ThumbnailProvider.Quality,
    artistNameResolver: ArtistNameResolver
): Album {
    return try {
        val bool = owner_id?.split(",")?.map {
            it.toBoolean()
        } ?: listOf(false, false)
        Album(
            id = id,
            title = name ?: "Unknown",
            isExplicit = bool.firstOrNull() ?: false,
            cover = thumbnail_provider?.getThumbnailUrl(quality)?.toImageHolder(mapOf()),
            artists = artistNameResolver.resolve(artists).map { it.toArtist(quality) },
            trackCount = item_count?.toLong() ?: if (single) 1L else null,
            releaseDate = year?.let { yearStr -> 
                parseYearString(yearStr)
            },
            label = null,
            duration = total_duration?.toLong(),
            description = description,
        )
    } catch (e: Exception) {
        println("Failed to convert YtmPlaylist to Album: ${e.message}")
        Album(
            id = id,
            title = name ?: "Unknown Album",
            isExplicit = false,
            cover = null,
            artists = emptyList(),
            trackCount = if (single) 1L else null,
            releaseDate = null,
            label = null,
            duration = null,
            description = null,
        )
    }
}

suspend fun YtmSong.toTrack(
    quality: ThumbnailProvider.Quality,
    artistNameResolver: ArtistNameResolver,
    setId: String? = null,
    knownArtists: List<YtmArtist> = emptyList(),
    knownArtistNames: Map<String, String> = emptyMap()
): Track {
    return try {
        val album = album?.toAlbum(false, quality, artistNameResolver)
        val resolvedArtists = artistNameResolver.resolve(
            artists,
            knownArtists = this.album?.artists.orEmpty() + knownArtists,
            knownNames = knownArtistNames,
            lookupMissing = false
        )
        val extras = mutableMapOf<String, String>()
        setId?.let { extras["setId"] = it }
        
        val trackType = Track.Type.Song
        
        val playableStatus = Track.Playable.Yes
        
        Track(
            id = id,
            title = name ?: "Unknown",
            type = trackType,
            artists = resolvedArtists.map { it.toArtist(quality) },
            cover = thumbnail_provider?.getThumbnailUrl(quality)?.toImageHolder(crop = true)
                ?: getCover(id, quality),
            album = album,
            duration = duration?.toLong(),
            plays = null,  
            releaseDate = album?.releaseDate,
            isExplicit = is_explicit,
            isPlayable = playableStatus,
            isRadioSupported = false,
            isFollowable = false,
            isSaveable = true,
            isLikeable = true,
            isHideable = true,
            isShareable = true,
            extras = extras.apply {
                put("videoId", id)
                put("availability", "public")
                put("trackType", trackType.name)
            }
        )
    } catch (e: Exception) {
        println("Failed to convert YtmSong to Track: ${e.message}")
        Track(
            id = id,
            title = name ?: "Unknown Track",
            type = Track.Type.Song,
            artists = emptyList(),
            cover = getCover(id, quality),
            album = null,
            duration = null,
            plays = null,
            releaseDate = null,
            isExplicit = false,
            isPlayable = Track.Playable.Yes,
            isRadioSupported = false,
            isFollowable = false,
            isSaveable = true,
            isLikeable = true,
            isHideable = true,
            isShareable = true,
            extras = mapOf("videoId" to id, "availability" to "public", "trackType" to "SONG")
        )
    }
}

private fun getCover(
    id: String,
    quality: ThumbnailProvider.Quality
): ImageHolder.NetworkRequestImageHolder {
    return when (quality) {
        ThumbnailProvider.Quality.LOW -> "https://img.youtube.com/vi/$id/mqdefault.jpg"
        ThumbnailProvider.Quality.HIGH -> "https://img.youtube.com/vi/$id/maxresdefault.jpg"
    }.toImageHolder(crop = true)
}

fun YtmArtist.toArtist(
    quality: ThumbnailProvider.Quality,
): Artist {
    return try {
        Artist(
            id = id,
            name = name?.usableArtistName() ?: "Unknown Artist",
            cover = thumbnail_provider?.getThumbnailUrl(quality)?.toImageHolder(mapOf()),
            bio = description,
            extras = mutableMapOf<String, String>().apply {
                subscribe_channel_id?.let { put("subId", it) }
                subscriber_count?.let { put("subscriberCount", it.toString()) }
                subscribed?.let { put("isSubscribed", it.toString()) }
                put("genuineArtist", "true")
            }
        )
    } catch (e: Exception) {
        println("Failed to convert YtmArtist to Artist: ${e.message}")
        Artist(
            id = id,
            name = name?.usableArtistName() ?: "Unknown Artist",
            cover = null,
            bio = null,
            extras = mapOf("genuineArtist" to "true")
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

val json = Json { ignoreUnknownKeys = true }
