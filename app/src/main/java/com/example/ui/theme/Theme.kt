package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.localization.AppLanguage

@Immutable
data class WeatherExtendedColors(
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val glassCard: Color,
    val glassBorder: Color,
    val radarAccent: Color,
    val oceanBlue: Color,
    val forestGreen: Color,
    val earthBrown: Color,
    val voiceButtonBg: Color,
    val voiceButtonFg: Color,
    val warningColor: Color,
    val watchColor: Color,
    val safeColor: Color,
    val isDark: Boolean
)

val LocalWeatherColors = staticCompositionLocalOf {
    WeatherExtendedColors(
        heroTop = Color(0xFF0B466E),
        heroMid = Color(0xFF115446),
        heroBottom = Color(0xFF3A291C),
        glassCard = Color(0xCC0D2229),
        glassBorder = Color(0x4034D399),
        radarAccent = ForestLeafGreen,
        oceanBlue = OceanSkyBlue,
        forestGreen = ForestLeafGreen,
        earthBrown = CinnamonEarthBrown,
        voiceButtonBg = Color(0xFFD97706),
        voiceButtonFg = Color.White,
        warningColor = StormCoral,
        watchColor = SolarAmber,
        safeColor = EmeraldSafe,
        isDark = true
    )
}

private val DarkWeatherScheme = darkColorScheme(
    primary = OceanSkyBlue,
    onPrimary = ForestOceanAbyss,
    primaryContainer = DeepOceanCanopy,
    onPrimaryContainer = CloudMist,
    secondary = ForestLeafGreen,
    onSecondary = ForestOceanAbyss,
    secondaryContainer = MossyEarthSlate,
    onSecondaryContainer = CloudMist,
    tertiary = CinnamonEarthBrown,
    onTertiary = ForestOceanAbyss,
    background = ForestOceanAbyss,
    onBackground = CloudMist,
    surface = CanopySlateNight,
    onSurface = CloudMist,
    surfaceVariant = MossyEarthSlate,
    onSurfaceVariant = SlateMuted,
    outline = Color(0xFF2B524E),
    error = StormCoral,
    onError = Color.White
)

private val LightWeatherScheme = lightColorScheme(
    primary = DeepOceanBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECFA),
    onPrimaryContainer = DaylightInk,
    secondary = NaturalForestGreen,
    onSecondary = Color.White,
    secondaryContainer = DaylightSageVariant,
    onSecondaryContainer = DaylightInk,
    tertiary = RichEarthBrown,
    onTertiary = Color.White,
    background = DaylightNatureBg,
    onBackground = DaylightInk,
    surface = DaylightCard,
    onSurface = DaylightInk,
    surfaceVariant = DaylightSageVariant,
    onSurfaceVariant = DaylightSubInk,
    outline = Color(0xFFB5CEC2),
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
fun LankaWeatherTheme(
    darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkWeatherScheme else LightWeatherScheme
    val extended = if (darkTheme) {
        WeatherExtendedColors(
            heroTop = Color(0xFF0A446B),
            heroMid = Color(0xFF105243),
            heroBottom = Color(0xFF39281C),
            glassCard = Color(0xCC0D2229),
            glassBorder = Color(0x4D34D399),
            radarAccent = ForestLeafGreen,
            oceanBlue = OceanSkyBlue,
            forestGreen = ForestLeafGreen,
            earthBrown = CinnamonEarthBrown,
            voiceButtonBg = Color(0xFFD97706),
            voiceButtonFg = Color.White,
            warningColor = StormCoral,
            watchColor = SolarAmber,
            safeColor = EmeraldSafe,
            isDark = true
        )
    } else {
        WeatherExtendedColors(
            heroTop = Color(0xFF0B5084),
            heroMid = Color(0xFF15634E),
            heroBottom = Color(0xFF4D3220),
            glassCard = Color(0xF5FFFFFF),
            glassBorder = Color(0x4D1B7A4B),
            radarAccent = NaturalForestGreen,
            oceanBlue = DeepOceanBlue,
            forestGreen = NaturalForestGreen,
            earthBrown = RichEarthBrown,
            voiceButtonBg = Color(0xFFC25E00),
            voiceButtonFg = Color.White,
            warningColor = Color(0xFFDC2626),
            watchColor = Color(0xFFD97706),
            safeColor = NaturalForestGreen,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalWeatherColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForLanguage(language),
            content = content
        )
    }
}
