package com.carvolf.carvolfapp.app.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvCheckRow
import com.carvolf.carvolfapp.app.design.components.CvChip
import com.carvolf.carvolfapp.app.design.components.CvDay
import com.carvolf.carvolfapp.app.design.components.CvDivider
import com.carvolf.carvolfapp.app.design.components.CvFieldError
import com.carvolf.carvolfapp.app.design.components.CvInlineError
import com.carvolf.carvolfapp.app.design.components.CvMessage
import com.carvolf.carvolfapp.app.design.components.CvNote
import com.carvolf.carvolfapp.app.design.components.CvPlate
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.CvSheet
import com.carvolf.carvolfapp.app.design.components.CvSummaryCard
import com.carvolf.carvolfapp.app.design.components.CvTextField
import com.carvolf.carvolfapp.app.design.components.CvTopBar
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvStroke
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.Load
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.format.formatTime
import com.carvolf.carvolfapp.shared.format.indiaNow
import com.carvolf.carvolfapp.shared.model.BookingTimes
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.validation.Problem
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Clock

data class BookData(val garage: Garage, val vehicles: List<Vehicle>, val days: List<LocalDate>)

data class BookForm(
    val vehicleId: String? = null,
    val serviceIds: Set<String> = emptySet(),
    val day: LocalDate? = null,
    val time: LocalTime? = null,
    /** Errors show from the first Send on. */
    val checked: Boolean = false,
) {
    fun workError(garage: Garage, problem: String): String? = when {
        garage.hasServiceList -> if (serviceIds.isEmpty()) "Choose at least one service." else null
        else -> Problem.error(problem)
    }
    val dayError get() = if (day == null) "Choose a day." else null
    val timeError get() = if (time == null) "Choose a time." else null
}

class BookViewModel(
    private val garageId: String,
    private val garages: GarageRepository,
    private val vehicles: VehicleRepository,
    private val appointments: AppointmentRepository,
    private val clock: Clock,
) : LoadViewModel<BookData>() {
    private val mutableForm = MutableStateFlow(BookForm())
    val form: StateFlow<BookForm> = mutableForm.asStateFlow()
    val problem = TextFieldState()

    override suspend fun load(): BookData = coroutineScope {
        val garage = async { garages.garage(garageId) }
        val cars = async { vehicles.vehicles() }
        BookData(garage.await(), cars.await(), BookingTimes.days(clock.indiaNow().date))
    }

    fun edit(change: BookForm.() -> BookForm) = mutableForm.update { it.change() }

    fun send(onSent: (String) -> Unit) {
        edit { copy(checked = true) }
        val data = value ?: return
        val f = form.value
        val vehicle = data.vehicles.firstOrNull { it.id == f.vehicleId } ?: data.vehicles.firstOrNull() ?: return
        val problem = problem.text.toString()
        if (f.workError(data.garage, problem) != null) return
        val time = LocalDateTime(f.day ?: return, f.time ?: return)
        var id = ""
        act(onDone = { onSent(id) }) {
            id = appointments.request(
                BookingRequest(garageId, vehicle.id, f.serviceIds.toList(), problem.takeUnless { data.garage.hasServiceList }, time),
            ).id
        }
    }
}

@Composable
fun BookScreen(garageId: String, onBack: () -> Unit, onAddVehicle: () -> Unit, onSent: (String) -> Unit) {
    val vm = koinViewModel<BookViewModel> { parametersOf(garageId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    val ready = (state as? Load.Ready)?.value?.vehicles?.isNotEmpty() == true
    CvScreen(
        topBar = { CvTopBar("Book Service", onBack) },
        bottomBar = {
            if (ready) CvActionBar {
                action.error?.let { CvInlineError(it) }
                CvButton("Send Request", { vm.send(onSent) }, loading = action.busy)
            }
        },
    ) {
        LoadContent(vm) { data ->
            if (data.vehicles.isEmpty()) CvMessage(CvIcons.Car, "Add Your Car First", "The garage needs to know which car you are bringing.", action = "Add Vehicle", onAction = onAddVehicle, primary = true)
            else CvScroll { BookingForm(data, form, vm.problem, vm::edit) }
        }
    }
}

@Composable
private fun BookingForm(data: BookData, form: BookForm, problem: TextFieldState, edit: (BookForm.() -> BookForm) -> Unit) {
    val garage = data.garage
    val vehicle = data.vehicles.firstOrNull { it.id == form.vehicleId } ?: data.vehicles.first()
    var choosing by rememberSaveable { mutableStateOf(false) }

    CvSummaryCard(Modifier.padding(top = CvSpacing.xs), onClick = if (data.vehicles.size > 1) ({ choosing = true }) else null) {
        VehicleLine(vehicle, "${garage.name},\n${garage.area}")
        if (data.vehicles.size > 1) Text("Change Vehicle", style = CvType.bodyStrong, color = CvColors.accent, modifier = Modifier.padding(top = CvSpacing.sm))
    }

    val workError = if (form.checked) form.workError(garage, problem.text.toString()) else null
    if (garage.hasServiceList) {
        CvSectionTitle("What does it need?")
        CvCard(rows = true) {
            garage.services.forEachIndexed { i, service ->
                if (i > 0) CvDivider()
                CvCheckRow(service.name, service.id in form.serviceIds, { on -> edit { copy(serviceIds = if (on) serviceIds + service.id else serviceIds - service.id) } })
            }
        }
        workError?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.sm)) }
    } else {
        CvTextField(
            "What is the problem?", problem, Modifier.padding(top = CvSpacing.section),
            placeholder = "What happens, and when. For example, the clutch slips on hills.", error = workError, lines = 4,
            inputTransformation = InputTransformation.maxLengthTrim(Problem.MAX_LENGTH),
        )
    }

    CvSectionTitle("Day")
    BoxWithConstraints {
        // Five days fit the width, as designed; the rest scroll in.
        // A hair less, so rounding to pixels never clips the fifth.
        val width = (maxWidth - CvSpacing.sm * (VISIBLE_DAYS - 1)) / VISIBLE_DAYS - CvStroke.thin
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            items(data.days) { day -> CvDay(day, day == form.day, garage.hours.isOpenOn(day), { edit { copy(day = day) } }, Modifier.width(width)) }
        }
    }
    if (form.checked) form.dayError?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.sm)) }

    CvSectionTitle("Preferred Time")
    Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        BookingTimes.times(garage.hours).forEach { time ->
            CvChip(formatTime(time), time == form.time, { edit { copy(time = time) } }, Modifier.weight(1f), large = true)
        }
    }
    if (form.checked) form.timeError?.let { CvFieldError(it, Modifier.padding(top = CvSpacing.sm)) }

    CvNote("The garage will see your name, mobile number and this car, then confirm the time.", Modifier.padding(top = CvSpacing.md))

    if (choosing) CvSheet("Choose Vehicle", { choosing = false }) {
        data.vehicles.forEach { car -> CvCard(onClick = { edit { copy(vehicleId = car.id) }; choosing = false }) { VehicleLine(car, car.summary) } }
    }
}

private const val VISIBLE_DAYS = 5

/** A car and its plate on one line, with something about it underneath the name. */
@Composable
fun VehicleLine(vehicle: Vehicle, detail: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(vehicle.name, style = CvType.item, color = CvColors.ink)
            Text(detail, style = CvType.body, color = CvColors.textSecondary)
        }
        CvPlate(vehicle.registration)
    }
}
