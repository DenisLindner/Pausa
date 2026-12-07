package app.pausa

import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.pausa.data.Apps
import app.pausa.data.History
import app.pausa.data.Perms
import app.pausa.data.Store
import java.util.concurrent.TimeUnit
import android.app.PendingIntent
import android.content.Intent
import app.pausa.ui.DeepLink
import app.pausa.ui.MainActivity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class PausaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Notifier.createChannel(this)
        SyncWorker.schedule(this)
    }
}

/** Salva o histórico periodicamente, antes que o Android descarte os eventos antigos. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        if (Perms.usage(applicationContext)) {
            History.sync(applicationContext)
            Notifier.digests(applicationContext)
        }
        return Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "history-sync",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS).build(),
            )
        }
    }
}

object Notifier {
    private const val CHANNEL = "limits"
    private const val DIGESTS = "digests"

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Avisos de limite", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Avisa quando faltam poucos minutos para o limite de um app."
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(DIGESTS, "Resumos", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Resumo mensal e retrospectiva do ano."
            }
        )
    }

    /** Avisa (uma vez) quando o resumo do mês anterior e a retrospectiva do ano ficam prontos. */
    fun digests(ctx: Context) {
        val prefs = ctx.getSharedPreferences("pausa", Context.MODE_PRIVATE)
        val today = LocalDate.now()

        val last = YearMonth.from(today).minusMonths(1)
        if (today.dayOfMonth <= 7 && prefs.getString("digest_month", null) != last.toString()) {
            val hasData = Store.database.dailyTotals(last.atDay(1), last.atEndOfMonth()).isNotEmpty()
            if (hasData) {
                val name = last.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("pt-BR")).lowercase()
                val extra = when (last.monthValue) {
                    3, 9 -> " e do ${(last.monthValue - 1) / 3 + 1}º trimestre"
                    6 -> ", do 2º trimestre e do 1º semestre"
                    12 -> ", do 4º trimestre e do 2º semestre"
                    else -> ""
                }
                post(ctx, 1001, "Seu resumo de $name$extra está pronto", "Veja como você foi em comparação aos meses anteriores.", "month:$last")
            }
            prefs.edit().putString("digest_month", last.toString()).apply()
        }

        if (today.monthValue == 12 && prefs.getInt("digest_wrapped", 0) != today.year) {
            post(ctx, 1002, "Sua Retrospectiva ${today.year} chegou", "Seu ano no celular, em números.", "wrapped:${today.year}")
            prefs.edit().putInt("digest_wrapped", today.year).apply()
        }
    }

    @SuppressLint("MissingPermission")
    private fun post(ctx: Context, id: Int, title: String, text: String, dest: String) {
        if (!Perms.notifications(ctx)) return
        val open = Intent(ctx, MainActivity::class.java)
            .putExtra(DeepLink.EXTRA, dest)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, DIGESTS)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFF8B7CFF.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(id, n) }
    }

    @SuppressLint("MissingPermission")
    fun warn(ctx: Context, pkg: String, minutesLeft: Int) {
        if (!Perms.notifications(ctx)) return
        val label = Apps.label(ctx, pkg)
        val text = if (minutesLeft <= 1) "Falta menos de 1 minuto no $label." else "Restam $minutesLeft minutos no $label hoje."
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFF8B7CFF.toInt())
            .setContentTitle("Seu limite está chegando")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(pkg.hashCode(), n) }
    }
}
