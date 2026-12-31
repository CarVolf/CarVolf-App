package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.sample.SampleData
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SamplePasswordTest {
    private var time = Instant.parse("2026-12-31T13:30:00Z")
    private val backend = SampleBackend(object : Clock { override fun now() = time })
    private val ramesh = SampleData.RETURNING_EMAIL

    @Test
    fun theSamplePasswordOpensTheSampleCustomer() = runTest {
        backend.signIn(" Ramesh@Example.com ", SampleData.RETURNING_PASSWORD)
        assertEquals(ramesh, assertIs<Session.SignedIn>(backend.session.value).customer.email)
    }

    @Test
    fun aWrongPasswordAndAnUnknownEmailGetTheSameAnswer() = runTest {
        val wrong = assertFailsWith<DataException> { backend.signIn(ramesh, "sample-2026") }
        val unknown = assertFailsWith<DataException> { backend.signIn("nobody@example.com", "sample-2026") }
        assertEquals(wrong.message, unknown.message)
        assertEquals(Session.SignedOut, backend.session.value)
    }

    @Test
    fun tenWrongTriesStopTheRightPasswordForAWhile() = runTest {
        repeat(10) { assertFailsWith<DataException> { backend.signIn(ramesh, "wrong-one") } }
        assertFailsWith<DataException> { backend.signIn(ramesh, SampleData.RETURNING_PASSWORD) }
        time += 15.minutes
        backend.signIn(ramesh, SampleData.RETURNING_PASSWORD)
    }

    @Test
    fun aForgottenPasswordIsReplacedAndEverythingIsStillThere() = runTest {
        repeat(10) { assertFailsWith<DataException> { backend.signIn(ramesh, "wrong-one") } }
        val ticket = backend.verifyCode(ramesh, "123456")
        assertEquals(Session.SignedOut, backend.session.value, "a code alone signs nobody in")
        backend.setPassword(ticket, "Monsoon-42x")
        assertEquals(1, backend.vehicles().size)
        backend.signOut()
        assertFailsWith<DataException> { backend.signIn(ramesh, SampleData.RETURNING_PASSWORD) }
        backend.signIn(ramesh, "Monsoon-42x")
    }

    @Test
    fun aTicketSurvivesAWeakPasswordThenWorksOnceAndNotForLong() = runTest {
        assertFailsWith<DataException> { backend.verifyCode(ramesh, SampleData.WRONG_CODE) }
        val ticket = backend.verifyCode(ramesh, "123456")
        assertFailsWith<DataException> { backend.setPassword(ticket, "12345678") }
        backend.setPassword(ticket, "Monsoon-42x")
        backend.signOut()
        assertFailsWith<DataException> { backend.setPassword(ticket, "Another-42x") }
        val late = backend.verifyCode(ramesh, "123456")
        time += 10.minutes
        assertFailsWith<DataException> { backend.setPassword(late, "Another-42x") }
        assertEquals("PasswordTicket", late.toString())
    }

    @Test
    fun aKeySignsInUntilThePasswordIsSetAgain() = runTest {
        backend.join("asha@example.com")
        backend.enrol("key")
        backend.signOut()
        val challenge = backend.challenge("key")
        backend.signInWithKey("key", challenge, "signature")
        assertEquals("asha@example.com", assertIs<Session.NeedsDetails>(backend.session.value).email)
        backend.signOut()
        assertFailsWith<DataException>("a challenge works once") { backend.signInWithKey("key", challenge, "signature") }
        backend.join("asha@example.com", "Another-42x")
        backend.signOut()
        assertFailsWith<FingerprintEnded> { backend.challenge("key") }
    }

    @Test
    fun aKeyIsOnlyTakenSoonAfterSigningIn() = runTest {
        assertFailsWith<DataException> { backend.enrol("key") }
        backend.join("asha@example.com")
        time += 16.minutes
        assertFailsWith<DataException> { backend.enrol("key") }
        assertFailsWith<FingerprintEnded> { backend.challenge("key") }
    }

    @Test
    fun aPasswordGivenWhileSignedInMakesTheSignInFreshAndLosesNothing() = runTest {
        backend.join("asha@example.com")
        backend.saveDetails("Asha Verma", "9000000001", Consent.VERSION)
        backend.add(NewVehicle("RJ14CB7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol))
        time += 24.hours
        assertFailsWith<DataException> { backend.enrol("key") }
        backend.signIn("asha@example.com", "Monsoon-42x")
        backend.enrol("key")
        assertIs<Session.SignedIn>(backend.session.value)
        assertEquals(1, backend.vehicles().size)
    }

    @Test
    fun deletingTheAccountEndsItsPasswordAndKeys() = runTest {
        backend.signIn(ramesh, SampleData.RETURNING_PASSWORD)
        backend.enrol("key")
        backend.deleteAccount()
        assertFailsWith<DataException> { backend.signIn(ramesh, SampleData.RETURNING_PASSWORD) }
        assertFailsWith<FingerprintEnded> { backend.challenge("key") }
    }
}
