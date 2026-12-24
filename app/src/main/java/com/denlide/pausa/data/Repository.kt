package com.denlide.pausa.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

data class DayPoint(val date: LocalDate, val totalMs: Long, val unlocks: Int)

data class MonthReport(
    val month: YearMonth,
    val days: List<DayPoint>,          // um ponto por dia do mês (até hoje), 0 quando sem dados
    val trackedDays: Int,
    val totalMs: Long,
    val avgMs: Long,
    val prevAvgMs: Long?,              // média diária do mês anterior, para comparar
    val avgUnlocks: Int,
    val topApps: List<PkgTotal>,
    val lightest: DayPoint?,
    val heaviest: DayPoint?,
    val blocks: Int,
    val daysWithinGoal: Int,
    val weekdayAvgMs: Long,
    val weekendAvgMs: Long,
)

class Repository(
    private val db: PausaDb,
    private val reader: UsageReader,
    val prefs: Prefs,
) {
    val limits = db.limits().observe()
    fun blocksToday() = db.usage().observeBlocks(LocalDate.now().toString())

    suspend fun saveLimit(pkg: String, minutes: Int, enabled: Boolean = true) =
        db.limits().upsert(AppLimit(pkg, minutes, enabled))

    suspend fun deleteLimit(pkg: String) = db.limits().delete(pkg)

    suspend fun recordBlock(pkg: String) {
        val now = System.currentTimeMillis()
        db.usage().insertBlock(BlockEvent(now, pkg, LocalDate.now().toString()))
    }

    /**
     * Copia o uso dos últimos dias para o banco. O Android só guarda o histórico detalhado por
     * alguns dias; guardando aqui, os relatórios do mês ficam completos.
     */
    suspend fun syncRecent(days: Int = 9) = withContext(Dispatchers.IO) {
        if (!reader.hasPermission()) return@withContext
        val today = LocalDate.now()
        val dao = db.usage()
        for (i in days - 1 downTo 0) {
            val d = today.minusDays(i.toLong())
            val snap = reader.day(d)
            val existing = dao.statsBetween(d.toString(), d.toString()).firstOrNull()
            // Nunca troca um dia já salvo por um mais "curto": o sistema pode ter apagado eventos antigos.
            if (existing != null && snap.totalMs < existing.totalMs) continue
            if (existing == null && snap.totalMs == 0L && i > 0) continue
            dao.replaceDay(
                d.toString(),
                snap.perApp.map { DailyUsage(d.toString(), it.key, it.value) },
                DailyStats(d.toString(), snap.totalMs, snap.unlocks),
            )
        }
    }

    suspend fun lastDays(n: Int): List<DayPoint> = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val from = today.minusDays(n - 1L)
        val map = db.usage().statsBetween(from.toString(), today.toString()).associateBy { it.day }
        (0 until n).map { from.plusDays(it.toLong()) }.map { d ->
            val s = map[d.toString()]
            DayPoint(d, s?.totalMs ?: 0, s?.unlocks ?: 0)
        }
    }

    suspend fun firstTrackedMonth(): YearMonth? = withContext(Dispatchers.IO) {
        db.usage().firstDay()?.let { YearMonth.from(LocalDate.parse(it)) }
    }

    suspend fun monthReport(month: YearMonth): MonthReport = withContext(Dispatchers.IO) {
        val dao = db.usage()
        val today = LocalDate.now()
        val first = month.atDay(1)
        val last = minOf(month.atEndOfMonth(), today)
        val stats = if (last < first) emptyList() else dao.statsBetween(first.toString(), last.toString())
        val byDay = stats.associateBy { it.day }
        val days = if (last < first) emptyList() else
            (0..(last.toEpochDay() - first.toEpochDay())).map { first.plusDays(it) }.map { d ->
                val s = byDay[d.toString()]
                DayPoint(d, s?.totalMs ?: 0, s?.unlocks ?: 0)
            }
        val tracked = days.filter { byDay.containsKey(it.date.toString()) }
        val total = tracked.sumOf { it.totalMs }
        val avg = if (tracked.isEmpty()) 0 else total / tracked.size

        val prev = month.minusMonths(1)
        val prevStats = dao.statsBetween(prev.atDay(1).toString(), prev.atEndOfMonth().toString())
        val prevAvg = if (prevStats.isEmpty()) null else prevStats.sumOf { it.totalMs } / prevStats.size

        // Dias completos (hoje ainda está em andamento) para "dia mais leve/intenso"
        val complete = tracked.filter { it.date != today }
        val goalMs = prefs.dailyGoalMin * 60_000L
        val (weekend, weekday) = tracked.partition { it.date.dayOfWeek.value >= 6 }

        MonthReport(
            month = month,
            days = days,
            trackedDays = tracked.size,
            totalMs = total,
            avgMs = avg,
            prevAvgMs = prevAvg,
            avgUnlocks = if (tracked.isEmpty()) 0 else tracked.sumOf { it.unlocks } / tracked.size,
            topApps = dao.totalsBetween(first.toString(), last.toString()).take(8),
            lightest = complete.minByOrNull { it.totalMs },
            heaviest = complete.maxByOrNull { it.totalMs },
            blocks = dao.blocksBetween(first.toString(), last.toString()),
            daysWithinGoal = complete.count { it.totalMs <= goalMs },
            weekdayAvgMs = if (weekday.isEmpty()) 0 else weekday.sumOf { it.totalMs } / weekday.size,
            weekendAvgMs = if (weekend.isEmpty()) 0 else weekend.sumOf { it.totalMs } / weekend.size,
        )
    }
}
