package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.data.model.Channel
import com.example.data.model.StreamQuality
import com.example.data.model.StreamType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class PlayerErrorType {
    NONE,
    OFFLINE,
    GEO_OR_AUTH,
    TIMEOUT,
    GENERIC
}

data class PlayerUiState(
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val hasFirstFrame: Boolean = false,
    val errorType: PlayerErrorType = PlayerErrorType.NONE,
    val errorDetail: String? = null,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val activeQuality: StreamQuality = StreamQuality.AUTO
)

@OptIn(UnstableApi::class)
class LiveStreamPlayerController(
    context: Context,
    initialVolume: Float,
    initialMuted: Boolean,
    initialQuality: StreamQuality
) {
    private val appContext = context.applicationContext
    private val trackSelector = DefaultTrackSelector(appContext)

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 12_000,
            /* maxBufferMs = */ 35_000,
            /* bufferForPlaybackMs = */ 2_000,
            /* bufferForPlaybackAfterRebufferMs = */ 4_000
        )
        .build()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(
        PlayerUiState(
            volume = initialVolume.coerceIn(0f, 1f),
            isMuted = initialMuted,
            activeQuality = initialQuality
        )
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var lastLoadedChannelId: String? = null
    private var lastLoadedUrl: String? = null

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(isBuffering = true, errorType = PlayerErrorType.NONE) }
                }
                Player.STATE_READY -> {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            errorType = PlayerErrorType.NONE,
                            errorDetail = null
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(isBuffering = false, isPlaying = false) }
                }
                Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onRenderedFirstFrame() {
            _state.update { it.copy(hasFirstFrame = true, isBuffering = false) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val classified = classifyError(error)
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorType = classified,
                    errorDetail = error.errorCodeName
                )
            }
        }
    }

    init {
        exoPlayer.addListener(playerListener)
        applyVolume(initialVolume, initialMuted)
        applyQuality(initialQuality)
    }

    fun loadChannel(channel: Channel, isOnline: Boolean, autoPlay: Boolean) {
        if (!channel.hasPlayableStream) {
            stopAndClear()
            return
        }
        if (!isOnline) {
            exoPlayer.stop()
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    hasFirstFrame = false,
                    errorType = PlayerErrorType.OFFLINE,
                    errorDetail = null
                )
            }
            return
        }

        val url = channel.streamUrl.trim()
        if (lastLoadedChannelId == channel.id &&
            lastLoadedUrl == url &&
            _state.value.errorType == PlayerErrorType.NONE
        ) {
            if (autoPlay && !exoPlayer.isPlaying) {
                exoPlayer.play()
            }
            return
        }

        lastLoadedChannelId = channel.id
        lastLoadedUrl = url

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("PakistanTVLive/1.0 (Android Media3)")
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(false)

        if (channel.httpReferer.isNotBlank()) {
            httpFactory.setDefaultRequestProperties(
                mapOf("Referer" to channel.httpReferer.trim())
            )
        }

        val resolvedType = if (channel.streamType == StreamType.NONE) {
            StreamType.detectFromUrl(url)
        } else {
            channel.streamType
        }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(url))
            .setMimeType(
                when (resolvedType) {
                    StreamType.HLS -> MimeTypes.APPLICATION_M3U8
                    StreamType.DASH -> MimeTypes.APPLICATION_MPD
                    StreamType.NONE -> null
                }
            )
            .build()

        val mediaSource = when (resolvedType) {
            StreamType.HLS -> HlsMediaSource.Factory(httpFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
            StreamType.DASH -> DashMediaSource.Factory(httpFactory)
                .createMediaSource(mediaItem)
            StreamType.NONE -> ProgressiveMediaSource.Factory(httpFactory)
                .createMediaSource(mediaItem)
        }

        _state.update {
            it.copy(
                isBuffering = true,
                hasFirstFrame = false,
                errorType = PlayerErrorType.NONE,
                errorDetail = null
            )
        }

        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    fun retry(channel: Channel, isOnline: Boolean) {
        lastLoadedChannelId = null
        lastLoadedUrl = null
        loadChannel(channel, isOnline = isOnline, autoPlay = true)
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_IDLE) {
                exoPlayer.prepare()
            }
            exoPlayer.play()
        }
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun resumeIfReady() {
        if (exoPlayer.mediaItemCount > 0 && _state.value.errorType == PlayerErrorType.NONE) {
            exoPlayer.play()
        }
    }

    fun stopAndClear() {
        lastLoadedChannelId = null
        lastLoadedUrl = null
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.update {
            it.copy(
                isBuffering = false,
                isPlaying = false,
                hasFirstFrame = false,
                errorType = PlayerErrorType.NONE,
                errorDetail = null
            )
        }
    }

    fun applyVolume(volume: Float, muted: Boolean) {
        val clamped = volume.coerceIn(0f, 1f)
        exoPlayer.volume = if (muted) 0f else clamped
        _state.update { it.copy(volume = clamped, isMuted = muted) }
    }

    fun applyQuality(quality: StreamQuality) {
        val paramsBuilder = trackSelector.buildUponParameters()
        if (quality == StreamQuality.AUTO) {
            paramsBuilder.clearVideoSizeConstraints()
                .setMaxVideoBitrate(Int.MAX_VALUE)
        } else {
            paramsBuilder
                .setMaxVideoSize(quality.maxWidth, quality.maxHeight)
                .setMaxVideoBitrate(quality.maxVideoBitrate)
        }
        trackSelector.setParameters(paramsBuilder)
        _state.update { it.copy(activeQuality = quality) }
    }

    fun release() {
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
    }

    private fun classifyError(error: PlaybackException): PlayerErrorType {
        val cause = error.cause
        return when {
            cause is UnknownHostException -> PlayerErrorType.OFFLINE
            cause is SocketTimeoutException -> PlayerErrorType.TIMEOUT
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
                PlayerErrorType.OFFLINE
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                PlayerErrorType.TIMEOUT
            cause is HttpDataSource.InvalidResponseCodeException &&
                (cause.responseCode == 401 || cause.responseCode == 403 || cause.responseCode == 451) ->
                PlayerErrorType.GEO_OR_AUTH
            else -> PlayerErrorType.GENERIC
        }
    }
}
