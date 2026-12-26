package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CashCrawlDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = NavyAbyss,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = TextPrimaryLight,
    secondary = GoldPrimary,
    onSecondary = NavyAbyss,
    secondaryContainer = GoldDeep,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = SkyBluePrimary,
    onTertiary = NavyAbyss,
    tertiaryContainer = SkyBlueDeep,
    onTertiaryContainer = TextPrimaryLight,
    background = NavyAbyss,
    onBackground = TextPrimaryLight,
    surface = NavySurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = NavyBorder,
    error = CoralDanger,
    onError = Color.White,
)

val CashCrawlShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CashCrawlTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CashCrawlDarkColorScheme,
        typography = CashCrawlTypography,
        shapes = CashCrawlShapes,
        content = content,
    )
}
