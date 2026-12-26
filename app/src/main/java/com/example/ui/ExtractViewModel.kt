package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ConversionRecord
import com.example.data.ConversionRepository
import com.example.data.ExtractDatabase
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.domain.AudioFormat
import com.example.domain.AudioQuality
import com.example.domain.ConversionProgress
import com.example.domain.ConversionRequest
import com.example.domain.ConversionResult
import com.example.domain.ConversionStage
import com.example.domain.FormatUtils
import com.example.domain.NoAudioTrackException
import com.example.domain.VideoMetadata
import com.example.media.AudioPlayerController
import com.example.media.PlaybackState
import com.example.media.VideoAudioExtractor
import com.example.media.VideoMetadataReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ConverterPhase {
  data object Idle : ConverterPhase
  data object LoadingVideo : ConverterPhase
  data class Ready(
    val video: VideoMetadata,
    val outputName: String,
    val format: AudioFormat,
    val quality: AudioQuality,
    val trimStartMs: Long,
    val trimEndMs: Long,
  ) : ConverterPhase

  data class Converting(
    val videoName: String,
    val format: AudioFormat,
    val progress: ConversionProgress,
  ) : ConverterPhase

  data class Complete(
    val result: ConversionResult,
  ) : ConverterPhase
}

enum class AppTab {
  CONVERT,
  LIBRARY,
}

data class ExtractUiState(
  val currentTab: AppTab = AppTab.CONVERT,
  val phase: ConverterPhase = ConverterPhase.Idle,
  val darkTheme: Boolean = true,
  val searchQuery: String = "",
  val expandedRecordId: Long? = null,
  val pendingDeleteRecord: ConversionRecord? = null,
  val errorMessageRes: Int? = null,
)

class ExtractViewModel(application: Application) : AndroidViewModel(application) {

  private val metadataReader = VideoMetadataReader(application)
  private val extractor = VideoAudioExtractor(application)
  private val prefsRepo = PreferencesRepository(application)
  private val historyRepo = ConversionRepository(ExtractDatabase.getInstance(application).conversionDao())
  private val playerController = AudioPlayerController(application, viewModelScope)

  private val _uiState = MutableStateFlow(ExtractUiState())
  val uiState: StateFlow<ExtractUiState> = _uiState.asStateFlow()

  val playbackState: StateFlow<PlaybackState> = playerController.state

