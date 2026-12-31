package com.carvolf.carvolfapp.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.carvolfapp.app.AppEnvironment
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvAvatar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCarTile
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvConfirmSheet
import com.carvolf.carvolfapp.app.design.components.CvLabelled
import com.carvolf.carvolfapp.app.design.components.CvMenuRow
import com.carvolf.carvolfapp.app.design.components.CvNote
import com.carvolf.carvolfapp.app.design.components.CvSampleNotice
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.CvTabTitle
import com.carvolf.carvolfapp.app.design.components.CvTag
import com.carvolf.carvolfapp.app.design.components.CvTextLink
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.signin.FingerprintSetting
import com.carvolf.carvolfapp.app.ui.LegalSheet
import com.carvolf.carvolfapp.app.ui.LegalText
import com.carvolf.carvolfapp.app.ui.Load
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.data.email
import com.carvolf.carvolfapp.shared.format.formatDate
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.model.lastVisit
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.Registration
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.LocalDate
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

data class AccountData(val vehicles: List<Vehicle>, val lastVisit: LocalDate?, val garage: Garage?)

class AccountViewModel(
    private val auth: AuthRepository,
    private val vehicles: VehicleRepository,
    private val appointments: AppointmentRepository,
    private val garages: GarageRepository,
    private val fingerprint: FingerprintSignIn,
) : LoadViewModel<AccountData>() {
    override suspend fun load(): AccountData = coroutineScope {
        val cars = async { vehicles.vehicles() }
        val lastVisit = async { appointments.appointments().lastVisit() }
        val garage = async { garages.yourGarage() }
        AccountData(cars.await(), lastVisit.await(), garage.await())
    }

    fun signOut() = act { auth.signOut() }
    fun deleteAccount() = act {
        val email = auth.session.value.email
        auth.deleteAccount()
        email?.let(fingerprint::endedFor)
    }
}

private enum class Leaving { SignOut, Delete }

/**
 * The Profile tab. Only the vehicles wait for CarVolf: logging out, the legal texts and deleting the account are there
 * whether or not it answers.
 */
@Composable
fun AccountScreen(
    customer: Customer,
    onEditDetails: () -> Unit,
    onVehicles: () -> Unit,
    onAddVehicle: () -> Unit,
    onNotifications: () -> Unit,
    onGarage: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val vm = koinViewModel<AccountViewModel>()
    val action by vm.action.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val data = (state as? Load.Ready)?.value
    val environment = koinInject<AppEnvironment>()
    var leaving by rememberSaveable { mutableStateOf<Leaving?>(null) }
    var legal by rememberSaveable { mutableStateOf<LegalText?>(null) }
    CvScreen(
        bottomBar = {
            ProfileButtons(environment.version, onEditDetails) { vm.clearAction(); leaving = Leaving.SignOut }
            bottomBar()
        },
    ) {
        CvTabTitle("Profile", Modifier.statusBarsPadding())
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
            CustomerCard(customer, data, Modifier.padding(horizontal = CvSpacing.page))
            LoadContent(vm) { LinkedVehicles(it.vehicles, customer.name, onVehicles, onAddVehicle, Modifier.padding(horizontal = CvSpacing.page)) }
            Column(Modifier.padding(horizontal = CvSpacing.page), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                CvCard(rows = true) { CvMenuRow("Notifications", onNotifications, icon = CvIcons.Bell) }
                FingerprintSetting(customer.email)
                data?.garage?.let { garage ->
                    CvCard(rows = true) { CvMenuRow("Service Garage Location", { onGarage(garage.id) }, icon = CvIcons.MapPinned) }
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CvTextLink("Terms", { legal = LegalText.Terms })
                    CvTextLink("Privacy Policy", { legal = LegalText.Privacy })
                    CvTextLink("Delete Account", { vm.clearAction(); leaving = Leaving.Delete }, color = CvColors.danger)
                }
                if (environment.sampleData) SampleControls()
            }
        }
    }
    legal?.let { LegalSheet(it) { legal = null } }
    when (leaving) {
        Leaving.SignOut -> CvConfirmSheet(
            "Log out?", "You can sign in again any time. Your cars and appointments stay saved.", "Logout", vm::signOut, { leaving = null }, action.busy, action.error, "Stay Signed In",
        )
        Leaving.Delete -> CvConfirmSheet(
            "Delete your account?",
            "Your name, email, mobile number and vehicles are removed from CarVolf. Garages keep the invoices and job records they already have. This cannot be undone.",
            "Delete Account", vm::deleteAccount, { leaving = null; vm.clearAction() }, action.busy, action.error, "Keep Account",
        )
        null -> Unit
    }
}

