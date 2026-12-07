package app.pausa.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.Apps
import app.pausa.data.Insights
import app.pausa.data.Quotes
import app.pausa.data.Wrapped
import app.pausa.ui.*
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

private const val SLIDE_MS = 7_000

@Composable
fun WrappedScreen(year: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onClose)
    val data by produceState<Wrapped?>(null, year) { value = Insights.wrapped(ctx, year) }
    val w = data

    Box(Modifier.fillMaxSize().background(P.Bg)) {
        when {
            w == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = P.Violet)
            w.summary.days == 0 -> Empty(year, onClose)
            else -> Story(w, onClose)
        }
    }
}

@Composable
private fun Empty(year: Int, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Ainda não há dados de $year", color = P.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Pill("Fechar", selected = true, onClick = onClose)
    }
}

private class Slide(val colors: List<Color>, val content: @Composable () -> Unit)

@Composable
private fun Story(w: Wrapped, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val slides = remember(w) { buildSlides(w, ctx, onClose) }
    var page by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(page) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(SLIDE_MS, easing = LinearEasing))
        if (page < slides.lastIndex) page++
    }

    val bg = slides[page].colors
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bg))
            .pointerInput(slides.size) {
                detectTapGestures { o ->
                    if (o.x < size.width / 3f) { if (page > 0) page-- }
                    else if (page < slides.lastIndex) page++
                }
            },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = { (fadeIn(tween(450)) + scaleIn(tween(450), initialScale = 0.96f)) togetherWith fadeOut(tween(250)) },
            label = "slide",
        ) { i ->
            Box(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 72.dp), contentAlignment = Alignment.CenterStart) {
                slides[i].content()
            }
        }

        // Barras de progresso e botão fechar.
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                slides.indices.forEach { i ->
                    val f = when {
                        i < page -> 1f
                        i == page -> progress.value
                        else -> 0f
                    }
                    Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(Color.White))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pausa · Retrospectiva ${w.year}", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.2f)).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}

// ---------- Slides ----------

private val dark = Color(0xFF0A0A0F)

