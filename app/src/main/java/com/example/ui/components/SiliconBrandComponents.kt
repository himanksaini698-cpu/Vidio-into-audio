package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BorderGlassHighlight
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CanvasLight
import com.example.ui.theme.CheckerDark
import com.example.ui.theme.CheckerLight
import com.example.ui.theme.GlowBlue
import com.example.ui.theme.GlowCyan
import com.example.ui.theme.GlowPink
import com.example.ui.theme.GlowViolet
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.SiliconBlue
import com.example.ui.theme.SiliconCyan
import com.example.ui.theme.SiliconPink
import com.example.ui.theme.SiliconPurple
import com.example.ui.theme.SiliconViolet
import com.example.ui.theme.SurfaceGlassSolid
import com.example.ui.theme.SurfaceGlassWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ambient animated blue/cyan/violet/pink mesh gradient canvas inspired by Gemini.
 */
@Composable
fun AmbientMeshBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "mesh_bg")
  val angle by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 18000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "mesh_angle",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(CanvasLight)
      .drawBehind {
        val w = size.width
        val h = size.height
        val rLarge = maxOf(w, h) * 0.56f

        val c1 = Offset(
          x = w * 0.16f + cos(angle) * w * 0.06f,
          y = h * 0.10f + sin(angle) * h * 0.05f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(GlowBlue, Color.Transparent),
            center = c1,
            radius = rLarge,
          ),
          radius = rLarge,
          center = c1,
        )

        val c2 = Offset(
          x = w * 0.88f + sin(angle * 0.9f) * w * 0.05f,
          y = h * 0.22f + cos(angle) * h * 0.06f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(GlowCyan, Color.Transparent),
            center = c2,
            radius = rLarge * 0.88f,
          ),
          radius = rLarge * 0.88f,
          center = c2,
        )

        val c3 = Offset(
          x = w * 0.80f + cos(angle * 0.7f) * w * 0.06f,
          y = h * 0.86f + sin(angle * 0.8f) * h * 0.05f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(GlowViolet, Color.Transparent),
            center = c3,
            radius = rLarge * 0.95f,
          ),
          radius = rLarge * 0.95f,
          center = c3,
        )

        val c4 = Offset(
          x = w * 0.12f + sin(angle * 0.6f) * w * 0.05f,
          y = h * 0.82f + cos(angle * 0.7f) * h * 0.05f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(GlowPink, Color.Transparent),
            center = c4,
            radius = rLarge * 0.78f,
          ),
          radius = rLarge * 0.78f,
          center = c4,
        )
      },
  ) {
    content()
  }
}

/**
 * Small, compact, elegant animated SILICON BG logo with sweeping gradient shimmer.
 */
