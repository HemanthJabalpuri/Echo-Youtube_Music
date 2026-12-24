package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Shelf
import dev.toastbits.ytmkt.endpoint.SearchResults
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

/**
 * Converts ytm-kt [SearchResults] to Echo [Shelf]s (tracks only).
 */
class SearchConverter(
    private val trackConverter: TrackConverter
) {
    fun fromSearchResults(
        results: SearchResults,
        quality: ThumbnailProvider.Quality
    ): List<Shelf> {
        val shelves = mutableListOf<Shelf>()

        for ((layout, _) in results.categories) {
            val tracks = layout.items
                .filterIsInstance<YtmSong>()
                .map { trackConverter.fromYtmSong(it, quality) }

            if (tracks.isEmpty()) continue

            shelves.add(
                Shelf.Lists.Items(
                    id = "search_${shelves.size}",
                    title = "Songs",
                    list = tracks
                )
            )
        }

        return shelves
    }
}
