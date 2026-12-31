package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.sample.SampleData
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
import kotlin.test.assertNull
import kotlin.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val backend = SampleBackend(latency = Duration.ZERO)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private class Google(private val answer: () -> String?) : GoogleSignIn {
        override suspend fun idToken() = answer()
        override suspend fun forget() = Unit
    }

    @Test
    fun aKnownEmailAndCodeGoStraightIn() = runTest(dispatcher) {
        val vm = SignInViewModel(backend)
        var sent = false
        vm.email.setTextAndPlaceCursorAtEnd(" Ramesh@Example.com ")
        vm.sendCode { sent = true }
        advanceUntilIdle()
        assertEquals(true, sent)
        "123456".forEach(vm::type)
        vm.verify()
        advanceUntilIdle()
        assertEquals(SampleData.RETURNING_EMAIL, assertIs<Session.SignedIn>(backend.session.value).customer.email)
        assertEquals("" to "", vm.email.text.toString() to vm.state.value.code)
    }

    @Test
    fun aWrongEmailSendsNothing() = runTest(dispatcher) {
        val vm = SignInViewModel(backend)
        vm.email.setTextAndPlaceCursorAtEnd("asha")
        vm.sendCode { error("no code should be sent") }
        assertEquals("Enter a full email, such as name@example.com.", vm.state.value.emailError)
    }

    @Test
    fun closingGooglesChooserIsNotAnError() = runTest(dispatcher) {
        val vm = SignInViewModel(backend)
        vm.signInWithGoogle(Google { null })
        advanceUntilIdle()
        assertNull(vm.state.value.googleError)
        assertFalse(vm.state.value.busy)
        assertEquals(Session.SignedOut, backend.session.value)
    }

    @Test
    fun whenGoogleFailsTheReasonShowsAndEmailStillWorks() = runTest(dispatcher) {
        val vm = SignInViewModel(backend)
        vm.signInWithGoogle(Google { throw DataException("Use your email instead.") })
        advanceUntilIdle()
        assertEquals("Use your email instead.", vm.state.value.googleError)
        vm.email.setTextAndPlaceCursorAtEnd("asha@example.com")
        vm.sendCode {}
        advanceUntilIdle()
        assertNull(vm.state.value.googleError)
    }
}
