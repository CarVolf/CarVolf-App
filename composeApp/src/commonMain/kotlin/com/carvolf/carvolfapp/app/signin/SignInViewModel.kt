package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.validation.Email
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
    val emailError: String? = null,
    val googleError: String? = null,
    val code: String = "",
    val codeError: String? = null,
    val busy: Boolean = false,
    /** Which of the two ways is [busy]. */
    val withGoogle: Boolean = false,
    /** Seconds before another code can be sent. */
    val resendIn: Int = 0,
)

/** Shared by the email and code screens. */
class SignInViewModel(private val auth: AuthRepository) : ViewModel() {
    private val mutable = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = mutable.asStateFlow()
    private var countdown: Job? = null

    val email = TextFieldState()
    private val address get() = Email.normalise(email.text.toString())

    init {
        viewModelScope.launch { snapshotFlow { email.text.toString() }.drop(1).collect { mutable.update { it.copy(emailError = null) } } }
    }

    fun sendCode(onSent: () -> Unit) {
        val s = state.value
        if (s.busy) return
        mutable.update { it.copy(googleError = null) }
        Email.error(address)?.let { error -> mutable.update { it.copy(emailError = error) }; return }
        run(onError = { e -> copy(emailError = e) }) {
            auth.requestCode(address)
            mutable.update { it.copy(code = "", codeError = null) }
            startCountdown()
            onSent()
        }
    }

    fun signInWithGoogle(google: GoogleSignIn) {
        if (state.value.busy) return
        mutable.update { it.copy(googleError = null, emailError = null, withGoogle = true) }
        run(onError = { e -> copy(googleError = e) }) {
            // Null: they closed the chooser, which is not an error.
            val token = google.idToken() ?: return@run
            auth.signInWithGoogle(token)
            leaveNothing()
        }
    }

    /** For whoever signs in next on this phone. */
    private fun leaveNothing() {
        countdown?.cancel()
        email.clearText()
        mutable.value = SignInState()
    }

    fun resend() {
        val s = state.value
        if (s.busy || s.resendIn > 0) return
        run(onError = { e -> copy(codeError = e) }) {
            auth.requestCode(address)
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
            auth.verifyCode(address, s.code)
            leaveNothing()
        }
    }

    private fun run(onError: SignInState.(String) -> SignInState, work: suspend () -> Unit) {
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            try { work() } catch (e: DataException) { mutable.update { it.onError(e.message) } }
            mutable.update { it.copy(busy = false, withGoogle = false) }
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
    val nameError: String? = null,
    val mobileError: String? = null,
    /** Why saving failed. */
    val error: String? = null,
    val busy: Boolean = false,
    /** The [Consent] box, shown on registration only. */
    val agreed: Boolean = false,
    val consentError: String? = null,
)

/** The customer's name and mobile number, on registration and from Account. Starts with whatever is already saved. */
class DetailsViewModel(private val auth: AuthRepository) : ViewModel() {
    private val mutable = MutableStateFlow(DetailsState())
    val state: StateFlow<DetailsState> = mutable.asStateFlow()

    val name = TextFieldState()
    /** The ten digits, without +91. */
    val mobile = TextFieldState()

    init {
        var shown = auth.session.value
        fill(shown)
        viewModelScope.launch { snapshotFlow { name.text.toString() }.drop(1).collect { mutable.update { it.copy(nameError = null) } } }
        viewModelScope.launch { snapshotFlow { mobile.text.toString() }.drop(1).collect { mutable.update { it.copy(mobileError = null) } } }
        // Registration's view model outlives sign-out: whoever registers next on this phone starts from their own details.
        viewModelScope.launch {
            auth.session.collect {
                if (it == shown) return@collect
                shown = it
                if (it == Session.SignedOut || it is Session.NeedsDetails) fill(it)
            }
        }
    }

    private fun fill(session: Session) {
        val (knownName, knownMobile) = when (session) {
            is Session.SignedIn -> session.customer.name to session.customer.mobile
            is Session.NeedsDetails -> session.name to session.mobile
            else -> "" to ""
        }
        name.setTextAndPlaceCursorAtEnd(knownName)
        mobile.setTextAndPlaceCursorAtEnd(knownMobile)
        mutable.value = DetailsState()
    }

    fun agree(agreed: Boolean) = mutable.update { it.copy(agreed = agreed, consentError = null) }

    fun save(onDone: () -> Unit) {
        if (state.value.busy) return
        val registering = auth.session.value is Session.NeedsDetails
        val wrongName = PersonName.error(name.text.toString())
        val wrongMobile = Mobile.error(mobile.text.toString())
        val notAgreed = registering && !state.value.agreed
        mutable.update { it.copy(nameError = wrongName, mobileError = wrongMobile, error = null, consentError = if (notAgreed) "Tick the box to continue." else null) }
        if (wrongName != null || wrongMobile != null || notAgreed) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            val error = try {
                auth.saveDetails(name.text.toString(), mobile.text.toString(), if (registering) Consent.VERSION else null)
                null
            } catch (e: DataException) { e.message }
            mutable.update { it.copy(busy = false, error = error) }
            if (error != null) return@launch
            if (registering) fill(Session.SignedOut)
            onDone()
        }
    }
}
