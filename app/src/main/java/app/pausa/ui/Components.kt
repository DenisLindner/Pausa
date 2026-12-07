package app.pausa.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.pausa.data.Apps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Formatação ----------

val PtBr: Locale = Locale.forLanguageTag("pt-BR")

fun fmt(ms: Long): String {
    if (ms <= 0) return "0m"
    if (ms < 60_000) return "<1m"
    val m = ms / 60_000
    val h = m / 60
    val r = m % 60
    return when {
        h == 0L -> "${m}m"
        r == 0L -> "${h}h"
        else -> "${h}h ${r.toString().padStart(2, '0')}m"
    }
}

fun fmtMin(min: Int) = fmt(min * 60_000L)

fun fmtClock(minOfDay: Int) = "%02d:%02d".format(minOfDay / 60 % 24, minOfDay % 60)

private val dayFmt = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PtBr)

fun dayTitle(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Hoje"
        today.minusDays(1) -> "Ontem"
        else -> d.format(dayFmt).replaceFirstChar { it.uppercase() }.replace(".", "")
    }
}

val DayLetters = listOf("S", "T", "Q", "Q", "S", "S", "D")
val DayShort = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

// ---------- Estado ----------

/** Incrementa sempre que a tela volta ao primeiro plano — usado para recarregar dados. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

@Composable
fun <T> rememberOnResume(read: () -> T): T {
    var value by remember { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { value = read() }
    return value
}

// ---------- Estrutura ----------

@Composable
fun ScreenList(bottom: Dp, content: LazyListScope.() -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top + 16.dp, bottom = bottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun Header(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = P.Text, letterSpacing = (-0.5).sp)
            if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = P.Muted)
        }
        actions()
    }
}

@Composable
fun PCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(P.Surface)
            .border(1.dp, P.Stroke, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun RoundIcon(icon: ImageVector, enabled: Boolean = true, tint: Color = P.Text, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(P.Surface)
            .border(1.dp, P.Stroke, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) tint else P.Faint, modifier = Modifier.size(22.dp)) }
}

@Composable
fun SectionTitle(text: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.Text, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun Label(text: String) = Text(text, fontSize = 13.sp, color = P.Muted, fontWeight = FontWeight.Medium)

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    PCard(modifier, padding = 16.dp) {
        BasicText(
            value, maxLines = 1,
            style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = P.Text),
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp),
        )
        Spacer(Modifier.height(2.dp))
        BasicText(
            label, maxLines = 1,
            style = TextStyle(fontSize = 12.sp, color = P.Muted),
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
        )
    }
}

@Composable
fun Pill(
    text: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) P.Violet else P.Surface2, label = "pill")
    val fg by animateColorAsState(if (selected) Color.White else P.Text, label = "pillFg")
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            if (text.isNotEmpty()) Spacer(Modifier.width(6.dp))
        }
        if (text.isNotEmpty()) Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Botão grande e largo, usado para ações principais de cada tela. */
@Composable
fun WideButton(text: String, icon: ImageVector? = null, primary: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(if (primary) P.Violet else P.Surface)
            .border(1.dp, if (primary) Color.Transparent else P.Stroke, shape)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (primary) Color.White else P.Violet, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = if (primary) Color.White else P.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AppIcon(pkg: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState(Apps.cachedIcon(pkg), pkg) {
        if (value == null) value = withContext(Dispatchers.IO) { Apps.icon(ctx, pkg) }
    }
    val b = bmp
    if (b != null) Image(b, null, modifier.size(size))
    else Box(modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(P.Surface2))
}

@Composable
fun ProgressLine(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "progress")
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(P.Surface2)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(CircleShape).background(color))
    }
}

@Composable
fun AppRow(
    pkg: String,
    ms: Long,
    fraction: Float,
    color: Color,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val ctx = LocalContext.current
    PCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(pkg, 42.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        remember(pkg) { Apps.label(ctx, pkg) },
                        Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        color = P.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(fmt(ms), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = P.Text)
                }
                Spacer(Modifier.height(8.dp))
                ProgressLine(fraction, color)
                if (subtitle != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(subtitle, fontSize = 12.sp, color = P.Muted)
                }
            }
        }
    }
}

