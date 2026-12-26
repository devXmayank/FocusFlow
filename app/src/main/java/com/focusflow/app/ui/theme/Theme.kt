package com.focusflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.focusflow.app.data.FocusThemeId

data class FocusPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val accent: Color,
    val accentSecondary: Color,
    val danger: Color,
    val warning: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val isDark: Boolean
)

val LocalFocusPalette = staticCompositionLocalOf { paletteFor(FocusThemeId.MIDNIGHT_AURORA) }

fun paletteFor(id: FocusThemeId): FocusPalette = when (id) {
    FocusThemeId.MIDNIGHT_AURORA -> FocusPalette(
        bgTop = Color(0xFF07111F),
        bgBottom = Color(0xFF0E1D33),
        glowPrimary = Color(0xFF10B981).copy(alpha = 0.22f),
        glowSecondary = Color(0xFF38BDF8).copy(alpha = 0.18f),
        surface = Color(0xFF0F2138).copy(alpha = 0.85f),
        surfaceElevated = Color(0xFF152B47),
        surfaceBorder = Color(0xFF28466B).copy(alpha = 0.55f),
        accent = Color(0xFF34D399),
        accentSecondary = Color(0xFF38BDF8),
        danger = Color(0xFFFB7185),
        warning = Color(0xFFFBBF24),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        isDark = true
    )
    FocusThemeId.FOREST_RAIN -> FocusPalette(
        bgTop = Color(0xFF081410),
        bgBottom = Color(0xFF11261E),
        glowPrimary = Color(0xFF22C55E).copy(alpha = 0.18f),
        glowSecondary = Color(0xFF86EFAC).copy(alpha = 0.14f),
        surface = Color(0xFF12271F).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF1A352A),
        surfaceBorder = Color(0xFF2D5545).copy(alpha = 0.55f),
        accent = Color(0xFF4ADE80),
        accentSecondary = Color(0xFFA7F3D0),
        danger = Color(0xFFF87171),
        warning = Color(0xFFFCD34D),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFF9CB8AA),
        isDark = true
    )
    FocusThemeId.LOFI_SUNSET -> FocusPalette(
        bgTop = Color(0xFF1A1025),
        bgBottom = Color(0xFF2D182F),
        glowPrimary = Color(0xFFF59E0B).copy(alpha = 0.22f),
        glowSecondary = Color(0xFFEC4899).copy(alpha = 0.18f),
        surface = Color(0xFF261733).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF342045),
        surfaceBorder = Color(0xFF5A376E).copy(alpha = 0.55f),
        accent = Color(0xFFFBBF24),
        accentSecondary = Color(0xFFF472B6),
        danger = Color(0xFFFB7185),
        warning = Color(0xFFFDBA74),
        textPrimary = Color(0xFFFFF7ED),
        textSecondary = Color(0xFFCBB2D4),
        isDark = true
    )
    FocusThemeId.COSMIC_SPACE -> FocusPalette(
        bgTop = Color(0xFF070616),
        bgBottom = Color(0xFF151236),
        glowPrimary = Color(0xFF8B5CF6).copy(alpha = 0.24f),
        glowSecondary = Color(0xFF6366F1).copy(alpha = 0.20f),
        surface = Color(0xFF141130).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF1E1A46),
        surfaceBorder = Color(0xFF3A3273).copy(alpha = 0.55f),
        accent = Color(0xFFA78BFA),
        accentSecondary = Color(0xFF60A5FA),
        danger = Color(0xFFFB7185),
        warning = Color(0xFFFBBF24),
        textPrimary = Color(0xFFEEF2FF),
        textSecondary = Color(0xFFA5B4FC),
        isDark = true
    )
    FocusThemeId.OCEAN_DEEP -> FocusPalette(
        bgTop = Color(0xFF04141C),
        bgBottom = Color(0xFF0A2736),
        glowPrimary = Color(0xFF06B6D4).copy(alpha = 0.22f),
        glowSecondary = Color(0xFF2DD4BF).copy(alpha = 0.16f),
        surface = Color(0xFF0B2533).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF103447),
        surfaceBorder = Color(0xFF1F546E).copy(alpha = 0.55f),
        accent = Color(0xFF22D3EE),
        accentSecondary = Color(0xFF2DD4BF),
        danger = Color(0xFFFB7185),
        warning = Color(0xFFFBBF24),
        textPrimary = Color(0xFFECFEFF),
        textSecondary = Color(0xFF8CBDC9),
        isDark = true
    )
    FocusThemeId.AMOLED_OBSIDIAN -> FocusPalette(
        bgTop = Color(0xFF000000),
        bgBottom = Color(0xFF070709),
        glowPrimary = Color(0xFF10B981).copy(alpha = 0.12f),
        glowSecondary = Color(0xFFF59E0B).copy(alpha = 0.10f),
        surface = Color(0xFF0E0F13),
        surfaceElevated = Color(0xFF16181E),
        surfaceBorder = Color(0xFF2A2D36),
        accent = Color(0xFF34D399),
        accentSecondary = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        warning = Color(0xFFFBBF24),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF8A94A6),
        isDark = true
    )
    FocusThemeId.PAPER_MINIMAL -> FocusPalette(
        bgTop = Color(0xFFF6F3EC),
        bgBottom = Color(0xFFEDE7DB),
        glowPrimary = Color(0xFF0F766E).copy(alpha = 0.10f),
        glowSecondary = Color(0xFFD97706).copy(alpha = 0.08f),
        surface = Color(0xFFFFFFFF).copy(alpha = 0.92f),
        surfaceElevated = Color(0xFFFAF7F0),
        surfaceBorder = Color(0xFFD6CEC0),
        accent = Color(0xFF0F766E),
        accentSecondary = Color(0xFFB45309),
        danger = Color(0xFFBE123C),
        warning = Color(0xFFB45309),
        textPrimary = Color(0xFF1E293B),
        textSecondary = Color(0xFF64748B),
        isDark = false
    )
}

private val FocusTypography = Typography(
    displayLarge = TextStyle(fontSize = 54.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp),
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun FocusFlowTheme(
    themeId: FocusThemeId,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.bgTop,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            onPrimary = Color(0xFF041311),
            onSecondary = Color(0xFF041311),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            error = palette.danger,
            outline = palette.surfaceBorder
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.bgTop,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            error = palette.danger,
            outline = palette.surfaceBorder
        )
    }

    CompositionLocalProvider(LocalFocusPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusTypography,
            content = content
        )
    }
}
