package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = OneUiDarkPrimary,
    onPrimary = OneUiDarkOnPrimary,
    primaryContainer = OneUiDarkPrimaryContainer,
    onPrimaryContainer = OneUiDarkOnPrimaryContainer,
    secondary = OneUiDarkSecondary,
    secondaryContainer = OneUiDarkSecondaryContainer,
    onSecondaryContainer = OneUiDarkOnSecondaryContainer,
    background = OneUiDarkBackground,
    onBackground = OneUiDarkOnBackground,
    surface = OneUiDarkSurface,
    onSurface = OneUiDarkOnBackground,
    surfaceVariant = OneUiDarkSurfaceVariant,
    onSurfaceVariant = OneUiDarkOnSurfaceVariant,
    surfaceContainer = OneUiDarkSurfaceContainer,
    surfaceContainerHigh = OneUiDarkSurfaceContainerHigh,
    outline = OneUiDarkOutline,
    outlineVariant = OneUiDarkOutlineVariant,
    error = OneUiDarkError
)

private val LightColorScheme = lightColorScheme(
    primary = OneUiLightPrimary,
    onPrimary = OneUiLightOnPrimary,
    primaryContainer = OneUiLightPrimaryContainer,
    onPrimaryContainer = OneUiLightOnPrimaryContainer,
    secondary = OneUiLightSecondary,
    secondaryContainer = OneUiLightSecondaryContainer,
    onSecondaryContainer = OneUiLightOnSecondaryContainer,
    background = OneUiLightBackground,
    onBackground = OneUiLightOnBackground,
    surface = OneUiLightSurface,
    onSurface = OneUiLightOnBackground,
    surfaceVariant = OneUiLightSurfaceVariant,
    onSurfaceVariant = OneUiLightOnSurfaceVariant,
    surfaceContainer = OneUiLightSurfaceContainer,
    surfaceContainerHigh = OneUiLightSurfaceContainerHigh,
    outline = OneUiLightOutline,
    outlineVariant = OneUiLightOutlineVariant,
    error = OneUiLightError
)

val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LumaSlideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) {
                dynamicDarkColorScheme(context).copy(
                    background = OneUiDarkBackground
                )
            } else {
                dynamicLightColorScheme(context)
            }
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkLumaSemanticColors else LightLumaSemanticColors

    CompositionLocalProvider(LocalLumaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumaTypography,
            shapes = OneUiShapes,
            content = content
        )
    }
}
