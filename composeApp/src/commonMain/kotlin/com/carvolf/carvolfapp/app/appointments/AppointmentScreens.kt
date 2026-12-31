package com.carvolf.carvolfapp.app.appointments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.carvolf.carvolfapp.app.booking.VehicleLine
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvIconImage
import com.carvolf.carvolfapp.app.design.components.CvIconTile
import com.carvolf.carvolfapp.app.design.components.CvInfoRow
import com.carvolf.carvolfapp.app.design.components.CvSectionCard
import com.carvolf.carvolfapp.app.design.components.CvSummaryCard
import com.carvolf.carvolfapp.app.design.components.CvTabs
import com.carvolf.carvolfapp.app.design.components.CvTag
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvDivider
import com.carvolf.carvolfapp.app.design.components.CvInlineError
import com.carvolf.carvolfapp.app.design.components.CvMessage
import com.carvolf.carvolfapp.app.design.components.CvSampleNotice
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSelectField
import com.carvolf.carvolfapp.app.design.components.CvSheet
import com.carvolf.carvolfapp.app.design.components.CvStatusBadge
import com.carvolf.carvolfapp.app.design.components.CvTabTitle
import com.carvolf.carvolfapp.app.design.components.CvTimeline
import com.carvolf.carvolfapp.app.design.components.CvTopBar
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvIcon
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.Load
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.app.ui.rememberLinks
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.format.formatDate
import com.carvolf.carvolfapp.shared.format.formatDayTime
import com.carvolf.carvolfapp.shared.format.formatTime
import com.carvolf.carvolfapp.shared.format.formatWeekdayTime
import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.garageUpdates
import com.carvolf.carvolfapp.shared.model.past
import com.carvolf.carvolfapp.shared.model.timeline
import com.carvolf.carvolfapp.shared.model.upcoming
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.validation.Registration
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

class AppointmentsViewModel(private val repository: AppointmentRepository) : LoadViewModel<List<Appointment>>() {
    override suspend fun load() = repository.appointments()
}

private enum class Period(val label: String) { Upcoming("Upcoming"), Past("Past") }

@Composable
fun AppointmentsScreen(onAppointment: (String) -> Unit, onFindGarage: () -> Unit, bottomBar: @Composable () -> Unit) {
    val vm = koinViewModel<AppointmentsViewModel>()
    var period by rememberSaveable { mutableStateOf(Period.Upcoming) }
    CvScreen(bottomBar = bottomBar) {
        CvTabTitle("Appointments", Modifier.statusBarsPadding())
        CvTabs(Period.entries, period, { period = it }, { it.label }, Modifier.padding(horizontal = CvSpacing.page).padding(bottom = CvSpacing.lg))
        LoadContent(vm) { all ->
            val shown = if (period == Period.Upcoming) all.upcoming() else all.past()
            CvScroll {
                if (shown.isEmpty()) {
                    if (period == Period.Upcoming) CvMessage(CvIcons.CalendarDays, "No Upcoming Appointments", "Choose a garage to book a service.", action = "Find a Garage", onAction = onFindGarage, primary = true)
                    else CvMessage(CvIcons.CalendarDays, "No Past Appointments", "Finished and cancelled appointments will be here.")
                }
                Column(verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
                    shown.forEach { a -> AppointmentCard(a) { onAppointment(a.id) } }
                }
            }
        }
    }
}

/** An appointment in a list. The whole card opens it. */
@Composable
private fun AppointmentCard(appointment: Appointment, onClick: () -> Unit) {
    val time = appointment.time
    CvCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CvTag(Registration.display(appointment.vehicle.registration))
            CvStatusBadge(appointment.status)
        }
        CvDivider(Modifier.padding(vertical = CvSpacing.md))
        Text(appointment.vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
        Text(appointment.work, style = CvType.body, color = CvColors.textSecondary)
        CvDivider(Modifier.padding(vertical = CvSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            Text(appointment.garage.name, style = CvType.note, color = CvColors.textSecondary, modifier = Modifier.weight(1f))
            Text("${formatDate(time.date)}, ${formatTime(time.time)}", style = CvType.note, color = CvColors.ink)
        }
    }
}

