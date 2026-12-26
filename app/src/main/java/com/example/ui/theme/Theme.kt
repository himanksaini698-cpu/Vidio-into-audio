package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SiliconLightColorScheme = lightColorScheme(
  primary = SiliconBlue,
  onPrimary = SurfaceGlassSolid,
  primaryContainer = Color(0xFFE6F0FF),
  onPrimaryContainer = Color(0xFF0B3C91),
  secondary = SiliconViolet,
  onSecondary = SurfaceGlassSolid,
  secondaryContainer = Color(0xFFF0EBFF),
  onSecondaryContainer = Color(0xFF3E1899),
  tertiary = SiliconCyan,
  onTertiary = SurfaceGlassSolid,
  tertiaryContainer = Color(0xFFE2F9FD),
  onTertiaryContainer = Color(0xFF005568),
  background = CanvasLight,
  onBackground = InkPrimary,
  surface = CanvasLight,
  onSurface = InkPrimary,
  surfaceVariant = SurfaceContainerSoft,
  onSurfaceVariant = InkSecondary,
  surfaceContainerLowest = SurfaceGlassSolid,
  surfaceContainerLow = SurfaceGlassWhite,
  surfaceContainer = SurfaceContainerSoft,
  surfaceContainerHigh = SurfaceContainerMid,
  surfaceContainerHighest = BorderHairline,
  outline = BorderStrong,
  outlineVariant = BorderHairline,
  error = StatusError,
  onError = SurfaceGlassSolid,
  errorContainer = StatusErrorBg,
  onErrorContainer = StatusError,
)

private val SiliconShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SiliconBgTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SiliconLightColorScheme,
    typography = SiliconTypography,
    shapes = SiliconShapes,
    content = content,
  )
}
