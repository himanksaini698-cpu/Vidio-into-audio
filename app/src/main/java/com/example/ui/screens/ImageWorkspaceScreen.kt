package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BackgroundMode
import com.example.domain.CuratedImageSwatches
import com.example.domain.FormatUtils
import com.example.ui.ImagePhase
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.BeforeAfterCompareView
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.siliconGradientBrush
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SiliconBlue
import com.example.ui.theme.SiliconViolet
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.SurfaceContainerSoft
import com.example.ui.theme.SurfaceGlassSolid

@Composable
fun ImageWorkspaceScreen(
  phase: ImagePhase,
  onPickImage: () -> Unit,
  onPickBgImage: () -> Unit,
  onToggleCompare: (Boolean) -> Unit,
  onSplitChange: (Float) -> Unit,
  onSelectBgMode: (BackgroundMode) -> Unit,
  onSelectBgColor: (Int) -> Unit,
  onEdgeFeatherChange: (Float) -> Unit,
  onExport: () -> Unit,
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
      // Top minimal action bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = onBackHome,
          modifier = Modifier.height(48.dp).testTag("image_back_button"),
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

        if (phase is ImagePhase.Ready) {
          TextButton(
            onClick = onPickImage,
            modifier = Modifier.height(48.dp).testTag("image_new_button"),
          ) {
            Text(
              text = stringResource(R.string.action_new_file),
              style = MaterialTheme.typography.labelLarge,
              color = SiliconBlue,
            )
          }
        }
      }

      AnimatedContent(
        targetState = phase,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
        contentKey = { it::class },
        label = "image_phase",
        modifier = Modifier.weight(1f),
      ) { state ->
        when (state) {
          is ImagePhase.Empty -> EmptyMediaPrompt(
            title = stringResource(R.string.card_image_title),
            subtitle = stringResource(R.string.card_image_desc),
            formats = stringResource(R.string.card_image_formats),
            cta = stringResource(R.string.card_image_cta),
            onSelect = onPickImage,
          )

          is ImagePhase.Processing -> ProcessingMediaState(
            label = stringResource(R.string.label_processing_image),
            sublabel = stringResource(R.string.label_processing_image_refine),
          )

          is ImagePhase.Ready -> ImageReadyContent(
            state = state,
            isWide = isWide,
            onToggleCompare = onToggleCompare,
            onSplitChange = onSplitChange,
            onSelectBgMode = onSelectBgMode,
            onSelectBgColor = onSelectBgColor,
            onPickBgImage = onPickBgImage,
            onEdgeFeatherChange = onEdgeFeatherChange,
            onExport = onExport,
            onShare = onShare,
          )
        }
      }
    }
  }
}

