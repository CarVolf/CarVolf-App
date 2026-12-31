package com.carvolf.carvolfapp.app.vehicles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvConfirmSheet
import com.carvolf.carvolfapp.app.design.components.CvField
import com.carvolf.carvolfapp.app.design.components.CvHighlight
import com.carvolf.carvolfapp.app.design.components.CvInlineError
import com.carvolf.carvolfapp.app.design.components.CvMessage
import com.carvolf.carvolfapp.app.design.components.CvPlate
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSegmented
import com.carvolf.carvolfapp.app.design.components.CvSelectField
import com.carvolf.carvolfapp.app.design.components.CvTextField
import com.carvolf.carvolfapp.app.design.components.CvTextLink
import com.carvolf.carvolfapp.app.design.components.CvTopBar
import com.carvolf.carvolfapp.app.design.components.EXAMPLE_PLATE
import com.carvolf.carvolfapp.app.design.components.PlateSize
import com.carvolf.carvolfapp.app.design.components.RegistrationInput
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.model.CarCatalogue
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.validation.Registration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

class VehiclesViewModel(private val repository: VehicleRepository) : LoadViewModel<List<Vehicle>>() {
    override suspend fun load() = repository.vehicles()

    fun makeCurrent(id: String) = act { repository.makeCurrent(id); show(repository.vehicles()) }
    fun remove(id: String, onDone: () -> Unit) = act(onDone) { repository.remove(id); show(repository.vehicles()) }
}

@Composable
fun VehiclesScreen(onBack: () -> Unit, onAdd: () -> Unit) {
    val vm = koinViewModel<VehiclesViewModel>()
    val action by vm.action.collectAsStateWithLifecycle()
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    CvScreen(topBar = { CvTopBar("Your Vehicles", onBack) }, bottomBar = { CvActionBar { CvButton("Add Vehicle", onAdd, icon = CvIcons.Plus) } }) {
        LoadContent(vm, cards = 2) { vehicles ->
            CvScroll {
                if (vehicles.isEmpty()) CvMessage(CvIcons.Car, "No Vehicles", "Add your car to book a service.")
                Column(Modifier.padding(top = CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
                    if (removing == null) action.error?.let { CvInlineError(it) }
                    vehicles.forEachIndexed { i, vehicle ->
                        CvCard {
                            Text(vehicle.name, style = CvType.cardTitle, color = CvColors.ink)
                            Text(vehicle.summary, style = CvType.body, color = CvColors.textMuted)
                            CvPlate(vehicle.registration, Modifier.padding(top = CvSpacing.md), PlateSize.Medium)
                            Row(Modifier.fillMaxWidth().padding(top = CvSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                if (i == 0) Text("Shown on Home", style = CvType.body, color = CvColors.textMuted)
                                else CvTextLink("Show on Home", { vm.makeCurrent(vehicle.id) })
                                Spacer(Modifier.weight(1f))
                                CvTextLink("Remove", { vm.clearAction(); removing = vehicle.id }, color = CvColors.danger)
                            }
                        }
                    }
                }
            }
            vehicles.firstOrNull { it.id == removing }?.let { vehicle ->
                CvConfirmSheet(
                    "Remove ${vehicle.name}?", "${Registration.display(vehicle.registration)} will be removed from your account.", "Remove Vehicle",
                    onConfirm = { vm.remove(vehicle.id) { removing = null } }, onDismiss = { removing = null; vm.clearAction() },
                    loading = action.busy, error = action.error, keep = "Keep Vehicle",
                )
            }
        }
    }
}

data class AddVehicleState(
    val make: String? = null,
    val model: String? = null,
    val fuel: Fuel? = null,
    /** Errors show from the first Save on. */
    val checked: Boolean = false,
    val busy: Boolean = false,
    val failure: String? = null,
) {
    val makeError get() = if (checked && make == null) "Choose the make." else null
    val modelError get() = if (checked && make != null && model == null) "Choose the model." else null
    val fuelError get() = if (checked && fuel == null) "Choose the fuel." else null
    val isValid get() = make != null && model != null && fuel != null
}

class AddVehicleViewModel(private val repository: VehicleRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AddVehicleState())
    val state: StateFlow<AddVehicleState> = mutable.asStateFlow()
    val registration = TextFieldState()

    fun setMake(make: String) = mutable.update { if (make == it.make) it else it.copy(make = make, model = null) }
    fun setModel(model: String) = mutable.update { it.copy(model = model) }
    fun setFuel(fuel: Fuel) = mutable.update { it.copy(fuel = fuel) }

    fun save(onSaved: () -> Unit) {
        val s = mutable.value.copy(checked = true, failure = null)
        if (s.busy) return
        mutable.value = s
        val number = registration.text.toString()
        if (!s.isValid || Registration.error(number) != null) return
        mutable.value = s.copy(busy = true)
        viewModelScope.launch {
            val failure = try {
                repository.add(NewVehicle(number, s.make.orEmpty(), s.model.orEmpty(), s.fuel ?: return@launch)); null
            } catch (e: DataException) { e.message }
            mutable.update { it.copy(busy = false, failure = failure) }
            if (failure == null) onSaved()
        }
    }
}

@Composable
fun AddVehicleScreen(onBack: () -> Unit, onSaved: () -> Unit) {
    val vm = koinViewModel<AddVehicleViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    CvScreen(
        topBar = { CvTopBar("Add Vehicle", onBack) },
        bottomBar = {
            CvActionBar {
                state.failure?.let { CvInlineError(it) }
                CvButton("Save Vehicle", { vm.save(onSaved) }, loading = state.busy)
            }
        },
    ) {
        CvScroll {
            CvHighlight(Modifier.padding(top = CvSpacing.xl)) {
                val typed = vm.registration.text.toString()
                val empty = typed.isBlank()
                CvPlate(if (empty) EXAMPLE_PLATE else typed, Modifier.padding(horizontal = CvSpacing.lg, vertical = CvSpacing.xxl), PlateSize.Large, example = empty)
            }
            Column(Modifier.padding(top = CvSpacing.xl), verticalArrangement = Arrangement.spacedBy(CvSpacing.field)) {
                CvTextField(
                    "Registration Number", vm.registration, placeholder = "RJ 14 CB 7781",
                    error = if (state.checked) Registration.error(vm.registration.text.toString()) else null,
                    inputTransformation = RegistrationInput, capitalization = KeyboardCapitalization.Characters, autoCorrect = false,
                )
                CvSelectField("Make", CarCatalogue.makes.map { it.name }, state.make, vm::setMake, { it }, placeholder = "Choose the make", error = state.makeError, searchable = true)
                CvSelectField(
                    "Model", CarCatalogue.models(state.make.orEmpty()), state.model, vm::setModel, { it },
                    placeholder = if (state.make == null) "Choose the make first" else "Choose the model", error = state.modelError, enabled = state.make != null, searchable = true,
                )
                CvField("Fuel", error = state.fuelError) { CvSegmented(Fuel.entries, state.fuel, vm::setFuel, { it.label }) }
            }
        }
    }
}
