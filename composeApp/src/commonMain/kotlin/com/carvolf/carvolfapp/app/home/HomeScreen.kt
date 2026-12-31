package com.carvolf.carvolfapp.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.BrandLogo
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvDivider
import com.carvolf.carvolfapp.app.design.components.CvIconButton
import com.carvolf.carvolfapp.app.design.components.CvIconImage
import com.carvolf.carvolfapp.app.design.components.CvIconTile
import com.carvolf.carvolfapp.app.design.components.CvInitials
import com.carvolf.carvolfapp.app.design.components.CvPlate
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.CvStatusBadge
import com.carvolf.carvolfapp.app.design.components.CvTag
import com.carvolf.carvolfapp.app.design.components.PlateSize
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvRadius
import com.carvolf.carvolfapp.app.design.tokens.CvSize
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.app.ui.rememberLinks
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.format.formatDaysAhead
import com.carvolf.carvolfapp.shared.format.formatWeekdayTime
import com.carvolf.carvolfapp.shared.format.indiaNow
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.model.upcoming
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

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
                Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = CvSize.topBar).padding(horizontal = CvSpacing.page),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BrandLogo()
                CvIconButton(CvIcons.Bell, "Notifications", onNotifications, outlined = true)
            }
            Column(Modifier.padding(horizontal = CvSpacing.page).padding(top = CvSpacing.sm)) {
                Text("Hello, ${name.substringBefore(' ')}", style = CvType.hero, color = CvColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                Text("Book your car's next service and follow it here.", style = CvType.body, color = CvColors.textSecondary)
            }
            LoadContent(vm) { data ->
                Column(Modifier.padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.xxl)) {
                    CvSectionTitle("Upcoming Service")
                    when {
                        data.vehicle == null -> NoVehicle(onAddVehicle)
                        data.next == null -> NothingBooked { onBook(data.garage?.id) }
                        else -> UpcomingCard(data.next) { onAppointment(data.next.id) }
                    }
                    CvSectionTitle("Quick Actions")
                    Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                        Shortcut("Book Service", CvIcons.Plus, CvColors.tileBlue, Modifier.weight(1f)) { onBook(data.garage?.id) }
                        Shortcut("Vehicles", CvIcons.Car, CvColors.tileGreen, Modifier.weight(1f), onVehicles)
                        Shortcut("Garages", CvIcons.Store, CvColors.tileOrange, Modifier.weight(1f)) { onBook(null) }
                    }
                    if (data.vehicle != null) {
                        CvSectionTitle("Your Vehicle")
                        VehicleCard(data.vehicle, onVehicles)
                    }
                    if (data.garage != null) {
                        CvSectionTitle("Your Garage")
                        GarageCard(data.garage) { onGarage(data.garage.id) }
                    }
                }
            }
        }
    }
}

/** The next appointment: what, when, where, and how to get there. The whole card opens it. */
@Composable
private fun UpcomingCard(appointment: Appointment, onClick: () -> Unit) {
    val links = rememberLinks()
    val today = koinInject<Clock>().indiaNow().date
    CvCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            CvIconTile(CvIcons.Toolbox, dark = true)
            Column(Modifier.weight(1f)) {
                Text(appointment.vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
                Text(formatWeekdayTime(appointment.time), style = CvType.body, color = CvColors.textSecondary)
            }
            formatDaysAhead(appointment.time.date, today)?.let { CvTag(it, tone = CvColors.warning) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = CvSpacing.md).background(CvColors.muted, CvRadius.tile).padding(CvSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalAlignment = Alignment.CenterVertically,
        ) {
            CvIconImage(CvIcons.MapPin, Modifier.size(CvIcon.sm), CvColors.accent)
            Text(appointment.garage.place, style = CvType.body, color = CvColors.ink)
        }
        CvDivider(Modifier.padding(vertical = CvSpacing.md))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            CvStatusBadge(appointment.status)
            if (appointment.services.isEmpty()) CvTag(appointment.work) else appointment.services.forEach { CvTag(it) }
        }
        Row(Modifier.padding(top = CvSpacing.md), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            if (appointment.garage.phone.isNotBlank()) CvButton("Call", { links.call(appointment.garage.phone) }, Modifier.weight(1f), ButtonKind.Outline, CvIcons.Phone)
            CvButton("Directions", { links.directions(placeLine(appointment.garage.name, appointment.garage.address)) }, Modifier.weight(1f), icon = CvIcons.Navigation)
        }
    }
}

@Composable
private fun NothingBooked(onBook: () -> Unit) {
    CvCard {
        Text("No appointment booked", style = CvType.cardTitle, color = CvColors.ink)
        Text("Choose a day and time, and the garage will confirm it.", style = CvType.body, color = CvColors.textSecondary)
        CvButton("Book Service", onBook, Modifier.padding(top = CvSpacing.lg))
    }
}

/** A coloured block that goes somewhere. */
@Composable
private fun Shortcut(text: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CvRadius.block, color = color, modifier = modifier.semantics { role = Role.Button }) {
        Column(
            Modifier.heightIn(min = CvSize.shortcut).padding(CvSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CvSpacing.sm, Alignment.CenterVertically),
        ) {
            CvIconImage(icon, Modifier.size(CvIcon.shortcut), CvColors.onInk)
            Text(text, style = CvType.label, color = CvColors.onInk, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun VehicleCard(vehicle: Vehicle, onClick: () -> Unit) {
    CvCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
                Text(vehicle.summary, style = CvType.body, color = CvColors.textSecondary)
            }
            CvIconImage(CvIcons.ChevronRight)
        }
        CvPlate(vehicle.registration, Modifier.padding(top = CvSpacing.md), PlateSize.Medium)
    }
}

@Composable
private fun NoVehicle(onAdd: () -> Unit) {
    CvCard {
        Text("Add your car to book a service", style = CvType.cardTitle, color = CvColors.ink)
        Text("You need its registration number, make and model.", style = CvType.body, color = CvColors.textSecondary)
        CvButton("Add Vehicle", onAdd, Modifier.padding(top = CvSpacing.lg), icon = CvIcons.Plus)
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
