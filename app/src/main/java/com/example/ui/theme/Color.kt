package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// One UI 6.1 Dark (AMOLED-first)
val OneUiDarkBackground = Color(0xFF090C12)
val OneUiDarkSurface = Color(0xFF0E131D)
val OneUiDarkSurfaceContainer = Color(0xFF151B26)
val OneUiDarkSurfaceContainerHigh = Color(0xFF1D2534)
val OneUiDarkSurfaceVariant = Color(0xFF232C3D)
val OneUiDarkOnBackground = Color(0xFFF3F6FC)
val OneUiDarkOnSurfaceVariant = Color(0xFF9BA8BE)
val OneUiDarkPrimary = Color(0xFF4B8BFF)
val OneUiDarkOnPrimary = Color(0xFF04142E)
val OneUiDarkPrimaryContainer = Color(0xFF163264)
val OneUiDarkOnPrimaryContainer = Color(0xFFD6E4FF)
val OneUiDarkSecondary = Color(0xFF8B9CFF)
val OneUiDarkSecondaryContainer = Color(0xFF212952)
val OneUiDarkOnSecondaryContainer = Color(0xFFDEE2FF)
val OneUiDarkOutline = Color(0xFF2E3A4F)
val OneUiDarkOutlineVariant = Color(0xFF1F2838)
val OneUiDarkError = Color(0xFFFF6B6B)

// One UI 6.1 Light
val OneUiLightBackground = Color(0xFFF3F5FA)
val OneUiLightSurface = Color(0xFFF8F9FC)
val OneUiLightSurfaceContainer = Color(0xFFFFFFFF)
val OneUiLightSurfaceContainerHigh = Color(0xFFEBF0F8)
val OneUiLightSurfaceVariant = Color(0xFFE2E8F3)
val OneUiLightOnBackground = Color(0xFF111827)
val OneUiLightOnSurfaceVariant = Color(0xFF56637A)
val OneUiLightPrimary = Color(0xFF2563EB)
val OneUiLightOnPrimary = Color(0xFFFFFFFF)
val OneUiLightPrimaryContainer = Color(0xFFDBE8FF)
val OneUiLightOnPrimaryContainer = Color(0xFF0B276B)
val OneUiLightSecondary = Color(0xFF5B5CE6)
val OneUiLightSecondaryContainer = Color(0xFFE5E6FF)
val OneUiLightOnSecondaryContainer = Color(0xFF1E1D6B)
val OneUiLightOutline = Color(0xFFC8D2E3)
val OneUiLightOutlineVariant = Color(0xFFE3E8F2)
val OneUiLightError = Color(0xFFDC2626)

@Immutable
data class LumaSemanticColors(
    val dayAccent: Color,
    val dayContainer: Color,
    val nightAccent: Color,
    val nightContainer: Color,
    val batteryAccent: Color,
    val batteryContainer: Color,
    val warningAccent: Color,
    val warningContainer: Color
)

val DarkLumaSemanticColors = LumaSemanticColors(
    dayAccent = Color(0xFFFBBF24),
    dayContainer = Color(0xFF332609),
    nightAccent = Color(0xFFA5B4FC),
    nightContainer = Color(0xFF1E2046),
    batteryAccent = Color(0xFF34D399),
    batteryContainer = Color(0xFF0A2E24),
    warningAccent = Color(0xFFFB923C),
    warningContainer = Color(0xFF381E0B)
)

val LightLumaSemanticColors = LumaSemanticColors(
    dayAccent = Color(0xFFD97706),
    dayContainer = Color(0xFFFEF3C7),
    nightAccent = Color(0xFF4F46E5),
    nightContainer = Color(0xFFE0E7FF),
    batteryAccent = Color(0xFF059669),
    batteryContainer = Color(0xFFD1FAE5),
    warningAccent = Color(0xFFEA580C),
    warningContainer = Color(0xFFFFEDD5)
)

val LocalLumaColors = staticCompositionLocalOf { DarkLumaSemanticColors }
