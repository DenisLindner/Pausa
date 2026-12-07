package app.pausa.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import java.time.LocalDate

/** Banco local. Guarda configuração e o histórico diário (o Android só retém ~7 dias de eventos). */
class Db(context: Context) : SQLiteOpenHelper(context, "pausa.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE limits(pkg TEXT PRIMARY KEY, minutes INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE focus_apps(pkg TEXT PRIMARY KEY)")
        db.execSQL(
            "CREATE TABLE schedules(id INTEGER PRIMARY KEY AUTOINCREMENT, days INTEGER NOT NULL, " +
                "start_min INTEGER NOT NULL, end_min INTEGER NOT NULL, enabled INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE day_app(day INTEGER NOT NULL, pkg TEXT NOT NULL, ms INTEGER NOT NULL, " +
                "opens INTEGER NOT NULL, PRIMARY KEY(day, pkg))"
        )
        db.execSQL("CREATE TABLE day_stats(day INTEGER PRIMARY KEY, unlocks INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // ---- Limites ----

    fun limits(): Map<String, Int> =
        readableDatabase.rawQuery("SELECT pkg, minutes FROM limits", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getInt(1)) }
        }

    fun setLimit(pkg: String, minutes: Int?) {
        if (minutes == null) {
            writableDatabase.delete("limits", "pkg=?", arrayOf(pkg))
        } else {
            val cv = ContentValues().apply { put("pkg", pkg); put("minutes", minutes) }
            writableDatabase.insertWithOnConflict("limits", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    // ---- Foco ----

    fun focusApps(): Set<String> =
        readableDatabase.rawQuery("SELECT pkg FROM focus_apps", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }

    fun setFocusApps(apps: Set<String>) = writableDatabase.transaction {
        delete("focus_apps", null, null)
        apps.forEach { insert("focus_apps", null, ContentValues().apply { put("pkg", it) }) }
    }

    fun schedules(): List<Schedule> =
        readableDatabase.rawQuery("SELECT id, days, start_min, end_min, enabled FROM schedules ORDER BY start_min", null)
            .use { c ->
                buildList {
                    while (c.moveToNext()) add(Schedule(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4) == 1))
                }
            }

    fun saveSchedule(s: Schedule) {
        val cv = ContentValues().apply {
            put("days", s.days); put("start_min", s.startMin); put("end_min", s.endMin); put("enabled", if (s.enabled) 1 else 0)
        }
        if (s.id == 0L) writableDatabase.insert("schedules", null, cv)
        else writableDatabase.update("schedules", cv, "id=?", arrayOf(s.id.toString()))
    }

    fun deleteSchedule(id: Long) {
        writableDatabase.delete("schedules", "id=?", arrayOf(id.toString()))
    }

    // ---- Histórico ----

    fun readDay(date: LocalDate): DayUsage? {
        val key = date.toEpochDay().toString()
        val apps = readableDatabase.rawQuery("SELECT pkg, ms, opens FROM day_app WHERE day=? ORDER BY ms DESC", arrayOf(key))
            .use { c -> buildList { while (c.moveToNext()) add(AppUsage(c.getString(0), c.getLong(1), c.getInt(2))) } }
        val unlocks = readableDatabase.rawQuery("SELECT unlocks FROM day_stats WHERE day=?", arrayOf(key))
            .use { c -> if (c.moveToFirst()) c.getInt(0) else null }
        if (apps.isEmpty() && unlocks == null) return null
        return DayUsage(date, apps, unlocks ?: 0, null)
    }

    fun writeDay(d: DayUsage) = writableDatabase.transaction {
        val key = d.date.toEpochDay()
        delete("day_app", "day=?", arrayOf(key.toString()))
        d.apps.forEach { a ->
            insert("day_app", null, ContentValues().apply {
                put("day", key); put("pkg", a.pkg); put("ms", a.ms); put("opens", a.opens)
            })
        }
        insertWithOnConflict("day_stats", null, ContentValues().apply {
            put("day", key); put("unlocks", d.unlocks)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---- Agregados para resumos ----

    fun firstDay(): LocalDate? =
        readableDatabase.rawQuery("SELECT MIN(day) FROM day_stats", null).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) LocalDate.ofEpochDay(c.getLong(0)) else null
        }

    fun dailyTotals(from: LocalDate, to: LocalDate): Map<LocalDate, Long> =
        readableDatabase.rawQuery(
            "SELECT day, SUM(ms) FROM day_app WHERE day BETWEEN ? AND ? GROUP BY day",
            arrayOf(from.toEpochDay().toString(), to.toEpochDay().toString()),
        ).use { c -> buildMap { while (c.moveToNext()) put(LocalDate.ofEpochDay(c.getLong(0)), c.getLong(1)) } }

    fun appTotals(from: LocalDate, to: LocalDate): List<AppUsage> =
        readableDatabase.rawQuery(
            "SELECT pkg, SUM(ms), SUM(opens) FROM day_app WHERE day BETWEEN ? AND ? GROUP BY pkg ORDER BY 2 DESC",
            arrayOf(from.toEpochDay().toString(), to.toEpochDay().toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(AppUsage(c.getString(0), c.getLong(1), c.getInt(2))) } }

    fun unlocks(from: LocalDate, to: LocalDate): Int =
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(unlocks), 0) FROM day_stats WHERE day BETWEEN ? AND ?",
            arrayOf(from.toEpochDay().toString(), to.toEpochDay().toString()),
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    /** Todo o histórico, em ordem cronológica, para exportação. */
    fun exportRows(): List<ExportRow> =
        readableDatabase.rawQuery("SELECT day, pkg, ms, opens FROM day_app ORDER BY day, ms DESC", null).use { c ->
            buildList {
                while (c.moveToNext()) add(ExportRow(LocalDate.ofEpochDay(c.getLong(0)), c.getString(1), c.getLong(2), c.getInt(3)))
            }
        }
}

data class ExportRow(val date: LocalDate, val pkg: String, val ms: Long, val opens: Int)
