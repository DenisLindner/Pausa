package com.denlide.pausa.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.denlide.pausa.data.AppLimit
import com.denlide.pausa.data.InstalledApp
import com.denlide.pausa.ui.Intents
import com.denlide.pausa.ui.MainViewModel
import com.denlide.pausa.ui.components.AppIcon
import com.denlide.pausa.ui.components.Card
import com.denlide.pausa.ui.components.Chip
import com.denlide.pausa.ui.components.DurationText
import com.denlide.pausa.ui.components.GhostButton
import com.denlide.pausa.ui.components.GoldButton
import com.denlide.pausa.ui.components.IconBadge
import com.denlide.pausa.ui.components.LinearBar
import com.denlide.pausa.ui.components.LocalApps
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.ScreenHeader
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.components.pressable
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Type
import kotlin.math.roundToInt

/** Apps que costumam roubar mais tempo: aparecem como sugestão se estiverem instalados. */
private val SUGGESTED = listOf(
    "com.instagram.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.google.android.youtube",
    "com.twitter.android", "com.facebook.katana", "com.kwai.video", "com.reddit.frontpage", "com.pinterest",
    "com.snapchat.android", "tv.twitch.android.app", "com.netflix.mediaclient",
)

@Composable
fun LimitsScreen(vm: MainViewModel) {
    val limits by vm.limits.collectAsState()
    val today by vm.today.collectAsState()
    val perms by vm.perms.collectAsState()
    val installed by vm.installed.collectAsState()
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.loadInstalled() }

    val limited = limits.map { it.pkg }.toSet()
    val installedPkgs = installed.map { it.pkg }.toSet()
    val suggestions = SUGGESTED.filter { it in installedPkgs && it !in limited }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader("Blocos de tempo", "Seus limites", Modifier.enter(0), italicLast = true) }
        item {
            Text(
                "Quando o tempo diário de um app acaba, a tela de pausa aparece. Tudo recomeça à meia-noite.",
                style = Type.Body, color = P.Muted, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp).enter(1),
            )
        }

        if (!perms.canBlock) item {
            Banner(Modifier.enter(2), "Bloqueio desativado", "Toque aqui e permita \"Aparecer sobre outros apps\" para a tela de pausa funcionar.", P.Red) { Intents.overlay(ctx) }
        } else if (!perms.battery) item {
            Banner(Modifier.enter(2), "Deixe o Pausa sempre ligado", "Toque aqui e permita rodar sem restrição de bateria, para o sistema não desligar o bloqueio.", P.Gold) { Intents.battery(ctx) }
        }

        if (limits.isEmpty()) item {
            Card(Modifier.enter(2)) {
                Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("∞", style = Type.Hero.copy(color = P.Gold))
                    Spacer(Modifier.height(10.dp))
                    Text("Nenhum limite ainda", style = Type.Lead)
                    Spacer(Modifier.height(8.dp))
                    Text("Escolha um app e decida quantos minutos por dia ele merece de você.", style = Type.Small, color = P.Muted, textAlign = TextAlign.Center)
                }
            }
        }

        itemsIndexed(limits, key = { _, l -> l.pkg }) { i, l ->
            LimitCard(l, today.perApp[l.pkg] ?: 0, Modifier.enter(2 + i).animateItem(), onToggle = { vm.saveLimit(l.pkg, l.minutes, it) }) { editing = l.pkg }
        }

        item { GoldButton("Novo limite", Modifier.fillMaxWidth().padding(top = 6.dp).enter(3 + limits.size), icon = Icons.Rounded.Add) { picking = true } }

        if (suggestions.isNotEmpty()) item {
            Column(Modifier.enter(4 + limits.size)) {
                Spacer(Modifier.height(14.dp))
                Overline("Sugestões · 15 min por dia", Modifier.padding(start = 2.dp))
                Spacer(Modifier.height(12.dp))
                SuggestionsRow(suggestions) { vm.saveLimit(it, 15) }
            }
        }
    }

    if (picking) AppPickerSheet(vm, exclude = limited, onDismiss = { picking = false }) { picking = false; editing = it }
    editing?.let { pkg ->
        LimitEditorSheet(
            pkg = pkg,
            initial = limits.firstOrNull { it.pkg == pkg }?.minutes,
            usedMs = today.perApp[pkg] ?: 0,
            onDismiss = { editing = null },
            onSave = { vm.saveLimit(pkg, it); editing = null },
            onDelete = { vm.deleteLimit(pkg); editing = null },
        )
    }
}

