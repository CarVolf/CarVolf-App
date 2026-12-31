package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvCodeBoxes
import com.carvolf.carvolfapp.app.design.components.CvFieldError
import com.carvolf.carvolfapp.app.design.components.CvGoogleButton
import com.carvolf.carvolfapp.app.design.components.CvKeypad
import com.carvolf.carvolfapp.app.design.components.CvMobileField
import com.carvolf.carvolfapp.app.design.components.CvNote
import com.carvolf.carvolfapp.app.design.components.CvPasswordField
import com.carvolf.carvolfapp.app.design.components.CvSampleNotice
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSignInPhoto
import com.carvolf.carvolfapp.app.design.components.CvTextField
import com.carvolf.carvolfapp.app.design.components.CvTextLink
import com.carvolf.carvolfapp.app.design.components.CvTopBar
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.screenEnter
import com.carvolf.carvolfapp.app.screenExit
import com.carvolf.carvolfapp.app.ui.LegalSheet
import com.carvolf.carvolfapp.app.ui.LegalText
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.sample.SampleData
import com.carvolf.carvolfapp.shared.validation.Email
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.Password
import com.carvolf.carvolfapp.shared.validation.PersonName
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable private data object SignInRoute
/** [forgot]: a forgotten password. Otherwise a new customer's first one. The steps are the same. */
@Serializable private data class EmailRoute(val forgot: Boolean)
@Serializable private data object CodeRoute
@Serializable private data object NewPasswordRoute

/** [onSignedIn] gets the email after a sign-in that wasn't by fingerprint. */
@Composable
fun SignInFlow(onSignedIn: (String) -> Unit) {
    val vm = koinViewModel<SignInViewModel>()
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = SignInRoute, enterTransition = { screenEnter }, exitTransition = { screenExit }) {
        composable<SignInRoute> { SignInScreen(vm, onSignedIn, onEmail = { forgot -> vm.startOver(); nav.navigate(EmailRoute(forgot)) { launchSingleTop = true } }) }
        composable<EmailRoute> { entry ->
            EmailScreen(vm, entry.toRoute<EmailRoute>().forgot, onSent = { nav.navigate(CodeRoute) { launchSingleTop = true } }, onBack = back)
        }
        composable<CodeRoute> {
            // The code is used up once it was right, so Back from the new password goes to Sign In.
            CodeScreen(vm, onRight = { nav.navigate(NewPasswordRoute) { popUpTo(SignInRoute) } }, onBack = back)
        }
        composable<NewPasswordRoute> { NewPasswordScreen(vm, onSignedIn, onBack = { vm.startOver(); back() }) }
    }
}

/** Keeps what it is on above the keyboard while typing. */
@Composable
private fun Modifier.aboveKeyboard(): Modifier {
    val form = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(form) { snapshotFlow { ime.getBottom(density) }.collectLatest { if (it > 0) form.bringIntoView() } }
    return bringIntoViewRequester(form)
}

@Composable
private fun EmailField(vm: SignInViewModel, error: String?, hasNext: Boolean, onDone: () -> Unit) = CvTextField(
    "Email", vm.email, placeholder = "name@example.com", error = error, inputTransformation = InputTransformation.maxLengthTrim(Email.MAX_LENGTH),
    capitalization = KeyboardCapitalization.None, autoCorrect = false, keyboardType = KeyboardType.Email, hasNext = hasNext,
    autofill = ContentType.Username + ContentType.EmailAddress, onDone = onDone,
)

