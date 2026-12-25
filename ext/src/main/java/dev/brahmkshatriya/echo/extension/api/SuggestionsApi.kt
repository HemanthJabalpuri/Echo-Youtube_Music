package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.endpoint.SearchSuggestion
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi

/**
 * Search suggestions via ytm-kt's [YoutubeiApi.SearchSuggestions] endpoint.
 */
class SuggestionsApi(
    private val api: YoutubeiApi
) {
    suspend fun getSuggestions(query: String): List<SearchSuggestion> {
        Logger.d("Suggestions: query=$query")
        return runCatching {
            api.SearchSuggestions.getSearchSuggestions(query).getOrThrow()
        }.getOrElse { e ->
            Logger.d("Suggestions: failed for '$query': ${e.message}")
            emptyList()
        }
    }
}
