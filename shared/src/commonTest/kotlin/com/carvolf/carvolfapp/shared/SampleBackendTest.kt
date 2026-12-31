package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.upcoming
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.sample.SampleData
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** A code, then a first password: how a new customer gets in. */
internal suspend fun SampleBackend.join(email: String, password: String = "Monsoon-42x") = setPassword(verifyCode(email, "123456"), password)

class SampleBackendTest {
    /** Thursday 31 Dec 2026, 7:00 pm in India. */
    private val clock = object : Clock { override fun now() = Instant.parse("2026-12-31T13:30:00Z") }
    private val backend = SampleBackend(clock)
    private val saturday = LocalDateTime(2027, 1, 2, 10, 0)
    private val swift = NewVehicle("rj 14 cb 7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol)

    private suspend fun register(): String {
        backend.join("asha@example.com")
        backend.saveDetails(" Asha Verma ", "9000000001", Consent.VERSION)
        return backend.add(swift).id
    }

    @Test
    fun aNewCustomerGivesANameThenHasNothingYet() = runTest {
        backend.requestCode("asha@example.com")
        backend.join("asha@example.com")
        assertIs<Session.NeedsDetails>(backend.session.value)
        backend.saveDetails(" Asha Verma ", "9000000001", Consent.VERSION)
        val session = assertIs<Session.SignedIn>(backend.session.value)
        assertEquals("Asha Verma", session.customer.name)
        assertTrue(session.isNew)
        assertTrue(backend.vehicles().isEmpty() && backend.appointments().isEmpty())
        assertNull(backend.yourGarage())
    }

    @Test
    fun theReturningCustomerHasACarAGarageAndAnAppointmentAhead() = runTest {
        backend.join(SampleData.RETURNING_EMAIL)
        assertEquals(false, assertIs<Session.SignedIn>(backend.session.value).isNew)
        assertEquals("Maruti Swift VXi", backend.vehicles().single().name)
        assertEquals("Shree Auto Care", backend.yourGarage()?.name)
        assertEquals(saturday, backend.appointments().upcoming().single().time)
    }

    @Test
    fun anIncompleteCodeIsRefused() = runTest {
        assertFailsWith<DataException> { backend.verifyCode("asha@example.com", "12345") }
        assertEquals(Session.SignedOut, backend.session.value)
    }

    @Test
    fun aVehicleIsStoredNormalisedAndOnlyOnce() = runTest {
        register()
        assertEquals("RJ14CB7781", backend.vehicles().single().registration)
        assertFailsWith<DataException> { backend.add(swift.copy(registration = "RJ14CB7781")) }
    }

    @Test
    fun theCurrentVehicleComesFirst() = runTest {
        val first = register()
        backend.add(swift.copy(registration = "DL1CAB1234"))
        backend.makeCurrent(first)
        assertEquals(first, backend.vehicles().first().id)
    }

    @Test
    fun garagesAreFoundByCityPincodeAndService() = runTest {
        assertEquals(4, backend.search(" jaipur ", null).size)
        assertEquals("Shree Auto Care", backend.search("302017", null).single().name)
        assertEquals("Rajasthan Motors", backend.search("Jaipur", ServiceCategory.BodyWork).single().name)
        assertTrue(backend.search("Mumbai", null).isEmpty())
    }

    @Test
    fun aGarageDecidesWhetherPricesShow() = runTest {
        val shown = backend.garage("garage-1")
        val hidden = backend.garage("garage-2")
        assertNotNull(shown.visiblePrice(shown.services.first()))
        assertNotNull(hidden.services.first().pricePaise)
        assertTrue(hidden.services.all { hidden.visiblePrice(it) == null })
    }

    @Test
    fun aBookingIsARequestUntilTheGarageConfirms() = runTest {
        val car = register()
        val sent = backend.request(BookingRequest("garage-1", car, listOf("periodic"), null, saturday))
        assertEquals(AppointmentStatus.Requested, sent.status)
        assertNull(sent.confirmedFor)
        val moved = LocalDateTime(2027, 1, 2, 15, 0)
        val confirmed = backend.garageResponds(sent.id, AppointmentStatus.Confirmed, moved)
        assertEquals(moved, confirmed.time)
        assertEquals(saturday, confirmed.requestedFor)
        assertEquals("Shree Auto Care", backend.yourGarage()?.name)
    }

    @Test
    fun aBookingNeedsAServiceOrAProblemAndAnOpenGarage() = runTest {
        val car = register()
        val booking = BookingRequest("garage-1", car, listOf("periodic"), null, saturday)
        assertFailsWith<DataException> { backend.request(booking.copy(serviceIds = emptyList())) }
        assertFailsWith<DataException> { backend.request(booking.copy(vehicleId = "someone-else")) }
        assertFailsWith<DataException> { backend.request(booking.copy(preferredTime = LocalDateTime(2027, 1, 3, 10, 0))) }
        val noList = booking.copy(garageId = "garage-4", serviceIds = emptyList())
        assertFailsWith<DataException> { backend.request(noList) }
        assertEquals("Clutch slips on hills", backend.request(noList.copy(problem = "Clutch slips on hills ")).problem)
    }

    @Test
    fun registeringNeedsConsentButALaterNameDoesNot() = runTest {
        backend.join("asha@example.com")
        assertFailsWith<DataException> { backend.saveDetails("Asha Verma", "9000000001") }
        assertIs<Session.NeedsDetails>(backend.session.value)
        backend.saveDetails("Asha Verma", "9000000001", Consent.VERSION)
        backend.saveDetails("Asha Sharma", "9000000001")
        assertEquals("Asha Sharma", assertIs<Session.SignedIn>(backend.session.value).customer.name)
    }

    @Test
    fun aBranchHasItsOwnPlaceHoursAndServices() = runTest {
        val car = register()
        assertEquals("Marwar Car Care", backend.search("342011", null).single().name, "found by its second branch")
        val booking = BookingRequest("garage-5", car, listOf("periodic"), null, saturday, "garage-5-ratanada")
        assertEquals("Airport Road, Ratanada, Jodhpur 342011", backend.request(booking).garage.address)
        assertFailsWith<DataException>("AC is only at the main branch") { backend.request(booking.copy(serviceIds = listOf("ac"))) }
        assertFailsWith<DataException>("closes at 1 pm on Saturday") { backend.request(booking.copy(preferredTime = LocalDateTime(2027, 1, 2, 15, 0))) }
        assertFailsWith<DataException> { backend.request(booking.copy(branchId = "gone")) }
        val noServices = booking.copy(serviceIds = emptyList(), branchId = "garage-5-basni")
        assertFailsWith<DataException> { backend.request(noServices) }
        assertEquals("Clutch slips on hills", backend.request(noServices.copy(problem = "Clutch slips on hills")).problem)
    }

    @Test
    fun aCancelledAppointmentStaysCancelled() = runTest {
        val car = register()
        val id = backend.request(BookingRequest("garage-1", car, listOf("ac"), null, saturday)).id
        assertFailsWith<DataException>("its appointment is active") { backend.remove(car) }
        assertEquals(CancelReason.ChangeOfPlans.label, backend.cancel(id, CancelReason.ChangeOfPlans).cancelReason)
        assertFailsWith<DataException> { backend.cancel(id, CancelReason.Other) }
        assertFailsWith<DataException> { backend.garageResponds(id, AppointmentStatus.Confirmed) }
        backend.remove(car)
        assertTrue(backend.vehicles().isEmpty())
    }

    @Test
    fun signingOutAndDeletingLeaveNothingBehind() = runTest {
        backend.join(SampleData.RETURNING_EMAIL)
        backend.deleteAccount()
        assertEquals(Session.SignedOut, backend.session.value)
        assertFailsWith<DataException> { backend.vehicles() }
        register()
        backend.signOut()
        backend.join("imran@example.com")
        backend.saveDetails("Imran Khan", "9000000002", Consent.VERSION)
        assertTrue(backend.vehicles().isEmpty())
    }

    @Test
    fun aKnownEmailGetsItsDetailsCarsAndAppointmentsBackWithoutBeingAsked() = runTest {
        val car = register()
        val sent = backend.request(BookingRequest("garage-1", car, listOf("ac"), null, saturday))
        backend.signOut()
        assertFailsWith<DataException> { backend.vehicles() }

        backend.join(" Asha@Example.com ")
        assertEquals(Session.SignedIn(Customer("asha@example.com", "9000000001", "Asha Verma"), isNew = false), backend.session.value)
        assertEquals(car, backend.vehicles().single().id)
        assertEquals(sent.id, backend.appointments().single().id)

        backend.signOut()
        backend.signInWithGoogle("token")
        assertEquals(car, backend.vehicles().single().id, "Google with the same email is the same customer")
    }

    @Test
    fun aMobileNumberSomeoneElseUsesOpensNothingOfTheirs() = runTest {
        register()
        backend.signOut()
        backend.join("imran@example.com")
        assertEquals(Session.NeedsDetails("imran@example.com"), backend.session.value)
        backend.saveDetails("Imran Khan", "9000000001", Consent.VERSION)
        assertTrue(backend.vehicles().isEmpty())
    }

    @Test
    fun googleGivesANewCustomersNameButNotTheMobileNumber() = runTest {
        backend.signInWithGoogle("token")
        assertEquals(Session.NeedsDetails(SampleData.GOOGLE_EMAIL, "Asha Verma", ""), backend.session.value)
        assertFailsWith<DataException> { backend.saveDetails("Asha Verma", "", Consent.VERSION) }
    }

    @Test
    fun aDeletedAccountIsNotRemembered() = runTest {
        register()
        backend.deleteAccount()
        backend.join("asha@example.com")
        assertIs<Session.NeedsDetails>(backend.session.value)
    }

    @Test
    fun whenLoadingFailsNothingChanges() = runTest {
        val car = register()
        backend.failing.value = true
        assertFailsWith<DataException> { backend.request(BookingRequest("garage-1", car, listOf("ac"), null, saturday)) }
        backend.failing.value = false
        assertTrue(backend.appointments().isEmpty())
    }
}
