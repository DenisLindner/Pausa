package com.denlide.pausa.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.denlide.pausa.data.MonthReport
import com.denlide.pausa.ui.MainViewModel
import com.denlide.pausa.ui.components.AppIcon
import com.denlide.pausa.ui.components.BarChart
import com.denlide.pausa.ui.components.Card
import com.denlide.pausa.ui.components.DurationText
import com.denlide.pausa.ui.components.Hairline
import com.denlide.pausa.ui.components.LinearBar
import com.denlide.pausa.ui.components.LocalApps
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.Stat
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.components.pressable
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.monthName
import com.denlide.pausa.ui.monthTitle
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Type
import com.denlide.pausa.ui.weekdayShort
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(vm: MainViewModel) {
    val month by vm.month.collectAsState()
    val report by vm.report.collectAsState()
    val first by vm.firstMonth.collectAsState()
    val settings by vm.settings.collectAsState()
    val goalMs = settings.goalMin * 60_000L

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.padding(top = 18.dp, bottom = 14.dp).enter(0), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Overline("Relatório mensal", color = P.Gold)
                    Spacer(Modifier.height(12.dp))
                    // O nome do mês desliza para o lado ao trocar de mês.
                    AnimatedContent(
                        month,
                        transitionSpec = {
                            val d = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(300)) + slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 300f)) { d * it / 3 }) togetherWith
                                (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { -d * it / 4 })
                        },
                        label = "month",
                    ) { m ->
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) { append(monthTitle(m)) }
                            },
                            style = Type.Display,
                        )
                    }
                }
                RoundIcon(Icons.Rounded.ChevronLeft, enabled = month > first) { vm.setMonth(month.minusMonths(1)) }
                Spacer(Modifier.width(10.dp))
                RoundIcon(Icons.Rounded.ChevronRight, enabled = month < YearMonth.now()) { vm.setMonth(month.plusMonths(1)) }
            }
        }

        val r = report
        when {
            r == null -> item { Box(Modifier.fillMaxWidth().height(260.dp)) }
            r.trackedDays == 0 -> item {
                Card(Modifier.enter(1)) {
                    Text("Sem dados neste mês", style = Type.Lead)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "O Pausa guarda o seu uso a partir do dia em que foi instalado (e recupera os últimos dias que o Android ainda tem). Volte no fim do mês para ver o relatório completo.",
                        style = Type.Small, color = P.Muted,
                    )
                }
            }
            else -> report(r, goalMs)
        }
    }
}

