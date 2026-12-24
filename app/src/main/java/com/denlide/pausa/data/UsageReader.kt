package com.denlide.pausa.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import java.time.LocalDate
import java.time.ZoneId

/** Tempo de tela por app num intervalo, e número de desbloqueios. */
data class UsageSnapshot(val perApp: Map<String, Long>, val unlocks: Int) {
    val totalMs: Long get() = perApp.values.sum()
}

/**
 * Calcula o tempo em primeiro plano a partir dos eventos brutos do sistema (mais preciso
 * que os agregados do UsageStatsManager, que se confundem na virada do dia).
 */
class UsageReader(private val ctx: Context) {
    private val usm = ctx.getSystemService(UsageStatsManager::class.java)

    /** Pacotes que não contam como "tempo de celular": este app, a tela inicial e a barra do sistema. */
    private val ignored: Set<String> by lazy {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = ctx.packageManager.queryIntentActivities(home, 0).map { it.activityInfo.packageName }
        (launchers + ctx.packageName + "com.android.systemui").toSet()
    }

    fun hasPermission(): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = if (android.os.Build.VERSION.SDK_INT >= 29)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun day(date: LocalDate): UsageSnapshot {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return range(start, end)
    }

    fun today(): UsageSnapshot = day(LocalDate.now())

    fun range(start: Long, end: Long): UsageSnapshot {
        val now = System.currentTimeMillis()
        val stop = minOf(end, now)
        if (stop <= start) return UsageSnapshot(emptyMap(), 0)
        val events = try { usm.queryEvents(start, stop) } catch (_: Exception) { null } ?: return UsageSnapshot(emptyMap(), 0)
        val list = ArrayList<UsageMath.Ev>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            list += UsageMath.Ev(e.packageName ?: continue, e.eventType, e.timeStamp)
        }
        val snap = UsageMath.compute(list, start, stop)
        return UsageSnapshot(snap.perApp.filterKeys { it !in ignored }, snap.unlocks)
    }

    /** Tempo de hoje de um único app (usado pelo bloqueador). */
    fun todayFor(pkg: String): Long = today().perApp[pkg] ?: 0L
}

/** O cálculo em si, sem Android: recebe os eventos em ordem e devolve o tempo por app. */
object UsageMath {
    data class Ev(val pkg: String, val type: Int, val ts: Long)

    const val RESUMED = 1          // UsageEvents.Event.ACTIVITY_RESUMED
    const val PAUSED = 2           // ACTIVITY_PAUSED
    const val SCREEN_OFF = 16      // SCREEN_NON_INTERACTIVE
    const val UNLOCK = 18          // KEYGUARD_HIDDEN
    const val STOPPED = 23         // ACTIVITY_STOPPED
    const val SHUTDOWN = 26        // DEVICE_SHUTDOWN

    fun compute(events: List<Ev>, start: Long, stop: Long): UsageSnapshot {
        val totals = HashMap<String, Long>()
        val open = HashMap<String, Long>()
        val seen = HashSet<String>()
        var unlocks = 0

        fun add(pkg: String, ms: Long) { if (ms > 0) totals[pkg] = (totals[pkg] ?: 0L) + ms }
        fun close(pkg: String, at: Long) { open.remove(pkg)?.let { add(pkg, at - it) } }

        for (e in events) {
            when (e.type) {
                RESUMED -> {
                    // Só um app em primeiro plano por vez: fecha o anterior se o "pausado" não veio.
                    open.keys.filter { it != e.pkg }.forEach { close(it, e.ts) }
                    if (e.pkg !in open) open[e.pkg] = e.ts
                    seen += e.pkg
                }
                PAUSED, STOPPED -> {
                    if (e.pkg in open) close(e.pkg, e.ts)
                    // Estava aberto desde antes do início do intervalo (ex.: passou da meia-noite).
                    else if (e.pkg !in seen && e.type == PAUSED) add(e.pkg, e.ts - start)
                    seen += e.pkg
                }
                SCREEN_OFF, SHUTDOWN -> open.keys.toList().forEach { close(it, e.ts) }
                UNLOCK -> unlocks++
            }
        }
        open.keys.toList().forEach { close(it, stop) }
        return UsageSnapshot(totals.filterValues { it >= 1000 }, unlocks)
    }
}
