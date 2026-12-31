package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.signin.SignInState.Way
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.PasswordTicket
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.data.email
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.validation.Email
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.Password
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

/** Never holds a password: that is only in the view model's own fields. */
data class SignInState(
    val emailError: String? = null,
    val passwordError: String? = null,
    /** Why Google or the fingerprint did not work. */
    val otherError: String? = null,
    val code: String = "",
    val codeError: String? = null,
    val newPasswordError: String? = null,
    /** What is running, or null. */
    val working: Way? = null,
    /** Seconds before another code can be sent. */
    val resendIn: Int = 0,
) {
    val busy get() = working != null

    enum class Way { Email, Google, Fingerprint }
}

/** Shared by Sign In and the steps to a first or forgotten password: email, code, new password. */
class SignInViewModel(
    private val auth: AuthRepository,
    private val fingerprint: FingerprintSignIn,
    private val passwords: PasswordSaver,
) : ViewModel() {
    private val mutable = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = mutable.asStateFlow()
    private var countdown: Job? = null

    /** The email this phone signs in with a fingerprint, or null. */
    val fingerprintFor: StateFlow<String?> = fingerprint.email

    val email = TextFieldState()
    val password = TextFieldState()
    val newPassword = TextFieldState()
    private var ticket: PasswordTicket? = null
    private val address get() = Email.normalise(email.text.toString())

    init {
        clearsOnTyping(email) { copy(emailError = null) }
        clearsOnTyping(password) { copy(passwordError = null) }
        clearsOnTyping(newPassword) { copy(newPasswordError = null) }
    }

    private fun clearsOnTyping(field: TextFieldState, change: SignInState.() -> SignInState) {
        viewModelScope.launch { snapshotFlow { field.text.toString() }.drop(1).collect { mutable.update(change) } }
    }

    /** [onSignedIn] gets the email after a sign-in that wasn't by fingerprint, once the phone has asked about the password. */
    fun signIn(onSignedIn: (String) -> Unit) {
        if (state.value.busy) return
        val typed = password.text.toString()
        val wrongEmail = Email.error(address)
        val missing = Password.missing(typed)
        mutable.update { it.copy(emailError = wrongEmail, passwordError = missing, otherError = null) }
        if (wrongEmail != null || missing != null) return
        run(Way.Email, onError = { e -> copy(passwordError = e) }) {
            val email = address
            auth.signIn(email, typed)
            leaveNothing()
            passwords.offer(email, typed)
            onSignedIn(email)
        }
    }

    fun signInWithFingerprint() {
        if (state.value.busy) return
        mutable.update { it.copy(otherError = null, emailError = null, passwordError = null) }
        run(Way.Fingerprint, onError = { e -> copy(otherError = e) }) { if (fingerprint.signIn()) leaveNothing() }
    }

    fun signInWithGoogle(google: GoogleSignIn, onSignedIn: (String) -> Unit) {
        if (state.value.busy) return
        mutable.update { it.copy(otherError = null, emailError = null, passwordError = null) }
        run(Way.Google, onError = { e -> copy(otherError = e) }) {
            // Null: they closed the chooser, which is not an error.
            val token = google.idToken() ?: return@run
            auth.signInWithGoogle(token)
            leaveNothing()
            auth.session.value.email?.let(onSignedIn)
        }
    }

    /** Opening or leaving the steps to a new password. The typed email stays. */
    fun startOver() {
        ticket = null
        password.clearText()
        newPassword.clearText()
        mutable.update { SignInState(working = it.working, resendIn = it.resendIn) }
    }

    fun sendCode(onSent: () -> Unit) {
        if (state.value.busy) return
        Email.error(address)?.let { error -> mutable.update { it.copy(emailError = error) }; return }
        run(Way.Email, onError = { e -> copy(emailError = e) }) {
            auth.requestCode(address)
            mutable.update { it.copy(code = "", codeError = null) }
            startCountdown()
            onSent()
        }
    }

    fun resend() {
        val s = state.value
        if (s.busy || s.resendIn > 0) return
        run(Way.Email, onError = { e -> copy(codeError = e) }) {
            auth.requestCode(address)
            mutable.update { it.copy(code = "", codeError = null) }
            startCountdown()
        }
    }

    fun type(digit: Char) = mutable.update { if (it.busy || it.code.length >= OneTimeCode.LENGTH) it else it.copy(code = it.code + digit, codeError = null) }
    fun delete() = mutable.update { if (it.busy) it else it.copy(code = it.code.dropLast(1), codeError = null) }

    fun verify(onRight: () -> Unit) {
        val s = state.value
        if (s.busy || !OneTimeCode.isComplete(s.code)) return
        run(Way.Email, onError = { e -> copy(codeError = e, code = "") }) {
            ticket = auth.verifyCode(address, s.code)
            mutable.update { it.copy(code = "") }
            onRight()
        }
    }

    fun setPassword(onSignedIn: (String) -> Unit) {
        if (state.value.busy) return
        val typed = newPassword.text.toString()
        val proof = ticket
        val wrong = Password.error(typed, address) ?: if (proof == null) "Go back and ask for a new code." else null
        mutable.update { it.copy(newPasswordError = wrong) }
        if (wrong != null || proof == null) return
        run(Way.Email, onError = { e -> copy(newPasswordError = e) }) {
            val email = address
            auth.setPassword(proof, typed)
            fingerprint.endedFor(email)
            leaveNothing()
            passwords.offer(email, typed)
            onSignedIn(email)
        }
    }

    /** For whoever signs in next on this phone. */
    private fun leaveNothing() {
        countdown?.cancel()
        ticket = null
        email.clearText()
        password.clearText()
        newPassword.clearText()
        mutable.value = SignInState()
    }

    private fun run(way: Way, onError: SignInState.(String) -> SignInState, work: suspend () -> Unit) {
        mutable.update { it.copy(working = way) }
        viewModelScope.launch {
            try { work() } catch (e: DataException) { mutable.update { it.onError(e.message) } }
            mutable.update { it.copy(working = null) }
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
