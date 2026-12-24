package com.denlide.pausa.ui

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

val PT: Locale = Locale.forLanguageTag("pt-BR")

/** 2h 14m · 45m · 30s */
fun formatDuration(ms: Long): String {
    val totalMin = ms / 60_000
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        totalMin > 0 -> "${m}m"
        ms > 0 -> "${ms / 1000}s"
        else -> "0m"
    }
}

/** Versão curta para eixos: 2,5h · 40m */
fun formatShort(ms: Long): String {
    val min = ms / 60_000.0
    return if (min >= 60) "%.1fh".format(PT, min / 60).replace(",0h", "h") else "${min.toInt()}m"
}

fun monthName(m: YearMonth): String = m.month.getDisplayName(TextStyle.FULL_STANDALONE, PT).lowercase(PT)

fun monthTitle(m: YearMonth): String = monthName(m).replaceFirstChar { it.uppercase() } +
    if (m.year != YearMonth.now().year) " ${m.year}" else ""

fun weekdayShort(d: LocalDate): String =
    d.dayOfWeek.getDisplayName(TextStyle.SHORT, PT).replace(".", "").replaceFirstChar { it.uppercase() }

fun dayLabel(d: LocalDate): String {
    val wd = d.dayOfWeek.getDisplayName(TextStyle.FULL, PT)
    return "$wd, ${d.dayOfMonth} de ${d.month.getDisplayName(TextStyle.FULL, PT)}"
}
