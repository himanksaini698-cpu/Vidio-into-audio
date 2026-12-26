package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AudioFormat
import com.example.domain.AudioQuality
import com.example.domain.ConversionStage
import com.example.domain.FormatUtils
import com.example.media.PlaybackState
import com.example.ui.ConverterPhase
import com.example.ui.components.CompletionCheckMark
import com.example.ui.components.ConversionProgressBars
import com.example.ui.components.IdleWaveformEmblem
import com.example.ui.components.InlineAudioPlayer
import com.example.ui.components.MonochromeSegmentedControl
import kotlin.math.roundToInt

@Composable
fun ConvertScreen(
  phase: ConverterPhase,
  playbackState: PlaybackState,
  onPickVideo: () -> Unit,
  onBrowseFiles: () -> Unit,
  onClearVideo: () -> Unit,
  onOutputNameChange: (String) -> Unit,
  onFormatChange: (AudioFormat) -> Unit,
  onQualityChange: (AudioQuality) -> Unit,
  onTrimRangeChange: (Long, Long) -> Unit,
  onResetTrim: () -> Unit,
  onStartConversion: () -> Unit,
  onCancelConversion: () -> Unit,
  onTogglePlay: (android.net.Uri) -> Unit,
  onSeek: (android.net.Uri, Long) -> Unit,
  onShareResult: (android.net.Uri, String, String) -> Unit,
  onOpenResult: (android.net.Uri, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    AnimatedContent(
      targetState = phase,
      transitionSpec = {
        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
          slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 20 }) togetherWith
          (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 24 })
      },
      contentKey = { it::class },
      label = "converter_phase_transition",
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 620.dp),
    ) { state ->
      when (state) {
        is ConverterPhase.Idle -> IdleView(
          onPickVideo = onPickVideo,
          onBrowseFiles = onBrowseFiles,
        )

        is ConverterPhase.LoadingVideo -> LoadingView()

        is ConverterPhase.Ready -> ReadyView(
          state = state,
          onPickVideo = onPickVideo,
          onClearVideo = onClearVideo,
          onOutputNameChange = onOutputNameChange,
          onFormatChange = onFormatChange,
          onQualityChange = onQualityChange,
          onTrimRangeChange = onTrimRangeChange,
          onResetTrim = onResetTrim,
          onStartConversion = onStartConversion,
        )

        is ConverterPhase.Converting -> ConvertingView(
          state = state,
          onCancel = onCancelConversion,
        )

        is ConverterPhase.Complete -> CompleteView(
          state = state,
          playbackState = playbackState,
          onTogglePlay = onTogglePlay,
          onSeek = onSeek,
          onShare = onShareResult,
          onOpen = onOpenResult,
          onConvertAnother = onClearVideo,
        )
      }
    }
  }
}