@Composable
private fun ImageReadyContent(
  state: ImagePhase.Ready,
  isWide: Boolean,
  onToggleCompare: (Boolean) -> Unit,
  onSplitChange: (Float) -> Unit,
  onSelectBgMode: (BackgroundMode) -> Unit,
  onSelectBgColor: (Int) -> Unit,
  onPickBgImage: () -> Unit,
  onEdgeFeatherChange: (Float) -> Unit,
  onExport: () -> Unit,
  onShare: (Uri, String, String) -> Unit,
) {
  val originalImg = remember(state.work.originalBitmap) { state.work.originalBitmap.asImageBitmap() }
  val cutoutImg = remember(state.refinedCutout) { state.refinedCutout.asImageBitmap() }
  val customBgImg = remember(state.customBgBitmap) { state.customBgBitmap?.asImageBitmap() }
  val solidComposeColor = remember(state.bgMode, state.selectedColorArgb) {
    if (state.bgMode == BackgroundMode.SOLID_COLOR) Color(state.selectedColorArgb) else null
  }
  val activeCustomBg = if (state.bgMode == BackgroundMode.IMAGE) customBgImg else null

  val previewCard: @Composable (Modifier) -> Unit = { mod ->
    GlassCard(modifier = mod, cornerRadius = 24.dp) {
      Column(modifier = Modifier.padding(14.dp)) {
        // Preview header: Compare toggle + real engine & dimensions badge
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(SurfaceContainerSoft)
              .padding(3.dp),
          ) {
            MiniToggleChip(
              label = stringResource(R.string.action_result),
              selected = !state.compareMode,
              onClick = { onToggleCompare(false) },
              testTag = "mode_result_chip",
            )
            MiniToggleChip(
              label = stringResource(R.string.action_compare),
              selected = state.compareMode,
              onClick = { onToggleCompare(true) },
              icon = Icons.Outlined.Compare,
              testTag = "mode_compare_chip",
            )
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = SurfaceContainerSoft,
          ) {
            Text(
              text = "${state.work.width}×${state.work.height} · ${state.work.engineUsed.label}",
              style = MaterialTheme.typography.labelSmall,
              color = InkMuted,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val aspect = (state.work.width.toFloat() / state.work.height.toFloat().coerceAtLeast(1f))
          .coerceIn(0.65f, 1.55f)

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(18.dp)),
          contentAlignment = Alignment.Center,
        ) {
          if (state.compareMode) {
            BeforeAfterCompareView(
              originalBitmap = originalImg,
              processedBitmap = cutoutImg,
              splitFraction = state.splitFraction,
              onSplitChange = onSplitChange,
              backgroundColor = solidComposeColor,
              customBackgroundBitmap = activeCustomBg,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            when {
              activeCustomBg != null -> {
                Image(
                  bitmap = activeCustomBg,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              solidComposeColor != null -> {
                Box(modifier = Modifier.fillMaxSize().background(solidComposeColor))
              }
              else -> {
                CheckerboardBackground(modifier = Modifier.fillMaxSize())
              }
            }
            Image(
              bitmap = cutoutImg,
              contentDescription = stringResource(R.string.cd_image_preview),
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }
  }

  val controlsCard: @Composable (Modifier) -> Unit = { mod ->
    GlassCard(modifier = mod, cornerRadius = 24.dp) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = stringResource(R.string.action_change_bg).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = InkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Background mode row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ModeOptionButton(
            label = stringResource(R.string.label_transparent),
            selected = state.bgMode == BackgroundMode.TRANSPARENT,
            onClick = { onSelectBgMode(BackgroundMode.TRANSPARENT) },
            icon = Icons.Outlined.GridOn,
            modifier = Modifier.weight(1f).testTag("bg_transparent_button"),
          )
          ModeOptionButton(
            label = stringResource(R.string.label_solid_color),
            selected = state.bgMode == BackgroundMode.SOLID_COLOR,
            onClick = { onSelectBgMode(BackgroundMode.SOLID_COLOR) },
            modifier = Modifier.weight(1f).testTag("bg_color_button"),
          )
          ModeOptionButton(
            label = stringResource(R.string.action_pick_bg_image),
            selected = state.bgMode == BackgroundMode.IMAGE,
            onClick = onPickBgImage,
            icon = Icons.Outlined.AddPhotoAlternate,
            modifier = Modifier.weight(1f).testTag("bg_photo_button"),
          )
        }

        // Solid color swatches
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CuratedImageSwatches.forEach { swatch ->
            val selected = state.bgMode == BackgroundMode.SOLID_COLOR && state.selectedColorArgb == swatch.argb
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) SiliconBlue else BorderHairline,
                  shape = CircleShape,
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(swatch.color)
                .clickable { onSelectBgColor(swatch.argb) }
                .testTag("swatch_${swatch.label.lowercase()}"),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Edge feather slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_edge_softness).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
          )
          Text(
            text = "${(state.edgeFeather * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = InkPrimary,
          )
        }
        Slider(
          value = state.edgeFeather,
          onValueChange = onEdgeFeatherChange,
          colors = SliderDefaults.colors(
            thumbColor = SiliconBlue,
            activeTrackColor = SiliconBlue,
            inactiveTrackColor = BorderHairline,
          ),
          modifier = Modifier.fillMaxWidth().testTag("edge_feather_slider"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Primary Download CTA
        val downloadLabel = if (state.bgMode == BackgroundMode.TRANSPARENT) {
          stringResource(R.string.action_download_png)
        } else {
          stringResource(R.string.action_download_image)
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(siliconGradientBrush())
            .clickable(enabled = !state.isExporting, onClick = onExport)
            .testTag("download_image_button"),
          contentAlignment = Alignment.Center,
        ) {
          if (state.isExporting) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(22.dp),
            )
          } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = downloadLabel,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
            }
          }
        }

        // Export success strip + share button
        val exported = state.lastExport
        if (exported != null) {
          Spacer(modifier = Modifier.height(14.dp))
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
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.label_saved_image),
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                  color = StatusSuccess,
                )
                Text(
                  text = "${exported.fileName} · ${FormatUtils.formatFileSize(exported.fileSizeBytes)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = InkSecondary,
                  maxLines = 1,
                )
              }
              IconButton(
                onClick = { onShare(exported.outputUri, "image/png", exported.fileName) },
                modifier = Modifier.testTag("share_image_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Share,
                  contentDescription = stringResource(R.string.cd_share),
                  tint = InkPrimary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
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
      previewCard(Modifier.weight(1.25f))
      controlsCard(Modifier.weight(0.95f))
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
fun EmptyMediaPrompt(
  title: String,
  subtitle: String,
  formats: String,
  cta: String,
  onSelect: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    GlassCard(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
      cornerRadius = 28.dp,
    ) {
      Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(contentAlignment = Alignment.Center) {
          AnimatedAiOrb(size = 72.dp)
          Icon(
            imageVector = Icons.Outlined.AutoFixHigh,
            contentDescription = null,
            tint = SiliconViolet,
            modifier = Modifier.size(28.dp),
          )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = InkPrimary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = InkSecondary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = formats,
          style = MaterialTheme.typography.labelSmall,
          color = InkMuted,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Box(
          modifier = Modifier
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(siliconGradientBrush())
            .clickable(onClick = onSelect)
            .padding(horizontal = 28.dp)
            .testTag("empty_select_media_button"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = cta,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
          )
        }
      }
    }
  }
}

@Composable
fun ProcessingMediaState(
  label: String,
  sublabel: String,
) {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    GlassCard(cornerRadius = 28.dp) {
      Column(
        modifier = Modifier.padding(horizontal = 40.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(contentAlignment = Alignment.Center) {
          AnimatedAiOrb(size = 78.dp, isProcessing = true)
          CircularProgressIndicator(
            color = SiliconBlue,
            strokeWidth = 3.dp,
            modifier = Modifier.size(34.dp),
          )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.titleMedium,
          color = InkPrimary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = sublabel,
          style = MaterialTheme.typography.bodySmall,
          color = InkMuted,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun MiniToggleChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(9.dp),
    color = if (selected) SurfaceGlassSolid else Color.Transparent,
    shadowElevation = if (selected) 2.dp else 0.dp,
    modifier = Modifier.height(48.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) SiliconBlue else InkMuted,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) InkPrimary else InkMuted,
      )
    }
  }
}

@Composable
private fun ModeOptionButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
  modifier: Modifier = Modifier,
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) SiliconBlue else BorderHairline,
    ),
    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
      containerColor = if (selected) SiliconBlue.copy(alpha = 0.08f) else SurfaceGlassSolid,
      contentColor = if (selected) SiliconBlue else InkSecondary,
    ),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
    modifier = modifier.height(48.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
    )
  }
}
