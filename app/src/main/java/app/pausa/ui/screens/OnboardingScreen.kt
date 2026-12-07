package app.pausa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.Perms
import app.pausa.ui.*

@Composable
fun OnboardingScreen() {
    val ctx = LocalContext.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(P.Violet.copy(alpha = 0.16f), Color.Transparent), radius = 1200f))
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        Column(Modifier.align(Alignment.Center)) {
            Donut(listOf(3L to P.Violet, 1L to P.Surface2), Modifier.size(84.dp), stroke = 10.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(2) { Box(Modifier.size(width = 6.dp, height = 22.dp).clip(RoundedCornerShape(2.dp)).background(P.Text)) }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Pausa", color = P.Text, fontSize = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
            Spacer(Modifier.height(6.dp))
            Text("Seu tempo de tela, sem sair do seu celular.", color = P.Muted, fontSize = 17.sp)
            Spacer(Modifier.height(36.dp))
            Feature(Icons.Rounded.Lock, "Totalmente privado", "Sem internet, sem conta, sem nuvem.")
            Feature(Icons.Rounded.HourglassBottom, "Limites por app", "Bloqueio automático quando o tempo acaba.")
            Feature(Icons.Rounded.SelfImprovement, "Modo Foco", "Pause distrações na hora ou por agendamento.")
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            Text(
                "Para medir seu uso, o Android precisa que você libere o \"Acesso ao uso\" para o Pausa.",
                color = P.Faint, fontSize = 13.sp, lineHeight = 18.sp,
            )
            Spacer(Modifier.height(14.dp))
            WideButton("Permitir acesso ao uso", primary = true) { Perms.openUsage(ctx) }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, text: String) {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(P.Surface),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = P.Violet, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = P.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(text, color = P.Muted, fontSize = 14.sp)
        }
    }
}
