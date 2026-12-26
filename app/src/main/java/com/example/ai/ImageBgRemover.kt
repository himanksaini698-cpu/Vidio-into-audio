package com.example.ai

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.domain.FormatUtils
import com.example.domain.ImageExportResult
import com.example.domain.ImageWorkResult
import com.example.domain.SegmentationEngine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ImageBgRemover(private val context: Context) {

  private val maxSafeDimension = 2048

  suspend fun loadAndSegment(
    uri: Uri,
    initialFeather: Float = 0.35f,
  ): Result<ImageWorkResult> = withContext(Dispatchers.IO) {
    runCatching {
      val (displayName, mimeType) = queryNameAndMime(uri)
      val original = decodeOrientedBitmap(uri, maxSafeDimension)
        ?: throw IllegalStateException("Could not decode image")

      val inputImage = InputImage.fromBitmap(original, 0)

      // 1. Try general multi-subject AI segmentation first (people, pets, products, objects)
      val subjectAttempt = runCatching {
        val subjectOptions = SubjectSegmenterOptions.Builder()
          .enableForegroundConfidenceMask()
          .build()
        val client = SubjectSegmentation.getClient(subjectOptions)
        try {
          val result = client.process(inputImage).awaitTask()
          val floatBuffer = result.foregroundConfidenceMask
            ?: throw IllegalStateException("Empty subject mask")
          floatBuffer.rewind()
          val mask = FloatArray(floatBuffer.remaining())
          floatBuffer.get(mask)
          Triple(original.width, original.height, mask)
        } finally {
          runCatching { client.close() }
        }
      }

      val (maskW, maskH, maskArray, engine) = if (subjectAttempt.isSuccess) {
        val triple = subjectAttempt.getOrThrow()
        Quad(triple.first, triple.second, triple.third, SegmentationEngine.SUBJECT_AI)
      } else {
        // 2. Reliable bundled fallback: ML Kit Selfie Segmentation (works offline & on emulators!)
        val selfieOptions = SelfieSegmenterOptions.Builder()
          .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
          .build()
        val client = Segmentation.getClient(selfieOptions)
        try {
          val mask = client.process(inputImage).awaitTask()
          val buffer = mask.buffer
          buffer.rewind()
          val floatBuf = buffer.asFloatBuffer()
          val floats = FloatArray(floatBuf.remaining())
          floatBuf.get(floats)
          Quad(mask.width, mask.height, floats, SegmentationEngine.SELFIE_AI)
        } finally {
          runCatching { client.close() }
        }
      }

      val cutout = applyRefinedMask(
        source = original,
        mask = maskArray,
        maskWidth = maskW,
        maskHeight = maskH,
        feather = initialFeather,
      )

      ImageWorkResult(
        originalBitmap = original,
        alphaMaskWidth = maskW,
        alphaMaskHeight = maskH,
        confidenceMask = maskArray,
        cutoutBitmap = cutout,
        engineUsed = engine,
        fileName = FormatUtils.stripExtension(displayName),
        width = original.width,
        height = original.height,
        sourceMime = mimeType,
      )
    }
  }

  /**
   * Re-applies edge feathering quickly from cached confidence mask without re-running ML inference.
   */
  suspend fun refineEdges(
    work: ImageWorkResult,
    feather: Float,
  ): Bitmap = withContext(Dispatchers.Default) {
    applyRefinedMask(
      source = work.originalBitmap,
      mask = work.confidenceMask,
      maskWidth = work.alphaMaskWidth,
      maskHeight = work.alphaMaskHeight,
      feather = feather,
    )
  }

  suspend fun decodeBackgroundBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching { decodeOrientedBitmap(uri, maxSafeDimension) }.getOrNull()
  }

  /**
   * Composites cutout onto transparent canvas, solid color, or replacement background image,
   * then saves a genuine high-quality PNG to device Pictures/SiliconBG.
   */
  suspend fun exportPng(
    baseName: String,
    cutoutBitmap: Bitmap,
    solidColorArgb: Int?,
    customBackground: Bitmap?,
  ): Result<ImageExportResult> = withContext(Dispatchers.IO) {
    runCatching {
      val isTransparent = solidColorArgb == null && customBackground == null
      val finalBitmap = if (isTransparent) {
        cutoutBitmap
      } else {
        Bitmap.createBitmap(cutoutBitmap.width, cutoutBitmap.height, Bitmap.Config.ARGB_8888).also { out ->
          val canvas = Canvas(out)
          if (customBackground != null) {
            drawCenterCrop(canvas, customBackground, out.width, out.height)
          } else if (solidColorArgb != null) {
            canvas.drawColor(solidColorArgb)
          }
          canvas.drawBitmap(cutoutBitmap, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
      }

      val safeName = FormatUtils.sanitizeFileName(baseName) + "_nobg.png"
      val result = publishImage(finalBitmap, safeName, isTransparent)
      if (finalBitmap !== cutoutBitmap) {
        finalBitmap.recycle()
      }
      result
    }
  }

  private fun applyRefinedMask(
    source: Bitmap,
    mask: FloatArray,
    maskWidth: Int,
    maskHeight: Int,
    feather: Float,
  ): Bitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    // Smoothstep thresholds for clean hair/edge retention without harsh aliasing
    val halfBand = (0.04f + feather.coerceIn(0f, 1f) * 0.28f)
    val edgeLow = (0.50f - halfBand).coerceIn(0.05f, 0.48f)
    val edgeHigh = (0.50f + halfBand).coerceIn(0.52f, 0.96f)
    val invRange = 1f / (edgeHigh - edgeLow)

    val sameSize = maskWidth == w && maskHeight == h && mask.size >= w * h

    for (y in 0 until h) {
      val rowOffset = y * w
      val my = if (sameSize) y else ((y.toFloat() / max(1, h - 1)) * (maskHeight - 1))
        .roundToInt().coerceIn(0, maskHeight - 1)
      val maskRow = my * maskWidth

      for (x in 0 until w) {
        val idx = rowOffset + x
        val confidence = if (sameSize) {
          mask[idx]
        } else {
          val mx = ((x.toFloat() / max(1, w - 1)) * (maskWidth - 1))
            .roundToInt().coerceIn(0, maskWidth - 1)
          mask[(maskRow + mx).coerceIn(0, mask.lastIndex)]
        }

        val t = ((confidence - edgeLow) * invRange).coerceIn(0f, 1f)
        // Hermite smoothstep for natural anti-aliased hair edges
        val alphaFloat = t * t * (3f - 2f * t)
        val alpha = (alphaFloat * 255f).roundToInt().coerceIn(0, 255)
        val color = pixels[idx]
        pixels[idx] = (alpha shl 24) or (color and 0x00FFFFFF)
      }
    }

    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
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

  private fun decodeOrientedBitmap(uri: Uri, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDim * 1.4f) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
    }

    val rotated = if (!matrix.isIdentity) {
      Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
        if (it !== rawBitmap) rawBitmap.recycle()
      }
    } else {
      rawBitmap
    }

    val longest = max(rotated.width, rotated.height)
    return if (longest > maxDim) {
      val scale = maxDim.toFloat() / longest.toFloat()
      val newW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
      val newH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(rotated, newW, newH, true).also {
        if (it !== rotated) rotated.recycle()
      }
    } else {
      rotated
    }
  }

  private fun publishImage(
    bitmap: Bitmap,
    fileName: String,
    isTransparent: Boolean,
  ): ImageExportResult {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val resolver = context.contentResolver
      val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SiliconBG")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
      val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("Could not insert MediaStore image")
      var sizeBytes = 0L
      try {
        resolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: throw IllegalStateException("Could not open image output stream")

        val doneValues = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        resolver.update(uri, doneValues, null, null)

        resolver.query(uri, arrayOf(MediaStore.Images.Media.SIZE, MediaStore.Images.Media.DISPLAY_NAME), null, null, null)?.use { c ->
          if (c.moveToFirst()) {
            val sIdx = c.getColumnIndex(MediaStore.Images.Media.SIZE)
            if (sIdx >= 0 && !c.isNull(sIdx)) sizeBytes = c.getLong(sIdx)
          }
        }
        ImageExportResult(uri, fileName, sizeBytes, savedToPublicPictures = true, isTransparentPng = isTransparent)
      } catch (e: Throwable) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
      }
    } else {
      val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "SiliconBG")
      if (!dir.exists()) dir.mkdirs()
      var target = File(dir, fileName)
      var counter = 1
      val base = FormatUtils.stripExtension(fileName)
      while (target.exists() && counter < 999) {
        target = File(dir, "$base ($counter).png")
        counter++
      }
      FileOutputStream(target).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
      ImageExportResult(uri, target.name, target.length(), savedToPublicPictures = false, isTransparentPng = isTransparent)
    }
  }

  private fun queryNameAndMime(uri: Uri): Pair<String, String> {
    var name: String? = null
    val mime = context.contentResolver.getType(uri) ?: "image/*"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
      if (c.moveToFirst()) {
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && !c.isNull(idx)) name = c.getString(idx)
      }
    }
    return (name ?: "image") to mime
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
