package com.example.ai

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.domain.FormatUtils
import com.example.domain.VideoExportProgress
import com.example.domain.VideoExportQuality
import com.example.domain.VideoExportResult
import com.example.domain.VideoSourceInfo
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

class VideoBgRemover(private val context: Context) {

  suspend fun readVideoInfo(uri: Uri): Result<VideoSourceInfo> = withContext(Dispatchers.IO) {
    runCatching {
      val (displayName, sizeBytes) = queryNameAndSize(uri)
      var width = 0
      var height = 0
      var rotation = 0
      var durationMs = 0L
      var fps = 24
      var thumb: Bitmap? = null

      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          val frameCount = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toLongOrNull() ?: 0L
          if (frameCount > 0L && durationMs > 0L) {
            fps = ((frameCount * 1000L) / durationMs).toInt().coerceIn(15, 60)
          }
        }
        val thumbTimeUs = if (durationMs > 800L) 400_000L else 0L
        thumb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
          retriever.getScaledFrameAtTime(thumbTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 640, 360)
        } else {
          retriever.getFrameAtTime(thumbTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
      } finally {
        runCatching { retriever.release() }
      }

      val (displayW, displayH) = if (rotation == 90 || rotation == 270) height to width else width to height

      var hasAudio = false
      val extractor = MediaExtractor()
      try {
        extractor.setDataSource(context, uri, null)
        for (i in 0 until extractor.trackCount) {
          val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
          if (mime.startsWith("audio/")) {
            hasAudio = true
            break
          }
        }
      } finally {
        runCatching { extractor.release() }
      }

      VideoSourceInfo(
        uri = uri,
        displayName = displayName,
        baseName = FormatUtils.stripExtension(displayName),
        width = displayW,
        height = displayH,
        durationMs = durationMs,
        fps = fps,
        hasAudioTrack = hasAudio,
        fileSizeBytes = sizeBytes,
        thumbnail = thumb,
      )
    }
  }

  /**
   * Real frame-by-frame AI video background removal using ML Kit Selfie Segmentation in STREAM_MODE
   * with temporal EMA mask smoothing to minimize flicker, H.264 MP4 hardware encoding, and original
   * audio track preservation when compatible.
   */
  suspend fun processAndExportMp4(
    source: VideoSourceInfo,
    quality: VideoExportQuality,
    solidColorArgb: Int,
    customBackground: Bitmap?,
    onProgress: (VideoExportProgress) -> Unit,
  ): Result<VideoExportResult> = withContext(Dispatchers.IO) {
    val tempOut = File.createTempFile("silicon_bg_", ".mp4", context.cacheDir)
    val retriever = MediaMetadataRetriever()
    val segmenter = Segmentation.getClient(
      SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
        .enableRawSizeMask()
        .build(),
    )

    var encoder: MediaCodec? = null
    var muxer: MediaMuxer? = null
    var muxerStarted = false
    var audioPreserved = false

    try {
      retriever.setDataSource(context, source.uri)

      // Determine safe even-dimension output size (hardware H.264 encoders require even dimensions)
      val maxEdge = quality.maxLongEdge ?: 1920
      val srcW = source.width.coerceAtLeast(320)
      val srcH = source.height.coerceAtLeast(240)
      val longest = max(srcW, srcH)
      val scale = if (longest > maxEdge) maxEdge.toFloat() / longest.toFloat() else 1f
      val outW = (((srcW * scale).roundToInt()) / 2 * 2).coerceAtLeast(160)
      val outH = (((srcH * scale).roundToInt()) / 2 * 2).coerceAtLeast(160)

      // Keep frame rate practical for smooth on-device processing (15–30 fps)
      val targetFps = source.fps.coerceIn(15, 24)
      val durationUs = (source.durationMs.coerceAtLeast(1000L)) * 1000L
      val frameStepUs = 1_000_000L / targetFps
      val totalFrames = (durationUs / frameStepUs).toInt().coerceAtLeast(1)

      // Pre-render the background frame once for maximum speed
      val bgFrame = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888).also { bmp ->
        val canvas = Canvas(bmp)
        if (customBackground != null) {
          drawCenterCrop(canvas, customBackground, outW, outH)
        } else {
          canvas.drawColor(solidColorArgb)
        }
      }
      val bgPixels = IntArray(outW * outH)
      bgFrame.getPixels(bgPixels, 0, outW, 0, 0, outW, outH)

      val bitrateBps = (outW.toLong() * outH.toLong() * targetFps.toLong() / 10L)
        .coerceIn(1_500_000L, 12_000_000L)
        .toInt()

      val encFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
        setInteger(MediaFormat.KEY_FRAME_RATE, targetFps)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
      }

      encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
      encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
      encoder.start()

      muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
      var videoTrackIndex = -1
      var audioTrackIndex = -1
      var audioExtractor: MediaExtractor? = null
      var audioSourceFormat: MediaFormat? = null

      if (source.hasAudioTrack) {
        val ae = MediaExtractor()
        runCatching {
          ae.setDataSource(context, source.uri, null)
          for (i in 0 until ae.trackCount) {
            val fmt = ae.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
              ae.selectTrack(i)
              audioExtractor = ae
              audioSourceFormat = fmt
              break
            }
          }
          if (audioSourceFormat == null) ae.release()
        }.onFailure { runCatching { ae.release() } }
      }

      val encInfo = MediaCodec.BufferInfo()
      val fgPixels = IntArray(outW * outH)
      val outPixels = IntArray(outW * outH)
      var prevMask: FloatArray? = null
      val yuvBuffer = ByteArray(outW * outH * 3 / 2)

      fun drainEncoder(endOfStream: Boolean) {
        val activeEnc = encoder ?: return
        val activeMux = muxer ?: return
        if (endOfStream) {
          val eosIdx = activeEnc.dequeueInputBuffer(10_000L)
          if (eosIdx >= 0) {
            activeEnc.queueInputBuffer(eosIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
          }
        }
        while (true) {
          val outIdx = activeEnc.dequeueOutputBuffer(encInfo, if (endOfStream) 10_000L else 0L)
          when {
            outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
              if (!endOfStream) break
            }
            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
              if (!muxerStarted) {
                videoTrackIndex = activeMux.addTrack(activeEnc.outputFormat)
                val af = audioSourceFormat
                if (af != null) {
                  runCatching {
                    audioTrackIndex = activeMux.addTrack(af)
                    audioPreserved = true
                  }
                }
                activeMux.start()
                muxerStarted = true
              }
            }
            outIdx >= 0 -> {
              val encodedData = activeEnc.getOutputBuffer(outIdx)
              val isConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
              if (muxerStarted && !isConfig && encInfo.size > 0 && encodedData != null) {
                encodedData.position(encInfo.offset)
                encodedData.limit(encInfo.offset + encInfo.size)
                activeMux.writeSampleData(videoTrackIndex, encodedData, encInfo)
              }
              activeEnc.releaseOutputBuffer(outIdx, false)
              if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
            }
          }
        }
      }

      for (frameIdx in 0 until totalFrames) {
        coroutineContext.ensureActive()

        val timeUs = frameIdx * frameStepUs
        val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
          retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST, outW, outH)
        } else {
          retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)?.let { f ->
            if (f.width != outW || f.height != outH) {
              Bitmap.createScaledBitmap(f, outW, outH, true).also { if (it !== f) f.recycle() }
            } else {
              f
            }
          }
        } ?: continue

        val frameBitmap = if (rawFrame.width != outW || rawFrame.height != outH) {
          Bitmap.createScaledBitmap(rawFrame, outW, outH, true).also {
            if (it !== rawFrame) rawFrame.recycle()
          }
        } else {
          rawFrame
        }

        // Run real ML Kit AI segmentation on frame
        val segMask = segmenter.process(InputImage.fromBitmap(frameBitmap, 0)).awaitTask()
        val maskW = segMask.width
        val maskH = segMask.height
        val floatBuf = segMask.buffer.apply { rewind() }.asFloatBuffer()
        val currMask = FloatArray(floatBuf.remaining())
        floatBuf.get(currMask)

        // Temporal EMA smoothing drastically reduces frame-to-frame edge flicker
        val smoothedMask = if (prevMask != null && prevMask.size == currMask.size) {
          for (i in currMask.indices) {
            currMask[i] = currMask[i] * 0.68f + prevMask[i] * 0.32f
          }
          currMask
        } else {
          currMask
        }
        prevMask = smoothedMask

        frameBitmap.getPixels(fgPixels, 0, outW, 0, 0, outW, outH)

        // Composite subject over background using bilinearly sampled smooth alpha mask
        for (y in 0 until outH) {
          val fy = (y.toFloat() / max(1, outH - 1)) * (maskH - 1)
          val y0 = fy.toInt().coerceIn(0, maskH - 1)
          val y1 = (y0 + 1).coerceIn(0, maskH - 1)
          val wy = fy - y0
          val rowOff = y * outW

          for (x in 0 until outW) {
            val fx = (x.toFloat() / max(1, outW - 1)) * (maskW - 1)
            val x0 = fx.toInt().coerceIn(0, maskW - 1)
            val x1 = (x0 + 1).coerceIn(0, maskW - 1)
            val wx = fx - x0

            val c00 = smoothedMask[y0 * maskW + x0]
            val c10 = smoothedMask[y0 * maskW + x1]
            val c01 = smoothedMask[y1 * maskW + x0]
            val c11 = smoothedMask[y1 * maskW + x1]
            val top = c00 + (c10 - c00) * wx
            val bot = c01 + (c11 - c01) * wx
            val conf = top + (bot - top) * wy

            // Smoothstep alpha edge refinement
            val t = ((conf - 0.35f) / 0.30f).coerceIn(0f, 1f)
            val alpha = t * t * (3f - 2f * t)

            val idx = rowOff + x
            val fg = fgPixels[idx]
            val bg = bgPixels[idx]
            val r = (((fg shr 16) and 0xFF) * alpha + ((bg shr 16) and 0xFF) * (1f - alpha)).toInt()
            val g = (((fg shr 8) and 0xFF) * alpha + ((bg shr 8) and 0xFF) * (1f - alpha)).toInt()
            val b = ((fg and 0xFF) * alpha + (bg and 0xFF) * (1f - alpha)).toInt()
            outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
          }
        }

        frameBitmap.recycle()

        // Convert composited RGB pixels to NV12 / YUV420SemiPlanar for H.264 MediaCodec
        argbToNv12(outPixels, outW, outH, yuvBuffer)

        val inIdx = encoder.dequeueInputBuffer(10_000L)
        if (inIdx >= 0) {
          val inBuf = encoder.getInputBuffer(inIdx)
          inBuf?.clear()
          inBuf?.put(yuvBuffer, 0, minOf(yuvBuffer.size, inBuf.remaining()))
          encoder.queueInputBuffer(inIdx, 0, yuvBuffer.size, timeUs, 0)
        }
        drainEncoder(endOfStream = false)

        // Update live preview smoothly every 3rd frame so UI shows real AI cutout progress
        val preview = if (frameIdx % 3 == 0 || frameIdx == totalFrames - 1) {
          val full = Bitmap.createBitmap(outPixels, outW, outH, Bitmap.Config.ARGB_8888)
          val maxThumb = 480
          val longestOut = max(outW, outH)
          if (longestOut > maxThumb) {
            val s = maxThumb.toFloat() / longestOut
            Bitmap.createScaledBitmap(full, (outW * s).roundToInt(), (outH * s).roundToInt(), true)
              .also { full.recycle() }
          } else {
            full
          }
        } else {
          null
        }

        onProgress(
          VideoExportProgress(
            fraction = ((frameIdx + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 0.94f),
            processedFrames = frameIdx + 1,
            totalFrames = totalFrames,
            livePreview = preview,
          ),
        )
      }

      drainEncoder(endOfStream = true)

      // Copy original AAC audio stream when present
      val ae = audioExtractor
      if (muxerStarted && audioPreserved && ae != null && audioTrackIndex >= 0) {
        onProgress(
          VideoExportProgress(
            fraction = 0.96f,
            processedFrames = totalFrames,
            totalFrames = totalFrames,
            isMuxingAudio = true,
          ),
        )
        runCatching {
          val buf = ByteBuffer.allocate(256 * 1024)
          val aInfo = MediaCodec.BufferInfo()
          var lastPts = -1L
          while (true) {
            coroutineContext.ensureActive()
            buf.clear()
            val sampleSize = ae.readSampleData(buf, 0)
            if (sampleSize < 0) break
            var pts = ae.sampleTime.coerceAtLeast(0L)
            if (pts > durationUs) break
            if (pts <= lastPts) pts = lastPts + 1L
            lastPts = pts
            aInfo.offset = 0
            aInfo.size = sampleSize
            aInfo.presentationTimeUs = pts
            aInfo.flags = ae.sampleFlags
            muxer.writeSampleData(audioTrackIndex, buf, aInfo)
            ae.advance()
          }
        }
        runCatching { ae.release() }
      }

      runCatching { encoder.stop() }
      runCatching { encoder.release() }
      encoder = null
      if (muxerStarted) {
        runCatching { muxer.stop() }
        muxerStarted = false
      }
      runCatching { muxer.release() }
      muxer = null

      val safeName = FormatUtils.sanitizeFileName(source.baseName) + "_nobg.mp4"
      val published = publishVideo(tempOut, safeName, source.durationMs)
      bgFrame.recycle()

      Result.success(
        VideoExportResult(
          outputUri = published.first,
          fileName = published.second,
          width = outW,
          height = outH,
          durationMs = source.durationMs,
          fileSizeBytes = tempOut.length(),
          fps = targetFps,
          audioPreserved = audioPreserved,
          savedToPublicMovies = published.third,
        ),
      )
    } catch (e: Throwable) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      Result.failure(e)
    } finally {
      runCatching { retriever.release() }
      runCatching { segmenter.close() }
      runCatching { encoder?.stop() }
      runCatching { encoder?.release() }
      if (muxerStarted) runCatching { muxer?.stop() }
      runCatching { muxer?.release() }
      runCatching { if (tempOut.exists()) tempOut.delete() }
    }
  }

  private fun argbToNv12(argb: IntArray, width: Int, height: Int, out: ByteArray) {
    val frameSize = width * height
    var yIndex = 0
    var uvIndex = frameSize
    var i = 0
    for (y in 0 until height) {
      for (x in 0 until width) {
        val c = argb[i++]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
        out[yIndex++] = yVal.coerceIn(0, 255).toByte()
        if ((y and 1) == 0 && (x and 1) == 0 && uvIndex + 1 < out.size) {
          val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
          val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
          out[uvIndex++] = uVal.coerceIn(0, 255).toByte()
          out[uvIndex++] = vVal.coerceIn(0, 255).toByte()
        }
      }
    }
  }

  private fun drawCenterCrop(canvas: Canvas, bg: Bitmap, targetW: Int, targetH: Int) {
    val srcRatio = bg.width.toFloat() / bg.height.toFloat().coerceAtLeast(1f)
    val dstRatio = targetW.toFloat() / targetH.toFloat().coerceAtLeast(1f)
    val srcRect = if (srcRatio > dstRatio) {
      val cropW = (bg.height * dstRatio).toInt()
      val left = ((bg.width - cropW) / 2).coerceAtLeast(0)
      Rect(left, 0, left + cropW, bg.height)
    } else {
      val cropH = (bg.width / dstRatio).toInt()
      val top = ((bg.height - cropH) / 2).coerceAtLeast(0)
      Rect(0, top, bg.width, top + cropH)
    }
    canvas.drawBitmap(
      bg,
      srcRect,
      Rect(0, 0, targetW, targetH),
      Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
    )
  }

  private fun publishVideo(
    sourceTemp: File,
    fileName: String,
    durationMs: Long,
  ): Triple<Uri, String, Boolean> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val resolver = context.contentResolver
      val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SiliconBG")
        if (durationMs > 0L) put(MediaStore.Video.Media.DURATION, durationMs)
        put(MediaStore.Video.Media.IS_PENDING, 1)
      }
      val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("Could not create MediaStore video")
      try {
        resolver.openOutputStream(uri)?.use { out ->
          FileInputStream(sourceTemp).use { input -> input.copyTo(out, 64 * 1024) }
        } ?: throw IllegalStateException("Could not open video stream")

        val finish = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
        resolver.update(uri, finish, null, null)
        Triple(uri, fileName, true)
      } catch (e: Throwable) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
      }
    } else {
      val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir, "SiliconBG")
      if (!dir.exists()) dir.mkdirs()
      var target = File(dir, fileName)
      var c = 1
      val base = FormatUtils.stripExtension(fileName)
      while (target.exists() && c < 999) {
        target = File(dir, "$base ($c).mp4")
        c++
      }
      FileInputStream(sourceTemp).use { input ->
        FileOutputStream(target).use { out -> input.copyTo(out, 64 * 1024) }
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
      Triple(uri, target.name, false)
    }
  }

  private fun queryNameAndSize(uri: Uri): Pair<String, Long> {
    var name: String? = null
    var size = 0L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
      if (c.moveToFirst()) {
        val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
        if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx)
        if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
      }
    }
    return (name ?: "video") to size
  }
}
