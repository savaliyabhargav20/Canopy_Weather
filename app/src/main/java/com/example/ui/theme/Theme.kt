package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CanopyExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

val LocalCanopyExtendedColors = staticCompositionLocalOf {
    CanopyExtendedColors(
        success = CanopySuccess,
        onSuccess = CanopyOnSuccess,
        successContainer = CanopySuccessContainer,
        onSuccessContainer = CanopyOnSuccessContainer,
        warning = CanopyWarning,
        onWarning = CanopyOnWarning,
        warningContainer = CanopyWarningContainer,
        onWarningContainer = CanopyOnWarningContainer,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = CanopyPrimary,
    onPrimary = CanopyOnPrimary,
    primaryContainer = CanopyPrimaryContainer,
    onPrimaryContainer = CanopyOnPrimaryContainer,
    secondary = CanopySecondary,
    onSecondary = CanopyOnSecondary,
    secondaryContainer = CanopySecondaryContainer,
    onSecondaryContainer = CanopyOnSecondaryContainer,
    tertiary = CanopyTertiary,
    onTertiary = CanopyOnTertiary,
    tertiaryContainer = CanopyTertiaryContainer,
    onTertiaryContainer = CanopyOnTertiaryContainer,
    error = CanopyError,
    onError = CanopyOnError,
    errorContainer = CanopyErrorContainer,
    onErrorContainer = CanopyOnErrorContainer,
    background = CanopyBackground,
    onBackground = CanopyOnBackground,
    surface = CanopySurface,
    onSurface = CanopyOnSurface,
    surfaceVariant = CanopySurfaceVariant,
    onSurfaceVariant = CanopyOnSurfaceVariant,
    surfaceContainerLowest = CanopySurfaceContainerLowest,
    surfaceContainerLow = CanopySurfaceContainerLow,
    surfaceContainer = CanopySurfaceContainer,
    surfaceContainerHigh = CanopySurfaceContainerHigh,
    surfaceContainerHighest = CanopySurfaceContainerHighest,
    outline = CanopyOutline,
    outlineVariant = CanopyOutlineVariant,
    inverseSurface = CanopyInverseSurface,
    inverseOnSurface = CanopyInverseOnSurface,
    inversePrimary = CanopyInversePrimary,
)

private val DarkColorScheme = darkColorScheme(
    primary = CanopyDarkPrimary,
    onPrimary = CanopyDarkOnPrimary,
    primaryContainer = CanopyDarkPrimaryContainer,
    onPrimaryContainer = CanopyDarkOnPrimaryContainer,
    secondary = CanopyDarkSecondary,
    onSecondary = CanopyDarkOnSecondary,
    secondaryContainer = CanopyDarkSecondaryContainer,
    onSecondaryContainer = CanopyDarkOnSecondaryContainer,
    error = CanopyDarkError,
    onError = CanopyDarkOnError,
    errorContainer = CanopyDarkErrorContainer,
    onErrorContainer = CanopyDarkOnErrorContainer,
    background = CanopyDarkBackground,
    onBackground = CanopyDarkOnBackground,
    surface = CanopyDarkSurface,
    onSurface = CanopyDarkOnBackground,
    surfaceVariant = CanopyDarkSurfaceVariant,
    onSurfaceVariant = CanopyDarkOnSurfaceVariant,
    surfaceContainerLowest = CanopyDarkSurfaceContainerLowest,
    surfaceContainerLow = CanopyDarkSurfaceContainerLow,
    surfaceContainer = CanopyDarkSurfaceContainer,
    surfaceContainerHigh = CanopyDarkSurfaceContainerHigh,
    outline = CanopyOutline,
    outlineVariant = CanopyDarkOutlineVariant,
)

val CanopyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CanopyWeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        CanopyExtendedColors(
            success = CanopyDarkPrimary,
            onSuccess = CanopyDarkOnPrimary,
            successContainer = CanopyDarkSuccessContainer,
            onSuccessContainer = CanopyDarkOnSuccessContainer,
            warning = CanopyDarkSecondary,
            onWarning = CanopyDarkOnSecondary,
            warningContainer = CanopyDarkWarningContainer,
            onWarningContainer = CanopyDarkOnWarningContainer,
        )
    } else {
        CanopyExtendedColors(
            success = CanopySuccess,
            onSuccess = CanopyOnSuccess,
            successContainer = CanopySuccessContainer,
            onSuccessContainer = CanopyOnSuccessContainer,
            warning = CanopyWarning,
            onWarning = CanopyOnWarning,
            warningContainer = CanopyWarningContainer,
            onWarningContainer = CanopyOnWarningContainer,
        )
    }

    CompositionLocalProvider(LocalCanopyExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CanopyTypography,
            shapes = CanopyShapes,
            content = content,
        )
    }
}
