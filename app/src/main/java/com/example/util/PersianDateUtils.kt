package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class JalaliDate(val year: Int, val month: Int, val day: Int) {
    fun formatNumeric(): String =
        "${year}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"

    fun formatLong(): String {
        val monthName = PersianDateUtils.jalaliMonthName(month)
        return "$day $monthName $year"
    }
}

data class WeekDayInfo(
    val isoKey: String,
    val shortPersianName: String,
    val fullPersianName: String,
    val jalaliShort: String
)

data class WeekRange(
    val startIso: String,
    val endIso: String,
    val days: List<WeekDayInfo>,
    val displayTitle: String,
    val fileSlug: String
)

object PersianDateUtils {

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val shortTimeFormat = SimpleDateFormat("HH:mm", Locale.US)

    private val jalaliMonths = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    fun jalaliMonthName(month: Int): String =
        jalaliMonths.getOrElse((month - 1).coerceIn(0, 11)) { "" }

    fun todayIsoKey(): String = synchronized(isoFormat) {
        isoFormat.format(Date())
    }

    fun formatTime(millis: Long): String = synchronized(timeFormat) {
        toPersianDigits(timeFormat.format(Date(millis)))
    }

    fun formatShortTime(millis: Long): String = synchronized(shortTimeFormat) {
        toPersianDigits(shortTimeFormat.format(Date(millis)))
    }

    fun formatAsciiTime(millis: Long): String = synchronized(timeFormat) {
        timeFormat.format(Date(millis))
    }

    fun isoKeyToJalali(isoKey: String): JalaliDate {
        val parts = isoKey.split("-")
        if (parts.size != 3) {
            val cal = Calendar.getInstance()
            return gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
        val gy = parts[0].toIntOrNull() ?: 2026
        val gm = parts[1].toIntOrNull() ?: 1
        val gd = parts[2].toIntOrNull() ?: 1
        return gregorianToJalali(gy, gm, gd)
    }

    fun todayJalaliDisplay(): String = toPersianDigits(isoKeyToJalali(todayIsoKey()).formatLong())

    /**
     * Computes Saturday-to-Friday Persian week range.
     * weekOffset = 0 is the current week, -1 is last week, etc.
     */
    fun getPersianWeekRange(weekOffset: Int): WeekRange {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // Offset to Saturday of current week
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysSinceSaturday = when (dow) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_MONTH, -daysSinceSaturday + (weekOffset * 7))

        val dayNames = listOf(
            "ش" to "شنبه",
            "ی" to "یکشنبه",
            "د" to "دوشنبه",
            "س" to "سه‌شنبه",
            "چ" to "چهارشنبه",
            "پ" to "پنج‌شنبه",
            "ج" to "جمعه"
        )

        val days = mutableListOf<WeekDayInfo>()
        for (i in 0 until 7) {
            val iso = synchronized(isoFormat) { isoFormat.format(cal.time) }
            val jalali = gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            days.add(
                WeekDayInfo(
                    isoKey = iso,
                    shortPersianName = dayNames[i].first,
                    fullPersianName = dayNames[i].second,
                    jalaliShort = toPersianDigits("${jalali.day} ${jalaliMonthName(jalali.month)}")
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val startIso = days.first().isoKey
        val endIso = days.last().isoKey
        val startJalali = isoKeyToJalali(startIso)
        val endJalali = isoKeyToJalali(endIso)
        val displayTitle = toPersianDigits("${startJalali.formatLong()} تا ${endJalali.formatLong()}")
        val fileSlug = "${startJalali.year}_${startJalali.month.toString().padStart(2, '0')}_${startJalali.day.toString().padStart(2, '0')}"

        return WeekRange(
            startIso = startIso,
            endIso = endIso,
            days = days,
            displayTitle = displayTitle,
            fileSlug = fileSlug
        )
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> ('۰'.code + (ch.code - '0'.code)).toChar()
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    /**
     * Standard Kazemi / Borkowski Gregorian to Jalali conversion algorithm.
     */
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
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
}
