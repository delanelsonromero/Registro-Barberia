package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ArgentinaTimeUtils {
    val ARGENTINA_TZ: TimeZone = TimeZone.getTimeZone("America/Argentina/Buenos_Aires")
    val ARGENTINA_LOCALE: Locale = Locale("es", "AR")

    private fun isoFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = ARGENTINA_TZ
            isLenient = false
        }

    private fun displayDateFormat(): SimpleDateFormat =
        SimpleDateFormat("dd/MM/yyyy", ARGENTINA_LOCALE).apply {
            timeZone = ARGENTINA_TZ
        }

    private fun longDisplayDateFormat(): SimpleDateFormat =
        SimpleDateFormat("EEEE, d 'de' MMMM", ARGENTINA_LOCALE).apply {
            timeZone = ARGENTINA_TZ
        }

    private fun shortDateFormat(): SimpleDateFormat =
        SimpleDateFormat("EEE d/MM", ARGENTINA_LOCALE).apply {
            timeZone = ARGENTINA_TZ
        }

    private fun dateTimeFormat(): SimpleDateFormat =
        SimpleDateFormat("dd/MM/yyyy HH:mm", ARGENTINA_LOCALE).apply {
            timeZone = ARGENTINA_TZ
        }

    fun calendarNow(): Calendar = Calendar.getInstance(ARGENTINA_TZ, ARGENTINA_LOCALE)

    fun todayIso(): String = isoFormat().format(calendarNow().time)

    fun currentMinuteOfDay(): Int {
        val cal = calendarNow()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun addDaysIso(baseIso: String, days: Int): String {
        val cal = parseIsoToCalendar(baseIso) ?: calendarNow()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return isoFormat().format(cal.time)
    }

    fun parseIsoToCalendar(dateIso: String): Calendar? {
        return try {
            val date = isoFormat().parse(dateIso) ?: return null
            Calendar.getInstance(ARGENTINA_TZ, ARGENTINA_LOCALE).apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun calendarToIso(cal: Calendar): String {
        val copy = cal.clone() as Calendar
        copy.timeZone = ARGENTINA_TZ
        return isoFormat().format(copy.time)
    }

    /**
     * Returns ISO day of week: 1 = Lunes ... 7 = Domingo
     */
    fun dayOfWeekIso(dateIso: String): Int {
        val cal = parseIsoToCalendar(dateIso) ?: calendarNow()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun dayNameSpanish(dayIso: Int): String = when (dayIso) {
        1 -> "Lunes"
        2 -> "Martes"
        3 -> "Miércoles"
        4 -> "Jueves"
        5 -> "Viernes"
        6 -> "Sábado"
        7 -> "Domingo"
        else -> "Día"
    }

    fun formatIsoToDisplay(dateIso: String): String {
        val cal = parseIsoToCalendar(dateIso) ?: return dateIso
        return displayDateFormat().format(cal.time)
    }

    fun formatIsoToLongHeader(dateIso: String): String {
        val cal = parseIsoToCalendar(dateIso) ?: return dateIso
        val raw = longDisplayDateFormat().format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ARGENTINA_LOCALE) else it.toString() }
    }

    fun formatIsoToShort(dateIso: String): String {
        val cal = parseIsoToCalendar(dateIso) ?: return dateIso
        val raw = shortDateFormat().format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ARGENTINA_LOCALE) else it.toString() }
    }

    fun formatMillisDate(millis: Long): String = displayDateFormat().format(Date(millis))

    fun formatMillisDateTime(millis: Long): String = dateTimeFormat().format(Date(millis))

    fun formatRelativeTime(millis: Long): String {
        val diffMin = ((System.currentTimeMillis() - millis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1 -> "hace instantes"
            diffMin < 60 -> "hace $diffMin min"
            diffMin < 1440 -> "hace ${diffMin / 60} h"
            else -> formatMillisDate(millis)
        }
    }

    fun formatMinutes(minuteOfDay: Int): String {
        val h = (minuteOfDay / 60).coerceIn(0, 23)
        val m = (minuteOfDay % 60).coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun parseTimeToMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatArs(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(ARGENTINA_LOCALE).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return "$${nf.format(amount)}"
    }

    fun weekRangeIso(referenceIso: String): Pair<String, String> {
        val cal = parseIsoToCalendar(referenceIso) ?: calendarNow()
        cal.firstDayOfWeek = Calendar.MONDAY
        val dow = dayOfWeekIso(referenceIso)
        cal.add(Calendar.DAY_OF_MONTH, -(dow - 1))
        val start = isoFormat().format(cal.time)
        cal.add(Calendar.DAY_OF_MONTH, 6)
        val end = isoFormat().format(cal.time)
        return start to end
    }

    fun monthRangeIso(referenceIso: String): Pair<String, String> {
        val cal = parseIsoToCalendar(referenceIso) ?: calendarNow()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val start = isoFormat().format(cal.time)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = isoFormat().format(cal.time)
        return start to end
    }

    fun weekDatesIso(referenceIso: String): List<String> {
        val (start, _) = weekRangeIso(referenceIso)
        return (0..6).map { addDaysIso(start, it) }
    }

    fun monthYearTitle(year: Int, monthZeroBased: Int): String {
        val cal = calendarNow().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", ARGENTINA_LOCALE).apply { timeZone = ARGENTINA_TZ }
        return fmt.format(cal.time).replaceFirstChar { it.titlecase(ARGENTINA_LOCALE) }
    }
}
