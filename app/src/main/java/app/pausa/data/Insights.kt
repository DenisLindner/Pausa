package app.pausa.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class PeriodType(val label: String) {
    WEEK("Semana"), MONTH("Mês"), QUARTER("Trimestre"), SEMESTER("Semestre"), YEAR("Ano")
}

/** Um intervalo de calendário. Semana é móvel (7 dias terminando hoje); os demais seguem o calendário. */
data class Period(val type: PeriodType, val start: LocalDate) {
    val end: LocalDate
        get() = when (type) {
            PeriodType.WEEK -> start.plusDays(6)
            PeriodType.MONTH -> start.plusMonths(1).minusDays(1)
            PeriodType.QUARTER -> start.plusMonths(3).minusDays(1)
            PeriodType.SEMESTER -> start.plusMonths(6).minusDays(1)
            PeriodType.YEAR -> start.plusYears(1).minusDays(1)
        }

    fun shift(n: Long) = Period(
        type,
        when (type) {
            PeriodType.WEEK -> start.plusWeeks(n)
            PeriodType.MONTH -> start.plusMonths(n)
            PeriodType.QUARTER -> start.plusMonths(3 * n)
            PeriodType.SEMESTER -> start.plusMonths(6 * n)
            PeriodType.YEAR -> start.plusYears(n)
        },
    )

    val prev get() = shift(-1)
    val next get() = shift(1)

    val months: List<YearMonth>
        get() = generateSequence(YearMonth.from(start)) { it.plusMonths(1) }.takeWhile { !it.atDay(1).isAfter(end) }.toList()

    val dates: List<LocalDate>
        get() = generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()

    companion object {
        fun current(type: PeriodType, today: LocalDate = LocalDate.now()) = Period(
            type,
            when (type) {
                PeriodType.WEEK -> today.minusDays(6)
                PeriodType.MONTH -> today.withDayOfMonth(1)
                PeriodType.QUARTER -> LocalDate.of(today.year, (today.monthValue - 1) / 3 * 3 + 1, 1)
                PeriodType.SEMESTER -> LocalDate.of(today.year, if (today.monthValue <= 6) 1 else 7, 1)
                PeriodType.YEAR -> LocalDate.of(today.year, 1, 1)
            },
        )
    }
}

class Summary(
    val period: Period,
    val daily: Map<LocalDate, Long>,
    val apps: List<AppUsage>,
    val unlocks: Int,
    /** Primeiro e último dia com registro dentro do período (null se não houver nenhum). */
    val trackedFrom: LocalDate?,
    val trackedTo: LocalDate?,
) {
    val days: Int = if (trackedFrom == null || trackedTo == null) 0 else ChronoUnit.DAYS.between(trackedFrom, trackedTo).toInt() + 1
    val total: Long = daily.values.sum()
    val avg: Long = if (days > 0) total / days else 0L
    val opens: Int = apps.sumOf { it.opens }

    /** Dias completos acompanhados (exclui hoje, que ainda está em andamento). */
    private val fullDays: List<LocalDate>
        get() = if (days == 0) emptyList()
        else generateSequence(trackedFrom!!) { it.plusDays(1) }.takeWhile { !it.isAfter(trackedTo!!) && it != LocalDate.now() }.toList()

    val busiest: Pair<LocalDate, Long>? get() = fullDays.map { it to (daily[it] ?: 0L) }.maxByOrNull { it.second }
    val calmest: Pair<LocalDate, Long>? get() = fullDays.map { it to (daily[it] ?: 0L) }.minByOrNull { it.second }

    fun appAvg(pkg: String): Long? = if (days == 0) null else apps.firstOrNull { it.pkg == pkg }?.ms?.div(days)

    /** Média diária por dia da semana (segunda = 0). */
    val weekdayAvg: List<Long?>
        get() = DayOfWeek.entries.map { dow ->
            val ds = fullDays.filter { it.dayOfWeek == dow }
            if (ds.isEmpty()) null else ds.sumOf { daily[it] ?: 0L } / ds.size
        }
}

class Wrapped(
    val year: Int,
    val summary: Summary,
    val months: List<Pair<YearMonth, Long?>>,
    val prevYearAvg: Long?,
)

/** Resumos por período, calculados a partir do histórico local. */
object Insights {

    suspend fun summary(ctx: Context, p: Period): Summary = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        if (!p.end.isBefore(today.minusDays(7))) History.sync(ctx)
        val db = Store.database
        val first = db.firstDay()
        val from = if (first == null) null else maxOf(p.start, first)
        val to = minOf(p.end, today)
        val valid = from != null && !to.isBefore(from)
        Summary(
            period = p,
            daily = db.dailyTotals(p.start, p.end),
            apps = db.appTotals(p.start, p.end),
            unlocks = db.unlocks(p.start, p.end),
            trackedFrom = if (valid) from else null,
            trackedTo = if (valid) to else null,
        )
    }

    /** Média diária de cada mês (null quando o mês não tem registro). */
    suspend fun monthAverages(ctx: Context, months: List<YearMonth>): List<Pair<YearMonth, Long?>> =
        months.map { ym -> ym to summary(ctx, Period(PeriodType.MONTH, ym.atDay(1))).takeIf { it.days > 0 }?.avg }

    suspend fun wrapped(ctx: Context, year: Int): Wrapped {
        val p = Period(PeriodType.YEAR, LocalDate.of(year, 1, 1))
        val s = summary(ctx, p)
        val prev = summary(ctx, p.prev).takeIf { it.days >= 30 }
        return Wrapped(year, s, monthAverages(ctx, p.months), prev?.avg)
    }
}
