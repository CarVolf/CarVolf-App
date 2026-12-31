package com.carvolf.carvolfapp.android

import android.util.Log
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import com.carvolf.carvolfapp.app.signin.PasswordSaver

/** Offers the password to the phone's password manager, such as Google's. The app itself never stores it. */
class CredentialPasswordSaver(private val activities: ActivityTracker) : PasswordSaver {
    override suspend fun offer(email: String, password: String) {
        val activity = activities.get() ?: return
        try {
            CredentialManager.create(activity).createCredential(activity, CreatePasswordRequest(email, password))
        } catch (_: CreateCredentialCancellationException) {
            // Their choice.
        } catch (e: CreateCredentialException) {
            // The kind only: a message could name the account.
            Log.w("CarVolf", "The password was not offered to the phone: ${e.javaClass.simpleName}")
        }
    }
}
