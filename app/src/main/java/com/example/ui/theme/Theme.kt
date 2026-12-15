package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HardwareDarkColorScheme = darkColorScheme(
    primary = LcdAmber,
    onPrimary = ChassisBlack,
    primaryContainer = ChassisPanel,
    onPrimaryContainer = LcdAmberBright,
    secondary = LcdCyan,
    onSecondary = ChassisBlack,
    secondaryContainer = LcdScreenBg,
    onSecondaryContainer = LcdCyan,
    tertiary = RolandRed,
    onTertiary = TextPrimary,
    background = ChassisBlack,
    onBackground = TextPrimary,
    surface = ChassisGunmetal,
    onSurface = TextPrimary,
    surfaceVariant = ChassisPanel,
    onSurfaceVariant = TextSecondary,
    outline = ChassisBorder,
    outlineVariant = ChassisHighlight,
    error = RolandRed,
    onError = TextPrimary
)

@Composable
fun PaikaraSpdTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HardwareDarkColorScheme,
        typography = SpdTypography,
        content = content
    )
}
