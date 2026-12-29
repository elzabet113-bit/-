package com.example.util

import com.example.data.model.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeFormatters {
    private fun displayLocale(language: AppLanguage): Locale =
        if (language == AppLanguage.ARABIC) Locale.forLanguageTag("ar") else Locale.ENGLISH

    fun formatFullDate(timestamp: Long, language: AppLanguage): String {
        val pattern = if (language == AppLanguage.ARABIC) "EEEE، d MMMM yyyy" else "EEEE, MMM d, yyyy"
        return SimpleDateFormat(pattern, displayLocale(language)).format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long, language: AppLanguage): String {
        val pattern = if (language == AppLanguage.ARABIC) "d MMM yyyy" else "MMM d, yyyy"
        return SimpleDateFormat(pattern, displayLocale(language)).format(Date(timestamp))
    }

    fun formatTime(timestamp: Long, language: AppLanguage): String {
        val pattern = "h:mm a"
        return SimpleDateFormat(pattern, displayLocale(language)).format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long, language: AppLanguage): String {
        return "${formatShortDate(timestamp, language)} • ${formatTime(timestamp, language)}"
    }

    fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun daysAgoStart(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(nowMillis)
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return cal.timeInMillis
    }

    fun mergeDateAndTime(
        existingTimestamp: Long,
        selectedUtcDateMillis: Long,
        hour: Int? = null,
        minute: Int? = null
    ): Long {
        val existingCal = Calendar.getInstance().apply { timeInMillis = existingTimestamp }
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = selectedUtcDateMillis
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, hour ?: existingCal.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, minute ?: existingCal.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun updateTime(existingTimestamp: Long, hourOfDay: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = existingTimestamp
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun toUtcDatePickerMillis(localTimestamp: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localTimestamp }
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, localCal.get(Calendar.YEAR))
            set(Calendar.MONTH, localCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
