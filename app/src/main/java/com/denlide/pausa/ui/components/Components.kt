package com.denlide.pausa.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denlide.pausa.data.Apps
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.theme.Inter
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalApps = staticCompositionLocalOf<Apps> { error("Apps não fornecido") }

/** Momento em que a tela atual apareceu: guia a entrada em cascata dos elementos. */
val LocalScreenStart = compositionLocalOf { 0L }

// ───────────────────────────── Movimento ─────────────────────────────

val SoftSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 260f)
val SnappySpring = spring<Float>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)

/**
 * Entrada em cascata: cada elemento sobe 28dp e aparece um pouco depois do anterior.
 * Só anima quando a tela abre (ao rolar de volta, o elemento já está no lugar).
 */
fun Modifier.enter(index: Int): Modifier = composed {
    val start = LocalScreenStart.current
    val delayMs = index.coerceAtMost(10) * 55L
    val alreadyShown = start == 0L || (System.nanoTime() - start) / 1_000_000 > delayMs + 700
    val p = remember { Animatable(if (alreadyShown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) { delay(delayMs); p.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 140f)) }
    }
    val lift = with(LocalDensity.current) { 28.dp.toPx() }
    graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * lift
        val s = 0.97f + 0.03f * p.value
        scaleX = s; scaleY = s
    }
}

/** Toque "macio": encolhe com mola ao pressionar, vibra de leve e não usa a ondinha (ripple). */
fun Modifier.pressable(enabled: Boolean = true, scaleTo: Float = 0.97f, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val s by animateFloatAsState(if (pressed && enabled) scaleTo else 1f, SnappySpring, label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
        .clickable(source, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        }
}

// ───────────────────────────── Superfícies ─────────────────────────────

private val CardShape = RoundedCornerShape(30.dp)

/** Borda que "pega a luz" de cima: clara no topo, quase invisível embaixo. */
private val EdgeLight = Brush.verticalGradient(listOf(Color(0x2BFFF3DC), Color(0x0AFFF3DC), Color(0x05FFF3DC)))

@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(scaleTo = 0.985f, onClick = onClick) else Modifier)
            .clip(CardShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF151513), P.Surface)))
            .border(1.dp, EdgeLight, CardShape)
            .padding(padding),
        content = content,
    )
}

/** Brilho dourado ambiente que deriva devagar ao fundo. */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier, intensity: Float = 1f) {
    val t = rememberInfiniteTransition(label = "ambient")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val c1 = Offset(w * (0.15f + 0.3f * a), -w * 0.2f)
        drawCircle(Brush.radialGradient(listOf(P.Gold.copy(alpha = 0.12f * intensity), Color.Transparent), c1, w), radius = w, center = c1)
        val c2 = Offset(w * (1.0f - 0.25f * a), w * 0.45f)
        drawCircle(Brush.radialGradient(listOf(P.GoldDeep.copy(alpha = 0.05f * intensity), Color.Transparent), c2, w * 0.7f), radius = w * 0.7f, center = c2)
    }
}

// ───────────────────────────── Texto ─────────────────────────────

@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = P.Muted) =
    Text(text.uppercase(), modifier = modifier, style = Type.Overline, color = color, maxLines = 1, softWrap = false)

/** Título de tela: sobrescrito dourado + título serifado; a última palavra pode vir em itálico dourado. */
@Composable
fun ScreenHeader(overline: String, title: String, modifier: Modifier = Modifier, italicLast: Boolean = false) {
    Column(modifier.padding(top = 18.dp, bottom = 14.dp)) {
        Overline(overline, color = P.Gold)
        Spacer(Modifier.height(12.dp))
        Text(
            buildAnnotatedString {
                val words = title.split(" ")
                if (italicLast && words.size > 1) {
                    append(words.dropLast(1).joinToString(" ") + " ")
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) { append(words.last()) }
                } else append(title)
            },
            style = Type.Display,
        )
    }
}

/**
 * "1h 36m" com números serifados grandes e unidades pequenas em sans, como num relógio fino.
 * Com [animate], o número "conta" até o valor ao aparecer.
 */
