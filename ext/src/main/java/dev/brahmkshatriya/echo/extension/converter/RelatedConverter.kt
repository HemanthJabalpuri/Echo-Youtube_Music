package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Shelf
import dev.toastbits.ytmkt.model.external.RelatedGroup
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong
import dev.brahmkshatriya.echo.extension.service.SettingsProvider

/**
 * Converts related content groups to Echo shelves (tracks only, no videos).
 * One shelf per group that contains songs.
 */
 class RelatedConverter(
    private val trackConverter: TrackConverter,
    private val settings: SettingsProvider
) {
    fun fromGroups(
        groups: List<RelatedGroup>,
        quality: ThumbnailProvider.Quality
    ): List<Shelf> {
        val includeVideos = settings.includeVideoResults
        val shelves = mutableListOf<Shelf>()

        for (group in groups) {
            val tracks = group.items.orEmpty()
                .filterSongs(includeVideos)
                .map { trackConverter.fromYtmSong(it, quality) }

            if (tracks.isEmpty()) continue

            shelves.add(
                Shelf.Lists.Items(
                    id = "related_${shelves.size}",
                    title = group.title ?: "Related",
                    list = tracks
                )
            )
        }

        return shelves
    }
}
