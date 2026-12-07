package app.pausa.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.Apps
import app.pausa.data.History
import app.pausa.data.Perms
import app.pausa.data.Store
import app.pausa.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val usage = rememberOnResume { Perms.usage(ctx) }
    val blocker = rememberOnResume { Perms.accessibility(ctx) }
    val notif = rememberOnResume { Perms.notifications(ctx) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    History.sync(ctx)
                    ctx.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { w ->
                        w.write("data,app,pacote,minutos,aberturas\n")
                        Store.database.exportRows().forEach { r ->
                            val label = Apps.label(ctx, r.pkg).replace("\"", "\"\"")
                            w.write("${r.date},\"$label\",${r.pkg},${"%.1f".format(java.util.Locale.US, r.ms / 60_000.0)},${r.opens}\n")
                        }
                    }
                }.isSuccess
            }
            Toast.makeText(ctx, if (ok) "Dados exportados" else "Não foi possível exportar", Toast.LENGTH_SHORT).show()
        }
    }

    ScreenList(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()) {
        item { RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, onClick = onBack) }
        item { Header("Ajustes") }

        item { SectionTitle("Permissões") }
        item { PermRow(Icons.Rounded.QueryStats, "Acesso ao uso", "Necessário para medir o tempo de tela", usage) { Perms.openUsage(ctx) } }
        item {
            PermRow(Icons.Rounded.AccessibilityNew, "Serviço de bloqueio", "Aplica limites e o Modo Foco", blocker) {
                Perms.openAccessibility(ctx)
            }
        }
        if (!blocker) {
            item {
                Text(
                    "Se o Android mostrar \"Configuração restrita\", abra Info do app → menu ⋮ → Permitir configurações restritas, e tente de novo.",
                    color = P.Faint, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
            item { WideButton("Abrir Info do app") { Perms.openAppInfo(ctx) } }
        }
        item { PermRow(Icons.Rounded.Notifications, "Notificações", "Aviso 5 minutos antes do limite", notif) { Perms.openNotifications(ctx) } }

        item { SectionTitle("Dados") }
        item {
            SettingRow(Icons.Rounded.FileDownload, "Exportar histórico", "CSV") {
                export.launch("pausa-${LocalDate.now()}.csv")
            }
        }
        item {
            PCard {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lock, null, tint = P.Mint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("100% no seu aparelho", color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "O Pausa não tem permissão de internet e não faz backup na nuvem. " +
                                "Seu histórico fica apenas no banco local deste celular.",
                            color = P.Muted, fontSize = 13.sp, lineHeight = 19.sp,
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Pausa 1.0", color = P.Faint, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PermRow(icon: ImageVector, title: String, desc: String, granted: Boolean, onClick: () -> Unit) {
    PCard(onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = P.Violet, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = P.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(desc, color = P.Muted, fontSize = 12.sp)
            }
            if (granted) Icon(Icons.Rounded.CheckCircle, null, tint = P.Mint, modifier = Modifier.size(22.dp))
            else Pill("Ativar", selected = true, onClick = onClick)
        }
    }
}
