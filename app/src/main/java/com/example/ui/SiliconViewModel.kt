package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.ImageBgRemover
import com.example.ai.VideoBgRemover
import com.example.domain.BackgroundMode
import com.example.domain.CuratedImageSwatches
import com.example.domain.CuratedVideoSwatches
import com.example.domain.ImageExportResult
import com.example.domain.ImageWorkResult
import com.example.domain.StudioMode
import com.example.domain.VideoExportProgress
import com.example.domain.VideoExportQuality
import com.example.domain.VideoExportResult
import com.example.domain.VideoSourceInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ImagePhase {
  data object Empty : ImagePhase
  data object Processing : ImagePhase
  data class Ready(
    val work: ImageWorkResult,
    val refinedCutout: Bitmap,
    val compareMode: Boolean = false,
    val splitFraction: Float = 0.5f,
    val bgMode: BackgroundMode = BackgroundMode.TRANSPARENT,
    val selectedColorArgb: Int = CuratedImageSwatches.first().argb,
    val customBgBitmap: Bitmap? = null,
    val edgeFeather: Float = 0.35f,
    val isExporting: Boolean = false,
    val lastExport: ImageExportResult? = null,
  ) : ImagePhase
}

sealed interface VideoPhase {
  data object Empty : VideoPhase
  data object LoadingInfo : VideoPhase
  data class Configured(
    val source: VideoSourceInfo,
    val quality: VideoExportQuality = VideoExportQuality.HD_1080,
    val useCustomBgImage: Boolean = false,
    val selectedColorArgb: Int = CuratedVideoSwatches.first().argb,
    val customBgBitmap: Bitmap? = null,
  ) : VideoPhase

  data class Processing(
    val source: VideoSourceInfo,
    val progress: VideoExportProgress,
  ) : VideoPhase

  data class Complete(
    val result: VideoExportResult,
  ) : VideoPhase
}

data class SiliconUiState(
  val studioMode: StudioMode = StudioMode.HOME,
  val imagePhase: ImagePhase = ImagePhase.Empty,
  val videoPhase: VideoPhase = VideoPhase.Empty,
  val errorMessageRes: Int? = null,
  val successMessageRes: Int? = null,
)

class SiliconViewModel(application: Application) : AndroidViewModel(application) {

  private val imageRemover = ImageBgRemover(application)
  private val videoRemover = VideoBgRemover(application)

  private val _uiState = MutableStateFlow(SiliconUiState())
  val uiState: StateFlow<SiliconUiState> = _uiState.asStateFlow()

  private var imageJob: Job? = null
  private var featherJob: Job? = null
  private var videoJob: Job? = null

  fun navigateTo(mode: StudioMode) {
    _uiState.update { it.copy(studioMode = mode) }
  }

  fun clearMessages() {
    _uiState.update { it.copy(errorMessageRes = null, successMessageRes = null) }
  }

  fun showError(resId: Int) {
    _uiState.update { it.copy(errorMessageRes = resId) }
  }

  // ---------- IMAGE WORKFLOW ----------

  fun onImageSelected(uri: Uri) {
    imageJob?.cancel()
    featherJob?.cancel()
    _uiState.update {
      it.copy(
        studioMode = StudioMode.IMAGE,
        imagePhase = ImagePhase.Processing,
        errorMessageRes = null,
        successMessageRes = null,
      )
    }

    imageJob = viewModelScope.launch {
      imageRemover.loadAndSegment(uri, initialFeather = 0.35f).fold(
        onSuccess = { work ->
          _uiState.update {
            it.copy(
              imagePhase = ImagePhase.Ready(
                work = work,
                refinedCutout = work.cutoutBitmap,
              ),
            )
          }
        },
        onFailure = {
          _uiState.update {
            it.copy(
              imagePhase = ImagePhase.Empty,
              errorMessageRes = R.string.error_segmentation_failed,
            )
          }
        },
      )
    }
  }

  fun toggleCompareMode(enabled: Boolean) {
    _uiState.update { state ->
      val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
      state.copy(imagePhase = ready.copy(compareMode = enabled))
    }
  }

  fun updateSplitFraction(fraction: Float) {
    _uiState.update { state ->
      val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
      state.copy(imagePhase = ready.copy(splitFraction = fraction.coerceIn(0.04f, 0.96f)))
    }
  }

  fun selectImageBgMode(mode: BackgroundMode) {
    _uiState.update { state ->
      val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
      state.copy(imagePhase = ready.copy(bgMode = mode, lastExport = null))
    }
  }

  fun selectImageBgColor(argb: Int) {
    _uiState.update { state ->
      val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
      state.copy(
        imagePhase = ready.copy(
          bgMode = BackgroundMode.SOLID_COLOR,
          selectedColorArgb = argb,
          lastExport = null,
        ),
      )
    }
  }

  fun onImageBgPhotoSelected(uri: Uri) {
    viewModelScope.launch {
      val bgBmp = imageRemover.decodeBackgroundBitmap(uri)
      if (bgBmp == null) {
        showError(R.string.error_load_image)
        return@launch
      }
      _uiState.update { state ->
        val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
        state.copy(
          imagePhase = ready.copy(
            bgMode = BackgroundMode.IMAGE,
            customBgBitmap = bgBmp,
            lastExport = null,
          ),
        )
      }
    }
  }

