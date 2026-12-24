package dev.brahmkshatriya.echo.extension.streaming

import dev.brahmkshatriya.echo.common.models.NetworkRequest
import dev.brahmkshatriya.echo.common.models.Streamable
import dev.brahmkshatriya.echo.common.settings.Settings
import dev.brahmkshatriya.echo.extension.RealNewPipeVideoFormatsEndpoint
import dev.brahmkshatriya.echo.extension.utils.RetryUtils


class YouTubeStreamResolver(
    private val settings: Settings,
    private val visitorEndpoint: dev.brahmkshatriya.echo.extension.endpoints.EchoVisitorEndpoint
) {
    private fun getRealNewPipe() = RealNewPipeVideoFormatsEndpoint()

    private val maxVideoQuality: Int
        get() = settings.getString("video_quality")?.toIntOrNull() ?: 480  

    suspend fun resolveStreamable(videoId: String, preferVideos: Boolean): Streamable.Media {
        println("Loading streamable media for video ID: $videoId")
        
        return RetryUtils.retryWithBackoff(
            maxRetries = 3,
            initialDelay = 1000L,
            maxDelay = 10000L
        ) {
            resolveStreamableInternal(videoId, preferVideos)
        }
    }

    private suspend fun resolveStreamableInternal(videoId: String, preferVideos: Boolean): Streamable.Media {
        val errorReasons = mutableListOf<String>()
        
        //RealNewPipe
        println("RealNewPipe extractor for video ID: $videoId, preferVideos: $preferVideos")
        val realNewPipeResult = tryRealNewPipeExtractor(videoId, preferVideos)
        if (realNewPipeResult is ExtractionResult.Success) {
            println("Successfully loaded streamable media using RealNewPipe extractor")
            return realNewPipeResult.media
        } else if (realNewPipeResult is ExtractionResult.Error) {
            errorReasons.add("RealNewPipe: ${realNewPipeResult.reason}")
        }

        val detailedError = if (errorReasons.isNotEmpty()) {
            "Failed to resolve streaming URLs for video $videoId:\n" + errorReasons.joinToString("\n")
        } else {
            "Failed to resolve streaming URLs for video $videoId - all extraction methods failed"
        }
        throw Exception(detailedError)
    }
    
    private sealed class ExtractionResult {
        data class Success(val media: Streamable.Media) : ExtractionResult()
        data class Error(val reason: String) : ExtractionResult()
        object Failed : ExtractionResult()
    }
    

    private suspend fun tryRealNewPipeExtractor(videoId: String, preferVideos: Boolean): ExtractionResult {
        return try {
            if (preferVideos) {
                println("RealNewPipe Attempting to get muxed video+audio streams for: $videoId (max quality: ${maxVideoQuality}p)")
                val muxedResult = getRealNewPipe().getMuxedVideoStreams(videoId)

                if (muxedResult.isSuccess) {
                    val allMuxedFormats = muxedResult.getOrThrow()
                    println("RealNewPipe Got ${allMuxedFormats.size} total muxed video+audio streams")

                    val muxedFormats = if (maxVideoQuality < Int.MAX_VALUE) {
                        allMuxedFormats.filter { format ->
                            val heightMatch = Regex("(\\d+)p").find(format.mimeType)
                            val height = heightMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
                            height <= maxVideoQuality
                        }.also {
                            println("RealNewPipe Filtered to ${it.size} streams <= ${maxVideoQuality}p")
                        }
                    } else {
                        println("RealNewPipe Using all available qualities (Best Available)")
                        allMuxedFormats
                    }

                    if (muxedFormats.isEmpty()) {
                        println("RealNewPipe No muxed streams match quality setting ${maxVideoQuality}p, trying audio-only fallback")
                    } else {
                        val muxedSources = muxedFormats.map { format ->
                            val qualityKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0
                            Streamable.Source.Http(
                                request = NetworkRequest(url = format.url!!),
                                type = Streamable.SourceType.Progressive,
                                quality = qualityKbps,
                                title = format.mimeType
                            )
                        }

                        println("RealNewPipe Returning ${muxedSources.size} muxed video+audio sources (instant playback, perfect sync)")
                        return ExtractionResult.Success(Streamable.Media.Server(muxedSources, merged = false))
                    }
                } else {
                    println("RealNewPipe Muxed streams failed: ${muxedResult.exceptionOrNull()?.message}")
                }
            }

            println("RealNewPipe Attempting to get audio streams for: $videoId")
            val streamsResult = getRealNewPipe().getSeparateStreams(
                videoId = videoId,
                maxQuality = null
            )
            
            if (streamsResult.isFailure) {
                println("RealNewPipe Failed to get audio streams: ${streamsResult.exceptionOrNull()?.message}")
                return ExtractionResult.Failed
            }
            
            val (_, audioFormats) = streamsResult.getOrThrow()
            println("RealNewPipe Got ${audioFormats.size} audio streams")
            
            if (audioFormats.isEmpty()) {
                println("RealNewPipe No audio streams available")
                return ExtractionResult.Failed
            }
            
            val audioSources = audioFormats.map { format ->
                val bitrateKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0
                Streamable.Source.Http(
                    request = NetworkRequest(url = format.url!!),
                    type = Streamable.SourceType.Progressive,
                    quality = bitrateKbps,
                    title = "Audio - ${format.mimeType} - ${bitrateKbps}kbps"
                )
            }
            
            println("RealNewPipe Returning ${audioSources.size} audio-only sources (instant playback)")
            return ExtractionResult.Success(Streamable.Media.Server(audioSources, merged = false))
        } catch (e: Exception) {
            println("RealNewPipe Exception: ${e.message}")
            e.printStackTrace()
            val errorMsg = e.message ?: "Unknown error"
            return when {
                errorMsg.contains("age", ignoreCase = true) || errorMsg.contains("restricted", ignoreCase = true) -> 
                    ExtractionResult.Error("Age-restricted content (Not playable at the moment)")
                errorMsg.contains("geo", ignoreCase = true) || errorMsg.contains("region", ignoreCase = true) || errorMsg.contains("blocked", ignoreCase = true) -> 
                    ExtractionResult.Error("Geo-blocked (Seems not available in your region)")
                errorMsg.contains("unavailable", ignoreCase = true) -> 
                    ExtractionResult.Error("Video unavailable")
                else -> ExtractionResult.Error(errorMsg)
            }
        }
    }
}
