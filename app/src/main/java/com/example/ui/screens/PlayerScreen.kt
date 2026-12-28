package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.StreamQuality
import com.example.data.model.UserPlaybackPreferences
import com.example.player.LiveStreamPlayerController
import com.example.player.PlayerErrorType
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.CompactChannelTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StreamStatusBadge
import com.example.ui.components.YouTubeLiveEmbedView
import com.example.ui.components.openExternalWebsite
import com.example.ui.components.openYouTubeLink
import com.example.ui.components.shareChannel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthAmber
import com.example.ui.theme.LiveRed
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.SignalCyan
import kotlinx.coroutines.delay

private enum class PlaybackSourceMode {
    HLS_EXOPLAYER,
    YOUTUBE_LIVE
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: Channel?,
    relatedChannels: List<Channel>,
    preferences: UserPlaybackPreferences,
    isOnline: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onConfigureChannel: (Channel) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMutedChange: (Boolean) -> Unit,
    onQualityChange: (StreamQuality) -> Unit,
    onRetryConnectivity: () -> Boolean,
    onVoiceCommand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var sourceMode by remember(channel?.id) {
        mutableStateOf(
            when {
                channel?.hasPlayableStream == true -> PlaybackSourceMode.HLS_EXOPLAYER
                channel?.hasYouTubeLive == true -> PlaybackSourceMode.YOUTUBE_LIVE
                else -> PlaybackSourceMode.HLS_EXOPLAYER
            }
        )
    }

    val controller = remember {
        LiveStreamPlayerController(
            context = context,
            initialVolume = preferences.defaultVolume,
            initialMuted = preferences.isMuted,
            initialQuality = preferences.streamQuality
        )
    }
    val playerState by controller.state.collectAsStateWithLifecycle()

    DisposableEffect(isFullscreen) {
        activity?.let { act ->
            val windowController = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                windowController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                windowController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                windowController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> controller.pause()
                Lifecycle.Event.ON_START -> {
                    if (preferences.autoPlayOnOpen && sourceMode == PlaybackSourceMode.HLS_EXOPLAYER) {
                        controller.resumeIfReady()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            controller.release()
        }
    }

    LaunchedEffect(channel?.id, channel?.streamUrl, channel?.authStatus, isOnline, sourceMode) {
        if (channel == null) return@LaunchedEffect
        if (sourceMode == PlaybackSourceMode.HLS_EXOPLAYER && channel.hasPlayableStream) {
            controller.loadChannel(
                channel = channel,
                isOnline = isOnline,
                autoPlay = preferences.autoPlayOnOpen
            )
        } else {
            controller.stopAndClear()
        }
    }

    LaunchedEffect(preferences.streamQuality) {
        controller.applyQuality(preferences.streamQuality)
    }

    LaunchedEffect(controlsVisible, playerState.isPlaying, showQualityMenu) {
        if (controlsVisible && playerState.isPlaying && !showQualityMenu) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    if (channel == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(NavyVoid),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.noSearchResults, color = Color.White)
                Button(onClick = onBack) { Text(strings.back) }
            }
        }
        return
    }