@Composable
fun DurationText(
    ms: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.Hero,
    color: Color = P.Text,
    unitColor: Color = P.Muted,
    animate: Boolean = true,
) {
    val anim = remember { Animatable(if (animate) 0f else ms.toFloat()) }
    LaunchedEffect(ms) { anim.animateTo(ms.toFloat(), tween(1400, easing = FastOutSlowInEasing)) }
    val shown = (anim.value / 60_000f).roundToInt().toLong()
    val unitSize = style.fontSize * 0.34f
    Text(
        buildAnnotatedString {
            val h = shown / 60
            val m = shown % 60
            fun unit(u: String) = withStyle(SpanStyle(fontFamily = Inter, fontSize = unitSize, color = unitColor, letterSpacing = 0.sp, fontStyle = FontStyle.Normal)) { append(u) }
            if (h > 0) { append("$h"); unit("h"); if (m > 0) { append(" $m"); unit("m") } }
            else { append("$m"); unit(" min") }
        },
        style = style, color = color, modifier = modifier, maxLines = 1,
    )
}

// ───────────────────────────── Ícones de app ─────────────────────────────

@Composable
fun AppIcon(pkg: String, size: Dp = 40.dp, desaturate: Boolean = false) {
    val apps = LocalApps.current
    val icon by produceState<ImageBitmap?>(null, pkg) { value = withContext(Dispatchers.IO) { apps.icon(pkg) } }
    val shape = RoundedCornerShape(size * 0.28f)
    val a by animateFloatAsState(if (icon != null) 1f else 0f, tween(400), label = "icon")
    Box(Modifier.size(size).clip(shape).background(P.SurfaceHi), contentAlignment = Alignment.Center) {
        icon?.let {
            Image(
                it, null, Modifier.size(size).graphicsLayer { alpha = a },
                colorFilter = if (desaturate) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
            )
        }
    }
}

// ───────────────────────────── Gráficos ─────────────────────────────

/**
 * Anel em forma de mostrador de relógio: 60 marcações, arco dourado em degradê e um
 * ponto de luz pulsando na ponta. Acima de 100%, vira coral.
 */
@Composable
fun DialRing(
    progress: Float,
    modifier: Modifier = Modifier,
    stroke: Dp = 9.dp,
    content: @Composable () -> Unit = {},
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.95f, stiffness = 30f)) }
    val over = progress > 1f
    val glow = rememberInfiniteTransition(label = "glow")
    val g by glow.animateFloat(0.5f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = stroke.toPx()
            val outer = size.minDimension / 2
            val ringR = outer - 20.dp.toPx()
            val c = center
            for (i in 0 until 60) {
                val ang = (i / 60f) * 2 * PI - PI / 2
                val major = i % 5 == 0
                val lit = i / 60f < anim.value
                val r1 = outer - (if (major) 9.dp else 5.dp).toPx()
                val r2 = outer - 1.dp.toPx()
                drawLine(
                    color = when {
                        lit && over -> P.Red.copy(alpha = 0.8f)
                        lit -> P.Gold.copy(alpha = if (major) 0.95f else 0.55f)
                        else -> Color(if (major) 0x38FFF6E6 else 0x18FFF6E6)
                    },
                    start = Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
                    end = Offset(c.x + cos(ang).toFloat() * r2, c.y + sin(ang).toFloat() * r2),
                    strokeWidth = (if (major) 1.6.dp else 1.dp).toPx(), cap = StrokeCap.Round,
                )
            }
            val d = ringR * 2
            val tl = Offset(c.x - ringR, c.y - ringR)
            drawArc(Color(0x10FFF6E6), 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            val sweep = 360f * anim.value
            if (sweep > 0.5f) {
                rotate(-90f) {
                    drawArc(
                        brush = if (over) Brush.sweepGradient(listOf(P.Gold, P.Red, P.Red))
                        else Brush.sweepGradient(listOf(P.GoldDeep.copy(alpha = 0.5f), P.Gold, P.GoldBright)),
                        startAngle = 0f, sweepAngle = sweep, useCenter = false, topLeft = tl, size = Size(d, d),
                        style = Stroke(s, cap = StrokeCap.Round),
                    )
                }
                val ang = (sweep / 360f) * 2 * PI - PI / 2
                val tip = Offset(c.x + cos(ang).toFloat() * ringR, c.y + sin(ang).toFloat() * ringR)
                val tipColor = if (over) P.Red else P.GoldBright
                drawCircle(Brush.radialGradient(listOf(tipColor.copy(alpha = 0.6f * g), Color.Transparent), tip, s * 2.8f), s * 2.8f, tip)
                drawCircle(Color.White.copy(alpha = 0.9f), s * 0.28f, tip)
            }
        }
        content()
    }
}

