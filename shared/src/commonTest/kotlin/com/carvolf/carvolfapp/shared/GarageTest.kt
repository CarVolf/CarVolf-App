package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.model.AppointmentGarage
import com.carvolf.carvolfapp.shared.model.GarageService
import com.carvolf.carvolfapp.shared.sample.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageTest {
    private val shown = SampleData.garages.first { it.showPrices }
    private fun service(paise: Long?, includesTax: Boolean? = false) = GarageService("s", "AC service", 60, paise, includesTax)

    @Test
    fun aPriceSaysWhenGstIsExtra() {
        assertEquals("₹3,499 + GST", shown.visiblePrice(service(349_900)))
        assertEquals("₹3,499", shown.visiblePrice(service(349_900, includesTax = true)))
        assertEquals("₹3,499", shown.visiblePrice(service(349_900, includesTax = null)))
        assertEquals("From ₹3,499 + GST", shown.visiblePrice(service(349_900).copy(priceFrom = true)), "bigger cars cost more")
    }

    @Test
    fun noPriceWhenHiddenMissingOrZero() {
        assertNull(shown.copy(showPrices = false).visiblePrice(service(349_900)))
        assertNull(shown.visiblePrice(service(null).copy(priceFrom = true)))
        assertNull(shown.visiblePrice(service(0)), "never filled in, not free")
    }

    @Test
    fun blankPartsOfAPlaceAreLeftOut() {
        assertEquals("Malviya Nagar, Jaipur", placeLine("Malviya Nagar", "", " Jaipur "))
        assertEquals("", placeLine("", " "))
        val main = shown.main
        assertEquals("Plot 14, Calgary Road, Malviya Nagar, Jaipur 302017", main.fullAddress)
        assertEquals("Jaipur", main.copy(area = "", pincode = "").locality)
        assertEquals("", main.copy(area = "", city = "", pincode = "", address = "").fullAddress)
        assertEquals("Shree Auto Care", AppointmentGarage("1", "Shree Auto Care", "", "", "").place)
    }

    @Test
    fun aBranchOffersItsOwnServices() {
        val garage = SampleData.garages.first { it.hasBranches }
        assertEquals(listOf("periodic", "ac"), garage.servicesAt(garage.main).map { it.id })
        assertEquals(listOf("periodic"), garage.servicesAt(garage.branch("garage-5-ratanada")).map { it.id })
        assertEquals(garage.main, garage.branch("gone"))
        assertTrue(garage.showsAnyPrice(garage.main))
        assertFalse(garage.showsAnyPrice(garage.branch("garage-5-basni")))
    }
}
