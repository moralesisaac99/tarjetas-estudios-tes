package com.tes.app.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tes.app.core.media.diagram_renderer.DiagramPalette

enum class ThemePreset {
    PAPER_LIGHT,
    SLATE_DARK,
    AMOLED_DARK
}

@Immutable
data class TesColorTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val onBackground: Color,
    val onSurface: Color,
    val mutedText: Color,
    val border: Color,
    val accentContrastBg: Color,
    val accentContrastBorder: Color,
    val accentContrastText: Color,
    val citationBg: Color,
    val success: Color,
    val warning: Color
)

@Immutable
data class TesSpacingTokens(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 14.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp
)

@Immutable
data class TesShapeTokens(
    val card: RoundedCornerShape = RoundedCornerShape(14.dp),
    val block: RoundedCornerShape = RoundedCornerShape(10.dp),
    val chip: RoundedCornerShape = RoundedCornerShape(8.dp)
)

@Immutable
data class TesTypographyTokens(
    val displayTerm: TextStyle,
    val microDefinition: TextStyle,
    val sectionLabel: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val monoMeta: TextStyle
)

@Immutable
data class TesTokens(
    val colors: TesColorTokens,
    val spacing: TesSpacingTokens = TesSpacingTokens(),
    val shapes: TesShapeTokens = TesShapeTokens(),
    val typography: TesTypographyTokens
) {
    fun toDiagramPalette(): DiagramPalette = DiagramPalette(
        isDark = colors.isDark,
        backgroundHex = colors.surface.toHexRgb(),
        surfaceHex = colors.surfaceVariant.toHexRgb(),
        primaryHex = colors.primary.toHexRgb(),
        onSurfaceHex = colors.onSurface.toHexRgb(),
        borderHex = colors.border.toHexRgb()
    )
}

private fun Color.toHexRgb(): String = String.format("#%06X", 0xFFFFFF and this.toArgb())

private val PaperLightColors = TesColorTokens(
    isDark = false,
    background = Color(0xFFF7F5F0),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEECE5),
    primary = Color(0xFF1E4E5F),
    onPrimary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1B1E),
    onSurface = Color(0xFF1F2124),
    mutedText = Color(0xFF5A5E66),
    border = Color(0xFFD9D5CC),
    accentContrastBg = Color(0xFFFFF4E5),
    accentContrastBorder = Color(0xFFD9822B),
    accentContrastText = Color(0xFF6E3B07),
    citationBg = Color(0xFFF1F4F6),
    success = Color(0xFF2E7D32),
    warning = Color(0xFFC66900)
)

private val SlateDarkColors = TesColorTokens(
    isDark = true,
    background = Color(0xFF111318),
    surface = Color(0xFF1A1D24),
    surfaceVariant = Color(0xFF232833),
    primary = Color(0xFF7CC4FA),
    onPrimary = Color(0xFF0A1926),
    onBackground = Color(0xFFECEFF4),
    onSurface = Color(0xFFE5E9F0),
    mutedText = Color(0xFF9AA4B2),
    border = Color(0xFF2F3644),
    accentContrastBg = Color(0xFF2B2217),
    accentContrastBorder = Color(0xFFE5A04C),
    accentContrastText = Color(0xFFF6C88B),
    citationBg = Color(0xFF17202A),
    success = Color(0xFF66BB6A),
    warning = Color(0xFFFFB74D)
)

private val AmoledDarkColors = SlateDarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0D0F12),
    surfaceVariant = Color(0xFF171A21),
    border = Color(0xFF252A34)
)

private val DefaultTypography = TesTypographyTokens(
    displayTerm = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    microDefinition = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    sectionLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp
    ),
    body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    monoMeta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

val LocalTesTokens = staticCompositionLocalOf {
    TesTokens(
        colors = SlateDarkColors,
        typography = DefaultTypography
    )
}

object TesDesign {
    val tokens: TesTokens
        @Composable get() = LocalTesTokens.current
}

@Composable
fun TesTheme(
    preset: ThemePreset? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedPreset = preset ?: if (systemDark) {
        ThemePreset.SLATE_DARK
    } else {
        ThemePreset.PAPER_LIGHT
    }

    val tokens = remember(resolvedPreset) {
        val colorTokens = when (resolvedPreset) {
            ThemePreset.PAPER_LIGHT -> PaperLightColors
            ThemePreset.SLATE_DARK -> SlateDarkColors
            ThemePreset.AMOLED_DARK -> AmoledDarkColors
        }
        TesTokens(colors = colorTokens, typography = DefaultTypography)
    }

    val materialColors = remember(tokens) {
        val c = tokens.colors
        if (c.isDark) {
            darkColorScheme(
                primary = c.primary,
                onPrimary = c.onPrimary,
                background = c.background,
                onBackground = c.onBackground,
                surface = c.surface,
                onSurface = c.onSurface
            )
        } else {
            lightColorScheme(
                primary = c.primary,
                onPrimary = c.onPrimary,
                background = c.background,
                onBackground = c.onBackground,
                surface = c.surface,
                onSurface = c.onSurface
            )
        }
    }

    CompositionLocalProvider(LocalTesTokens provides tokens) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
