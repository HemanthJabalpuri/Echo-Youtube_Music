package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.model.ApiEndpoint
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong
import dev.toastbits.ytmkt.radio.YoutubeiNextResponse
import io.ktor.client.call.body
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import kotlinx.serialization.json.put

/**
 * Own `next` request with a tolerant parser, returning [YtmSong].
 * Handles wrapper-rendered items and null-safe artist/album/duration extraction.
 */
class NextEndpoint(override val api: YoutubeiApi) : ApiEndpoint() {

    suspend fun loadSong(songId: String): YtmSong {
        Logger.d("Next: loading $songId")
        val response: HttpResponse = api.client.request {
            endpointPath("next")
            addApiHeadersWithAuthenticated()
            postWithBody {
                put("enablePersistentPlaylistPanel", true)
                put("isAudioOnly", true)
                put("videoId", songId)
            }
        }
        val data: YoutubeiNextResponse = response.body()
        return parse(songId, data)
    }

    private suspend fun parse(songId: String, data: YoutubeiNextResponse): YtmSong {
        val tabs = data.contents.singleColumnMusicWatchNextResultsRenderer
            .tabbedRenderer.watchNextTabbedResultsRenderer.tabs

        Logger.d("Next: tabs=" + tabs.mapIndexed { i, t ->
            "$i:${t.tabRenderer.endpoint?.browseEndpoint?.browseId ?: "-"}"
        }.joinToString(", "))

        fun tabBrowseId(prefix: String): String? = tabs.firstOrNull { tab ->
            tab.tabRenderer.endpoint?.browseEndpoint?.browseId?.startsWith(prefix) == true
        }?.tabRenderer?.endpoint?.browseEndpoint?.browseId

        val lyricsId = tabBrowseId("MPLYt")
        val relatedId = tabBrowseId("MPTR")

        val panel = tabs.getOrNull(0)?.tabRenderer?.content
            ?.musicQueueRenderer?.content?.playlistPanelRenderer
            ?: error("Next: missing playlistPanelRenderer for $songId")

        val video = panel.contents.firstOrNull()?.getRenderer()
            ?: error("Next: missing song renderer for $songId")

        val title = video.title.first_text
        val isExplicit = video.badges?.any { it.isExplicit() } == true
        val artists = runCatching { video.getArtists(api).getOrThrow() }.getOrNull().orEmpty()
        val album = runCatching { video.getAlbum().getOrThrow() }.getOrNull()
        val duration = runCatching { video.getDuration(api.dataLocale)?.inWholeMilliseconds }.getOrNull()

        return YtmSong(
            id = songId,
            name = title,
            artists = artists,
            album = album,
            is_explicit = isExplicit,
            lyrics_browse_id = lyricsId,
            related_browse_id = relatedId,
            thumbnail_provider = ThumbnailProvider.fromThumbnails(video.thumbnail.thumbnails),
            duration = duration
        )
    }
}
