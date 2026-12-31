package com.carvolf.carvolfapp.shared.signin

import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.FingerprintRepository
import com.carvolf.carvolfapp.shared.validation.Email
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How asking this phone's key for a signature ended. */
sealed interface KeySignature {
    /** ECDSA P-256 with SHA-256, DER, base64. */
    class Signed(val signature: String) : KeySignature

    /** The customer closed the prompt. */
    data object Cancelled : KeySignature

    /** The key can't be used any more: the phone's fingerprints changed. */
    data object Gone : KeySignature

    data class Failed(val message: String) : KeySignature
}

/**
 * This phone's sign-in key: a P-256 pair whose private half never leaves the phone's secure hardware and signs only right
 * after a fingerprint, never the phone's PIN. Kept for one account. Each platform has its own. Only [sign] shows anything.
 */
interface FingerprintKey {
    /** True when a fingerprint is saved on this phone and the phone can hold such a key. */
    fun isAvailable(): Boolean

    /** The account the key signs in, or null when there is no key in use. */
    fun email(): String?

    /** The public half, base64 SPKI. */
    fun publicKey(): String?

    /** Makes a new pair in place of any earlier one and returns the public half, or null if the phone couldn't. */
    fun create(): String?

    /** CarVolf accepted the key, for [email]. */
    fun keepFor(email: String)

    /** Asks for the fingerprint under [title], then signs [message]. */
    suspend fun sign(message: String, title: String): KeySignature

    fun forget()
}

/** For iOS, until it has one: the choice is never shown. */
object NoFingerprintKey : FingerprintKey {
    override fun isAvailable() = false
    override fun email(): String? = null
    override fun publicKey(): String? = null
    override fun create(): String? = null
    override fun keepFor(email: String) = Unit
    override suspend fun sign(message: String, title: String): KeySignature = KeySignature.Gone
    override fun forget() = Unit
}

/**
 * Signing in with the fingerprint alone. The phone signs CarVolf's one-time challenge with its [key], so no password or
 * token is stored for it. It outlives Log Out. It ends when it is turned off, the phone's fingerprints change, the
 * password is set again, the account is deleted, or CarVolf hasn't seen the key for 30 days.
 */
class FingerprintSignIn(private val server: FingerprintRepository, private val key: FingerprintKey) {
    private val account = MutableStateFlow(key.email())

    /** The email this phone signs in with a fingerprint, or null when it is off. */
    val email: StateFlow<String?> = account.asStateFlow()

    fun isAvailable(): Boolean = key.isAvailable()

    /** Turns it on for [email], who is signed in, after one fingerprint. False when they closed the prompt. */
    suspend fun turnOn(email: String): Boolean {
        forget()
        val publicKey = key.create() ?: throw DataException(NOT_SET_UP)
        var on = false
        try {
            when (val signed = key.sign(CONFIRM_MESSAGE, "Turn On Fingerprint Sign-In")) {
                is KeySignature.Signed -> Unit
                KeySignature.Cancelled -> return false
                KeySignature.Gone -> throw DataException(NOT_SET_UP)
                is KeySignature.Failed -> throw DataException(signed.message)
            }
            server.enrol(publicKey)
            on = true
        } finally {
            // Refused, closed, or the screen went away: no half-made key is left.
            if (!on) forget()
        }
        key.keepFor(Email.normalise(email))
        account.value = key.email()
        return true
    }

    /** False when the customer closed the prompt. After [FingerprintEnded] it is off. */
    suspend fun signIn(): Boolean {
        val publicKey = key.publicKey()?.takeIf { key.email() != null } ?: ended()
        val challenge = try { server.challenge(publicKey) } catch (_: FingerprintEnded) { ended() }
        return when (val signed = key.sign(MESSAGE_PREFIX + challenge, "Sign In to CarVolf")) {
            is KeySignature.Signed -> { server.signInWithKey(publicKey, challenge, signed.signature); true }
            KeySignature.Cancelled -> false
            KeySignature.Gone -> ended()
            is KeySignature.Failed -> throw DataException(signed.message)
        }
    }

    /** Always works: without this phone's half, CarVolf's half is no use to anyone, and it expires by itself. */
    suspend fun turnOff() {
        val publicKey = key.publicKey()
        forget()
        if (publicKey != null) try { server.forgetKey(publicKey) } catch (_: DataException) { }
    }

    /** CarVolf dropped the keys of [email]: the password was set again, or the account is deleted. */
    fun endedFor(email: String) {
        if (key.email() == Email.normalise(email)) forget()
    }

    private fun ended(): Nothing {
        forget()
        throw FingerprintEnded()
    }

    private fun forget() {
        key.forget()
        account.value = null
    }

    companion object {
        /** Says what the signature is for, so it is no use anywhere else. The API checks the same words. */
        const val MESSAGE_PREFIX = "carvolf-customer-fingerprint-v1:"
        private const val CONFIRM_MESSAGE = "carvolf-customer-fingerprint-confirm"
        private const val NOT_SET_UP = "This phone could not set up fingerprint sign-in."
    }
}
