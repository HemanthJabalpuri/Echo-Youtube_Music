package dev.brahmkshatriya.echo.extension.providers

import dev.brahmkshatriya.echo.common.helpers.PagedData
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.common.settings.Settings
import dev.brahmkshatriya.echo.extension.YoutubeExtension
import dev.brahmkshatriya.echo.extension.ArtistNameResolver
import dev.brahmkshatriya.echo.extension.auth.YouTubeAuthManager
import dev.brahmkshatriya.echo.extension.endpoints.*
import dev.brahmkshatriya.echo.extension.providers.feeds.SearchFeedProvider
import dev.brahmkshatriya.echo.extension.providers.playback.TrackLoader
import dev.brahmkshatriya.echo.extension.search.YouTubeSearchService
import dev.brahmkshatriya.echo.extension.streaming.YouTubeStreamResolver
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import kotlinx.serialization.json.Json

//Central hub for creating and managing all extension components.

class ExtensionComponents(
    private val api: YoutubeiApi,
    private val settings: Settings,
    private val json: Json
) {
    val artistNameResolver = ArtistNameResolver(api)

    //Core Settings
    
    val thumbnailQuality: ThumbnailProvider.Quality
        get() = if (settings.getBoolean("high_quality") == true) {
            ThumbnailProvider.Quality.HIGH
        } else {
            ThumbnailProvider.Quality.LOW
        }

    val preferVideos: Boolean
        get() = settings.getBoolean("prefer_videos") == true

    val maxVideoQuality: Int
        get() = settings.getString("video_quality")?.toIntOrNull() ?: 480  

    //Endpoints (API Communication)
    
    val visitorEndpoint = EchoVisitorEndpoint(api)
    val songEndpoint = EchoSongEndPoint(api, artistNameResolver)
    val searchSuggestionsEndpoint = EchoSearchSuggestionsEndpoint(api)
    val searchEndpoint = EchoSearchEndpoint(api)
    
    val enhancedSongEndpoint by lazy {
        EchoEnhancedSongEndpoint(api, songEndpoint, artistNameResolver)
    }

    //Services
    
    val authManager by lazy {
        YouTubeAuthManager(api, visitorEndpoint)
    }

    val streamResolver by lazy {
        YouTubeStreamResolver(settings, visitorEndpoint)
    }

    val searchService by lazy {
        YouTubeSearchService(api, artistNameResolver)
    }

    //providers

    val searchFeedProvider by lazy {
        SearchFeedProvider(api, searchService)
    }

    val trackLoader by lazy {
        TrackLoader(authManager, enhancedSongEndpoint, streamResolver)
    }

    // Track cache for album/playlist tracks
    val trackCache = mutableMapOf<String, PagedData<Track>>()
}
