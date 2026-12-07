package app.pausa.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Paleta do Pausa: escuro profundo, um acento violeta e cores de gráfico harmônicas. */
object P {
    val Bg = Color(0xFF0A0A0F)
    val Surface = Color(0xFF13131B)
    val Surface2 = Color(0xFF1D1D28)
    val Stroke = Color(0x12FFFFFF)
    val Text = Color(0xFFF4F4F8)
    val Muted = Color(0xFF9A9AAE)
    val Faint = Color(0xFF5E5E72)

    val Violet = Color(0xFF8B7CFF)
    val Mint = Color(0xFF4FE3C1)
    val Amber = Color(0xFFFFB547)
    val Pink = Color(0xFFFF6B9A)
    val Blue = Color(0xFF5AA9FF)
    val Red = Color(0xFFFF5D6C)
    val Other = Color(0xFF34344A)

    val chart = listOf(Violet, Mint, Amber, Pink, Blue)
}

@Composable
fun PausaTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = P.Violet,
        onPrimary = Color.White,
        primaryContainer = P.Violet.copy(alpha = 0.18f),
        onPrimaryContainer = P.Violet,
        secondary = P.Mint,
        background = P.Bg,
        onBackground = P.Text,
        surface = P.Surface,
        onSurface = P.Text,
        surfaceVariant = P.Surface2,
        onSurfaceVariant = P.Muted,
        surfaceContainerLowest = P.Bg,
        surfaceContainerLow = P.Surface,
        surfaceContainer = P.Surface,
        surfaceContainerHigh = P.Surface2,
        surfaceContainerHighest = P.Surface2,
        outline = P.Faint,
        outlineVariant = P.Stroke,
        error = P.Red,
    )
    val base = Typography()
    val type = base.copy(
        headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp, color = P.Text),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(color = P.Text),
    )
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
