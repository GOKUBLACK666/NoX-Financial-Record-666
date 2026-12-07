package com.nox.financialrecord.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NoxVoidBlack = Color(0xFF050508)
val NoxCharcoalCard = Color(0xFF101018)
val NoxElevatedSurface = Color(0xFF171624)
val NoxBorderPurple = Color(0xFF36235C)

val ElectricPurple = Color(0xFF9D4EDD)
val NeonViolet = Color(0xFFC77DFF)
val DeepViolet = Color(0xFF5A189A)
val SoftLavender = Color(0xFFE0AAFF)

val PositiveEmerald = Color(0xFF2EC4B6)
val AlertCrimson = Color(0xFFFF4D6D)
val TextPrimary = Color(0xFFF8F7FF)
val TextSecondary = Color(0xFFA6A1B8)

private val NoxDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = DeepViolet,
    onPrimaryContainer = SoftLavender,
    secondary = NeonViolet,
    onSecondary = NoxVoidBlack,
    secondaryContainer = NoxElevatedSurface,
    onSecondaryContainer = TextPrimary,
    background = NoxVoidBlack,
    onBackground = TextPrimary,
    surface = NoxCharcoalCard,
    onSurface = TextPrimary,
    surfaceVariant = NoxElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = NoxBorderPurple,
    error = AlertCrimson,
    onError = Color.White
)

@Composable
fun NoXFinancialTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoxDarkColorScheme,
        content = content
    )
}
