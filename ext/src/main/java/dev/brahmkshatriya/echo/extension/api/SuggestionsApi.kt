package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.endpoint.SearchSuggestion
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints

/**
 * Search suggestions via ytm-kt's SearchSuggestions endpoint.
 */
class SuggestionsApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun getSuggestions(query: String): List<SearchSuggestion> {
        Logger.d("Suggestions: query=$query")
        return runCatching {
            val endpoint = endpoints.SearchSuggestions
                ?: throw Exception("SearchSuggestions endpoint not available")
            endpoint.getSearchSuggestions(query).getOrThrow()
        }.getOrElse { e ->
            Logger.d("Suggestions: failed for '$query': ${e.message}")
            emptyList()
        }
    }
}
