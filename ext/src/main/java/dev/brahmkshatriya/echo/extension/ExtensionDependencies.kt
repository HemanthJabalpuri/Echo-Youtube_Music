package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.settings.Settings
import dev.brahmkshatriya.echo.extension.api.YTApi
import dev.brahmkshatriya.echo.extension.client.QuickSearchClientImpl
import dev.brahmkshatriya.echo.extension.client.RadioClientImpl
import dev.brahmkshatriya.echo.extension.client.SearchFeedClientImpl
import dev.brahmkshatriya.echo.extension.client.TrackClientImpl
import dev.brahmkshatriya.echo.extension.converter.YTConverter
import dev.brahmkshatriya.echo.extension.service.SettingsProvider
import dev.brahmkshatriya.echo.extension.stream.StreamResolver

/**
 * Holds the shared dependencies and client implementations.
 * Settings arrive via [YoutubeExtension.setSettings].
 */
object ExtensionDependencies {
    lateinit var settings: Settings

    private val settingsProvider = SettingsProvider { settings }

    val api = YTApi()
    val converter = YTConverter(settingsProvider)
    val streamResolver = StreamResolver(api.stream)

    val searchFeedClient = SearchFeedClientImpl(api, converter, settingsProvider)
    val trackClient = TrackClientImpl(api, converter, streamResolver, settingsProvider)
    val quickSearchClient = QuickSearchClientImpl(api, converter, searchFeedClient)
    val radioClient = RadioClientImpl(api, converter, settingsProvider)
}
