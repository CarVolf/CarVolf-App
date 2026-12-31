package com.carvolf.carvolfapp.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.carvolf.carvolfapp.app.appointments.AppointmentCard
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvIconButton
import com.carvolf.carvolfapp.app.design.components.CvIconImage
import com.carvolf.carvolfapp.app.design.components.CvInitials
import com.carvolf.carvolfapp.app.design.components.CvPlate
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.PlateSize
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.app.ui.rememberLinks
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.model.upcoming
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.koin.compose.viewmodel.koinViewModel

data class HomeData(val vehicle: Vehicle?, val next: Appointment?, val garage: Garage?)

class HomeViewModel(
    private val vehicles: VehicleRepository,
    private val appointments: AppointmentRepository,
    private val garages: GarageRepository,
) : LoadViewModel<HomeData>() {
    override suspend fun load(): HomeData = coroutineScope {
        val vehicle = async { vehicles.vehicles().firstOrNull() }
        val next = async { appointments.appointments().upcoming().firstOrNull() }
        val garage = async { garages.yourGarage() }
        HomeData(vehicle.await(), next.await(), garage.await())
    }
}

@Composable
fun HomeScreen(
    name: String,
    onNotifications: () -> Unit,
    onVehicles: () -> Unit,
    onAddVehicle: () -> Unit,
    /** With the customer's garage, or null when they have none yet. */
    onBook: (garageId: String?) -> Unit,
    onAppointment: (String) -> Unit,
    onGarage: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val vm = koinViewModel<HomeViewModel>()
    CvScreen(bottomBar = bottomBar) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().background(CvColors.primary).statusBarsPadding().padding(start = CvSpacing.page, end = CvSpacing.sm).padding(vertical = CvSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = CvType.title, color = CvColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
                CvIconButton(CvIcons.Bell, "Notifications", onNotifications)
            }
            LoadContent(vm) { data ->
                Column(Modifier.fillMaxWidth().background(CvColors.primary).padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.page)) {
                    if (data.vehicle == null) NoVehicle(onAddVehicle) else VehicleCard(data.vehicle, onVehicles)
                }
                Column(Modifier.padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.xxl)) {
                    if (data.vehicle != null) CvButton("Book Service", { onBook(data.garage?.id) }, Modifier.padding(top = CvSpacing.xxxl))
                    CvSectionTitle("Next Appointment")
                    if (data.next != null) AppointmentCard(data.next) { onAppointment(data.next.id) }
                    else CvCard { Text("No appointment booked.", style = CvType.body, color = CvColors.textSecondary) }
                    if (data.garage != null) {
                        CvSectionTitle("Your Garage")
                        GarageCard(data.garage) { onGarage(data.garage.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleCard(vehicle: Vehicle, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CvRadius.card, color = CvColors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CvSpacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
                    Text(vehicle.summary, style = CvType.body, color = CvColors.textMuted)
                }
                CvIconImage(CvIcons.ChevronRight)
            }
            CvPlate(vehicle.registration, Modifier.padding(top = CvSpacing.lg), PlateSize.Medium)
        }
    }
}

@Composable
private fun NoVehicle(onAdd: () -> Unit) {
    Surface(shape = CvRadius.card, color = CvColors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs)) {
            Text("Add your car to book a service", style = CvType.cardTitle, color = CvColors.ink)
            Text("You need its registration number, make and model.", style = CvType.body, color = CvColors.textMuted)
            CvButton("Add Vehicle", onAdd, Modifier.padding(top = CvSpacing.md), icon = CvIcons.Plus)
        }
    }
}

@Composable
private fun GarageCard(garage: Garage, onClick: () -> Unit) {
    val links = rememberLinks()
    CvCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            CvInitials(garage.name)
            Column(Modifier.weight(1f)) {
                Text(garage.name, style = CvType.item, color = CvColors.ink)
                Text(placeLine(garage.main.area, garage.main.city), style = CvType.note, color = CvColors.textSecondary)
            }
            if (garage.main.phone.isNotBlank()) CvIconButton(CvIcons.Phone, "Call ${garage.name}", { links.call(garage.main.phone) }, outlined = true)
        }
    }
}
