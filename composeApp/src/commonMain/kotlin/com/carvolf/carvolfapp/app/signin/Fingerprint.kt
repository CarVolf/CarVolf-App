package com.carvolf.carvolfapp.app.signin

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvFieldError
import com.carvolf.carvolfapp.app.design.components.CvSheet
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.Action
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.validation.Email
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** Turning fingerprint sign-in on and off, from the offer after signing in and from Profile. */
class FingerprintViewModel(private val fingerprint: FingerprintSignIn, private val auth: AuthRepository) : ViewModel() {
    /** The email it is on for, or null. */
    val on: StateFlow<String?> = fingerprint.email

    private val mutableAction = MutableStateFlow(Action())
    val action: StateFlow<Action> = mutableAction.asStateFlow()

    private val mutableOffered = MutableStateFlow(false)
    /** They have just signed in another way, and this phone could do it with a fingerprint next time. */
    val offered: StateFlow<Boolean> = mutableOffered.asStateFlow()

    init {
        viewModelScope.launch { auth.session.collect { if (it == Session.SignedOut) { mutableOffered.value = false; clearAction() } } }
    }

    fun isAvailable() = fingerprint.isAvailable()

    fun isOnFor(email: String) = on.value == Email.normalise(email)

    fun offer(email: String) {
        clearAction()
        mutableOffered.value = isAvailable() && !isOnFor(email)
    }

    fun notNow() { mutableOffered.value = false }
    fun clearAction() { mutableAction.value = Action() }

    fun turnOn(email: String) = act { if (fingerprint.turnOn(email)) mutableOffered.value = false }
    fun turnOff() = act { fingerprint.turnOff() }

    private fun act(work: suspend () -> Unit) {
        if (action.value.busy) return
        mutableAction.value = Action(busy = true)
        viewModelScope.launch {
            val error = try { work(); null } catch (e: DataException) { e.message }
            mutableAction.update { Action(error = error) }
        }
    }
}

/** Asked over the first screen after signing in. */
@Composable
fun FingerprintOffer(email: String, vm: FingerprintViewModel = koinViewModel()) {
    val offered by vm.offered.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    if (!offered) return
    CvSheet("Sign In with Your Fingerprint?", vm::notNow) {
        Text(
            "Next time you can sign in on this phone without your password. Anyone whose fingerprint is saved on this phone can use it.",
            style = CvType.body, color = CvColors.textSecondary,
        )
        action.error?.let { CvFieldError(it) }
        CvButton("Turn On", { vm.turnOn(email) }, loading = action.busy)
        CvButton("Not Now", vm::notNow, kind = ButtonKind.Outline)
    }
}

/** The switch in Profile. Nothing on a phone that can't do it. */
@Composable
fun FingerprintSetting(email: String, modifier: Modifier = Modifier, vm: FingerprintViewModel = koinViewModel()) {
    val on by vm.on.collectAsStateWithLifecycle()
    val offered by vm.offered.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    val isOn = on == Email.normalise(email)
    if (!isOn && !vm.isAvailable()) return
    CvCard(modifier, rows = true) {
        CvCheckRow("Fingerprint Sign-In", isOn, { if (it) vm.turnOn(email) else vm.turnOff() })
        // While the offer is open it shows the error itself.
        if (!offered) action.error?.let { CvFieldError(it) }
    }
}
