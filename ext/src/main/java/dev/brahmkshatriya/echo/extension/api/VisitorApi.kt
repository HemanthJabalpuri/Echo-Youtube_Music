package dev.brahmkshatriya.echo.extension.api

import dev.brahmkshatriya.echo.extension.utils.Logger
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi

/**
 * Seeds [YoutubeiApi.visitorId] once; ytm-kt's own endpoints read it afterwards.
 */
class VisitorApi(
    private val api: YoutubeiApi
) {
    suspend fun ensureVisitorId(): String {
        api.visitorId?.let { return it }

        Logger.d("Visitor: fetching visitor id")
        val visitorId = api.GetVisitorId.getVisitorId().getOrThrow()
        api.visitorId = visitorId
        Logger.d("Visitor: got visitor id")
        return visitorId
    }
}
