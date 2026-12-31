package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.FingerprintRepository
import com.carvolf.carvolfapp.shared.signin.FingerprintKey
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.signin.KeySignature
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FingerprintSignInTest {
    private class Key : FingerprintKey {
        var pair: String? = null
        var owner: String? = null
        var answer: (String) -> KeySignature = { KeySignature.Signed("signed:$it") }
        override fun isAvailable() = true
        override fun email() = owner
        override fun publicKey() = pair
        override fun create(): String? { forget(); pair = "key"; return pair }
        override fun keepFor(email: String) { owner = email }
        override suspend fun sign(message: String, title: String) = answer(message)
        override fun forget() { pair = null; owner = null }
    }

    private class Server : FingerprintRepository {
        val calls = mutableListOf<String>()
        var failure: DataException? = null
        private fun call(what: String) { failure?.let { throw it }; calls += what }
        override suspend fun enrol(publicKey: String) = call("enrol $publicKey")
        override suspend fun forgetKey(publicKey: String) = call("forget $publicKey")
        override suspend fun challenge(publicKey: String): String { call("challenge $publicKey"); return "c1" }
        override suspend fun signInWithKey(publicKey: String, challenge: String, signature: String) = call("sign-in $publicKey $challenge $signature")
    }

    private val key = Key()
    private val server = Server()
    private val fingerprint = FingerprintSignIn(server, key)

    @Test
    fun onceOnItSignsTheChallengeForThisAppOnly() = runTest {
        assertTrue(fingerprint.turnOn("Asha@Example.com"))
        assertEquals("asha@example.com", fingerprint.email.value)
        assertTrue(fingerprint.signIn())
        assertEquals("sign-in key c1 signed:carvolf-customer-fingerprint-v1:c1", server.calls.last())
    }

    @Test
    fun closingThePromptWhileTurningOnLeavesNothing() = runTest {
        key.answer = { KeySignature.Cancelled }
        assertFalse(fingerprint.turnOn("asha@example.com"))
        assertNull(key.pair)
        assertTrue(server.calls.isEmpty())
    }

    @Test
    fun aRefusedKeyIsNotKept() = runTest {
        server.failure = DataException("Offline")
        assertFailsWith<DataException> { fingerprint.turnOn("asha@example.com") }
        assertNull(key.pair)
        assertNull(fingerprint.email.value)
    }

    @Test
    fun changedFingerprintsOrARevokedKeyTurnItOff() = runTest {
        fingerprint.turnOn("asha@example.com")
        key.answer = { KeySignature.Gone }
        assertFailsWith<FingerprintEnded> { fingerprint.signIn() }
        assertNull(fingerprint.email.value)

        key.answer = { KeySignature.Signed("s") }
        fingerprint.turnOn("asha@example.com")
        server.failure = FingerprintEnded()
        assertFailsWith<FingerprintEnded> { fingerprint.signIn() }
        assertNull(fingerprint.email.value)
    }

    @Test
    fun aLostConnectionOrAClosedPromptKeepsIt() = runTest {
        fingerprint.turnOn("asha@example.com")
        key.answer = { KeySignature.Cancelled }
        assertFalse(fingerprint.signIn())
        server.failure = DataException("Offline")
        assertFailsWith<DataException> { fingerprint.signIn() }
        assertEquals("asha@example.com", fingerprint.email.value)
    }

    @Test
    fun turningOffWorksWithoutAConnection() = runTest {
        fingerprint.turnOn("asha@example.com")
        server.failure = DataException("Offline")
        fingerprint.turnOff()
        assertNull(key.pair)
    }

    @Test
    fun aNewPasswordEndsOnlyThatCustomersKey() = runTest {
        fingerprint.turnOn("asha@example.com")
        fingerprint.endedFor("ramesh@example.com")
        assertEquals("asha@example.com", fingerprint.email.value)
        fingerprint.endedFor(" Asha@example.com")
        assertNull(fingerprint.email.value)
    }
}
