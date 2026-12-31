package com.carvolf.carvolfapp.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.carvolf.carvolfapp.app.App

/**
 * The only activity, and the launcher entry. It starts in Theme.CarVolf.Starting, the AndroidX splash. That one is plain
 * white, because Android can't play a full-screen animation there; the intro (SplashIntro) starts on the same white in
 * the first Compose frame. It plays on a fresh launch only: a recreated activity (rotation) goes straight on.
 *
 * Don't add a separate splash activity: two launch activities show the splash twice.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // The app is light only, so bar icons are dark whatever the phone's theme.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        val google = BuildConfig.GOOGLE_WEB_CLIENT_ID.takeIf { it.isNotEmpty() }?.let { CredentialGoogleSignIn(this, it) }
        setContent { App(google, playIntro = savedInstanceState == null) }
    }
}
