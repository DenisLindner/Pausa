package com.denlide.pausa.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denlide.pausa.ui.components.AmbientBackground
import com.denlide.pausa.ui.components.Card
import com.denlide.pausa.ui.components.DialRing
import com.denlide.pausa.ui.components.GoldButton
import com.denlide.pausa.ui.components.LocalScreenStart
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.components.pressable
import com.denlide.pausa.ui.screens.LimitsScreen
import com.denlide.pausa.ui.screens.ReportsScreen
import com.denlide.pausa.ui.screens.SettingsScreen
import com.denlide.pausa.ui.screens.TodayScreen
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Type
import kotlinx.coroutines.delay

object Intents {
    fun usageAccess(ctx: Context) = ctx.startActivity(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${ctx.packageName}")
        }.takeIf { it.resolveActivity(ctx.packageManager) != null } ?: Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    )

    fun accessibility(ctx: Context) = ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun notificationSettings(ctx: Context) = ctx.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    )

    fun overlay(ctx: Context) = ctx.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
    )

    @android.annotation.SuppressLint("BatteryLife") // app pessoal: o vigia precisa rodar sempre
    fun battery(ctx: Context) = try {
        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
    } catch (_: Exception) { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }

    fun appDetails(ctx: Context) = ctx.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    )
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Today("Hoje", Icons.Rounded.Timelapse),
    Limits("Limites", Icons.Rounded.HourglassBottom),
    Reports("Relatórios", Icons.Rounded.BarChart),
    Settings("Ajustes", Icons.Rounded.Tune),
}

@Composable
fun PausaRoot(vm: MainViewModel, startOnReports: Boolean) {
    val perms by vm.perms.collectAsState()
    var onboarded by remember { mutableStateOf(vm.onboarded) }

    // Mantém "hoje" atualizado enquanto o app está aberto.
    LaunchedEffect(Unit) { while (true) { delay(60_000); vm.refreshToday() } }

    Box(Modifier.fillMaxSize().background(P.Bg)) {
        AmbientBackground()
        if (!onboarded || !perms.usage) {
            Onboarding(perms) { vm.finishOnboarding(); onboarded = true; vm.refresh() }
        } else {
            var tab by rememberSaveable { mutableIntStateOf(if (startOnReports) Tab.Reports.ordinal else Tab.Today.ordinal) }
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(320, 60)) + slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 380f)) { dir * it / 7 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -dir * it / 10 })
                },
                label = "tab",
                modifier = Modifier.fillMaxSize(),
            ) { t ->
                // Cada vez que a aba abre, os elementos entram em cascata.
                val start = remember { System.nanoTime() }
                CompositionLocalProvider(LocalScreenStart provides start) {
                    when (Tab.entries[t]) {
                        Tab.Today -> TodayScreen(vm, onOpenLimits = { tab = Tab.Limits.ordinal })
                        Tab.Limits -> LimitsScreen(vm)
                        Tab.Reports -> ReportsScreen(vm)
                        Tab.Settings -> SettingsScreen(vm)
                    }
                }
            }
            StatusBarFade()
            BottomBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
        }
    }
}

/** O conteúdo some suavemente embaixo da barra de status, em vez de cortar seco. */
@Composable
private fun StatusBarFade() {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(top + 28.dp).background(Brush.verticalGradient(listOf(P.Bg, P.Bg.copy(alpha = 0.85f), Color.Transparent))))
}

