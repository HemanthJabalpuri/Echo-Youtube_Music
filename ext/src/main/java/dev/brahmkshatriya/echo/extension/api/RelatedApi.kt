package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.model.external.RelatedGroup
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints

/**
 * Related content via ytm-kt's SongRelatedContent endpoint.
 */
class RelatedApi(
    private val endpoints: YoutubeiEndpoints
) {
    suspend fun getRelated(relatedBrowseId: String): List<RelatedGroup> {
        Logger.d("Related: browse $relatedBrowseId")
        val endpoint = endpoints.SongRelatedContent
            ?: throw Exception("SongRelatedContent endpoint not available")
        return endpoint.getSongRelated(relatedBrowseId).getOrThrow()
    }
}
