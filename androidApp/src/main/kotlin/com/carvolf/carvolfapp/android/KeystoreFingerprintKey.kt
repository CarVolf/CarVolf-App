package com.carvolf.carvolfapp.android

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.annotation.RequiresApi
import com.carvolf.carvolfapp.shared.signin.FingerprintKey
import com.carvolf.carvolfapp.shared.signin.KeySignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlin.coroutines.resume

/**
 * [FingerprintKey] on Android 11 (API 30) and later, as in the CarVolf Console app: a P-256 key in the Android Keystore.
 * Every signature needs its own strong biometric; the phone's PIN is not accepted, because this key alone signs in. It
 * dies when a fingerprint is added. Only the account's email is kept beside it, and backups leave that out.
 */
class KeystoreFingerprintKey(private val context: Context, private val activities: ActivityTracker) : FingerprintKey {
    private val prefs = context.getSharedPreferences("carvolf_fingerprint", Context.MODE_PRIVATE)

    override fun isAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && guarded("check") {
        context.getSystemService(BiometricManager::class.java)?.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    } == true

    override fun email(): String? = prefs.getString(EMAIL, null)

    override fun publicKey(): String? = guarded("read") { keyStore().getCertificate(KEY_ALIAS)?.publicKey?.encoded?.let(::encode) }

    override fun create(): String? {
        forget()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !isAvailable()) return null
        guarded("create") { generate() } ?: return null
        return publicKey()
    }

    override fun keepFor(email: String) = prefs.edit().putString(EMAIL, email).apply()

    override fun forget() {
        prefs.edit().clear().apply()
        guarded("forget") { keyStore().deleteEntry(KEY_ALIAS) }
    }

    override suspend fun sign(message: String, title: String): KeySignature {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return KeySignature.Gone
        // Fails once the phone's fingerprints have changed.
        val signature = guarded("open") {
            (keyStore().getKey(KEY_ALIAS, null) as? PrivateKey)?.let { key -> Signature.getInstance("SHA256withECDSA").apply { initSign(key) } }
        } ?: return KeySignature.Gone
        return when (val answer = ask(signature, title)) {
            is Answer.Opened -> guarded("sign") {
                answer.signature.update(message.encodeToByteArray())
                KeySignature.Signed(encode(answer.signature.sign()))
            } ?: KeySignature.Failed("The fingerprint could not be used. Try again.")
            Answer.Cancelled -> KeySignature.Cancelled
            is Answer.Failed -> KeySignature.Failed(answer.message)
        }
    }

    private sealed interface Answer {
        class Opened(val signature: Signature) : Answer
        data object Cancelled : Answer
        class Failed(val message: String) : Answer
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun ask(signature: Signature, title: String): Answer = withContext(Dispatchers.Main) {
        val activity: Activity = activities.get() ?: return@withContext Answer.Failed("Open the app and try again.")
        suspendCancellableCoroutine<Answer> { waiting ->
            fun answer(value: Answer) { if (waiting.isActive) waiting.resume(value) }
            val cancel = CancellationSignal()
            // It must never throw: an exception here would close the app.
            waiting.invokeOnCancellation { guarded("close") { cancel.cancel() } }
            BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setAllowedAuthenticators(BIOMETRIC_STRONG)
                .setNegativeButton("Cancel", activity.mainExecutor) { _, _ -> answer(Answer.Cancelled) }
                .build()
                .authenticate(
                    BiometricPrompt.CryptoObject(signature), cancel, activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                            answer(result.cryptoObject?.signature?.let { Answer.Opened(it) } ?: Answer.Failed("Try again."))

                        /** Android's own words, such as "Too many attempts. Try again later." */
                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = answer(
                            when (errorCode) {
                                BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED, BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> Answer.Cancelled
                                else -> Answer.Failed(errString.toString())
                            },
                        )
                    },
                )
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun generate() {
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, KEYSTORE).apply {
            initialize(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build(),
            )
        }.generateKeyPair()
    }

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }
    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    /** Keystores throw many kinds of exception, some of them unchecked and made by the phone's maker. */
    private fun <T> guarded(what: String, work: () -> T): T? = try {
        work()
    } catch (e: Exception) {
        Log.w("CarVolf", "The fingerprint key could not be used ($what): ${e.javaClass.simpleName}")
        null
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "carvolf_fingerprint_key"
        const val EMAIL = "email"
    }
}
