package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.clients.ExtensionClient
import dev.brahmkshatriya.echo.common.clients.QuickSearchClient
import dev.brahmkshatriya.echo.common.clients.SearchFeedClient
import dev.brahmkshatriya.echo.common.clients.TrackClient
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.QuickSearchItem
import dev.brahmkshatriya.echo.common.models.Shelf
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.common.models.Track
import dev.brahmkshatriya.echo.common.settings.Setting
import dev.brahmkshatriya.echo.common.settings.SettingList
import dev.brahmkshatriya.echo.common.settings.SettingSwitch
import dev.brahmkshatriya.echo.common.settings.Settings
import dev.brahmkshatriya.echo.extension.providers.ExtensionComponents
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import sh.syk.kmpresources.library.model.Locale
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiAuthenticationState
import dev.toastbits.ytmkt.model.external.ThumbnailProvider.Quality.HIGH
import dev.toastbits.ytmkt.model.external.ThumbnailProvider.Quality.LOW
import io.ktor.client.network.sockets.ConnectTimeoutException

class YoutubeExtension : ExtensionClient, TrackClient, SearchFeedClient, QuickSearchClient {

    override suspend fun getSettingItems(): List<Setting> = listOf(
        SettingSwitch(
            "High Thumbnail Quality",
            "high_quality",
            "Use high quality thumbnails, will cause more data usage.",
            true
        ),
        SettingSwitch(
            "Prefer Videos",
            "prefer_videos",
            "Prefer videos over audio when available.",
            false
        ),
        SettingList(
            "Video Quality [Most of Time only 360p is available]",
            "video_quality",
            "Maximum video quality for playback. Higher quality uses more data and may buffer more.",
            entryTitles = listOf("360p", "480p", "720p", "Best Available"),
            entryValues = listOf("360", "480", "720", "999999"),
            defaultEntryIndex = 1  
        )
    )

    private lateinit var settings: Settings
    override fun setSettings(settings: Settings) {
        this.settings = settings
        components = ExtensionComponents(api, settings, json)
    }

    val api = YoutubeiApi(dataLocale = Locale.parse(ENGLISH))

    private val language = ENGLISH
    
    private lateinit var components: ExtensionComponents
    
    private val searchSuggestionsEndpoint by lazy { components.searchSuggestionsEndpoint }
    
    private val thumbnailQuality
        get() = components.thumbnailQuality

    private val preferVideos
        get() = components.preferVideos

    companion object {
        const val ENGLISH = "en-GB"
        const val SINGLES = "Singles"
        const val SONGS = "songs"
    }

    override suspend fun loadStreamableMedia(
        streamable: Streamable, isDownload: Boolean
    ): Streamable.Media {
        return components.trackLoader.loadStreamableMedia(streamable, preferVideos)
    }
    
   override suspend fun loadTrack(track: Track, isDownload: Boolean): Track {
        return components.trackLoader.loadTrackDetails(track, thumbnailQuality)
    }

    override suspend fun loadFeed(track: Track): Feed<Shelf>? {
        return null

    }

    override suspend fun deleteQuickSearch(item: QuickSearchItem) {
        searchSuggestionsEndpoint.delete(item as QuickSearchItem.Query)
    }

    override suspend fun quickSearch(query: String) = query.takeIf { it.isNotBlank() }?.run {
        try {
            api.SearchSuggestions.getSearchSuggestions(this).getOrThrow()
                .map { QuickSearchItem.Query(it.text, it.is_from_history) }
        } catch (e: NullPointerException) {
            null
        } catch (e: ConnectTimeoutException) {
            null
        }
    } ?: listOf()


    private var oldSearch: Pair<String, List<Shelf>>? = null
    
    override suspend fun loadSearchFeed(query: String): Feed<Shelf> {
        return components.searchFeedProvider.loadSearchFeed(query, thumbnailQuality)
    }
    
    private val trackMap get() = components.trackCache

}