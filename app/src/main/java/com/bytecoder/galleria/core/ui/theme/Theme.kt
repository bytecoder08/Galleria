package com.bytecoder.galleria.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF58B2A6),
    onPrimary = Color.White,
    secondary = Color(0xFFE88B7A),
    onSecondary = Color(0xFF1E232A),
    tertiary = Color(0xFFA2CDC5),
    onTertiary = Color(0xFF1E232A),
    background = Color(0xFFF0F3FB),
    surface = Color(0xFFF0F3FB),
    onSurface = Color(0xFF1E232A),
    surfaceVariant = Color(0xFFE1E7F2),
    surfaceContainer = Color(0xFFE5EBF0),
    surfaceContainerLow = Color(0xFFEDF1F4),
    surfaceContainerHigh = Color(0xFFDCE4E8),
    surfaceContainerHighest = Color(0xFFD2DCE0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD4DDE1),
    onSurfaceVariant = Color(0xFF455350),
    outline = Color(0xFF718287),
    inverseSurface = Color(0xFF1E232A),
    inverseOnSurface = Color(0xFFF0F3FB),
    error = Color(0xFFC42026),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF78C9BE),
    onPrimary = Color(0xFF003A35),
    secondary = Color(0xFFF1A193),
    onSecondary = Color(0xFF4E160F),
    tertiary = Color(0xFFA2CDC5),
    onTertiary = Color(0xFF123B36),
    // OLED-first dark surfaces: keep most pixels truly black and use only subtle
    // tonal lifts for cards, sheets, and controls.
    background = Color(0xFF050708),
    surface = Color(0xFF080B0C),
    onSurface = Color(0xFFF2F5F4),
    surfaceVariant = Color(0xFF17201F),
    surfaceContainer = Color(0xFF111716),
    surfaceContainerLow = Color(0xFF0B0F0F),
    surfaceContainerHigh = Color(0xFF1A2423),
    surfaceContainerHighest = Color(0xFF24302E),
    surfaceBright = Color(0xFF2A3533),
    surfaceDim = Color(0xFF050708),
    onSurfaceVariant = Color(0xFFAAB8B5),
    outline = Color(0xFF718581),
    inverseSurface = Color(0xFFF0F3FB),
    inverseOnSurface = Color(0xFF000000),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val GalleriaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

private val GalleriaTypography = Typography(
    displaySmall = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.4).sp),
    headlineSmall = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.2).sp),
    titleLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.1).sp),
    titleMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp),
)

@Composable
fun GalleriaTheme(themePreference: String = "System default", content: @Composable () -> Unit) {
    val darkTheme = when (themePreference) {
        "Dark", "OLED dark" -> true
        "Light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = GalleriaShapes,
        typography = GalleriaTypography,
        content = content,
    )
}
