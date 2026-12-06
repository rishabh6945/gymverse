package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GymverseDarkColorScheme = darkColorScheme(
    primary = BrushedCopper,
    onPrimary = CharcoalObsidian,
    primaryContainer = BrushedCopperMuted,
    onPrimaryContainer = WarmSand,
    secondary = WarmSand,
    onSecondary = CharcoalObsidian,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = WarmSand,
    tertiary = SageVitality,
    onTertiary = CharcoalObsidian,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageVitality,
    background = CharcoalObsidian,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = WarmSandMuted,
    outline = CharcoalBorder,
    outlineVariant = Color(0xFF2D2722),
    error = TerracottaError,
    onError = CharcoalObsidian,
    errorContainer = TerracottaContainer,
    onErrorContainer = TerracottaError,
)

private val GymverseLightColorScheme = lightColorScheme(
    primary = BrushedCopperDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3DDD0),
    onPrimaryContainer = Color(0xFF47210D),
    secondary = Color(0xFF6B5A48),
    onSecondary = Color.White,
    secondaryContainer = LinenElevated,
    onSecondaryContainer = EspressoText,
    tertiary = Color(0xFF3E7044),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEEE0),
    onTertiaryContainer = Color(0xFF15381A),
    background = LinenBackground,
    onBackground = EspressoText,
    surface = LinenSurface,
    onSurface = EspressoText,
    surfaceVariant = LinenElevated,
    onSurfaceVariant = EspressoMuted,
    outline = LinenBorder,
    outlineVariant = Color(0xFFE7DFD3),
    error = Color(0xFFB33E24),
    onError = Color.White,
    errorContainer = Color(0xFFFADAD2),
    onErrorContainer = Color(0xFF5D190A),
)

val GymverseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GymverseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GymverseDarkColorScheme else GymverseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GymverseTypography,
        shapes = GymverseShapes,
        content = content,
    )
}