@Composable
private fun IdleView(
  onPickVideo: () -> Unit,
  onBrowseFiles: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(modifier = Modifier.height(16.dp))

    // Calm centered studio hero inspired by modern monochrome AI interfaces
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      IdleWaveformEmblem(isActive = false)

      Spacer(modifier = Modifier.height(28.dp))

      Text(
        text = stringResource(R.string.hero_title),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = stringResource(R.string.hero_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 320.dp),
      )

      Spacer(modifier = Modifier.height(40.dp))

      // Clean Gemini-inspired floating command bar for instant action
      Surface(
        onClick = onPickVideo,
        modifier = Modifier
          .fillMaxWidth()
          .height(68.dp)
          .testTag("select_video_bar"),
        shape = RoundedCornerShape(34.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_select_video),
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Spacer(modifier = Modifier.width(14.dp))

          Text(
            text = stringResource(R.string.action_select_video),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )

          IconButton(
            onClick = onBrowseFiles,
            modifier = Modifier.testTag("browse_files_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.FolderOpen,
              contentDescription = stringResource(R.string.cd_browse_files),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    // Understated monochrome spec line
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SpecLabel(text = stringResource(R.string.chip_formats))
      DotDivider()
      SpecLabel(text = stringResource(R.string.chip_on_device))
      DotDivider()
      SpecLabel(text = stringResource(R.string.chip_free))
    }
  }
}

@Composable
private fun SpecLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun DotDivider() {
  Text(
    text = "·",
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.outline,
    modifier = Modifier.padding(horizontal = 10.dp),
  )
}

@Composable
private fun LoadingView() {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      IdleWaveformEmblem(isActive = true)
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = stringResource(R.string.picker_loading),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ReadyView(
  state: ConverterPhase.Ready,
  onPickVideo: () -> Unit,
  onClearVideo: () -> Unit,
  onOutputNameChange: (String) -> Unit,
  onFormatChange: (AudioFormat) -> Unit,
  onQualityChange: (AudioQuality) -> Unit,
  onTrimRangeChange: (Long, Long) -> Unit,
  onResetTrim: () -> Unit,
  onStartConversion: () -> Unit,
) {
  val focusManager = LocalFocusManager.current
  val scrollState = rememberScrollState()
  val video = state.video
  val grayscaleFilter = remember {
    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
  }

  val isTrimmed = state.trimStartMs > 250L || (video.durationMs > 0L && state.trimEndMs < video.durationMs - 250L)
  val trimmedDurationMs = (state.trimEndMs - state.trimStartMs).coerceAtLeast(0L)
  val estimatedSizeBytes = remember(
    trimmedDurationMs,
    state.format,
    state.quality,
    video.audioBitrateKbps,
    video.audioSampleRate,
    video.audioChannelCount,
  ) {
    FormatUtils.estimateOutputSizeBytes(
      durationMs = trimmedDurationMs,
      format = state.format,
      quality = state.quality,
      sourceAudioBitrateKbps = video.audioBitrateKbps,
      sampleRate = video.audioSampleRate,
      channels = video.audioChannelCount,
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(scrollState)
      .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    // 1. Source Video Card (monochrome desaturated thumbnail)
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(width = 88.dp, height = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
          contentAlignment = Alignment.Center,
        ) {
          if (video.thumbnail != null) {
            Image(
              bitmap = video.thumbnail.asImageBitmap(),
              contentDescription = stringResource(R.string.cd_video_thumbnail),
              contentScale = ContentScale.Crop,
              colorFilter = grayscaleFilter,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.Videocam,
              contentDescription = stringResource(R.string.cd_video_thumbnail),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(24.dp),
            )
          }
          if (video.durationMs > 0L) {
            Surface(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp),
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.86f),
            ) {
              Text(
                text = FormatUtils.formatDuration(video.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_source).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = video.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          val metaParts = buildList {
            if (video.width > 0 && video.height > 0) add("${video.width}×${video.height}")
            if (video.fileSizeBytes > 0L) add(FormatUtils.formatFileSize(video.fileSizeBytes))
            if (video.audioSampleRate > 0) add(FormatUtils.formatSampleRate(video.audioSampleRate))
          }
          Text(
            text = metaParts.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onClearVideo,
          modifier = Modifier.testTag("clear_video_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_clear_video),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 6.dp),
      horizontalArrangement = Arrangement.End,
    ) {
      TextButton(
        onClick = onPickVideo,
        modifier = Modifier.testTag("change_video_button"),
      ) {
        Text(
          text = stringResource(R.string.action_change_video),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Spacer(modifier = Modifier.height(20.dp))

    // 2. Output Format selector
    SectionHeader(
      title = stringResource(R.string.label_format),
      trailing = state.format.shortSpec,
    )
    Spacer(modifier = Modifier.height(10.dp))
    MonochromeSegmentedControl(
      items = AudioFormat.entries,
      selectedItem = state.format,
      onSelect = onFormatChange,
      label = { it.label },
      testTagPrefix = "format_segment",
    )

    Spacer(modifier = Modifier.height(20.dp))

    // 3. Quality selector (smooth reveal for M4A vs spec readout for WAV)
    AnimatedContent(
      targetState = state.format,
      transitionSpec = {
        (fadeIn(tween(180)) + expandVertically(tween(200))) togetherWith
          (fadeOut(tween(120)) + shrinkVertically(tween(160)))
      },
      label = "quality_format_switch",
    ) { format ->
      Column {
        if (format == AudioFormat.M4A) {
          SectionHeader(
            title = stringResource(R.string.label_quality),
            trailing = state.quality.subtitle,
          )
          Spacer(modifier = Modifier.height(10.dp))
          MonochromeSegmentedControl(
            items = AudioQuality.entries,
            selectedItem = state.quality,
            onSelect = onQualityChange,
            label = { it.label },
            testTagPrefix = "quality_segment",
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.label_copy_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.label_pcm_spec),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.weight(1f))
              Text(
                text = FormatUtils.formatSampleRate(video.audioSampleRate),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 4. Trim Range (only shown when duration is valid > 1s)
    if (video.durationMs > 1_000L) {
      Spacer(modifier = Modifier.height(22.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.ContentCut,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.label_trim).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AnimatedVisibility(visible = isTrimmed) {
          TextButton(
            onClick = onResetTrim,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.testTag("reset_trim_button"),
          ) {
            Text(
              text = stringResource(R.string.action_reset_trim),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      RangeSlider(
        value = state.trimStartMs.toFloat()..state.trimEndMs.toFloat(),
        valueRange = 0f..video.durationMs.toFloat(),
        onValueChange = { range ->
          onTrimRangeChange(range.start.toLong(), range.endInclusive.toLong())
        },
        colors = SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
          inactiveTrackColor = MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("trim_range_slider"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = FormatUtils.formatDuration(state.trimStartMs),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = FormatUtils.formatDuration(trimmedDurationMs),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = FormatUtils.formatDuration(state.trimEndMs),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Spacer(modifier = Modifier.height(22.dp))

    // 5. Output filename input
    SectionHeader(
      title = stringResource(R.string.label_filename),
      trailing = if (estimatedSizeBytes > 0L) "≈ ${FormatUtils.formatFileSize(estimatedSizeBytes)}" else "",
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = state.outputName,
      onValueChange = onOutputNameChange,
      singleLine = true,
      suffix = {
        Text(
          text = ".${state.format.extension}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        cursorColor = MaterialTheme.colorScheme.primary,
      ),
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("output_filename_input"),
    )

    Spacer(modifier = Modifier.height(28.dp))

    // 6. Primary Extract Button (bold pure monochrome inverted bar)
    Button(
      onClick = {
        focusManager.clearFocus()
        onStartConversion()
      },
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .testTag("extract_audio_button"),
      shape = RoundedCornerShape(28.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    ) {
      Text(
        text = stringResource(R.string.action_extract),
        style = MaterialTheme.typography.titleMedium,
      )
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun SectionHeader(
  title: String,
  trailing: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (trailing.isNotEmpty()) {
      Text(
        text = trailing,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ConvertingView(
  state: ConverterPhase.Converting,
  onCancel: () -> Unit,
) {
  val animatedFraction by animateFloatAsState(
    targetValue = state.progress.fraction.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
    label = "progress_smooth",
  )
  val percent = (animatedFraction * 100f).roundToInt().coerceIn(0, 100)

  val stageLabelRes = when (state.progress.stage) {
    ConversionStage.PREPARING -> R.string.stage_preparing
    ConversionStage.COPYING -> R.string.stage_copying
    ConversionStage.DECODING -> R.string.stage_decoding
    ConversionStage.ENCODING -> R.string.stage_encoding
    ConversionStage.FINALIZING -> R.string.stage_finalizing
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = "$percent%",
      style = MaterialTheme.typography.displayMedium.copy(
        fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
      ),
      color = MaterialTheme.colorScheme.onBackground,
    )

    Spacer(modifier = Modifier.height(28.dp))

    ConversionProgressBars(
      progress = animatedFraction,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(28.dp))

    Text(
      text = stringResource(stageLabelRes),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = state.videoName,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(36.dp))

    OutlinedButton(
      onClick = onCancel,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier
        .height(48.dp)
        .testTag("cancel_conversion_button"),
    ) {
      Text(
        text = stringResource(R.string.action_cancel),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }
  }
}

@Composable
private fun CompleteView(
  state: ConverterPhase.Complete,
  playbackState: PlaybackState,
  onTogglePlay: (android.net.Uri) -> Unit,
  onSeek: (android.net.Uri, Long) -> Unit,
  onShare: (android.net.Uri, String, String) -> Unit,
  onOpen: (android.net.Uri, String) -> Unit,
  onConvertAnother: () -> Unit,
) {
  val result = state.result
  val isThisActive = playbackState.activeUri == result.outputUri
  val displayPosition = if (isThisActive) playbackState.positionMs else 0L
  val displayDuration = if (isThisActive && playbackState.durationMs > 0L) {
    playbackState.durationMs
  } else {
    result.durationMs
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    CompletionCheckMark()

    Spacer(modifier = Modifier.height(22.dp))

    Text(
      text = stringResource(R.string.label_conversion_complete),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = result.fileName,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(10.dp))

    val specs = buildList {
      add(result.format.label)
      if (result.format == AudioFormat.M4A && result.bitrateKbps > 0) {
        add("${result.bitrateKbps} kbps")
      } else if (result.sampleRate > 0) {
        add(FormatUtils.formatSampleRate(result.sampleRate))
      }
      add(FormatUtils.formatFileSize(result.fileSizeBytes))
      add(FormatUtils.formatDuration(result.durationMs))
    }

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
      Text(
        text = specs.joinToString(" · "),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }

    Spacer(modifier = Modifier.height(28.dp))

    InlineAudioPlayer(
      isPlaying = isThisActive && playbackState.isPlaying,
      positionMs = displayPosition,
      durationMs = displayDuration,
      onTogglePlay = { onTogglePlay(result.outputUri) },
      onSeek = { pos -> onSeek(result.outputUri, pos) },
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = stringResource(
        if (result.savedToPublicMusic) R.string.label_saved_location else R.string.label_saved_app_location,
      ),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(28.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Button(
        onClick = { onShare(result.outputUri, result.format.mimeType, result.fileName) },
        modifier = Modifier
          .weight(1f)
          .height(52.dp)
          .testTag("result_share_button"),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_share),
          style = MaterialTheme.typography.labelLarge,
        )
      }

      OutlinedButton(
        onClick = { onOpen(result.outputUri, result.format.mimeType) },
        modifier = Modifier
          .weight(1f)
          .height(52.dp)
          .testTag("result_open_button"),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_open),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    TextButton(
      onClick = onConvertAnother,
      modifier = Modifier
        .height(48.dp)
        .testTag("convert_another_button"),
    ) {
      Text(
        text = stringResource(R.string.action_convert_another),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
