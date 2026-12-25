package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.ApiEndpoint
import dev.toastbits.ytmkt.model.external.RelatedGroup
import dev.toastbits.ytmkt.model.internal.YoutubeiBrowseResponse
import io.ktor.client.call.body
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.put
import sh.syk.kmpresources.library.model.Locale

/**
 * Fetches related content ("You might also like") via the browse endpoint,
 * using a related browse id (MPTR…) from the `next` response.
 */
class RelatedApi(override val api: YoutubeiApi) : ApiEndpoint() {

    suspend fun getRelated(relatedBrowseId: String): List<RelatedGroup> {
        Logger.d("Related: browse $relatedBrowseId")
        val response: HttpResponse = api.client.request {
            endpointPath("browse")
            addApiHeadersWithAuthenticated()
            postWithBody {
                put("browseId", relatedBrowseId)
            }
        }
        val parsed: BrowseResponse = response.body()
        val hl: Locale = api.dataLocale

        return parsed.contents.sectionListRenderer?.contents.orEmpty().mapNotNull { group ->
            RelatedGroup(
                title = group.title?.text,
                items = runCatching { group.getMediaItemsOrNull(hl, api) }.getOrNull(),
                description = group.description
            )
        }
    }

    @Serializable
    private class BrowseResponse(val contents: YoutubeiBrowseResponse.Content)
}
