package com.carvolf.carvolfapp.shared.api

import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.DataException.Kind
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class MemoryTokens(var token: String? = null) : TokenStore {
    override fun read() = token
    override fun save(token: String) { this.token = token }
    override fun clear() { token = null }
}

private const val ME = """{"state":"signed_in","customer":{"email":"asha@example.com","mobile":"9000000001","name":"Asha Verma"}}"""
private const val CAR = """{"id":"car-1","registration":"RJ14CB7781","make":"Maruti Suzuki","model":"Swift VXi","fuel":"Petrol"}"""
private const val WEEK = """{"mon":{"open":true,"from":"09:30","to":"19:30"},"tue":{"open":true,"from":"09:30","to":"19:30"},"wed":{"open":true,"from":"09:30","to":"19:30"},"thu":{"open":true,"from":"09:30","to":"19:30"},"fri":{"open":true,"from":"09:30","to":"19:30"},"sat":{"open":true,"from":"10:00","to":"14:00"},"sun":{"open":false,"from":"09:00","to":"19:00"}}"""
private const val GARAGE = """{"id":"g-1","name":"Shree Auto Care","area":"","city":"Jaipur","pincode":"","address":"","phone":"","hours":$WEEK,
    "holidays":[{"day":"2027-01-26","name":"Republic Day"}],"categories":["AC","Body work","Something New"],"offers":"AC, denting",
    "services":[{"id":"s-1","name":"AC service","minutes":120,"pricePaise":189900,"priceIncludesTax":false,"priceFrom":true},{"id":"s-2","name":"Denting","minutes":60,"pricePaise":0,"priceIncludesTax":false}],
    "showPrices":true,"branchId":"b-1","newField":1,"branches":[
    {"id":"b-1","name":"Main","area":"","city":"Jaipur","pincode":"","address":"","phone":"","hours":$WEEK,"serviceIds":["s-1","s-2"]},
    {"id":"b-2","name":"Tonk Road","area":"Sanganer","city":"Jaipur","pincode":"302029","address":"Plot 4","phone":"+911410000002","hours":$WEEK,"serviceIds":[]}]}"""

private fun appointment(more: String = """"status":"requested","confirmedFor":null,"confirmedAt":null,"closedAt":null,"cancelledBy":null,"cancelReason":null,"declineReason":null""") =
    """{"id":"a-1","garage":{"id":"g-1","name":"Shree Auto Care","area":"","city":"Jaipur","address":"Plot 14","phone":""},"vehicle":{"id":null,"registration":"RJ14CB7781","name":"Maruti Suzuki Swift VXi"},
    "services":["AC service"],"problem":null,"requestedFor":"2027-01-02T10:00","requestedAt":"2026-12-31T19:05",$more}"""

@OptIn(ExperimentalCoroutinesApi::class)
class ApiBackendTest {
    private val tokens = MemoryTokens()
    private val requests = mutableListOf<HttpRequestData>()
    private var answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { data(ME) }
    private var keys = 0