@Composable
fun SiliconBgLogo(
  modifier: Modifier = Modifier,
  showText: Boolean = true,
  iconSize: Dp = 32.dp,
) {
  val transition = rememberInfiniteTransition(label = "logo_sweep")
  val sweep by transition.animateFloat(
    initialValue = -0.4f,
    targetValue = 1.4f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "sweep_progress",
  )

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(iconSize)
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(10.dp),
          ambientColor = SiliconBlue.copy(alpha = 0.25f),
          spotColor = SiliconViolet.copy(alpha = 0.25f),
        )
        .clip(RoundedCornerShape(10.dp)),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Animated diagonal silicon gradient backdrop
        val shift = sweep * w * 0.35f
        val baseBrush = Brush.linearGradient(
          colors = listOf(SiliconBlue, SiliconCyan, SiliconViolet, SiliconPurple),
          start = Offset(-shift, 0f),
          end = Offset(w + shift * 0.5f, h),
        )
        drawRoundRect(
          brush = baseBrush,
          cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
        )

        // Subtle silicon microchip circuit traces
        val traceColor = Color.White.copy(alpha = 0.32f)
        val stroke = w * 0.045f
        drawLine(traceColor, Offset(w * 0.5f, h * 0.06f), Offset(w * 0.5f, h * 0.20f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(traceColor, Offset(w * 0.5f, h * 0.80f), Offset(w * 0.5f, h * 0.94f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(traceColor, Offset(w * 0.06f, h * 0.5f), Offset(w * 0.20f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(traceColor, Offset(w * 0.80f, h * 0.5f), Offset(w * 0.94f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)

        // Center background-removal diamond cutout (solid left half, transparent outlined right half)
        val leftHalf = Path().apply {
          moveTo(w * 0.50f, h * 0.21f)
          lineTo(w * 0.21f, h * 0.50f)
          lineTo(w * 0.50f, h * 0.79f)
          close()
        }
        drawPath(leftHalf, color = Color.White)

        val rightOutline = Path().apply {
          moveTo(w * 0.50f, h * 0.21f)
          lineTo(w * 0.79f, h * 0.50f)
          lineTo(w * 0.50f, h * 0.79f)
        }
        drawPath(
          path = rightOutline,
          color = Color.White.copy(alpha = 0.88f),
          style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
        )

        // Subtle animated light sweep across the icon
        val sweepX = sweep * w
        drawRect(
          brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
            start = Offset(sweepX - w * 0.3f, 0f),
            end = Offset(sweepX + w * 0.3f, h),
          ),
        )
      }
    }

    if (showText) {
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.brand_short),
        style = MaterialTheme.typography.titleLarge.copy(
          letterSpacing = 0.2.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = InkPrimary,
        maxLines = 1,
      )
    }
  }
}

/**
 * Translucent glassmorphic card with subtle inner white highlight border.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val cardModifier = modifier
    .shadow(
      elevation = 10.dp,
      shape = shape,
      ambientColor = SiliconBlue.copy(alpha = 0.07f),
      spotColor = SiliconViolet.copy(alpha = 0.08f),
    )
    .border(
      width = 1.dp,
      brush = Brush.linearGradient(
        colors = listOf(BorderGlassHighlight, BorderHairline.copy(alpha = 0.85f)),
      ),
      shape = shape,
    )

  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = cardModifier,
      shape = shape,
      color = SurfaceGlassWhite,
    ) {
      content()
    }
  } else {
    Surface(
      modifier = cardModifier,
      shape = shape,
      color = SurfaceGlassWhite,
    ) {
      content()
    }
  }
}

/**
 * Signature gradient pill badge / accent button brush.
 */
@Composable
fun siliconGradientBrush(): Brush {
  return remember {
    Brush.linearGradient(
      colors = listOf(SiliconBlue, SiliconCyan, SiliconViolet),
    )
  }
}

@Composable
fun siliconAccentBrush(): Brush {
  return remember {
    Brush.linearGradient(
      colors = listOf(SiliconBlue, SiliconViolet, SiliconPink),
    )
  }
}

/**
 * Crisp transparent checkerboard pattern behind cutout previews.
 */
@Composable
fun CheckerboardBackground(
  modifier: Modifier = Modifier,
  squareSize: Dp = 12.dp,
) {
  Canvas(modifier = modifier) {
    val tile = squareSize.toPx().coerceAtLeast(6f)
    val cols = (size.width / tile).toInt() + 1
    val rows = (size.height / tile).toInt() + 1
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val isLight = (r + c) % 2 == 0
        drawRect(
          color = if (isLight) CheckerLight else CheckerDark,
          topLeft = Offset(c * tile, r * tile),
          size = Size(tile, tile),
        )
      }
    }
  }
}

/**
 * Interactive draggable Original vs Processed comparison canvas over transparency checkerboard.
 */
