package dev.brahmkshatriya.echo.extension

import dev.brahmkshatriya.echo.common.clients.ExtensionClient
import dev.brahmkshatriya.echo.common.clients.QuickSearchClient
import dev.brahmkshatriya.echo.common.clients.RadioClient
import dev.brahmkshatriya.echo.common.clients.TrackClient
import dev.brahmkshatriya.echo.common.settings.Setting
import dev.brahmkshatriya.echo.common.settings.SettingList
import dev.brahmkshatriya.echo.common.settings.SettingSwitch
import dev.brahmkshatriya.echo.common.settings.Settings
import dev.brahmkshatriya.echo.extension.service.SettingsProvider

/**
 * Echo extension entry point.
 */
class YoutubeExtension : ExtensionClient,
    TrackClient by ExtensionDependencies.trackClient,
    QuickSearchClient by ExtensionDependencies.quickSearchClient,
    RadioClient by ExtensionDependencies.radioClient {

    override suspend fun getSettingItems(): List<Setting> = listOf(
        SettingSwitch(
            "High Thumbnail Quality",
            SettingsProvider.KEY_HIGH_QUALITY,
            "Use high quality thumbnails, will cause more data usage.",
            true
        ),
        SettingSwitch(
            "Prefer Videos",
            SettingsProvider.KEY_PREFER_VIDEOS,
            "Prefer videos over audio when available.",
            false
        ),
        SettingList(
            "Video Quality [Most of Time only 360p is available]",
            SettingsProvider.KEY_VIDEO_QUALITY,
            "Maximum video quality for playback. Higher quality uses more data and may buffer more.",
            entryTitles = listOf("360p", "480p", "720p", "Best Available"),
            entryValues = listOf("360", "480", "720", SettingsProvider.BEST_AVAILABLE.toString()),
            defaultEntryIndex = 1
        ),
        SettingSwitch(
            "Include video results",
            SettingsProvider.KEY_INCLUDE_VIDEO_RESULTS,
            "Include video results in search and related content.",
            false
        ),
        SettingSwitch(
            "Enable radio",
            SettingsProvider.KEY_ENABLE_RADIO,
            "Enable endless queue by creating a radio for the current track.",
            false
        )
    )

    override fun setSettings(settings: Settings) {
        ExtensionDependencies.settings = settings
    }
}
