package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.domain.FormatUtils
import com.example.domain.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VideoMetadataReader(private val context: Context) {

  suspend fun read(uri: Uri): Result<VideoMetadata> = withContext(Dispatchers.IO) {
    runCatching {
      val (displayName, sizeBytes) = queryDisplayNameAndSize(uri)
      val baseName = FormatUtils.stripExtension(displayName)

      var durationMs = 0L
      var width = 0
      var height = 0
      var audioBitrateKbps = 0
      var thumbnail: Bitmap? = null

      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        durationMs = retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull() ?: 0L
        width = retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
          ?.toIntOrNull() ?: 0
        height = retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
          ?.toIntOrNull() ?: 0
        audioBitrateKbps = (retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
          ?.toLongOrNull() ?: 0L).let { 0 } // container bitrate includes video; prefer audio track bitrate below

        val frameTimeUs = if (durationMs > 1200L) 600_000L else 0L
        thumbnail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
          retriever.getScaledFrameAtTime(
            frameTimeUs,
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
            480,
            270,
          )
        } else {
          retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
      } finally {
        runCatching { retriever.release() }
      }

      var hasAudioTrack = false
      var audioMime: String? = null
      var sampleRate = 0
      var channelCount = 0
      val extractor = MediaExtractor()
      try {
        extractor.setDataSource(context, uri, null)
        for (i in 0 until extractor.trackCount) {
          val format = extractor.getTrackFormat(i)
          val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
          if (mime.startsWith("audio/")) {
            hasAudioTrack = true
            audioMime = mime
            sampleRate = format.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            channelCount = format.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
            val bitrateBps = format.getIntOrDefault(MediaFormat.KEY_BIT_RATE, 0)
            if (bitrateBps > 0) {
              audioBitrateKbps = bitrateBps / 1000
            }
            if (durationMs <= 0L && format.containsKey(MediaFormat.KEY_DURATION)) {
              durationMs = format.getLong(MediaFormat.KEY_DURATION) / 1000L
            }
            break
          }
        }
      } finally {
        runCatching { extractor.release() }
      }

      VideoMetadata(
        uri = uri,
        displayName = displayName,
        baseName = baseName,
        durationMs = durationMs.coerceAtLeast(0L),
        fileSizeBytes = sizeBytes.coerceAtLeast(0L),
        width = width,
        height = height,
        hasAudioTrack = hasAudioTrack,
        audioMimeType = audioMime,
        audioSampleRate = sampleRate,
        audioChannelCount = channelCount,
        audioBitrateKbps = audioBitrateKbps,
        thumbnail = thumbnail,
      )
    }
  }

  private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
    var name: String? = null
    var size = 0L
    context.contentResolver.query(
      uri,
      arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
      null,
      null,
      null,
    )?.use { cursor ->
      if (cursor.moveToFirst()) {
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
          name = cursor.getString(nameIdx)
        }
        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
          size = cursor.getLong(sizeIdx)
        }
      }
    }
    val fallbackName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "video"
    return (name ?: fallbackName) to size
  }

  private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int {
    return if (containsKey(key)) getInteger(key) else default
  }
}