@Composable
fun BeforeAfterCompareView(
  originalBitmap: ImageBitmap,
  processedBitmap: ImageBitmap,
  splitFraction: Float,
  onSplitChange: (Float) -> Unit,
  backgroundColor: Color?,
  customBackgroundBitmap: ImageBitmap?,
  modifier: Modifier = Modifier,
) {
  val widthPxState = remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .onSizeChanged { widthPxState.floatValue = it.width.toFloat().coerceAtLeast(1f) }
      .pointerInput(Unit) {
        detectHorizontalDragGestures { change, _ ->
          change.consume()
          val next = (change.position.x / widthPxState.floatValue).coerceIn(0.05f, 0.95f)
          onSplitChange(next)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    // 1. Background layer (checkerboard, solid color, or custom image)
    when {
      customBackgroundBitmap != null -> {
        Image(
          bitmap = customBackgroundBitmap,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      backgroundColor != null -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        )
      }
      else -> {
        CheckerboardBackground(modifier = Modifier.fillMaxSize())
      }
    }

    // 2. Processed cutout on right (full frame underneath)
    Image(
      bitmap = processedBitmap,
      contentDescription = stringResource(R.string.cd_image_preview),
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )

    // 3. Original clipped to left side of split curtain
    Canvas(modifier = Modifier.fillMaxSize()) {
      val splitX = size.width * splitFraction.coerceIn(0.02f, 0.98f)
      clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
        // Compute Fit rect manually so original aligns 1:1 with processed cutout
        val srcW = originalBitmap.width.toFloat()
        val srcH = originalBitmap.height.toFloat()
        val scale = minOf(size.width / srcW, size.height / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (size.width - drawW) / 2f
        val top = (size.height - drawH) / 2f
        drawImage(
          image = originalBitmap,
          dstOffset = androidx.compose.ui.unit.IntOffset(left.toInt(), top.toInt()),
          dstSize = androidx.compose.ui.unit.IntSize(drawW.toInt(), drawH.toInt()),
        )
      }

      // Crisp split divider line
      drawLine(
        color = Color.White,
        start = Offset(splitX, 0f),
        end = Offset(splitX, size.height),
        strokeWidth = 2.dp.toPx(),
      )
    }

    // 4. Draggable circular handle knob
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.CenterStart,
    ) {
      val handleOffsetDp = with(androidx.compose.ui.platform.LocalDensity.current) {
        (widthPxState.floatValue * splitFraction).toDp() - 18.dp
      }
      Box(
        modifier = Modifier
          .padding(start = handleOffsetDp.coerceAtLeast(0.dp))
          .size(36.dp)
          .shadow(6.dp, CircleShape)
          .background(SurfaceGlassSolid, CircleShape)
          .border(1.5.dp, BorderHairline, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.CompareArrows,
          contentDescription = stringResource(R.string.cd_compare_slider),
          tint = InkPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Corner labels
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = InkPrimary.copy(alpha = 0.68f),
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(10.dp),
    ) {
      Text(
        text = stringResource(R.string.action_original),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = InkPrimary.copy(alpha = 0.68f),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(10.dp),
    ) {
      Text(
        text = stringResource(R.string.action_processed),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

/**
 * Animated pulsing sparkle/layer emblem shown on the upload cards and processing state.
 */
@Composable
fun AnimatedAiOrb(
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
  isProcessing: Boolean = false,
) {
  val transition = rememberInfiniteTransition(label = "ai_orb")
  val rot by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isProcessing) 1800 else 6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "orb_rot",
  )

  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) / 2f

    // Orbiting gradient ring
    val rad = Math.toRadians(rot.toDouble())
    val sx = cx + (cos(rad) * r).toFloat()
    val sy = cy + (sin(rad) * r).toFloat()
    val ex = cx - (cos(rad) * r).toFloat()
    val ey = cy - (sin(rad) * r).toFloat()

    drawCircle(
      brush = Brush.linearGradient(
        colors = listOf(SiliconBlue, SiliconCyan, SiliconViolet, SiliconPink),
        start = Offset(sx, sy),
        end = Offset(ex, ey),
      ),
      radius = r * 0.90f,
      style = Stroke(width = if (isProcessing) 4.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Round),
    )

    // Soft glowing center
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(SiliconBlue.copy(alpha = 0.20f), SiliconViolet.copy(alpha = 0.08f), Color.Transparent),
      ),
      radius = r * 0.80f,
    )
  }
}
