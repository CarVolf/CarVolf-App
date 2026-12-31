package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.format.formatDate
import com.carvolf.carvolfapp.shared.format.formatDayTime
import com.carvolf.carvolfapp.shared.format.formatDaysAhead
import com.carvolf.carvolfapp.shared.format.formatDuration
import com.carvolf.carvolfapp.shared.format.formatPrice
import com.carvolf.carvolfapp.shared.format.formatTime
import com.carvolf.carvolfapp.shared.format.formatWeekdayTime
import com.carvolf.carvolfapp.shared.format.initials
import com.carvolf.carvolfapp.shared.model.BookingTimes
import com.carvolf.carvolfapp.shared.model.DayHours
import com.carvolf.carvolfapp.shared.model.Holiday
import com.carvolf.carvolfapp.shared.model.WeeklyHours
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormatAndHoursTest {
    private val hours = WeeklyHours.daily(LocalTime(9, 30), LocalTime(19, 30), setOf(DayOfWeek.SUNDAY))

    @Test
    fun datesTimesAndPrices() {
        val at = LocalDateTime(2027, 1, 2, 10, 0)
        assertEquals("2 Jan 2027", formatDate(at.date))
        assertEquals("2 Jan, 10:00 am", formatDayTime(at))
        assertEquals("Sat 2 Jan, 10:00 am", formatWeekdayTime(at))
        assertEquals("12:05 am", formatTime(LocalTime(0, 5)))
        assertEquals("12:00 pm", formatTime(LocalTime(12, 0)))
        assertEquals("₹3,499", formatPrice(349_900))
        assertEquals("₹1,23,456.50", formatPrice(12_345_650))
        assertEquals("₹0", formatPrice(0))
        assertEquals("About 1 hour", formatDuration(60))
        assertEquals("About 2.5 hours", formatDuration(150))
        assertEquals("About 45 minutes", formatDuration(45))
        assertEquals("SA", initials("Shree Auto Care"))
    }

    @Test
    fun openAndClosed() {
        assertEquals("Open until 7:30 pm", hours.statusAt(LocalDateTime(2027, 1, 2, 12, 0)))
        assertEquals("Closed, opens 9:30 am", hours.statusAt(LocalDateTime(2027, 1, 2, 8, 0)), "before opening")
        assertEquals("Closed, opens Mon 9:30 am", hours.statusAt(LocalDateTime(2027, 1, 2, 19, 30)), "Saturday night, closed Sunday")
        assertEquals("Closed, opens 9:30 am", hours.statusAt(LocalDateTime(2027, 1, 3, 12, 0)), "Sunday, opens tomorrow")
    }

    @Test
    fun eachDayHasItsOwnHoursAndHolidaysAreClosed() {
        val friday = LocalDate(2027, 1, 1)
        val varied = WeeklyHours(
            hours.days + (DayOfWeek.SATURDAY to DayHours(LocalTime(11, 0), LocalTime(14, 0))),
            listOf(Holiday(friday, "New Year")),
        )
        assertEquals("Closed, opens Sat 11:00 am", varied.statusAt(LocalDateTime(2026, 12, 31, 20, 0)), "tomorrow is a holiday")
        assertFalse(varied.isOpenAt(LocalDateTime(2027, 1, 1, 12, 0)))
        assertTrue(BookingTimes.times(varied, friday).isEmpty())
        assertEquals(listOf(LocalTime(12, 0)), BookingTimes.times(varied, LocalDate(2027, 1, 2)))
        assertEquals("Open until 2:00 pm", varied.statusAt(LocalDateTime(2027, 1, 2, 12, 0)))
        assertEquals("Closed", WeeklyHours(emptyMap()).statusAt(LocalDateTime(2027, 1, 2, 12, 0)))
    }

    @Test
    fun hoursAreSummed() {
        val everyDay = WeeklyHours.daily(LocalTime(9, 30), LocalTime(19, 30))
        assertEquals("Monday to Saturday, 9:30 am to 7:30 pm\nSunday, closed", hours.summary)
        assertEquals("Every day, 9:30 am to 7:30 pm", everyDay.summary)
        assertEquals("Every day, closed", WeeklyHours(emptyMap()).summary)
        val shortSaturday = WeeklyHours(hours.days + (DayOfWeek.SATURDAY to DayHours(LocalTime(9, 30), LocalTime(14, 0))))
        assertEquals("Monday to Friday, 9:30 am to 7:30 pm\nSaturday, 9:30 am to 2:00 pm\nSunday, closed", shortSaturday.summary)
    }

    @Test
    fun bookingStartsTomorrowAndKeepsToOpeningHours() {
        val now = LocalDateTime(2026, 12, 31, 18, 0)
        assertEquals(LocalDate(2027, 1, 1), BookingTimes.days(now.date).first())
        assertEquals(BookingTimes.DAYS, BookingTimes.days(now.date).size)
        val saturday = LocalDate(2027, 1, 2)
        assertEquals(3, BookingTimes.times(hours, saturday).size)
        assertEquals(listOf(LocalTime(15, 0)), BookingTimes.times(WeeklyHours.daily(LocalTime(13, 0), LocalTime(19, 30)), saturday))
        assertEquals(listOf(LocalTime(18, 0)), BookingTimes.times(WeeklyHours.daily(LocalTime(18, 0), LocalTime(22, 0)), saturday), "opens after every choice")
        assertTrue(BookingTimes.times(hours, LocalDate(2027, 1, 3)).isEmpty(), "Sunday")
        assertTrue(BookingTimes.isBookable(hours, LocalDateTime(2027, 1, 2, 10, 0), now))
        assertFalse(BookingTimes.isBookable(hours, LocalDateTime(2027, 1, 3, 10, 0), now), "Sunday")
        assertFalse(BookingTimes.isBookable(hours, LocalDateTime(2026, 12, 31, 10, 0), now), "already past")
    }

    @Test
    fun daysAheadAreCountedFromToday() {
        val today = LocalDate(2026, 12, 31)
        assertEquals("Today", formatDaysAhead(today, today))
        assertEquals("Tomorrow", formatDaysAhead(LocalDate(2027, 1, 1), today))
        assertEquals("In 2 Days", formatDaysAhead(LocalDate(2027, 1, 2), today))
        assertEquals(null, formatDaysAhead(LocalDate(2026, 12, 30), today))
    }
}
