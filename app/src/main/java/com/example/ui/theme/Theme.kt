package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.R

enum class ThemeBackdropMode(
    val id: String,
    val label: String,
    val scrimAlpha: Float
) {
    VIVID("vivid", "Gambar Jelas", 0.36f),
    BALANCED("balanced", "Seimbang", 0.56f),
    FOCUS("focus", "Fokus Teks", 0.74f),
    SOLID("solid", "Polos", 1.0f);

    companion object {
        fun fromId(raw: String?): ThemeBackdropMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

enum class StudioTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    @DrawableRes val backgroundResId: Int
) {
    KANGBAS_CLASSIC(
        id = "kangbas_classic",
        title = "Kangbas Hitam",
        subtitle = "Hitam • Hijau • Merah",
        isDark = true,
        backgroundResId = R.drawable.img_theme_kangbas
    ),
    MERAH_PUTIH_LIGHT(
        id = "merah_putih_light",
        title = "Putih Bersih",
        subtitle = "Terang • Hijau • Merah",
        isDark = false,
        backgroundResId = R.drawable.img_theme_light
    ),
    ZAMRUD_NEON(
        id = "zamrud_neon",
        title = "Zamrud Neon",
        subtitle = "Obsidian • Mint Terang",
        isDark = true,
        backgroundResId = R.drawable.img_theme_emerald
    ),
    GARUDA_CRIMSON(
        id = "garuda_crimson",
        title = "Merah Garuda",
        subtitle = "Gelap • Merah • Hijau",
        isDark = true,
        backgroundResId = R.drawable.img_theme_crimson
    ),
    SAMUDRA_CYBER(
        id = "samudra_cyber",
        title = "Biru Samudra",
        subtitle = "Navy • Cyan • Elektrik",
        isDark = true,
        backgroundResId = R.drawable.img_theme_ocean
    ),
    KERTAS_HANGAT(
        id = "kertas_hangat",
        title = "Kertas Hangat",
        subtitle = "Krem • Teal • Terakota",
        isDark = false,
        backgroundResId = R.drawable.img_theme_light
    );

    companion object {
        fun fromId(raw: String?): StudioTheme =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: KANGBAS_CLASSIC
    }
}

val LocalActiveStudioTheme = staticCompositionLocalOf { StudioTheme.KANGBAS_CLASSIC }
val LocalBackdropMode = staticCompositionLocalOf { ThemeBackdropMode.BALANCED }

@Composable
fun studioCardContainerColor(): Color {
    val mode = LocalBackdropMode.current
    val theme = LocalActiveStudioTheme.current
    val alpha = when {
        mode == ThemeBackdropMode.SOLID -> 1f
        theme.isDark -> 0.87f
        else -> 0.91f
    }
    return MaterialTheme.colorScheme.surface.copy(alpha = alpha)
}

@Composable
fun studioBackdropTextPlateColor(): Color {
    val mode = LocalBackdropMode.current
    if (mode == ThemeBackdropMode.SOLID) return Color.Transparent
    val theme = LocalActiveStudioTheme.current
    return MaterialTheme.colorScheme.surface.copy(alpha = if (theme.isDark) 0.64f else 0.78f)
}

private val KangbasDarkColorScheme = darkColorScheme(
    primary = KangbasGreen,
    onPrimary = OnKangbasGreen,
    primaryContainer = KangbasGreenContainer,
    onPrimaryContainer = OnKangbasGreenContainer,
    secondary = KangbasRed,
    onSecondary = OnKangbasRed,
    secondaryContainer = KangbasRedContainer,
    onSecondaryContainer = OnKangbasRedContainer,
    tertiary = KangbasRoseAccent,
    onTertiary = Color(0xFF04210F),
    tertiaryContainer = KangbasRoseContainer,
    onTertiaryContainer = OnKangbasRoseContainer,
    background = StudioBlack,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = Color(0xFF030504),
    surfaceContainerLow = Color(0xFF090E0B),
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = Color(0xFFE11D2E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF450A12),
    onErrorContainer = Color(0xFFFFD9DE)
)

private val KangbasLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4FBF6),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE2F2E7),
    surfaceContainerHighest = Color(0xFFD3EBD9),
    outline = LightOutline,
    outlineVariant = Color(0xFFA7DEC0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ZamrudNeonColorScheme = darkColorScheme(
    primary = Color(0xFF00C853),
    onPrimary = Color(0xFF021F0E),
    primaryContainer = Color(0xFF073822),
    onPrimaryContainer = Color(0xFFB9FFD7),
    secondary = Color(0xFFFF3D57),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF420A15),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042622),
    tertiaryContainer = Color(0xFF0A332E),
    onTertiaryContainer = Color(0xFFCCFFF8),
    background = Color(0xFF030A08),
    onBackground = Color(0xFFF0FDF8),
    surface = Color(0xFF081410),
    onSurface = Color(0xFFF0FDF8),
    surfaceVariant = Color(0xFF0F241D),
    onSurfaceVariant = Color(0xFFA7D3C2),
    surfaceContainerLowest = Color(0xFF020705),
    surfaceContainerLow = Color(0xFF06100D),
    surfaceContainer = Color(0xFF081410),
    surfaceContainerHigh = Color(0xFF0F241D),
    surfaceContainerHighest = Color(0xFF153027),
    outline = Color(0xFF00C853),
    outlineVariant = Color(0xFF163D30),
    error = Color(0xFFFF3D57),
    onError = Color.White,
    errorContainer = Color(0xFF450A15),
    onErrorContainer = Color(0xFFFFD9DF)
)

