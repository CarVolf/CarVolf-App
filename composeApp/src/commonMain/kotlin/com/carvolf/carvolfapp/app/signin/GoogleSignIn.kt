package com.carvolf.carvolfapp.app.signin

import androidx.compose.runtime.staticCompositionLocalOf
import com.carvolf.carvolfapp.shared.data.DataException

/** Google's own account chooser. Each platform has its own; Sign In hides the button without one. */
interface GoogleSignIn {
    /** The ID token of the account chosen, or null when the customer closed the chooser. Throws only [DataException]. */
    suspend fun idToken(): String?

    /** After signing out here, so the phone doesn't pick the same account by itself. Never throws. */
    suspend fun forget()
}

/** For sample data: no chooser opens and Google is never asked. */
internal object SampleGoogleSignIn : GoogleSignIn {
    override suspend fun idToken() = "sample"
    override suspend fun forget() = Unit
}

val LocalGoogleSignIn = staticCompositionLocalOf<GoogleSignIn?> { null }