@Composable
private fun BottomBar(selected: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, P.Bg.copy(alpha = 0.92f), P.Bg)))
            .navigationBarsPadding()
            .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 10.dp)
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xF21A1A18), Color(0xF2111110))))
                .border(1.dp, Brush.verticalGradient(listOf(Color(0x30FFF3DC), Color(0x08FFF3DC))), shape)
                .padding(6.dp),
        ) {
            val slot = maxWidth / Tab.entries.size
            // Indicador que desliza com mola até a aba escolhida.
            val x by animateDpAsState(slot * selected, spring(dampingRatio = 0.72f, stiffness = 420f), label = "ind")
            Box(
                Modifier.offset(x = x).width(slot).fillMaxHeight().clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(P.Gold.copy(alpha = 0.2f), P.Gold.copy(alpha = 0.08f))))
                    .border(1.dp, P.Gold.copy(alpha = 0.18f), RoundedCornerShape(26.dp))
            )
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { t ->
                    val on = t.ordinal == selected
                    val tint by animateColorAsState(if (on) P.GoldBright else P.Muted, tween(250), label = "tint")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable(scaleTo = 0.9f) { onSelect(t.ordinal) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(t.icon, t.label, tint = tint, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(t.label, style = Type.Overline.copy(fontSize = 10.sp, letterSpacing = 0.2.sp), color = tint, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun Onboarding(perms: Permissions, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val start = remember { System.nanoTime() }
    val logo = remember { Animatable(0f) }
    LaunchedEffect(Unit) { logo.animateTo(0.75f, spring(dampingRatio = 0.9f, stiffness = 25f)) }

    CompositionLocalProvider(LocalScreenStart provides start) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(44.dp))
            DialRing(logo.value, Modifier.size(132.dp).enter(0), stroke = 5.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(2) { Box(Modifier.width(8.dp).height(30.dp).clip(RoundedCornerShape(3.dp)).background(P.Text)) }
                }
            }
            Spacer(Modifier.height(30.dp))
            Text("Pausa", style = Type.Hero.copy(fontSize = 76.sp), modifier = Modifier.enter(1))
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append("Recupere o seu ")
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) { append("tempo.") }
                },
                style = Type.Lead, textAlign = TextAlign.Center, modifier = Modifier.enter(2),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Limites por app, uma pausa na hora certa e um relatório honesto do seu mês.",
                style = Type.Body, color = P.Muted, textAlign = TextAlign.Center, modifier = Modifier.enter(3).padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(40.dp))

            Step(4, "01", perms.usage, "Acesso ao uso", "Para medir quanto tempo você passa em cada app. Tudo fica só no seu celular.", "Permitir") {
                Intents.usageAccess(ctx)
            }
            Spacer(Modifier.height(12.dp))
            Step(
                5, "02", perms.overlay, "Tela de pausa",
                "Permita \"Aparecer sobre outros apps\" para a tela de pausa abrir por cima do app quando o limite acabar.",
                "Permitir",
            ) { Intents.overlay(ctx) }
            Spacer(Modifier.height(12.dp))
            Step(
                6, "03", perms.battery, "Sempre ligado",
                "Deixe o Pausa rodar sem restrição de bateria, para o sistema não desligar o vigia dos seus limites.",
                "Permitir",
            ) { Intents.battery(ctx) }
            Spacer(Modifier.height(12.dp))
            Step(7, "04", perms.notifications, "Aviso do relatório", "Opcional. Uma notificação no começo do mês, quando o relatório ficar pronto.", "Permitir") {
                if (android.os.Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else Intents.notificationSettings(ctx)
            }

            Spacer(Modifier.height(32.dp))
            GoldButton("Começar", Modifier.fillMaxWidth().enter(8), enabled = perms.usage, onClick = onDone)
            AnimatedVisibility(!perms.usage) {
                Text("Permita o acesso ao uso para continuar.", style = Type.Small, color = P.Faint, modifier = Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Step(
    index: Int, n: String, done: Boolean, title: String, text: String, action: String,
    secondary: Pair<String, () -> Unit>? = null, onClick: () -> Unit,
) {
    Card(Modifier.enter(index)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(n, style = Type.Number.copy(fontStyle = FontStyle.Italic), color = if (done) P.Green else P.Gold, modifier = Modifier.width(52.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Type.Title)
            }
            AnimatedVisibility(done, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(P.Green.copy(alpha = 0.14f)).border(1.dp, P.Green.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = P.Green, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(text, style = Type.Small, color = P.Muted, modifier = Modifier.padding(start = 52.dp))
        AnimatedVisibility(!done, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(Modifier.padding(start = 52.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(action, filled = true, onClick = onClick)
                secondary?.let { PillButton(it.first, filled = false, onClick = it.second) }
            }
        }
    }
}

@Composable
fun PillButton(text: String, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        Modifier
            .pressable(scaleTo = 0.94f, onClick = onClick)
            .clip(shape)
            .background(if (filled) P.GoldBrush else Brush.linearGradient(listOf(P.SurfaceHi, P.SurfaceHi)))
            .border(1.dp, if (filled) Color.Transparent else P.StrokeHi, shape)
            .padding(horizontal = 17.dp, vertical = 10.dp)
    ) { Text(text, style = Type.SmallStrong, color = if (filled) P.Bg else P.Text) }
}
