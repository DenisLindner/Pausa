package app.pausa.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDateTime

/**
 * Agendamento do Modo Foco. [days] é uma máscara de bits (bit 0 = segunda … bit 6 = domingo).
 * Se [endMin] <= [startMin] a janela atravessa a meia-noite (ex.: 22:00 – 07:00).
 */
data class Schedule(
    val id: Long = 0,
    val days: Int = 0b0011111,
    val startMin: Int = 9 * 60,
    val endMin: Int = 18 * 60,
    val enabled: Boolean = true,
) {
    fun on(day: Int) = days and (1 shl day) != 0

    fun activeAt(t: LocalDateTime): Boolean {
        if (!enabled || days == 0) return false
        val m = t.hour * 60 + t.minute
        val d = t.dayOfWeek.value - 1
        val prev = (d + 6) % 7
        return when {
            startMin < endMin -> on(d) && m >= startMin && m < endMin
            startMin == endMin -> on(d)
            else -> (on(d) && m >= startMin) || (on(prev) && m < endMin)
        }
    }
}

data class Config(
    val limits: Map<String, Int> = emptyMap(),
    val focusApps: Set<String> = emptySet(),
    val schedules: List<Schedule> = emptyList(),
    /** Fim do foco manual (epoch ms). [Long.MAX_VALUE] = até desligar. */
    val focusUntil: Long = 0,
) {
    fun manualFocus(now: Long = System.currentTimeMillis()) = focusUntil > now
    fun activeSchedule(now: LocalDateTime = LocalDateTime.now()) = schedules.firstOrNull { it.activeAt(now) }
    fun focusActive() = manualFocus() || activeSchedule() != null
}

/** Fonte única da configuração. Pequena o bastante para viver em memória; grava direto no SQLite. */
object Store {
    private lateinit var db: Db
    private lateinit var prefs: SharedPreferences
    private val _config = MutableStateFlow(Config())
    val config: StateFlow<Config> = _config.asStateFlow()
    val database: Db get() = db

    fun init(context: Context) {
        db = Db(context)
        prefs = context.getSharedPreferences("pausa", Context.MODE_PRIVATE)
        _config.value = Config(db.limits(), db.focusApps(), db.schedules(), prefs.getLong("focus_until", 0))
    }

    fun setLimit(pkg: String, minutes: Int?) {
        db.setLimit(pkg, minutes)
        _config.update { c -> c.copy(limits = if (minutes == null) c.limits - pkg else c.limits + (pkg to minutes)) }
    }

    fun setFocusApps(apps: Set<String>) {
        db.setFocusApps(apps)
        _config.update { it.copy(focusApps = apps) }
    }

    fun setFocusApp(pkg: String, on: Boolean) =
        setFocusApps(if (on) config.value.focusApps + pkg else config.value.focusApps - pkg)

    fun saveSchedule(s: Schedule) {
        db.saveSchedule(s)
        _config.update { it.copy(schedules = db.schedules()) }
    }

    fun deleteSchedule(id: Long) {
        db.deleteSchedule(id)
        _config.update { it.copy(schedules = db.schedules()) }
    }

    fun startFocus(until: Long) {
        prefs.edit().putLong("focus_until", until).apply()
        _config.update { it.copy(focusUntil = until) }
    }

    fun stopFocus() = startFocus(0)
}
