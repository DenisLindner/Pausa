package app.pausa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.AppInfo
import app.pausa.data.Apps
import app.pausa.data.Schedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Lista de apps instalados com busca. Seleção única (onPick) ou múltipla (onDone). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerSheet(
    title: String,
    multi: Boolean,
    initial: Set<String> = emptySet(),
    exclude: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    val ctx = LocalContext.current
    val apps by produceState<List<AppInfo>?>(null) {
        value = withContext(Dispatchers.IO) {
            Apps.launchable(ctx).filter { it.pkg !in exclude }.sortedBy { it.pkg !in initial }
        }
    }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initial) }
    val shown = remember(apps, query) {
        apps.orEmpty().filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = P.Surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = P.Faint) },
    ) {
        Column(Modifier.fillMaxHeight(0.92f)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = P.Text, modifier = Modifier.weight(1f))
                if (multi) Pill("Concluir (${selected.size})", selected = true) { onDone(selected) }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(P.Surface2)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = P.Muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = P.Text, fontSize = 15.sp),
                    cursorBrush = SolidColor(P.Violet),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Buscar app", color = P.Faint, fontSize = 15.sp)
                        inner()
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            if (apps == null) {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = P.Violet, strokeWidth = 3.dp)
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown, key = { it.pkg }) { app ->
                    val on = app.pkg in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (multi) selected = if (on) selected - app.pkg else selected + app.pkg
                                else onDone(setOf(app.pkg))
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app.pkg, 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, color = P.Text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        if (multi) CheckCircle(on)
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckCircle(on: Boolean) {
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (on) P.Violet else Color.Transparent)
            .border(2.dp, if (on) P.Violet else P.Faint, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
}

/** Define (ou remove) o limite diário de um app. */
@Composable
fun LimitDialog(pkg: String, current: Int?, onDismiss: () -> Unit, onSave: (Int?) -> Unit) {
    val ctx = LocalContext.current
    var minutes by remember { mutableIntStateOf(current ?: 60) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = P.Surface,
        shape = RoundedCornerShape(28.dp),
        icon = { AppIcon(pkg, 52.dp) },
        title = {
            Text(remember(pkg) { Apps.label(ctx, pkg) }, textAlign = TextAlign.Center, color = P.Text, modifier = Modifier.fillMaxWidth())
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Label("Limite diário")
                Text(fmtMin(minutes), fontSize = 42.sp, fontWeight = FontWeight.SemiBold, color = P.Text)
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = ((it / 5f).roundToInt() * 5).coerceAtLeast(5) },
                    valueRange = 5f..300f,
                    colors = SliderDefaults.colors(
                        thumbColor = P.Violet, activeTrackColor = P.Violet, inactiveTrackColor = P.Surface2,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 120).forEach { m -> Pill(fmtMin(m), selected = minutes == m) { minutes = m } }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(minutes) }, colors = ButtonDefaults.buttonColors(containerColor = P.Violet)) {
                Text("Salvar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            if (current != null) TextButton(onClick = { onSave(null) }) { Text("Remover", color = P.Red) }
            else TextButton(onClick = onDismiss) { Text("Cancelar", color = P.Muted) }
        },
    )
}

/** Cria ou edita um agendamento do Modo Foco. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDialog(initial: Schedule, onDismiss: () -> Unit, onSave: (Schedule) -> Unit, onDelete: (() -> Unit)?) {
    var s by remember { mutableStateOf(initial) }
    var editing by remember { mutableStateOf<Boolean?>(null) } // true = início, false = fim

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = P.Surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text(if (initial.id == 0L) "Novo agendamento" else "Agendamento", color = P.Text) },
        text = {
            Column {
                Label("Dias")
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DayLetters.forEachIndexed { i, l ->
                        val on = s.on(i)
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (on) P.Violet else P.Surface2)
                                .clickable { s = s.copy(days = s.days xor (1 shl i)) },
                            contentAlignment = Alignment.Center,
                        ) { Text(l, color = if (on) Color.White else P.Muted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox("Início", s.startMin, Modifier.weight(1f)) { editing = true }
                    TimeBox("Fim", s.endMin, Modifier.weight(1f)) { editing = false }
                }
                if (onDelete != null) {
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onDelete) { Text("Excluir agendamento", color = P.Red) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(s) },
                enabled = s.days != 0,
                colors = ButtonDefaults.buttonColors(containerColor = P.Violet),
            ) { Text("Salvar", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = P.Muted) } },
    )

    editing?.let { isStart ->
        val value = if (isStart) s.startMin else s.endMin
        val state = rememberTimePickerState(value / 60, value % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = P.Surface,
            shape = RoundedCornerShape(28.dp),
            text = {
                TimePicker(
                    state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = P.Surface2,
                        selectorColor = P.Violet,
                        timeSelectorSelectedContainerColor = P.Violet.copy(alpha = 0.25f),
                        timeSelectorUnselectedContainerColor = P.Surface2,
                        timeSelectorSelectedContentColor = P.Text,
                        timeSelectorUnselectedContentColor = P.Muted,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = state.hour * 60 + state.minute
                    s = if (isStart) s.copy(startMin = m) else s.copy(endMin = m)
                    editing = null
                }) { Text("OK", color = P.Violet, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar", color = P.Muted) } },
        )
    }
}

@Composable
private fun TimeBox(label: String, minutes: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(P.Surface2)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(label, color = P.Muted, fontSize = 12.sp)
        Text(fmtClock(minutes), color = P.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun daysText(days: Int): String = when (days) {
    0b1111111 -> "Todos os dias"
    0b0011111 -> "Segunda a sexta"
    0b1100000 -> "Fim de semana"
    else -> (0..6).filter { days and (1 shl it) != 0 }.joinToString(", ") { DayShort[it] }
}
