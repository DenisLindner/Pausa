package app.pausa.block

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pausa.data.Apps
import app.pausa.data.History
import app.pausa.data.Store
import app.pausa.data.Quotes
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import app.pausa.ui.AppIcon
import app.pausa.ui.P
import app.pausa.ui.PausaTheme
import app.pausa.ui.fmt
import app.pausa.ui.fmtClock
import app.pausa.ui.fmtMin
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Tela cheia exibida por cima do app bloqueado. */
class BlockActivity : ComponentActivity() {
    private var target by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        target = intent
        onBackPressedDispatcher.addCallback(this) { goHome() }
        setContent {
            PausaTheme {
                target?.let { i ->
                    BlockScreen(
                        pkg = i.getStringExtra(EXTRA_PKG).orEmpty(),
                        reason = i.getStringExtra(EXTRA_REASON).orEmpty(),
                        onClose = ::goHome,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        target = intent
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        const val REASON_FOCUS = "focus"
        const val REASON_LIMIT = "limit"
        private const val EXTRA_PKG = "pkg"
        private const val EXTRA_REASON = "reason"

        fun intent(ctx: Context, pkg: String, reason: String) = Intent(ctx, BlockActivity::class.java)
            .putExtra(EXTRA_PKG, pkg)
            .putExtra(EXTRA_REASON, reason)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}

@androidx.compose.runtime.Composable
private fun BlockScreen(pkg: String, reason: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cfg by Store.config.collectAsState()
    val isFocus = reason == BlockActivity.REASON_FOCUS
    val label = remember(pkg) { Apps.label(ctx, pkg) }
    var used by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(pkg) {
        if (!isFocus) used = History.day(ctx, LocalDate.now()).apps.firstOrNull { it.pkg == pkg }?.ms
    }

    val title = if (isFocus) "Modo Foco ativo" else "Tempo esgotado"
    val subtitle = if (isFocus) {
        val until = when {
            cfg.focusUntil == Long.MAX_VALUE -> "até você encerrar o foco"
            cfg.manualFocus() -> "até " + LocalDateTime.ofInstant(Instant.ofEpochMilli(cfg.focusUntil), ZoneId.systemDefault())
                .let { fmtClock(it.hour * 60 + it.minute) }
            else -> cfg.activeSchedule()?.let { "até " + fmtClock(it.endMin) } ?: "por agora"
        }
        "$label está pausado $until."
    } else {
        val limit = cfg.limits[pkg]
        val u = used
        when {
            limit == null -> "Você atingiu o limite diário de $label."
            u == null -> "Você atingiu o limite diário de ${fmtMin(limit)} no $label."
            else -> "Você usou ${fmt(u)} de $label hoje.\nO limite é ${fmtMin(limit)}."
        }
    }

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(600)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(P.Bg)
            .background(
                Brush.radialGradient(
                    listOf((if (isFocus) P.Mint else P.Violet).copy(alpha = 0.22f), P.Bg),
                    radius = 1400f,
                )
            )
            .systemBarsPadding()
            .padding(28.dp),
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(bottom = 64.dp).alpha(enter.value).scale(0.94f + 0.06f * enter.value),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(pkg, 88.dp)
            Spacer(Modifier.height(28.dp))
            Text(title, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = P.Text)
            Spacer(Modifier.height(12.dp))
            Text(subtitle, fontSize = 16.sp, color = P.Muted, textAlign = TextAlign.Center, lineHeight = 23.sp)
            Spacer(Modifier.height(40.dp))
            val quote = remember(pkg, reason) { Quotes.random() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(P.Surface.copy(alpha = 0.7f))
                    .border(1.dp, P.Stroke, RoundedCornerShape(24.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("“", fontSize = 44.sp, lineHeight = 30.sp, color = if (isFocus) P.Mint else P.Violet, fontWeight = FontWeight.Bold)
                Text(
                    quote.text, fontSize = 17.sp, lineHeight = 25.sp, color = P.Text,
                    fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(quote.author, fontSize = 14.sp, color = P.Text, fontWeight = FontWeight.SemiBold)
                quote.source?.let { Text(it, fontSize = 12.sp, color = P.Faint, textAlign = TextAlign.Center) }
            }
        }
        Button(
            onClick = onClose,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = P.Text, contentColor = P.Bg),
        ) { Text("Voltar ao início", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
    }
}
