package com.example.misalud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class MetricPalette(
    val pressureBg: Color,
    val pressureFg: Color,
    val pressureAccent: Color,
    val glucoseBg: Color,
    val glucoseFg: Color,
    val glucoseAccent: Color,
    val oxygenBg: Color,
    val oxygenFg: Color,
    val oxygenAccent: Color
)

private val LightMetricPalette = MetricPalette(
    pressureBg = Color(0xFFFFE4E8),
    pressureFg = Color(0xFF881337),
    pressureAccent = Color(0xFFD92D53),
    glucoseBg = Color(0xFFEDE9FE),
    glucoseFg = Color(0xFF4C1D95),
    glucoseAccent = Color(0xFF7C3AED),
    oxygenBg = Color(0xFFE0F2FE),
    oxygenFg = Color(0xFF075985),
    oxygenAccent = Color(0xFF0284C7)
)

private val DarkMetricPalette = MetricPalette(
    pressureBg = Color(0xFF4C1D2A),
    pressureFg = Color(0xFFFDA4AF),
    pressureAccent = Color(0xFFFB7185),
    glucoseBg = Color(0xFF2E1F52),
    glucoseFg = Color(0xFFDDD6FE),
    glucoseAccent = Color(0xFFA78BFA),
    oxygenBg = Color(0xFF0C3550),
    oxygenFg = Color(0xFFBAE6FD),
    oxygenAccent = Color(0xFF38BDF8)
)

val LocalMetricPalette = staticCompositionLocalOf { LightMetricPalette }

val MaterialTheme.metricColors: MetricPalette
    @Composable
    get() = LocalMetricPalette.current

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E5BB8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0C2B5C),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    tertiary = Color(0xFF0284C7),
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF075985),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF4F7FC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEDF2FA),
    surfaceContainerHigh = Color(0xFFE3EAF5),
    surfaceContainerHighest = Color(0xFFD8E1F0),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0A2A5C),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF1E293B),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFF1F5F9),
    tertiary = Color(0xFF7DD3FC),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF090F1D),
    surfaceContainerLow = Color(0xFF1E293B),
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerHigh = Color(0xFF283548),
    surfaceContainerHighest = Color(0xFF334155),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun MiSaludTheme(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val palette = if (isDark) DarkMetricPalette else LightMetricPalette
    androidx.compose.runtime.CompositionLocalProvider(LocalMetricPalette provides palette) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColors else LightColors,
            typography = Typography(
                headlineLarge = Typography().headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
                headlineMedium = Typography().headlineMedium.copy(fontWeight = FontWeight.Bold),
                titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.SemiBold),
                titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
                bodyLarge = Typography().bodyLarge.copy(lineHeight = 24.sp)
            ),
            content = content
        )
    }
}