  fun updateEdgeFeather(value: Float) {
    val clamped = value.coerceIn(0f, 1f)
    _uiState.update { state ->
      val ready = state.imagePhase as? ImagePhase.Ready ?: return@update state
      state.copy(imagePhase = ready.copy(edgeFeather = clamped, lastExport = null))
    }
    featherJob?.cancel()
    featherJob = viewModelScope.launch {
      delay(65L)
      val ready = _uiState.value.imagePhase as? ImagePhase.Ready ?: return@launch
      val refined = imageRemover.refineEdges(ready.work, clamped)
      _uiState.update { state ->
        val current = state.imagePhase as? ImagePhase.Ready ?: return@update state
        state.copy(imagePhase = current.copy(refinedCutout = refined))
      }
    }
  }

  fun exportCurrentImage() {
    val ready = _uiState.value.imagePhase as? ImagePhase.Ready ?: return
    if (ready.isExporting) return

    _uiState.update {
      it.copy(
        imagePhase = ready.copy(isExporting = true),
        errorMessageRes = null,
      )
    }

    val solidArgb = if (ready.bgMode == BackgroundMode.SOLID_COLOR) ready.selectedColorArgb else null
    val customBg = if (ready.bgMode == BackgroundMode.IMAGE) ready.customBgBitmap else null

    viewModelScope.launch {
      imageRemover.exportPng(
        baseName = ready.work.fileName,
        cutoutBitmap = ready.refinedCutout,
        solidColorArgb = solidArgb,
        customBackground = customBg,
      ).fold(
        onSuccess = { exported ->
          _uiState.update { state ->
            val current = state.imagePhase as? ImagePhase.Ready ?: return@update state
            state.copy(
              imagePhase = current.copy(isExporting = false, lastExport = exported),
              successMessageRes = R.string.label_saved_image,
            )
          }
        },
        onFailure = {
          _uiState.update { state ->
            val current = state.imagePhase as? ImagePhase.Ready ?: return@update state
            state.copy(
              imagePhase = current.copy(isExporting = false),
              errorMessageRes = R.string.error_save_failed,
            )
          }
        },
      )
    }
  }

  fun resetImageWorkspace() {
    imageJob?.cancel()
    featherJob?.cancel()
    _uiState.update { it.copy(imagePhase = ImagePhase.Empty) }
  }

  // ---------- VIDEO WORKFLOW ----------

  fun onVideoSelected(uri: Uri) {
    videoJob?.cancel()
    _uiState.update {
      it.copy(
        studioMode = StudioMode.VIDEO,
        videoPhase = VideoPhase.LoadingInfo,
        errorMessageRes = null,
        successMessageRes = null,
      )
    }

    viewModelScope.launch {
      videoRemover.readVideoInfo(uri).fold(
        onSuccess = { info ->
          _uiState.update {
            it.copy(videoPhase = VideoPhase.Configured(source = info))
          }
        },
        onFailure = {
          _uiState.update {
            it.copy(
              videoPhase = VideoPhase.Empty,
              errorMessageRes = R.string.error_load_video,
            )
          }
        },
      )
    }
  }

  fun selectVideoQuality(quality: VideoExportQuality) {
    _uiState.update { state ->
      val cfg = state.videoPhase as? VideoPhase.Configured ?: return@update state
      state.copy(videoPhase = cfg.copy(quality = quality))
    }
  }

  fun selectVideoBgColor(argb: Int) {
    _uiState.update { state ->
      val cfg = state.videoPhase as? VideoPhase.Configured ?: return@update state
      state.copy(videoPhase = cfg.copy(useCustomBgImage = false, selectedColorArgb = argb))
    }
  }

  fun onVideoBgPhotoSelected(uri: Uri) {
    viewModelScope.launch {
      val bgBmp = imageRemover.decodeBackgroundBitmap(uri)
      if (bgBmp == null) {
        showError(R.string.error_load_image)
        return@launch
      }
      _uiState.update { state ->
        val cfg = state.videoPhase as? VideoPhase.Configured ?: return@update state
        state.copy(videoPhase = cfg.copy(useCustomBgImage = true, customBgBitmap = bgBmp))
      }
    }
  }

  fun startVideoProcessing() {
    val cfg = _uiState.value.videoPhase as? VideoPhase.Configured ?: return
    videoJob?.cancel()
    _uiState.update {
      it.copy(
        videoPhase = VideoPhase.Processing(
          source = cfg.source,
          progress = VideoExportProgress(0f, 0, 1),
        ),
        errorMessageRes = null,
      )
    }

    videoJob = viewModelScope.launch {
      videoRemover.processAndExportMp4(
        source = cfg.source,
        quality = cfg.quality,
        solidColorArgb = cfg.selectedColorArgb,
        customBackground = if (cfg.useCustomBgImage) cfg.customBgBitmap else null,
      ) { progress ->
        _uiState.update { state ->
          val proc = state.videoPhase as? VideoPhase.Processing ?: return@update state
          state.copy(
            videoPhase = proc.copy(
              progress = progress.copy(
                livePreview = progress.livePreview ?: proc.progress.livePreview,
              ),
            ),
          )
        }
      }.fold(
        onSuccess = { result ->
          _uiState.update {
            it.copy(
              videoPhase = VideoPhase.Complete(result),
              successMessageRes = R.string.label_saved_video,
            )
          }
        },
        onFailure = {
          _uiState.update {
            it.copy(
              videoPhase = cfg,
              errorMessageRes = R.string.error_video_export_failed,
            )
          }
        },
      )
    }
  }

  fun cancelVideoProcessing() {
    videoJob?.cancel()
    videoJob = null
    _uiState.update { it.copy(videoPhase = VideoPhase.Empty) }
  }

  fun resetVideoWorkspace() {
    videoJob?.cancel()
    _uiState.update { it.copy(videoPhase = VideoPhase.Empty) }
  }

  override fun onCleared() {
    super.onCleared()
    imageJob?.cancel()
    featherJob?.cancel()
    videoJob?.cancel()
  }
}
