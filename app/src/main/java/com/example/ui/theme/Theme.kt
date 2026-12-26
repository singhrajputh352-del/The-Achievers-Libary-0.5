package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArchiversLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = NavyDeep,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldLightContainer,
    onSecondaryContainer = GoldDeep,
    tertiary = NavySoft,
    onTertiary = Color.White,
    tertiaryContainer = CreamElevated,
    onTertiaryContainer = TextNavy,
    background = CreamBackground,
    onBackground = TextNavy,
    surface = SurfaceWhite,
    onSurface = TextNavy,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = CreamElevated,
    surfaceContainerHigh = Color(0xFFECE5D7),
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = ExpiredCrimson,
    onError = Color.White,
    errorContainer = ExpiredCrimsonContainer,
    onErrorContainer = ExpiredCrimson
)

val ArchiversShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArchiversLibraryTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArchiversLightColorScheme,
        typography = ArchiversTypography,
        shapes = ArchiversShapes,
        content = content
    )
}
