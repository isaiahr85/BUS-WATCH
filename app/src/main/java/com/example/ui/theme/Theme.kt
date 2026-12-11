package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlohaOceanColorScheme = darkColorScheme(
    primary = LagoonBlue,
    onPrimary = OceanDeepStart,
    primaryContainer = DeepOcean,
    onPrimaryContainer = TropicalAqua,
    secondary = FernGreen,
    onSecondary = OceanDeepStart,
    secondaryContainer = KukuiGreen,
    onSecondaryContainer = LightTropical,
    tertiary = LavaOrange,
    onTertiary = InkPrimary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = SunsetGold,
    error = VolcanoRed,
    onError = InkPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = WaikikiPink,
    background = OceanDeepStart,
    onBackground = InkPrimary,
    surface = OceanSurfaceGlass,
    onSurface = InkPrimary,
    surfaceVariant = OceanElevatedGlass,
    onSurfaceVariant = InkSecondary,
    outline = ObsidianBorderStrong,
    outlineVariant = ObsidianBorder
)

private val AlohaSmartShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CimopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlohaOceanColorScheme,
        typography = CimopTypography,
        shapes = AlohaSmartShapes,
        content = content
    )
}