/** Faixa de aviso clicável (ex.: bloqueio desativado). */
@Composable
fun Banner(icon: ImageVector, title: String, text: String, color: Color = P.Amber, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = P.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(text, color = P.Muted, fontSize = 13.sp)
        }
    }
}

// ---------- Gráficos ----------

/** Anel segmentado com animação de entrada. */
@Composable
fun Donut(
    parts: List<Pair<Long, Color>>,
    modifier: Modifier = Modifier,
    stroke: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    Box(
        modifier.drawBehind {
            val sw = stroke.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val arc = Size(size.width - sw, size.height - sw)
            drawArc(P.Surface2, 0f, 360f, false, tl, arc, style = Stroke(sw))
            val total = parts.sumOf { it.first }.toFloat()
            if (total <= 0f) return@drawBehind
            val gap = if (parts.size > 1) 2f else 0f
            var start = -90f
            parts.forEach { (v, c) ->
                val sweep = 360f * v / total * anim.value
                if (sweep - gap > 0.3f) drawArc(c, start + gap / 2, sweep - gap, false, tl, arc, style = Stroke(sw))
                start += sweep
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun HourBars(hourly: LongArray, highlight: Int?, modifier: Modifier = Modifier) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val max = (hourly.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val n = 24
            val gap = 3.dp.toPx()
            val bw = (size.width - gap * (n - 1)) / n
            val minH = 3.dp.toPx()
            for (i in 0 until n) {
                val h = maxOf(size.height * hourly[i] / max * anim.value, minH)
                val color = when {
                    hourly[i] == 0L -> P.Surface2
                    i == highlight -> P.Violet
                    else -> P.Violet.copy(alpha = 0.45f)
                }
                drawRoundRect(color, Offset(i * (bw + gap), size.height - h), Size(bw, h), CornerRadius(bw / 2))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0h", "6h", "12h", "18h", "24h").forEach { Text(it, fontSize = 11.sp, color = P.Faint) }
        }
    }
}

/** Barras por dia com linha tracejada de média. Toque numa barra para selecionar. */
@Composable
fun DayBars(
    values: List<Long>,
    labels: List<String>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = P.Violet,
) {
    if (values.isEmpty()) return
    val tm = rememberTextMeasurer()
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val avg = values.sum() / values.size
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(170.dp)
            .pointerInput(values.size, selected) {
                detectTapGestures { o ->
                    val i = (o.x / (size.width.toFloat() / values.size)).toInt().coerceIn(0, values.lastIndex)
                    onSelect(if (i == selected) null else i)
                }
            },
    ) {
        val labelH = 22.dp.toPx()
        val chartH = size.height - labelH
        val slot = size.width / values.size
        val bw = slot * if (values.size > 10) 0.62f else 0.46f
        values.forEachIndexed { i, v ->
            val h = maxOf(chartH * v / max * anim.value, 4.dp.toPx())
            val x = i * slot + (slot - bw) / 2
            val c = if (selected == null || selected == i) color else color.copy(alpha = 0.28f)
            drawRoundRect(c, Offset(x, chartH - h), Size(bw, h), CornerRadius(minOf(bw / 2, 7.dp.toPx())))
            val l = labels.getOrNull(i).orEmpty()
            if (l.isNotEmpty()) {
                val m = tm.measure(l, TextStyle(fontSize = 11.sp, color = if (i == selected) P.Text else P.Faint))
                drawText(m, topLeft = Offset(i * slot + slot / 2 - m.size.width / 2, chartH + 6.dp.toPx()))
            }
        }
        if (avg > 0) {
            val y = chartH - chartH * avg / max
            drawLine(
                P.Mint.copy(alpha = 0.8f), Offset(0f, y), Offset(size.width, y),
                strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            )
        }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))
