package com.denlide.pausa.block

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.denlide.pausa.PausaApp
import com.denlide.pausa.data.AppLimit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Observa qual app está na tela (só o nome do pacote, nada do conteúdo). Quando um app com
 * limite é aberto, mede o uso de hoje e agenda o bloqueio para o minuto exato em que o limite acaba.
 */
class BlockerService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var app: PausaApp

    @Volatile private var limits: Map<String, AppLimit> = emptyMap()
    private var current: String? = null
    private val ignored = HashSet<String>()

    private val checkRunnable = Runnable { current?.let { check(it) } }
    private val warnRunnable = Runnable {
        current?.let { Toast.makeText(this, "Falta 1 minuto no ${app.apps.label(it)} hoje.", Toast.LENGTH_LONG).show() }
    }

    override fun onServiceConnected() {
        app = application as PausaApp
        ignored += packageName
        ignored += "com.android.systemui"
        getSystemService(InputMethodManager::class.java).enabledInputMethodList.forEach { ignored += it.packageName }
        scope.launch {
            app.repo.limits.collect { list ->
                limits = list.filter { it.enabled }.associateBy { it.pkg }
                current?.let { check(it) }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignored || pkg == current) return
        current = pkg
        main.removeCallbacks(checkRunnable)
        main.removeCallbacks(warnRunnable)
        if (pkg in limits) check(pkg)
    }

    private fun check(pkg: String) {
        val limit = limits[pkg] ?: return
        scope.launch {
            val used = withContext(Dispatchers.Default) { app.reader.todayFor(pkg) }
            if (current != pkg) return@launch
            val allowed = limit.minutes * 60_000L + app.prefs.graceMs(pkg)
            val left = allowed - used
            main.removeCallbacks(checkRunnable)
            main.removeCallbacks(warnRunnable)
            if (left <= 0) {
                block(pkg, used, limit.minutes)
            } else {
                if (left > 60_000) main.postDelayed(warnRunnable, left - 60_000)
                main.postDelayed(checkRunnable, left + 750)
            }
        }
    }

    private fun block(pkg: String, usedMs: Long, limitMin: Int) {
        BlockGate.block(this, pkg, usedMs, limitMin)
        // Se você voltar ao app (ex.: pelos recentes), ele aparece de novo como "novo" e é bloqueado outra vez.
        current = null
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isEnabled(ctx: Context): Boolean {
            val me = ComponentName(ctx, BlockerService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return enabled.split(':').any { it.equals(me, ignoreCase = true) }
        }
    }
}
