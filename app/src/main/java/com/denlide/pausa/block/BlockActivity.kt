package com.denlide.pausa.block

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denlide.pausa.PausaApp
import com.denlide.pausa.data.Quotes
import com.denlide.pausa.ui.components.AmbientBackground
import com.denlide.pausa.ui.components.AppIcon
import com.denlide.pausa.ui.components.GoldButton
import com.denlide.pausa.ui.components.LocalApps
import com.denlide.pausa.ui.components.LocalScreenStart
import com.denlide.pausa.ui.components.Overline
import com.denlide.pausa.ui.components.enter
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.theme.P
import com.denlide.pausa.ui.theme.PausaTheme
import com.denlide.pausa.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos

class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as PausaApp
        val pkg = intent.getStringExtra(EXTRA_PKG) ?: return finish()
        val used = intent.getLongExtra(EXTRA_USED, 0)
        val limitMin = intent.getIntExtra(EXTRA_LIMIT, 0)
        val label = app.apps.label(pkg)
        val canExtend = !app.prefs.strict && !app.prefs.graceUsed(pkg)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })

        setContent {
            PausaTheme {
                CompositionLocalProvider(LocalApps provides app.apps, LocalScreenStart provides System.nanoTime()) {
                    BlockScreen(
                        pkg = pkg, label = label, usedMs = used, limitMin = limitMin,
                        why = app.prefs.personalWhy, canExtend = canExtend,
                        onLeave = ::goHome,
                        onExtend = {
                            app.prefs.grantGrace(pkg, GRACE_MIN)
                            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                            finish()
                        },
                    )
                }
            }
        }
    }

    /** Saiu da tela de pausa (botão início, recentes): ela some, e o app bloqueado continua bloqueado. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_USED = "used"
        const val EXTRA_LIMIT = "limit"
        const val GRACE_MIN = 5
    }
}

@Composable
private fun BlockScreen(
    pkg: String, label: String, usedMs: Long, limitMin: Int, why: String, canExtend: Boolean,
    onLeave: () -> Unit, onExtend: () -> Unit,
) {
    val quote = remember { Quotes.random() }
    val projection = remember { Quotes.yearProjection(label, usedMs) }

    // Respiração guiada: 4 s inspirando, 4 s expirando.
    val breath = rememberInfiniteTransition(label = "breath")
    val t by breath.animateFloat(0f, 1f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val b = ((1 - cos(2 * Math.PI * t)) / 2).toFloat()
    val inhale = t < 0.5f

    Box(Modifier.fillMaxSize().background(P.Bg)) {
        AmbientBackground(intensity = 0.8f + 0.6f * b)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(26.dp))
            Row(Modifier.enter(0), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(pkg, 22.dp, desaturate = true)
                Spacer(Modifier.width(10.dp))
                Overline("Pausa · $label", color = P.Gold)
            }

            // O orbe: cresce ao inspirar, encolhe ao expirar.
            Box(Modifier.size(230.dp).enter(1), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2
                    val r = maxR * (0.52f + 0.3f * b)
                    drawCircle(Brush.radialGradient(listOf(P.Gold.copy(alpha = 0.32f + 0.18f * b), P.GoldDeep.copy(alpha = 0.12f), Color.Transparent), center, r * 1.5f), r * 1.5f)
                    drawCircle(Brush.radialGradient(listOf(P.GoldBright.copy(alpha = 0.2f), P.Gold.copy(alpha = 0.06f)), center, r), r)
                    drawCircle(P.Gold.copy(alpha = 0.35f), r, style = Stroke(1.dp.toPx()))
                    drawCircle(P.Gold.copy(alpha = 0.12f), maxR * 0.97f, style = Stroke(1.dp.toPx()))
                }
                AnimatedContent(inhale, transitionSpec = { fadeIn(tween(900)) togetherWith fadeOut(tween(900)) }, label = "breathTxt") { inh ->
                    // Folga lateral: o itálico "passa" da caixa e seria cortado na troca de palavra.
                    Text(if (inh) "inspire" else "expire", style = Type.Lead.copy(fontStyle = FontStyle.Italic), color = P.GoldBright, modifier = Modifier.padding(horizontal = 10.dp))
                }
            }

            Text(
                buildAnnotatedString {
                    append("Seus $limitMin minutos de hoje ")
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = P.GoldBright)) { append("acabaram.") }
                },
                style = Type.Lead, textAlign = TextAlign.Center, modifier = Modifier.enter(2),
            )

            Spacer(Modifier.height(34.dp))
            Column(Modifier.enter(4), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("“", style = Type.Hero.copy(fontSize = 90.sp, lineHeight = 60.sp), color = P.Gold, modifier = Modifier.height(46.dp))
                Text(quote.text, style = Type.Quote, color = P.Text, textAlign = TextAlign.Center)
                quote.author?.let {
                    Spacer(Modifier.height(14.dp))
                    Text("— $it", style = Type.Body.copy(fontStyle = FontStyle.Italic, fontFamily = com.denlide.pausa.ui.theme.Serif, fontSize = 18.sp), color = P.Muted)
                }
            }

            if (why.isNotBlank()) {
                Spacer(Modifier.height(32.dp))
                val shape = RoundedCornerShape(26.dp)
                Column(
                    Modifier.enter(5).fillMaxWidth().clip(shape)
                        .background(Brush.linearGradient(listOf(P.Gold.copy(alpha = 0.12f), P.Gold.copy(alpha = 0.03f))))
                        .border(1.dp, Brush.verticalGradient(listOf(P.Gold.copy(alpha = 0.35f), P.Gold.copy(alpha = 0.08f))), shape)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Overline("Lembre do seu porquê", color = P.Gold)
                    Spacer(Modifier.height(10.dp))
                    Text(why, style = Type.Lead.copy(fontStyle = FontStyle.Italic, fontSize = 22.sp, lineHeight = 28.sp), color = P.Text, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.height(28.dp))
            Column(Modifier.enter(6), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Hoje no $label: ${formatDuration(usedMs)}", style = Type.SmallStrong, color = P.Text)
                projection?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = Type.Small, color = P.Muted, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.height(36.dp))
            Column(Modifier.enter(7)) {
                GoldButton("Voltar ao que importa", Modifier.fillMaxWidth(), onClick = onLeave)
                if (canExtend) {
                    Spacer(Modifier.height(12.dp))
                    HoldToExtend(onExtend)
                } else {
                    Spacer(Modifier.height(18.dp))
                    Text("Amanhã o contador recomeça. Você consegue.", style = Type.Small.copy(fontStyle = FontStyle.Italic), color = P.Faint, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** "Mais 5 minutos" exige segurar por 3 segundos: atrito de propósito, para você pensar duas vezes. */
@Composable
private fun HoldToExtend(onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .border(1.dp, P.StrokeHi, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val job = scope.launch {
                        progress.animateTo(1f, tween(((1f - progress.value) * 3000).toInt(), easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        delay(120)
                        onDone()
                    }
                    waitForUpOrCancellation()
                    if (progress.value < 1f) {
                        job.cancel()
                        scope.launch { progress.animateTo(0f, tween(400)) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(listOf(P.Gold.copy(alpha = 0.06f), P.Gold.copy(alpha = 0.22f))), size = Size(size.width * progress.value, size.height))
        }
        Text(
            if (progress.value > 0f) "Continue segurando…" else "Segure para mais ${BlockActivity.GRACE_MIN} minutos",
            style = Type.SmallStrong, color = P.Muted,
        )
    }
}
