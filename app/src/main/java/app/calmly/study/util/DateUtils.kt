package app.calmly.study.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateUtils {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun startOfTodayMillis(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun daysUntil(examDateEpochDay: Long, fromDay: Long = todayEpochDay()): Long =
        ChronoUnit.DAYS.between(LocalDate.ofEpochDay(fromDay), LocalDate.ofEpochDay(examDateEpochDay))

    fun formatShortDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)

    fun formatCountdownLabel(daysLeft: Long): String = when {
        daysLeft < 0L -> "${-daysLeft}d ago"
        daysLeft == 0L -> "Today"
        daysLeft == 1L -> "Tomorrow"
        else -> "in ${daysLeft}d"
    }

    fun formatCountdownPill(daysLeft: Long): String = when {
        daysLeft < 0L -> "Done"
        daysLeft == 0L -> "Today"
        daysLeft == 1L -> "1d left"
        else -> "${daysLeft}d left"
    }

    fun formatMillisShort(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "%02d:%02d".format(mins, secs)
    }

    fun greetingForNow(): String {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late-night calm"
        }
    }

    fun isSameLocalDay(timestampMillis: Long, targetEpochDay: Long = todayEpochDay()): Boolean {
        val date = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        return date.toEpochDay() == targetEpochDay
    }
}
