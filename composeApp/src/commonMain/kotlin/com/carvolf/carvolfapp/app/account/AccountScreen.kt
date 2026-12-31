package com.carvolf.carvolfapp.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvConfirmSheet
import com.carvolf.carvolfapp.app.design.components.CvDivider
import com.carvolf.carvolfapp.app.design.components.CvIconButton
import com.carvolf.carvolfapp.app.design.components.CvInitials
import com.carvolf.carvolfapp.app.design.components.CvMenuRow
import com.carvolf.carvolfapp.app.design.components.CvNote
import com.carvolf.carvolfapp.app.design.components.CvSampleNotice
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.CvTabTitle
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.LegalSheet
import com.carvolf.carvolfapp.app.ui.LegalText
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.validation.Mobile
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Nothing to load: the session already has the customer. */
class AccountViewModel(private val auth: AuthRepository) : LoadViewModel<Unit>() {
    override suspend fun load() = Unit
    fun signOut() = act { auth.signOut() }
    fun deleteAccount() = act { auth.deleteAccount() }
}

private enum class Leaving { SignOut, Delete }

@Composable
fun AccountScreen(customer: Customer, onEditDetails: () -> Unit, onVehicles: () -> Unit, bottomBar: @Composable () -> Unit) {
    val vm = koinViewModel<AccountViewModel>()
    val action by vm.action.collectAsStateWithLifecycle()
    val environment = koinInject<AppEnvironment>()
    var leaving by rememberSaveable { mutableStateOf<Leaving?>(null) }
    var legal by rememberSaveable { mutableStateOf<LegalText?>(null) }
    CvScreen(bottomBar = bottomBar) {
        CvTabTitle("Account", Modifier.statusBarsPadding())
        CvScroll {
            CvCard {
                Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    CvInitials(customer.name)
                    Column(Modifier.weight(1f)) {
                        Text(customer.name, style = CvType.item, color = CvColors.ink)
                        Text("+91 ${Mobile.display(customer.mobile)}", style = CvType.body, color = CvColors.textSecondary)
                    }
                    CvIconButton(CvIcons.Pencil, "Edit your details", onEditDetails, outlined = true)
                }
            }
            CvCard(Modifier.padding(top = CvSpacing.stack), rows = true) {
                CvMenuRow("Your Vehicles", onVehicles, icon = CvIcons.Car)
                CvDivider()
                CvMenuRow("Terms", { legal = LegalText.Terms }, icon = CvIcons.Info)
                CvDivider()
                CvMenuRow("Privacy Policy", { legal = LegalText.Privacy }, icon = CvIcons.Info)
            }
            CvCard(Modifier.padding(top = CvSpacing.stack), rows = true) {
                CvMenuRow("Sign Out", { leaving = Leaving.SignOut }, icon = CvIcons.LogOut, chevron = false)
                CvDivider()
                CvMenuRow("Delete Account", { vm.clearAction(); leaving = Leaving.Delete }, icon = CvIcons.Trash, danger = true, chevron = false)
            }
            if (environment.sampleData) SampleControls()
            if (environment.version.isNotEmpty()) CvNote("Version ${environment.version}", Modifier.padding(top = CvSpacing.lg))
        }
    }
    legal?.let { LegalSheet(it) { legal = null } }
    when (leaving) {
        Leaving.SignOut -> CvConfirmSheet(
            "Sign out?", "You will need a new code to sign in again.", "Sign Out", vm::signOut, { leaving = null }, action.busy, action.error, "Stay Signed In",
        )
        Leaving.Delete -> CvConfirmSheet(
            "Delete your account?",
            "Your name, mobile number and vehicles are removed from CarVolf. Garages keep the invoices and job records they already have. This cannot be undone.",
            "Delete Account", vm::deleteAccount, { leaving = null; vm.clearAction() }, action.busy, action.error, "Keep Account",
        )
        null -> Unit
    }
}

/** Debug builds only. */
@Composable
private fun SampleControls() {
    val backend = koinInject<SampleBackend>()
    val failing by backend.failing.collectAsStateWithLifecycle()
    CvSectionTitle("Sample Data")
    CvSampleNotice("This build uses sample data. Nothing is sent anywhere, and everything is reset when the app closes.")
    CvCard(Modifier.padding(top = CvSpacing.stack), rows = true) { CvCheckRow("Make loading fail", failing, { backend.failing.value = it }) }
}
