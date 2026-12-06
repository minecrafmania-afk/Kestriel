package com.kestriel.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerUiState(
    val title: String = "",
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val rate: Float = 1f,
)

/**
 * App-owned ExoPlayer for in-UI theater. PlaybackService handles media session / background.
 */
class PlayerController(context: Context) {
    private val appContext = context.applicationContext
    val player: ExoPlayer = ExoPlayer.Builder(appContext).build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(playing = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.value = _state.value.copy(
                durationMs = player.duration.coerceAtLeast(0),
                positionMs = player.currentPosition.coerceAtLeast(0),
            )
        }
    }

    init {
        player.addListener(listener)
    }

    fun playUri(uri: String, title: String, startMs: Long = 0) {
        player.setMediaItem(MediaItem.fromUri(uri), startMs)
        player.prepare()
        player.playWhenReady = true
        _state.value = PlayerUiState(title = title, playing = true, positionMs = startMs)
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seek(ms: Long) {
        player.seekTo(ms)
        _state.value = _state.value.copy(positionMs = ms)
    }

    fun setRate(rate: Float) {
        player.setPlaybackSpeed(rate)
        _state.value = _state.value.copy(rate = rate)
    }

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