private fun buildSlides(w: Wrapped, ctx: android.content.Context, onClose: () -> Unit): List<Slide> {
    val s = w.summary
    val out = mutableListOf<Slide>()
    val nextYear = w.year + 1

    out += Slide(listOf(Color(0xFF2B1F6B), dark)) {
        Column {
            Kicker("Sua retrospectiva")
            Text("${w.year}", color = Color.White, fontSize = 112.sp, fontWeight = FontWeight.Black, letterSpacing = (-4).sp)
            Body("Um ano inteiro de toques, rolagens e pausas. Vamos ver como foi.")
            val from = s.trackedFrom
            if (from != null && from != LocalDate.of(w.year, 1, 1)) {
                Spacer(Modifier.height(10.dp))
                Small("Dados desde ${from.dayOfMonth} de ${monthName(java.time.YearMonth.from(from))}.")
            }
        }
    }

    val hours = s.total / 3_600_000L
    out += Slide(listOf(Color(0xFF0F5E52), dark)) {
        Column {
            Kicker("Tempo de tela no ano")
            CountUp(hours) { "${fmtInt(it)} h" }
            Body(
                if (hours >= 24) "Isso equivale a ${fmtInt(hours / 24)} dias inteiros com o celular na mão."
                else "Um começo tranquilo."
            )
            Spacer(Modifier.height(10.dp))
            Small("Média de ${fmt(s.avg)} por dia.")
        }
    }

    s.apps.firstOrNull()?.let { top ->
        val pct = if (s.total > 0) (top.ms * 100 / s.total) else 0
        out += Slide(listOf(Color(0xFF6B1F45), dark)) {
            Column {
                Kicker("Seu app do ano")
                AppIcon(top.pkg, 112.dp)
                Spacer(Modifier.height(20.dp))
                Text(Apps.label(ctx, top.pkg), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold, lineHeight = 46.sp)
                Body("${fmtHours(top.ms)} — $pct% de todo o seu tempo de tela.")
            }
        }
    }

    if (s.apps.size >= 3) {
        out += Slide(listOf(Color(0xFF1F3F7A), dark)) {
            Column {
                Kicker("Seus 5 mais usados")
                Spacer(Modifier.height(12.dp))
                s.apps.take(5).forEachIndexed { i, a ->
                    Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", color = Color.White.copy(alpha = 0.6f), fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(36.dp))
                        AppIcon(a.pkg, 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(Apps.label(ctx, a.pkg), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(fmtHours(a.ms), color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                    }
                }
            }
        }
    }

    val tracked = w.months.filter { it.second != null }
    if (tracked.size >= 2) {
        val busiest = tracked.maxBy { it.second!! }
        val calmest = tracked.minBy { it.second!! }
        out += Slide(listOf(Color(0xFF6B4A12), dark)) {
            Column {
                Kicker("Mês a mês")
                Text(monthName(busiest.first).replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Body("foi seu mês mais intenso, com ${fmt(busiest.second!!)} por dia. O mais leve: ${monthName(calmest.first)}, com ${fmt(calmest.second!!)}.")
                Spacer(Modifier.height(28.dp))
                MonthBars(w.months.map { it.second ?: 0L }, w.months.indexOf(busiest))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    w.months.forEach { Text(monthShort(it.first).take(1).uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp) }
                }
            }
        }
    }

    val wd = s.weekdayAvg
    if (wd.count { it != null } >= 5) {
        val top = wd.indices.filter { wd[it] != null }.maxBy { wd[it]!! }
        val low = wd.indices.filter { wd[it] != null }.minBy { wd[it]!! }
        out += Slide(listOf(Color(0xFF3B2A7A), dark)) {
            Column {
                Kicker("Seu dia mais conectado")
                Text(weekdayName(DayOfWeek.of(top + 1)).replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Body("Em média ${fmt(wd[top]!!)} de tela. O dia mais tranquilo é ${weekdayName(DayOfWeek.of(low + 1))}, com ${fmt(wd[low]!!)}.")
            }
        }
    }

    if (s.unlocks > 0) {
        out += Slide(listOf(Color(0xFF0F4A6B), dark)) {
            Column {
                Kicker("Desbloqueios")
                CountUp(s.unlocks.toLong()) { fmtInt(it) }
                Body("Cerca de ${fmtInt((s.unlocks / s.days).toLong())} vezes por dia você pegou o celular e desbloqueou a tela.")
            }
        }
    }

    out += Slide(listOf(Color(0xFF145C3A), dark)) {
        Column {
            Kicker("Em relação a ${w.year - 1}")
            val change = pctChange(s.avg, w.prevYearAvg)
            if (change != null) {
                Text(
                    "${if (change > 0) "+" else if (change < 0) "−" else ""}${abs(change)}%",
                    color = if (change <= 0) P.Mint else P.Pink, fontSize = 88.sp, fontWeight = FontWeight.Black, letterSpacing = (-3).sp,
                )
                val diff = abs(s.avg - (w.prevYearAvg ?: 0))
                Body(
                    if (change <= 0) "Você usou o celular ${fmt(diff)} a menos por dia. Isso é tempo de volta para você."
                    else "Foram ${fmt(diff)} a mais por dia. Em $nextYear dá para inverter isso."
                )
            } else {
                Text("Primeiro ano", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Body("Este é o seu primeiro ano com o Pausa. Na próxima retrospectiva, a gente compara.")
            }
        }
    }

    val q = Quotes.random()
    out += Slide(listOf(Color(0xFF2B1F6B), dark)) {
        Column {
            Text("“${q.text}”", color = Color.White, fontSize = 26.sp, lineHeight = 34.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            Small("— ${q.author}${q.source?.let { ", $it" } ?: ""}")
            Spacer(Modifier.height(48.dp))
            Text("Que $nextYear seja mais seu.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Pill("Fechar", selected = true, onClick = onClose)
        }
    }
    return out
}

@Composable
private fun Kicker(text: String) {
    Text(text.uppercase(), color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Body(text: String) {
    Spacer(Modifier.height(8.dp))
    Text(text, color = Color.White.copy(alpha = 0.9f), fontSize = 20.sp, lineHeight = 28.sp)
}

@Composable
private fun Small(text: String) = Text(text, color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)

@Composable
private fun CountUp(target: Long, format: (Long) -> String) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(target) { a.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
    Text(
        format((target * a.value).toLong()), color = Color.White, fontSize = 76.sp,
        fontWeight = FontWeight.Black, letterSpacing = (-3).sp, maxLines = 1,
    )
}

@Composable
private fun MonthBars(values: List<Long>, highlight: Int) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
    Canvas(Modifier.fillMaxWidth().height(140.dp).padding(bottom = 8.dp)) {
        val slot = size.width / values.size
        val bw = slot * 0.55f
        values.forEachIndexed { i, v ->
            val h = maxOf(size.height * v / max * a.value, 3.dp.toPx())
            drawRoundRect(
                if (i == highlight) Color.White else Color.White.copy(alpha = 0.35f),
                Offset(i * slot + (slot - bw) / 2, size.height - h), Size(bw, h), CornerRadius(bw / 2),
            )
        }
    }
}
