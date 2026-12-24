package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.endpoint.SearchResults
import dev.toastbits.ytmkt.endpoint.SearchType
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi

/**
 * Track search via ytm-kt's [YoutubeiApi.Search] endpoint.
 */
class SearchApi(
    private val api: YoutubeiApi
) {
    suspend fun searchSongs(query: String): SearchResults {
        Logger.d("Search: query=$query")
        val params = SearchType.SONG.getDefaultParams()
        return api.Search.search(query, params = params).getOrThrow()
    }
}
