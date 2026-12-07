package app.pausa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.Insights
import app.pausa.data.Period
import app.pausa.data.PeriodType
import app.pausa.data.Summary
import app.pausa.ui.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun HistoryScreen(bottom: Dp, openApp: (String) -> Unit, openWrapped: (Int) -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    var type by rememberSaveable { mutableStateOf(PeriodType.WEEK) }
    var startDay by rememberSaveable { mutableLongStateOf(Period.current(PeriodType.WEEK).start.toEpochDay()) }
    val period = Period(type, LocalDate.ofEpochDay(startDay))

    // Pedido vindo de uma notificação ("seu resumo de novembro está pronto").
    val request by DeepLink.history.collectAsState()
    LaunchedEffect(request) {
        request?.let { type = it.type; startDay = it.start.toEpochDay(); DeepLink.history.value = null }
    }

    val tick = rememberResumeTick()
    var cur by remember { mutableStateOf<Summary?>(null) }
    var prev by remember { mutableStateOf<Summary?>(null) }
    var months by remember { mutableStateOf<List<Pair<YearMonth, Long?>>>(emptyList()) }
    var trend by remember { mutableStateOf<List<Pair<YearMonth, Long?>>>(emptyList()) }
    var selected by remember(period) { mutableStateOf<Int?>(null) }

    LaunchedEffect(period, tick) {
        cur = Insights.summary(ctx, period)
        prev = Insights.summary(ctx, period.prev)
        months = if (type == PeriodType.WEEK || type == PeriodType.MONTH) emptyList() else Insights.monthAverages(ctx, period.months)
        trend = if (type == PeriodType.MONTH) {
            val m = YearMonth.from(period.start)
            Insights.monthAverages(ctx, (5 downTo 0).map { m.minusMonths(it.toLong()) })
        } else emptyList()
    }
    val s = cur?.takeIf { it.period == period }
    val p = prev?.takeIf { it.period == period.prev }

    // Gráfico principal: dias (semana/mês) ou média de cada mês (trimestre/semestre/ano).
    val byMonth = type != PeriodType.WEEK && type != PeriodType.MONTH
    val values: List<Long>
    val labels: List<String>
    if (byMonth) {
        values = months.map { it.second ?: 0L }
        labels = months.map { if (months.size > 6) monthShort(it.first).take(1).uppercase() else monthShort(it.first) }
    } else {
        val dates = period.dates
        values = dates.map { s?.daily?.get(it) ?: 0L }
        labels = dates.map { d ->
            if (type == PeriodType.WEEK) DayLetters[d.dayOfWeek.value - 1]
            else if (d.dayOfMonth == 1 || d.dayOfMonth % 5 == 0) d.dayOfMonth.toString() else ""
        }
    }

    ScreenList(bottom) {
        item { Header("Histórico", "Seu uso ao longo do tempo") }

        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PeriodType.entries.forEach { t ->
                    Pill(t.label, selected = t == type) {
                        type = t
                        startDay = Period.current(t).start.toEpochDay()
                    }
                }
            }
        }

        // Retrospectiva: disponível em dezembro (ano atual) e em janeiro (ano anterior).
        val wrappedYear = when (today.monthValue) {
            12 -> today.year
            1 -> today.year - 1
            else -> null
        }
        if (wrappedYear != null && type != PeriodType.YEAR) {
            item { WrappedBanner(wrappedYear) { openWrapped(wrappedYear) } }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft) { startDay = period.prev.start.toEpochDay() }
                Text(
                    period.title(), Modifier.weight(1f), textAlign = TextAlign.Center,
                    color = P.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                )
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, enabled = period.next.start <= today) {
                    startDay = period.next.start.toEpochDay()
                }
            }
        }

        item {
            PCard(padding = 20.dp) {
                val selLabel: String?
                val selValue: Long?
                if (selected != null && byMonth) {
                    val m = months.getOrNull(selected!!)
                    selLabel = m?.let { "Média em " + monthName(it.first) }
                    selValue = m?.second ?: 0L
                } else if (selected != null) {
                    val d = period.dates.getOrNull(selected!!)
                    selLabel = d?.let { dayTitle(it) }
                    selValue = values.getOrNull(selected!!)
                } else {
                    selLabel = null; selValue = null
                }
                Label(selLabel ?: "Média diária")
                Text(
                    fmt(selValue ?: s?.avg ?: 0L), fontSize = 36.sp, fontWeight = FontWeight.SemiBold,
                    color = P.Text, letterSpacing = (-1).sp,
                )
                if (s != null && selLabel == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Total ${fmtHours(s.total)}", fontSize = 13.sp, color = P.Muted)
                        val change = pctChange(s.avg, p?.takeIf { it.days > 0 }?.avg)
                        if (change != null && s.days > 0) {
                            Spacer(Modifier.width(10.dp))
                            ChangeChip(change, "vs. ${period.prev.short()}")
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                key(period) { DayBars(values, labels, selected, { selected = it }) }
            }
        }

        if (s != null && s.days == 0) {
            item {
                PCard { Text("Sem registros neste período.", color = P.Muted, fontSize = 14.sp) }
            }
            return@ScreenList
        }

        if (type == PeriodType.YEAR && s != null) {
            item {
                WideButton("Ver Retrospectiva ${period.start.year}", Icons.Rounded.AutoAwesome, primary = true) {
                    openWrapped(period.start.year)
                }
            }
        }

        if (type == PeriodType.MONTH && trend.count { it.second != null } >= 2) {
            item { MonthTrendCard(trend) }
        }

        if (s != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(fmtInt((s.unlocks / s.days).toLong()), "Desbloqueios/dia", Modifier.weight(1f))
                    StatTile(fmtInt((s.opens / s.days).toLong()), "Aberturas/dia", Modifier.weight(1f))
                }
            }
            val busy = s.busiest
            val calm = s.calmest
            if (busy != null && calm != null && busy.first != calm.first) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(fmt(busy.second), "Mais intenso · ${shortDay(busy.first)}", Modifier.weight(1f))
                        StatTile(fmt(calm.second), "Mais leve · ${shortDay(calm.first)}", Modifier.weight(1f))
                    }
                }
            }
        }

        item { SectionTitle("Apps mais usados") }

        val apps = s?.apps.orEmpty().take(30)
        val maxMs = apps.firstOrNull()?.ms ?: 1L
        itemsIndexed(apps, key = { _, a -> a.pkg }) { i, a ->
            val avg = s!!.appAvg(a.pkg) ?: 0L
            val prevAvg = p?.takeIf { it.days > 0 }?.let { it.appAvg(a.pkg) ?: 0L }
            val change = pctChange(avg, prevAvg)
            val sub = buildString {
                append("${fmt(avg)}/dia")
                when {
                    prevAvg == null -> Unit
                    prevAvg == 0L -> append(" · novo")
                    change != null && change != 0 -> append(" · ${if (change > 0) "↑" else "↓"} ${abs(change)}%")
                }
            }
            AppRow(
                pkg = a.pkg,
                ms = a.ms,
                fraction = a.ms.toFloat() / maxMs,
                color = P.chart.getOrElse(i) { P.Violet.copy(alpha = 0.55f) },
                subtitle = sub,
            ) { openApp(a.pkg) }
        }
    }
}

