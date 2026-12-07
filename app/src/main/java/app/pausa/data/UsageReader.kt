package app.pausa.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.LocalDate
import java.time.ZoneId

data class AppUsage(val pkg: String, val ms: Long, val opens: Int)

class DayUsage(
    val date: LocalDate,
    val apps: List<AppUsage>,
    val unlocks: Int,
    /** Uso por hora (24 posições). Nulo quando o dia veio só do histórico salvo. */
    val hourly: LongArray?,
) {
    val total: Long = apps.sumOf { it.ms }
    val opens: Int = apps.sumOf { it.opens }
}

private const val HOUR = 3_600_000L

/**
 * Calcula o tempo em primeiro plano a partir dos eventos brutos do sistema — o mesmo método
 * usado pelo "Bem-estar digital", mais preciso que os agregados de UsageStats.
 */
object UsageReader {
    @Volatile private var ignored: Set<String>? = null

    private fun ignored(ctx: Context): Set<String> = ignored ?: buildSet {
        add(ctx.packageName)
        add("com.android.systemui")
        add("android")
        addAll(Apps.launchers(ctx))
    }.also { ignored = it }

    fun read(ctx: Context, date: LocalDate, now: Long = System.currentTimeMillis()): DayUsage {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), now)
        val hourly = LongArray(24)
        if (end <= start) return DayUsage(date, emptyList(), 0, hourly)

        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        // Começa um pouco antes para capturar a sessão que já estava aberta à meia-noite.
        val events = usm.queryEvents(start - 3 * HOUR, end)
        val ign = ignored(ctx)

        val ms = HashMap<String, Long>()
        val opens = HashMap<String, Int>()
        val lastEnd = HashMap<String, Long>()
        var unlocks = 0
        var cur: String? = null
        var curStart = 0L

        fun close(t: Long) {
            val p = cur ?: return
            cur = null
            lastEnd[p] = t
            if (p in ign) return
            val s = maxOf(curStart, start)
            val e = minOf(t, end)
            if (e <= s) return
            ms[p] = (ms[p] ?: 0L) + (e - s)
            var x = s
            while (x < e) {
                val h = ((x - start) / HOUR).toInt().coerceIn(0, 23)
                val segEnd = if (h == 23) e else minOf(e, start + (h + 1) * HOUR)
                hourly[h] += segEnd - x
                x = segEnd
            }
        }

        val ev = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            val t = ev.timeStamp
            val p = ev.packageName ?: continue
            when (ev.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> if (cur != p) {
                    close(t)
                    val le = lastEnd[p]
                    // Troca de tela dentro do mesmo app não conta como nova abertura.
                    if (t >= start && p !in ign && (le == null || t - le > 2_000)) opens[p] = (opens[p] ?: 0) + 1
                    cur = p
                    curStart = t
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> if (cur == p) close(t)
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.DEVICE_SHUTDOWN -> close(t)
                UsageEvents.Event.KEYGUARD_HIDDEN -> if (t >= start) unlocks++
            }
        }
        close(end)

        val apps = ms.map { (p, v) -> AppUsage(p, v, opens[p] ?: 0) }.sortedByDescending { it.ms }
        return DayUsage(date, apps, unlocks, hourly)
    }
}