private fun LazyListScope.report(r: MonthReport, goalMs: Long) {
    val today = LocalDate.now()
    item(key = "hero${r.month}") { HeroCard(r) }
    item(key = "insight${r.month}") { InsightCard(r) }
    item(key = "chart${r.month}") {
        Card(Modifier.enter(3)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Dia a dia", style = Type.Lead, modifier = Modifier.weight(1f))
                Text("··· meta ${formatDuration(goalMs)}", style = Type.Small, color = P.GoldDeep)
            }
            Spacer(Modifier.height(6.dp))
            Text("Toque numa barra para ver o dia.", style = Type.Small, color = P.Faint)
            Spacer(Modifier.height(6.dp))
            BarChart(
                r.days.map { it.totalMs }, r.days.map { "${it.date.dayOfMonth}" },
                goal = goalMs, chartHeight = 150.dp, labelEvery = 5,
                highlight = r.days.indexOfFirst { it.date == today }.takeIf { it >= 0 },
                tooltip = { i -> "${r.days[i].date.dayOfMonth} · ${formatDuration(r.days[i].totalMs)}" },
            )
        }
    }
    item(key = "grid1${r.month}") {
        Row(Modifier.enter(4), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.weight(1f)) { Stat("Desbloqueios", "${r.avgUnlocks}", sub = "por dia, em média") }
            Card(Modifier.weight(1f)) { Stat("Pausas", "${r.blocks}", valueColor = P.GoldBright, sub = "vezes que o limite te segurou") }
        }
    }
    item(key = "grid2${r.month}") {
        val complete = r.trackedDays - if (r.days.any { it.date == today }) 1 else 0
        Row(Modifier.enter(5), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.weight(1f)) { Stat("Na meta", "${r.daysWithinGoal}", valueColor = P.Green, sub = "de $complete dias completos") }
            Card(Modifier.weight(1f)) { Stat("Fim de semana", formatDuration(r.weekendAvgMs), sub = "vs ${formatDuration(r.weekdayAvgMs)} nos dias úteis") }
        }
    }
    if (r.lightest != null && r.heaviest != null) item(key = "days${r.month}") {
        Card(Modifier.enter(6)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Overline("Dia mais leve")
                    Spacer(Modifier.height(10.dp))
                    DurationText(r.lightest.totalMs, style = Type.Number, color = P.Green, animate = false)
                    Spacer(Modifier.height(2.dp))
                    Text("${weekdayShort(r.lightest.date)}, ${r.lightest.date.dayOfMonth}", style = Type.Small, color = P.Muted)
                }
                Column(Modifier.weight(1f)) {
                    Overline("Dia mais intenso")
                    Spacer(Modifier.height(10.dp))
                    DurationText(r.heaviest.totalMs, style = Type.Number, color = P.Red, animate = false)
                    Spacer(Modifier.height(2.dp))
                    Text("${weekdayShort(r.heaviest.date)}, ${r.heaviest.date.dayOfMonth}", style = Type.Small, color = P.Muted)
                }
            }
        }
    }
    if (r.topApps.isNotEmpty()) {
        item(key = "toph${r.month}") {
            Text(
                buildAnnotatedString {
                    append("Para onde foi o seu ")
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) { append("tempo") }
                },
                style = Type.Lead, modifier = Modifier.padding(top = 14.dp, start = 4.dp).enter(7),
            )
        }
        item(key = "top${r.month}") {
            Card(Modifier.enter(8), padding = 8.dp) {
                val apps = LocalApps.current
                val top = r.topApps.first().ms.toFloat()
                r.topApps.forEachIndexed { i, a ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 14.dp))
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", style = Type.Number.copy(fontSize = Type.Lead.fontSize, fontStyle = FontStyle.Italic), color = if (i == 0) P.Gold else P.Faint, modifier = Modifier.width(28.dp))
                        AppIcon(a.pkg, 38.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(apps.label(a.pkg), style = Type.BodyStrong, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatDuration(a.ms), style = Type.BodyStrong)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearBar(a.ms / top, height = 3.dp, color = if (i == 0) P.Gold else P.Muted)
                            Spacer(Modifier.height(6.dp))
                            val share = if (r.totalMs > 0) (a.ms * 100.0 / r.totalMs).roundToInt() else 0
                            Text("$share% do total · ${formatDuration(a.ms / r.trackedDays.coerceAtLeast(1))} por dia", style = Type.Small, color = P.Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(r: MonthReport) {
    Card(Modifier.enter(1), padding = 26.dp) {
        Overline("Total no mês")
        Spacer(Modifier.height(14.dp))
        DurationText(r.totalMs)
        Spacer(Modifier.height(8.dp))
        Text("em ${r.trackedDays} ${if (r.trackedDays == 1) "dia registrado" else "dias registrados"}", style = Type.Small, color = P.Muted)
        Spacer(Modifier.height(24.dp))
        Hairline()
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Overline("Média diária")
                Spacer(Modifier.height(10.dp))
                DurationText(r.avgMs, style = Type.Number)
            }
            r.prevAvgMs?.takeIf { it > 0 }?.let { prev ->
                val pct = ((r.avgMs - prev) * 100.0 / prev).roundToInt()
                val better = pct <= 0
                Column(Modifier.weight(1f)) {
                    Overline("vs ${monthName(r.month.minusMonths(1))}")
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (better) Icons.Rounded.SouthEast else Icons.Rounded.NorthEast, null, tint = if (better) P.Green else P.Red, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${abs(pct)}%", style = Type.Number, color = if (better) P.Green else P.Red)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightCard(r: MonthReport) {
    val days = r.totalMs / 86_400_000.0
    val extra = r.prevAvgMs?.takeIf { it > 0 }?.let { prev ->
        val diff = prev - r.avgMs
        val total = diff * r.trackedDays
        when {
            diff > 60_000 -> "São ${formatDuration(diff)} a menos por dia que no mês anterior: ${formatDuration(total)} devolvidas para a sua vida."
            diff < -60_000 -> "São ${formatDuration(-diff)} a mais por dia que no mês anterior. Que tal um limite novo para o app que mais cresceu?"
            else -> "Praticamente o mesmo ritmo do mês anterior."
        }
    }
    val shape = RoundedCornerShape(30.dp)
    Column(
        Modifier.enter(2).fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(P.Gold.copy(alpha = 0.13f), P.Gold.copy(alpha = 0.03f))))
            .border(1.dp, Brush.verticalGradient(listOf(P.Gold.copy(alpha = 0.35f), P.Gold.copy(alpha = 0.08f))), shape)
            .padding(24.dp)
    ) {
        Overline("Em perspectiva", color = P.Gold)
        Spacer(Modifier.height(14.dp))
        Text(
            buildAnnotatedString {
                append("Em ${monthName(r.month)}, você passou ")
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) {
                    append(if (days >= 1) "${"%.1f".format(days).replace('.', ',')} dias inteiros" else formatDuration(r.totalMs))
                }
                append(" com o celular na mão.")
            },
            style = Type.Lead.copy(fontSize = Type.Lead.fontSize * 1.12f, lineHeight = Type.Lead.lineHeight * 1.12f),
        )
        extra?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, style = Type.Small, color = P.Muted)
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).pressable(enabled, scaleTo = 0.88f, onClick = onClick).clip(CircleShape)
            .background(P.Surface).border(1.dp, if (enabled) P.StrokeHi else P.Stroke, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) P.Text else P.Faint, modifier = Modifier.size(22.dp)) }
}
