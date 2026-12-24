package com.denlide.pausa.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Limite diário de um app. */
@Entity(tableName = "limits", primaryKeys = ["pkg"])
data class AppLimit(
    val pkg: String,
    val minutes: Int,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Tempo de tela de um app num dia (yyyy-MM-dd). Guardado para os relatórios do mês. */
@Entity(tableName = "daily_usage", primaryKeys = ["day", "pkg"])
data class DailyUsage(val day: String, val pkg: String, val ms: Long)

/** Totais de um dia. */
@Entity(tableName = "daily_stats", primaryKeys = ["day"])
data class DailyStats(val day: String, val totalMs: Long, val unlocks: Int)

/** Cada vez que a tela de pausa apareceu (o app foi bloqueado). */
@Entity(tableName = "block_events", primaryKeys = ["at"])
data class BlockEvent(val at: Long, val pkg: String, val day: String)

data class PkgTotal(val pkg: String, val ms: Long)

@Dao
interface LimitDao {
    @Query("SELECT * FROM limits ORDER BY createdAt")
    fun observe(): Flow<List<AppLimit>>

    @Query("SELECT * FROM limits")
    suspend fun all(): List<AppLimit>

    @Upsert suspend fun upsert(limit: AppLimit)

    @Query("DELETE FROM limits WHERE pkg = :pkg")
    suspend fun delete(pkg: String)
}

@Dao
interface UsageDao {
    @Query("DELETE FROM daily_usage WHERE day = :day")
    suspend fun clearDay(day: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsage(rows: List<DailyUsage>)

    @Upsert suspend fun upsertStats(stats: DailyStats)

    @Transaction
    suspend fun replaceDay(day: String, rows: List<DailyUsage>, stats: DailyStats) {
        clearDay(day)
        insertUsage(rows)
        upsertStats(stats)
    }

    @Query("SELECT * FROM daily_stats WHERE day BETWEEN :from AND :to ORDER BY day")
    suspend fun statsBetween(from: String, to: String): List<DailyStats>

    @Query("SELECT pkg, SUM(ms) AS ms FROM daily_usage WHERE day BETWEEN :from AND :to GROUP BY pkg ORDER BY ms DESC")
    suspend fun totalsBetween(from: String, to: String): List<PkgTotal>

    @Query("SELECT * FROM daily_usage WHERE day BETWEEN :from AND :to")
    suspend fun usageBetween(from: String, to: String): List<DailyUsage>

    @Query("SELECT MIN(day) FROM daily_stats")
    suspend fun firstDay(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(e: BlockEvent)

    @Query("SELECT COUNT(*) FROM block_events WHERE day BETWEEN :from AND :to")
    suspend fun blocksBetween(from: String, to: String): Int

    @Query("SELECT COUNT(*) FROM block_events WHERE day = :day")
    fun observeBlocks(day: String): Flow<Int>
}

@Database(entities = [AppLimit::class, DailyUsage::class, DailyStats::class, BlockEvent::class], version = 1, exportSchema = false)
abstract class PausaDb : RoomDatabase() {
    abstract fun limits(): LimitDao
    abstract fun usage(): UsageDao

    companion object {
        @Volatile private var instance: PausaDb? = null
        fun get(ctx: Context): PausaDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, PausaDb::class.java, "pausa.db").build().also { instance = it }
        }
    }
}
