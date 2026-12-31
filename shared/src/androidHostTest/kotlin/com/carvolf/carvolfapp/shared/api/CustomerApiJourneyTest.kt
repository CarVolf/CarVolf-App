package com.carvolf.carvolfapp.shared.api

import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.format.indiaNow
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.BookingTimes
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.upcoming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import java.net.URI
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * The whole journey against a running customer API, with the app's own client. Skipped unless both are set:
 * `CARVOLF_JOURNEY_API`, a local API such as http://localhost:6003, and `CARVOLF_JOURNEY_HELPER`, a small server that
 * plays the garage: GET /code?email=, /confirm?id=&date=&time= and /cancel?id=. Never point it at a live API.
 */
class CustomerApiJourneyTest {
    private class Tokens(var token: String? = null) : TokenStore {
        override fun read() = token
        override fun save(token: String) { this.token = token }
        override fun clear() { token = null }
    }

    @Test
    fun fromACodeToDeletingTheAccount() {
        val base = System.getenv("CARVOLF_JOURNEY_API")
        val helper = System.getenv("CARVOLF_JOURNEY_HELPER")
        if (base == null || helper == null) return println("Skipped: no local API given.")
        fun garage(request: String) = URI("$helper/$request").toURL().readText()

        runBlocking {
            val tokens = Tokens()
            val scope = CoroutineScope(coroutineContext + kotlinx.coroutines.Job())
            fun app() = ApiBackend(base, "CarVolfApp/journey", tokens, scope, okHttpEngine { System.nanoTime() / 1_000_000 }, { java.util.UUID.randomUUID().toString() })
            val api = app()
            val email = "journey${Random.nextInt(100_000_000, 999_999_999)}@example.com"
            val mobile = "8" + Random.nextInt(100_000_000, 999_999_999)

            var code = ""
            /** A new code replaces the last one, so wait for a different one. */
            suspend fun askCode(app: ApiBackend) {
                val last = code
                app.requestCode(email)
                withTimeout(10.seconds) { do { delay(100); code = garage("code?email=$email") } while (code.isEmpty() || code == last) }
            }
            assertFailsWith<DataException>("Google never made this token") { api.signInWithGoogle("not-a-token") }
            askCode(api)
            assertFailsWith<DataException> { api.verifyCode(email, if (code == "000000") "000001" else "000000") }
            val first = "Journey-${Random.nextInt(100_000, 999_999)}"
            val ticket = api.verifyCode(email, code)
            assertEquals(Session.SignedOut, api.session.value)
            assertFailsWith<DataException>("a common password") { api.setPassword(ticket, "password123") }
            api.setPassword(ticket, first)
            assertFailsWith<DataException>("a ticket works once") { api.setPassword(ticket, first) }
            assertEquals(Session.NeedsDetails(email), api.session.value)
            assertFailsWith<DataException>("nothing works before the details are given") { api.vehicles() }
            assertFailsWith<DataException>("consent is needed") { api.saveDetails("Asha Verma", mobile) }
            api.saveDetails("Asha Verma", mobile, Consent.VERSION)
            assertTrue(assertIs<Session.SignedIn>(api.session.value).isNew)

            val car = api.add(NewVehicle("rj 14 cb 7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol))
            assertFailsWith<DataException> { api.add(NewVehicle("RJ14CB7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol)) }
            val second = api.add(NewVehicle("DL1CAB1234", "Hyundai", "i20 Asta", Fuel.Diesel))
            api.makeCurrent(car.id)
            assertEquals(listOf(car.id, second.id), api.vehicles().map { it.id })

            assertNull(api.yourGarage())
            assertTrue(api.search("Mumbai", null).isEmpty())
            val found = api.search("Jaipur", ServiceCategory.Ac).single()
            val g = api.garage(found.id)
            assertEquals(found, g)
            assertEquals("Plot 14, Calgary Road, Malviya Nagar, Jaipur 302017", g.main.fullAddress)
            assertEquals("Monday to Friday, 9:30 am to 7:30 pm\nSaturday, 9:30 am to 2:00 pm\nSunday, closed", g.main.hours.summary)
            assertEquals(listOf("AC Service" to "From ₹1,899 + GST", "General Service" to null), g.servicesAt(g.main).map { it.name to g.visiblePrice(it) })
            val other = g.branches.first { it.id != g.main.id }
            assertTrue(g.servicesAt(other).isEmpty())
            assertEquals("Jaipur", other.fullAddress)
            assertTrue(g.main.hours.holidays.isNotEmpty())
            api.register(g.id)
            api.register(g.id)

            val days = BookingTimes.days(Clock.System.indiaNow().date).filter(g.main.hours::isOpenOn)
            val booking = BookingRequest(g.id, car.id, listOf(g.servicesAt(g.main).first().id), null, LocalDateTime(days[1], LocalTime(10, 0)), g.main.id)
            val sent = api.request(booking)
            assertEquals(AppointmentStatus.Requested, sent.status)
            assertEquals(car.id, sent.vehicle.id)
            assertFailsWith<DataException>("it has an appointment") { api.remove(car.id) }
            assertFailsWith<DataException>("a holiday") { api.request(booking.copy(preferredTime = LocalDateTime(g.main.hours.holidays.first().date, LocalTime(10, 0)))) }
            val byProblem = booking.copy(serviceIds = emptyList(), branchId = other.id)
            assertFailsWith<DataException>("this branch needs the problem") { api.request(byProblem) }
            val described = api.request(byProblem.copy(problem = "Clutch slips on hills"))
            assertEquals("Clutch slips on hills" to emptyList(), described.problem to described.services)

            garage("confirm?id=${sent.id}&date=${days[1]}&time=12:30")
            val confirmed = api.appointment(sent.id)
            assertEquals(AppointmentStatus.Confirmed, confirmed.status)
            assertEquals(LocalDateTime(days[1], LocalTime(12, 30)), confirmed.time)
            assertTrue(confirmed.timeChanged)
            assertEquals(CancelledBy.Customer to "Change of plans", api.cancel(sent.id, CancelReason.ChangeOfPlans).let { it.cancelledBy to it.cancelReason })
            assertFailsWith<DataException> { api.cancel(sent.id, CancelReason.Other) }
            garage("cancel?id=${described.id}")
            assertEquals(CancelledBy.Garage to null, api.appointment(described.id).let { it.cancelledBy to it.cancelReason })
            assertEquals(2, api.appointments().size)
            assertTrue(api.appointments().upcoming().isEmpty())
            assertEquals(g.id, api.yourGarage()?.id)
            api.remove(car.id)
            assertNull(api.appointment(sent.id).vehicle.id)

            // The same email on another phone: straight in, asked nothing, with everything that was saved.
            val elsewhere = ApiBackend(base, "CarVolfApp/journey", Tokens(), scope, okHttpEngine { System.nanoTime() / 1_000_000 }, { java.util.UUID.randomUUID().toString() })
            assertFailsWith<DataException> { elsewhere.signIn(email, "$first-wrong") }
            elsewhere.signIn(" ${email.uppercase()} ", first)
            assertEquals(Session.SignedIn(Customer(email, mobile, "Asha Verma"), isNew = false), elsewhere.session.value)
            assertEquals(listOf(second.id), elsewhere.vehicles().map { it.id })
            assertEquals(2, elsewhere.appointments().size)
            assertEquals(g.id, elsewhere.yourGarage()?.id)
            elsewhere.saveDetails("Asha Verma", mobile)
            elsewhere.signOut()

            // A forgotten password: the old one and every other sign-in end.
            val renewed = "$first-again"
            askCode(elsewhere)
            elsewhere.setPassword(elsewhere.verifyCode(email, code), renewed)
            assertFailsWith<DataException> { api.vehicles() }
            assertEquals(Session.SignedOut, api.session.value)
            assertFailsWith<DataException> { api.signIn(email, first) }
            api.signIn(email, renewed)

            // The app is closed and opened again: the saved token is enough.
            val reopened = app()
            assertEquals(Session.Checking, reopened.session.value)
            assertEquals("Asha Verma", assertIs<Session.SignedIn>(reopened.session.first { it != Session.Checking }).customer.name)
            val old = tokens.token
            reopened.deleteAccount()
            assertEquals(Session.SignedOut, reopened.session.value)
            tokens.token = old
            assertEquals(Session.SignedOut, app().session.first { it != Session.Checking }, "the token ended with the account")
            assertNull(tokens.token)
            scope.cancel()
        }
    }
}
