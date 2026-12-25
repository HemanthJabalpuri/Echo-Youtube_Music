package dev.brahmkshatriya.echo.extension.api

import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import sh.syk.kmpresources.library.model.Locale

/**
 * Root facade over all ytm-kt-backed API classes.
 */
class YTApi(
    val youtubei: YoutubeiApi = YoutubeiApi(dataLocale = Locale.parse(DEFAULT_LOCALE))
) {
    val search = SearchApi(youtubei)
    val suggestions = SuggestionsApi(youtubei)
    val visitor = VisitorApi(youtubei)
    val next = NextEndpoint(youtubei)
    val track = TrackApi(next)
    val related = RelatedApi(youtubei)
    val stream = StreamApi(youtubei)
    val radio = RadioApi(youtubei)

    companion object {
        const val DEFAULT_LOCALE = "en-GB"
    }
}
