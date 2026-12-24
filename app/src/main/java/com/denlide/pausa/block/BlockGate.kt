package com.denlide.pausa.block

import android.content.Context
import android.content.Intent
import com.denlide.pausa.PausaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Porta única para abrir a tela de pausa. O vigia (GuardService) e a Acessibilidade podem
 * pedir o bloqueio ao mesmo tempo: aqui os pedidos repetidos viram um só.
 */
object BlockGate {
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastLaunch = HashMap<String, Long>()
    private val lastRecord = HashMap<String, Long>()

    @Synchronized
    fun block(ctx: Context, pkg: String, usedMs: Long, limitMin: Int) {
        val now = System.currentTimeMillis()
        if (now - (lastLaunch[pkg] ?: 0) < 2_500) return
        lastLaunch[pkg] = now
        ctx.startActivity(
            Intent(ctx, BlockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(BlockActivity.EXTRA_PKG, pkg)
                .putExtra(BlockActivity.EXTRA_USED, usedMs)
                .putExtra(BlockActivity.EXTRA_LIMIT, limitMin)
        )
        // Tentar abrir de novo em sequência conta como uma tentativa só.
        if (now - (lastRecord[pkg] ?: 0) > 8_000) {
            val app = ctx.applicationContext as PausaApp
            io.launch { app.repo.recordBlock(pkg) }
        }
        lastRecord[pkg] = now
    }
}
