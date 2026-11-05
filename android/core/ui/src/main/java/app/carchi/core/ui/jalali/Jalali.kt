package app.carchi.core.ui.jalali

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
val JALALI_MONTHS = arrayOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

fun String.persianDigits(): String = buildString {
    for (ch in this@persianDigits) append(if (ch in '0'..'9') FA_DIGITS[ch - '0'] else ch)
}

fun Int.fa(): String =
    NumberFormat.getIntegerInstance(Locale.US).format(this)
        .replace(",", "٬")
        .persianDigits()

/** برای سال: بدون جداکننده هزارگان */
fun Int.faYear(): String = toString().persianDigits()

fun Long.fa(): String = this.toInt().fa()

/** متن فرم را به عدد تبدیل می‌کند؛ ارقام فارسی و عربی را هم می‌پذیرد. */
fun parseNumber(text: String): Int? {
    val fa = "۰۱۲۳۴۵۶۷۸۹"
    val ar = "٠١٢٣٤٥٦٧٨٩"
    val out = buildString {
        for (ch in text) {
            when {
                ch in '0'..'9' -> append(ch)
                fa.indexOf(ch) >= 0 -> append(fa.indexOf(ch))
                ar.indexOf(ch) >= 0 -> append(ar.indexOf(ch))
            }
        }
    }
    return out.toIntOrNull()
}

data class JalaliDate(val year: Int, val month: Int, val day: Int) {
    fun fa(): String = "${day.fa()} ${JALALI_MONTHS[month - 1]} ${year.faYear()}"
}

fun localDate(ms: Long): LocalDate =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

fun jalali(ms: Long): JalaliDate {
    val d = localDate(ms)
    return gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
}

fun gregorianToJalali(gy0: Int, gm: Int, gd: Int): JalaliDate {
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    var jy = if (gy0 <= 1600) 0 else 979
    val gy = if (gy0 > 1600) gy0 - 1600 else gy0 - 621
    var days = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400 - 80 +
        gd + gDaysInMonth[gm - 1]
    if (gm > 2 && (gy0 % 4 == 0 && gy0 % 100 != 0 || gy0 % 400 == 0)) days++
    jy += 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
    val jd = 1 + if (days < 186) days % 31 else (days - 186) % 30
    return JalaliDate(jy, jm, jd)
}

fun todayJalali(): JalaliDate = jalali(System.currentTimeMillis())

fun jalaliToGregorian(jy0: Int, jm: Int, jd: Int): LocalDate {
    val jy = jy0 + 1595
    var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + jd +
        if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        days--
        gy += 100 * (days / 36524)
        days %= 36524
        if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }
    var gd = days + 1
    val leap = gy % 4 == 0 && gy % 100 != 0 || gy % 400 == 0
    val monthDays = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 1
    while (gm <= 12 && gd > monthDays[gm]) {
        gd -= monthDays[gm]
        gm++
    }
    return LocalDate.of(gy, gm, gd)
}

/** تاریخ شمسی معتبر را به میلی‌ثانیه تبدیل می‌کند؛ روز نامعتبر null می‌شود. */
fun jalaliToMillis(year: Int, month: Int, day: Int): Long? {
    if (month !in 1..12 || day !in 1..31) return null
    val date = jalaliToGregorian(year, month, day)
    val back = gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
    if (back != JalaliDate(year, month, day)) return null
    return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

fun daysInJalaliMonth(year: Int, month: Int): Int = when {
    month in 1..6 -> 31
    month in 7..11 -> 30
    jalaliToMillis(year, 12, 30) != null -> 30
    else -> 29
}
