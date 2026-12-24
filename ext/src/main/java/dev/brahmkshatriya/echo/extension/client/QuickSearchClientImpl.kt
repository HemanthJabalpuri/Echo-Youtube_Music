package dev.brahmkshatriya.echo.extension.client

import dev.brahmkshatriya.echo.common.clients.QuickSearchClient
import dev.brahmkshatriya.echo.common.clients.SearchFeedClient
import dev.brahmkshatriya.echo.common.models.Feed
import dev.brahmkshatriya.echo.common.models.QuickSearchItem
import dev.brahmkshatriya.echo.common.models.Shelf
import dev.brahmkshatriya.echo.extension.api.YTApi
import dev.brahmkshatriya.echo.extension.converter.YTConverter
import dev.brahmkshatriya.echo.extension.utils.Logger

/**
 * Implements Echo's [QuickSearchClient] (suggestions only; delete is unsupported).
 * [loadSearchFeed] is forwarded to the provided [SearchFeedClient].
 */
class QuickSearchClientImpl(
    private val api: YTApi,
    private val converter: YTConverter,
    private val searchFeedClient: SearchFeedClient
) : QuickSearchClient {

    override suspend fun quickSearch(query: String): List<QuickSearchItem> {
        if (query.isBlank()) return emptyList()
        Logger.d("QuickSearch: query=$query")
        return api.suggestions.getSuggestions(query)
            .map { converter.quickSearch.fromSuggestion(it) }
    }

    override suspend fun deleteQuickSearch(item: QuickSearchItem) {
        // History-suggestion deletion is not supported.
    }

    override suspend fun loadSearchFeed(query: String): Feed<Shelf> {
        return searchFeedClient.loadSearchFeed(query)
    }
}