private val GarudaCrimsonColorScheme = darkColorScheme(
    primary = Color(0xFFEF4444),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF450A0A),
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = Color(0xFF22C55E),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF0A331C),
    onSecondaryContainer = Color(0xFFDCFCE7),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF271700),
    tertiaryContainer = Color(0xFF3B2304),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B0506),
    onBackground = Color(0xFFFFF5F5),
    surface = Color(0xFF150A0C),
    onSurface = Color(0xFFFFF5F5),
    surfaceVariant = Color(0xFF241114),
    onSurfaceVariant = Color(0xFFE2BFC4),
    surfaceContainerLowest = Color(0xFF070304),
    surfaceContainerLow = Color(0xFF100709),
    surfaceContainer = Color(0xFF150A0C),
    surfaceContainerHigh = Color(0xFF241114),
    surfaceContainerHighest = Color(0xFF31181C),
    outline = Color(0xFFDC2626),
    outlineVariant = Color(0xFF421C22),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A12),
    onErrorContainer = Color(0xFFFFD9DE)
)

private val SamudraCyberColorScheme = darkColorScheme(
    primary = Color(0xFF06B6D4),
    onPrimary = Color(0xFF021C22),
    primaryContainer = Color(0xFF083344),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF3B82F6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFF10B981),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF060B14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0C1424),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF132038),
    onSurfaceVariant = Color(0xFFB4C5DF),
    surfaceContainerLowest = Color(0xFF04070E),
    surfaceContainerLow = Color(0xFF09101D),
    surfaceContainer = Color(0xFF0C1424),
    surfaceContainerHigh = Color(0xFF132038),
    surfaceContainerHighest = Color(0xFF1B2B4B),
    outline = Color(0xFF0891B2),
    outlineVariant = Color(0xFF1E3252),
    error = Color(0xFFF43F5E),
    onError = Color.White,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6)
)

private val KertasHangatColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFFC2410C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Color(0xFF1E293B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2E8F0),
    onTertiaryContainer = Color(0xFF0F172A),
    background = Color(0xFFFAF7F2),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF3EFE6),
    onSurfaceVariant = Color(0xFF57534E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F5EE),
    surfaceContainer = Color(0xFFF3EFE6),
    surfaceContainerHigh = Color(0xFFEAE3D5),
    surfaceContainerHighest = Color(0xFFE0D7C5),
    outline = Color(0xFF0F766E),
    outlineVariant = Color(0xFFD6CEC0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

fun colorSchemeFor(studioTheme: StudioTheme): ColorScheme = when (studioTheme) {
    StudioTheme.KANGBAS_CLASSIC -> KangbasDarkColorScheme
    StudioTheme.MERAH_PUTIH_LIGHT -> KangbasLightColorScheme
    StudioTheme.ZAMRUD_NEON -> ZamrudNeonColorScheme
    StudioTheme.GARUDA_CRIMSON -> GarudaCrimsonColorScheme
    StudioTheme.SAMUDRA_CYBER -> SamudraCyberColorScheme
    StudioTheme.KERTAS_HANGAT -> KertasHangatColorScheme
}

val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun KangbasStudioTheme(
    studioTheme: StudioTheme = StudioTheme.KANGBAS_CLASSIC,
    backdropMode: ThemeBackdropMode = ThemeBackdropMode.BALANCED,
    darkTheme: Boolean = studioTheme.isDark,
    content: @Composable () -> Unit
) {
    val resolvedTheme = if (studioTheme == StudioTheme.KANGBAS_CLASSIC && !darkTheme) {
        StudioTheme.MERAH_PUTIH_LIGHT
    } else {
        studioTheme
    }

    CompositionLocalProvider(
        LocalActiveStudioTheme provides resolvedTheme,
        LocalBackdropMode provides backdropMode
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(resolvedTheme),
            typography = AppTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