/** Who is signed in. The vehicle count and last visit join once they are loaded. */
@Composable
private fun CustomerCard(customer: Customer, data: AccountData?, modifier: Modifier) {
    CvCard(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
            CvAvatar(customer.name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                Text(customer.name, style = CvType.cardTitle, color = CvColors.ink)
                CvLabelled("+91", Mobile.display(customer.mobile))
                CvLabelled("Email", customer.email)
                if (data != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        CvTag(if (data.vehicles.size == 1) "1 Vehicle" else "${data.vehicles.size} Vehicles")
                        data.lastVisit?.let { CvLabelled("Last Visit:", formatDate(it), style = CvType.note) }
                    }
                }
            }
        }
    }
}

/** Every car of the customer's. A tap opens Your Vehicles, where one can be removed or shown on Home. */
@Composable
private fun LinkedVehicles(vehicles: List<Vehicle>, owner: String, onVehicles: () -> Unit, onAdd: () -> Unit, modifier: Modifier) {
    CvCard(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Linked Vehicles", style = CvType.section, color = CvColors.textSecondary, modifier = Modifier.weight(1f).semantics { heading() })
            CvTextLink("Add New", onAdd)
        }
        if (vehicles.isEmpty()) Text("Add your car to book a service.", style = CvType.body, color = CvColors.textSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
            vehicles.forEach { VehicleCard(it, owner, onVehicles) }
        }
    }
}

@Composable
private fun VehicleCard(vehicle: Vehicle, owner: String, onClick: () -> Unit) {
    CvCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
            CvCarTile()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                Text(vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
                Text(Registration.display(vehicle.registration), style = CvType.bodyStrong, color = CvColors.accent)
                CvLabelled("Owner:", owner)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.xxl), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
                    vehicle.year?.let { CvLabelled("Model:", it.toString()) }
                    vehicle.fuel?.let { CvLabelled("Fuel:", it.label) }
                }
            }
        }
    }
}

/** Stays above the tabs, which keep clear of the phone's navigation bar. */
@Composable
private fun ProfileButtons(version: String, onEdit: () -> Unit, onLogout: () -> Unit) {
    Column(
        Modifier.widthIn(max = CvSize.contentMax).padding(horizontal = CvSpacing.page, vertical = CvSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CvSpacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
            CvButton("Edit Profile", onEdit, Modifier.weight(1f), ButtonKind.Outline, CvIcons.PencilLine)
            CvButton("Logout", onLogout, Modifier.weight(1f), icon = CvIcons.LogOut)
        }
        if (version.isNotEmpty()) CvNote("CarVolf app version $version")
    }
}

/** Debug builds only. */
@Composable
private fun SampleControls() {
    val backend = koinInject<SampleBackend>()
    val failing by backend.failing.collectAsStateWithLifecycle()
    Column {
        CvSectionTitle("Sample Data")
        CvSampleNotice("This build uses sample data. Nothing is sent to CarVolf, and everything is reset when the app closes.")
        CvCard(Modifier.padding(top = CvSpacing.stack), rows = true) { CvCheckRow("Make loading fail", failing, { backend.failing.value = it }) }
    }
}