private fun shortDay(d: LocalDate) = "${d.dayOfMonth}/${d.monthValue}"

/** Verde quando o uso caiu, rosa quando subiu. */
@Composable
fun ChangeChip(change: Int, suffix: String) {
    val color = when {
        change < 0 -> P.Mint
        change > 0 -> P.Pink
        else -> P.Muted
    }
    val arrow = when {
        change < 0 -> "↓"
        change > 0 -> "↑"
        else -> "="
    }
    Text(
        "$arrow ${abs(change)}% $suffix",
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
        color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun MonthTrendCard(trend: List<Pair<YearMonth, Long?>>) {
    val current = trend.last()
    val curAvg = current.second ?: 0L
    val previous = trend.dropLast(1).mapNotNull { it.second }
    val base = if (previous.isEmpty()) null else previous.sum() / previous.size
    val change = pctChange(curAvg, base)
    val lightestSince = trend.dropLast(1).lastOrNull { (it.second ?: Long.MAX_VALUE) <= curAvg }
    val headline = when {
        previous.isNotEmpty() && curAvg < previous.min() -> "Seu mês mais leve dos últimos ${previous.size + 1} meses."
        previous.isNotEmpty() && curAvg > previous.max() -> "Seu mês mais intenso dos últimos ${previous.size + 1} meses."
        lightestSince != null -> "Uso mais alto que em ${monthName(lightestSince.first)}."
        else -> null
    }
    PCard(padding = 20.dp) {
        Label("Comparado aos meses anteriores")
        Spacer(Modifier.height(6.dp))
        if (change != null) {
            Text(
                "${abs(change)}% ${if (change <= 0) "abaixo" else "acima"} da sua média",
                color = if (change <= 0) P.Mint else P.Pink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            )
            Text("dos ${previous.size} meses anteriores (${fmt(base ?: 0)}/dia)", color = P.Muted, fontSize = 13.sp)
        }
        if (headline != null) {
            Spacer(Modifier.height(4.dp))
            Text(headline, color = P.Text, fontSize = 14.sp)
        }
        Spacer(Modifier.height(16.dp))
        DayBars(
            trend.map { it.second ?: 0L },
            trend.map { monthShort(it.first) },
            selected = trend.lastIndex,
            onSelect = {},
            color = P.Violet,
        )
    }
}

@Composable
private fun WrappedBanner(year: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(P.Violet, P.Pink, P.Amber)))
            .border(1.dp, Color.White.copy(alpha = 0.15f), shape)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("RETROSPECTIVA", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("Seu $year no celular", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Toque para ver", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
        Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(32.dp))
    }
}
