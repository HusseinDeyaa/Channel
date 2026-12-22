package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AspectRatioMode
import com.example.data.ExternalPlayerLauncher
import com.example.data.StreamSource
import kotlinx.coroutines.delay
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

data class LibVlcTrackOption(
    val id: Int,
    val name: String,
)

class LibVlcController internal constructor(
    private val mediaPlayer: MediaPlayer,
) {
    fun play() {
        runCatching { mediaPlayer.play() }
    }

    fun pause() {
        runCatching { mediaPlayer.pause() }
    }

    fun togglePlayPause() {
        runCatching {
            if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching {
            val length = mediaPlayer.length
            if (length > 0L) {
                mediaPlayer.time = positionMs.coerceIn(0L, length)
            }
        }
    }

    fun setRate(speed: Float) {
        runCatching { mediaPlayer.rate = speed }
    }

    fun getAudioTracks(): List<LibVlcTrackOption> = runCatching {
        mediaPlayer.audioTracks?.map { LibVlcTrackOption(it.id, it.name ?: "صوت ${it.id}") }.orEmpty()
    }.getOrDefault(emptyList())

    fun getSubtitleTracks(): List<LibVlcTrackOption> = runCatching {
        mediaPlayer.spuTracks?.map { LibVlcTrackOption(it.id, it.name ?: "ترجمة ${it.id}") }.orEmpty()
    }.getOrDefault(emptyList())

    fun setAudioTrack(id: Int) {
        runCatching { mediaPlayer.setAudioTrack(id) }
    }

    fun setSubtitleTrack(id: Int) {
        runCatching { mediaPlayer.setSpuTrack(id) }
    }

    fun getCurrentAudioTrackId(): Int = runCatching { mediaPlayer.audioTrack }.getOrDefault(-1)

    fun getCurrentSubtitleTrackId(): Int = runCatching { mediaPlayer.spuTrack }.getOrDefault(-1)

    fun isPlaying(): Boolean = runCatching { mediaPlayer.isPlaying }.getOrDefault(false)
}

/**
 * Full embedded LibVLC playback engine using org.videolan.android:libvlc-all.
 * Supports RTSP, RTMP, MMS, HTTP/S, HLS, DASH, MPEG-TS, MKV, AVI, FLV, MP4, AC3/EAC3/DTS, etc.
 */
@Composable
fun LibVlcPlayerView(
    stream: StreamSource,
    aspectMode: AspectRatioMode,
    playbackSpeed: Float,
    hardwareDecoding: Boolean,
    networkCachingMs: Int,
    reloadToken: Long,
    onControllerReady: (LibVlcController) -> Unit,
    onStateChanged: (isPlaying: Boolean, isBuffering: Boolean) -> Unit,
    onProgressChanged: (positionMs: Long, durationMs: Long, isLive: Boolean) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val libVlc = remember(hardwareDecoding, networkCachingMs) {
        val options = arrayListOf(
            "--no-drop-late-frames",
            "--no-skip-frames",
            "--rtsp-tcp",
            "--http-reconnect",
            "--network-caching=$networkCachingMs",
            "--live-caching=$networkCachingMs",
            "--file-caching=$networkCachingMs",
            "--avcodec-skiploopfilter=0",
            "--audio-time-stretch",
            "-vvv",
        )
        LibVLC(context, options)
    }

    val mediaPlayer = remember(libVlc) {
        MediaPlayer(libVlc)
    }

    val controller = remember(mediaPlayer) {
        LibVlcController(mediaPlayer)
    }

    val videoLayout = remember(context) {
        VLCVideoLayout(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            keepScreenOn = true
        }
    }

    DisposableEffect(mediaPlayer, videoLayout, lifecycleOwner) {
        onControllerReady(controller)
        mediaPlayer.attachViews(videoLayout, null, false, false)

        val listener = MediaPlayer.EventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Opening -> {
                    onStateChanged(false, true)
                }
                MediaPlayer.Event.Buffering -> {
                    val pct = event.buffering
                    onStateChanged(mediaPlayer.isPlaying, pct < 99f)
                }
                MediaPlayer.Event.Playing -> {
                    onStateChanged(true, false)
                }
                MediaPlayer.Event.Paused -> {
                    onStateChanged(false, false)
                }
                MediaPlayer.Event.Stopped -> {
                    onStateChanged(false, false)
                }
                MediaPlayer.Event.EndReached -> {
                    onStateChanged(false, false)
                }
                MediaPlayer.Event.EncounteredError -> {
                    onStateChanged(false, false)
                    onError("تعذر تشغيل البث عبر محرك LibVLC المدمج — قد يكون الرابط متوقفاً أو محجوباً جغرافياً.")
                }
            }
        }
        mediaPlayer.setEventListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> runCatching { mediaPlayer.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching {
                mediaPlayer.setEventListener(null)
                mediaPlayer.stop()
                mediaPlayer.detachViews()
                mediaPlayer.release()
            }
            runCatching {
                libVlc.release()
            }
        }
    }

    // Load and play media whenever stream URL or reloadToken changes
    LaunchedEffect(mediaPlayer, stream.url, stream.userAgent, stream.referrer, hardwareDecoding, networkCachingMs, reloadToken) {
        onStateChanged(false, true)
        runCatching {
            mediaPlayer.stop()
            val uri = Uri.parse(stream.url)
            val media = Media(libVlc, uri)
            media.setHWDecoderEnabled(hardwareDecoding, false)
            media.addOption(":network-caching=$networkCachingMs")
            media.addOption(":live-caching=$networkCachingMs")
            media.addOption(":clock-jitter=0")
            media.addOption(":clock-synchro=0")
            media.addOption(":http-reconnect=true")
            media.addOption(":rtsp-tcp")

            val ua = stream.userAgent?.takeIf { it.isNotBlank() } ?: ExternalPlayerLauncher.VLC_USER_AGENT
            media.addOption(":http-user-agent=$ua")
            stream.referrer?.takeIf { it.isNotBlank() }?.let { ref ->
                media.addOption(":http-referrer=$ref")
            }

            mediaPlayer.media = media
            media.release()
            mediaPlayer.rate = playbackSpeed
            mediaPlayer.play()
        }.onFailure { err ->
            onStateChanged(false, false)
            onError(err.localizedMessage ?: "فشل تهيئة محرك LibVLC لهذا الرابط")
        }
    }

    // Apply playback speed updates
    LaunchedEffect(mediaPlayer, playbackSpeed) {
        runCatching { mediaPlayer.rate = playbackSpeed }
    }

    // Apply aspect ratio / video scale changes
    LaunchedEffect(mediaPlayer, aspectMode) {
        runCatching {
            mediaPlayer.videoScale = when (aspectMode) {
                AspectRatioMode.FIT -> MediaPlayer.ScaleType.SURFACE_BEST_FIT
                AspectRatioMode.ZOOM -> MediaPlayer.ScaleType.SURFACE_FIT_SCREEN
                AspectRatioMode.FILL -> MediaPlayer.ScaleType.SURFACE_FILL
            }
        }
    }

    // Poll progress & live state
    LaunchedEffect(mediaPlayer, stream.url) {
        while (true) {
            runCatching {
                if (mediaPlayer.isPlaying) {
                    val length = mediaPlayer.length.coerceAtLeast(0L)
                    val time = mediaPlayer.time.coerceAtLeast(0L)
                    onProgressChanged(time, length, length <= 0L)
                }
            }
            delay(500)
        }
    }

    AndroidView(
        factory = { videoLayout },
        modifier = modifier,
    )
}
