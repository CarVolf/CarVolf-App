package com.carvolf.carvolfapp.shared.model

import com.carvolf.carvolfapp.shared.format.formatTime
import com.carvolf.carvolfapp.shared.format.fullName
import com.carvolf.carvolfapp.shared.format.shortName
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** One opening and closing time, the same on every open day; the garage is closed on [closedOn]. */
data class WeeklyHours(val opens: LocalTime, val closes: LocalTime, val closedOn: Set<DayOfWeek> = emptySet()) {
    fun isOpenOn(date: LocalDate): Boolean = date.dayOfWeek !in closedOn

    fun isOpenAt(at: LocalDateTime): Boolean = isOpenOn(at.date) && at.time >= opens && at.time < closes

    /** "Open until 7:30 pm", "Closed, opens 9:30 am" (today or tomorrow) or "Closed, opens Mon 9:30 am". */
    fun statusAt(now: LocalDateTime): String {
        if (isOpenAt(now)) return "Open until ${formatTime(closes)}"
        val laterToday = isOpenOn(now.date) && now.time < opens
        val next = if (laterToday) now.date else (1..7).map { now.date.plus(it, DateTimeUnit.DAY) }.firstOrNull(::isOpenOn) ?: return "Closed"
        val day = if (next <= now.date.plus(1, DateTimeUnit.DAY)) "" else "${next.dayOfWeek.shortName} "
        return "Closed, opens $day${formatTime(opens)}"
    }

    /** "Monday to Saturday, 9:30 am to 7:30 pm". */
    val summary: String
        get() {
            val times = "${formatTime(opens)} to ${formatTime(closes)}"
            val open = DayOfWeek.entries.filter { it !in closedOn }
            val days = when {
                open.size == 7 -> "Every day"
                open.isEmpty() -> return "Closed"
                open.last().ordinal - open.first().ordinal == open.size - 1 && open.size > 1 -> "${open.first().fullName} to ${open.last().fullName}"
                closedOn.size == 1 -> "Every day except ${closedOn.first().fullName}"
                else -> open.joinToString(", ") { it.shortName }
            }
            return "$days, $times"
        }
}

/** Which days and times a customer can ask for. The garage still confirms the time. */
object BookingTimes {
    /** How many days ahead can be picked, starting tomorrow. */
    const val DAYS = 10
    private val choices = listOf(LocalTime(10, 0), LocalTime(12, 0), LocalTime(15, 0))

    fun days(today: LocalDate): List<LocalDate> = (1..DAYS).map { today.plus(it, DateTimeUnit.DAY) }

    /** The preferred times on offer: those at which the garage is open. */
    fun times(hours: WeeklyHours): List<LocalTime> =
        choices.filter { it >= hours.opens && it < hours.closes }.ifEmpty { listOf(hours.opens) }

    fun isBookable(hours: WeeklyHours, at: LocalDateTime, now: LocalDateTime): Boolean = at > now && hours.isOpenAt(at)
}