    private fun MockRequestHandleScope.json(status: Int, body: String) =
        respond(body, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
    private fun MockRequestHandleScope.data(body: String, status: Int = 200) = json(status, """{"data":$body}""")
    private fun MockRequestHandleScope.error(status: Int, code: String, message: String) = json(status, """{"error":{"code":"$code","message":"$message"}}""")

    private fun TestScope.backend(token: String? = null): ApiBackend {
        tokens.token = token
        // On the test's own clock, so runCurrent() and the timeouts reach it.
        val engine = MockEngine(MockEngineConfig().apply { dispatcher = StandardTestDispatcher(testScheduler); addHandler { requests += it; answer(it) } })
        return ApiBackend("http://localhost:6003/", "CarVolfApp/test", tokens, backgroundScope, engine, { "key-${++keys}" })
    }

    /** With a saved sign-in, already read. */
    private fun TestScope.signedIn(): ApiBackend {
        answer = { data(ME) }
        return backend("token-1").also { runCurrent(); assertIs<Session.SignedIn>(it.session.value); requests.clear() }
    }

    private val last get() = requests.last()
    private val HttpRequestData.call get() = "${method.value} ${url.encodedPath}"
    private val HttpRequestData.sent get() = (body as? TextContent)?.text
    private val HttpRequestData.bearer get() = headers[HttpHeaders.Authorization]
    private val HttpRequestData.key get() = headers["Idempotency-Key"]

    private val booking = BookingRequest("g-1", "car-1", listOf("s-2", "s-1"), null, LocalDateTime(2027, 1, 2, 10, 0), "b-1")

    // Sign-in

    @Test
    fun aNewCustomerSignsInAndGivesANameWithConsent() = runTest {
        val api = backend()
        assertEquals(Session.SignedOut, api.session.value)
        answer = { data("null") }
        api.requestCode(" Asha@Example.com ")
        assertEquals("POST /api/customer/v1/auth/code", last.call)
        assertEquals("""{"email":"asha@example.com"}""", last.sent)
        assertNull(last.bearer)

        answer = { data("""{"ticket":"t-1","expiresAt":"2026-12-31T14:00:00Z"}""") }
        val ticket = api.verifyCode("asha@example.com", "123456")
        assertEquals("POST /api/customer/v1/auth/password/verify", last.call)
        assertEquals("""{"email":"asha@example.com","code":"123456"}""", last.sent)
        assertEquals(Session.SignedOut, api.session.value)

        answer = { data("""{"token":"token-1","expiresAt":"2027-01-30T00:00:00Z","state":"needs_details","customer":{"email":"asha@example.com","mobile":null,"name":""}}""") }
        api.setPassword(ticket, " Monsoon-42x")
        assertEquals("POST /api/customer/v1/auth/password", last.call)
        assertEquals("""{"ticket":"t-1","password":" Monsoon-42x"}""", last.sent, "a password is sent exactly as typed")
        assertEquals("token-1", tokens.token)
        assertEquals(Session.NeedsDetails("asha@example.com"), api.session.value)

        answer = { data(ME) }
        api.saveDetails(" Asha Verma ", "9000000001", Consent.VERSION)
        assertEquals("PATCH /api/customer/v1/me", last.call)
        assertEquals("""{"name":"Asha Verma","mobile":"9000000001","consentVersion":"${Consent.VERSION}"}""", last.sent)
        assertEquals("Bearer token-1", last.bearer)
        assertEquals(Session.SignedIn(Customer("asha@example.com", "9000000001", "Asha Verma"), isNew = true), api.session.value)

        api.saveDetails("Asha Verma", "9000000001")
        assertEquals("""{"name":"Asha Verma","mobile":"9000000001"}""", last.sent, "a later change needs no consent")
    }

    @Test
    fun aPasswordSignsInAndAWrongOneChangesNothing() = runTest {
        val api = backend()
        answer = { error(422, "invalid_credentials", "That email and password don't match.") }
        assertEquals("That email and password don't match.", assertFailsWith<DataException> { api.signIn("asha@example.com", "wrong") }.message)
        assertEquals(Session.SignedOut, api.session.value)
        answer = { data(ME.dropLast(1) + ""","token":"token-1"}""") }
        api.signIn(" Asha@Example.com ", "Monsoon-42x")
        assertEquals("POST /api/customer/v1/auth/sign-in", last.call)
        assertEquals("""{"email":"asha@example.com","password":"Monsoon-42x"}""", last.sent)
        assertEquals("token-1", tokens.token)
        assertIs<Session.SignedIn>(api.session.value)
    }

    @Test
    fun signingInAgainKeepsTheNewTokenAndEndsTheOldOne() = runTest {
        val api = signedIn()
        answer = { error(422, "invalid_credentials", "No.") }
        assertFailsWith<DataException> { api.signIn("asha@example.com", "wrong") }
        assertIs<Session.SignedIn>(api.session.value)
        answer = { if (it.url.encodedPath.endsWith("sign-out")) data("null") else data(ME.dropLast(1) + ""","token":"token-2"}""") }
        api.signIn("asha@example.com", "Monsoon-42x")
        runCurrent()
        assertEquals("token-2", tokens.token)
        assertEquals("POST /api/customer/v1/auth/sign-out" to "Bearer token-1", last.call to last.bearer)
        assertIs<Session.SignedIn>(api.session.value)
    }

    @Test
    fun theFingerprintKeyIsEnrolledAndSignsIn() = runTest {
        val api = signedIn()
        answer = { data("null") }
        api.enrol("key+/=")
        assertEquals("POST /api/customer/v1/auth/fingerprint", last.call)
        assertEquals("""{"publicKey":"key+/="}""", last.sent)
        assertEquals("Bearer token-1", last.bearer)
        api.signOut()
        runCurrent()

        answer = { data("""{"challenge":"c-1","challengeExpiresAt":"2026-12-31T14:00:00Z"}""") }
        assertEquals("c-1", api.challenge("key"))
        assertNull(last.bearer)
        answer = { data(ME.dropLast(1) + ""","token":"token-2"}""") }
        api.signInWithKey("key", "c-1", "s")
        assertEquals("POST /api/customer/v1/auth/fingerprint/sign-in", last.call)
        assertEquals("""{"publicKey":"key","challenge":"c-1","signature":"s"}""", last.sent)
        assertEquals("token-2", tokens.token)
    }

    @Test
    fun onlyARefusedChallengeMeansTheKeyHasEnded() = runTest {
        val api = backend()
        answer = { error(401, "fingerprint_refused", "Refused.") }
        assertFailsWith<FingerprintEnded> { api.challenge("key") }
        assertFalse(assertFailsWith<DataException> { api.signInWithKey("key", "c", "s") } is FingerprintEnded)
        answer = { error(503, "unavailable", "Later.") }
        assertFalse(assertFailsWith<DataException> { api.challenge("key") } is FingerprintEnded)
    }

    @Test
    fun aCustomerWhoseDetailsAreSavedGoesStraightIn() = runTest {
        val api = backend()
        answer = { data(ME.dropLast(1) + ""","token":"token-1"}""") }
        api.signInWithGoogle("google-token")
        assertEquals("POST /api/customer/v1/auth/google", last.call)
        assertEquals("""{"idToken":"google-token"}""", last.sent)
        assertEquals("token-1", tokens.token)
        assertEquals(Session.SignedIn(Customer("asha@example.com", "9000000001", "Asha Verma"), isNew = false), api.session.value)
    }

    @Test
    fun whatIsAlreadyKnownComesWithTheQuestion() = runTest {
        val api = backend()
        answer = { data("""{"token":"token-1","state":"needs_details","customer":{"email":"asha@example.com","mobile":null,"name":"Asha Verma"}}""") }
        api.signInWithGoogle("google-token")
        assertEquals(Session.NeedsDetails("asha@example.com", "Asha Verma", ""), api.session.value)
    }

    @Test
    fun aWrongCodeIsRefusedInTheApisWords() = runTest {
        val api = backend()
        answer = { error(422, "invalid_code", "That code is not right.") }
        val e = assertFailsWith<DataException> { api.verifyCode("asha@example.com", "000000") }
        assertEquals("That code is not right." to Kind.Rejected, e.message to e.kind)
        assertEquals(Session.SignedOut, api.session.value)
        assertNull(tokens.token)
    }

    @Test
    fun openingWithoutASavedSignInAsksNothing() = runTest {
        val api = backend()
        api.reload()
        runCurrent()
        assertEquals(Session.SignedOut, api.session.value)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun openingReadsWhoIsSignedIn() = runTest {
        val api = backend("token-1")
        assertEquals(Session.Checking, api.session.value)
        runCurrent()
        assertEquals("GET /api/customer/v1/me", last.call)
        assertEquals("Bearer token-1", last.bearer)
        assertEquals(Session.SignedIn(Customer("asha@example.com", "9000000001", "Asha Verma"), isNew = false), api.session.value)
    }

    @Test
    fun openingWithoutAConnectionKeepsTheSignInUntilTryAgain() = runTest {
        answer = { throw IllegalStateException("no route") }
        val api = backend("token-1")
        runCurrent()
        assertEquals(Session.Unavailable("Could not connect. Check your internet and try again."), api.session.value)
        assertEquals("token-1", tokens.token)
        answer = { data(ME) }
        api.reload()
        assertIs<Session.SignedIn>(api.session.value)
    }

    @Test
    fun openingWithAnEndedSignInGoesToSignIn() = runTest {
        answer = { error(401, "unauthenticated", "Sign in again.") }
        val api = backend("token-1")
        runCurrent()
        assertEquals(Session.SignedOut, api.session.value)
        assertNull(tokens.token)
    }

    @Test
    fun a401AnywhereClearsTheSignIn() = runTest {
        val api = signedIn()
        answer = { error(401, "unauthenticated", "Sign in again.") }
        assertEquals("Sign in again.", assertFailsWith<DataException> { api.vehicles() }.message)
        assertEquals(Session.SignedOut, api.session.value)
        assertNull(tokens.token)
    }

    @Test
    fun aLate401DoesNotEndANewerSignIn() = runTest {
        val api = signedIn()
        val release = CompletableDeferred<Unit>()
        answer = { r -> if (r.url.encodedPath.endsWith("/vehicles")) { release.await(); error(401, "unauthenticated", "Sign in again.") } else data(ME.dropLast(1) + ""","token":"token-2"}""") }
        val old = launch { assertFailsWith<DataException> { api.vehicles() } }
        runCurrent()
        api.signOut()
        api.signIn("asha@example.com", "Monsoon-42x")
        release.complete(Unit)
        old.join()
        assertIs<Session.SignedIn>(api.session.value)
        assertEquals("token-2", tokens.token)
    }

    @Test
    fun signOutWorksOfflineAndTellsTheServerWhenItCan() = runTest {
        val api = signedIn()
        answer = { throw IllegalStateException("no route") }
        api.signOut()
        assertEquals(Session.SignedOut, api.session.value)
        assertNull(tokens.token)
        runCurrent()
        assertEquals("POST /api/customer/v1/auth/sign-out", last.call)
        assertEquals("Bearer token-1", last.bearer)
    }

    @Test
    fun deletingTheAccountSignsOutOnlyOnceDone() = runTest {
        val api = signedIn()
        answer = { error(500, "internal", "The server couldn't finish that. Try again.") }
        assertFailsWith<DataException> { api.deleteAccount() }
        assertIs<Session.SignedIn>(api.session.value)
        answer = { data("null") }
        api.deleteAccount()
        assertEquals("DELETE /api/customer/v1/me", last.call)
        assertEquals(Session.SignedOut, api.session.value)
        assertNull(tokens.token)
    }

    // Vehicles

    @Test
    fun vehicles() = runTest {
        val api = signedIn()
        answer = { data("[$CAR,${CAR.replace("\"Petrol\"", "null")}]") }
        val cars = api.vehicles()
        assertEquals("GET /api/customer/v1/vehicles", last.call)
        assertEquals("Maruti Swift VXi" to Fuel.Petrol, cars[0].name to cars[0].fuel)
        assertNull(cars[1].fuel)

        answer = { data(CAR, 201) }
        assertEquals("car-1", api.add(NewVehicle("rj 14 cb 7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol)).id)
        assertEquals("POST /api/customer/v1/vehicles", last.call)
        assertEquals("""{"registration":"RJ14CB7781","make":"Maruti Suzuki","model":"Swift VXi","fuel":"Petrol"}""", last.sent)

        answer = { data("[$CAR]") }
        api.makeCurrent("car-1")
        assertEquals("POST /api/customer/v1/vehicles/car-1/current", last.call)
        answer = { data("null") }
        api.remove("car-1")
        assertEquals("DELETE /api/customer/v1/vehicles/car-1", last.call)
    }

    // Garages

    @Test
    fun aSearchGoesInTheBodyNotTheAddress() = runTest {
        val api = signedIn()
        answer = { data("[$GARAGE]") }
        assertEquals("Shree Auto Care", api.search(" Jaipur ", ServiceCategory.BodyWork).single().name)
        assertEquals("POST /api/customer/v1/garages/search", last.call)
        assertEquals("""{"query":"Jaipur","category":"Body work"}""", last.sent)
        api.search("", null)
        assertEquals("""{"query":""}""", last.sent)
    }

    @Test
    fun aGarageHasBranchesHoursHolidaysAndPrices() = runTest {
        val api = signedIn()
        answer = { data(GARAGE) }
        val g = api.garage("g-1")
        assertEquals("GET /api/customer/v1/garages/g-1", last.call)
        assertEquals(setOf(ServiceCategory.Ac, ServiceCategory.BodyWork), g.categories, "a type of work this app does not know is left out")
        assertEquals(listOf("From ₹1,899 + GST", null), g.services.map(g::visiblePrice))
        assertEquals("Jaipur", g.main.fullAddress)
        assertEquals("Monday to Friday, 9:30 am to 7:30 pm\nSaturday, 10:00 am to 2:00 pm\nSunday, closed", g.main.hours.summary)
        assertFalse(DayOfWeek.SUNDAY in g.main.hours.days)
        val second = g.branch("b-2")
        assertEquals("Plot 4, Sanganer, Jaipur 302029", second.fullAddress)
        assertTrue(g.servicesAt(second).isEmpty())
        assertFalse(second.hours.isOpenOn(LocalDate(2027, 1, 26)), "a holiday closes every branch")
    }

    @Test
    fun yourGarageAndRegistering() = runTest {
        val api = signedIn()
        answer = { data("null") }
        assertNull(api.yourGarage())
        assertEquals("GET /api/customer/v1/garages/recent", last.call)
        answer = { data(GARAGE) }
        assertEquals("g-1", api.yourGarage()?.id)
        answer = { data("""{"garageId":"g-1","status":"requested"}""", 201) }
        api.register("g-1")
        assertEquals("POST /api/customer/v1/garages/g-1/registration" to "{}", last.call to last.sent)
    }

    // Appointments

    @Test
    fun appointments() = runTest {
        val api = signedIn()
        answer = { data("[${appointment()}]") }
        val a = api.appointments().single()
        assertEquals("GET /api/customer/v1/appointments", last.call)
        assertNull(a.vehicle.id)
        assertEquals("Maruti Swift VXi", a.vehicle.name, "the same name as on Home and in Your Vehicles")
        assertEquals("Plot 14, Jaipur" to "Shree Auto Care", a.garage.address to a.garage.place)
        assertEquals(LocalDateTime(2027, 1, 2, 10, 0), a.requestedFor)

        answer = { data(appointment(""""status":"cancelled","closedAt":"2027-01-01T09:00","cancelledBy":"garage"""")) }
        val closed = api.appointment("a-1")
        assertEquals("GET /api/customer/v1/appointments/a-1", last.call)
        assertEquals(AppointmentStatus.Cancelled to CancelledBy.Garage, closed.status to closed.cancelledBy)

        answer = { data(appointment(""""status":"cancelled","cancelledBy":"customer","cancelReason":"Change of plans"""")) }
        assertEquals("Change of plans", api.cancel("a-1", CancelReason.ChangeOfPlans).cancelReason)
        assertEquals("POST /api/customer/v1/appointments/a-1/cancel" to """{"reason":"Change of plans"}""", last.call to last.sent)
    }

    @Test
    fun aBookingNamesItsBranchAndCarriesAKey() = runTest {
        val api = signedIn()
        answer = { data(appointment(), 201) }
        assertEquals(AppointmentStatus.Requested, api.request(booking).status)
        assertEquals("POST /api/customer/v1/appointments", last.call)
        assertEquals("""{"garageId":"g-1","branchId":"b-1","vehicleId":"car-1","serviceIds":["s-1","s-2"],"preferredTime":"2027-01-02T10:00"}""", last.sent)
        assertEquals("key-1", last.key)
        api.request(booking)
        assertEquals("key-2", last.key, "the first was answered, so this is a new booking")
    }

    @Test
    fun theSameBookingKeepsItsKeyUntilItIsAnswered() = runTest {
        val api = signedIn()
        val noAnswers: List<suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData> = listOf(
            { throw IllegalStateException("no route") },
            { error(500, "internal", "The server couldn't finish that. Try again.") },
            { json(502, "<html>Bad gateway</html>") },
            { error(409, "request_in_progress", "This request is still being sent. Wait a moment and try again.") },
            { json(201, "cut off") },
        )
        noAnswers.forEach { answer = it; assertFailsWith<DataException> { api.request(booking) } }
        answer = { data(appointment(), 201) }
        api.request(booking.copy(serviceIds = listOf("s-1", "s-2")))
        assertEquals(setOf("key-1"), requests.map { it.key }.toSet())
    }

    @Test
    fun aBookingGivenUpOnKeepsItsKey() = runTest {
        val api = signedIn()
        answer = { awaitCancellation() }
        val left = launch { api.request(booking) }
        runCurrent()
        left.cancel()
        answer = { data(appointment(), 201) }
        api.request(booking)
        assertEquals(listOf("key-1", "key-1"), requests.map { it.key })
    }

    @Test
    fun aChangedOrRefusedBookingGetsANewKey() = runTest {
        val api = signedIn()
        answer = { error(500, "internal", "Try again.") }
        assertFailsWith<DataException> { api.request(booking) }
        val moved = booking.copy(preferredTime = LocalDateTime(2027, 1, 2, 12, 0))
        answer = { error(409, "rejected", "The garage is closed on Saturday. Choose another time.") }
        assertEquals("The garage is closed on Saturday. Choose another time.", assertFailsWith<DataException> { api.request(moved) }.message)
        answer = { data(appointment(), 201) }
        api.request(moved)
        assertEquals(listOf("key-1", "key-2", "key-3"), requests.map { it.key })
    }

    // Errors

    @Test
    fun errorsKeepTheApisMessage() = runTest {
        val api = signedIn()
        val kinds = mapOf(403 to Kind.Rejected, 404 to Kind.NotFound, 409 to Kind.Rejected, 422 to Kind.Rejected, 429 to Kind.Rejected, 500 to Kind.Unavailable, 503 to Kind.Unavailable)
        kinds.forEach { (status, kind) ->
            answer = { error(status, "code", "Message for $status.") }
            val e = assertFailsWith<DataException> { api.garage("g-1") }
            assertEquals("Message for $status." to kind, e.message to e.kind)
        }
        assertIs<Session.SignedIn>(api.session.value)
    }

    @Test
    fun answersTheAppCannotReadAreFailuresNotCrashes() = runTest {
        val api = signedIn()
        val unreadable = listOf("", "<html>", "[]", """{"data":null}""", """{"data":{"id":"g-1"}}""", """{"data":${GARAGE.replace("\"09:30\"", "\"soon\"")}}""", """{"data":${GARAGE.replaceAfter("\"branches\":", "[]}")}}""")
        unreadable.forEach { body ->
            answer = { json(200, body) }
            assertEquals(Kind.Unavailable, assertFailsWith<DataException>(body) { api.garage("g-1") }.kind)
        }
        answer = { data(appointment(""""status":"lost"""")) }
        assertFailsWith<DataException> { api.appointment("a-1") }
        answer = { json(302, "") }
        assertEquals(Kind.Unavailable, assertFailsWith<DataException> { api.vehicles() }.kind)
    }

    @Test
    fun aSlowAnswerBecomesAFailure() = runTest {
        val api = signedIn()
        answer = { awaitCancellation() }
        val e = assertFailsWith<DataException> { api.vehicles() }
        assertEquals("Could not connect. Check your internet and try again.", e.message)
        assertNotEquals(Session.SignedOut, api.session.value)
    }
}
