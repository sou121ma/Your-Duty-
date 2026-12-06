package com.soumajit.dutylite.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GreenPrimary = Color(0xFF16803C)
val GreenDark = Color(0xFF0E5A29)
val GreenSoftContainer = Color(0xFFE8F7EE)
val MintBackground = Color(0xFFF6FBF8)
val PureWhite = Color(0xFFFFFFFF)
val SoftGreenBorder = Color(0xFFCEE6D7)

val InkDark = Color(0xFF132219)
val TextMuted = Color(0xFF53665A)
val DangerRed = Color(0xFFC62828)
val DangerContainer = Color(0xFFFDECEC)

val WhatsAppGreen = Color(0xFF1FAF54)
val FacebookBlue = Color(0xFF1877F2)
val InstagramMagenta = Color(0xFFD62976)
val HeartRose = Color(0xFFE11D48)
val HeartContainer = Color(0xFFFFF1F3)
val HeartBorder = Color(0xFFFBCAD3)

private val DutyLiteLightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = PureWhite,
    primaryContainer = GreenSoftContainer,
    onPrimaryContainer = GreenDark,
    secondary = GreenDark,
    onSecondary = PureWhite,
    secondaryContainer = GreenSoftContainer,
    onSecondaryContainer = GreenDark,
    background = MintBackground,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = GreenSoftContainer,
    onSurfaceVariant = TextMuted,
    outline = SoftGreenBorder,
    error = DangerRed,
    onError = PureWhite,
    errorContainer = DangerContainer,
    onErrorContainer = DangerRed
)

@Composable
fun DutyLiteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DutyLiteLightColors,
        content = content
    )
}
