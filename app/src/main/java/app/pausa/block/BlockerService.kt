package app.pausa.block

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import app.pausa.Notifier
import app.pausa.data.Store
import app.pausa.data.UsageReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Observa apenas qual app está em primeiro plano (não lê conteúdo da tela) e aplica
 * limites diários e o Modo Foco. Reavalia exatamente quando o limite vai acabar.
 */
class BlockerService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = MainScope()
    private var job: Job? = null
    private var current: String? = null
    private var keyboards: Set<String> = emptySet()

    private var usage: Map<String, Long> = emptyMap()
    private var usageAt = 0L
    private var usageDay: LocalDate? = null

    private val warned = mutableSetOf<String>()
    private var warnedDay: LocalDate? = null

    private val recheck = Runnable { current?.let { evaluate(it, fresh = true) } }

    override fun onServiceConnected() {
        keyboards = getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }.toSet()
        scope.launch { Store.config.drop(1).collect { current?.let { evaluate(it, fresh = false) } } }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg in keyboards || pkg == current) return
        current = pkg
        evaluate(pkg, fresh = false)
    }

    private fun evaluate(pkg: String, fresh: Boolean) {
        handler.removeCallbacks(recheck)
        job?.cancel()
        val cfg = Store.config.value
        val inFocus = pkg in cfg.focusApps
        val limit = cfg.limits[pkg]
        if (!inFocus && limit == null) return

        job = scope.launch {
            if (inFocus && cfg.focusActive()) {
                block(pkg, BlockActivity.REASON_FOCUS)
                return@launch
            }
            var next = if (inFocus) 60_000L else Long.MAX_VALUE // agendamentos podem começar a qualquer minuto
            if (limit != null) {
                val used = withContext(Dispatchers.IO) { usedToday(pkg, fresh) }
                if (current != pkg) return@launch
                val remaining = limit * 60_000L - used
                if (remaining <= 0) {
                    block(pkg, BlockActivity.REASON_LIMIT)
                    return@launch
                }
                warnIfClose(pkg, remaining)
                next = minOf(next, if (remaining > WARN_MS) remaining - WARN_MS else remaining)
            }
            handler.postDelayed(recheck, next.coerceAtLeast(1_000L) + 300)
        }
    }

    @Synchronized
    private fun usedToday(pkg: String, fresh: Boolean): Long {
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        if (fresh || today != usageDay || now - usageAt > 15_000) {
            usage = UsageReader.read(this, today, now).apps.associate { it.pkg to it.ms }
            usageAt = now
            usageDay = today
        }
        return usage[pkg] ?: 0L
    }

    private fun warnIfClose(pkg: String, remaining: Long) {
        val today = LocalDate.now()
        if (warnedDay != today) { warned.clear(); warnedDay = today }
        if (remaining <= WARN_MS && warned.add(pkg)) {
            Notifier.warn(this, pkg, ((remaining + 59_999) / 60_000).toInt())
        }
    }

    private fun block(pkg: String, reason: String) {
        current = null
        handler.removeCallbacks(recheck)
        performGlobalAction(GLOBAL_ACTION_HOME)
        startActivity(BlockActivity.intent(this, pkg, reason))
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(recheck)
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val WARN_MS = 5 * 60_000L
    }
}