@Composable
private fun Banner(modifier: Modifier, title: String, text: String, tint: Color, onClick: () -> Unit) {
    Card(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.WarningAmber, tint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Type.Title)
                Spacer(Modifier.height(2.dp))
                Text(text, style = Type.Small, color = P.Muted)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionsRow(pkgs: List<String>, onAdd: (String) -> Unit) {
    val apps = LocalApps.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pkgs.forEach { pkg ->
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier.pressable(scaleTo = 0.94f) { onAdd(pkg) }.clip(shape).background(P.Surface).border(1.dp, P.Stroke, shape)
                    .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(pkg, 26.dp)
                Spacer(Modifier.width(9.dp))
                Text(apps.label(pkg), style = Type.SmallStrong)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Add, null, tint = P.Gold, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Interruptor próprio: trilho dourado e bolinha que desliza com mola. */
@Composable
fun GoldSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val x by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 500f), label = "sw")
    val track by animateColorAsState(if (checked) P.Gold else P.SurfaceHi, label = "swt")
    Box(
        Modifier.width(52.dp).height(32.dp).clip(CircleShape).background(track).border(1.dp, if (checked) Color.Transparent else P.StrokeHi, CircleShape)
            .pointerInput(checked) { detectTapGestures { haptic.performHapticFeedback(HapticFeedbackType.ToggleOn); onChange(!checked) } }
            .padding(4.dp),
    ) {
        Box(
            Modifier.offset { IntOffset((x * 20.dp.toPx()).roundToInt(), 0) }.size(24.dp).clip(CircleShape)
                .background(if (checked) P.Bg else P.Muted)
        )
    }
}

