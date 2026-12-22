package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.AspectRatioMode
import com.example.data.Channel
import com.example.data.DefaultPlayerEngine
import com.example.data.ExternalPlayerLauncher
import com.example.data.ExternalPlayerTarget
import com.example.data.PlayerMode
import com.example.data.PlayerSession
import com.example.data.StreamFormat
import com.example.data.StreamRepository
import com.example.ui.components.ChannelCard
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.LibVlcController
import com.example.ui.components.LibVlcPlayerView
import com.example.ui.components.PlayerTrackSheet
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalStudioColors
import kotlinx.coroutines.delay

private enum class EmbeddedEngine {
    LIBVLC,
    EXOPLAYER,
    EXOPLAYER_VLC_UA,
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    session: PlayerSession,
    relatedChannels: List<Channel>,
    favoriteIds: Set<String>,
    liveChannelIds: Set<String>,
    logoUrls: Map<String, String>,
    showLogos: Boolean,
    defaultEngine: DefaultPlayerEngine,
    vlcHardwareDecoding: Boolean,
    networkCachingMs: Int,
    onBack: () -> Unit,
    onSelectStreamIndex: (Int) -> Unit,
    onOpenCustomStreamDialog: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayRelatedChannel: (Channel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val studio = LocalStudioColors.current

    val activeStream = session.activeStream
    val effectiveWebUrl = session.webUrl ?: activeStream?.takeIf { it.isWebPage || it.format == StreamFormat.WEB }?.url
    val hasPlayableVideo = activeStream != null && !activeStream.isWebPage && activeStream.format != StreamFormat.WEB

    var mode by remember(session.title, session.activeStreamIndex, session.initialMode) {
        mutableStateOf(
            when {
                hasPlayableVideo -> session.initialMode
                !effectiveWebUrl.isNullOrBlank() -> PlayerMode.WEB
                else -> PlayerMode.VIDEO
            }
        )
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(AspectRatioMode.FIT) }
    var showControls by remember { mutableStateOf(true) }
    var showTrackSheet by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var isBuffering by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isLive by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // WebView / LibVLC / engine state
    var webErrorText by remember(effectiveWebUrl) { mutableStateOf<String?>(null) }
    var webReloadToken by remember { mutableLongStateOf(0L) }
    var vlcReloadToken by remember { mutableLongStateOf(0L) }
    var libVlcController by remember { mutableStateOf<LibVlcController?>(null) }
    var selectedEngine by remember(activeStream?.url, defaultEngine) {
        mutableStateOf(
            when (defaultEngine) {
                DefaultPlayerEngine.EXOPLAYER -> EmbeddedEngine.EXOPLAYER
                DefaultPlayerEngine.EXOPLAYER_VLC_UA -> EmbeddedEngine.EXOPLAYER_VLC_UA
                DefaultPlayerEngine.LIBVLC,
                DefaultPlayerEngine.EXTERNAL_VLC,
                DefaultPlayerEngine.EXTERNAL_MX,
                -> EmbeddedEngine.LIBVLC
            }
        )
    }
    val useLibVlc = selectedEngine == EmbeddedEngine.LIBVLC
    val useVlcUserAgent = selectedEngine == EmbeddedEngine.EXOPLAYER_VLC_UA

    val showDockedHeader = !isFullscreen && (mode == PlayerMode.WEB || !hasPlayableVideo)

    // Fullscreen system bar & orientation management
    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Build ExoPlayer tuned for universal IPTV/media playback (used when Exo engine is selected)
    val exoPlayer = remember(activeStream?.url, activeStream?.userAgent, activeStream?.referrer, useVlcUserAgent) {
        val streamUa = activeStream?.userAgent?.takeIf { it.isNotBlank() }
        val resolvedUa = when {
            useVlcUserAgent -> ExternalPlayerLauncher.VLC_USER_AGENT
            streamUa != null -> streamUa
            else -> StreamRepository.DEFAULT_USER_AGENT
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setUserAgent(resolvedUa)

        val extraHeaders = buildMap<String, String> {
            activeStream?.referrer?.takeIf { it.isNotBlank() }?.let { ref ->
                put("Referer", ref)
                runCatching {
                    val uri = Uri.parse(ref)
                    if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                        put("Origin", "${uri.scheme}://${uri.host}")
                    }
                }
            }
        }
        if (extraHeaders.isNotEmpty()) {
            httpFactory.setDefaultRequestProperties(extraHeaders)
        }

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_500, 3_000)
            .build()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    // Bind player listener and lifecycle
    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (useLibVlc) return
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    isLive = exoPlayer.isCurrentMediaItemLive
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                if (!useLibVlc) isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                if (useLibVlc) return
                isBuffering = false
                errorMessage = humanReadablePlaybackError(error)
                showControls = true
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                Lifecycle.Event.ON_START -> if (mode == PlayerMode.VIDEO && hasPlayableVideo && !useLibVlc) {
                    exoPlayer.playWhenReady = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load active stream into ExoPlayer only when Exo engine is active
    LaunchedEffect(exoPlayer, activeStream?.url, mode, useLibVlc) {
        if (mode == PlayerMode.VIDEO && hasPlayableVideo && activeStream != null && !useLibVlc) {
            errorMessage = null
            isBuffering = true
            val mediaItemBuilder = MediaItem.Builder()
                .setUri(Uri.parse(activeStream.url))
            activeStream.format.mimeType?.let { mime ->
                mediaItemBuilder.setMimeType(mime)
            }
            exoPlayer.setMediaItem(mediaItemBuilder.build())
            exoPlayer.setPlaybackSpeed(playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.pause()
            if (mode != PlayerMode.VIDEO || !hasPlayableVideo) isBuffering = false
        }
    }

    // Poll progress for ExoPlayer VOD / seekable streams
    LaunchedEffect(exoPlayer, isPlaying, mode, useLibVlc) {
        while (isPlaying && mode == PlayerMode.VIDEO && !useLibVlc) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            isLive = exoPlayer.isCurrentMediaItemLive
            delay(500)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(showControls, isPlaying, mode, errorMessage) {
        if (showControls && isPlaying && mode == PlayerMode.VIDEO && errorMessage == null) {
            delay(4000)
            showControls = false
        }
    }

    val badgeText = when {
        mode == PlayerMode.WEB -> StreamFormat.WEB.badge
        activeStream != null -> activeStream.format.badge
        else -> "لا يوجد بث"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Docked header bar for Web mode / No-stream mode so it NEVER overlaps page text
        if (showDockedHeader) {
            Surface(color = MaterialTheme.colorScheme.surface) {
                PlayerHeaderBar(
                    title = activeStream?.title?.takeIf { session.isPlaylist } ?: session.title,
                    badgeText = badgeText,
                    showLivePill = false,
                    showVideoControls = false,
                    isFullscreen = false,
                    onBack = onBack,
                    onTracksClick = {},
                    onAspectClick = {},
                    onFullscreenClick = { isFullscreen = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Video / Web Surface Stage
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (mode == PlayerMode.VIDEO && hasPlayableVideo) showControls = !showControls
                },
        ) {
            when {
                mode == PlayerMode.WEB && !effectiveWebUrl.isNullOrBlank() -> {
                    if (webErrorText != null) {
                        StyledWebErrorOverlay(
                            url = effectiveWebUrl,
                            reason = webErrorText!!,
                            onRetry = {
                                webErrorText = null
                                webReloadToken++
                            },
                            onOpenCustomUrl = onOpenCustomStreamDialog,
                        )
                    } else {
                        EmbeddedWebPlayer(
                            url = effectiveWebUrl,
                            reloadToken = webReloadToken,
                            onPageError = { err -> webErrorText = err },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                hasPlayableVideo && activeStream != null && useLibVlc -> {
                    LibVlcPlayerView(
                        stream = activeStream,
                        aspectMode = aspectMode,
                        playbackSpeed = playbackSpeed,
                        hardwareDecoding = vlcHardwareDecoding,
                        networkCachingMs = networkCachingMs,
                        reloadToken = vlcReloadToken,
                        onControllerReady = { libVlcController = it },
                        onStateChanged = { playing, buffering ->
                            isPlaying = playing
                            isBuffering = buffering
                            if (playing) errorMessage = null
                        },
                        onProgressChanged = { pos, dur, live ->
                            positionMs = pos
                            durationMs = dur
                            isLive = live
                        },
                        onError = { err ->
                            errorMessage = err
                            showControls = true
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                hasPlayableVideo && activeStream != null -> {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                keepScreenOn = true
                            }
                        },
                        update = { view ->
                            view.player = exoPlayer
                            view.resizeMode = when (aspectMode) {
                                AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    NoStreamOverlay(
                        hasWebUrl = !effectiveWebUrl.isNullOrBlank(),
                        onOpenWeb = {
                            webErrorText = null
                            mode = PlayerMode.WEB
                        },
                        onOpenCustomUrl = onOpenCustomStreamDialog,
                    )
                }
            }

            // Buffering indicator
            if (mode == PlayerMode.VIDEO && isBuffering && errorMessage == null && hasPlayableVideo) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.player_buffering),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }

            // Video Error recovery overlay
            if (mode == PlayerMode.VIDEO && errorMessage != null && hasPlayableVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.86f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = studio.adult,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = stringResource(R.string.player_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        if (useLibVlc) {
                                            vlcReloadToken++
                                        } else {
                                            exoPlayer.prepare()
                                            exoPlayer.playWhenReady = true
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.player_retry))
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        selectedEngine = if (useLibVlc) EmbeddedEngine.EXOPLAYER else EmbeddedEngine.LIBVLC
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(if (useLibVlc) "تجربة ExoPlayer" else "تجربة LibVLC", color = Color.White)
                                }
                            }
                            if (activeStream != null) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            ExternalPlayerLauncher.launch(context, activeStream, ExternalPlayerTarget.VLC)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("فتح بـ VLC", color = Color.White)
                                    }
                                }
                            }
                            if (session.streams.size > 1) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            val next = (session.activeStreamIndex + 1) % session.streams.size
                                            onSelectStreamIndex(next)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(stringResource(R.string.player_next_server), color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating overlay controls ONLY when playing video (or fullscreen Web)
            if (!showDockedHeader) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControls || mode == PlayerMode.WEB,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PlayerHeaderBar(
                            title = activeStream?.title?.takeIf { session.isPlaylist } ?: session.title,
                            badgeText = badgeText,
                            showLivePill = mode == PlayerMode.VIDEO && isLive && hasPlayableVideo,
                            showVideoControls = mode == PlayerMode.VIDEO && hasPlayableVideo,
                            isFullscreen = isFullscreen,
                            onBack = {
                                if (isFullscreen) isFullscreen = false else onBack()
                            },
                            onTracksClick = { showTrackSheet = true },
                            onAspectClick = {
                                aspectMode = when (aspectMode) {
                                    AspectRatioMode.FIT -> AspectRatioMode.ZOOM
                                    AspectRatioMode.ZOOM -> AspectRatioMode.FILL
                                    AspectRatioMode.FILL -> AspectRatioMode.FIT
                                }
                            },
                            onFullscreenClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                                    )
                                )
                                .align(Alignment.TopCenter),
                        )

                        // Center playback controls (video mode only)
                        if (mode == PlayerMode.VIDEO && hasPlayableVideo && errorMessage == null && !isBuffering) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!isLive && durationMs > 0L) {
                                    IconButton(
                                        onClick = {
                                            val target = (positionMs - 10_000L).coerceAtLeast(0L)
                                            positionMs = target
                                            if (useLibVlc) libVlcController?.seekTo(target) else exoPlayer.seekTo(target)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay10,
                                            contentDescription = stringResource(R.string.cd_seek_backward),
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .testTag("player_play_pause_btn")
                                        .clickable {
                                            if (useLibVlc) {
                                                libVlcController?.togglePlayPause()
                                            } else {
                                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            }
                                        },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.58f),
                                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }

                                if (!isLive && durationMs > 0L) {
                                    IconButton(
                                        onClick = {
                                            val target = (positionMs + 10_000L).coerceAtMost(durationMs)
                                            positionMs = target
                                            if (useLibVlc) libVlcController?.seekTo(target) else exoPlayer.seekTo(target)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Forward10,
                                            contentDescription = stringResource(R.string.cd_seek_forward),
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                } else if (session.streams.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val next = (session.activeStreamIndex + 1) % session.streams.size
                                            onSelectStreamIndex(next)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = stringResource(R.string.player_next_server),
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom seek bar for VOD streams
                        if (mode == PlayerMode.VIDEO && hasPlayableVideo && !isLive && durationMs > 0L) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .align(Alignment.BottomCenter),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = formatDuration(positionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                    Slider(
                                        value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                        onValueChange = { frac ->
                                            val target = (frac * durationMs).toLong()
                                            positionMs = target
                                            if (useLibVlc) libVlcController?.seekTo(target) else exoPlayer.seekTo(target)
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                    Text(
                                        text = formatDuration(durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Below-player control deck & channels (hidden in fullscreen)
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Channel Title + Favorite + Mode switchers
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                session.channel?.let { ch ->
                                    ChannelLogoBadge(
                                        name = ch.name,
                                        logoUrl = logoUrls[ch.id],
                                        showLogo = showLogos,
                                        accent = MaterialTheme.colorScheme.primary,
                                        sizeDp = 44.dp,
                                        cornerDp = 12.dp,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!session.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = session.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                session.channel?.let { ch ->
                                    val isFav = ch.id in favoriteIds
                                    IconButton(onClick = { onToggleFavorite(ch.id) }) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.cd_favorite),
                                            tint = if (isFav) studio.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            // Helpful hint when no direct stream exists
                            if (!hasPlayableVideo && !effectiveWebUrl.isNullOrBlank()) {
                                Text(
                                    text = "هذه القناة ليس لها رابط بث مباشر مسجّل في قائمة iptv-org — تم فتح موقعها الرسمي (وقد يكون موقعاً تعريفياً أو متوقفاً).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.amber,
                                )
                            }

                            // Mode & utility buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (hasPlayableVideo) {
                                    FilterChip(
                                        selected = mode == PlayerMode.VIDEO,
                                        onClick = { mode = PlayerMode.VIDEO },
                                        label = { Text(stringResource(R.string.player_mode_video)) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                    )
                                }
                                if (!effectiveWebUrl.isNullOrBlank()) {
                                    FilterChip(
                                        selected = mode == PlayerMode.WEB,
                                        onClick = {
                                            webErrorText = null
                                            mode = PlayerMode.WEB
                                        },
                                        label = { Text(stringResource(R.string.player_mode_web)) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenCustomStreamDialog,
                                    label = { Text(stringResource(R.string.player_enter_url)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("player_custom_url_btn"),
                                )
                            }

                            // Embedded LibVLC / ExoPlayer + External specialized players bar
                            if (activeStream != null && !activeStream.isWebPage) {
                                Text(
                                    text = "محرك التشغيل: LibVLC المدمج (الاحترافي) • ExoPlayer • مشغلات خارجية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = selectedEngine == EmbeddedEngine.LIBVLC && mode == PlayerMode.VIDEO,
                                            onClick = {
                                                mode = PlayerMode.VIDEO
                                                errorMessage = null
                                                selectedEngine = EmbeddedEngine.LIBVLC
                                            },
                                            label = { Text("LibVLC (مدمج)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = studio.activeContainer,
                                                selectedLabelColor = studio.active,
                                            ),
                                            modifier = Modifier.testTag("engine_libvlc_btn"),
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = selectedEngine == EmbeddedEngine.EXOPLAYER && mode == PlayerMode.VIDEO,
                                            onClick = {
                                                mode = PlayerMode.VIDEO
                                                errorMessage = null
                                                selectedEngine = EmbeddedEngine.EXOPLAYER
                                            },
                                            label = { Text("ExoPlayer") },
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = selectedEngine == EmbeddedEngine.EXOPLAYER_VLC_UA && mode == PlayerMode.VIDEO,
                                            onClick = {
                                                mode = PlayerMode.VIDEO
                                                errorMessage = null
                                                selectedEngine = EmbeddedEngine.EXOPLAYER_VLC_UA
                                            },
                                            label = { Text("Exo (هوية VLC)") },
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                ExternalPlayerLauncher.launch(context, activeStream, ExternalPlayerTarget.VLC)
                                            },
                                            label = { Text("فتح بـ VLC") },
                                            modifier = Modifier.testTag("open_in_vlc_btn"),
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                ExternalPlayerLauncher.launch(context, activeStream, ExternalPlayerTarget.MX_PLAYER)
                                            },
                                            label = { Text("MX Player") },
                                            modifier = Modifier.testTag("open_in_mx_btn"),
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                ExternalPlayerLauncher.launch(context, activeStream, ExternalPlayerTarget.SYSTEM_CHOOSER)
                                            },
                                            label = { Text("مشغل آخر") },
                                            modifier = Modifier.testTag("open_in_other_player_btn"),
                                        )
                                    }
                                }
                            }

                            // Active stream format & URL info
                            if (activeStream != null && mode == PlayerMode.VIDEO && hasPlayableVideo) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${activeStream.format.badge}${activeStream.quality?.let { " • $it" } ?: ""} — ${activeStream.url}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-server selector or M3U playlist switcher
                if (session.streams.size > 1 && !session.isPlaylist) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.player_servers),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(session.streams) { index, stream ->
                                    FilterChip(
                                        selected = index == session.activeStreamIndex && mode == PlayerMode.VIDEO,
                                        onClick = {
                                            mode = PlayerMode.VIDEO
                                            onSelectStreamIndex(index)
                                        },
                                        label = {
                                            Text(
                                                "${stringResource(R.string.player_server_label, index + 1)} • ${stream.quality ?: stream.format.badge}"
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (session.isPlaylist && session.streams.isNotEmpty()) {
                    item {
                        Text(
                            text = "${stringResource(R.string.player_playlist)} (${session.streams.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    itemsIndexed(session.streams) { index, stream ->
                        val selected = index == session.activeStreamIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mode = PlayerMode.VIDEO
                                    onSelectStreamIndex(index)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stream.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    stream.group?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                StatusPill(
                                    text = stream.format.badge,
                                    color = MaterialTheme.colorScheme.primary,
                                    container = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Related channels for instant zapping
                if (relatedChannels.isNotEmpty() && !session.isPlaylist) {
                    item {
                        Text(
                            text = stringResource(R.string.player_related_channels),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(relatedChannels, key = { it.id }) { related ->
                        val hasLive = related.id in liveChannelIds
                        ChannelCard(
                            channel = related,
                            isFavorite = related.id in favoriteIds,
                            hasLiveStream = hasLive,
                            logoUrl = logoUrls[related.id],
                            showLogo = showLogos,
                            onClick = { onPlayRelatedChannel(related) },
                            onPlayClick = if (hasLive) {
                                { onPlayRelatedChannel(related) }
                            } else null,
                            onToggleFavorite = { onToggleFavorite(related.id) },
                        )
                    }
                }
            }
        }
    }

    if (showTrackSheet) {
        if (useLibVlc) {
            LibVlcTrackDialog(
                controller = libVlcController,
                currentSpeed = playbackSpeed,
                onSpeedSelected = { speed ->
                    playbackSpeed = speed
                    libVlcController?.setRate(speed)
                },
                onDismiss = { showTrackSheet = false },
            )
        } else {
            PlayerTrackSheet(
                player = exoPlayer,
                currentSpeed = playbackSpeed,
                onSpeedSelected = { speed ->
                    playbackSpeed = speed
                    exoPlayer.setPlaybackSpeed(speed)
                },
                onDismiss = { showTrackSheet = false },
            )
        }
    }
}

@Composable
private fun LibVlcTrackDialog(
    controller: LibVlcController?,
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val audioTracks = remember(controller) { controller?.getAudioTracks().orEmpty() }
    val subTracks = remember(controller) { controller?.getSubtitleTracks().orEmpty() }
    val currentAudio = remember(controller) { controller?.getCurrentAudioTrackId() ?: -1 }
    val currentSub = remember(controller) { controller?.getCurrentSubtitleTrackId() ?: -1 }
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعدادات LibVLC (الصوت والترجمة والسرعة)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("السرعة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(speeds) { speed ->
                        FilterChip(
                            selected = speed == currentSpeed,
                            onClick = { onSpeedSelected(speed) },
                            label = { Text("${speed}x") },
                        )
                    }
                }
                if (audioTracks.isNotEmpty()) {
                    Text("المسار الصوتي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(audioTracks, key = { it.id }) { track ->
                            FilterChip(
                                selected = track.id == currentAudio,
                                onClick = {
                                    controller?.setAudioTrack(track.id)
                                    onDismiss()
                                },
                                label = { Text(track.name) },
                            )
                        }
                    }
                }
                if (subTracks.isNotEmpty()) {
                    Text("الترجمة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(subTracks, key = { it.id }) { track ->
                            FilterChip(
                                selected = track.id == currentSub,
                                onClick = {
                                    controller?.setSubtitleTrack(track.id)
                                    onDismiss()
                                },
                                label = { Text(track.name) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("تم") }
        },
    )
}

@Composable
private fun PlayerHeaderBar(
    title: String,
    badgeText: String,
    showLivePill: Boolean,
    showVideoControls: Boolean,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onTracksClick: () -> Unit,
    onAspectClick: () -> Unit,
    onFullscreenClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("player_back_btn"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White,
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = badgeText,
                    color = Color.White,
                    container = Color.White.copy(alpha = 0.22f),
                )
                if (showLivePill) {
                    StatusPill(
                        text = stringResource(R.string.player_live_badge),
                        color = Color.White,
                        container = Color(0xFFDC2626),
                    )
                }
            }
        }

        if (showVideoControls) {
            IconButton(
                onClick = onTracksClick,
                modifier = Modifier.testTag("player_tracks_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_tracks),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(
                onClick = onAspectClick,
                modifier = Modifier.testTag("player_aspect_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AspectRatio,
                    contentDescription = stringResource(R.string.cd_aspect_ratio),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        IconButton(
            onClick = onFullscreenClick,
            modifier = Modifier.testTag("player_fullscreen_btn"),
        ) {
            Icon(
                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                contentDescription = stringResource(
                    if (isFullscreen) R.string.cd_exit_fullscreen else R.string.cd_fullscreen
                ),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun StyledWebErrorOverlay(
    url: String,
    reason: String,
    onRetry: () -> Unit,
    onOpenCustomUrl: () -> Unit,
) {
    val studio = LocalStudioColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E17))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = studio.adult,
            modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "تعذر فتح موقع القناة",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = reason,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = url,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.player_retry))
            }
            OutlinedButton(onClick = onOpenCustomUrl, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.player_enter_url), color = Color.White)
            }
        }
    }
}

@Composable
private fun NoStreamOverlay(
    hasWebUrl: Boolean,
    onOpenWeb: () -> Unit,
    onOpenCustomUrl: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E17))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.player_no_direct_stream),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.player_no_direct_stream_hint),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasWebUrl) {
                Button(
                    onClick = onOpenWeb,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.player_try_web))
                }
            }
            OutlinedButton(
                onClick = onOpenCustomUrl,
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.player_enter_url), color = Color.White)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedWebPlayer(
    url: String,
    reloadToken: Long,
    onPageError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        safeBrowsingEnabled = true
                    }
                    userAgentString = StreamRepository.DEFAULT_USER_AGENT
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val scheme = request?.url?.scheme?.lowercase()
                        return scheme != "https" && scheme != "http"
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            val codeDesc = error?.description?.toString().orEmpty()
                            val readable = when {
                                codeDesc.contains("ERR_NAME_NOT_RESOLVED", true) ->
                                    "نطاق الموقع غير موجود أو محجوب من مزود الإنترنت (ERR_NAME_NOT_RESOLVED)"
                                codeDesc.contains("ERR_CONNECTION_TIMED_OUT", true) ->
                                    "انتهت مهلة الاتصال بالخادم"
                                codeDesc.contains("ERR_CONNECTION_REFUSED", true) ->
                                    "الخادم رفض الاتصال أو الموقع متوقف"
                                codeDesc.contains("ERR_INTERNET_DISCONNECTED", true) ->
                                    "لا يوجد اتصال بالإنترنت"
                                else -> codeDesc.ifBlank { "تعذر تحميل الصفحة" }
                            }
                            onPageError(readable)
                        }
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? Pair<*, *>
            val desiredTag = url to reloadToken
            if (currentTag != desiredTag) {
                webView.tag = desiredTag
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
private fun humanReadablePlaybackError(error: PlaybackException): String {
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
            "تعذر الاتصال بخادم البث (قد يكون متوقفاً أو محجوباً في بلدك أو يتطلب VPN)"
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "انتهت مهلة الاتصال بخادم البث"
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            "رفض خادم البث الوصول (ربما الرابط منتهي الصلاحية أو مقيد جغرافياً)"
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
            "ملف البث تالف أو غير قياسي"
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
            "صيغة الفيديو أو الصوت غير مدعومة على هذا الجهاز"
        else -> error.errorCodeName.replace('_', ' ')
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
