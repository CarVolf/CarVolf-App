package com.carvolf.carvolfapp.app.booking

import com.carvolf.carvolfapp.shared.sample.SampleData
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BookFormTest {
    private val saturday = LocalDate(2027, 1, 2)
    private val sunday = LocalDate(2027, 1, 3)
    private val data = BookData(SampleData.garages.first { it.hasBranches }, SampleData.vehicles, listOf(saturday, sunday, LocalDate(2027, 1, 4)))
    private val picked = BookForm(serviceIds = setOf("periodic", "ac"), day = saturday, time = LocalTime(15, 0))

    @Test
    fun theMainBranchKeepsEverythingItOffers() = assertEquals(picked, picked.fitTo(data))

    @Test
    fun anotherBranchDropsWhatItDoesNotOffer() {
        val there = picked.copy(branchId = "garage-5-ratanada").fitTo(data)
        assertEquals(setOf("periodic"), there.serviceIds)
        assertEquals(saturday, there.day)
        assertNull(there.time, "it closes at 1 pm on Saturday")
        assertEquals(listOf(LocalTime(10, 0), LocalTime(12, 0)), there.times(data))
    }

    @Test
    fun aClosedOrPastDayIsDropped() {
        assertNull(picked.copy(day = sunday).fitTo(data).day)
        assertNull(picked.copy(day = LocalDate(2027, 1, 1)).fitTo(data).day)
    }

    @Test
    fun aBranchWithoutServicesNeedsTheProblem() {
        val there = picked.copy(branchId = "garage-5-basni").fitTo(data)
        assertNotNull(there.workError(data.garage, ""))
        assertNull(there.workError(data.garage, "Clutch slips on hills"))
        assertNotNull(BookForm().workError(data.garage, "Clutch slips on hills"), "the main branch has a list to choose from")
    }
}
