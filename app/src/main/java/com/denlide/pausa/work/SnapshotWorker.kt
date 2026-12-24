package com.denlide.pausa.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.denlide.pausa.PausaApp
import com.denlide.pausa.R
import com.denlide.pausa.ui.MainActivity
import com.denlide.pausa.ui.formatDuration
import com.denlide.pausa.ui.monthName
import java.time.YearMonth

/** Salva o uso recente no banco e, no começo de cada mês, avisa que o relatório está pronto. */
class SnapshotWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as PausaApp
        app.repo.syncRecent()
        com.denlide.pausa.block.GuardService.start(app) // garante que o vigia continua de pé
        notifyMonthlyReport(app)
        return Result.success()
    }

    @android.annotation.SuppressLint("MissingPermission") // conferido com areNotificationsEnabled()
    private suspend fun notifyMonthlyReport(app: PausaApp) {
        val prev = YearMonth.now().minusMonths(1)
        if (app.prefs.lastReportNotified == prev.toString()) return
        val report = app.repo.monthReport(prev)
        if (report.trackedDays < 3) return
        app.prefs.lastReportNotified = prev.toString()
        if (!NotificationManagerCompat.from(app).areNotificationsEnabled()) return

        val open = PendingIntent.getActivity(
            app, 0,
            Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_REPORT_MONTH, prev.toString()),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(app, PausaApp.CHANNEL_REPORTS)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle("Seu relatório de ${monthName(prev)} está pronto")
            .setContentText("Média de ${formatDuration(report.avgMs)} por dia. Veja como foi o seu mês.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(app).notify(1, n)
    }
}
