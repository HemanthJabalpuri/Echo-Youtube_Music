package dev.brahmkshatriya.echo.extension.client

import dev.brahmkshatriya.echo.common.clients.TrackClient
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeed
import dev.brahmkshatriya.echo.common.models.Shelf
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.extension.api.YTApi
import dev.brahmkshatriya.echo.extension.converter.YTConverter
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.stream.StreamResolver
import dev.brahmkshatriya.echo.extension.utils.Logger

/**
 * Implements Echo's [TrackClient]: track details + stream resolution.
 */
class TrackClientImpl(
    private val api: YTApi,
    private val converter: YTConverter,
    private val streamResolver: StreamResolver,
    private val settings: SettingsProvider
) : TrackClient {

    override suspend fun loadTrack(track: Track, isDownload: Boolean): Track {
        Logger.d("TrackClient: loadTrack ${track.id}")
        api.visitor.ensureVisitorId()
        val song = api.track.loadSong(track.id)
        return converter.track.fromYtmSong(song, settings.thumbnailQuality, fallback = track)
    }

    override suspend fun loadStreamableMedia(
        streamable: Streamable,
        isDownload: Boolean
    ): Streamable.Media {
        when (streamable.type) {
            Streamable.MediaType.Server -> {
                val videoId = streamable.extras["videoId"]
                    ?: throw Exception("No video ID found. This track may not be playable.")
                Logger.d("TrackClient: resolving streamable for $videoId")
                return streamResolver.resolve(
                    videoId = videoId,
                    preferVideos = settings.preferVideos,
                    maxVideoQuality = settings.maxVideoQuality
                )
            }
            Streamable.MediaType.Background -> {
                throw Exception("Background streamables not supported")
            }
            Streamable.MediaType.Subtitle -> {
                throw Exception("Subtitles not supported")
            }
        }
    }

    override suspend fun loadFeed(track: Track): Feed<Shelf>? {
        val relatedId = track.extras["relatedId"] ?: return null
        Logger.d("TrackClient: loading related for ${track.id} ($relatedId)")
        val groups = api.related.getRelated(relatedId)
        val shelves = converter.related.fromGroups(groups, settings.thumbnailQuality)
        if (shelves.isEmpty()) return null
        return shelves.toFeed()
    }

}