@Composable
private fun SignInScreen(vm: SignInViewModel, onSignedIn: (String) -> Unit, onEmail: (forgot: Boolean) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val fingerprintFor by vm.fingerprintFor.collectAsStateWithLifecycle()
    val environment = koinInject<AppEnvironment>()
    val google = if (environment.sampleData) SampleGoogleSignIn else LocalGoogleSignIn.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val autofill = LocalAutofillManager.current
    var legal by rememberSaveable { mutableStateOf<LegalText?>(null) }
    // PasswordSaver asks about saving it, so Android's autofill must not ask as well.
    // Only the keyboard goes: letting go of the field can move the cursor to Email, which opens the keyboard again.
    val signIn = { keyboard?.hide(); autofill?.cancel(); vm.signIn(onSignedIn) }
    CvScreen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            CvSignInPhoto(Modifier.statusBarsPadding())
            Column(Modifier.padding(horizontal = CvSpacing.page).padding(top = CvSpacing.xxl, bottom = CvSpacing.xxl).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                Column(verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                    Text("Sign In", style = CvType.hero, color = CvColors.ink, modifier = Modifier.semantics { heading() })
                    Text("Book your car's next service", style = CvType.body, color = CvColors.textSecondary)
                }
                Column(Modifier.aboveKeyboard(), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                    EmailField(vm, state.emailError, hasNext = true, onDone = {})
                    Column {
                        CvPasswordField("Password", vm.password, signIn, error = state.passwordError)
                        CvTextLink("Forgot Password?", { onEmail(true) }, Modifier.align(Alignment.End))
                    }
                    CvButton("Sign In", signIn, loading = state.working == SignInState.Way.Email)
                }
                if (fingerprintFor != null) {
                    CvButton("Sign In with Fingerprint", { focus.clearFocus(); vm.signInWithFingerprint() }, kind = ButtonKind.Outline, icon = CvIcons.Fingerprint, loading = state.working == SignInState.Way.Fingerprint)
                }
                if (google != null) {
                    Text("or", style = CvType.note, color = CvColors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    CvGoogleButton({ focus.clearFocus(); vm.signInWithGoogle(google, onSignedIn) }, loading = state.working == SignInState.Way.Google)
                }
                state.otherError?.let { CvFieldError(it) }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
                    Text("New to CarVolf, or no password yet?", style = CvType.body, color = CvColors.textSecondary)
                    CvTextLink("Create Account", { onEmail(false) })
                }
                ConsentText { legal = it }
                if (environment.sampleData) {
                    CvSampleNotice("Sample data. ${SampleData.RETURNING_EMAIL} with the password ${SampleData.RETURNING_PASSWORD} signs in with a car and appointments. Google signs in a made-up new customer. If your phone offers to save a password, it is a real offer: choose no.")
                }
            }
        }
    }
    legal?.let { LegalSheet(it) { legal = null } }
}

@Composable
private fun EmailScreen(vm: SignInViewModel, forgot: Boolean, onSent: () -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val environment = koinInject<AppEnvironment>()
    val focus = LocalFocusManager.current
    var legal by rememberSaveable { mutableStateOf<LegalText?>(null) }
    val send = { focus.clearFocus(); vm.sendCode(onSent) }
    CvScreen(topBar = { CvTopBar("", onBack) }) {
        CvScroll {
            Text(if (forgot) "Forgot Password" else "Create Account", style = CvType.hero, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.lg).semantics { heading() })
            Text(
                if (forgot) "Enter your email. We'll send a 6-digit code to set a new password." else "Enter your email. We'll send a 6-digit code to check it's yours, then you choose a password.",
                style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(top = CvSpacing.xs),
            )
            Column(Modifier.padding(top = CvSpacing.xxl).aboveKeyboard(), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                EmailField(vm, state.emailError, hasNext = false, onDone = send)
                CvButton("Send Code", send, loading = state.busy)
            }
            if (!forgot) Box(Modifier.padding(top = CvSpacing.lg)) { ConsentText { legal = it } }
            if (environment.sampleData) {
                CvSampleNotice("Sample data. No email is sent. Any 6-digit code works, except ${SampleData.WRONG_CODE}, which shows a wrong code.", Modifier.padding(top = CvSpacing.lg))
            }
        }
    }
    legal?.let { LegalSheet(it) { legal = null } }
}

@Composable
private fun ConsentText(onOpen: (LegalText) -> Unit) {
    val strong = TextLinkStyles(CvType.bodyStrong.toSpanStyle().copy(color = CvColors.accent, fontSize = CvType.note.fontSize))
    val text = remember(strong) {
        buildAnnotatedString {
            append("By continuing you agree to the ")
            withLink(LinkAnnotation.Clickable("terms", strong) { onOpen(LegalText.Terms) }) { append("Terms") }
            append(" and ")
            withLink(LinkAnnotation.Clickable("privacy", strong) { onOpen(LegalText.Privacy) }) { append("Privacy Policy") }
            append(".")
        }
    }
    Text(text, style = CvType.note, color = CvColors.textMuted, modifier = Modifier.padding(horizontal = CvSpacing.noteInset))
}

