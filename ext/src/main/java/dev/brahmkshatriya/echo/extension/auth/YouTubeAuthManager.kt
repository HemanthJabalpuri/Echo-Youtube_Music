package dev.brahmkshatriya.echo.extension.auth

import dev.brahmkshatriya.echo.common.helpers.ClientException
import dev.brahmkshatriya.echo.common.models.User
import dev.brahmkshatriya.echo.extension.endpoints.EchoVisitorEndpoint
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiApi
import dev.toastbits.ytmkt.impl.youtubei.YoutubeiAuthenticationState
import io.ktor.client.call.body
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.headers
import kotlinx.serialization.json.Json


class YouTubeAuthManager(
    private val api: YoutubeiApi,
    private val visitorEndpoint: EchoVisitorEndpoint
) {
    private var authState: YoutubeiAuthenticationState? = null
    
    private var pendingCredentials: PendingCredentials? = null
    
    private data class PendingCredentials(
        val cookie: String,
        val auth: String,
        val userId: String
    )

    suspend fun ensureVisitorId(): Result<String> = runCatching {
        api.visitorId ?: run {
            val visitorId = visitorEndpoint.getVisitorId()
            api.visitorId = visitorId
            visitorId
        }
    }

    fun storeCredentialsForLazyInit(cookie: String, auth: String, userId: String) {
        pendingCredentials = PendingCredentials(cookie, auth, userId)
        println("Stored credentials for lazy authentication")
    }

    fun logout() {
        authState = null
        pendingCredentials = null
        api.userAuthState = null
        println("Logged out and cleared credentials")
    }


    fun isAuthenticated(): Boolean = api.userAuthState != null || authState != null
}