    val videoViewport: @Composable (Modifier) -> Unit = { boxModifier ->
        Box(
            modifier = boxModifier
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (sourceMode == PlaybackSourceMode.HLS_EXOPLAYER) {
                        controlsVisible = !controlsVisible
                    }
                }
                .testTag("player_surface")
        ) {
            when {
                // ── Mode 1: Direct Media3 ExoPlayer HLS/DASH stream ──
                sourceMode == PlaybackSourceMode.HLS_EXOPLAYER && channel.hasPlayableStream -> {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = controller.exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                keepScreenOn = true
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { view -> view.player = controller.exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!playerState.hasFirstFrame && playerState.errorType == PlayerErrorType.NONE) {
                        StandbyArtworkBackdrop()
                    }

                    if (playerState.isBuffering && playerState.errorType == PlayerErrorType.NONE) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = SignalCyan, strokeWidth = 3.dp)
                            Text(
                                text = strings.buffering,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }

                    if (playerState.errorType != PlayerErrorType.NONE) {
                        val message = when (playerState.errorType) {
                            PlayerErrorType.OFFLINE -> strings.errorOffline
                            PlayerErrorType.GEO_OR_AUTH -> strings.errorGeoOrAuth
                            PlayerErrorType.TIMEOUT -> strings.errorTimeout
                            else -> strings.errorGeneric
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NavyVoid.copy(alpha = 0.90f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = AuthAmber,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = strings.streamUnavailableTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD9F2),
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val nowOnline = onRetryConnectivity()
                                            controller.retry(channel, isOnline = nowOnline)
                                        },
                                        modifier = Modifier.testTag("player_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.retry)
                                    }
                                    if (channel.hasYouTubeLive) {
                                        Button(
                                            onClick = {
                                                if (channel.hasYouTubeEmbed) {
                                                    sourceMode = PlaybackSourceMode.YOUTUBE_LIVE
                                                } else {
                                                    openYouTubeLink(context, channel.resolvedYouTubeOpenUrl)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = LiveRed)
                                        ) {
                                            Text(strings.youtubeModeLabel, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = controlsVisible || !playerState.isPlaying || playerState.errorType != PlayerErrorType.NONE,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isFullscreen) isFullscreen = false else onBack()
                                    },
                                    modifier = Modifier.testTag("player_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.back,
                                        tint = Color.White
                                    )
                                }
                                ChannelLogoBadge(channel = channel, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.displayName(strings.language),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StreamStatusBadge(channel = channel)
                                }
                                IconButton(
                                    onClick = onVoiceCommand,
                                    modifier = Modifier.testTag("player_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = strings.voiceCommandLabel,
                                        tint = SignalCyan
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showQualityMenu = true },
                                        modifier = Modifier.testTag("player_quality_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Speed,
                                            contentDescription = strings.qualityLabel,
                                            tint = SignalCyan
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showQualityMenu,
                                        onDismissRequest = { showQualityMenu = false }
                                    ) {
                                        StreamQuality.entries.forEach { quality ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = strings.qualityName(quality),
                                                        color = if (playerState.activeQuality == quality) {
                                                            SignalCyan
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    showQualityMenu = false
                                                    onQualityChange(quality)
                                                    controller.applyQuality(quality)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (playerState.errorType == PlayerErrorType.NONE && !playerState.isBuffering) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(1.5.dp, SignalCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            controller.togglePlayPause()
                                            controlsVisible = true
                                        }
                                        .testTag("player_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (playerState.isPlaying) {
                                                Icons.Rounded.Pause
                                            } else {
                                                Icons.Rounded.PlayArrow
                                            },
                                            contentDescription = if (playerState.isPlaying) strings.pause else strings.play,
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val nextMuted = !playerState.isMuted
                                        controller.applyVolume(playerState.volume, nextMuted)
                                        onMutedChange(nextMuted)
                                    },
                                    modifier = Modifier.testTag("player_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (playerState.isMuted || playerState.volume == 0f) {
                                            Icons.AutoMirrored.Rounded.VolumeMute
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = if (playerState.isMuted) strings.unmute else strings.mute,
                                        tint = Color.White
                                    )
                                }
                                Slider(
                                    value = if (playerState.isMuted) 0f else playerState.volume,
                                    onValueChange = { value ->
                                        controller.applyVolume(value, value == 0f)
                                        onVolumeChange(value)
                                        if (playerState.isMuted && value > 0f) onMutedChange(false)
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = SignalCyan,
                                        activeTrackColor = SignalCyan,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .testTag("player_volume_slider")
                                )
                                IconButton(
                                    onClick = {
                                        val nowOnline = onRetryConnectivity()
                                        controller.retry(channel, isOnline = nowOnline)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = strings.retry,
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { isFullscreen = !isFullscreen },
                                    modifier = Modifier.testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) {
                                            Icons.Rounded.FullscreenExit
                                        } else {
                                            Icons.Rounded.Fullscreen
                                        },
                                        contentDescription = if (isFullscreen) strings.exitFullscreen else strings.fullscreen,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Mode 2: Official In-App YouTube Live Embed Player ──
                sourceMode == PlaybackSourceMode.YOUTUBE_LIVE && channel.hasYouTubeEmbed && isOnline -> {
                    YouTubeLiveEmbedView(
                        channelId = channel.youtubeChannelId,
                        fallbackOpenUrl = channel.resolvedYouTubeOpenUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (isFullscreen) isFullscreen = false else onBack() },
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = Color.White
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onVoiceCommand,
                                modifier = Modifier.testTag("player_youtube_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = strings.voiceCommandLabel,
                                    tint = SignalCyan
                                )
                            }
                            IconButton(
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) {
                                        Icons.Rounded.FullscreenExit
                                    } else {
                                        Icons.Rounded.Fullscreen
                                    },
                                    contentDescription = if (isFullscreen) strings.exitFullscreen else strings.fullscreen,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // ── Mode 3: Official YouTube Live Direct Handle Card ──
                channel.hasYouTubeLive -> {
                    StandbyArtworkBackdrop()
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onVoiceCommand,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("player_standby_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = strings.voiceCommandLabel,
                            tint = SignalCyan
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChannelLogoBadge(channel = channel, size = 56.dp)
                        Text(
                            text = channel.displayName(strings.language),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = {
                                if (!isOnline) {
                                    onRetryConnectivity()
                                } else {
                                    openYouTubeLink(context, channel.resolvedYouTubeOpenUrl)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                            modifier = Modifier.testTag("watch_youtube_hero_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isOnline) strings.watchOnYouTube else strings.errorOffline,
                                color = Color.White
                            )
                        }
                    }
                }

                // ── Mode 4: Neither HLS nor YouTube configured ──
                else -> {
                    StandbyArtworkBackdrop()
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onVoiceCommand,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("player_standby_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = strings.voiceCommandLabel,
                            tint = SignalCyan
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChannelLogoBadge(channel = channel, size = 58.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = AuthAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.streamAuthRequiredTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = AuthAmber,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = channel.displayName(strings.language),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (isFullscreen) {
        videoViewport(Modifier.fillMaxSize())
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            videoViewport(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Playback source switcher when BOTH HLS & YouTube Live exist
                if (channel.hasPlayableStream && channel.hasYouTubeLive) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = sourceMode == PlaybackSourceMode.HLS_EXOPLAYER,
                                onClick = { sourceMode = PlaybackSourceMode.HLS_EXOPLAYER },
                                label = { Text(strings.hlsModeLabel) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = sourceMode == PlaybackSourceMode.YOUTUBE_LIVE,
                                onClick = {
                                    if (channel.hasYouTubeEmbed) {
                                        sourceMode = PlaybackSourceMode.YOUTUBE_LIVE
                                    } else {
                                        openYouTubeLink(context, channel.resolvedYouTubeOpenUrl)
                                    }
                                },
                                label = { Text(strings.youtubeModeLabel) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LiveRed,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Channel info + quick actions
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ChannelLogoBadge(channel = channel, size = 52.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.displayName(strings.language),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StreamStatusBadge(channel = channel)
                                        Text(
                                            text = strings.categoryLabel(channel.category),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(channel) },
                                    modifier = Modifier.testTag("player_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (channel.isFavorite) {
                                            Icons.Filled.Favorite
                                        } else {
                                            Icons.Outlined.FavoriteBorder
                                        },
                                        contentDescription = if (channel.isFavorite) {
                                            strings.favoriteRemove
                                        } else {
                                            strings.favoriteAdd
                                        },
                                        tint = if (channel.isFavorite) LiveRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { shareChannel(context, channel, strings) },
                                    modifier = Modifier.testTag("player_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = strings.share,
                                        tint = SignalCyan
                                    )
                                }
                            }

                            Text(
                                text = channel.displayDescription(strings.language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = if (sourceMode == PlaybackSourceMode.YOUTUBE_LIVE && channel.hasYouTubeEmbed) {
                                        "${channel.displayAuthNote(strings.language)}\n${strings.youtubeEmbedHint}"
                                    } else {
                                        channel.displayAuthNote(strings.language)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (channel.isWatchableNow) SignalCyan else Color(0xFFFDE68A),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            // Primary YouTube Live open button
                            if (channel.hasYouTubeLive) {
                                Button(
                                    onClick = { openYouTubeLink(context, channel.resolvedYouTubeOpenUrl) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_youtube_live_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.watchOnYouTube,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Configure Stream URL + Open Official Website buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onConfigureChannel(channel) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("configure_stream_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.configureStreamUrl,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (channel.officialWebsiteUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            openExternalWebsite(
                                                context,
                                                channel.officialWebsiteUrl,
                                                strings
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("open_website_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInBrowser,
                                            contentDescription = null,
                                            tint = SignalCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.openOfficialWebsite,
                                            color = SignalCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick quality selector pills when playing HLS
                if (sourceMode == PlaybackSourceMode.HLS_EXOPLAYER && channel.hasPlayableStream) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.qualityLabel)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StreamQuality.entries) { quality ->
                                    val active = playerState.activeQuality == quality
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) SignalCyan else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onQualityChange(quality)
                                                controller.applyQuality(quality)
                                            }
                                    ) {
                                        Text(
                                            text = strings.qualityName(quality),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (relatedChannels.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = strings.moreChannels)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(
                                    items = relatedChannels,
                                    key = { "rel_${it.id}" }
                                ) { item ->
                                    CompactChannelTile(
                                        channel = item,
                                        subtitle = strings.categoryLabel(item.category),
                                        onClick = { onSelectChannel(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandbyArtworkBackdrop() {
    val previewStandby = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_player_standby_1798490410768)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_player_standby_1798490410768,
            contentDescription = null,
            placeholder = previewStandby,
            error = previewStandby,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .background(NavyVoid.copy(alpha = 0.50f))
        )
    }
}
