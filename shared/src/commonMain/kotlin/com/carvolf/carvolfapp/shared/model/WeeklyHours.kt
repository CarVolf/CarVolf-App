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

data class DayHours(val opens: LocalTime, val closes: LocalTime) {
    operator fun contains(time: LocalTime): Boolean = time >= opens && time < closes
}

data class Holiday(val date: LocalDate, val name: String)

/** When a branch is open: each weekday's own hours, closed on a weekday that has none and on the garage's [holidays]. */
data class WeeklyHours(val days: Map<DayOfWeek, DayHours>, val holidays: List<Holiday> = emptyList()) {
    /** The hours on this date, or null when closed. */
    fun on(date: LocalDate): DayHours? = days[date.dayOfWeek].takeIf { holidays.none { it.date == date } }

    fun isOpenOn(date: LocalDate): Boolean = on(date) != null

    fun isOpenAt(at: LocalDateTime): Boolean = on(at.date)?.contains(at.time) == true

    /** "Open until 7:30 pm", "Closed, opens 9:30 am" (today or tomorrow) or "Closed, opens Mon 9:30 am". */
    fun statusAt(now: LocalDateTime): String {
        val today = on(now.date)
        if (today != null && now.time in today) return "Open until ${formatTime(today.closes)}"
        val first = if (today != null && now.time < today.opens) 0 else 1
        for (ahead in first..7) {
            val date = now.date.plus(ahead, DateTimeUnit.DAY)
            val opens = on(date)?.opens ?: continue
            return "Closed, opens ${if (ahead > 1) "${date.dayOfWeek.shortName} " else ""}${formatTime(opens)}"
        }
        return "Closed"
    }

    /** A line for each run of days with the same hours: "Monday to Saturday, 9:30 am to 7:30 pm", then "Sunday, closed". */
    val summary: String
        get() {
            val runs = mutableListOf<Pair<DayOfWeek, DayOfWeek>>()
            DayOfWeek.entries.forEach { day ->
                val last = runs.lastOrNull()
                if (last != null && days[last.first] == days[day]) runs[runs.lastIndex] = last.first to day else runs += day to day
            }
            return runs.joinToString("\n") { (from, to) ->
                val name = when {
                    runs.size == 1 -> "Every day"
                    from == to -> from.fullName
                    else -> "${from.fullName} to ${to.fullName}"
                }
                "$name, ${days[from]?.let { "${formatTime(it.opens)} to ${formatTime(it.closes)}" } ?: "closed"}"
            }
        }

    companion object {
        /** The same hours every day, except the days it is closed. */
        fun daily(opens: LocalTime, closes: LocalTime, closedOn: Set<DayOfWeek> = emptySet()) =
            WeeklyHours((DayOfWeek.entries - closedOn).associateWith { DayHours(opens, closes) })
    }
}

/** Which days and times a customer can ask for. The garage still confirms the time. */
object BookingTimes {
    /** How many days ahead can be picked, starting tomorrow. */
    const val DAYS = 10
    private val choices = listOf(LocalTime(10, 0), LocalTime(12, 0), LocalTime(15, 0))

    fun days(today: LocalDate): List<LocalDate> = (1..DAYS).map { today.plus(it, DateTimeUnit.DAY) }

    /** The preferred times on offer that day: those at which the garage is open. None when it is closed. */
    fun times(hours: WeeklyHours, day: LocalDate): List<LocalTime> {
        val open = hours.on(day) ?: return emptyList()
        return choices.filter { it in open }.ifEmpty { listOf(open.opens) }
    }

    fun isBookable(hours: WeeklyHours, at: LocalDateTime, now: LocalDateTime): Boolean = at > now && hours.isOpenAt(at)
}
