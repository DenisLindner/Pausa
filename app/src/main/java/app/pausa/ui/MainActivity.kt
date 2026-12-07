package app.pausa.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.pausa.data.Perms
import app.pausa.ui.screens.AppDetailScreen
import app.pausa.ui.screens.FocusScreen
import app.pausa.ui.screens.HistoryScreen
import app.pausa.ui.screens.LimitsScreen
import app.pausa.ui.screens.OnboardingScreen
import app.pausa.ui.screens.SettingsScreen
import app.pausa.ui.screens.TodayScreen
import app.pausa.ui.screens.WrappedScreen
import app.pausa.data.Period
import app.pausa.data.PeriodType
import android.content.Intent
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        DeepLink.from(intent)
        setContent { PausaTheme { Root() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        DeepLink.from(intent)
    }
}

/** Destinos abertos a partir de notificações: "month:2026-11" ou "wrapped:2026". */
object DeepLink {
    const val EXTRA = "dest"
    val pending = MutableStateFlow<String?>(null)
    val history = MutableStateFlow<Period?>(null)

    fun from(intent: Intent?) {
        intent?.getStringExtra(EXTRA)?.let { pending.value = it }
        intent?.removeExtra(EXTRA)
    }
}

@Composable
private fun Root() {
    val ctx = LocalContext.current
    val hasUsage = rememberOnResume { Perms.usage(ctx) }
    Box(Modifier.fillMaxSize().background(P.Bg)) {
        Crossfade(hasUsage, animationSpec = tween(400), label = "root") { ok ->
            if (ok) MainNav() else OnboardingScreen()
        }
    }
}

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Today("today", "Hoje", Icons.Rounded.DonutLarge),
    History("history", "Histórico", Icons.Rounded.BarChart),
    Limits("limits", "Limites", Icons.Rounded.HourglassBottom),
    Focus("focus", "Foco", Icons.Rounded.SelfImprovement),
}

@Composable
private fun MainNav() {
    val ctx = LocalContext.current
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTab = Tab.entries.any { it.route == route }

    // Pede permissão de notificação uma vez (avisos de limite).
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val link by DeepLink.pending.collectAsState()
    LaunchedEffect(link) {
        val d = link ?: return@LaunchedEffect
        DeepLink.pending.value = null
        when {
            d.startsWith("wrapped:") -> d.removePrefix("wrapped:").toIntOrNull()?.let { nav.navigate("wrapped/$it") }
            d.startsWith("month:") -> runCatching { YearMonth.parse(d.removePrefix("month:")) }.getOrNull()?.let { ym ->
                DeepLink.history.value = Period(PeriodType.MONTH, ym.atDay(1))
                nav.navigate(Tab.History.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
        }
    }

    Scaffold(
        containerColor = P.Bg,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(isTab, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
                BottomBar(route) { tab ->
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { padding ->
        val bottom: Dp = padding.calculateBottomPadding()
        val openApp: (String) -> Unit = { nav.navigate("app/$it") }
        NavHost(
            nav,
            startDestination = Tab.Today.route,
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) },
        ) {
            composable(Tab.Today.route) { TodayScreen(bottom, openApp) { nav.navigate("settings") } }
            composable(Tab.History.route) { HistoryScreen(bottom, openApp) { nav.navigate("wrapped/$it") } }
            composable(Tab.Limits.route) { LimitsScreen(bottom) }
            composable(Tab.Focus.route) { FocusScreen(bottom) }
            composable("app/{pkg}") { e -> AppDetailScreen(e.arguments?.getString("pkg").orEmpty()) { nav.popBackStack() } }
            composable("settings") { SettingsScreen { nav.popBackStack() } }
            composable("wrapped/{year}") { e ->
                WrappedScreen(e.arguments?.getString("year")?.toIntOrNull() ?: java.time.LocalDate.now().year) { nav.popBackStack() }
            }
        }
    }
}

@Composable
private fun BottomBar(current: String?, onTab: (Tab) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, P.Bg.copy(alpha = 0.95f), P.Bg)))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
    ) {
        val shape = RoundedCornerShape(28.dp)
        Row(
            Modifier.fillMaxWidth().clip(shape).background(P.Surface).border(1.dp, P.Stroke, shape).padding(6.dp),
        ) {
            Tab.entries.forEach { t ->
                val sel = t.route == current
                val bg by animateColorAsState(if (sel) P.Violet.copy(alpha = 0.16f) else Color.Transparent, label = "tabBg")
                val fg by animateColorAsState(if (sel) P.Violet else P.Muted, label = "tabFg")
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(bg)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onTab(t) }
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(t.icon, null, tint = fg, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(t.label, fontSize = 11.sp, color = fg, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}
