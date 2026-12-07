package app.pausa.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pausa.data.Apps
import app.pausa.data.DayUsage
import app.pausa.data.History
import app.pausa.data.Perms
import app.pausa.data.Store
import app.pausa.ui.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(bottom: Dp, openApp: (String) -> Unit, openSettings: () -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    var epochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(epochDay)
    val isToday = date == today
    val tick = rememberResumeTick()
    val cfg by Store.config.collectAsStateWithLifecycle()
    val blockerOn = rememberOnResume { Perms.accessibility(ctx) }

    var data by remember { mutableStateOf<DayUsage?>(null) }
    var prev by remember { mutableStateOf<DayUsage?>(null) }
    LaunchedEffect(epochDay, tick) {
        while (true) {
            data = History.day(ctx, date)
            prev = History.day(ctx, date.minusDays(1))
            if (date != LocalDate.now()) break
            delay(60_000) // mantém "hoje" atualizado enquanto a tela está aberta
        }
    }
    val d = data?.takeIf { it.date == date }
    val apps = d?.apps.orEmpty()
    val maxMs = apps.firstOrNull()?.ms ?: 1L

    ScreenList(bottom) {
        item {
            Header(dayTitle(date), "Tempo de tela") {
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, enabled = epochDay > today.toEpochDay() - 60) { epochDay-- }
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, enabled = !isToday) { epochDay++ }
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.Rounded.Settings, onClick = openSettings)
            }
        }

        item {
            PCard(padding = 22.dp) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val parts = apps.take(5).mapIndexed { i, a -> a.ms to P.chart[i] } +
                        listOfNotNull(apps.drop(5).sumOf { it.ms }.takeIf { it > 0 }?.let { it to P.Other })
                    Donut(parts, Modifier.size(212.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(fmt(d?.total ?: 0), fontSize = 38.sp, fontWeight = FontWeight.SemiBold, color = P.Text, letterSpacing = (-1).sp)
                            val p = prev?.takeIf { it.date == date.minusDays(1) }
                            if (p != null && p.total > 0) {
                                Text("${dayTitle(p.date).lowercase()}: ${fmt(p.total)}", fontSize = 13.sp, color = P.Muted)
                            }
                        }
                    }
                }
                if (apps.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
                        apps.take(3).forEachIndexed { i, a ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                                Dot(P.chart[i])
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    remember(a.pkg) { Apps.label(ctx, a.pkg) }, fontSize = 12.sp, color = P.Muted,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!blockerOn && (cfg.limits.isNotEmpty() || cfg.focusApps.isNotEmpty())) {
            item {
                Banner(Icons.Rounded.Shield, "Bloqueio desligado", "Seus limites só funcionam com o serviço do Pausa ativo. Toque para ativar.") {
                    Perms.openAccessibility(ctx)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${d?.unlocks ?: 0}", "Desbloqueios", Modifier.weight(1f))
                StatTile("${d?.opens ?: 0}", "Aberturas", Modifier.weight(1f))
                val peak = d?.hourly?.let { h -> h.indices.maxByOrNull { h[it] }?.takeIf { h[it] > 0 } }
                StatTile(peak?.let { "${it}h" } ?: "—", "Hora de pico", Modifier.weight(1f))
            }
        }

        d?.hourly?.let { hourly ->
            item {
                PCard {
                    Label("Ao longo do dia")
                    Spacer(Modifier.height(14.dp))
                    HourBars(hourly, if (isToday) LocalTime.now().hour else null)
                }
            }
        }

        item { SectionTitle("Apps") }

        if (d != null && apps.isEmpty()) {
            item {
                PCard { Text("Nenhum uso registrado neste dia.", color = P.Muted, fontSize = 14.sp) }
            }
        }

        itemsIndexed(apps, key = { _, a -> a.pkg }) { i, a ->
            val limit = cfg.limits[a.pkg]
            val sub = buildString {
                append(if (a.opens == 1) "1 abertura" else "${a.opens} aberturas")
                if (limit != null) append(" · limite ${fmtMin(limit)}")
            }
            val over = limit != null && isToday && a.ms >= limit * 60_000L
            AppRow(
                pkg = a.pkg,
                ms = a.ms,
                fraction = a.ms.toFloat() / maxMs,
                color = if (over) P.Red else P.chart.getOrElse(i) { P.Violet.copy(alpha = 0.55f) },
                subtitle = sub,
            ) { openApp(a.pkg) }
        }
    }
}
