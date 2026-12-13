package android.text.format

import android.content.Context
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

/** Windows-версия android.text.format.DateUtils (то, что использует приложение). */
object DateUtils {
    const val SECOND_IN_MILLIS = 1000L
    const val MINUTE_IN_MILLIS = 60_000L
    const val HOUR_IN_MILLIS = 3_600_000L
    const val DAY_IN_MILLIS = 86_400_000L
    const val WEEK_IN_MILLIS = 604_800_000L

    const val FORMAT_SHOW_TIME = 0x00001
    const val FORMAT_SHOW_WEEKDAY = 0x00002
    const val FORMAT_SHOW_YEAR = 0x00004
    const val FORMAT_NO_YEAR = 0x00008
    const val FORMAT_SHOW_DATE = 0x00010
    const val FORMAT_NO_MONTH_DAY = 0x00020
    const val FORMAT_ABBREV_TIME = 0x04000
    const val FORMAT_ABBREV_WEEKDAY = 0x08000
    const val FORMAT_ABBREV_MONTH = 0x10000
    const val FORMAT_NUMERIC_DATE = 0x20000
    const val FORMAT_ABBREV_RELATIVE = 0x40000
    const val FORMAT_ABBREV_ALL = 0x80000

    @JvmStatic
    fun isToday(millis: Long): Boolean =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()

    @JvmStatic
    fun formatDateTime(context: Context?, millis: Long, flags: Int): String {
        val locale = Locale.getDefault()
        val parts = mutableListOf<String>()
        val abbrev = flags and FORMAT_ABBREV_ALL != 0 || flags and FORMAT_ABBREV_MONTH != 0
        if (flags and FORMAT_SHOW_WEEKDAY != 0) parts += if (abbrev || flags and FORMAT_ABBREV_WEEKDAY != 0) "EEE" else "EEEE"
        if (flags and FORMAT_SHOW_DATE != 0 || flags and (FORMAT_SHOW_TIME or FORMAT_SHOW_WEEKDAY) == 0) {
            val showYear = flags and FORMAT_NO_YEAR == 0 &&
                (flags and FORMAT_SHOW_YEAR != 0 || !sameYear(millis))
            parts += when {
                flags and FORMAT_NUMERIC_DATE != 0 -> if (showYear) "dd.MM.yyyy" else "dd.MM"
                abbrev -> if (showYear) "d MMM yyyy" else "d MMM"
                else -> if (showYear) "d MMMM yyyy" else "d MMMM"
            }
        }
        if (flags and FORMAT_SHOW_TIME != 0) parts += "HH:mm"
        return SimpleDateFormat(parts.joinToString(", "), locale).format(java.util.Date(millis))
    }

    @JvmStatic
    fun getRelativeTimeSpanString(time: Long, now: Long, minResolution: Long): CharSequence =
        getRelativeTimeSpanString(time, now, minResolution, 0)

    @JvmStatic
    fun getRelativeTimeSpanString(time: Long, now: Long, minResolution: Long, flags: Int): CharSequence {
        val diff = now - time
        val past = diff >= 0
        val d = abs(diff)
        if (d < MINUTE_IN_MILLIS && minResolution <= SECOND_IN_MILLIS || d < MINUTE_IN_MILLIS) {
            return RelativeWords.justNow()
        }
        val (count, unit) = when {
            d < HOUR_IN_MILLIS -> d / MINUTE_IN_MILLIS to RelativeWords.Unit.MINUTE
            d < DAY_IN_MILLIS -> d / HOUR_IN_MILLIS to RelativeWords.Unit.HOUR
            d < WEEK_IN_MILLIS -> d / DAY_IN_MILLIS to RelativeWords.Unit.DAY
            else -> return formatDateTime(null, time, FORMAT_SHOW_DATE or FORMAT_ABBREV_MONTH)
        }
        return RelativeWords.format(count, unit, past)
    }

    private fun sameYear(millis: Long): Boolean =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).year == LocalDate.now().year
}

/** Относительное время («5 минут назад») на ru/uk/en. */
private object RelativeWords {
    enum class Unit { MINUTE, HOUR, DAY }

    private val lang get() = Locale.getDefault().language

    fun justNow(): String = when (lang) {
        "ru" -> "только что"
        "uk" -> "щойно"
        else -> "just now"
    }

