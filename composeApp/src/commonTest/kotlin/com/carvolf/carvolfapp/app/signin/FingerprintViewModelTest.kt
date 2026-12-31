package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.sample.SampleData
import com.carvolf.carvolfapp.shared.signin.FingerprintKey
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.signin.KeySignature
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class FingerprintViewModelTest {
    private class Key : FingerprintKey {
        var available = true
        private var pair: String? = null
        private var owner: String? = null
        override fun isAvailable() = available
        override fun email() = owner
        override fun publicKey() = pair
        override fun create(): String? { pair = "key"; return pair }
        override fun keepFor(email: String) { owner = email }
        override suspend fun sign(message: String, title: String): KeySignature = KeySignature.Signed("s")
        override fun forget() { pair = null; owner = null }
    }

    private val dispatcher = StandardTestDispatcher()
    private var time = Instant.parse("2026-12-31T13:30:00Z")
    private val backend = SampleBackend(object : Clock { override fun now() = time }, Duration.ZERO)
    private val key = Key()
    private val email = SampleData.RETURNING_EMAIL
    private fun viewModel() = FingerprintViewModel(FingerprintSignIn(backend, key), backend)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theOfferTurnsItOnAndIsNotMadeAgain() = runTest(dispatcher) {
        backend.signIn(email, SampleData.RETURNING_PASSWORD)
        val vm = viewModel()
        vm.offer(email)
        assertTrue(vm.offered.value)
        vm.turnOn(email)
        advanceUntilIdle()
        assertEquals(email, vm.on.value)
        assertFalse(vm.offered.value)
        vm.offer(email)
        assertFalse(vm.offered.value)
    }

    @Test
    fun theOfferGoesWithTheSignInAndNeedsAFingerprint() = runTest(dispatcher) {
        backend.signIn(email, SampleData.RETURNING_PASSWORD)
        val vm = viewModel()
        advanceUntilIdle()
        vm.offer(email)
        backend.signOut()
        advanceUntilIdle()
        assertFalse(vm.offered.value)
        key.available = false
        vm.offer(email)
        assertFalse(vm.offered.value)
    }

    @Test
    fun daysLaterProfileTurnsItOnWithThePassword() = runTest(dispatcher) {
        backend.signIn(email, SampleData.RETURNING_PASSWORD)
        val vm = viewModel()
        time += 48.hours
        vm.turnOnWithPassword(email)
        assertEquals("Enter your password.", vm.action.value.error)
        vm.password.setTextAndPlaceCursorAtEnd("wrong-one")
        vm.turnOnWithPassword(email)
        advanceUntilIdle()
        assertNotNull(vm.action.value.error)
        assertNull(vm.on.value)
        vm.password.setTextAndPlaceCursorAtEnd(SampleData.RETURNING_PASSWORD)
        vm.turnOnWithPassword(email)
        advanceUntilIdle()
        assertEquals(email, vm.on.value)
        assertEquals("", vm.password.text.toString())
        vm.turnOff()
        advanceUntilIdle()
        assertNull(vm.on.value)
    }
}
