package com.denlide.pausa.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import com.denlide.pausa.PausaApp
import com.denlide.pausa.ui.components.LocalApps
import com.denlide.pausa.ui.theme.PausaTheme
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val openReport = intent.getStringExtra(EXTRA_REPORT_MONTH)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        openReport?.let { vm.setMonth(it) }
        setContent {
            PausaTheme {
                CompositionLocalProvider(LocalApps provides (application as PausaApp).apps) {
                    PausaRoot(vm, startOnReports = openReport != null)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        com.denlide.pausa.block.GuardService.start(this)
    }

    companion object { const val EXTRA_REPORT_MONTH = "report_month" }
}
