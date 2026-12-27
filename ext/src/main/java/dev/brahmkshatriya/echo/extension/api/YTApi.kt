package dev.brahmkshatriya.echo.extension.api

import dev.toastbits.ytmkt.model.YtmApiConfig
import dev.toastbits.ytmkt.youtubei.api.YoutubeiEndpoints
import sh.syk.kmpresources.library.model.Locale

/**
 * Root facade over all ytm-kt-backed API classes.
 */
class YTApi(
    locale: Locale = Locale.parse(DEFAULT_LOCALE)
) {
    val endpoints: YoutubeiEndpoints = YoutubeiEndpoints(
        config = YtmApiConfig(locale = locale)
    )

    val search = SearchApi(endpoints)
    val suggestions = SuggestionsApi(endpoints)
    val track = TrackApi(endpoints)
    val radio = RadioApi(endpoints)
    val related = RelatedApi(endpoints)

    companion object {
        const val DEFAULT_LOCALE = "en-GB"
    }
}
