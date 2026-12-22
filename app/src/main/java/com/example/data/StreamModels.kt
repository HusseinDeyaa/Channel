package com.example.data

import androidx.compose.runtime.Immutable
import androidx.media3.common.MimeTypes
import java.util.Locale

enum class StreamFormat(val badge: String, val mimeType: String?) {
    HLS("HLS", MimeTypes.APPLICATION_M3U8),
    DASH("DASH", MimeTypes.APPLICATION_MPD),
    SMOOTH_STREAMING("SS", MimeTypes.APPLICATION_SS),
    RTSP("RTSP", MimeTypes.APPLICATION_RTSP),
    TS("TS", MimeTypes.VIDEO_MP2T),
    MP4("MP4", MimeTypes.VIDEO_MP4),
    MKV("MKV", MimeTypes.VIDEO_MATROSKA),
    WEBM("WEBM", MimeTypes.VIDEO_WEBM),
    FLV("FLV", MimeTypes.VIDEO_FLV),
    AUDIO("AUDIO", null),
    PROGRESSIVE("STREAM", null),
    WEB("WEB", null),
}

@Immutable
data class StreamSource(
    val url: String,
    val title: String,
    val channelId: String? = null,
    val quality: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
    val group: String? = null,
    val countryCode: String? = null,
    val format: StreamFormat = detectStreamFormat(url),
    val isWebPage: Boolean = false,
)

sealed interface StreamsLoadState {
    data object Idle : StreamsLoadState
    data object Loading : StreamsLoadState
    data class Ready(val channelCount: Int, val streamCount: Int) : StreamsLoadState
    data class Failed(val message: String) : StreamsLoadState
}

enum class PlayerMode {
    VIDEO,
    WEB,
}

enum class AspectRatioMode(val labelResName: String) {
    FIT("fit"),
    FILL("fill"),
    ZOOM("zoom"),
}

@Immutable
data class PlayerSession(
    val title: String,
    val subtitle: String? = null,
    val channel: Channel? = null,
    val streams: List<StreamSource> = emptyList(),
    val activeStreamIndex: Int = 0,
    val webUrl: String? = null,
    val initialMode: PlayerMode = PlayerMode.VIDEO,
    val isAdult: Boolean = false,
    val isPlaylist: Boolean = false,
) {
    val activeStream: StreamSource? get() = streams.getOrNull(activeStreamIndex)
}

fun detectStreamFormat(rawUrl: String): StreamFormat {
    val lower = rawUrl.trim().lowercase(Locale.ROOT)
    val pathOnly = lower.substringBefore('?').substringBefore('#')
    return when {
        lower.startsWith("rtsp://") || lower.startsWith("rtsps://") -> StreamFormat.RTSP
        pathOnly.endsWith(".m3u8") || lower.contains("format=m3u8") || lower.contains("/hls/") -> StreamFormat.HLS
        pathOnly.endsWith(".mpd") || lower.contains("format=mpd") || lower.contains("/dash/") -> StreamFormat.DASH
        pathOnly.endsWith(".ism") || pathOnly.endsWith(".isml") || pathOnly.contains(".ism/manifest") -> StreamFormat.SMOOTH_STREAMING
        pathOnly.endsWith(".ts") || pathOnly.endsWith(".m2ts") || lower.contains("mpegts") -> StreamFormat.TS
        pathOnly.endsWith(".mp4") || pathOnly.endsWith(".m4v") || pathOnly.endsWith(".mov") -> StreamFormat.MP4
        pathOnly.endsWith(".mkv") -> StreamFormat.MKV
        pathOnly.endsWith(".webm") -> StreamFormat.WEBM
        pathOnly.endsWith(".flv") -> StreamFormat.FLV
        pathOnly.endsWith(".mp3") || pathOnly.endsWith(".aac") || pathOnly.endsWith(".ogg") ||
            pathOnly.endsWith(".m4a") || pathOnly.endsWith(".wav") || pathOnly.endsWith(".flac") -> StreamFormat.AUDIO
        lower.contains("youtube.com/") || lower.contains("youtu.be/") ||
            lower.contains("twitch.tv/") || lower.contains("dailymotion.com/") -> StreamFormat.WEB
        else -> StreamFormat.PROGRESSIVE
    }
}

fun isLikelyM3uPlaylistUrl(rawUrl: String): Boolean {
    val lower = rawUrl.trim().lowercase(Locale.ROOT)
    val pathOnly = lower.substringBefore('?').substringBefore('#')
    return pathOnly.endsWith(".m3u")
}
