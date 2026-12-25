package dev.brahmkshatriya.echo.extension.service

import dev.brahmkshatriya.echo.common.settings.Settings
import dev.toastbits.ytmkt.model.external.ThumbnailProvider

/**
 * Single reader for the extension's settings keys.
 * Reads through a supplier so settings can arrive via setSettings after construction.
 */
class SettingsProvider(
    private val provider: () -> Settings
) {
    private val settings: Settings get() = provider()

    val thumbnailQuality: ThumbnailProvider.Quality
        get() = if (settings.getBoolean(KEY_HIGH_QUALITY) == true) {
            ThumbnailProvider.Quality.HIGH
        } else {
            ThumbnailProvider.Quality.LOW
        }

    val preferVideos: Boolean
        get() = settings.getBoolean(KEY_PREFER_VIDEOS) == true

    /** Returns the max video height, or [BEST_AVAILABLE] for no upper bound. */
    val maxVideoQuality: Int
        get() = settings.getString(KEY_VIDEO_QUALITY)?.toIntOrNull() ?: DEFAULT_VIDEO_QUALITY

    val includeVideoResults: Boolean
        get() = settings.getBoolean(KEY_INCLUDE_VIDEO_RESULTS) == true

    val enableRadio: Boolean
        get() = settings.getBoolean(KEY_ENABLE_RADIO) == true

    companion object {
        const val KEY_HIGH_QUALITY = "high_quality"
        const val KEY_PREFER_VIDEOS = "prefer_videos"
        const val KEY_VIDEO_QUALITY = "video_quality"

        const val DEFAULT_VIDEO_QUALITY = 480

        /** Sentinel value meaning "no height limit". */
        const val BEST_AVAILABLE = 999999

        const val KEY_INCLUDE_VIDEO_RESULTS = "include_video_results"

        const val KEY_ENABLE_RADIO = "enable_radio"
    }
}
