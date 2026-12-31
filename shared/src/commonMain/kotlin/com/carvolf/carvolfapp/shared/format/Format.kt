package com.carvolf.carvolfapp.shared.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Every time in the app is India time, whatever the phone is set to. */
val IndiaTime: TimeZone = TimeZone.of("Asia/Kolkata")

fun Clock.indiaNow(): LocalDateTime = now().toLocalDateTime(IndiaTime)

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

val DayOfWeek.fullName: String get() = name.lowercase().replaceFirstChar(Char::uppercase)
val DayOfWeek.shortName: String get() = fullName.take(3)
val LocalDate.shortMonth: String get() = MONTHS[month.ordinal]

/** "2 Jan 2027". */
fun formatDate(date: LocalDate): String = "${date.day} ${date.shortMonth} ${date.year}"

/** "10:00 am". */
fun formatTime(time: LocalTime): String {
    val hour = if (time.hour % 12 == 0) 12 else time.hour % 12
    return "$hour:${time.minute.toString().padStart(2, '0')} ${if (time.hour < 12) "am" else "pm"}"
}

/** "31 Dec, 6:12 pm". */
fun formatDayTime(at: LocalDateTime): String = "${at.date.day} ${at.date.shortMonth}, ${formatTime(at.time)}"

/** "Sat 2 Jan, 10:00 am". */
fun formatWeekdayTime(at: LocalDateTime): String = "${at.date.dayOfWeek.shortName} ${formatDayTime(at)}"

/** "Today", "Tomorrow" or "In 2 Days"; null for a day that has passed. */
fun formatDaysAhead(day: LocalDate, today: LocalDate): String? = when (val days = today.daysUntil(day)) {
    0 -> "Today"
    1 -> "Tomorrow"
    else -> if (days < 0) null else "In $days Days"
}

/** "₹3,499", with Indian grouping; paise only when there are some. */
fun formatPrice(paise: Long): String {
    val digits = (paise / 100).toString()
    val grouped = if (digits.length <= 3) digits else "${digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()},${digits.takeLast(3)}"
    val rest = paise % 100
    return "₹$grouped" + if (rest == 0L) "" else ".${rest.toString().padStart(2, '0')}"
}

/** "About 3 hours", "About 1 hour", "About 45 minutes", "About 1.5 hours". */
fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "About $minutes minutes"
    minutes == 60 -> "About 1 hour"
    minutes % 60 == 0 -> "About ${minutes / 60} hours"
    minutes % 30 == 0 -> "About ${minutes / 60}.5 hours"
    else -> "About ${minutes / 60} hr ${minutes % 60} min"
}

/** "SA" for "Shree Auto Care". */
fun initials(name: String): String = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
