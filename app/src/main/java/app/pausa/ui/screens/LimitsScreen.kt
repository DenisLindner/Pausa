package app.pausa.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import app.pausa.data.History
import app.pausa.data.Perms
import app.pausa.data.Store
import app.pausa.ui.*
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun LimitsScreen(bottom: Dp) {
    val ctx = LocalContext.current
    val cfg by Store.config.collectAsStateWithLifecycle()
    val blockerOn = rememberOnResume { Perms.accessibility(ctx) }
    val tick = rememberResumeTick()
    var used by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    LaunchedEffect(tick) {
        while (true) {
            used = History.day(ctx, LocalDate.now()).apps.associate { it.pkg to it.ms }
            delay(60_000)
        }
    }
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    val limited = remember(cfg.limits) { cfg.limits.keys.sortedBy { Apps.label(ctx, it).lowercase() } }

    ScreenList(bottom) {
        item { Header("Limites", "Quanto cada app pode usar por dia") }

        if (!blockerOn) {
            item {
                Banner(Icons.Rounded.Shield, "Ative o bloqueio", "Ative o serviço do Pausa em Acessibilidade para os limites funcionarem.") {
                    Perms.openAccessibility(ctx)
                }
            }
        }

        if (limited.isEmpty()) {
            item {
                PCard(padding = 24.dp) {
                    Icon(Icons.Rounded.HourglassBottom, null, tint = P.Violet, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Nenhum limite ainda", color = P.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Escolha um app e defina quanto tempo ele pode ter por dia. Quando acabar, ele é bloqueado até amanhã.",
                        color = P.Muted, fontSize = 14.sp, lineHeight = 20.sp,
                    )
                }
            }
        }

        items(limited, key = { it }) { pkg ->
            val limitMs = (cfg.limits[pkg] ?: 0) * 60_000L
            val u = used[pkg] ?: 0L
            val f = if (limitMs > 0) u.toFloat() / limitMs else 0f
            val color = when {
                f >= 1f -> P.Red
                f >= 0.8f -> P.Amber
                else -> P.Violet
            }
            PCard(onClick = { editing = pkg }, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(pkg, 42.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                remember(pkg) { Apps.label(ctx, pkg) }, Modifier.weight(1f),
                                color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(fmt(limitMs), color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        ProgressLine(f, color)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (f >= 1f) "Limite atingido · bloqueado até amanhã"
                            else "${fmt(u)} usados · restam ${fmt(limitMs - u)}",
                            color = if (f >= 1f) P.Red else P.Muted, fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            WideButton("Adicionar limite", Icons.Rounded.Add) { picking = true }
        }
    }

    if (picking) {
        AppPickerSheet(
            title = "Escolha um app",
            multi = false,
            exclude = cfg.limits.keys,
            onDismiss = { picking = false },
        ) { picked ->
            picking = false
            editing = picked.firstOrNull()
        }
    }

    editing?.let { pkg ->
        LimitDialog(pkg, cfg.limits[pkg], onDismiss = { editing = null }) { minutes ->
            Store.setLimit(pkg, minutes)
            editing = null
        }
    }
}