@Composable
private fun LimitCard(l: AppLimit, usedMs: Long, modifier: Modifier, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    val apps = LocalApps.current
    val limitMs = l.minutes * 60_000L
    val over = usedMs >= limitMs
    Card(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(l.pkg, 48.dp, desaturate = !l.enabled)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(apps.label(l.pkg), style = Type.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text("${l.minutes} min por dia", style = Type.Small, color = P.Muted)
            }
            GoldSwitch(l.enabled, onToggle)
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            DurationText(usedMs, style = Type.Number, color = if (over && l.enabled) P.Red else P.Text, animate = false)
            Text("  de ${formatDuration(limitMs)}", style = Type.Small, color = P.Muted, modifier = Modifier.padding(bottom = 5.dp))
            Spacer(Modifier.weight(1f))
            when {
                !l.enabled -> Text("Pausado", style = Type.SmallStrong, color = P.Faint, modifier = Modifier.padding(bottom = 5.dp))
                over -> Row(Modifier.padding(bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = P.Red, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Até amanhã", style = Type.SmallStrong, color = P.Red)
                }
                else -> Text("Restam ${formatDuration(limitMs - usedMs)}", style = Type.SmallStrong, color = P.Gold, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearBar(usedMs.toFloat() / limitMs, color = if (!l.enabled) P.Faint else if (over) P.Red else P.Gold)
    }
}

@Composable
private fun SheetHandle() = Box(Modifier.padding(top = 12.dp, bottom = 6.dp).width(38.dp).height(4.dp).clip(CircleShape).background(P.StrokeHi))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerSheet(vm: MainViewModel, exclude: Set<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val installed by vm.installed.collectAsState()
    val today by vm.today.collectAsState()
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.loadInstalled() }
    val list = remember(installed, query, today) {
        installed.filter { it.pkg !in exclude && (query.isBlank() || it.label.contains(query, ignoreCase = true)) }
            .sortedWith(compareByDescending<InstalledApp> { today.perApp[it.pkg] ?: 0L }.thenBy { it.label.lowercase() })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = P.Surface, dragHandle = { SheetHandle() }, shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
    ) {
        Column(Modifier.padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("Escolha um app", style = Type.Display.copy(fontSize = Type.Lead.fontSize * 1.3f))
            Spacer(Modifier.height(18.dp))
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(P.Bg).border(1.dp, P.StrokeHi, shape).padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = P.Muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Buscar app", style = Type.Body, color = P.Faint)
                    BasicTextField(query, { query = it }, textStyle = Type.Body.copy(color = P.Text), singleLine = true, cursorBrush = SolidColor(P.Gold), modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
            items(list, key = { it.pkg }) { a ->
                Row(
                    Modifier.fillMaxWidth().animateItem().pressable(scaleTo = 0.98f) { onPick(a.pkg) }.padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(a.pkg, 42.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(a.label, style = Type.BodyStrong, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val used = today.perApp[a.pkg] ?: 0
                    if (used > 0) Text(formatDuration(used), style = Type.Small, color = P.Muted)
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

private val PRESETS = listOf(5, 15, 30, 45, 60, 90, 120)

/**
 * Régua: arraste para escolher, com marcações finas e um "clique" tátil a cada passo,
 * como girar o anel de um relógio.
 */
@Composable
fun Ruler(value: Float, min: Float, max: Float, step: Float, onChange: (Float) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var last by remember { mutableStateOf((value / step).roundToInt()) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp)) {
        val w = with(density) { maxWidth.toPx() }
        fun set(px: Float) {
            val v = (min + (px / w).coerceIn(0f, 1f) * (max - min))
            val n = (v / step).roundToInt()
            if (n != last) { last = n; haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
            onChange(v)
        }
        val shown by animateFloatAsState(((value - min) / (max - min)).coerceIn(0f, 1f), spring(dampingRatio = 0.85f, stiffness = 700f), label = "ruler")
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { set(it.x) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> set(change.position.x) } }
        ) {
            val ticks = 47
            for (i in 0..ticks) {
                val x = size.width * i / ticks
                val major = i % 6 == 0
                val lit = i.toFloat() / ticks <= shown
                val h = if (major) 22.dp.toPx() else 12.dp.toPx()
                drawLine(
                    if (lit) P.Gold.copy(alpha = if (major) 1f else 0.6f) else Color(if (major) 0x40FFF6E6 else 0x1FFFF6E6),
                    Offset(x, size.height / 2 - h / 2), Offset(x, size.height / 2 + h / 2), 1.5.dp.toPx(),
                )
            }
            val kx = size.width * shown
            drawRoundRect(P.GoldBright, Offset(kx - 2.dp.toPx(), 4.dp.toPx()), Size(4.dp.toPx(), size.height - 8.dp.toPx()), CornerRadius(2.dp.toPx()))
            drawCircle(Brush.radialGradient(listOf(P.Gold.copy(alpha = 0.35f), Color.Transparent), Offset(kx, size.height / 2), 30.dp.toPx()), 30.dp.toPx(), Offset(kx, size.height / 2))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LimitEditorSheet(
    pkg: String, initial: Int?, usedMs: Long,
    onDismiss: () -> Unit, onSave: (Int) -> Unit, onDelete: () -> Unit,
) {
    val apps = LocalApps.current
    var minutes by remember { mutableFloatStateOf((initial ?: 15).toFloat()) }
    val m = ((minutes / 5).roundToInt() * 5).coerceIn(5, 240)

    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = P.Surface, dragHandle = { SheetHandle() }, shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
    ) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 22.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(14.dp))
            AppIcon(pkg, 66.dp)
            Spacer(Modifier.height(14.dp))
            Text(apps.label(pkg), style = Type.Lead)
            Spacer(Modifier.height(4.dp))
            Text("Hoje você já usou ${formatDuration(usedMs)}", style = Type.Small, color = P.Muted)
            Spacer(Modifier.height(30.dp))
            Overline("Limite diário", color = P.Gold)
            Spacer(Modifier.height(8.dp))
            DurationText(m * 60_000L, animate = false, unitColor = P.Gold)
            Text(
                when {
                    m <= 15 -> "Firme. Do jeito que tem que ser."
                    m <= 45 -> "Um bom equilíbrio."
                    m <= 90 -> "Generoso. Dá para apertar depois."
                    else -> "Bastante tempo. Comece aqui e vá reduzindo."
                },
                style = Type.Small.copy(fontStyle = FontStyle.Italic), color = P.Muted,
            )
            Spacer(Modifier.height(18.dp))
            Ruler(minutes, 5f, 240f, 5f) { minutes = it }
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PRESETS.forEach { p -> Chip(if (p >= 60) formatDuration(p * 60_000L) else "$p min", m == p) { minutes = p.toFloat() } }
            }
            Spacer(Modifier.height(28.dp))
            GoldButton(if (initial == null) "Criar limite" else "Salvar", Modifier.fillMaxWidth()) { onSave(m) }
            if (initial != null) {
                Spacer(Modifier.height(10.dp))
                GhostButton("Remover limite", Modifier.fillMaxWidth(), icon = Icons.Rounded.DeleteOutline, color = P.Red, onClick = onDelete)
            }
        }
    }
}
