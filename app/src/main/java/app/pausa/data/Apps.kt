package app.pausa.data

import android.content.Context
import android.content.Intent
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

data class AppInfo(val pkg: String, val label: String)

/** Nomes e ícones dos apps instalados, com cache em memória. */
object Apps {
    private val labels = ConcurrentHashMap<String, String>()
    private val icons = LruCache<String, ImageBitmap>(200)

    fun label(ctx: Context, pkg: String): String = labels.getOrPut(pkg) {
        val pm = ctx.packageManager
        runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }
            .getOrElse { pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
    }

    fun cachedIcon(pkg: String): ImageBitmap? = icons.get(pkg)

    fun icon(ctx: Context, pkg: String): ImageBitmap? {
        icons.get(pkg)?.let { return it }
        val drawable = runCatching { ctx.packageManager.getApplicationIcon(pkg) }.getOrNull() ?: return null
        return drawable.toBitmap(144, 144).asImageBitmap().also { icons.put(pkg, it) }
    }

    fun launchable(ctx: Context): List<AppInfo> =
        ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != ctx.packageName }
            .map { AppInfo(it, label(ctx, it)) }
            .sortedBy { it.label.lowercase() }

    fun launchers(ctx: Context): Set<String> =
        ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo.packageName }
            .toSet()
}
