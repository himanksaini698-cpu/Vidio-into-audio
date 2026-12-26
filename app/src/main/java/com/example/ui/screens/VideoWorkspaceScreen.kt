package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.domain.CuratedVideoSwatches
import com.example.domain.FormatUtils
import com.example.domain.VideoExportQuality
import com.example.ui.VideoPhase
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SiliconBlue
import com.example.ui.theme.SiliconPink
import com.example.ui.theme.SiliconPurple
import com.example.ui.theme.SiliconViolet
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.SurfaceContainerSoft
import com.example.ui.theme.SurfaceGlassSolid
import kotlin.math.roundToInt

@Composable
fun VideoWorkspaceScreen(
  phase: VideoPhase,
  onPickVideo: () -> Unit,
  onPickBgImage: () -> Unit,
  onSelectQuality: (VideoExportQuality) -> Unit,
  onSelectBgColor: (Int) -> Unit,
  onStartProcessing: () -> Unit,
  onCancelProcessing: () -> Unit,
  onShare: (Uri, String, String) -> Unit,
  onReset: () -> Unit,
  onBackHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isWide = maxWidth >= 780.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 1040.dp)
        .padding(horizontal = if (isWide) 28.dp else 16.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = onBackHome,
          modifier = Modifier.height(48.dp).testTag("video_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = InkPrimary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_back_home),
            style = MaterialTheme.typography.labelLarge,
            color = InkPrimary,
          )
        }

        if (phase is VideoPhase.Configured || phase is VideoPhase.Complete) {
          TextButton(
            onClick = onPickVideo,
            modifier = Modifier.height(48.dp).testTag("video_new_button"),
          ) {
            Text(
              text = stringResource(R.string.action_new_file),
              style = MaterialTheme.typography.labelLarge,
              color = SiliconViolet,
            )
          }
        }
      }

      AnimatedContent(
        targetState = phase,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
        contentKey = { it::class },
        label = "video_phase",
        modifier = Modifier.weight(1f),
      ) { state ->
        when (state) {
          is VideoPhase.Empty -> EmptyMediaPrompt(
            title = stringResource(R.string.card_video_title),
            subtitle = stringResource(R.string.card_video_desc),
            formats = stringResource(R.string.card_video_formats),
            cta = stringResource(R.string.card_video_cta),
            onSelect = onPickVideo,
          )

          is VideoPhase.LoadingInfo -> ProcessingMediaState(
            label = stringResource(R.string.card_video_title),
            sublabel = "Reading video metadata…",
          )

          is VideoPhase.Configured -> VideoConfiguredView(
            state = state,
            isWide = isWide,
            onSelectQuality = onSelectQuality,
            onSelectBgColor = onSelectBgColor,
            onPickBgImage = onPickBgImage,
            onStartProcessing = onStartProcessing,
          )

          is VideoPhase.Processing -> VideoProcessingView(
            state = state,
            onCancel = onCancelProcessing,
          )

          is VideoPhase.Complete -> VideoCompleteView(
            state = state,
            onShare = onShare,
            onReset = onReset,
          )
        }
      }
    }
  }
}

