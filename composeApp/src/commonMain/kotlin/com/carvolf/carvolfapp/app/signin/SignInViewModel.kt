package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.PersonName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

data class SignInState(
    val mobileError: String? = null,
    val code: String = "",
    val codeError: String? = null,
    val busy: Boolean = false,
    /** Seconds before another code can be sent. */
    val resendIn: Int = 0,
)

/** Shared by the mobile number and code screens. */
class SignInViewModel(private val auth: AuthRepository) : ViewModel() {
    private val mutable = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = mutable.asStateFlow()
    private var countdown: Job? = null

    /** The ten digits, without +91. */
    val mobile = TextFieldState()
    private val number get() = mobile.text.toString()

    init {
        viewModelScope.launch { snapshotFlow { number }.drop(1).collect { mutable.update { it.copy(mobileError = null) } } }
    }

    fun sendCode(onSent: () -> Unit) {
        val s = state.value
        if (s.busy) return
        Mobile.error(number)?.let { error -> mutable.update { it.copy(mobileError = error) }; return }
        run(onError = { e -> copy(mobileError = e) }) {
            auth.requestCode(number)
            mutable.update { it.copy(code = "", codeError = null) }
            startCountdown()
            onSent()
        }
    }

    fun resend() {
        val s = state.value
        if (s.busy || s.resendIn > 0) return
        run(onError = { e -> copy(codeError = e) }) {
            auth.requestCode(number)
            mutable.update { it.copy(code = "", codeError = null) }
            startCountdown()
        }
    }

    fun type(digit: Char) = mutable.update { if (it.busy || it.code.length >= OneTimeCode.LENGTH) it else it.copy(code = it.code + digit, codeError = null) }
    fun delete() = mutable.update { if (it.busy) it else it.copy(code = it.code.dropLast(1), codeError = null) }

    fun verify() {
        val s = state.value
        if (s.busy || !OneTimeCode.isComplete(s.code)) return
        run(onError = { e -> copy(codeError = e, code = "") }) {
            auth.verifyCode(number, s.code)
            // Nothing is left for whoever signs in next on this phone.
            countdown?.cancel()
            mobile.clearText()
            mutable.value = SignInState()
        }
    }

    private fun run(onError: SignInState.(String) -> SignInState, work: suspend () -> Unit) {
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            try { work() } catch (e: DataException) { mutable.update { it.onError(e.message) } }
            mutable.update { it.copy(busy = false) }
        }
    }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (left in OneTimeCode.RESEND_SECONDS downTo 0) {
                mutable.update { it.copy(resendIn = left) }
                delay(1.seconds)
            }
        }
    }
}

data class DetailsState(
    val error: String? = null,
    val busy: Boolean = false,
    /** The [Consent] box, shown on registration only. */
    val agreed: Boolean = false,
    val consentError: String? = null,
)

/** The customer's name, on registration and from Account. */
class DetailsViewModel(private val auth: AuthRepository) : ViewModel() {
    private val mutable = MutableStateFlow(DetailsState())
    val state: StateFlow<DetailsState> = mutable.asStateFlow()

    val name = TextFieldState((auth.session.value as? Session.SignedIn)?.customer?.name.orEmpty())

    init {
        viewModelScope.launch { snapshotFlow { name.text.toString() }.drop(1).collect { mutable.update { it.copy(error = null) } } }
        // Registration's view model outlives sign-out: nothing is left for whoever registers next on this phone.
        viewModelScope.launch { auth.session.collect { if (it == Session.SignedOut) clear() } }
    }

    private fun clear() {
        name.clearText()
        agree(false)
    }

    fun agree(agreed: Boolean) = mutable.update { it.copy(agreed = agreed, consentError = null) }

    fun save(onDone: () -> Unit) {
        if (state.value.busy) return
        val registering = auth.session.value is Session.NeedsDetails
        val wrongName = PersonName.error(name.text.toString())
        val notAgreed = registering && !state.value.agreed
        mutable.update { it.copy(error = wrongName, consentError = if (notAgreed) "Tick the box to continue." else null) }
        if (wrongName != null || notAgreed) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            val error = try { auth.saveName(name.text.toString(), if (registering) Consent.VERSION else null); null } catch (e: DataException) { e.message }
            mutable.update { it.copy(busy = false, error = error) }
            if (error != null) return@launch
            if (registering) clear()
            onDone()
        }
    }
}
