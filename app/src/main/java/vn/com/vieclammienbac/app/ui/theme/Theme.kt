package vn.com.vieclammienbac.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = VlmbBrandColors.PrimaryNavy,
    onPrimary = Color.White,
    primaryContainer = VlmbBrandColors.PrimaryNavyContainer,
    onPrimaryContainer = VlmbBrandColors.OnPrimaryNavyContainer,
    secondary = VlmbBrandColors.AccentOrange,
    onSecondary = Color.White,
    secondaryContainer = VlmbBrandColors.AccentOrangeContainer,
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = VlmbBrandColors.AccentSkyBlue,
    onTertiary = Color.White,
    tertiaryContainer = VlmbBrandColors.AccentSkyBlueContainer,
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = SemanticColors.BackgroundLight,
    onBackground = SemanticColors.TextPrimary,
    surface = SemanticColors.SurfaceLight,
    onSurface = SemanticColors.TextPrimary,
    surfaceVariant = SemanticColors.SurfaceSubtle,
    onSurfaceVariant = SemanticColors.TextSecondary,
    outline = SemanticColors.SurfaceBorder,
    outlineVariant = SemanticColors.SurfaceBorder,
    error = SemanticColors.ErrorLight,
    errorContainer = SemanticColors.ErrorBg,
    onErrorContainer = SemanticColors.ErrorText,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = VlmbBrandColors.DarkPrimary,
    onPrimary = Color(0xFF0B1220),
    primaryContainer = VlmbBrandColors.DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = VlmbBrandColors.AccentOrange,
    onSecondary = Color.White,
    tertiary = VlmbBrandColors.AccentSkyBlue,
    onTertiary = Color(0xFF082F49),
    background = VlmbBrandColors.DarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = VlmbBrandColors.DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = SemanticColors.ErrorDark,
    onError = Color(0xFF450A0A)
)

@Composable
fun VlmbTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VlmbTypography,
        content = content
    )
}
