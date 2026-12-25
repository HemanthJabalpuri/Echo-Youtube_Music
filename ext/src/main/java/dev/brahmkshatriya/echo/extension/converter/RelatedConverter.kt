package dev.brahmkshatriya.echo.extension.converter

import dev.brahmkshatriya.echo.common.models.Shelf
import dev.toastbits.ytmkt.model.external.RelatedGroup
import dev.toastbits.ytmkt.model.external.ThumbnailProvider
import dev.toastbits.ytmkt.model.external.mediaitem.YtmSong

/**
 * Converts related content groups to Echo shelves (tracks only).
 */
class RelatedConverter(
    private val trackConverter: TrackConverter
) {
    fun fromGroups(
        groups: List<RelatedGroup>,
        quality: ThumbnailProvider.Quality
    ): List<Shelf> {
        val shelves = mutableListOf<Shelf>()

        for (group in groups) {
            val tracks = group.items
                .orEmpty()
                .filterIsInstance<YtmSong>()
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
