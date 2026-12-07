package app.pausa.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Junta os eventos ao vivo (últimos dias) com o histórico salvo.
 * O uso de um dia só cresce; se a leitura ao vivo for menor que a salva, é porque o Android
 * já descartou eventos antigos — então mantém a versão salva.
 */
object History {
    private const val LIVE_DAYS = 7L
    private val cache = ConcurrentHashMap<LocalDate, DayUsage>()

    suspend fun day(ctx: Context, date: LocalDate): DayUsage = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        if (date > today) return@withContext DayUsage(date, emptyList(), 0, null)
        if (date != today) cache[date]?.let { return@withContext it }

        val db = Store.database
        val stored = db.readDay(date)
        val live = if (date > today.minusDays(LIVE_DAYS)) UsageReader.read(ctx, date) else null
        val result = when {
            live == null -> stored
            stored == null || live.total >= stored.total -> live.also { if (it.apps.isNotEmpty() || it.unlocks > 0) db.writeDay(it) }
            else -> stored
        } ?: DayUsage(date, emptyList(), 0, null)

        if (date != today) cache[date] = result
        result
    }

    suspend fun range(ctx: Context, from: LocalDate, to: LocalDate): List<DayUsage> {
        val out = ArrayList<DayUsage>()
        var d = from
        while (d <= to) { out += day(ctx, d); d = d.plusDays(1) }
        return out
    }

    /** Garante que os últimos dias estão salvos antes de o Android descartar os eventos. */
    suspend fun sync(ctx: Context) {
        val today = LocalDate.now()
        range(ctx, today.minusDays(LIVE_DAYS - 1), today)
    }
}