  val historyRecords: StateFlow<List<ConversionRecord>> = historyRepo.history
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = emptyList(),
    )

  private var conversionJob: Job? = null
  private var lastLoadedPrefs = UserPreferences()

  init {
    viewModelScope.launch {
      prefsRepo.preferences.collect { prefs ->
        lastLoadedPrefs = prefs
        _uiState.update { it.copy(darkTheme = prefs.darkTheme) }
      }
    }
  }

  fun selectTab(tab: AppTab) {
    if (_uiState.value.currentTab == tab) return
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun toggleTheme() {
    val next = !_uiState.value.darkTheme
    _uiState.update { it.copy(darkTheme = next) }
    viewModelScope.launch { prefsRepo.setDarkTheme(next) }
  }

  fun dismissError() {
    _uiState.update { it.copy(errorMessageRes = null) }
  }

  fun onVideoSelected(uri: Uri) {
    conversionJob?.cancel()
    playerController.releasePlayer()
    _uiState.update {
      it.copy(
        currentTab = AppTab.CONVERT,
        phase = ConverterPhase.LoadingVideo,
        errorMessageRes = null,
      )
    }

    viewModelScope.launch {
      // Best-effort persist read permission for Document picker URIs
      runCatching {
        getApplication<Application>().contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }

      val prefs = runCatching { prefsRepo.preferences.first() }.getOrDefault(lastLoadedPrefs)
      metadataReader.read(uri).fold(
        onSuccess = { metadata ->
          if (!metadata.hasAudioTrack) {
            _uiState.update {
              it.copy(
                phase = ConverterPhase.Idle,
                errorMessageRes = R.string.error_no_audio_track,
              )
            }
          } else {
            _uiState.update {
              it.copy(
                phase = ConverterPhase.Ready(
                  video = metadata,
                  outputName = metadata.baseName,
                  format = prefs.preferredFormat,
                  quality = prefs.preferredQuality,
                  trimStartMs = 0L,
                  trimEndMs = metadata.durationMs,
                ),
                errorMessageRes = null,
              )
            }
          }
        },
        onFailure = {
          _uiState.update {
            it.copy(
              phase = ConverterPhase.Idle,
              errorMessageRes = R.string.error_open_video,
            )
          }
        },
      )
    }
  }

  fun updateOutputName(newName: String) {
    _uiState.update { state ->
      val ready = state.phase as? ConverterPhase.Ready ?: return@update state
      state.copy(phase = ready.copy(outputName = newName.take(80)))
    }
  }

  fun updateFormat(format: AudioFormat) {
    _uiState.update { state ->
      val ready = state.phase as? ConverterPhase.Ready ?: return@update state
      state.copy(phase = ready.copy(format = format))
    }
    viewModelScope.launch { prefsRepo.setFormat(format) }
  }

  fun updateQuality(quality: AudioQuality) {
    _uiState.update { state ->
      val ready = state.phase as? ConverterPhase.Ready ?: return@update state
      state.copy(phase = ready.copy(quality = quality))
    }
    viewModelScope.launch { prefsRepo.setQuality(quality) }
  }

  fun updateTrimRange(startMs: Long, endMs: Long) {
    _uiState.update { state ->
      val ready = state.phase as? ConverterPhase.Ready ?: return@update state
      val maxMs = ready.video.durationMs.coerceAtLeast(0L)
      val clampedStart = startMs.coerceIn(0L, maxMs)
      val clampedEnd = endMs.coerceIn(clampedStart, maxMs)
      state.copy(phase = ready.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd))
    }
  }

  fun resetTrim() {
    _uiState.update { state ->
      val ready = state.phase as? ConverterPhase.Ready ?: return@update state
      state.copy(phase = ready.copy(trimStartMs = 0L, trimEndMs = ready.video.durationMs))
    }
  }

  fun clearSelectedVideo() {
    conversionJob?.cancel()
    playerController.releasePlayer()
    _uiState.update { it.copy(phase = ConverterPhase.Idle, errorMessageRes = null) }
  }

  fun startConversion() {
    val ready = _uiState.value.phase as? ConverterPhase.Ready ?: return
    val cleanBaseName = FormatUtils.sanitizeFileName(ready.outputName)
    val request = ConversionRequest(
      source = ready.video,
      outputBaseName = cleanBaseName,
      format = ready.format,
      quality = ready.quality,
      trimStartMs = ready.trimStartMs,
      trimEndMs = ready.trimEndMs,
    )

    playerController.releasePlayer()
    _uiState.update {
      it.copy(
        phase = ConverterPhase.Converting(
          videoName = "$cleanBaseName.${ready.format.extension}",
          format = ready.format,
          progress = ConversionProgress(0f, ConversionStage.PREPARING),
        ),
        errorMessageRes = null,
      )
    }

    conversionJob?.cancel()
    conversionJob = viewModelScope.launch {
      extractor.extract(request) { progress ->
        _uiState.update { state ->
          val converting = state.phase as? ConverterPhase.Converting ?: return@update state
          state.copy(phase = converting.copy(progress = progress))
        }
      }.fold(
        onSuccess = { result ->
          historyRepo.save(
            ConversionRecord(
              fileName = result.fileName,
              sourceFileName = result.sourceFileName,
              outputUri = result.outputUri.toString(),
              format = result.format.name,
              mimeType = result.format.mimeType,
              durationMs = result.durationMs,
              fileSizeBytes = result.fileSizeBytes,
              bitrateKbps = result.bitrateKbps,
              sampleRate = result.sampleRate,
              channelCount = result.channelCount,
              savedToPublicMusic = result.savedToPublicMusic,
              usedStreamCopy = result.usedStreamCopy,
            ),
          )
          _uiState.update {
            it.copy(phase = ConverterPhase.Complete(result))
          }
        },
        onFailure = { error ->
          val resId = if (error is NoAudioTrackException) {
            R.string.error_no_audio_track
          } else {
            R.string.error_conversion_failed
          }
          _uiState.update {
            it.copy(
              phase = ready,
              errorMessageRes = resId,
            )
          }
        },
      )
    }
  }

  fun cancelConversion() {
    conversionJob?.cancel()
    conversionJob = null
    _uiState.update { it.copy(phase = ConverterPhase.Idle) }
  }

  fun togglePlayback(uri: Uri) {
    playerController.togglePlayPause(uri)
  }

  fun seekTo(uri: Uri, positionMs: Long) {
    playerController.seekTo(uri, positionMs)
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun toggleExpandedRecord(id: Long) {
    _uiState.update { state ->
      val next = if (state.expandedRecordId == id) null else id
      state.copy(expandedRecordId = next)
    }
  }

  fun requestDeleteRecord(record: ConversionRecord) {
    _uiState.update { it.copy(pendingDeleteRecord = record) }
  }

  fun cancelDeleteRecord() {
    _uiState.update { it.copy(pendingDeleteRecord = null) }
  }

  fun confirmDeleteRecord() {
    val record = _uiState.value.pendingDeleteRecord ?: return
    _uiState.update {
      it.copy(
        pendingDeleteRecord = null,
        expandedRecordId = if (it.expandedRecordId == record.id) null else it.expandedRecordId,
      )
    }
    viewModelScope.launch(Dispatchers.IO) {
      val uri = Uri.parse(record.outputUri)
      playerController.stopIfPlaying(uri)
      runCatching {
        getApplication<Application>().contentResolver.delete(uri, null, null)
      }
      historyRepo.deleteById(record.id)
    }
  }

  fun showTransientError(resId: Int) {
    _uiState.update { it.copy(errorMessageRes = resId) }
  }

  override fun onCleared() {
    super.onCleared()
    conversionJob?.cancel()
    playerController.releasePlayer()
  }
}
