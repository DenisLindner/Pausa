package com.denlide.pausa.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denlide.pausa.ui.MainViewModel
import com.denlide.pausa.ui.components.AppIcon
import com.denlide.pausa.ui.components.BarChart
import com.denlide.pausa.ui.components.Card
import com.denlide.pausa.ui.components.DialRing
import com.denlide.pausa.ui.components.Divider
import com.denlide.pausa.ui.components.DurationText
import com.denlide.pausa.ui.components.Hairline
import com.denlide.pausa.ui.components.LinearBar
import com.denlide.pausa.ui.components.LocalApps
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.ScreenHeader
import com.denlide.pausa.ui.components.Stat
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.components.pressable
import com.denlide.pausa.ui.dayLabel
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Type
import com.denlide.pausa.ui.weekdayShort
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun TodayScreen(vm: MainViewModel, onOpenLimits: () -> Unit) {
    val today by vm.today.collectAsState()
    val week by vm.week.collectAsState()
    val limits by vm.limits.collectAsState()
    val blocks by vm.blocksToday.collectAsState()
    val settings by vm.settings.collectAsState()
    val apps = LocalApps.current
    var editing by remember { mutableStateOf<String?>(null) }

    val goalMs = settings.goalMin * 60_000L
    val total = today.totalMs
    val ranked = today.perApp.entries.sortedByDescending { it.value }
    val limitByPkg = limits.associateBy { it.pkg }
    val greeting = when (LocalTime.now().hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }

    // Semana: troca o valor salvo de hoje pelo valor ao vivo.
    val weekVals = week.mapIndexed { i, d -> if (i == week.lastIndex) total else d.totalMs }
    val weekAvg = weekVals.filter { it > 0 }.let { if (it.isEmpty()) 0 else it.sum() / it.size }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader(dayLabel(vm.todayDate()), greeting, Modifier.enter(0), italicLast = true) }

        item {
            Card(Modifier.enter(1), padding = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    DialRing(total.toFloat() / goalMs, Modifier.size(278.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Overline("Tempo de tela")
                            Spacer(Modifier.height(10.dp))
                            DurationText(total)
                            Spacer(Modifier.height(10.dp))
                            val over = total - goalMs
                            Text(
                                if (over > 0) "${formatDuration(over)} além da meta"
                                else "${(total * 100f / goalMs).roundToInt()}% da meta de ${formatDuration(goalMs)}",
                                style = Type.Small, color = if (over > 0) P.Red else P.Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    Hairline()
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Stat("Desbloqueios", "${today.unlocks}", Modifier.weight(1.25f))
                        Divider()
                        Spacer(Modifier.width(18.dp))
                        Stat("Pausas", "$blocks", Modifier.weight(0.75f), valueColor = if (blocks > 0) P.GoldBright else P.Text)
                        Divider()
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1.25f)) {
                            Text("MAIS USADO", style = Type.Overline.copy(letterSpacing = 1.1.sp), color = P.Muted, maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(12.dp))
                            val top = ranked.firstOrNull()
                            // Ícone + tempo: o nome do app não cabe bonito aqui, o ícone fala por si.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (top != null) {
                                    AppIcon(top.key, 30.dp); Spacer(Modifier.width(10.dp))
                                    DurationText(top.value, style = Type.Number, animate = false)
                                } else Text("—", style = Type.Number)
                            }
                        }
                    }
                }
            }
        }

        if (week.isNotEmpty()) item {
            Card(Modifier.enter(2)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Overline("Últimos 7 dias")
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            DurationText(weekAvg, style = Type.Number)
                            Text("  em média", style = Type.Small, color = P.Muted, modifier = Modifier.padding(bottom = 4.dp))
                        }
                    }
                    Text("··· meta", style = Type.Small, color = P.GoldDeep, modifier = Modifier.padding(bottom = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                BarChart(weekVals, week.map { weekdayShort(it.date) }, goal = goalMs, highlight = week.lastIndex, chartHeight = 120.dp)
            }
        }

        item {
            Row(Modifier.padding(top = 14.dp, start = 4.dp).enter(3), verticalAlignment = Alignment.CenterVertically) {
                Text("Apps de hoje", style = Type.Lead, modifier = Modifier.weight(1f))
                Row(Modifier.pressable(onClick = onOpenLimits).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Limites", style = Type.SmallStrong, color = P.Gold)
                    Icon(Icons.Rounded.ChevronRight, null, tint = P.Gold, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (ranked.isEmpty()) item {
            Text("Nenhum uso registrado hoje ainda.", style = Type.Small, color = P.Muted, modifier = Modifier.padding(start = 4.dp))
        } else item {
            Card(Modifier.enter(4), padding = 8.dp) {
                ranked.take(15).forEachIndexed { i, (pkg, ms) ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 14.dp))
                    AppRow(pkg, ms, ranked.first().value, limitByPkg[pkg]?.takeIf { it.enabled }?.minutes) { editing = pkg }
                }
            }
        }
    }

    editing?.let { pkg ->
        LimitEditorSheet(
            pkg = pkg,
            initial = limitByPkg[pkg]?.minutes,
            usedMs = today.perApp[pkg] ?: 0,
            onDismiss = { editing = null },
            onSave = { vm.saveLimit(pkg, it); editing = null },
            onDelete = { vm.deleteLimit(pkg); editing = null },
        )
    }
}

@Composable
private fun AppRow(pkg: String, ms: Long, maxMs: Long, limitMin: Int?, onClick: () -> Unit) {
    val apps = LocalApps.current
    Row(Modifier.fillMaxWidth().pressable(scaleTo = 0.98f, onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(pkg, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(apps.label(pkg), style = Type.BodyStrong, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatDuration(ms), style = Type.BodyStrong, color = P.Text)
            }
            Spacer(Modifier.height(9.dp))
            if (limitMin != null) {
                val lm = limitMin * 60_000L
                val hit = ms >= lm
                LinearBar(ms.toFloat() / lm, color = if (hit) P.Red else P.Gold, height = 3.dp)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hit) { Icon(Icons.Rounded.Lock, null, tint = P.Red, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(5.dp)) }
                    Text(
                        if (hit) "Limite de $limitMin min atingido" else "Restam ${formatDuration(lm - ms)} de $limitMin min",
                        style = Type.Small, color = if (hit) P.Red else P.Muted,
                    )
                }
            } else {
                LinearBar(ms.toFloat() / maxMs, color = P.Muted, height = 3.dp)
            }
        }
    }
}
