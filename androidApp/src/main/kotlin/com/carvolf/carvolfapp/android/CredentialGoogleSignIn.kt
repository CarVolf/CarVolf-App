package com.carvolf.carvolfapp.android

import android.app.Activity
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.carvolf.carvolfapp.app.signin.GoogleSignIn
import com.carvolf.carvolfapp.shared.data.DataException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Google's account chooser, through Credential Manager. It opens over [activity], so the application context won't do.
 * [webClientId] is the server's client: Google makes the token for it, and the server refuses a token made for another.
 */
class CredentialGoogleSignIn(private val activity: Activity, private val webClientId: String) : GoogleSignIn {
    private val credentials = CredentialManager.create(activity)

    override suspend fun idToken(): String? {
        val request = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build()).build()
        try {
            val credential = credentials.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return GoogleIdTokenCredential.createFrom(credential.data).idToken
            }
            Log.w("CarVolf", "Google sign-in gave another kind of credential.")
        } catch (_: GetCredentialCancellationException) {
            return null
        } catch (_: NoCredentialException) {
            throw DataException("No Google account was found on this phone. Use your email instead.")
        } catch (e: GetCredentialException) {
            // The kind only: a message could name the account.
            Log.w("CarVolf", "Google sign-in failed: ${e.javaClass.simpleName}")
        } catch (e: GoogleIdTokenParsingException) {
            Log.w("CarVolf", "Google sign-in failed: ${e.javaClass.simpleName}")
        }
        throw DataException("Google sign-in did not work. Try again, or use your email.")
    }

    override suspend fun forget() {
        try {
            credentials.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.w("CarVolf", "The Google account could not be forgotten: ${e.javaClass.simpleName}")
        }
    }
}
