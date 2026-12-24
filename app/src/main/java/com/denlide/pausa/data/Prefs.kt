package com.denlide.pausa.data

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.LocalDate

/** Preferências simples (SharedPreferences), lidas também pelo serviço de bloqueio. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("pausa", Context.MODE_PRIVATE)

    /** Meta diária total de tempo de tela, em minutos. */
    var dailyGoalMin: Int
        get() = sp.getInt("goal", 180)
        set(v) = sp.edit().putInt("goal", v).apply()

    /** Modo rígido: sem "mais 5 minutos" na tela de pausa. */
    var strict: Boolean
        get() = sp.getBoolean("strict", false)
        set(v) = sp.edit().putBoolean("strict", v).apply()

    /** Frase pessoal mostrada na tela de pausa (o seu "porquê"). */
    var personalWhy: String
        get() = sp.getString("why", "") ?: ""
        set(v) = sp.edit().putString("why", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    /** Último mês (yyyy-MM) cujo relatório já foi avisado por notificação. */
    var lastReportNotified: String
        get() = sp.getString("report_notified", "") ?: ""
        set(v) = sp.edit().putString("report_notified", v).apply()

    /** Minutos extras concedidos hoje a um app (o "mais 5 minutos", uma vez por dia). */
    fun graceMs(pkg: String): Long = sp.getInt("grace_${pkg}_${LocalDate.now()}", 0) * 60_000L
    fun graceUsed(pkg: String): Boolean = sp.contains("grace_${pkg}_${LocalDate.now()}")
    fun grantGrace(pkg: String, minutes: Int) = sp.edit().putInt("grace_${pkg}_${LocalDate.now()}", minutes).apply()

    fun changes(): Flow<Unit> = callbackFlow {
        val l = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        sp.registerOnSharedPreferenceChangeListener(l)
        trySend(Unit)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }
}
