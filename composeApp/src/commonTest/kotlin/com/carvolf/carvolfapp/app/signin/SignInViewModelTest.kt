package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.sample.SampleData
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.signin.NoFingerprintKey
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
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

    private class Passwords : PasswordSaver {
        val offered = mutableListOf<Pair<String, String>>()
        override suspend fun offer(email: String, password: String) { offered += email to password }
    }

    private val passwords = Passwords()
    private val fingerprint = FingerprintSignIn(backend, NoFingerprintKey)
    private fun viewModel() = SignInViewModel(backend, fingerprint, passwords)

    @Test
    fun aPasswordSignsInAndIsOfferedToThePhone() = runTest(dispatcher) {
        val vm = viewModel()
        var signedIn: String? = null
        vm.email.setTextAndPlaceCursorAtEnd(" Ramesh@Example.com ")
        vm.signIn { signedIn = it }
        assertEquals("Enter your password.", vm.state.value.passwordError)
        vm.password.setTextAndPlaceCursorAtEnd("not this one")
        vm.signIn { signedIn = it }
        advanceUntilIdle()
        assertNotNull(vm.state.value.passwordError)
        assertTrue(passwords.offered.isEmpty(), "a wrong password is never saved")
        vm.password.setTextAndPlaceCursorAtEnd(SampleData.RETURNING_PASSWORD)
        vm.signIn { signedIn = it }
        advanceUntilIdle()
        assertIs<Session.SignedIn>(backend.session.value)
        assertEquals(SampleData.RETURNING_EMAIL, signedIn)
        assertEquals(SampleData.RETURNING_EMAIL to SampleData.RETURNING_PASSWORD, passwords.offered.single())
        assertEquals("" to "", vm.email.text.toString() to vm.password.text.toString())
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun aForgottenPasswordIsReplacedWithAnEmailedCode() = runTest(dispatcher) {
        val vm = viewModel()
        var steps = ""
        vm.startOver()
        vm.email.setTextAndPlaceCursorAtEnd(SampleData.RETURNING_EMAIL)
        vm.sendCode { steps += "sent " }
        advanceUntilIdle()
        SampleData.WRONG_CODE.forEach(vm::type)
        vm.verify { steps += "wrong " }
        advanceUntilIdle()
        assertNotNull(vm.state.value.codeError)
        "123456".forEach(vm::type)
        vm.verify { steps += "right " }
        advanceUntilIdle()
        assertEquals(Session.SignedOut, backend.session.value)
        vm.newPassword.setTextAndPlaceCursorAtEnd("short")
        vm.setPassword { steps += "short " }
        assertEquals("Use at least 8 characters.", vm.state.value.newPasswordError)
        vm.newPassword.setTextAndPlaceCursorAtEnd("Monsoon-42x")
        vm.setPassword { steps += "in" }
        advanceUntilIdle()
        assertEquals("sent right in", steps)
        assertIs<Session.SignedIn>(backend.session.value)
        assertEquals("", vm.newPassword.text.toString())
    }

    @Test
    fun aWrongEmailSendsNothing() = runTest(dispatcher) {
        val vm = viewModel()
        vm.email.setTextAndPlaceCursorAtEnd("asha")
        vm.sendCode { error("no code should be sent") }
        assertEquals("Enter a full email, such as name@example.com.", vm.state.value.emailError)
    }

    @Test
    fun closingGooglesChooserIsNotAnError() = runTest(dispatcher) {
        val vm = viewModel()
        vm.signInWithGoogle(Google { null }) {}
        advanceUntilIdle()
        assertNull(vm.state.value.otherError)
        assertFalse(vm.state.value.busy)
        assertEquals(Session.SignedOut, backend.session.value)
    }

    @Test
    fun whenGoogleFailsTheReasonShowsAndEmailStillWorks() = runTest(dispatcher) {
        val vm = viewModel()
        vm.signInWithGoogle(Google { throw DataException("Use your email instead.") }) {}
        advanceUntilIdle()
        assertEquals("Use your email instead.", vm.state.value.otherError)
        vm.startOver()
        vm.email.setTextAndPlaceCursorAtEnd("asha@example.com")
        vm.sendCode {}
        advanceUntilIdle()
        assertNull(vm.state.value.otherError)
    }
}
