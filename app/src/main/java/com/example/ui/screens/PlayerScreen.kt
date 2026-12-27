package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.model.AspectMode
import com.example.data.model.StreamTelemetry
import com.example.data.model.TrackOption
import com.example.ui.components.ChannelListRow
import com.example.ui.components.ChannelLogoBox
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.QualityBadge
import com.example.ui.player.ChannelSwitcherSheet
import com.example.ui.player.TrackSelectorSheet
import com.example.ui.theme.LocalBroadcastColors
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    channelId: Long,
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    onSelectChannel: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val broadcast = LocalBroadcastColors.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val channelFlow = remember(channelId) { viewModel.repository.observeChannelById(channelId) }
    val channel by channelFlow.collectAsStateWithLifecycle(initialValue = null)

    val activeGroup = channel?.groupTitle ?: ""
    val relatedFlow = remember(channel?.playlistId, activeGroup) {
        if (channel != null && activeGroup.isNotBlank()) {
            viewModel.repository.observeChannelsByGroup(channel!!.playlistId, activeGroup, limit = 80)
        } else {
            viewModel.featuredChannels
        }
    }
    val relatedChannels by relatedFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var aspectMode by remember(prefs.defaultAspectMode) { mutableStateOf(prefs.defaultAspectMode) }
    var isMuted by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryAttempt by remember { mutableIntStateOf(0) }
    var telemetry by remember { mutableStateOf(StreamTelemetry()) }
    var tracksList by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var showTrackSheet by remember { mutableStateOf(false) }
    var showChannelSheet by remember { mutableStateOf(false) }
    var hudLabel by remember { mutableStateOf<String?>(null) }
    var hudValue by remember { mutableFloatStateOf(0f) }
    var hudIconIsVolume by remember { mutableStateOf(true) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    // Keep screen on during playback
    DisposableEffect(view) {
        val originalKeepOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = originalKeepOn
        }
    }

    // Immersive landscape fullscreen management
    DisposableEffect(isFullscreen, activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = true) {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Build ExoPlayer tuned for IPTV live streaming with OkHttp & custom buffer profile
    val exoPlayer = remember(prefs.bufferProfile) {
        val bp = prefs.bufferProfile
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bp.minBufferMs,
                bp.maxBufferMs,
                bp.bufferForPlaybackMs,
                bp.bufferForPlaybackAfterRebufferMs,
            )
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
            .apply {
                playWhenReady = true
            }
    }

    // Release player on dispose
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    retryAttempt = 0
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    telemetry = telemetry.copy(
                        resolution = "${videoSize.width}×${videoSize.height}",
                    )
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                tracksList = extractTrackOptions(tracks)
                val vFmt = tracks.groups
                    .firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
                    ?.let { group ->
                        (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { group.getTrackFormat(it) }
                    }
                val aFmt = tracks.groups
                    .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
                    ?.let { group ->
                        (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { group.getTrackFormat(it) }
                    }
                val res = if (vFmt != null && vFmt.width > 0 && vFmt.height > 0) {
                    "${vFmt.width}×${vFmt.height}"
                } else {
                    telemetry.resolution
                }
                val fps = if (vFmt != null && vFmt.frameRate > 0f) {
                    "${vFmt.frameRate.roundToInt()} fps"
                } else {
                    ""
                }
                val codec = vFmt?.sampleMimeType?.substringAfter('/')?.uppercase(Locale.US) ?: ""
                val bitrate = if (vFmt != null && vFmt.bitrate > 0) {
                    val mbps = vFmt.bitrate / 1_000_000f
                    if (mbps >= 1f) String.format(Locale.US, "%.1f Mbps", mbps)
                    else "${vFmt.bitrate / 1000} kbps"
                } else {
                    ""
                }
                val audio = buildString {
                    aFmt?.language?.uppercase(Locale.US)?.takeIf { it.isNotBlank() && it != "UND" }?.let {
                        append(it)
                    }
                    aFmt?.channelCount?.takeIf { it > 0 }?.let {
                        if (isNotEmpty()) append(" • ")
                        append(if (it == 2) "Stereo" else "${it}ch")
                    }
                }
                telemetry = telemetry.copy(
                    resolution = res,
                    frameRate = fps,
                    videoCodec = codec,
                    bitrate = bitrate,
                    audioInfo = audio,
                    isLive = exoPlayer.isCurrentMediaItemLive,
                )
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.play()
                    return
                }
                if (prefs.autoReconnect && retryAttempt < 2) {
                    retryAttempt += 1
                    errorMessage = "Signal interrupted — reconnecting ($retryAttempt/2)…"
                } else {
                    errorMessage = when (error.errorCode) {
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                        -> "Unable to reach stream server. This channel may be offline or geo-restricted."
                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                            "Stream unavailable (HTTP error). Try switching channels."
                        else -> error.localizedMessage ?: "Stream playback failed."
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Auto-reconnect trigger
    LaunchedEffect(retryAttempt, errorMessage) {
        if (retryAttempt in 1..2 && errorMessage?.startsWith("Signal interrupted") == true) {
            delay(1_800)
            exoPlayer.seekToDefaultPosition()
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    // Pause cleanly when Activity stops (unless entering PiP)
    DisposableEffect(lifecycleOwner, exoPlayer, isInPipMode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isInPipMode) {
                exoPlayer.pause()
            } else if (event == Lifecycle.Event.ON_RESUME && isPlaying) {
                exoPlayer.play()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Prepare media item whenever channel changes
    LaunchedEffect(channel?.id, channel?.streamUrl, exoPlayer) {
        val ch = channel ?: return@LaunchedEffect
        viewModel.onChannelOpened(ch.id)
        errorMessage = null
        isBuffering = true
        retryAttempt = 0
        telemetry = StreamTelemetry()

        val httpFactory = OkHttpDataSource.Factory(viewModel.repository.httpClient).apply {
            val headers = mutableMapOf<String, String>()
            if (ch.referrer.isNotBlank()) headers["Referer"] = ch.referrer
            if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
            setUserAgent(
                ch.userAgent.ifBlank { "DevZoftTV/1.0 (Linux; Android IPTV Player)" },
            )
        }
        val mediaSource = DefaultMediaSourceFactory(httpFactory)
            .createMediaSource(MediaItem.fromUri(ch.streamUrl))
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.volume = if (isMuted) 0f else 1f
        exoPlayer.prepare()
        exoPlayer.play()
    }

    // Auto-hide controls
    LaunchedEffect(showControls, interactionTick, isPlaying, errorMessage) {
        if (showControls && isPlaying && errorMessage == null) {
            delay(4_500)
            showControls = false
        }
    }

    // Auto-hide volume/brightness HUD
    LaunchedEffect(hudLabel, interactionTick) {
        if (hudLabel != null) {
            delay(1_000)
            hudLabel = null
        }
    }

    fun zapChannel(offset: Int) {
        if (relatedChannels.isEmpty() || channel == null) return
        val idx = relatedChannels.indexOfFirst { it.id == channel!!.id }
        val nextIdx = if (idx < 0) 0 else (idx + offset + relatedChannels.size) % relatedChannels.size
        onSelectChannel(relatedChannels[nextIdx].id)
    }

    fun cycleAspectMode() {
        aspectMode = when (aspectMode) {
            AspectMode.FIT -> AspectMode.FILL
            AspectMode.FILL -> AspectMode.ZOOM
            AspectMode.ZOOM -> AspectMode.FIT
        }
        interactionTick++
    }

    fun enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { activity.enterPictureInPictureMode(params) }
        }
    }

    val playerSurfaceModifier = if (isFullscreen || isInPipMode) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen || isInPipMode) Color.Black else MaterialTheme.colorScheme.background),
    ) {
        // Video Stage
        Box(
            modifier = playerSurfaceModifier
                .then(if (!isFullscreen && !isInPipMode) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (!isInPipMode) {
                                showControls = !showControls
                                interactionTick++
                            }
                        },
                        onDoubleTap = {
                            if (!isInPipMode) cycleAspectMode()
                        },
                    )
                }
                .pointerInput(isFullscreen, activity) {
                    detectVerticalDragGestures { change, dragAmount ->
                        if (isInPipMode) return@detectVerticalDragGestures
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val isLeft = change.position.x < width / 2f
                        val delta = -dragAmount / size.height.toFloat().coerceAtLeast(1f)
                        if (isLeft && activity != null) {
                            val lp = activity.window.attributes
                            val current = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                            val updated = (current + delta * 1.4f).coerceIn(0.05f, 1f)
                            lp.screenBrightness = updated
                            activity.window.attributes = lp
                            hudIconIsVolume = false
                            hudValue = updated
                            hudLabel = "${(updated * 100).roundToInt()}%"
                        } else {
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val fraction = (curVol.toFloat() / maxVol + delta * 1.4f).coerceIn(0f, 1f)
                            val newVol = (fraction * maxVol).roundToInt()
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                            hudIconIsVolume = true
                            hudValue = fraction
                            hudLabel = "${(fraction * 100).roundToInt()}%"
                        }
                        interactionTick++
                    }
                },
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { pv ->
                    pv.player = exoPlayer
                    pv.resizeMode = when (aspectMode) {
                        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Buffering indicator
            if (isBuffering && errorMessage == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            // Gesture HUD (Brightness / Volume)
            androidx.compose.animation.AnimatedVisibility(
                visible = hudLabel != null && !isInPipMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (hudIconIsVolume) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.BrightnessHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        LinearProgressIndicator(
                            progress = { hudValue },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.White.copy(alpha = 0.2f),
                        )
                        Text(
                            text = hudLabel ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }
            }

            // Error overlay
            if (errorMessage != null && !isInPipMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = broadcast.live,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    retryAttempt = 0
                                    isBuffering = true
                                    exoPlayer.seekToDefaultPosition()
                                    exoPlayer.prepare()
                                    exoPlayer.play()
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("player_retry_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.player_retry))
                            }
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { zapChannel(1) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("Next Channel", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Pro Overlay Controls
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls && !isInPipMode && errorMessage == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.80f),
                                ),
                            ),
                        )
                        .then(if (isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier),
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (isFullscreen) isFullscreen = false else onBack()
                            },
                            modifier = Modifier.testTag("player_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = channel?.name ?: "Loading…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                LivePulseBadge()
                            }
                            if (telemetry.resolution.isNotBlank()) {
                                Text(
                                    text = listOf(telemetry.resolution, telemetry.videoCodec, telemetry.frameRate)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            IconButton(
                                onClick = { enterPip() },
                                modifier = Modifier.testTag("player_pip_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.cd_pip),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { showTrackSheet = true },
                            modifier = Modifier.testTag("player_tracks_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.cd_tracks),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Center transport controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                zapChannel(-1)
                                interactionTick++
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .testTag("player_prev_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_prev_channel),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    isPlaying = false
                                } else {
                                    exoPlayer.play()
                                    isPlaying = true
                                }
                                interactionTick++
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("player_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                zapChannel(1)
                                interactionTick++
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .testTag("player_next_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_channel),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    // Bottom bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                    interactionTick++
                                },
                                modifier = Modifier.testTag("player_mute_button"),
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_mute),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable {
                                        exoPlayer.seekToDefaultPosition()
                                        exoPlayer.play()
                                        interactionTick++
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(broadcast.live),
                                    )
                                    Text(
                                        text = stringResource(R.string.go_live),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { cycleAspectMode() },
                                modifier = Modifier.testTag("player_aspect_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AspectRatio,
                                    contentDescription = stringResource(R.string.cd_aspect_ratio),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            IconButton(
                                onClick = { showChannelSheet = true },
                                modifier = Modifier.testTag("player_channels_sheet_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.List,
                                    contentDescription = stringResource(R.string.cd_channel_list),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    isFullscreen = !isFullscreen
                                    interactionTick++
                                },
                                modifier = Modifier.testTag("player_fullscreen_button"),
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Portrait Channel Info + Related Quick Zapper
        if (!isFullscreen && !isInPipMode) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                channel?.let { ch ->
                    item(key = "channel_header") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ChannelLogoBox(
                                        name = ch.name,
                                        logoUrl = ch.logoUrl,
                                        size = 56.dp,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = ch.groupTitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            if (ch.countryCode.isNotBlank()) {
                                                Text(
                                                    text = "• ${ch.countryCode}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (ch.qualityTag.isNotBlank()) {
                                                QualityBadge(ch.qualityTag)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(ch) },
                                        modifier = Modifier.testTag("player_favorite_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (ch.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                            contentDescription = stringResource(R.string.cd_favorite),
                                            tint = if (ch.isFavorite) broadcast.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }

                                // Live Telemetry Chips
                                val chips = buildList {
                                    add("Aspect: ${aspectMode.label}")
                                    add("Buffer: ${prefs.bufferProfile.label}")
                                    if (telemetry.resolution.isNotBlank()) add(telemetry.resolution)
                                    if (telemetry.videoCodec.isNotBlank()) add(telemetry.videoCodec)
                                    if (telemetry.frameRate.isNotBlank()) add(telemetry.frameRate)
                                    if (telemetry.bitrate.isNotBlank()) add(telemetry.bitrate)
                                    if (telemetry.audioInfo.isNotBlank()) add(telemetry.audioInfo)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    chips.forEach { label ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }

                                // Quick actions row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { showTrackSheet = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Tracks", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { cycleAspectMode() },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(aspectMode.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { isFullscreen = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Full", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "related_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "More in ${ch.groupTitle}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${relatedChannels.size} channels",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(relatedChannels.take(40), key = { it.id }) { item ->
                    ChannelListRow(
                        channel = item,
                        isPlaying = item.id == channelId,
                        onClick = { onSelectChannel(item.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                    )
                }
            }
        }
    }

    if (showTrackSheet) {
        TrackSelectorSheet(
            tracks = tracksList,
            onSelectTrack = { option ->
                val groups = exoPlayer.currentTracks.groups
                val group = groups.getOrNull(option.groupIndex)
                if (group != null) {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                        .setTrackTypeDisabled(option.trackType, false)
                        .build()
                }
                showTrackSheet = false
            },
            onResetAuto = { trackType ->
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(trackType)
                    .setTrackTypeDisabled(trackType, false)
                    .build()
                showTrackSheet = false
            },
            onDismiss = { showTrackSheet = false },
        )
    }

    if (showChannelSheet) {
        ChannelSwitcherSheet(
            title = channel?.groupTitle?.ifBlank { "Channels" } ?: "Channels",
            channels = relatedChannels,
            currentChannelId = channelId,
            onSelectChannel = { onSelectChannel(it.id) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onDismiss = { showChannelSheet = false },
        )
    }
}

@OptIn(UnstableApi::class)
private fun extractTrackOptions(tracks: Tracks): List<TrackOption> {
    val result = mutableListOf<TrackOption>()
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type !in listOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_TEXT)) {
            return@forEachIndexed
        }
        for (trackIndex in 0 until group.length) {
            if (!group.isTrackSupported(trackIndex)) continue
            val fmt = group.getTrackFormat(trackIndex)
            val label = when (group.type) {
                C.TRACK_TYPE_VIDEO -> when {
                    fmt.height > 0 -> "${fmt.height}p"
                    fmt.bitrate > 0 -> "${fmt.bitrate / 1000} kbps"
                    else -> "Video ${trackIndex + 1}"
                }
                C.TRACK_TYPE_AUDIO -> fmt.label?.takeIf { it.isNotBlank() }
                    ?: fmt.language?.uppercase(Locale.US)?.takeIf { it.isNotBlank() && it != "UND" }
                    ?: "Audio Track ${trackIndex + 1}"
                else -> fmt.label?.takeIf { it.isNotBlank() }
                    ?: fmt.language?.uppercase(Locale.US)?.takeIf { it.isNotBlank() && it != "UND" }
                    ?: "Subtitle ${trackIndex + 1}"
            }
            val detail = when (group.type) {
                C.TRACK_TYPE_VIDEO -> buildString {
                    if (fmt.width > 0 && fmt.height > 0) append("${fmt.width}×${fmt.height}")
                    if (fmt.bitrate > 0) {
                        if (isNotEmpty()) append(" • ")
                        append("${fmt.bitrate / 1000} kbps")
                    }
                    if (fmt.frameRate > 0f) {
                        if (isNotEmpty()) append(" • ")
                        append("${fmt.frameRate.roundToInt()} fps")
                    }
                }
                C.TRACK_TYPE_AUDIO -> buildString {
                    if (fmt.channelCount > 0) append(if (fmt.channelCount == 2) "Stereo" else "${fmt.channelCount} ch")
                    fmt.sampleMimeType?.substringAfter('/')?.uppercase(Locale.US)?.let {
                        if (isNotEmpty()) append(" • ")
                        append(it)
                    }
                }
                else -> fmt.sampleMimeType?.substringAfter('/')?.uppercase(Locale.US) ?: ""
            }
            result.add(
                TrackOption(
                    id = "${group.type}_${groupIndex}_$trackIndex",
                    groupIndex = groupIndex,
                    trackIndex = trackIndex,
                    trackType = group.type,
                    label = label,
                    detail = detail,
                    isSelected = group.isTrackSelected(trackIndex),
                ),
            )
        }
    }
    return result
}
