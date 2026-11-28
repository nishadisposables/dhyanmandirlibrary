package com.dhyanmandir.library.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale

/** Date helpers. Pure-date fields are handled as ISO yyyy-MM-dd strings. */
object DateUtils {

    private val iso: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayIn: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val displayDateTime: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy, hh:mm a", Locale.ENGLISH)

    fun todayIso(): String = LocalDate.now().format(iso)

    fun toIso(year: Int, month: Int, day: Int): String =
        LocalDate.of(year, month, day).format(iso)

    fun parse(isoDate: String): LocalDate? =
        runCatching { LocalDate.parse(isoDate, iso) }.getOrNull()

    /** Human-friendly display for an ISO date (falls back to the raw string). */
    fun display(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "—"
        return parse(isoDate)?.format(displayIn) ?: isoDate
    }

    fun displayTimestamp(millis: Long): String {
        if (millis <= 0) return "—"
        val date = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
        return displayDateTime.format(date)
    }

    /** Whole days from [fromIso] up to today (negative if in the future). */
    fun daysOverdue(fromIso: String?, todayIso: String = todayIso()): Long {
        val from = parse(fromIso ?: return 0) ?: return 0
        val today = parse(todayIso) ?: return 0
        return ChronoUnit.DAYS.between(from, today)
    }

    /** Next month's ISO date at the same day-of-month (used to extend a seat fee period). */
    fun plusOneMonth(isoDate: String): String {
        val d = parse(isoDate) ?: return isoDate
        return d.plusMonths(1).format(iso)
    }

    fun isoToEpochMillis(isoDate: String): Long {
        val d = parse(isoDate) ?: return 0L
        return d.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /**
     * DatePicker (Material3) reports selectedDateMillis as UTC midnight at UTC start of
     * day. Converting with the system zone can shift the day by one, so we pin to UTC.
     */
    fun millisToIso(millis: Long): String =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate().format(iso)

    /** Inverse of [millisToIso]: ISO date -> UTC-midnight millis, for DatePicker seeding. */
    fun isoToPickerMillis(isoDate: String): Long =
        (parse(isoDate) ?: LocalDate.now()).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Human label for a yyyy-MM month key, e.g. "10/2026". */
    fun monthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        return if (parts.size == 2 && parts[1].length == 4) "${parts[0]}/${parts[1]}" else monthKey
    }

    /** Calendar month key (yyyy-MM) for grouping. */
    fun monthKey(isoDate: String): String = isoDate.take(7)

    /** Calendar year key (yyyy) for grouping. */
    fun yearKey(isoDate: String): String = isoDate.take(4)

    fun currentMonthKey(): String = todayIso().take(7)
    fun currentYearKey(): String = todayIso().take(4)

    /** Start/end ISO dates for the current month (for the Dashboard default range). */
    fun currentMonthRange(): Pair<String, String> {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val start = toIso(y, m, 1)
        val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val end = toIso(y, m, lastDay)
        return start to end
    }

    fun nowDisplay(): String =
        displayDateTime.format(java.time.LocalDateTime.now())
}
