package com.example.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.domain.AudioFormat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class PublishedAudio(
  val uri: Uri,
  val fileName: String,
  val fileSizeBytes: Long,
  val savedToPublicMusic: Boolean,
)

class AudioOutputPublisher(private val context: Context) {

  fun publish(
    sourceTempFile: File,
    sanitizedBaseName: String,
    format: AudioFormat,
    durationMs: Long,
  ): PublishedAudio {
    val fileSize = sourceTempFile.length()
    val timestampSuffix = if (sanitizedBaseName.isEmpty()) System.currentTimeMillis().toString() else ""
    val desiredName = "$sanitizedBaseName$timestampSuffix.${format.extension}"

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      publishViaMediaStore(sourceTempFile, sanitizedBaseName, desiredName, format, durationMs, fileSize)
    } else {
      publishToAppExternalMusic(sourceTempFile, sanitizedBaseName, format, fileSize)
    }
  }

  private fun publishViaMediaStore(
    sourceTempFile: File,
    title: String,
    displayName: String,
    format: AudioFormat,
    durationMs: Long,
    fileSize: Long,
  ): PublishedAudio {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
      put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
      put(MediaStore.Audio.Media.TITLE, title)
      put(MediaStore.Audio.Media.MIME_TYPE, format.mimeType)
      put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Extract")
      put(MediaStore.Audio.Media.IS_MUSIC, 1)
      if (durationMs > 0L) {
        put(MediaStore.Audio.Media.DURATION, durationMs)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        put(MediaStore.Audio.Media.IS_PENDING, 1)
      }
    }

    val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
      ?: throw IllegalStateException("Could not create MediaStore entry")

    try {
      resolver.openOutputStream(uri)?.use { out ->
        FileInputStream(sourceTempFile).use { input ->
          input.copyTo(out, bufferSize = 64 * 1024)
        }
      } ?: throw IllegalStateException("Could not open MediaStore output stream")

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val finishValues = ContentValues().apply {
          put(MediaStore.Audio.Media.IS_PENDING, 0)
        }
        resolver.update(uri, finishValues, null, null)
      }

      // Query back the actual display name (MediaStore appends " (1)" on duplicates)
      var finalName = displayName
      resolver.query(uri, arrayOf(MediaStore.Audio.Media.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
          if (idx >= 0 && !cursor.isNull(idx)) {
            finalName = cursor.getString(idx)
          }
        }
      }

      return PublishedAudio(
        uri = uri,
        fileName = finalName,
        fileSizeBytes = fileSize,
        savedToPublicMusic = true,
      )
    } catch (e: Throwable) {
      runCatching { resolver.delete(uri, null, null) }
      throw e
    }
  }

  private fun publishToAppExternalMusic(
    sourceTempFile: File,
    baseName: String,
    format: AudioFormat,
    fileSize: Long,
  ): PublishedAudio {
    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir, "Extract")
    if (!dir.exists()) {
      dir.mkdirs()
    }
    var target = File(dir, "$baseName.${format.extension}")
    var counter = 1
    while (target.exists() && counter < 999) {
      target = File(dir, "$baseName ($counter).${format.extension}")
      counter++
    }
    FileInputStream(sourceTempFile).use { input ->
      FileOutputStream(target).use { out ->
        input.copyTo(out, bufferSize = 64 * 1024)
      }
    }
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      target,
    )
    return PublishedAudio(
      uri = uri,
      fileName = target.name,
      fileSizeBytes = fileSize,
      savedToPublicMusic = false,
    )
  }
}