@Composable
fun LinearBar(progress: Float, modifier: Modifier = Modifier, color: Color = P.Gold, height: Dp = 4.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = 50f), label = "bar")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color(0x14FFF6E6), cornerRadius = r)
        if (p > 0f) {
            val w = (size.width * p).coerceAtLeast(size.height)
            drawRoundRect(
                brush = if (color == P.Gold) Brush.horizontalGradient(listOf(P.GoldDeep, P.Gold, P.GoldBright), endX = w)
                else Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color), endX = w),
                size = Size(w, size.height), cornerRadius = r,
            )
        }
    }
}

/**
 * Gráfico de barras em cápsula. Toque numa barra para ver o valor (com vibração leve).
 * Os pontinhos marcam a meta; barras acima dela ficam coral.
 */
@Composable
fun BarChart(
    values: List<Long>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    goal: Long? = null,
    highlight: Int? = null,
    chartHeight: Dp = 150.dp,
    labelEvery: Int = 1,
    tooltip: (Int) -> String = { formatDuration(values[it]) },
) {
    val max = maxOf(values.maxOrNull() ?: 0L, goal ?: 0L, 1L).toFloat() * 1.12f
    val grow = remember(values.size) { Animatable(0f) }
    LaunchedEffect(values.size) { grow.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 45f)) }
    var selected by remember(values.size) { mutableIntStateOf(highlight ?: -1) }
    val haptic = LocalHapticFeedback.current
    val tipSpace = 36.dp

    Column(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(chartHeight + tipSpace)) {
            val density = LocalDensity.current
            val n = values.size.coerceAtLeast(1)
            val widthPx = with(density) { maxWidth.toPx() }
            val slotPx = widthPx / n
            val chartPx = with(density) { chartHeight.toPx() }
            val tipPx = with(density) { tipSpace.toPx() }
            Canvas(
                Modifier.fillMaxWidth().height(chartHeight).offset(y = tipSpace).pointerInput(values) {
                    detectTapGestures { pos ->
                        val i = (pos.x / slotPx).toInt().coerceIn(0, values.lastIndex)
                        if (i != selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selected = i
                    }
                }
            ) {
                val bw = (slotPx * 0.5f).coerceAtMost(22.dp.toPx())
                goal?.let {
                    val y = size.height * (1 - it / max)
                    var x = 2.dp.toPx()
                    while (x < size.width) { drawCircle(P.GoldDeep.copy(alpha = 0.8f), 0.9.dp.toPx(), Offset(x, y)); x += 6.dp.toPx() }
                }
                values.forEachIndexed { i, v ->
                    // Cada barra cresce um pouco depois da anterior: efeito de onda.
                    val local = (grow.value * (1f + n * 0.035f) - i * 0.035f).coerceIn(0f, 1f)
                    val h = (size.height * (v / max) * local).coerceAtLeast(if (v > 0) bw * 0.5f else 3.dp.toPx())
                    val x = slotPx * i + (slotPx - bw) / 2
                    val over = goal != null && v > goal
                    val isSel = i == selected
                    val brush = when {
                        v == 0L -> Brush.verticalGradient(listOf(Color(0x12FFF6E6), Color(0x12FFF6E6)))
                        isSel && over -> Brush.verticalGradient(listOf(P.Red, P.Red.copy(alpha = 0.65f)))
                        isSel -> Brush.verticalGradient(listOf(P.GoldBright, P.Gold))
                        over -> Brush.verticalGradient(listOf(P.Red.copy(alpha = 0.6f), P.Red.copy(alpha = 0.15f)))
                        else -> Brush.verticalGradient(listOf(P.Gold.copy(alpha = 0.5f), P.GoldDeep.copy(alpha = 0.1f)))
                    }
                    drawRoundRect(brush, Offset(x, size.height - h), Size(bw, h), CornerRadius(bw / 2))
                }
            }
            // Balão com o valor da barra selecionada, que desliza de uma barra para outra.
            if (selected in values.indices && values[selected] > 0) {
                val v = values[selected]
                val targetX = slotPx * selected + slotPx / 2
                val targetY = chartPx * (1 - v / max)
                val ax by animateFloatAsState(targetX, SoftSpring, label = "tipx")
                val ay by animateFloatAsState(targetY, SoftSpring, label = "tipy")
                val boxW = with(density) { 74.dp.toPx() }
                Box(
                    Modifier
                        .offset { IntOffset((ax - boxW / 2).coerceIn(0f, widthPx - boxW).roundToInt(), (ay + tipPx - with(density) { 32.dp.toPx() }).roundToInt().coerceAtLeast(0)) }
                        .width(74.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(P.SurfaceHi)
                        .border(1.dp, P.StrokeHi, RoundedCornerShape(10.dp))
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tooltip(selected), style = Type.SmallStrong.copy(fontSize = 12.sp), color = P.Text, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                val c by animateColorAsState(if (i == selected) P.Gold else P.Faint, label = "lbl")
                Text(
                    if (i % labelEvery == 0 || i == selected) l else "",
                    Modifier.weight(1f), style = Type.Overline.copy(letterSpacing = 0.sp, fontSize = 10.5.sp),
                    color = c, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

// ───────────────────────────── Blocos ─────────────────────────────

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = P.Text, sub: String? = null, serif: Boolean = true) {
    Column(modifier) {
        Text(label.uppercase(), style = Type.Overline.copy(letterSpacing = 1.1.sp), color = P.Muted, maxLines = 1, softWrap = false)
        Spacer(Modifier.height(10.dp))
        Text(
            value, style = if (serif) Type.Number else Type.Title.copy(fontSize = 18.sp), color = valueColor,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = if (serif) Modifier else Modifier.height(36.dp).padding(top = 9.dp),
        )
        sub?.let { Spacer(Modifier.height(4.dp)); Text(it, style = Type.Small, color = P.Muted, maxLines = 2) }
    }
}

@Composable
fun GoldButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val shine = rememberInfiniteTransition(label = "shine")
    val sx by shine.animateFloat(-0.5f, 1.5f, infiniteRepeatable(tween(4200, delayMillis = 1800, easing = FastOutSlowInEasing)), label = "sx")
    Row(
        modifier
            .height(60.dp)
            .pressable(enabled, onClick = onClick)
            .clip(shape)
            .background(if (enabled) P.GoldBrush else Brush.linearGradient(listOf(P.SurfaceHi, P.SurfaceHi)))
            .drawBehind {
                if (enabled) {
                    // Reflexo de luz que atravessa o botão de tempos em tempos.
                    val x = size.width * sx
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent),
                        start = Offset(x - 140f, 0f), end = Offset(x + 140f, size.height)))
                }
            }
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon?.let { Icon(it, null, tint = P.Bg, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, style = Type.BodyStrong.copy(fontWeight = FontWeight.SemiBold), color = if (enabled) P.Bg else P.Faint)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = P.Text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .height(56.dp)
            .pressable(onClick = onClick)
            .clip(shape)
            .border(1.dp, P.StrokeHi, shape)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon?.let { Icon(it, null, tint = color, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = Type.BodyStrong, color = color)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val bg by animateColorAsState(if (selected) P.Gold else P.SurfaceHi, tween(260), label = "chipbg")
    val fg by animateColorAsState(if (selected) P.Bg else P.Text, tween(260), label = "chipfg")
    val stroke by animateColorAsState(if (selected) P.Gold else P.Stroke, tween(260), label = "chipst")
    Box(
        Modifier
            .pressable(scaleTo = 0.93f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(1.dp, stroke, shape)
            .padding(horizontal = 15.dp, vertical = 10.dp),
    ) { Text(text, style = Type.SmallStrong, color = fg) }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color = P.Gold, size: Dp = 42.dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(Brush.radialGradient(listOf(tint.copy(alpha = 0.2f), tint.copy(alpha = 0.05f))))
            .border(1.dp, tint.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.46f)) }
}

@Composable
fun RowScope.Divider() = Box(
    Modifier.width(1.dp).height(52.dp).background(Brush.verticalGradient(listOf(Color.Transparent, P.StrokeHi, Color.Transparent)))
)

@Composable
fun Hairline(modifier: Modifier = Modifier) = Box(
    modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, P.StrokeHi, Color.Transparent)))
)
