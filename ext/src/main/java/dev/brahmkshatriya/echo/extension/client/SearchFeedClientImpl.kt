package dev.brahmkshatriya.echo.extension.client

import dev.brahmkshatriya.echo.common.clients.SearchFeedClient
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeed
import dev.brahmkshatriya.echo.common.models.Feed.Companion.toFeedData
import dev.brahmkshatriya.echo.common.models.Shelf
import dev.brahmkshatriya.echo.common.models.Tab
import dev.brahmkshatriya.echo.extension.api.YTApi
import dev.brahmkshatriya.echo.extension.converter.YTConverter
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.utils.Logger

/**
 * Implements Echo's [SearchFeedClient] (tracks only, single tab).
 */
class SearchFeedClientImpl(
    private val api: YTApi,
    private val converter: YTConverter,
    private val settings: SettingsProvider
) : SearchFeedClient {

    override suspend fun loadSearchFeed(query: String): Feed<Shelf> {
        if (query.isBlank()) return emptyList<Shelf>().toFeed()
        Logger.d("SearchFeed: query=$query")
        val tabs = listOf(Tab("songs", "Songs"))
        return Feed(tabs) { _ ->
            val results = api.search.searchSongs(query)
            converter.search.fromSearchResults(results, settings.thumbnailQuality).toFeedData()
        }
    }
}
