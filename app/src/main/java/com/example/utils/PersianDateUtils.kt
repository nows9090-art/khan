package com.example.utils

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    val monthName: String
        get() = PersianDateUtils.jalaliMonthName(month)

    fun formatFull(dayOfWeek: DayOfWeek? = null): String {
        val base = "${PersianNumberUtils.formatInt(day)} $monthName ${PersianNumberUtils.formatInt(year)}"
        return if (dayOfWeek != null) {
            "${PersianDateUtils.persianDayOfWeekName(dayOfWeek)}، $base"
        } else {
            base
        }
    }

    fun formatShort(): String =
        "${PersianNumberUtils.formatInt(day)} $monthName"
}

object PersianDateUtils {
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند",
    )

    fun jalaliMonthName(month: Int): String =
        jalaliMonths.getOrElse(month - 1) { "" }

    fun persianDayOfWeekName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یکشنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    fun persianDayShortName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "ش"
        DayOfWeek.SUNDAY -> "ی"
        DayOfWeek.MONDAY -> "د"
        DayOfWeek.TUESDAY -> "س"
        DayOfWeek.WEDNESDAY -> "چ"
        DayOfWeek.THURSDAY -> "پ"
        DayOfWeek.FRIDAY -> "ج"
    }

    fun todayDateKey(zoneId: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zoneId).format(isoDateFormatter)

    fun dateKeyFor(daysAgo: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zoneId).minusDays(daysAgo).format(isoDateFormatter)

    fun dateKeyFromEpochMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate().format(isoDateFormatter)

    fun startOfDayMillis(date: LocalDate = LocalDate.now(), zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endOfDayMillis(date: LocalDate = LocalDate.now(), zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

    fun gregorianToJalali(date: LocalDate): JalaliDate {
        var gy = date.year
        val gm = date.monthValue
        val gd = date.dayOfMonth
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var jy: Int
        if (gy > 1600) {
            jy = 979
            gy -= 1600
        } else {
            jy = 0
            gy -= 621
        }
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) - 80 + gd + gdm[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun formatJalaliToday(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val now = LocalDate.now(zoneId)
        return gregorianToJalali(now).formatFull(now.dayOfWeek)
    }

    fun formatJalaliFromKey(dateKey: String): String {
        return runCatching {
            val date = LocalDate.parse(dateKey, isoDateFormatter)
            gregorianToJalali(date).formatShort()
        }.getOrDefault(dateKey)
    }

    fun formatDayOfWeekShortFromKey(dateKey: String): String {
        return runCatching {
            val date = LocalDate.parse(dateKey, isoDateFormatter)
            persianDayShortName(date.dayOfWeek)
        }.getOrDefault("")
    }

    fun formatHourMinute(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)
        return PersianNumberUtils.formatTimeOfDay(zdt.hour, zdt.minute)
    }

    fun formatTimeRemaining(millisRemaining: Long): String {
        val totalSeconds = (millisRemaining / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0 -> "${PersianNumberUtils.formatLong(days)} روز و ${PersianNumberUtils.formatLong(hours)} ساعت"
            hours > 0 -> "${PersianNumberUtils.formatLong(hours)} ساعت و ${PersianNumberUtils.formatLong(minutes)} دقیقه"
            else -> PersianNumberUtils.formatCountdownTimer(totalSeconds.toInt())
        }
    }
}
