package com.carvolf.carvolfapp.app.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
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
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvCodeBoxes
import com.carvolf.carvolfapp.app.design.components.CvFieldError
import com.carvolf.carvolfapp.app.design.components.CvGoogleButton
import com.carvolf.carvolfapp.app.design.components.CvKeypad
import com.carvolf.carvolfapp.app.design.components.CvMobileField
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
import com.carvolf.carvolfapp.shared.validation.PersonName
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable private data object EmailRoute
@Serializable private data object CodeRoute

@Composable
fun SignInFlow() {
    val vm = koinViewModel<SignInViewModel>()
    val nav = rememberNavController()
    NavHost(nav, startDestination = EmailRoute, enterTransition = { screenEnter }, exitTransition = { screenExit }) {
        composable<EmailRoute> { EmailScreen(vm, onSent = { nav.navigate(CodeRoute) { launchSingleTop = true } }) }
        composable<CodeRoute> { CodeScreen(vm, onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun EmailScreen(vm: SignInViewModel, onSent: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val environment = koinInject<AppEnvironment>()
    val google = if (environment.sampleData) SampleGoogleSignIn else LocalGoogleSignIn.current
    val focus = LocalFocusManager.current
    var legal by rememberSaveable { mutableStateOf<LegalText?>(null) }
    // The keyboard would otherwise cover Send Code.
    val form = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(form) { snapshotFlow { ime.getBottom(density) }.collectLatest { if (it > 0) form.bringIntoView() } }
    val send = { focus.clearFocus(); vm.sendCode(onSent) }
    CvScreen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            CvSignInPhoto(Modifier.statusBarsPadding())
            Column(Modifier.padding(horizontal = CvSpacing.page).padding(top = CvSpacing.xxl, bottom = CvSpacing.xxl).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                Column(verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                    Text("Sign In", style = CvType.hero, color = CvColors.ink, modifier = Modifier.semantics { heading() })
                    Text("Book your car's next service", style = CvType.body, color = CvColors.textSecondary)
                }
                Column(Modifier.bringIntoViewRequester(form), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                    CvTextField(
                        "Email", vm.email, placeholder = "name@example.com", error = state.emailError, inputTransformation = InputTransformation.maxLengthTrim(Email.MAX_LENGTH),
                        capitalization = KeyboardCapitalization.None, autoCorrect = false, keyboardType = KeyboardType.Email, onDone = send,
                    )
                    CvButton("Send Code", send, loading = state.busy && !state.withGoogle)
                }
                if (google != null) {
                    Text("or", style = CvType.note, color = CvColors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    CvGoogleButton({ focus.clearFocus(); vm.signInWithGoogle(google) }, loading = state.withGoogle)
                    state.googleError?.let { CvFieldError(it) }
                }
                ConsentText { legal = it }
                if (environment.sampleData) {
                    CvSampleNotice("Sample data. No email is sent and any 6-digit code works. ${SampleData.RETURNING_EMAIL} signs in with a car and appointments; any other email is a new customer. Google is not asked: its button signs in a made-up new customer.")
                }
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
            append("We'll email you a 6-digit code. By continuing you agree to the ")
            withLink(LinkAnnotation.Clickable("terms", strong) { onOpen(LegalText.Terms) }) { append("Terms") }
            append(" and ")
            withLink(LinkAnnotation.Clickable("privacy", strong) { onOpen(LegalText.Privacy) }) { append("Privacy Policy") }
            append(".")
        }
    }
    Text(text, style = CvType.note, color = CvColors.textMuted, modifier = Modifier.padding(horizontal = CvSpacing.noteInset))
}

@Composable
private fun CodeScreen(vm: SignInViewModel, onBack: () -> Unit) {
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
            CvButton("Verify", vm::verify, Modifier.padding(top = CvSpacing.xl), enabled = OneTimeCode.isComplete(state.code), loading = state.busy)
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
