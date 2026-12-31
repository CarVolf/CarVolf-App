package com.carvolf.carvolfapp.android

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.carvolf.carvolfapp.shared.api.TokenStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The sign-in token, encrypted (AES-GCM) with a key that never leaves the Android Keystore. Only the encrypted text is
 * stored, and backups leave it out. When the key is gone the token can't be read, and the customer signs in again.
 */
class KeystoreTokenStore(context: Context) : TokenStore {
    private val prefs = context.getSharedPreferences("carvolf_session", Context.MODE_PRIVATE)

    override fun read(): String? {
        val sealed = prefs.getString(TOKEN, null) ?: return null
        val iv = prefs.getString(IV, null) ?: return null
        return guarded("read") {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, decode(iv))) }
            cipher.doFinal(decode(sealed)).decodeToString()
        } ?: null.also { clear() }
    }

    /** If the Keystore fails, nothing is stored: the customer stays signed in until the app closes. */
    override fun save(token: String) {
        clear()
        guarded("save") {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
            val sealed = cipher.doFinal(token.encodeToByteArray())
            prefs.edit().putString(TOKEN, encode(sealed)).putString(IV, encode(cipher.iv)).apply()
        }
    }

    override fun clear() = prefs.edit().remove(TOKEN).remove(IV).apply()

    /** Keystores throw many kinds of exception, some of them unchecked and made by the phone's maker. */
    private fun <T> guarded(what: String, work: () -> T): T? = try {
        work()
    } catch (e: Exception) {
        Log.w("CarVolf", "The saved sign-in could not be used ($what): ${e.javaClass.simpleName}")
        null
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "carvolf_session_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TOKEN = "token"
        const val IV = "token_iv"
    }
}
