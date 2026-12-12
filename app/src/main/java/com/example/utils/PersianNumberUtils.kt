package com.example.utils

object PersianNumberUtils {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Int): String = toPersianDigits(value.toString())

    fun formatLong(value: Long): String = toPersianDigits(value.toString())

    fun formatPercent(value: Int): String = "${toPersianDigits(value.toString())}٪"

    fun formatDurationMinutes(totalMinutes: Long): String {
        if (totalMinutes <= 0L) return "۰ دقیقه"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 ->
                "${formatLong(hours)} ساعت و ${formatLong(minutes)} دقیقه"
            hours > 0 -> "${formatLong(hours)} ساعت"
            else -> "${formatLong(minutes)} دقیقه"
        }
    }

    fun formatDurationShort(totalMinutes: Long): String {
        if (totalMinutes <= 0L) return "۰ د"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${formatLong(hours)}س ${formatLong(minutes)}د"
            hours > 0 -> "${formatLong(hours)} ساعت"
            else -> "${formatLong(minutes)} دقیقه"
        }
    }

    fun formatMillisAsDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        if (totalSeconds < 60L) {
            return "${formatLong(totalSeconds)} ثانیه"
        }
        return formatDurationMinutes(totalSeconds / 60L)
    }

    fun formatCountdownTimer(secondsRemaining: Int): String {
        val clamped = secondsRemaining.coerceAtLeast(0)
        val hours = clamped / 3600
        val mins = (clamped % 3600) / 60
        val secs = clamped % 60
        val formatted = if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
        return toPersianDigits(formatted)
    }

    fun formatTimeOfDay(hour: Int, minute: Int): String {
        val formatted = String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return toPersianDigits(formatted)
    }
}
