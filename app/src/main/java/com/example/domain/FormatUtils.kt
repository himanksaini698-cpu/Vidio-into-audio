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
    return stripped.trim().ifEmpty { "silicon_bg" }
  }

  fun sanitizeFileName(raw: String): String {
    val cleaned = raw
      .trim()
      .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
      .replace(Regex("\\s+"), " ")
      .trim('.', ' ')
      .take(80)
    return cleaned.ifEmpty { "silicon_bg" }
  }
}
