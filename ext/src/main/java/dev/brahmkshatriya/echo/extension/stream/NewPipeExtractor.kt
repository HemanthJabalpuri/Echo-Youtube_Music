package dev.brahmkshatriya.echo.extension.stream

import dev.brahmkshatriya.echo.extension.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ExtractionException
import org.schabi.newpipe.extractor.exceptions.ParsingException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream
import java.util.concurrent.TimeUnit

data class ExtractResult(
    val muxed: List<StreamFormat>,
    val videoOnly: List<StreamFormat>,
    val audio: List<StreamFormat>
)

/**
 * NewPipe extraction wrapper: one [StreamInfo.getInfo] call returns
 * muxed, video-only, and audio formats as local [StreamFormat]s.
 */
class NewPipeExtractor {

    suspend fun extract(videoId: String): ExtractResult {
        ensureInitialized()

        val url = "https://www.youtube.com/watch?v=$videoId"
        Logger.d("NewPipe: extracting $videoId")

        val streamInfo = try {
            withContext(Dispatchers.IO) {
                StreamInfo.getInfo(ServiceList.YouTube, url)
            }
        } catch (e: ContentNotAvailableException) {
            Logger.e("NewPipe: video unavailable", e)
            throw Exception("Video unavailable: ${e.message}", e)
        } catch (e: ParsingException) {
            Logger.e("NewPipe: parse failed", e)
            throw Exception("Failed to parse video data: ${e.message}", e)
        } catch (e: ExtractionException) {
            Logger.e("NewPipe: extraction failed", e)
            throw Exception("Extraction failed: ${e.message}", e)
        } catch (e: Exception) {
            Logger.e("NewPipe: unexpected error", e)
            throw Exception("Failed to get video info: ${e.message}", e)
        }

        kotlin.coroutines.coroutineContext.ensureActive()

        val muxed = streamInfo.videoStreams
            .filter { it.isUrl && !it.content.isNullOrEmpty() && it.itag > 0 }
            .mapNotNull { it.toVideoFormat() }

        val videoOnly = streamInfo.videoOnlyStreams
            .filter { it.isUrl && !it.content.isNullOrEmpty() && it.itag > 0 }
            .mapNotNull { it.toVideoFormat() }

        val audio = streamInfo.audioStreams
            .distinctBy { it.itag }
            .filter { it.isUrl && !it.content.isNullOrEmpty() && it.itag > 0 }
            .mapNotNull { it.toAudioFormat() }
            .sortedWith(
                compareByDescending<StreamFormat> { it.codec.contains("opus", true) }
                    .thenByDescending { it.bitrateKbps }
            )

        Logger.d("NewPipe: $videoId -> muxed=${muxed.size}, video=${videoOnly.size}, audio=${audio.size}")

        if (muxed.isEmpty() && videoOnly.isEmpty() && audio.isEmpty()) {
            throw Exception("No valid streams found for $videoId")
        }

        return ExtractResult(muxed, videoOnly, audio)
    }

    private fun VideoStream.toVideoFormat(): StreamFormat? {
        val urlStr = content?.takeIf { it.isNotEmpty() } ?: return null
        return StreamFormat(
            url = urlStr,
            itag = itag,
            bitrateKbps = 0,
            codec = format?.mimeType ?: "video/unknown",
            height = height,
            fps = fps
        )
    }

    private fun AudioStream.toAudioFormat(): StreamFormat? {
        val urlStr = content?.takeIf { it.isNotEmpty() } ?: return null
        val mime = format?.mimeType ?: "audio/unknown"
        val name = format?.name ?: "unknown"
        val avg = averageBitrate
        val direct = bitrate
        val bps = when {
            avg != AudioStream.UNKNOWN_BITRATE -> avg * 1000
            direct != AudioStream.UNKNOWN_BITRATE -> direct
            else -> when {
                mime.contains("opus", true) || name.contains("opus", true) -> OPUS_DEFAULT_BITRATE
                mime.contains("aac", true) || mime.contains("mp4a", true) -> AAC_DEFAULT_BITRATE
                name.contains("m4a", true) -> AAC_DEFAULT_BITRATE
                else -> FALLBACK_BITRATE
            }
        }
        return StreamFormat(
            url = urlStr,
            itag = itag,
            bitrateKbps = bps / 1000,
            codec = mime
        )
    }

    companion object {
        @Volatile
        private var initialized = false

        private const val OPUS_DEFAULT_BITRATE = 160000
        private const val AAC_DEFAULT_BITRATE = 128000
        private const val FALLBACK_BITRATE = 128000

        private val httpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
                .retryOnConnectionFailure(true)
                .build()
        }

        private fun ensureInitialized() {
            if (initialized) return
            synchronized(this) {
                if (initialized) return

                NewPipe.init(object : Downloader() {
                    override fun execute(request: Request): Response {
                        return runBlocking(Dispatchers.IO) {
                            val builder = okhttp3.Request.Builder().url(request.url())
                            request.headers().forEach { (name, values) ->
                                values.forEach { value -> builder.addHeader(name, value) }
                            }
                            request.dataToSend()?.let { data ->
                                builder.post(data.toRequestBody(null))
                            }
                            val response = httpClient.newCall(builder.build()).execute()
                            val body = response.body?.string()
                            Response(
                                response.code,
                                response.message,
                                response.headers.toMultimap(),
                                body,
                                response.request.url.toString()
                            )
                        }
                    }
                })

                initialized = true
                Logger.d("NewPipe: initialized")
            }
        }
    }
}
