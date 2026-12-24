package com.denlide.pausa

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.denlide.pausa.data.Apps
import com.denlide.pausa.data.PausaDb
import com.denlide.pausa.data.Prefs
import com.denlide.pausa.data.Repository
import com.denlide.pausa.data.UsageReader
import com.denlide.pausa.work.SnapshotWorker
import java.util.concurrent.TimeUnit

class PausaApp : Application() {
    lateinit var repo: Repository; private set
    lateinit var reader: UsageReader; private set
    lateinit var apps: Apps; private set
    lateinit var prefs: Prefs; private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        reader = UsageReader(this)
        apps = Apps(this)
        repo = Repository(PausaDb.get(this), reader, prefs)

        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_GUARD, "Proteção ativa", NotificationManager.IMPORTANCE_MIN)
                .apply { description = "Aviso fixo e discreto enquanto o Pausa vigia seus limites"; setShowBadge(false) }
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_REPORTS, "Relatórios", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Aviso quando o relatório do mês fica pronto" }
        )

        // Guarda o uso do dia a cada 4 horas, mesmo sem abrir o app.
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "snapshot", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SnapshotWorker>(4, TimeUnit.HOURS).build(),
        )
    }

    companion object { const val CHANNEL_REPORTS = "reports"; const val CHANNEL_GUARD = "guard" }
}
