package com.example.cricket_commentory.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class VideoPlaybackManager(private val context: Context) {

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context).build()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val coroutineScope = CoroutineScope(Dispatchers.Main)
    private var progressJob: Job? = null
    private var clipJob: Job? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                _isPlaying.value = isPlayingState
                if (isPlayingState) {
                    startProgressPolling()
                } else {
                    stopProgressPolling()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _duration.value = exoPlayer.duration.coerceAtLeast(0L)
                }
            }
        })
    }

    fun loadVideo(uri: Uri) {
        val mediaItem = MediaItem.fromUri(uri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = false
    }

    fun loadVideo(path: String) {
        loadVideo(Uri.parse(path))
    }

    fun play() {
        exoPlayer.play()
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
        _currentPosition.value = positionMs
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
    }

    /**
     * Scrubs and plays a slow-motion replay clip around the bat contact timestamp.
     * @param batContactTimestamp Milliseconds when bat contacts ball.
     * @param preRollMs Time before contact to start replay (default 1000ms).
     * @param postRollMs Time after contact to end replay (default 2000ms).
     * @param slowMoSpeed Playback speed for slow-mo replay (default 0.25f).
     */
    @OptIn(UnstableApi::class)
    fun playSlowMoClip(
        batContactTimestamp: Long,
        preRollMs: Long = 1000L,
        postRollMs: Long = 2000L,
        slowMoSpeed: Float = 0.25f
    ) {
        clipJob?.cancel()

        val startTime = max(0L, batContactTimestamp - preRollMs)
        val endTime = batContactTimestamp + postRollMs

        seekTo(startTime)
        setPlaybackSpeed(slowMoSpeed)
        play()

        clipJob = coroutineScope.launch {
            while (isActive) {
                val current = exoPlayer.currentPosition
                if (current >= endTime || current >= exoPlayer.duration) {
                    pause()
                    setPlaybackSpeed(1.0f) // reset speed
                    break
                }
                delay(50L)
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            while (isActive) {
                _currentPosition.value = exoPlayer.currentPosition
                delay(100L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
    }

    fun release() {
        clipJob?.cancel()
        progressJob?.cancel()
        exoPlayer.release()
    }
}
