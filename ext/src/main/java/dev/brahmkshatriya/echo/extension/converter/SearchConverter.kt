package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Shelf
import dev.toastbits.ytmkt.endpoint.SearchResults
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong
import dev.brahmkshatriya.echo.extension.service.SettingsProvider

/**
 * Converts ytm-kt [SearchResults] to Echo [Shelf]s (tracks only).
 */
 class SearchConverter(
    private val trackConverter: TrackConverter,
    private val settings: SettingsProvider
) {
    fun fromSearchResults(
        results: SearchResults,
        quality: ThumbnailProvider.Quality
    ): List<Shelf> {
        val includeVideos = settings.includeVideoResults
        val shelves = mutableListOf<Shelf>()

        for ((layout, _) in results.categories) {
            val tracks = layout.items
                .filterSongs(includeVideos)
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
