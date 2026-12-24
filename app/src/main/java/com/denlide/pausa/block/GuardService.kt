package com.denlide.pausa.block

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.denlide.pausa.PausaApp
import com.denlide.pausa.R
import com.denlide.pausa.data.AppLimit
import com.denlide.pausa.ui.MainActivity
import com.denlide.pausa.ui.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * O vigia dos limites. Roda em primeiro plano (com uma notificação discreta) e, com a tela
 * ligada, confere a cada segundo qual app está aberto usando o "Acesso ao uso". Quando o
 * limite acaba, abre a tela de pausa por cima (permissão "Aparecer sobre outros apps").
 *
 * Não depende da Acessibilidade: funciona com as opções de desenvolvedor desligadas e
 * em apps instalados fora da Play Store.
 */
class GuardService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var app: PausaApp
    private lateinit var usm: UsageStatsManager
    private var loop: Job? = null

    @Volatile private var limits: Map<String, AppLimit> = emptyMap()
    private var screenOn = true
    private var lastQuery = 0L
    private var foreground: String? = null

    // Medição do app em primeiro plano: base calculada no histórico + tempo corrido desde então.
    private var basePkg: String? = null
    private var baseUsed = 0L
    private var baseAt = 0L
    private var warned = false
    private var lastNotifText = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> { screenOn = false; foreground = null; basePkg = null }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> { screenOn = true; startLoop() }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = application as PausaApp
        usm = getSystemService(UsageStatsManager::class.java)
        screenOn = getSystemService(PowerManager::class.java).isInteractive
        ContextCompat.registerReceiver(
            this, screenReceiver,
            IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        scope.launch { app.repo.limits.collect { list -> limits = list.filter { it.enabled }.associateBy { it.pkg } } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(
                this, NOTIF_ID, notification("Seus limites estão ativos"),
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Não deu para iniciar em primeiro plano", e)
            stopSelf(); return START_NOT_STICKY
        }
        startLoop()
        return START_STICKY
    }

    private fun startLoop() {
        if (loop?.isActive == true) return
        loop = scope.launch {
            while (isActive && screenOn) {
                val fast = try { tick() } catch (e: Exception) { Log.w(TAG, "tick", e); false }
                delay(if (fast) 1_000 else 1_500)
            }
        }
    }

    /** Uma conferência. Devolve true se um app com limite está aberto (confere mais rápido). */
    private suspend fun tick(): Boolean {
        if (!app.reader.hasPermission()) return false
        val now = System.currentTimeMillis()
        val from = if (lastQuery == 0L) now - 60 * 60_000 else lastQuery - 2_000
        withContext(Dispatchers.Default) {
            val ev = usm.queryEvents(from, now)
            val e = UsageEvents.Event()
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                when (e.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> foreground = e.packageName
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> foreground = null
                }
            }
        }
        lastQuery = now

        val pkg = foreground
        val limit = pkg?.let { limits[it] }
        if (pkg == null || limit == null) {
            basePkg = null
            updateNotif("Seus limites estão ativos")
            return false
        }

        // Recalcula a base pelo histórico ao trocar de app e a cada 30 s, para não acumular erro.
        if (basePkg != pkg || now - baseAt > 30_000) {
            if (basePkg != pkg) warned = false
            baseUsed = withContext(Dispatchers.Default) { app.reader.todayFor(pkg) }
            baseAt = now
            basePkg = pkg
        }
        val used = baseUsed + (now - baseAt)
        val allowed = limit.minutes * 60_000L + app.prefs.graceMs(pkg)
        val left = allowed - used
        val label = app.apps.label(pkg)

        if (left <= 0) {
            BlockGate.block(this, pkg, used, limit.minutes)
            updateNotif("$label: limite de hoje atingido")
        } else {
            if (left <= 60_000 && !warned) {
                warned = true
                Toast.makeText(this, "Falta 1 minuto no $label hoje.", Toast.LENGTH_LONG).show()
            }
            updateNotif("$label · restam ${formatDuration(left + 59_999)}")
        }
        return true
    }

    private fun updateNotif(text: String) {
        if (text == lastNotifText) return
        lastNotifText = text
        try { NotificationManagerCompat.from(this).notify(NOTIF_ID, notification(text)) } catch (_: SecurityException) {}
    }

    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, PausaApp.CHANNEL_GUARD)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle("Pausa")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onDestroy() {
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PausaGuard"
        private const val NOTIF_ID = 7

        /** Liga o vigia. Seguro chamar várias vezes; falha em silêncio se o sistema não deixar agora. */
        fun start(ctx: Context) {
            try { ContextCompat.startForegroundService(ctx, Intent(ctx, GuardService::class.java)) }
            catch (e: Exception) { Log.w(TAG, "Sem permissão para iniciar agora", e) }
        }

        fun canBlock(ctx: Context) = Settings.canDrawOverlays(ctx)
    }
}
