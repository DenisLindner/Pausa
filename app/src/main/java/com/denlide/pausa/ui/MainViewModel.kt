package com.denlide.pausa.ui

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.denlide.pausa.PausaApp
import com.denlide.pausa.block.BlockerService
import com.denlide.pausa.data.AppLimit
import com.denlide.pausa.data.DayPoint
import com.denlide.pausa.data.InstalledApp
import com.denlide.pausa.data.MonthReport
import com.denlide.pausa.data.UsageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

data class Permissions(
    val usage: Boolean = false,
    val overlay: Boolean = false,
    val battery: Boolean = false,
    val accessibility: Boolean = false,
    val notifications: Boolean = false,
) {
    /** O bloqueio funciona: precisa saber o app aberto e poder abrir a tela de pausa por cima. */
    val canBlock get() = usage && (overlay || accessibility)
}

data class SettingsState(val goalMin: Int, val strict: Boolean, val why: String)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PausaApp
    private val repo = app.repo
    private val prefs = app.prefs

    private val _perms = MutableStateFlow(Permissions())
    val perms: StateFlow<Permissions> = _perms.asStateFlow()

    private val _today = MutableStateFlow(UsageSnapshot(emptyMap(), 0))
    val today: StateFlow<UsageSnapshot> = _today.asStateFlow()

    private val _week = MutableStateFlow<List<DayPoint>>(emptyList())
    val week: StateFlow<List<DayPoint>> = _week.asStateFlow()

    val limits: StateFlow<List<AppLimit>> = repo.limits.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val blocksToday: StateFlow<Int> = repo.blocksToday().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()
    private val _report = MutableStateFlow<MonthReport?>(null)
    val report: StateFlow<MonthReport?> = _report.asStateFlow()
    private val _firstMonth = MutableStateFlow(YearMonth.now())
    val firstMonth: StateFlow<YearMonth> = _firstMonth.asStateFlow()

    private val _installed = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installed: StateFlow<List<InstalledApp>> = _installed.asStateFlow()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    val onboarded get() = prefs.onboarded
    fun finishOnboarding() { prefs.onboarded = true }

    private fun readSettings() = SettingsState(prefs.dailyGoalMin, prefs.strict, prefs.personalWhy)

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        _perms.value = Permissions(
            usage = app.reader.hasPermission(),
            overlay = android.provider.Settings.canDrawOverlays(ctx),
            battery = ctx.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName),
            accessibility = BlockerService.isEnabled(ctx),
            notifications = NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
        )
    }

    /** Recalcula o dia, salva no histórico e recarrega semana e relatório. */
    fun refresh() = viewModelScope.launch {
        refreshPermissions()
        if (!_perms.value.usage) return@launch
        _today.value = withContext(Dispatchers.Default) { app.reader.today() }
        repo.syncRecent()
        _week.value = repo.lastDays(7)
        _firstMonth.value = repo.firstTrackedMonth() ?: YearMonth.now()
        _report.value = repo.monthReport(_month.value)
    }

    /** Atualização leve (só o dia de hoje), usada a cada minuto com o app aberto. */
    fun refreshToday() = viewModelScope.launch {
        if (!_perms.value.usage) return@launch
        _today.value = withContext(Dispatchers.Default) { app.reader.today() }
    }

    fun setMonth(m: YearMonth) = viewModelScope.launch {
        _month.value = m
        _report.value = null
        _report.value = repo.monthReport(m)
    }

    fun loadInstalled() = viewModelScope.launch {
        if (_installed.value.isEmpty()) _installed.value = withContext(Dispatchers.IO) { app.apps.launchable() }
    }

    fun saveLimit(pkg: String, minutes: Int, enabled: Boolean = true) = viewModelScope.launch { repo.saveLimit(pkg, minutes, enabled) }
    fun deleteLimit(pkg: String) = viewModelScope.launch { repo.deleteLimit(pkg) }

    fun setGoal(min: Int) { prefs.dailyGoalMin = min; _settings.value = readSettings(); refreshReport() }
    fun setStrict(v: Boolean) { prefs.strict = v; _settings.value = readSettings() }
    fun setWhy(v: String) { prefs.personalWhy = v; _settings.value = readSettings() }

    private fun refreshReport() = viewModelScope.launch { _report.value = repo.monthReport(_month.value) }

    fun todayDate(): LocalDate = LocalDate.now()
}
