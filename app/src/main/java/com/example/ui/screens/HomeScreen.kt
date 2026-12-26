package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SiliconBlue
import com.example.ui.theme.SiliconCyan
import com.example.ui.theme.SiliconPink
import com.example.ui.theme.SiliconPurple
import com.example.ui.theme.SiliconViolet
import com.example.ui.theme.SurfaceContainerSoft
import com.example.ui.theme.SurfaceGlassSolid

@Composable
fun HomeScreen(
  onSelectImage: () -> Unit,
  onBrowseImage: () -> Unit,
  onSelectVideo: () -> Unit,
  onBrowseVideo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isWide = maxWidth >= 680.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 980.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = if (isWide) 36.dp else 20.dp, vertical = if (isWide) 36.dp else 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(if (isWide) 24.dp else 12.dp))

      // Elegant hero headline with subtle Silicon gradient accent on the second line
      Text(
        text = stringResource(R.string.hero_heading),
        style = (if (isWide) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displayMedium)
          .copy(
            brush = Brush.linearGradient(
              colors = listOf(InkPrimary, SiliconBlue, SiliconViolet),
            ),
          ),
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = stringResource(R.string.hero_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = InkSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 520.dp),
      )

      Spacer(modifier = Modifier.height(if (isWide) 42.dp else 28.dp))

      // Two interactive glassmorphic upload cards
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          UploadFeatureCard(
            title = stringResource(R.string.card_image_title),
            description = stringResource(R.string.card_image_desc),
            formats = stringResource(R.string.card_image_formats),
            ctaLabel = stringResource(R.string.card_image_cta),
            icon = Icons.Outlined.AutoFixHigh,
            gradientColors = listOf(SiliconBlue, SiliconCyan),
            onClick = onSelectImage,
            onBrowse = onBrowseImage,
            cardTag = "image_upload_card",
            modifier = Modifier.weight(1f),
          )
          UploadFeatureCard(
            title = stringResource(R.string.card_video_title),
            description = stringResource(R.string.card_video_desc),
            formats = stringResource(R.string.card_video_formats),
            ctaLabel = stringResource(R.string.card_video_cta),
            icon = Icons.Outlined.MovieFilter,
            gradientColors = listOf(SiliconViolet, SiliconPurple, SiliconPink),
            onClick = onSelectVideo,
            onBrowse = onBrowseVideo,
            cardTag = "video_upload_card",
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          UploadFeatureCard(
            title = stringResource(R.string.card_image_title),
            description = stringResource(R.string.card_image_desc),
            formats = stringResource(R.string.card_image_formats),
            ctaLabel = stringResource(R.string.card_image_cta),
            icon = Icons.Outlined.AutoFixHigh,
            gradientColors = listOf(SiliconBlue, SiliconCyan),
            onClick = onSelectImage,
            onBrowse = onBrowseImage,
            cardTag = "image_upload_card",
            modifier = Modifier.fillMaxWidth(),
          )
          UploadFeatureCard(
            title = stringResource(R.string.card_video_title),
            description = stringResource(R.string.card_video_desc),
            formats = stringResource(R.string.card_video_formats),
            ctaLabel = stringResource(R.string.card_video_cta),
            icon = Icons.Outlined.MovieFilter,
            gradientColors = listOf(SiliconViolet, SiliconPurple, SiliconPink),
            onClick = onSelectVideo,
            onBrowse = onBrowseVideo,
            cardTag = "video_upload_card",
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Minimal privacy-first badge
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceGlassSolid.copy(alpha = 0.72f),
        modifier = Modifier.border(1.dp, BorderHairline, RoundedCornerShape(20.dp)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.VerifiedUser,
            contentDescription = null,
            tint = SiliconBlue,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.label_privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun UploadFeatureCard(
  title: String,
  description: String,
  formats: String,
  ctaLabel: String,
  icon: ImageVector,
  gradientColors: List<Color>,
  onClick: () -> Unit,
  onBrowse: () -> Unit,
  cardTag: String,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.985f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "card_press",
  )

  GlassCard(
    modifier = modifier.scale(scale),
    cornerRadius = 26.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .background(
          Brush.linearGradient(
            colors = listOf(
              gradientColors.first().copy(alpha = 0.08f),
              gradientColors.last().copy(alpha = 0.04f),
              Color.Transparent,
            ),
          ),
        )
        .padding(24.dp)
        .testTag(cardTag),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier.size(58.dp),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedAiOrb(size = 58.dp, isProcessing = false)
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = SurfaceContainerSoft,
        ) {
          Text(
            text = formats,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(
          letterSpacing = 0.9.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = InkPrimary,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary,
      )

      Spacer(modifier = Modifier.height(22.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp)
            .testTag("${cardTag}_cta"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = ctaLabel,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        TextButton(
          onClick = onBrowse,
          modifier = Modifier
            .height(48.dp)
            .testTag("${cardTag}_browse"),
        ) {
          Icon(
            imageVector = Icons.Outlined.FolderOpen,
            contentDescription = null,
            tint = InkSecondary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_browse_files),
            style = MaterialTheme.typography.labelLarge,
            color = InkSecondary,
          )
        }
      }
    }
  }
}
