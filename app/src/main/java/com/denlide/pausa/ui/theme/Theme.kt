package com.denlide.pausa.ui.theme

import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.denlide.pausa.R

/** Paleta: preto quente, marfim e dourado champanhe. Pouca cor, muito contraste. */
object P {
    val Bg = Color(0xFF070706)
    val Surface = Color(0xFF0F0F0E)
    val SurfaceHi = Color(0xFF171715)
    val Stroke = Color(0x12FFF6E6)
    val StrokeHi = Color(0x22FFF6E6)
    val Text = Color(0xFFF4EFE6)
    val Muted = Color(0xFF8F897F)
    val Faint = Color(0xFF4F4B45)
    val Gold = Color(0xFFDDBF8A)
    val GoldBright = Color(0xFFF7E7C4)
    val GoldDeep = Color(0xFF9C7A48)
    val Red = Color(0xFFE88A78)
    val Green = Color(0xFF9FD4B0)

    val GoldBrush = Brush.linearGradient(listOf(GoldBright, Gold, GoldDeep))
    val GoldSweep = listOf(GoldDeep, Gold, GoldBright)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun inter(w: Int) = Font(R.font.inter, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Inter: a voz da interface. */
val Inter = FontFamily(inter(300), inter(400), inter(500), inter(600), inter(700))

/** Instrument Serif: títulos, números grandes e frases. A "assinatura" do app. */
val Serif = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic),
)

private val tight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

private fun sans(size: Float, w: Int, spacing: Float = 0f, line: Float = size * 1.45f) = TextStyle(
    fontFamily = Inter, fontSize = size.sp, fontWeight = FontWeight(w), letterSpacing = spacing.sp,
    lineHeight = line.sp, fontFeatureSettings = "tnum, cv11, ss01",
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private fun serif(size: Float, spacing: Float = -0.5f, line: Float = size * 1.08f, italic: Boolean = false) = TextStyle(
    fontFamily = Serif, fontSize = size.sp, fontWeight = FontWeight.Normal, letterSpacing = spacing.sp,
    lineHeight = line.sp, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, lineHeightStyle = tight,
    platformStyle = PlatformTextStyle(includeFontPadding = false), fontFeatureSettings = "lnum",
)

object Type {
    /** Números enormes (tempo de tela, total do mês). */
    val Hero = serif(80f, -2.5f, 80f)
    val HeroSmall = serif(58f, -1.5f, 60f)
    /** Títulos de tela. */
    val Display = serif(46f, -1f, 48f)
    val DisplayItalic = serif(46f, -1f, 48f, italic = true)
    /** Frases da tela de pausa. */
    val Quote = serif(34f, -0.6f, 40f)
    val Lead = serif(25f, -0.3f, 31f)
    val Number = serif(34f, -0.6f, 36f)

    val Title = sans(17f, 600, -0.3f)
    val Body = sans(15f, 400, -0.1f)
    val BodyStrong = sans(15f, 500, -0.15f)
    val Small = sans(13f, 400, -0.05f, 19f)
    val SmallStrong = sans(13f, 500, -0.05f, 19f)
    val Overline = sans(11f, 500, 1.6f, 14f)
    val Unit = sans(15f, 400, 0f)
}

private val typography = Typography(
    displayLarge = Type.Hero, headlineMedium = Type.Display, titleLarge = Type.Title,
    titleMedium = Type.BodyStrong, bodyLarge = Type.Body, bodyMedium = Type.Body,
    labelLarge = Type.SmallStrong, labelMedium = Type.Small, labelSmall = Type.Overline,
)

@Composable
fun PausaTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = P.Gold, onPrimary = P.Bg, secondary = P.Gold, background = P.Bg, onBackground = P.Text,
        surface = P.Surface, onSurface = P.Text, surfaceVariant = P.SurfaceHi, onSurfaceVariant = P.Muted,
        surfaceContainer = P.Surface, surfaceContainerHigh = P.SurfaceHi, surfaceContainerLow = P.Surface,
        surfaceContainerHighest = P.SurfaceHi, surfaceContainerLowest = P.Bg, outline = P.StrokeHi,
        outlineVariant = P.Stroke, error = P.Red,
    )
    val activity = LocalActivity.current as? ComponentActivity
    SideEffect {
        activity?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(LocalContentColor provides P.Text, content = content)
    }
}
