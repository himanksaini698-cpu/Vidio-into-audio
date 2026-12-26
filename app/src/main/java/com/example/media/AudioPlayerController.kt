package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
  val activeUri: Uri? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val error: Boolean = false,
)

class AudioPlayerController(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  fun togglePlayPause(uri: Uri) {
    val current = _state.value
    if (current.activeUri == uri && mediaPlayer != null) {
      if (current.isPlaying) pause() else resume()
      return
    }
    playNew(uri)
  }

  fun playNew(uri: Uri) {
    releasePlayer()
    _state.value = PlaybackState(activeUri = uri, isPlaying = false, positionMs = 0L, durationMs = 0L)
    runCatching {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .build(),
        )
        setDataSource(context, uri)
        setOnPreparedListener { mp ->
          _state.value = PlaybackState(
            activeUri = uri,
            isPlaying = true,
            positionMs = 0L,
            durationMs = mp.duration.toLong().coerceAtLeast(0L),
          )
          mp.start()
          startProgressTicker()
        }
        setOnCompletionListener { mp ->
          stopProgressTicker()
          _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = mp.duration.toLong().coerceAtLeast(0L),
          )
          mp.seekTo(0)
        }
        setOnErrorListener { _, _, _ ->
          stopProgressTicker()
          _state.value = PlaybackState(activeUri = uri, error = true)
          true
        }
        prepareAsync()
      }
      mediaPlayer = player
    }.onFailure {
      _state.value = PlaybackState(activeUri = uri, error = true)
    }
  }

  fun pause() {
    val player = mediaPlayer ?: return
    if (player.isPlaying) {
      player.pause()
      stopProgressTicker()
      _state.value = _state.value.copy(isPlaying = false)
    }
  }

  fun resume() {
    val player = mediaPlayer ?: return
    if (!player.isPlaying) {
      player.start()
      _state.value = _state.value.copy(isPlaying = true)
      startProgressTicker()
    }
  }

  fun seekTo(uri: Uri, positionMs: Long) {
    val player = mediaPlayer ?: return
    if (_state.value.activeUri != uri) return
    val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L)).toInt()
    player.seekTo(clamped)
    _state.value = _state.value.copy(positionMs = clamped.toLong())
  }

  fun stopIfPlaying(uri: Uri) {
    if (_state.value.activeUri == uri) {
      releasePlayer()
      _state.value = PlaybackState()
    }
  }

  private fun startProgressTicker() {
    stopProgressTicker()
    progressJob = scope.launch {
      while (isActive) {
        val player = mediaPlayer
        if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
          _state.value = _state.value.copy(
            positionMs = player.currentPosition.toLong().coerceAtLeast(0L),
          )
        }
        delay(80L)
      }
    }
  }

  private fun stopProgressTicker() {
    progressJob?.cancel()
    progressJob = null
  }

  fun releasePlayer() {
    stopProgressTicker()
    mediaPlayer?.let { mp ->
      runCatching {
        if (mp.isPlaying) mp.stop()
      }
      runCatching { mp.release() }
    }
    mediaPlayer = null
  }
}
