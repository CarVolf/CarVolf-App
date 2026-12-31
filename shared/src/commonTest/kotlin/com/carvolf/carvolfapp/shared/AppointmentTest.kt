package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.Cancelled
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.CheckedIn
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.Confirmed
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.Declined
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.NoShow
import com.carvolf.carvolfapp.shared.model.AppointmentStatus.Requested
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.StepState
import com.carvolf.carvolfapp.shared.model.garageUpdates
import com.carvolf.carvolfapp.shared.model.lastVisit
import com.carvolf.carvolfapp.shared.model.past
import com.carvolf.carvolfapp.shared.model.timeline
import com.carvolf.carvolfapp.shared.model.upcoming
import com.carvolf.carvolfapp.shared.sample.SampleData
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppointmentTest {
    private val now = LocalDateTime(2026, 12, 31, 19, 0)
    private val confirmed: Appointment = SampleData.appointments(now).first()

    @Test
    fun onlyTheAllowedStatusChangesArePossible() {
        val allowed = mapOf(Requested to setOf(Confirmed, Declined, Cancelled), Confirmed to setOf(CheckedIn, Cancelled, NoShow))
        AppointmentStatus.entries.forEach { from ->
            AppointmentStatus.entries.forEach { to -> assertEquals(to in allowed[from].orEmpty(), from.canBecome(to), "$from to $to") }
        }
        assertEquals(setOf(Requested, Confirmed), AppointmentStatus.entries.filter { it.canCancel }.toSet())
    }

    @Test
    fun theConfirmedTimeReplacesTheRequestedOne() {
        val later = LocalDateTime(2027, 1, 2, 15, 0)
        val moved = confirmed.copy(confirmedFor = later)
        assertEquals(later, moved.time)
        assertTrue(moved.timeChanged)
        assertFalse(confirmed.timeChanged)
    }

    @Test
    fun aConfirmedTimelineReadsAsInTheDesign() {
        assertEquals(listOf("Request sent", "Garage confirmed", "Bring your car in", "Checked in at the garage"), confirmed.timeline().map { it.title })
        assertEquals(listOf(StepState.Done, StepState.Done, StepState.Current, StepState.Next), confirmed.timeline().map { it.state })
        assertEquals("2 Jan, 10:00 am", confirmed.timeline()[2].detail)
    }

    @Test
    fun aStoppedTimelineEndsWithWhatHappened() {
        val cancelledBefore = confirmed.copy(status = Cancelled, confirmedAt = null, confirmedFor = null, closedAt = now, cancelledBy = CancelledBy.Customer, cancelReason = CancelReason.Other.label)
        assertEquals(listOf("Request sent", "You cancelled"), cancelledBefore.timeline().map { it.title })
        assertEquals("31 Dec, 7:00 pm. Other", cancelledBefore.timeline().last().detail)
        val byGarage = confirmed.copy(status = Cancelled, closedAt = now, cancelledBy = CancelledBy.Garage)
        assertEquals("The garage cancelled", byGarage.timeline().last().title)
        assertEquals("Shree Auto Care cancelled 2 Jan, 10:00 am.", listOf(byGarage).garageUpdates().first { it.title == "Appointment cancelled" }.detail)
        listOf(Declined, Cancelled, NoShow).forEach { assertEquals(StepState.Stopped, confirmed.copy(status = it).timeline().last().state) }
        assertTrue(confirmed.copy(status = CheckedIn).timeline().all { it.state == StepState.Done })
    }

    @Test
    fun upcomingIsSoonestFirstAndPastIsLatestFirst() {
        val all = SampleData.appointments(now)
        assertEquals(listOf("appointment-1"), all.upcoming().map { it.id })
        assertEquals(listOf("appointment-2", "appointment-3", "appointment-4"), all.past().map { it.id })
    }

    @Test
    fun theLastVisitIsTheLatestDayACarWasCheckedIn() {
        val visit = confirmed.copy(status = CheckedIn, closedAt = LocalDateTime(2026, 7, 15, 10, 8))
        val older = visit.copy(closedAt = LocalDateTime(2026, 3, 2, 9, 40))
        assertEquals(LocalDate(2026, 7, 15), listOf(older, visit, older).lastVisit())
        assertEquals(LocalDate(2027, 1, 2), listOf(visit.copy(closedAt = null)).lastVisit(), "without a check-in time, the day it was booked for")
        assertEquals(null, listOf(Requested, Confirmed, Declined, Cancelled, NoShow).map { confirmed.copy(status = it, closedAt = now) }.lastVisit())
    }

    @Test
    fun updatesAreWhatTheGarageDidLatestFirst() {
        val updates = SampleData.appointments(now).garageUpdates()
        assertEquals("Shree Auto Care confirmed 2 Jan, 10:00 am.", updates.first().detail)
        assertEquals(updates.sortedByDescending { it.at }, updates)
        assertTrue(updates.none { it.appointmentId == "appointment-3" }, "the customer cancelled that one before the garage answered")
    }
}
