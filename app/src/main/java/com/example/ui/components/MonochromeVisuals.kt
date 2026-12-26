package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.FormatUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ExtractBrandMark(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onBackground,
) {
  Canvas(modifier = modifier.size(26.dp)) {
    val w = size.width
    val h = size.height

    // Crisp play triangle on the left
    val triangle = Path().apply {
      moveTo(w * 0.08f, h * 0.22f)
      lineTo(w * 0.48f, h * 0.50f)
      lineTo(w * 0.08f, h * 0.78f)
      close()
    }
    drawPath(triangle, color = color)

    // Three straight vertical waveform bars on the right
    val barWidth = w * 0.095f
    val gap = w * 0.075f
    val startX = w * 0.56f
    val heights = floatArrayOf(0.58f, 0.84f, 0.42f)

    heights.forEachIndexed { i, fraction ->
      val barH = h * fraction
      val x = startX + i * (barWidth + gap)
      val y = (h - barH) / 2f
      drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(barWidth, barH),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}

@Composable
fun IdleWaveformEmblem(
  modifier: Modifier = Modifier,
  isActive: Boolean = false,
) {
  val primary = MaterialTheme.colorScheme.onBackground
  val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.24f)
  val transition = rememberInfiniteTransition(label = "idle_wave")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isActive) 1100 else 3200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "wave_phase",
  )

  Canvas(modifier = modifier.height(52.dp).width(160.dp)) {
    val barCount = 19
    val totalW = size.width
    val totalH = size.height
    val step = totalW / barCount
    val barW = (step * 0.36f).coerceAtLeast(2.dp.toPx())

    for (i in 0 until barCount) {
      val normalizedX = (i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
      val envelope = (1f - normalizedX * normalizedX * 0.82f).coerceIn(0.18f, 1f)
      val wave = 0.5f + 0.5f * sin(phase + i * 0.55f)
      val minFrac = if (isActive) 0.22f else 0.14f
      val heightFrac = (minFrac + wave * (if (isActive) 0.72f else 0.56f)) * envelope
      val barH = totalH * heightFrac
      val x = i * step + (step - barW) / 2f
      val y = (totalH - barH) / 2f
      val tint = if (abs(normalizedX) < 0.52f) primary else muted
      drawRoundRect(
        color = tint,
        topLeft = Offset(x, y),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
      )
    }
  }
}

@Composable
fun ConversionProgressBars(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.onBackground
  val track = MaterialTheme.colorScheme.outline
  val transition = rememberInfiniteTransition(label = "convert_pulse")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "convert_phase",
  )

  val profile = remember {
    floatArrayOf(
      0.26f, 0.38f, 0.54f, 0.34f, 0.68f, 0.86f, 0.50f, 0.72f,
      0.92f, 0.60f, 0.42f, 0.78f, 0.96f, 0.64f, 0.48f, 0.82f,
      0.70f, 0.40f, 0.88f, 0.58f, 0.76f, 0.90f, 0.52f, 0.66f,
      0.36f, 0.54f, 0.38f, 0.24f,
    )
  }

  Canvas(modifier = modifier.fillMaxWidth().height(72.dp)) {
    val barCount = profile.size
    val step = size.width / barCount
    val barW = (step * 0.44f).coerceAtLeast(2.5.dp.toPx())
    val filledCount = (progress.coerceIn(0f, 1f) * barCount)

    for (i in 0 until barCount) {
      val distanceToHead = abs(i - filledCount)
      val headBoost = if (distanceToHead < 2.5f) {
        (0.18f * (1f - distanceToHead / 2.5f) * (0.5f + 0.5f * sin(phase + i * 0.8f)))
      } else {
        0f
      }
      val baseFrac = profile[i]
      val frac = (baseFrac + headBoost).coerceIn(0.16f, 1f)
      val barH = size.height * frac
      val x = i * step + (step - barW) / 2f
      val y = (size.height - barH) / 2f
      val barColor = if (i <= filledCount) primary else track
      drawRoundRect(
        color = barColor,
        topLeft = Offset(x, y),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
      )
    }
  }
}

@Composable
fun CompletionCheckMark(modifier: Modifier = Modifier) {
  val strokeColor = MaterialTheme.colorScheme.onPrimary
  val fillColor = MaterialTheme.colorScheme.primary
  val scaleAnim = remember { Animatable(0.6f) }
  val checkProgress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    scaleAnim.animateTo(
      targetValue = 1f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
      ),
    )
  }
  LaunchedEffect(Unit) {
    checkProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 360, delayMillis = 120, easing = FastOutSlowInEasing),
    )
  }

  Canvas(modifier = modifier.size(64.dp)) {
    val radius = (size.minDimension / 2f) * scaleAnim.value
    drawCircle(color = fillColor, radius = radius)

    val p = checkProgress.value
    if (p > 0f) {
      val start = Offset(size.width * 0.30f, size.height * 0.51f)
      val mid = Offset(size.width * 0.44f, size.height * 0.65f)
      val end = Offset(size.width * 0.71f, size.height * 0.37f)

      val path = Path().apply {
        moveTo(start.x, start.y)
        if (p <= 0.42f) {
          val t = p / 0.42f
          lineTo(start.x + (mid.x - start.x) * t, start.y + (mid.y - start.y) * t)
        } else {
          lineTo(mid.x, mid.y)
          val t = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
          lineTo(mid.x + (end.x - mid.x) * t, mid.y + (end.y - mid.y) * t)
        }
      }
      drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(
          width = 3.5.dp.toPx(),
          cap = StrokeCap.Round,
          join = StrokeJoin.Round,
        ),
      )
    }
  }
}

@Composable
fun <T> MonochromeSegmentedControl(
  items: List<T>,
  selectedItem: T,
  onSelect: (T) -> Unit,
  label: (T) -> String,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "segment",
) {
  val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
  val containerColor = MaterialTheme.colorScheme.surfaceContainer
  val indicatorColor = MaterialTheme.colorScheme.primary
  val activeText = MaterialTheme.colorScheme.onPrimary
  val inactiveText = MaterialTheme.colorScheme.onSurfaceVariant

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(containerColor)
      .padding(4.dp),
  ) {
    val segmentWidth = maxWidth / items.size
    val indicatorOffset by animateDpAsState(
      targetValue = segmentWidth * selectedIndex,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
      ),
      label = "segment_slide",
    )

    // Sliding monochrome indicator
    Box(
      modifier = Modifier
        .offset(x = indicatorOffset)
        .width(segmentWidth)
        .fillMaxHeight()
        .clip(RoundedCornerShape(10.dp))
        .background(indicatorColor),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      items.forEachIndexed { index, item ->
        val isSelected = index == selectedIndex
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .testTag("${testTagPrefix}_$index")
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelect(item) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label(item),
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) activeText else inactiveText,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun InlineAudioPlayer(
  isPlaying: Boolean,
  positionMs: Long,
  durationMs: Long,
  onTogglePlay: () -> Unit,
  onSeek: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val safeDuration = durationMs.coerceAtLeast(1L)
  val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = onTogglePlay,
          modifier = Modifier
            .size(48.dp)
            .testTag("player_play_pause_button"),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = stringResource(R.string.cd_play_pause),
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Slider(
            value = progress,
            onValueChange = { frac ->
              onSeek((frac * safeDuration).toLong())
            },
            colors = SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
              inactiveTrackColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(28.dp)
              .testTag("player_seek_slider"),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = FormatUtils.formatDuration(positionMs),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = FormatUtils.formatDuration(durationMs),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