class AppointmentViewModel(private val id: String, private val repository: AppointmentRepository) : LoadViewModel<Appointment>() {
    override suspend fun load() = repository.appointment(id)
    fun cancel(reason: CancelReason, onDone: () -> Unit) = act(onDone) { show(repository.cancel(id, reason)) }
}

@Composable
fun AppointmentScreen(id: String, onBack: () -> Unit, onBookAgain: (String) -> Unit) {
    val vm = koinViewModel<AppointmentViewModel> { parametersOf(id) }
    val action by vm.action.collectAsStateWithLifecycle()
    val environment = koinInject<AppEnvironment>()
    var cancelling by rememberSaveable { mutableStateOf(false) }
    val state by vm.state.collectAsStateWithLifecycle()
    val shown = (state as? Load.Ready)?.value
    CvScreen(
        topBar = { CvTopBar("Appointment", onBack) },
        bottomBar = { if (shown != null) Actions(shown, onCancel = { vm.clearAction(); cancelling = true }, onBookAgain = { onBookAgain(shown.garage.id) }) },
    ) {
        LoadContent(vm, poll = { it.status.isActive }) { a ->
            CvScroll {
                Column(Modifier.padding(top = CvSpacing.xs), verticalArrangement = Arrangement.spacedBy(CvSpacing.lg)) {
                    TimeHeader(a)
                    CvSectionCard("Progress") { CvTimeline(a.timeline()) }
                    CvSectionCard("Garage") { CvInfoRow(CvIcons.Store, a.garage.name, a.garage.address) }
                    CvSectionCard("Vehicle") { VehicleLine(a.vehicle, detail = null) }
                    CvSectionCard(if (a.services.isEmpty()) "Problem" else "Services") {
                        a.problem?.let { Text(it, style = CvType.body, color = CvColors.ink) }
                        a.services.forEach { service ->
                            Row(Modifier.padding(vertical = CvSpacing.xs), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                CvIconImage(CvIcons.Check, Modifier.size(CvIcon.sm), CvColors.open)
                                Text(service, style = CvType.body, color = CvColors.ink)
                            }
                        }
                    }
                }
                if (environment.sampleData && a.status.isActive) SampleGarage(a, vm::refresh)
            }
            if (cancelling) CancelSheet(a, action.busy, action.error, { reason -> vm.cancel(reason) { cancelling = false } }, { cancelling = false; vm.clearAction() })
        }
    }
}

/** While it is ahead: call, find or cancel. Afterwards: book again. */
@Composable
private fun Actions(a: Appointment, onCancel: () -> Unit, onBookAgain: () -> Unit) {
    val links = rememberLinks()
    val call = { links.call(a.garage.phone) }
    val directions = { links.directions(placeLine(a.garage.name, a.garage.address)) }
    CvActionBar {
        // Garages don't always give a number.
        val canCall = a.garage.phone.isNotBlank()
        if (!a.status.isActive) CvButton("Book Again", onBookAgain) else if (canCall) CvButton("Call Garage", call, icon = CvIcons.Phone)
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            if (!a.status.isActive && canCall) CvButton("Call", call, Modifier.weight(1f), ButtonKind.Outline, CvIcons.Phone)
            CvButton("Directions", directions, Modifier.weight(1f), ButtonKind.Outline, CvIcons.Navigation)
            if (a.status.canCancel) CvButton("Cancel", onCancel, Modifier.weight(1f), ButtonKind.Outline)
        }
    }
}

@Composable
private fun TimeHeader(a: Appointment) {
    val label = when (a.status) {
        AppointmentStatus.Requested -> "Requested for"
        AppointmentStatus.Confirmed -> "Confirmed for"
        AppointmentStatus.CheckedIn -> "Checked in. Booked for"
        AppointmentStatus.Declined -> "Declined. You asked for"
        AppointmentStatus.Cancelled -> if (a.confirmedAt == null) "Cancelled. You asked for" else "Cancelled. Booked for"
        AppointmentStatus.NoShow -> "Missed. Booked for"
    }
    CvSummaryCard {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            CvIconTile(CvIcons.CalendarDays)
            Column(Modifier.weight(1f)) {
                Text(label, style = CvType.body, color = CvColors.textSecondary)
                Text(formatWeekdayTime(a.time), style = CvType.headline, color = CvColors.ink)
            }
        }
        if (a.timeChanged) Text("The garage changed the time. You asked for ${formatDayTime(a.requestedFor)}.", style = CvType.bodyStrong, color = CvColors.ink, modifier = Modifier.padding(top = CvSpacing.sm))
    }
}

