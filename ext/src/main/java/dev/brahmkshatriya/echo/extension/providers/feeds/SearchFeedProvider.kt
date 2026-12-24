package dev.brahmkshatriya.echo.extension.providers.feeds

import dev.brahmkshatriya.echo.common.helpers.Page
import dev.brahmkshatriya.echo.common.helpers.PagedData
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeedData
import dev.brahmkshatriya.echo.common.models.Shelf
import dev.brahmkshatriya.echo.common.models.Tab
import dev.brahmkshatriya.echo.extension.YoutubeExtension
import dev.brahmkshatriya.echo.extension.search.YouTubeSearchService
import dev.toastbits.ytmkt.endpoint.SearchType
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import sh.syk.kmpresources.library.model.Locale


class SearchFeedProvider(
    private val api: YoutubeiApi,
    private val searchService: YouTubeSearchService,
) {
    suspend fun loadSearchFeed(
        query: String,
        thumbnailQuality: ThumbnailProvider.Quality
    ): Feed<Shelf> {
        val tabs = listOf(
            Tab("all", "All"),
            Tab("songs", "Songs"),
        )

        return Feed(tabs) { tab ->
            when (tab?.id) {
                "songs" -> searchCategory(query, SearchType.SONG, thumbnailQuality)
                else -> searchCategory(query, SearchType.SONG, thumbnailQuality)
            }
        }
    }

    private suspend fun searchCategory(
        query: String,
        searchType: SearchType,
        thumbnailQuality: ThumbnailProvider.Quality
    ): Feed.Data<Shelf> {
        return try {
            val result = searchService.searchCategory(query, searchType, thumbnailQuality)
            result.shelves.toFeedData()
        } catch (e: Exception) {
            println("${searchType.name} search failed: ${e.message}")
            emptyList<Shelf>().toFeedData()
        }
    }
}
