package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.endpoint.SearchResults
import dev.toastbits.ytmkt.endpoint.SearchType
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints

/**
 * Track search via ytm-kt's Search endpoint.
 */
class SearchApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun searchSongs(query: String): SearchResults {
        if (query.isBlank()) {
            Logger.d("Search: blank query, returning empty")
            return SearchResults(emptyList(), null, null, null)
        }
        Logger.d("Search: query=$query")
        val params = SearchType.SONG.getDefaultParams()
        val search = endpoints.Search
            ?: throw Exception("Search endpoint not available")
        return search.search(query, params = params).getOrThrow()
    }
}
