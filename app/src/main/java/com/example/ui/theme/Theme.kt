package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = BrassGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = NavySecondary,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = PearlSurface,
    onSurface = InkPrimary,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    error = StatusDeclined,
    onError = Color.White,
    errorContainer = StatusDeclinedBg,
    onErrorContainer = StatusDeclined
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGoldPrimary,
    onPrimary = NavyPrimary,
    primaryContainer = DarkNavyContainer,
    onPrimaryContainer = GoldContainer,
    secondary = BrassGold,
    onSecondary = NavyPrimary,
    secondaryContainer = Color(0xFF3E2D08),
    onSecondaryContainer = GoldContainer,
    tertiary = NavyContainer,
    onTertiary = NavyPrimary,
    background = DarkBackground,
    onBackground = IvoryBackground,
    surface = DarkSurface,
    onSurface = IvoryBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB7C3D4),
    outline = DarkOutline,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val AimsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AimsBanquetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AimsTypography,
        shapes = AimsShapes,
        content = content
    )
}
