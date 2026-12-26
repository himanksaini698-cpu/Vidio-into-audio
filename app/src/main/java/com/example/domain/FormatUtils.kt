package com.example.domain

import java.util.Locale

object FormatUtils {

  fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
  }

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
      gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
      mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
      kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
      else -> "$bytes B"
    }
  }

  fun stripExtension(fileName: String): String {
    val dotIndex = fileName.lastIndexOf('.')
    val stripped = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
    return stripped.trim().ifEmpty { "extracted_audio" }
  }

  fun sanitizeFileName(raw: String): String {
    val cleaned = raw
      .trim()
      .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
      .replace(Regex("\\s+"), " ")
      .trim('.', ' ')
      .take(80)
    return cleaned.ifEmpty { "extracted_audio" }
  }

  fun formatSampleRate(hz: Int): String {
    if (hz <= 0) return ""
    val khz = hz / 1000.0
    return if (hz % 1000 == 0) {
      String.format(Locale.US, "%.0f kHz", khz)
    } else {
      String.format(Locale.US, "%.1f kHz", khz)
    }
  }

  fun estimateOutputSizeBytes(
    durationMs: Long,
    format: AudioFormat,
    quality: AudioQuality,
    sourceAudioBitrateKbps: Int,
    sampleRate: Int,
    channels: Int,
  ): Long {
    val seconds = (durationMs.coerceAtLeast(0L) / 1000.0)
    if (seconds <= 0.0) return 0L
    return when (format) {
      AudioFormat.WAV -> {
        val sr = if (sampleRate > 0) sampleRate else 44100
        val ch = if (channels > 0) channels else 2
        (seconds * sr * ch * 2.0).toLong() + 44L
      }
      AudioFormat.M4A -> {
        val kbps = quality.bitrateKbps ?: sourceAudioBitrateKbps.takeIf { it > 0 } ?: 128
        ((seconds * kbps * 1000.0) / 8.0).toLong()
      }
    }
  }
}