@Composable
private fun VideoConfiguredView(
  state: VideoPhase.Configured,
  isWide: Boolean,
  onSelectQuality: (VideoExportQuality) -> Unit,
  onSelectBgColor: (Int) -> Unit,
  onPickBgImage: () -> Unit,
  onStartProcessing: () -> Unit,
) {
  val source = state.source
  val thumb = remember(source.thumbnail) { source.thumbnail?.asImageBitmap() }

  val previewCard: @Composable (Modifier) -> Unit = { mod ->
    GlassCard(modifier = mod, cornerRadius = 24.dp) {
      Column(modifier = Modifier.padding(16.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio((source.width.toFloat() / source.height.toFloat().coerceAtLeast(1f)).coerceIn(0.6f, 1.77f))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E1320)),
          contentAlignment = Alignment.Center,
        ) {
          if (thumb != null) {
            Image(
              bitmap = thumb,
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.Videocam,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.68f),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(10.dp),
          ) {
            Text(
              text = FormatUtils.formatDuration(source.durationMs),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = source.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = InkPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        val meta = buildList {
          if (source.width > 0 && source.height > 0) add("${source.width}×${source.height}")
          add("${source.fps} fps")
          if (source.fileSizeBytes > 0L) add(FormatUtils.formatFileSize(source.fileSizeBytes))
          add(
            if (source.hasAudioTrack) stringResource(R.string.label_audio_preserved)
            else stringResource(R.string.label_no_audio_source),
          )
        }
        Text(
          text = meta.joinToString(" · "),
          style = MaterialTheme.typography.bodySmall,
          color = InkSecondary,
        )
      }
    }
  }

  val controlsCard: @Composable (Modifier) -> Unit = { mod ->
    GlassCard(modifier = mod, cornerRadius = 24.dp) {
      Column(modifier = Modifier.padding(20.dp)) {
        // Honest MP4 transparency note
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = StatusInfoBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = null,
              tint = SiliconBlue,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.label_mp4_notice),
              style = MaterialTheme.typography.bodySmall,
              color = InkPrimary,
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
          text = stringResource(R.string.action_change_bg).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = InkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CuratedVideoSwatches.forEach { swatch ->
            val selected = !state.useCustomBgImage && state.selectedColorArgb == swatch.argb
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) SiliconViolet else BorderHairline,
                  shape = CircleShape,
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(swatch.color)
                .clickable { onSelectBgColor(swatch.argb) }
                .testTag("video_swatch_${swatch.label.lowercase()}"),
            )
          }

          OutlinedButton(
            onClick = onPickBgImage,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
              width = if (state.useCustomBgImage) 1.5.dp else 1.dp,
              color = if (state.useCustomBgImage) SiliconViolet else BorderHairline,
            ),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = if (state.useCustomBgImage) SiliconViolet.copy(alpha = 0.08f) else SurfaceGlassSolid,
              contentColor = if (state.useCustomBgImage) SiliconViolet else InkSecondary,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier.height(48.dp).testTag("video_pick_bg_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = stringResource(R.string.cd_pick_bg_photo),
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_pick_bg_image),
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
          text = stringResource(R.string.label_resolution).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = InkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VideoExportQuality.entries.forEach { quality ->
            val selected = state.quality == quality
            OutlinedButton(
              onClick = { onSelectQuality(quality) },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) SiliconViolet else BorderHairline,
              ),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (selected) SiliconViolet.copy(alpha = 0.08f) else SurfaceGlassSolid,
                contentColor = if (selected) SiliconViolet else InkSecondary,
              ),
              modifier = Modifier.weight(1f).height(48.dp).testTag("video_quality_${quality.name}"),
            ) {
              Text(
                text = quality.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(Brush.linearGradient(listOf(SiliconViolet, SiliconPurple, SiliconPink)))
            .clickable(onClick = onStartProcessing)
            .testTag("export_video_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.MovieFilter,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_export_video),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
            )
          }
        }
      }
    }
  }

  if (isWide) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.Top,
    ) {
      previewCard(Modifier.weight(1.2f))
      controlsCard(Modifier.weight(1f))
    }
  } else {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      previewCard(Modifier.fillMaxWidth())
      controlsCard(Modifier.fillMaxWidth())
    }
  }
}

@Composable
private fun VideoProcessingView(
  state: VideoPhase.Processing,
  onCancel: () -> Unit,
) {
  val p = state.progress
  val percent = (p.fraction.coerceIn(0f, 1f) * 100f).roundToInt()
  val previewImg = remember(p.livePreview) { p.livePreview?.asImageBitmap() }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    GlassCard(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
      cornerRadius = 26.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (previewImg != null) {
          Image(
            bitmap = previewImg,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color(0xFF0E1320)),
          )
          Spacer(modifier = Modifier.height(18.dp))
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (p.isMuxingAudio) {
              stringResource(R.string.label_processing_audio)
            } else {
              stringResource(R.string.label_processing_video)
            },
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
          )
          Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelMedium,
            color = SiliconViolet,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
          progress = { p.fraction.coerceIn(0f, 1f) },
          color = SiliconViolet,
          trackColor = SurfaceContainerSoft,
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "Frame ${p.processedFrames} / ${p.totalFrames}",
          style = MaterialTheme.typography.labelSmall,
          color = InkMuted,
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
          onClick = onCancel,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, BorderHairline),
          modifier = Modifier.height(48.dp).testTag("cancel_video_button"),
        ) {
          Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.labelLarge,
            color = InkPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun VideoCompleteView(
  state: VideoPhase.Complete,
  onShare: (Uri, String, String) -> Unit,
  onReset: () -> Unit,
) {
  val result = state.result
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GlassCard(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      cornerRadius = 26.dp,
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        // Real VideoView player with native play/pause/seek MediaController
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio((result.width.toFloat() / result.height.toFloat().coerceAtLeast(1f)).coerceIn(0.6f, 1.77f))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black),
          contentAlignment = Alignment.Center,
        ) {
          AndroidView(
            factory = { ctx ->
              VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(result.outputUri)
                setOnPreparedListener { mp ->
                  mp.isLooping = true
                  start()
                }
              }
            },
            modifier = Modifier.fillMaxSize(),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = StatusSuccessBg,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.CheckCircle,
              contentDescription = null,
              tint = StatusSuccess,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = stringResource(R.string.label_saved_video),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = StatusSuccess,
              )
              val details = buildList {
                add("${result.width}×${result.height}")
                add("${result.fps} fps")
                add(FormatUtils.formatFileSize(result.fileSizeBytes))
                if (result.audioPreserved) add("Audio preserved")
              }
              Text(
                text = details.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .clip(RoundedCornerShape(25.dp))
              .background(Brush.linearGradient(listOf(SiliconBlue, SiliconViolet)))
              .clickable { onShare(result.outputUri, "video/mp4", result.fileName) }
              .testTag("share_video_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.action_share),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
            }
          }

          OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(25.dp),
            border = BorderStroke(1.dp, BorderHairline),
            modifier = Modifier.height(50.dp).testTag("video_another_button"),
          ) {
            Text(
              text = stringResource(R.string.action_new_file),
              style = MaterialTheme.typography.labelLarge,
              color = InkPrimary,
            )
          }
        }
      }
    }
  }
}
