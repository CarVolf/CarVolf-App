package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration

/** A code, then a first password: how a new customer gets in. */
internal suspend fun SampleBackend.join(email: String, password: String = "Monsoon-42x") = setPassword(verifyCode(email, "123456"), password)

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val backend = SampleBackend(latency = Duration.ZERO)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun DetailsViewModel.type(text: String, number: String = "9000000001") {
        name.setTextAndPlaceCursorAtEnd(text)
        mobile.setTextAndPlaceCursorAtEnd(number)
    }

    /** The registration screen's view model outlives sign-out, so the next customer gets the same one. */
    @Test
    fun theNextNewCustomerDoesNotSeeTheLastOnesName() = runTest(dispatcher) {
        backend.join("asha@example.com")
        val vm = DetailsViewModel(backend)
        vm.type("Asha Verma")
        vm.agree(true)
        vm.save {}
        advanceUntilIdle()
        assertEquals("Asha Verma", assertIs<Session.SignedIn>(backend.session.value).customer.name)

        backend.signOut()
        backend.join("imran@example.com")
        assertEquals("" to "", vm.name.text.toString() to vm.mobile.text.toString())
        assertFalse(vm.state.value.agreed, "each customer agrees for themselves")
    }

    @Test
    fun nothingIsLeftOfARegistrationThatWasNotFinished() = runTest(dispatcher) {
        backend.join("asha@example.com")
        val vm = DetailsViewModel(backend)
        vm.type("Asha Verma")
        vm.agree(true)
        advanceUntilIdle()
        backend.signOut()
        advanceUntilIdle()
        assertEquals("" to "", vm.name.text.toString() to vm.mobile.text.toString())
        assertFalse(vm.state.value.agreed)
    }

    @Test
    fun registrationCannotFinishWithoutConsent() = runTest(dispatcher) {
        backend.join("asha@example.com")
        val vm = DetailsViewModel(backend)
        vm.type("Asha Verma")
        vm.save {}
        advanceUntilIdle()
        assertIs<Session.NeedsDetails>(backend.session.value)
        assertEquals("Tick the box to continue.", vm.state.value.consentError)
        vm.agree(true)
        vm.save {}
        advanceUntilIdle()
        assertIs<Session.SignedIn>(backend.session.value)
    }

    @Test
    fun aFailedRegistrationKeepsWhatWasTyped() = runTest(dispatcher) {
        backend.join("asha@example.com")
        val vm = DetailsViewModel(backend)
        vm.type("Asha Verma")
        vm.agree(true)
        backend.failing.value = true
        vm.save {}
        advanceUntilIdle()
        assertEquals("Asha Verma", vm.name.text.toString())
    }

    @Test
    fun editingFromAccountKeepsTheNameInTheField() = runTest(dispatcher) {
        backend.join("asha@example.com")
        backend.saveDetails("Asha Verma", "9000000001", Consent.VERSION)
        val vm = DetailsViewModel(backend)
        assertEquals("Asha Verma", vm.name.text.toString())
        vm.type("Asha Sharma")
        vm.save {}
        advanceUntilIdle()
        assertEquals("Asha Sharma", vm.name.text.toString())
    }

    @Test
    fun aNameFromGoogleIsFilledInAndOnlyTheNumberIsMissing() = runTest(dispatcher) {
        val vm = DetailsViewModel(backend)
        advanceUntilIdle()
        backend.signInWithGoogle("token")
        advanceUntilIdle()
        assertEquals("Asha Verma", vm.name.text.toString())
        vm.agree(true)
        vm.save {}
        advanceUntilIdle()
        assertEquals("Enter your mobile number.", vm.state.value.mobileError)
        assertIs<Session.NeedsDetails>(backend.session.value)
    }
}
