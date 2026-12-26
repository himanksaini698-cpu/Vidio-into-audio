package com.example.domain

import android.graphics.Bitmap
import android.net.Uri

enum class AudioFormat(
  val label: String,
  val extension: String,
  val mimeType: String,
  val shortSpec: String,
) {
  M4A(
    label = "M4A",
    extension = "m4a",
    mimeType = "audio/mp4",
    shortSpec = "AAC · Universal",
  ),
  WAV(
    label = "WAV",
    extension = "wav",
    mimeType = "audio/wav",
    shortSpec = "PCM · Studio",
  ),
}

enum class AudioQuality(
  val label: String,
  val bitrateKbps: Int?, // null means lossless stream copy when source is AAC
  val subtitle: String,
) {
  ORIGINAL(
    label = "Original",
    bitrateKbps = null,
    subtitle = "Fast copy",
  ),
  BALANCED(
    label = "192k",
    bitrateKbps = 192,
    subtitle = "Balanced",
  ),
  HIGH(
    label = "320k",
    bitrateKbps = 320,
    subtitle = "Max detail",
  ),
}

data class VideoMetadata(
  val uri: Uri,
  val displayName: String,
  val baseName: String,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val width: Int,
  val height: Int,
  val hasAudioTrack: Boolean,
  val audioMimeType: String?,
  val audioSampleRate: Int,
  val audioChannelCount: Int,
  val audioBitrateKbps: Int,
  val thumbnail: Bitmap? = null,
)

enum class ConversionStage {
  PREPARING,
  COPYING,
  DECODING,
  ENCODING,
  FINALIZING,
}

data class ConversionProgress(
  val fraction: Float,
  val stage: ConversionStage,
)

data class ConversionRequest(
  val source: VideoMetadata,
  val outputBaseName: String,
  val format: AudioFormat,
  val quality: AudioQuality,
  val trimStartMs: Long,
  val trimEndMs: Long,
)

data class ConversionResult(
  val outputUri: Uri,
  val fileName: String,
  val format: AudioFormat,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val bitrateKbps: Int,
  val sampleRate: Int,
  val channelCount: Int,
  val savedToPublicMusic: Boolean,
  val usedStreamCopy: Boolean,
  val sourceFileName: String,
)

class NoAudioTrackException : Exception("No audio track found in video")
