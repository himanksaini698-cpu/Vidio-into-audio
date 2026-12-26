package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MonochromeDarkColorScheme = darkColorScheme(
  primary = PureWhite,
  onPrimary = PureBlack,
  primaryContainer = SlateContainerHigh,
  onPrimaryContainer = PureWhite,
  secondary = FogSecondary,
  onSecondary = PureBlack,
  secondaryContainer = GraphiteContainer,
  onSecondaryContainer = PureWhite,
  tertiary = SilverMuted,
  onTertiary = PureBlack,
  background = ObsidianBg,
  onBackground = PureWhite,
  surface = ObsidianBg,
  onSurface = PureWhite,
  surfaceVariant = CarbonSurface,
  onSurfaceVariant = SilverMuted,
  surfaceContainerLowest = PureBlack,
  surfaceContainerLow = CarbonSurface,
  surfaceContainer = GraphiteContainer,
  surfaceContainerHigh = SlateContainerHigh,
  surfaceContainerHighest = CharcoalOutline,
  outline = CharcoalOutline,
  outlineVariant = AshOutlineSubtle,
  error = PureWhite,
  onError = PureBlack,
  errorContainer = SlateContainerHigh,
  onErrorContainer = PureWhite,
)

private val MonochromeLightColorScheme = lightColorScheme(
  primary = InkBlack,
  onPrimary = CrispWhite,
  primaryContainer = MistContainer,
  onPrimaryContainer = InkBlack,
  secondary = InkSecondary,
  onSecondary = CrispWhite,
  secondaryContainer = ChalkSurface,
  onSecondaryContainer = InkBlack,
  tertiary = ZincMuted,
  onTertiary = CrispWhite,
  background = PaperBg,
  onBackground = InkBlack,
  surface = PaperBg,
  onSurface = InkBlack,
  surfaceVariant = ChalkSurface,
  onSurfaceVariant = ZincMuted,
  surfaceContainerLowest = CrispWhite,
  surfaceContainerLow = ChalkSurface,
  surfaceContainer = MistContainer,
  surfaceContainerHigh = StoneContainerHigh,
  surfaceContainerHighest = HairlineLightStrong,
  outline = HairlineLightStrong,
  outlineVariant = HairlineLight,
  error = InkBlack,
  onError = CrispWhite,
  errorContainer = MistContainer,
  onErrorContainer = InkBlack,
)

private val ExtractShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ExtractTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ExtractTypography,
    shapes = ExtractShapes,
    content = content,
  )
}
