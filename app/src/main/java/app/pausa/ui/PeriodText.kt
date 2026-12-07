package app.pausa.ui

import app.pausa.data.Period
import app.pausa.data.PeriodType
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

fun monthName(ym: YearMonth, withYear: Boolean = false): String {
    val n = ym.month.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).lowercase()
    return if (withYear) "$n de ${ym.year}" else n
}

fun monthShort(ym: YearMonth): String = ym.month.getDisplayName(TextStyle.SHORT_STANDALONE, PtBr).lowercase().removeSuffix(".")

fun weekdayName(d: DayOfWeek): String = d.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).lowercase()

private val shortDate = DateTimeFormatter.ofPattern("d MMM", PtBr)

fun Period.title(): String = when (type) {
    PeriodType.WEEK -> "${start.format(shortDate)} – ${end.format(shortDate)}".replace(".", "")
    PeriodType.MONTH -> monthName(YearMonth.from(start)).replaceFirstChar { it.uppercase() } + " ${start.year}"
    PeriodType.QUARTER -> "${(start.monthValue - 1) / 3 + 1}º trimestre ${start.year}"
    PeriodType.SEMESTER -> "${if (start.monthValue == 1) 1 else 2}º semestre ${start.year}"
    PeriodType.YEAR -> "${start.year}"
}

/** Usado em comparações: "vs. novembro", "vs. 3º trimestre", "vs. 2025". */
fun Period.short(): String = when (type) {
    PeriodType.WEEK -> "semana anterior"
    PeriodType.MONTH -> monthName(YearMonth.from(start))
    PeriodType.QUARTER -> "${(start.monthValue - 1) / 3 + 1}º trimestre"
    PeriodType.SEMESTER -> "${if (start.monthValue == 1) 1 else 2}º semestre"
    PeriodType.YEAR -> "${start.year}"
}

private val intFmt: NumberFormat = NumberFormat.getIntegerInstance(PtBr)

fun fmtInt(n: Long): String = intFmt.format(n)

/** Horas inteiras para totais grandes ("1.234 h"); formato normal para valores pequenos. */
fun fmtHours(ms: Long): String = if (ms >= 10 * 3_600_000L) "${fmtInt(ms / 3_600_000L)} h" else fmt(ms)

/** Variação percentual entre médias; null quando não há base de comparação. */
fun pctChange(cur: Long, prev: Long?): Int? =
    if (prev == null || prev <= 0) null else (((cur - prev) * 100.0) / prev).let { Math.round(it).toInt() }
