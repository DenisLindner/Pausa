package com.denlide.pausa.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.denlide.pausa.ui.Intents
import com.denlide.pausa.ui.MainViewModel
import com.denlide.pausa.ui.PillButton
import com.denlide.pausa.ui.components.Card
import com.denlide.pausa.ui.components.DurationText
import com.denlide.pausa.ui.components.Hairline
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.ScreenHeader
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.Serif
import com.denlide.pausa.ui.theme.Type
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val perms by vm.perms.collectAsState()
    val s by vm.settings.collectAsState()
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshPermissions() }
    var goal by remember(s.goalMin) { mutableFloatStateOf(s.goalMin.toFloat()) }
    var why by remember { mutableStateOf(s.why) }
    var focused by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Do seu jeito", "Ajustes", Modifier.enter(0))

        Card(Modifier.enter(1)) {
            Overline("Meta diária de tela")
            Spacer(Modifier.height(12.dp))
            val g = (goal / 15).roundToInt() * 15
            DurationText(g * 60_000L, style = Type.HeroSmall, unitColor = P.Gold, animate = false)
            Spacer(Modifier.height(6.dp))
            Text("Usada no anel de hoje, nos gráficos e nos dias \"na meta\".", style = Type.Small, color = P.Muted)
            Spacer(Modifier.height(14.dp))
            Ruler(goal, 30f, 480f, 15f) { goal = it; val r = (it / 15).roundToInt() * 15; if (r != s.goalMin) vm.setGoal(r) }
        }

        Card(Modifier.enter(2)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Modo rígido", style = Type.Title)
                    Spacer(Modifier.height(4.dp))
                    Text("Sem \"mais 5 minutos\" na tela de pausa. Acabou, acabou.", style = Type.Small, color = P.Muted)
                }
                Spacer(Modifier.width(14.dp))
                GoldSwitch(s.strict, vm::setStrict)
            }
        }

        Card(Modifier.enter(3)) {
            Overline("Seu porquê", color = P.Gold)
            Spacer(Modifier.height(8.dp))
            Text("Aparece na tela de pausa. Escreva para você mesmo, no seu momento mais lúcido.", style = Type.Small, color = P.Muted)
            Spacer(Modifier.height(16.dp))
            val shape = RoundedCornerShape(20.dp)
            val border by animateColorAsState(if (focused) P.Gold.copy(alpha = 0.6f) else P.StrokeHi, label = "why")
            Box(Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(shape).background(P.Bg).border(1.dp, border, shape).padding(18.dp)) {
                val style = Type.Lead.copy(fontSize = Type.Lead.fontSize * 0.92f, fontFamily = Serif, fontStyle = FontStyle.Italic)
                if (why.isEmpty()) Text("Quero terminar meu TCC e estar presente com quem eu amo.", style = style, color = P.Faint)
                BasicTextField(
                    why, { why = it.take(220); vm.setWhy(why) },
                    textStyle = style.copy(color = P.Text), cursorBrush = SolidColor(P.Gold),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
            }
        }

        Overline("Permissões", Modifier.padding(top = 14.dp, start = 4.dp).enter(4))
        Card(Modifier.enter(5), padding = 8.dp) {
            PermRow("Acesso ao uso", "Mede o tempo em cada app", perms.usage) { Intents.usageAccess(ctx) }
            Hairline(Modifier.padding(horizontal = 14.dp))
            PermRow("Tela de pausa", "Aparecer sobre outros apps", perms.overlay) { Intents.overlay(ctx) }
            Hairline(Modifier.padding(horizontal = 14.dp))
            PermRow("Sempre ligado", "Sem restrição de bateria", perms.battery) { Intents.battery(ctx) }
            Hairline(Modifier.padding(horizontal = 14.dp))
            PermRow("Notificações", "Aviso do relatório mensal", perms.notifications) {
                if (android.os.Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else Intents.notificationSettings(ctx)
            }
            Hairline(Modifier.padding(horizontal = 14.dp))
            PermRow("Bloqueio instantâneo", "Acessibilidade · opcional", perms.accessibility, optional = true) { Intents.accessibility(ctx) }
            AnimatedVisibility(!perms.accessibility) {
                Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    Text(
                        "Não é obrigatório: o Pausa já bloqueia sem isso. Se quiser ativar e a opção estiver bloqueada, abra Info do app → menu ⋮ → \"Permitir configurações restritas\".",
                        style = Type.Small, color = P.Faint,
                    )
                    Spacer(Modifier.height(12.dp))
                    PillButton("Info do app", filled = false) { Intents.appDetails(ctx) }
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(top = 26.dp).enter(6), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pausa", style = Type.Number.copy(fontStyle = FontStyle.Italic), color = P.Gold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Tudo fica no seu celular. Sem internet, sem conta, e o conteúdo da sua tela nunca é lido.",
                style = Type.Small, color = P.Faint, modifier = Modifier.padding(horizontal = 20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
            Text("versão $version", style = Type.Small, color = P.Faint)
        }
    }
}

@Composable
private fun PermRow(title: String, sub: String, ok: Boolean, optional: Boolean = false, onFix: () -> Unit) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (ok) P.Green else if (optional) P.Faint else P.Red))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.BodyStrong)
            Text(sub, style = Type.Small, color = P.Muted)
        }
        if (ok) Text("Ativo", style = Type.SmallStrong, color = P.Green)
        else PillButton("Ativar", filled = !optional, onClick = onFix)
    }
}
