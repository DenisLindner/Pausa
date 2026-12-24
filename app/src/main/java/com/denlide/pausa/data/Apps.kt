package com.denlide.pausa.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class InstalledApp(val pkg: String, val label: String)

/** Nomes e ícones dos apps instalados, com cache. */
class Apps(private val ctx: Context) {
    private val pm: PackageManager = ctx.packageManager
    private val labels = HashMap<String, String>()
    private val icons = LruCache<String, ImageBitmap>(120)

    fun launchable(): List<InstalledApp> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != ctx.packageName }
            .map { InstalledApp(it, label(it)) }
            .sortedBy { it.label.lowercase() }
    }

    fun label(pkg: String): String = synchronized(labels) {
        labels.getOrPut(pkg) {
            try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }
            catch (_: Exception) { pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
        }
    }

    fun icon(pkg: String): ImageBitmap? {
        icons[pkg]?.let { return it }
        return try {
            val d = pm.getApplicationIcon(pkg)
            val bmp = if (d is BitmapDrawable && d.bitmap != null) d.bitmap else {
                val size = 144
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
                    val c = Canvas(it); d.setBounds(0, 0, size, size); d.draw(c)
                }
            }
            bmp.asImageBitmap().also { icons.put(pkg, it) }
        } catch (_: Exception) { null }
    }
}
