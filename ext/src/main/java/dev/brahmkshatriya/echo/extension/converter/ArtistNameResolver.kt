package dev.brahmkshatriya.echo.extension.converter

import dev.toastbits.ytmkt.model.external.mediaitem.YtmArtist

/**
 * Fills missing artist names using known hints (no network lookups).
 */
class ArtistNameResolver {

    fun resolve(
        artists: List<YtmArtist>?,
        knownArtists: List<YtmArtist>? = null,
        knownNames: Map<String, String> = emptyMap()
    ): List<YtmArtist> {
        if (artists.isNullOrEmpty()) return emptyList()

        val hints = buildMap {
            knownArtists.orEmpty().forEach { artist ->
                if (artist.id.isNotBlank()) artist.name.usableArtistName()?.let { putIfAbsent(artist.id, it) }
            }
            knownNames.forEach { (id, name) ->
                if (id.isNotBlank()) name.usableArtistName()?.let { putIfAbsent(id, it) }
            }
        }

        return artists.map { artist ->
            val name = artist.name.usableArtistName() ?: hints[artist.id]
            artist.copy(name = name ?: artist.name)
        }
    }
}
