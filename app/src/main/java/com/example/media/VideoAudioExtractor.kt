package com.example.media

import android.content.Context
import android.media.AudioFormat as AndroidAudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.domain.AudioFormat
import com.example.domain.AudioQuality
import com.example.domain.ConversionProgress
import com.example.domain.ConversionRequest
import com.example.domain.ConversionResult
import com.example.domain.ConversionStage
import com.example.domain.FormatUtils
import com.example.domain.NoAudioTrackException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.ArrayDeque
import kotlin.coroutines.coroutineContext

class VideoAudioExtractor(private val context: Context) {

  private val publisher = AudioOutputPublisher(context)

  suspend fun extract(
    request: ConversionRequest,
    onProgress: (ConversionProgress) -> Unit,
  ): Result<ConversionResult> = withContext(Dispatchers.IO) {
    val tempFile = File.createTempFile(
      "extract_${System.currentTimeMillis()}_",
      ".${request.format.extension}",
      context.cacheDir,
    )
    try {
      onProgress(ConversionProgress(0.02f, ConversionStage.PREPARING))

      val extractor = MediaExtractor()
      var audioTrackIndex = -1
      var sourceFormat: MediaFormat? = null
      try {
        extractor.setDataSource(context, request.source.uri, null)
        for (i in 0 until extractor.trackCount) {
          val trackFormat = extractor.getTrackFormat(i)
          val mime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
          if (mime.startsWith("audio/")) {
            audioTrackIndex = i
            sourceFormat = trackFormat
            break
          }
        }
        if (audioTrackIndex < 0 || sourceFormat == null) {
          throw NoAudioTrackException()
        }

        extractor.selectTrack(audioTrackIndex)
        val mime = sourceFormat.getString(MediaFormat.KEY_MIME).orEmpty()
        val sampleRate = sourceFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
        val channelCount = sourceFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)
        val sourceBitrateKbps = (sourceFormat.getIntOrDefault(MediaFormat.KEY_BIT_RATE, 128_000) / 1000)
          .coerceAtLeast(32)
        val totalDurationUs = when {
          sourceFormat.containsKey(MediaFormat.KEY_DURATION) -> sourceFormat.getLong(MediaFormat.KEY_DURATION)
          else -> request.source.durationMs * 1000L
        }

        val startUs = (request.trimStartMs.coerceAtLeast(0L)) * 1000L
        val endUs = if (request.trimEndMs > request.trimStartMs && request.trimEndMs > 0L) {
          request.trimEndMs * 1000L
        } else {
          totalDurationUs
        }
        val expectedDurationUs = (endUs - startUs).coerceAtLeast(1_000L)
        val safeBaseName = FormatUtils.sanitizeFileName(request.outputBaseName)

        val usedStreamCopy: Boolean
        val outBitrateKbps: Int

        when (request.format) {
          AudioFormat.M4A -> {
            val canCopy = mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true) &&
              request.quality == AudioQuality.ORIGINAL
            if (canCopy) {
              usedStreamCopy = true
              outBitrateKbps = sourceBitrateKbps
              remuxAacStream(
                extractor = extractor,
                sourceFormat = sourceFormat,
                outputFile = tempFile,
                startUs = startUs,
                endUs = endUs,
                expectedDurationUs = expectedDurationUs,
                onProgress = onProgress,
              )
            } else {
              usedStreamCopy = false
              val targetKbps = request.quality.bitrateKbps ?: sourceBitrateKbps.coerceIn(128, 320)
              outBitrateKbps = targetKbps
              transcodeToAacM4a(
                extractor = extractor,
                sourceFormat = sourceFormat,
                outputFile = tempFile,
                targetBitrateBps = targetKbps * 1000,
                startUs = startUs,
                endUs = endUs,
                expectedDurationUs = expectedDurationUs,
                onProgress = onProgress,
              )
            }
          }

          AudioFormat.WAV -> {
            usedStreamCopy = false
            outBitrateKbps = ((sampleRate * channelCount * 16) / 1000)
            decodeToWav(
              extractor = extractor,
              sourceFormat = sourceFormat,
              outputFile = tempFile,
              startUs = startUs,
              endUs = endUs,
              expectedDurationUs = expectedDurationUs,
              onProgress = onProgress,
            )
          }
        }

        coroutineContext.ensureActive()
        onProgress(ConversionProgress(0.95f, ConversionStage.FINALIZING))

        val finalDurationMs = (expectedDurationUs / 1000L).coerceAtLeast(1L)
        val published = publisher.publish(
          sourceTempFile = tempFile,
          sanitizedBaseName = safeBaseName,
          format = request.format,
          durationMs = finalDurationMs,
        )

        onProgress(ConversionProgress(1f, ConversionStage.FINALIZING))

        Result.success(
          ConversionResult(
            outputUri = published.uri,
            fileName = published.fileName,
            format = request.format,
            durationMs = finalDurationMs,
            fileSizeBytes = published.fileSizeBytes,
            bitrateKbps = outBitrateKbps,
            sampleRate = sampleRate,
            channelCount = channelCount,
            savedToPublicMusic = published.savedToPublicMusic,
            usedStreamCopy = usedStreamCopy,
            sourceFileName = request.source.displayName,
          ),
        )
      } finally {
        runCatching { extractor.release() }
      }
    } catch (e: Throwable) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      Result.failure(e)
    } finally {
      runCatching { if (tempFile.exists()) tempFile.delete() }
    }
  }

  private suspend fun remuxAacStream(
    extractor: MediaExtractor,
    sourceFormat: MediaFormat,
    outputFile: File,
    startUs: Long,
    endUs: Long,
    expectedDurationUs: Long,
    onProgress: (ConversionProgress) -> Unit,
  ) {
    onProgress(ConversionProgress(0.08f, ConversionStage.COPYING))
    val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    var muxerStarted = false
    try {
      val muxTrackIndex = muxer.addTrack(sourceFormat)
      muxer.start()
      muxerStarted = true

      if (startUs > 0L) {
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
      }

      val maxInputSize = sourceFormat.getIntOrDefault(MediaFormat.KEY_MAX_INPUT_SIZE, 256 * 1024)
        .coerceAtLeast(64 * 1024)
      var buffer = ByteBuffer.allocate(maxInputSize)
      val bufferInfo = MediaCodec.BufferInfo()
      var firstSampleUs = -1L
      var lastPresentationUs = -1L
      var lastReport = 0L

      while (true) {
        coroutineContext.ensureActive()
        buffer.clear()
        var sampleSize = extractor.readSampleData(buffer, 0)
        if (sampleSize < 0) break

        val sampleTimeUs = extractor.sampleTime
        if (endUs > 0L && sampleTimeUs > endUs) break

        if (sampleTimeUs >= startUs) {
          if (sampleSize > buffer.capacity()) {
            buffer = ByteBuffer.allocate(sampleSize + 16 * 1024)
            sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
          }
          if (firstSampleUs < 0L) firstSampleUs = sampleTimeUs
          var normalizedPts = (sampleTimeUs - firstSampleUs).coerceAtLeast(0L)
          if (normalizedPts <= lastPresentationUs) {
            normalizedPts = lastPresentationUs + 1L
          }
          lastPresentationUs = normalizedPts

          bufferInfo.offset = 0
          bufferInfo.size = sampleSize
          bufferInfo.presentationTimeUs = normalizedPts
          bufferInfo.flags = extractor.sampleFlags

          muxer.writeSampleData(muxTrackIndex, buffer, bufferInfo)

          val now = System.currentTimeMillis()
          if (now - lastReport > 60L) {
            val fraction = (0.10f + 0.82f * (normalizedPts.toFloat() / expectedDurationUs.toFloat()))
              .coerceIn(0.10f, 0.92f)
            onProgress(ConversionProgress(fraction, ConversionStage.COPYING))
            lastReport = now
          }
        }
        extractor.advance()
      }
    } finally {
      if (muxerStarted) {
        runCatching { muxer.stop() }
      }
      runCatching { muxer.release() }
    }
  }

  private suspend fun decodeToWav(
    extractor: MediaExtractor,
    sourceFormat: MediaFormat,
    outputFile: File,
    startUs: Long,
    endUs: Long,
    expectedDurationUs: Long,
    onProgress: (ConversionProgress) -> Unit,
  ) {
    val mime = sourceFormat.getString(MediaFormat.KEY_MIME).orEmpty()
    val sampleRate = sourceFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
    val channelCount = sourceFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)
    var outputSampleRate = sampleRate
    var outputChannels = channelCount
    var outputIsFloat = false

    if (startUs > 0L) {
      extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
    }

    val decoder = MediaCodec.createDecoderByType(mime)
    var dataBytesWritten = 0L
    var lastReport = 0L

    FileOutputStream(outputFile).use { fos ->
      // Write placeholder 44-byte WAV header
      fos.write(ByteArray(44))

      try {
        decoder.configure(sourceFormat, null, null, 0)
        decoder.start()

        val info = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false
        var chunkBuf = ByteArray(16 * 1024)

        onProgress(ConversionProgress(0.08f, ConversionStage.DECODING))

        while (!sawOutputEos) {
          coroutineContext.ensureActive()

          if (!sawInputEos) {
            val inIdx = decoder.dequeueInputBuffer(10_000L)
            if (inIdx >= 0) {
              val inputBuf = decoder.getInputBuffer(inIdx)
              val sampleSize = if (inputBuf != null) extractor.readSampleData(inputBuf, 0) else -1
              val sampleTime = extractor.sampleTime
              if (sampleSize < 0 || (endUs > 0L && sampleTime > endUs)) {
                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                sawInputEos = true
              } else {
                decoder.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, extractor.sampleFlags)
                extractor.advance()
              }
            }
          }

          val outIdx = decoder.dequeueOutputBuffer(info, 10_000L)
          when {
            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
              val fmt = decoder.outputFormat
              outputSampleRate = fmt.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, outputSampleRate)
              outputChannels = fmt.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, outputChannels).coerceIn(1, 2)
              val encoding = fmt.getIntOrDefault(
                MediaFormat.KEY_PCM_ENCODING,
                AndroidAudioFormat.ENCODING_PCM_16BIT,
              )
              outputIsFloat = encoding == AndroidAudioFormat.ENCODING_PCM_FLOAT
            }

            outIdx >= 0 -> {
              val outBuf = decoder.getOutputBuffer(outIdx)
              if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs &&
                (endUs <= 0L || info.presentationTimeUs <= endUs)
              ) {
                outBuf.position(info.offset)
                outBuf.limit(info.offset + info.size)
                if (outputIsFloat) {
                  val floatCount = info.size / 4
                  val pcm16 = ByteArray(floatCount * 2)
                  val fb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                  var p = 0
                  for (i in 0 until floatCount) {
                    val sample = (fb.get(i).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    pcm16[p++] = (sample.toInt() and 0xFF).toByte()
                    pcm16[p++] = ((sample.toInt() shr 8) and 0xFF).toByte()
                  }
                  fos.write(pcm16)
                  dataBytesWritten += pcm16.size
                } else {
                  if (chunkBuf.size < info.size) chunkBuf = ByteArray(info.size)
                  outBuf.get(chunkBuf, 0, info.size)
                  fos.write(chunkBuf, 0, info.size)
                  dataBytesWritten += info.size
                }
              }
              decoder.releaseOutputBuffer(outIdx, false)

              val now = System.currentTimeMillis()
              if (now - lastReport > 60L) {
                val rel = (info.presentationTimeUs - startUs).coerceAtLeast(0L)
                val fraction = (0.10f + 0.82f * (rel.toFloat() / expectedDurationUs.toFloat()))
                  .coerceIn(0.10f, 0.92f)
                onProgress(ConversionProgress(fraction, ConversionStage.DECODING))
                lastReport = now
              }

              if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                sawOutputEos = true
              }
            }
          }
        }
      } finally {
        runCatching { decoder.stop() }
        runCatching { decoder.release() }
      }
    }

    // Patch real RIFF/WAVE header at byte 0
    RandomAccessFile(outputFile, "rw").use { raf ->
      raf.seek(0L)
      raf.write(buildWavHeader(dataBytesWritten, outputSampleRate, outputChannels, 16))
    }
  }

  private suspend fun transcodeToAacM4a(
    extractor: MediaExtractor,
    sourceFormat: MediaFormat,
    outputFile: File,
    targetBitrateBps: Int,
    startUs: Long,
    endUs: Long,
    expectedDurationUs: Long,
    onProgress: (ConversionProgress) -> Unit,
  ) {
    val mime = sourceFormat.getString(MediaFormat.KEY_MIME).orEmpty()
    var sampleRate = sourceFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
    var channelCount = sourceFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 2)

    if (startUs > 0L) {
      extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
    }

    val decoder = MediaCodec.createDecoderByType(mime)
    var encoder: MediaCodec? = null
    val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    var muxerTrack = -1
    var muxerStarted = false

    val pcmQueue = ArrayDeque<PcmChunk>()
    var sawDecoderInputEos = false
    var sawDecoderOutputEos = false
    var sawEncoderInputEos = false
    var sawEncoderOutputEos = false
    var lastEncoderPtsUs = -1L
    var totalSamplesFed = 0L
    var lastReport = 0L

    fun ensureEncoder(sr: Int, ch: Int): MediaCodec {
      encoder?.let { return it }
      val encFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sr, ch).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, targetBitrateBps)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32 * 1024)
      }
      return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also {
        it.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        it.start()
        encoder = it
      }
    }

    try {
      decoder.configure(sourceFormat, null, null, 0)
      decoder.start()
      val decInfo = MediaCodec.BufferInfo()
      val encInfo = MediaCodec.BufferInfo()
      var outIsFloat = false

      onProgress(ConversionProgress(0.08f, ConversionStage.ENCODING))

      while (!sawEncoderOutputEos) {
        coroutineContext.ensureActive()

        // 1. Feed decoder
        if (!sawDecoderInputEos) {
          val inIdx = decoder.dequeueInputBuffer(5_000L)
          if (inIdx >= 0) {
            val inBuf = decoder.getInputBuffer(inIdx)
            val size = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
            val timeUs = extractor.sampleTime
            if (size < 0 || (endUs > 0L && timeUs > endUs)) {
              decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              sawDecoderInputEos = true
            } else {
              decoder.queueInputBuffer(inIdx, 0, size, timeUs, extractor.sampleFlags)
              extractor.advance()
            }
          }
        }

        // 2. Drain decoder -> PCM queue
        if (!sawDecoderOutputEos && pcmQueue.size < 24) {
          val outIdx = decoder.dequeueOutputBuffer(decInfo, 5_000L)
          when {
            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
              val fmt = decoder.outputFormat
              sampleRate = fmt.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
              channelCount = fmt.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount).coerceIn(1, 2)
              outIsFloat = fmt.getIntOrDefault(
                MediaFormat.KEY_PCM_ENCODING,
                AndroidAudioFormat.ENCODING_PCM_16BIT,
              ) == AndroidAudioFormat.ENCODING_PCM_FLOAT
              ensureEncoder(sampleRate, channelCount)
            }
            outIdx >= 0 -> {
              val outBuf = decoder.getOutputBuffer(outIdx)
              if (outBuf != null && decInfo.size > 0 && decInfo.presentationTimeUs >= startUs &&
                (endUs <= 0L || decInfo.presentationTimeUs <= endUs)
              ) {
                ensureEncoder(sampleRate, channelCount)
                outBuf.position(decInfo.offset)
                outBuf.limit(decInfo.offset + decInfo.size)
                val bytes = if (outIsFloat) {
                  val floatCount = decInfo.size / 4
                  val pcm16 = ByteArray(floatCount * 2)
                  val fb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                  var p = 0
                  for (i in 0 until floatCount) {
                    val sample = (fb.get(i).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    pcm16[p++] = (sample.toInt() and 0xFF).toByte()
                    pcm16[p++] = ((sample.toInt() shr 8) and 0xFF).toByte()
                  }
                  pcm16
                } else {
                  ByteArray(decInfo.size).also { outBuf.get(it) }
                }
                pcmQueue.addLast(PcmChunk(bytes, 0))
              }
              decoder.releaseOutputBuffer(outIdx, false)
              if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                sawDecoderOutputEos = true
                ensureEncoder(sampleRate, channelCount)
              }
            }
          }
        }

        val activeEncoder = encoder ?: continue

        // 3. Feed encoder from PCM queue
        if (!sawEncoderInputEos) {
          val encInIdx = activeEncoder.dequeueInputBuffer(5_000L)
          if (encInIdx >= 0) {
            val encInBuf = activeEncoder.getInputBuffer(encInIdx)
            if (pcmQueue.isNotEmpty() && encInBuf != null) {
              encInBuf.clear()
              val chunk = pcmQueue.first()
              val remaining = chunk.data.size - chunk.offset
              val toWrite = minOf(remaining, encInBuf.remaining())
              encInBuf.put(chunk.data, chunk.offset, toWrite)
              chunk.offset += toWrite
              if (chunk.offset >= chunk.data.size) {
                pcmQueue.removeFirst()
              }
              val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
              val samplesWritten = toWrite / (channelCount * 2)
              totalSamplesFed += samplesWritten
              activeEncoder.queueInputBuffer(encInIdx, 0, toWrite, ptsUs, 0)
            } else if (sawDecoderOutputEos && pcmQueue.isEmpty()) {
              val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
              activeEncoder.queueInputBuffer(encInIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              sawEncoderInputEos = true
            } else {
              activeEncoder.queueInputBuffer(encInIdx, 0, 0, 0L, 0)
            }
          }
        }

        // 4. Drain encoder -> muxer
        val encOutIdx = activeEncoder.dequeueOutputBuffer(encInfo, 5_000L)
        when {
          encOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
            if (!muxerStarted) {
              muxerTrack = muxer.addTrack(activeEncoder.outputFormat)
              muxer.start()
              muxerStarted = true
            }
          }
          encOutIdx >= 0 -> {
            val outData = activeEncoder.getOutputBuffer(encOutIdx)
            val isConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
            if (muxerStarted && !isConfig && encInfo.size > 0 && outData != null) {
              var pts = encInfo.presentationTimeUs.coerceAtLeast(0L)
              if (pts <= lastEncoderPtsUs) {
                pts = lastEncoderPtsUs + 1L
              }
              lastEncoderPtsUs = pts
              encInfo.presentationTimeUs = pts
              outData.position(encInfo.offset)
              outData.limit(encInfo.offset + encInfo.size)
              muxer.writeSampleData(muxerTrack, outData, encInfo)

              val now = System.currentTimeMillis()
              if (now - lastReport > 60L) {
                val fraction = (0.10f + 0.82f * (pts.toFloat() / expectedDurationUs.toFloat()))
                  .coerceIn(0.10f, 0.92f)
                onProgress(ConversionProgress(fraction, ConversionStage.ENCODING))
                lastReport = now
              }
            }
            activeEncoder.releaseOutputBuffer(encOutIdx, false)
            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
              sawEncoderOutputEos = true
            }
          }
        }
      }
    } finally {
      runCatching { decoder.stop() }
      runCatching { decoder.release() }
      runCatching { encoder?.stop() }
      runCatching { encoder?.release() }
      if (muxerStarted) runCatching { muxer.stop() }
      runCatching { muxer.release() }
    }
  }

  private fun buildWavHeader(
    totalAudioLen: Long,
    sampleRate: Int,
    channels: Int,
    bitsPerSample: Int,
  ): ByteArray {
    val totalDataLen = totalAudioLen + 36L
    val byteRate = sampleRate.toLong() * channels.toLong() * (bitsPerSample / 8L)
    val blockAlign = (channels * (bitsPerSample / 8)).toShort()

    return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
      put('R'.code.toByte())
      put('I'.code.toByte())
      put('F'.code.toByte())
      put('F'.code.toByte())
      putInt(totalDataLen.coerceAtMost(UInt.MAX_VALUE.toLong()).toInt())
      put('W'.code.toByte())
      put('A'.code.toByte())
      put('V'.code.toByte())
      put('E'.code.toByte())
      put('f'.code.toByte())
      put('m'.code.toByte())
      put('t'.code.toByte())
      put(' '.code.toByte())
      putInt(16) // PCM chunk size
      putShort(1) // AudioFormat = PCM
      putShort(channels.toShort())
      putInt(sampleRate)
      putInt(byteRate.toInt())
      putShort(blockAlign)
      putShort(bitsPerSample.toShort())
      put('d'.code.toByte())
      put('a'.code.toByte())
      put('t'.code.toByte())
      put('a'.code.toByte())
      putInt(totalAudioLen.coerceAtMost(UInt.MAX_VALUE.toLong()).toInt())
    }.array()
  }

  private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int {
    return if (containsKey(key)) getInteger(key) else default
  }

  private class PcmChunk(val data: ByteArray, var offset: Int)
}
