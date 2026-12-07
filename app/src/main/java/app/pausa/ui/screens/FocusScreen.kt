package app.pausa.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pausa.data.Perms
import app.pausa.data.Schedule
import app.pausa.data.Store
import app.pausa.ui.*
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun FocusScreen(bottom: Dp) {
    val ctx = LocalContext.current
    val cfg by Store.config.collectAsStateWithLifecycle()
    val blockerOn = rememberOnResume { Perms.accessibility(ctx) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1_000) }
    }
    val nowDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())
    val manual = cfg.focusUntil > now
    val sched = cfg.activeSchedule(nowDt)
    val active = manual || sched != null

    var pickingApps by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Schedule?>(null) }

    ScreenList(bottom) {
        item { Header("Foco", "Bloqueie distrações quando precisar") }

        if (!blockerOn) {
            item {
                Banner(Icons.Rounded.Shield, "Ative o bloqueio", "O Modo Foco precisa do serviço do Pausa em Acessibilidade.") {
                    Perms.openAccessibility(ctx)
                }
            }
        }

        item {
            val glow by animateColorAsState(if (active) P.Mint.copy(alpha = 0.18f) else P.Violet.copy(alpha = 0.10f), label = "glow")
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(P.Surface)
                    .background(Brush.verticalGradient(listOf(glow, Color.Transparent)))
                    .border(1.dp, if (active) P.Mint.copy(alpha = 0.3f) else P.Stroke, shape)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (active) {
                    Text("MODO FOCO ATIVO", color = P.Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(10.dp))
                    val big = when {
                        manual && cfg.focusUntil == Long.MAX_VALUE -> "∞"
                        manual -> countdown(cfg.focusUntil - now)
                        else -> "até ${fmtClock(sched!!.endMin)}"
                    }
                    Text(big, color = P.Text, fontSize = 52.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp)
                    Text(
                        when {
                            manual && cfg.focusUntil == Long.MAX_VALUE -> "Até você encerrar"
                            manual -> "restantes"
                            else -> "Por agendamento"
                        },
                        color = P.Muted, fontSize = 14.sp,
                    )
                    if (manual) {
                        Spacer(Modifier.height(20.dp))
                        Pill("Encerrar foco", selected = false) { Store.stopFocus() }
                    }
                } else {
                    Text("Pronto para focar?", color = P.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (cfg.focusApps.isEmpty()) "Escolha abaixo os apps que serão bloqueados."
                        else "${cfg.focusApps.size} apps ficarão bloqueados.",
                        color = P.Muted, fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val start: (Long) -> Unit = { ms ->
                            if (cfg.focusApps.isEmpty()) pickingApps = true
                            else Store.startFocus(if (ms == Long.MAX_VALUE) ms else System.currentTimeMillis() + ms)
                        }
                        Pill("25 min") { start(25 * 60_000L) }
                        Pill("1 h") { start(60 * 60_000L) }
                        Pill("2 h") { start(120 * 60_000L) }
                        Pill("", icon = Icons.Rounded.AllInclusive) { start(Long.MAX_VALUE) }
                    }
                }
            }
        }

        item {
            PCard(onClick = { pickingApps = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Apps bloqueados", color = P.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (cfg.focusApps.isEmpty()) "Nenhum selecionado" else "${cfg.focusApps.size} apps",
                            color = P.Muted, fontSize = 13.sp,
                        )
                    }
                    TextButton(onClick = { pickingApps = true }) { Text("Editar", color = P.Violet) }
                }
                if (cfg.focusApps.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        cfg.focusApps.take(8).forEach { pkg ->
                            Box(Modifier.clip(CircleShape).background(P.Surface).padding(2.dp)) { AppIcon(pkg, 34.dp) }
                        }
                        if (cfg.focusApps.size > 8) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(P.Surface2),
                                contentAlignment = Alignment.Center,
                            ) { Text("+${cfg.focusApps.size - 8}", color = P.Muted, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }

        item {
            SectionTitle("Agendamentos") {
                RoundIcon(Icons.Rounded.Add, tint = P.Violet) { editing = Schedule() }
            }
        }

        if (cfg.schedules.isEmpty()) {
            item {
                PCard {
                    Text(
                        "Ative o foco automaticamente em horários fixos — no trabalho, nos estudos ou antes de dormir.",
                        color = P.Muted, fontSize = 14.sp, lineHeight = 20.sp,
                    )
                }
            }
        }

        items(cfg.schedules, key = { it.id }) { s ->
            val on = s.activeAt(nowDt)
            PCard(onClick = { editing = s }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${fmtClock(s.startMin)} – ${fmtClock(s.endMin)}",
                                color = if (s.enabled) P.Text else P.Faint, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                            )
                            if (on) {
                                Spacer(Modifier.width(10.dp))
                                Dot(P.Mint)
                            }
                        }
                        Text(daysText(s.days), color = P.Muted, fontSize = 13.sp)
                    }
                    Switch(
                        checked = s.enabled,
                        onCheckedChange = { Store.saveSchedule(s.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = P.Violet, checkedThumbColor = Color.White,
                            uncheckedTrackColor = P.Surface2, uncheckedThumbColor = P.Faint, uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        }
    }

    if (pickingApps) {
        AppPickerSheet(
            title = "Apps bloqueados no foco",
            multi = true,
            initial = cfg.focusApps,
            onDismiss = { pickingApps = false },
        ) { set ->
            Store.setFocusApps(set)
            pickingApps = false
        }
    }

    editing?.let { s ->
        ScheduleDialog(
            initial = s,
            onDismiss = { editing = null },
            onSave = { Store.saveSchedule(it); editing = null },
            onDelete = if (s.id != 0L) ({ Store.deleteSchedule(s.id); editing = null }) else null,
        )
    }
}

private fun countdown(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