@Composable
private fun CancelSheet(a: Appointment, busy: Boolean, error: String?, onCancel: (CancelReason) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf<CancelReason?>(null) }
    var checked by rememberSaveable { mutableStateOf(false) }
    CvSheet("Cancel this appointment?", onDismiss) {
        Text("${a.garage.name} will see that you cancelled. This cannot be undone.", style = CvType.body, color = CvColors.textSecondary)
        CvSelectField("Reason", CancelReason.entries, reason, { reason = it }, { it.label }, placeholder = "Choose a reason", error = if (checked && reason == null) "Choose a reason." else null)
        error?.let { CvInlineError(it) }
        CvButton("Cancel Appointment", { checked = true; reason?.let(onCancel) }, kind = ButtonKind.Danger, loading = busy)
        CvButton("Keep Appointment", onDismiss, kind = ButtonKind.Outline)
    }
}

/** Debug builds only: plays the garage's part, so every status can be seen. */
@Composable
private fun SampleGarage(a: Appointment, onChanged: () -> Unit) {
    val backend = koinInject<SampleBackend>()
    fun respond(status: AppointmentStatus, time: LocalDateTime? = null) {
        // Refused when a quick second tap finds it already answered: the reload shows where it stands.
        try { backend.garageResponds(a.id, status, time) } catch (_: DataException) { }
        onChanged()
    }
    Column(Modifier.padding(top = CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        CvSampleNotice("Sample data. No garage gets this request; answer for it here.")
        if (a.status == AppointmentStatus.Requested) {
            CvButton("Garage Confirms", { respond(AppointmentStatus.Confirmed) }, kind = ButtonKind.Outline)
            CvButton("Garage Confirms 4:00 pm", { respond(AppointmentStatus.Confirmed, LocalDateTime(a.requestedFor.date, LocalTime(16, 0))) }, kind = ButtonKind.Outline)
            CvButton("Garage Declines", { respond(AppointmentStatus.Declined) }, kind = ButtonKind.Outline)
        } else {
            CvButton("Garage Checks In the Car", { respond(AppointmentStatus.CheckedIn) }, kind = ButtonKind.Outline)
            CvButton("Car Not Brought In", { respond(AppointmentStatus.NoShow) }, kind = ButtonKind.Outline)
            CvButton("Garage Cancels", { respond(AppointmentStatus.Cancelled) }, kind = ButtonKind.Outline)
        }
    }
}

/** What garages did with the customer's requests. */
@Composable
fun NotificationsScreen(onBack: () -> Unit, onAppointment: (String) -> Unit) {
    val vm = koinViewModel<AppointmentsViewModel>()
    CvScreen(topBar = { CvTopBar("Notifications", onBack) }) {
        LoadContent(vm) { appointments ->
            val updates = appointments.garageUpdates()
            CvScroll {
                if (updates.isEmpty()) CvMessage(CvIcons.Bell, "No Notifications", "You will see here when a garage answers your request.")
                Column(Modifier.padding(top = CvSpacing.xs), verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
                    updates.forEach { u ->
                        CvCard(onClick = { onAppointment(u.appointmentId) }) {
                            Text(u.title, style = CvType.item, color = CvColors.ink)
                            Text(u.detail, style = CvType.body, color = CvColors.textSecondary)
                            Text("${formatDate(u.at.date)}, ${formatTime(u.at.time)}", style = CvType.note, color = CvColors.textMuted, modifier = Modifier.padding(top = CvSpacing.xs))
                        }
                    }
                }
            }
        }
    }
}