@Composable
private fun CodeScreen(vm: SignInViewModel, onRight: () -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    CvScreen(
        topBar = { CvTopBar("", onBack) },
        bottomBar = { CvKeypad(vm::type, vm::delete, Modifier.background(CvColors.keypad).navigationBarsPadding()) },
    ) {
        CvScroll {
            Text("Enter the 6-digit code", style = CvType.hero, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.lg).semantics { heading() })
            // An email can be long, so the link goes below it.
            Text("Sent to ${Email.normalise(vm.email.text.toString())}. If it isn't in your inbox, check spam.", style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(top = CvSpacing.xs))
            CvTextLink("Change Email", onBack)
            CvCodeBoxes(state.code, Modifier.padding(top = CvSpacing.sm), error = state.codeError != null)
            state.codeError?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.sm)) }
            CvButton("Verify", { vm.verify(onRight) }, Modifier.padding(top = CvSpacing.xl), enabled = OneTimeCode.isComplete(state.code), loading = state.busy)
            Column(Modifier.fillMaxWidth().padding(top = CvSpacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.resendIn > 0) {
                    Text("Send a new code in 0:${state.resendIn.toString().padStart(2, '0')}", style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(CvSpacing.md))
                } else {
                    CvTextLink("Send New Code", vm::resend)
                }
            }
        }
    }
}

@Composable
private fun NewPasswordScreen(vm: SignInViewModel, onSignedIn: (String) -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val autofill = LocalAutofillManager.current
    val save = { keyboard?.hide(); autofill?.cancel(); vm.setPassword(onSignedIn) }
    CvScreen(topBar = { CvTopBar("", onBack) }) {
        CvScroll {
            Text("Set Your Password", style = CvType.hero, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.lg).semantics { heading() })
            Text(
                "For ${Email.normalise(vm.email.text.toString())}. If you already had a password, this replaces it and signs you out on your other phones.",
                style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(top = CvSpacing.xs),
            )
            Column(Modifier.padding(top = CvSpacing.xxl).aboveKeyboard(), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                CvPasswordField("New Password", vm.newPassword, save, error = state.newPasswordError, new = true)
                CvNote("At least ${Password.MIN_LENGTH} characters. Don't reuse one from another app.")
                CvButton("Save and Sign In", save, loading = state.busy)
            }
        }
    }
}

/** Your Details: after the code for a new customer ([onBack] null: there is nothing to go back to), or from Account. */
@Composable
fun DetailsScreen(onBack: (() -> Unit)?, onDone: () -> Unit) {
    val vm = koinViewModel<DetailsViewModel>()
    val focus = LocalFocusManager.current
    val state by vm.state.collectAsStateWithLifecycle()
    CvScreen(
        topBar = if (onBack == null) null else ({ CvTopBar("Your Details", onBack) }),
        bottomBar = { CvActionBar { CvButton(if (onBack == null) "Continue" else "Save", { vm.save(onDone) }, loading = state.busy) } },
    ) {
        CvScroll(if (onBack == null) Modifier.statusBarsPadding() else Modifier) {
            if (onBack == null) {
                Text("Your Details", style = CvType.hero, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.huge).semantics { heading() })
                Text("Garages see your name and call this number when you book.", style = CvType.body, color = CvColors.textMuted, modifier = Modifier.padding(top = CvSpacing.xs))
            }
            CvTextField(
                "Your Name", vm.name, Modifier.padding(top = CvSpacing.xxl), placeholder = "First and last name", error = state.nameError,
                capitalization = KeyboardCapitalization.Words, autoCorrect = false, inputTransformation = InputTransformation.maxLengthTrim(PersonName.MAX_LENGTH), hasNext = true,
            )
            CvMobileField("Mobile Number", vm.mobile, onDone = { focus.clearFocus(); vm.save(onDone) }, Modifier.padding(top = CvSpacing.field), error = state.mobileError)
            if (onBack == null) {
                CvCheckRow(Consent.TEXT, state.agreed, vm::agree, Modifier.padding(top = CvSpacing.lg))
                state.consentError?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.sm)) }
            }
            state.error?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.lg)) }
        }
    }
}
