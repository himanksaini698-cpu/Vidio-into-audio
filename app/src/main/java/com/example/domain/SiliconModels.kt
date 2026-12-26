package com.example.domain

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.Color

enum class StudioMode {
  HOME,
  IMAGE,
  VIDEO,
}

enum class BackgroundMode {
  TRANSPARENT,
  SOLID_COLOR,
  IMAGE,
}

enum class SegmentationEngine(val label: String) {
  SUBJECT_AI("Subject AI"),
  SELFIE_AI("Selfie AI"),
}

enum class VideoExportQuality(val label: String, val maxLongEdge: Int?) {
  ORIGINAL("Original", null),
  HD_1080("1080p", 1920),
  HD_720("720p", 1280),
}

data class SolidSwatch(
  val label: String,
  val color: Color,
  val argb: Int,
)

val CuratedImageSwatches = listOf(
  SolidSwatch("White", Color(0xFFFFFFFF), 0xFFFFFFFF.toInt()),
  SolidSwatch("Obsidian", Color(0xFF0E1320), 0xFF0E1320.toInt()),
  SolidSwatch("Soft Sky", Color(0xFFE0F2FE), 0xFFE0F2FE.toInt()),
  SolidSwatch("Cobalt", Color(0xFF2563EB), 0xFF2563EB.toInt()),
  SolidSwatch("Cyan", Color(0xFF06B6D4), 0xFF06B6D4.toInt()),
  SolidSwatch("Violet", Color(0xFF7C3AED), 0xFF7C3AED.toInt()),
  SolidSwatch("Rose", Color(0xFFEC4899), 0xFFEC4899.toInt()),
  SolidSwatch("Studio Green", Color(0xFF00B140), 0xFF00B140.toInt()),
)

val CuratedVideoSwatches = listOf(
  SolidSwatch("Studio Black", Color(0xFF0B0F1A), 0xFF0B0F1A.toInt()),
  SolidSwatch("Pure White", Color(0xFFFFFFFF), 0xFFFFFFFF.toInt()),
  SolidSwatch("Chroma Green", Color(0xFF00B140), 0xFF00B140.toInt()),
  SolidSwatch("Royal Blue", Color(0xFF1D4ED8), 0xFF1D4ED8.toInt()),
  SolidSwatch("Deep Violet", Color(0xFF6D28D9), 0xFF6D28D9.toInt()),
  SolidSwatch("Cyan Studio", Color(0xFF0891B2), 0xFF0891B2.toInt()),
)

data class ImageWorkResult(
  val originalBitmap: Bitmap,
  val alphaMaskWidth: Int,
  val alphaMaskHeight: Int,
  val confidenceMask: FloatArray,
  val cutoutBitmap: Bitmap,
  val engineUsed: SegmentationEngine,
  val fileName: String,
  val width: Int,
  val height: Int,
  val sourceMime: String,
)

data class VideoSourceInfo(
  val uri: Uri,
  val displayName: String,
  val baseName: String,
  val width: Int,
  val height: Int,
  val durationMs: Long,
  val fps: Int,
  val hasAudioTrack: Boolean,
  val fileSizeBytes: Long,
  val thumbnail: Bitmap?,
)

data class VideoExportProgress(
  val fraction: Float,
  val processedFrames: Int,
  val totalFrames: Int,
  val isMuxingAudio: Boolean = false,
  val livePreview: Bitmap? = null,
)

data class VideoExportResult(
  val outputUri: Uri,
  val fileName: String,
  val width: Int,
  val height: Int,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val fps: Int,
  val audioPreserved: Boolean,
  val savedToPublicMovies: Boolean,
)

data class ImageExportResult(
  val outputUri: Uri,
  val fileName: String,
  val fileSizeBytes: Long,
  val savedToPublicPictures: Boolean,
  val isTransparentPng: Boolean,
)
