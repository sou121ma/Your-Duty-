package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DutyLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SoftIceBlue,
    onPrimaryContainer = DeepNavyBlue,
    secondary = VibrantSkyBlue,
    onSecondary = PureWhite,
    secondaryContainer = ColorTokens.LightSkyContainer,
    onSecondaryContainer = DeepNavyBlue,
    tertiary = EmeraldGreen,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldGreen,
    background = PaleBlueSurface,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SoftIceBlue,
    onSurfaceVariant = MutedSlate,
    outline = SoftBorderBlue,
    outlineVariant = ColorTokens.SubtleOutline,
    error = CrimsonDue,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonDue
)

private object ColorTokens {
    val LightSkyContainer = androidx.compose.ui.graphics.Color(0xFFDFEEFF)
    val SubtleOutline = androidx.compose.ui.graphics.Color(0xFFE3ECF8)
}

private val DutyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YourDutyListTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DutyLightColorScheme,
        typography = Typography,
        shapes = DutyShapes,
        content = content
    )
}
