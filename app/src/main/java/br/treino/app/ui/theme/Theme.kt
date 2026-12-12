package br.treino.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.treino.app.ThemeMode

// Paleta neutra (grafite) com um único destaque azul. Âmbar só para a sugestão de progressão.
private val Dark = darkColorScheme(
    primary = Color(0xFF7FA8FF),
    onPrimary = Color(0xFF0A1A3D),
    primaryContainer = Color(0xFF1D3056),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFAEB6C4),
    onSecondary = Color(0xFF1A1F27),
    secondaryContainer = Color(0xFF252B35),
    onSecondaryContainer = Color(0xFFDDE3EC),
    tertiary = Color(0xFFF5B971),
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = Color(0xFF3A2A16),
    onTertiaryContainer = Color(0xFFFFDDB5),
    background = Color(0xFF0F1114),
    onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF0F1114),
    onSurface = Color(0xFFE6E8EC),
    surfaceVariant = Color(0xFF22262D),
    onSurfaceVariant = Color(0xFF9BA3AF),
    surfaceContainerLowest = Color(0xFF0A0B0D),
    surfaceContainerLow = Color(0xFF14171B),
    surfaceContainer = Color(0xFF181B20),
    surfaceContainerHigh = Color(0xFF1E2228),
    surfaceContainerHighest = Color(0xFF282D35),
    outline = Color(0xFF3C424C),
    outlineVariant = Color(0xFF2A2F37),
)

private val Light = lightColorScheme(
    primary = Color(0xFF2F64D8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF0A1A3D),
    secondary = Color(0xFF5A6270),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E8EF),
    onSecondaryContainer = Color(0xFF1A1F27),
    tertiary = Color(0xFF8A5A12),
    tertiaryContainer = Color(0xFFFFE6C7),
    onTertiaryContainer = Color(0xFF2E1B00),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF15181D),
    surface = Color(0xFFF6F7F9),
    onSurface = Color(0xFF15181D),
    surfaceVariant = Color(0xFFE3E6EB),
    onSurfaceVariant = Color(0xFF5D6570),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F3F6),
    surfaceContainer = Color(0xFFECEFF3),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE3E6EB),
    outline = Color(0xFFC3C8D0),
    outlineVariant = Color(0xFFDDE1E7),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = t.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
        bodyLarge = t.bodyLarge.copy(fontSize = 17.sp),
        bodyMedium = t.bodyMedium.copy(fontSize = 15.sp),
        labelLarge = t.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    )
}

/** Texto grande dos campos de série. */
val FieldText = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold)

@Composable
fun TreinoTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
