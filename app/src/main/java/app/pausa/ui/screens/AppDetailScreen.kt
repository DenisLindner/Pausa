package app.pausa.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pausa.data.Apps
import app.pausa.data.DayUsage
import app.pausa.data.History
import app.pausa.data.Store
import app.pausa.ui.*
import java.time.LocalDate

@Composable
fun AppDetailScreen(pkg: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cfg by Store.config.collectAsStateWithLifecycle()
    val tick = rememberResumeTick()
    var week by remember { mutableStateOf<List<DayUsage>>(emptyList()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var editingLimit by remember { mutableStateOf(false) }
    LaunchedEffect(tick) {
        val t = LocalDate.now()
        week = History.range(ctx, t.minusDays(6), t)
    }
    val values = week.map { d -> d.apps.firstOrNull { it.pkg == pkg }?.ms ?: 0L }
    val opens = week.map { d -> d.apps.firstOrNull { it.pkg == pkg }?.opens ?: 0 }
    val todayMs = values.lastOrNull() ?: 0L
    val limit = cfg.limits[pkg]

    ScreenList(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()) {
        item { RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, onClick = onBack) }

        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                AppIcon(pkg, 76.dp)
                Spacer(Modifier.height(14.dp))
                Text(remember(pkg) { Apps.label(ctx, pkg) }, color = P.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Hoje: ${fmt(todayMs)}", color = P.Muted, fontSize = 15.sp)
            }
        }

        item {
            PCard(padding = 20.dp) {
                val sel = selected?.let { week.getOrNull(it) }
                Label(sel?.let { dayTitle(it.date) } ?: "Últimos 7 dias")
                Text(
                    fmt(selected?.let { values[it] } ?: values.sum()),
                    color = P.Text, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp,
                )
                Spacer(Modifier.height(16.dp))
                if (values.isNotEmpty()) {
                    DayBars(
                        values, week.map { DayLetters[it.date.dayOfWeek.value - 1] }, selected,
                        { selected = it }, color = P.Violet,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${opens.lastOrNull() ?: 0}", "Aberturas hoje", Modifier.weight(1f))
                StatTile(fmt(if (values.isEmpty()) 0 else values.sum() / values.size), "Média diária", Modifier.weight(1f))
            }
        }

        item {
            SettingRow(Icons.Rounded.HourglassBottom, "Limite diário", limit?.let { fmtMin(it) } ?: "Sem limite") {
                editingLimit = true
            }
        }

        item {
            val on = pkg in cfg.focusApps
            PCard(onClick = { Store.setFocusApp(pkg, !on) }, padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SelfImprovement, null, tint = P.Mint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Bloquear no Modo Foco", color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Fica indisponível durante o foco", color = P.Muted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = on,
                        onCheckedChange = { Store.setFocusApp(pkg, it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = P.Mint, checkedThumbColor = Color.White,
                            uncheckedTrackColor = P.Surface2, uncheckedThumbColor = P.Faint, uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        }
    }

    if (editingLimit) {
        LimitDialog(pkg, limit, onDismiss = { editingLimit = false }) {
            Store.setLimit(pkg, it)
            editingLimit = false
        }
    }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    PCard(onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = P.Violet, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(value, color = P.Muted, fontSize = 14.sp)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = P.Faint)
        }
    }
}