    fun format(count: Long, unit: Unit, past: Boolean): String {
        val n = count.toInt()
        val word = when (lang) {
            "ru" -> slavic(n, when (unit) {
                Unit.MINUTE -> listOf("минуту", "минуты", "минут")
                Unit.HOUR -> listOf("час", "часа", "часов")
                Unit.DAY -> listOf("день", "дня", "дней")
            })
            "uk" -> slavic(n, when (unit) {
                Unit.MINUTE -> listOf("хвилину", "хвилини", "хвилин")
                Unit.HOUR -> listOf("годину", "години", "годин")
                Unit.DAY -> listOf("день", "дні", "днів")
            })
            else -> when (unit) {
                Unit.MINUTE -> if (n == 1) "minute" else "minutes"
                Unit.HOUR -> if (n == 1) "hour" else "hours"
                Unit.DAY -> if (n == 1) "day" else "days"
            }
        }
        return when (lang) {
            "ru" -> if (past) "$n $word назад" else "через $n $word"
            "uk" -> if (past) "$n $word тому" else "через $n $word"
            else -> if (past) "$n $word ago" else "in $n $word"
        }
    }

    private fun slavic(n: Int, forms: List<String>): String {
        val m10 = n % 10
        val m100 = n % 100
        return when {
            m10 == 1 && m100 != 11 -> forms[0]
            m10 in 2..4 && m100 !in 12..14 -> forms[1]
            else -> forms[2]
        }
    }
}

/** Windows-версия android.text.format.DateFormat. */
object DateFormat {
    @JvmStatic
    fun is24HourFormat(context: Context?): Boolean = true

    @JvmStatic
    fun getTimeFormat(context: Context?): java.text.DateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    @JvmStatic
    fun getDateFormat(context: Context?): java.text.DateFormat =
        java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, Locale.getDefault())

    /**
     * Упрощённый подбор шаблона по «скелету» (как ICU DateTimePatternGenerator): порядок полей —
     * день, месяц, год; день недели в начале; время в конце.
     */
    @JvmStatic
    fun getBestDateTimePattern(locale: Locale, skeleton: String): String {
        fun count(c: Char) = skeleton.count { it == c }
        val parts = mutableListOf<String>()
        val weekday = count('E')
        val day = count('d')
        val month = count('M') + count('L')
        val year = count('y')
        val hour = count('H') + count('h') + count('j')
        val minute = count('m')
        val second = count('s')
        val numericMonth = month in 1..2
        val datePart = buildString {
            if (day > 0) append(if (day >= 2) "dd" else "d")
            if (month > 0) {
                if (isNotEmpty()) append(if (numericMonth) "." else " ")
                append(
                    when {
                        numericMonth -> "MM"
                        month == 3 -> "MMM"
                        else -> if (day > 0) "MMMM" else "LLLL"
                    },
                )
            }
            if (year > 0) {
                if (isNotEmpty()) append(if (numericMonth) "." else " ")
                append(if (year == 2) "yy" else "yyyy")
            }
        }
        if (weekday > 0) parts += if (weekday >= 4) "EEEE" else "EEE"
        if (datePart.isNotEmpty()) parts += datePart
        if (hour > 0 || minute > 0) {
            parts += buildString {
                append("HH:mm")
                if (second > 0) append(":ss")
            }
        }
        return parts.joinToString(", ")
    }
}

/** Windows-версия android.text.format.Formatter. */
object Formatter {
    @JvmStatic
    fun formatShortFileSize(context: Context?, sizeBytes: Long): String = format(sizeBytes, 1)

    @JvmStatic
    fun formatFileSize(context: Context?, sizeBytes: Long): String = format(sizeBytes, 2)

    private fun format(bytes: Long, decimals: Int): String {
        val lang = Locale.getDefault().language
        val units = if (lang == "ru" || lang == "uk") {
            listOf("Б", "КБ", "МБ", "ГБ", "ТБ")
        } else {
            listOf("B", "kB", "MB", "GB", "TB")
        }
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1000 && unit < units.lastIndex) {
            value /= 1000
            unit++
        }
        val text = if (unit == 0) value.toLong().toString() else "%.${decimals}f".format(value).trimEnd('0').trimEnd(',', '.')
        return "$text ${units[unit]}"
    }
}
