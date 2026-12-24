package com.denlide.pausa.block

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Religa o vigia quando o celular liga e quando o app é atualizado. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> GuardService.start(ctx)
        }
    }
}
