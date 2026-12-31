package com.carvolf.carvolfapp.app.garages

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.ButtonKind
import com.carvolf.carvolfapp.app.design.components.CvActionBar
import com.carvolf.carvolfapp.app.design.components.CvButton
import com.carvolf.carvolfapp.app.design.components.CvCard
import com.carvolf.carvolfapp.app.design.components.CvChip
import com.carvolf.carvolfapp.app.design.components.CvDivider
import com.carvolf.carvolfapp.app.design.components.CvIconImage
import com.carvolf.carvolfapp.app.design.components.CvInfoRow
import com.carvolf.carvolfapp.app.design.components.CvInitials
import com.carvolf.carvolfapp.app.design.components.CvInlineError
import com.carvolf.carvolfapp.app.design.components.CvMessage
import com.carvolf.carvolfapp.app.design.components.CvNote
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvScroll
import com.carvolf.carvolfapp.app.design.components.CvSearchField
import com.carvolf.carvolfapp.app.design.components.CvSectionTitle
import com.carvolf.carvolfapp.app.design.components.CvSelectField
import com.carvolf.carvolfapp.app.design.components.CvTabTitle
import com.carvolf.carvolfapp.app.design.components.CvTopBar
import com.carvolf.carvolfapp.app.design.tokens.CvColors
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.design.tokens.CvType
import com.carvolf.carvolfapp.app.ui.CallAndDirections
import com.carvolf.carvolfapp.app.ui.Load
import com.carvolf.carvolfapp.app.ui.LoadContent
import com.carvolf.carvolfapp.app.ui.LoadViewModel
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.format.formatDuration
import com.carvolf.carvolfapp.shared.format.indiaNow
import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.model.Branch
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.GarageService
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

data class GarageFilter(val query: String = "", val category: ServiceCategory? = null)

/** What was found, with the filter it was found for: the count line must not describe a search still running. */
data class GarageResults(val garages: List<Garage>, val filter: GarageFilter)

class GaragesViewModel(private val repository: GarageRepository) : LoadViewModel<GarageResults>() {
    val query = TextFieldState()
    private val mutableCategory = MutableStateFlow<ServiceCategory?>(null)
    val category: StateFlow<ServiceCategory?> = mutableCategory.asStateFlow()

    init {
        // Searches once typing pauses; collectLatest drops the search a newer letter replaces.
        viewModelScope.launch { snapshotFlow { query.text.toString() }.drop(1).collectLatest { delay(300.milliseconds); refresh() } }
    }

    override suspend fun load(): GarageResults = GarageFilter(query.text.toString(), category.value).let { GarageResults(repository.search(it.query, it.category), it) }

    fun setCategory(category: ServiceCategory?) {
        mutableCategory.value = category
        refresh()
    }

    fun clear() {
        query.clearText()
        mutableCategory.value = null
        refresh()
    }
}

@Composable
fun GaragesScreen(onGarage: (String) -> Unit, bottomBar: @Composable () -> Unit) {
    val vm = koinViewModel<GaragesViewModel>()
    val category by vm.category.collectAsStateWithLifecycle()
    CvScreen(bottomBar = bottomBar) {
        CvTabTitle("Find a Garage", Modifier.statusBarsPadding())
        CvSearchField(vm.query, "City, area or pincode", Modifier.padding(horizontal = CvSpacing.page))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = CvSpacing.page, vertical = CvSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
        ) {
            CvChip("All", category == null, { vm.setCategory(null) })
            ServiceCategory.entries.forEach { c -> CvChip(c.label, category == c, { vm.setCategory(c) }) }
        }
        LoadContent(vm) { results ->
            if (results.garages.isEmpty()) {
                CvMessage(CvIcons.Search, "No Garages Found", "Try another city or pincode, or remove the filter.", action = "Clear Search", onAction = vm::clear)
            } else {
                LazyColumn(contentPadding = PaddingValues(start = CvSpacing.page, end = CvSpacing.page, bottom = CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.stack)) {
                    item { Text(results.countText(), style = CvType.body, color = CvColors.textMuted) }
                    items(results.garages, key = { it.id }) { garage -> GarageRow(garage) { onGarage(garage.id) } }
                }
            }
        }
    }
}

/** "4 garages take bookings in Jaipur". The city is named only when every result is in the one searched for. */
private fun GarageResults.countText(): String {
    val count = if (garages.size == 1) "1 garage takes bookings" else "${garages.size} garages take bookings"
    val city = garages.flatMap { it.branches }.map { it.city }.distinct().singleOrNull()?.takeIf { it.isNotBlank() && filter.query.isNotBlank() } ?: return count
    return "$count in $city"
}

@Composable
private fun GarageRow(garage: Garage, onClick: () -> Unit) {
    val now = koinInject<Clock>().indiaNow()
    CvCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            CvInitials(garage.name)
            Column(Modifier.weight(1f)) {
                Text(garage.name, style = CvType.item, color = CvColors.ink)
                val main = garage.main
                val place = placeLine(main.area.ifBlank { main.city }, main.pincode)
                if (place.isNotEmpty()) Text(place, style = CvType.note, color = CvColors.textSecondary)
                Text(main.hours.statusAt(now), style = CvType.note, color = if (main.hours.isOpenAt(now)) CvColors.open else CvColors.closed)
                if (garage.offers.isNotBlank()) Text(garage.offers, style = CvType.note, color = CvColors.textMuted)
            }
            CvIconImage(CvIcons.ChevronRight, Modifier.align(Alignment.CenterVertically))
        }
    }
}

class GarageViewModel(private val id: String, private val repository: GarageRepository) : LoadViewModel<Garage>() {
    private val mutableRegistered = MutableStateFlow(false)
    val registered: StateFlow<Boolean> = mutableRegistered.asStateFlow()

    override suspend fun load() = repository.garage(id)
    fun register() = act({ mutableRegistered.value = true }) { repository.register(id) }
}

@Composable
fun GarageScreen(id: String, onBack: () -> Unit, onBook: (garageId: String, branchId: String?) -> Unit) {
    val vm = koinViewModel<GarageViewModel> { parametersOf(id) }
    val state by vm.state.collectAsStateWithLifecycle()
    var branchId by rememberSaveable { mutableStateOf<String?>(null) }
    CvScreen(
        topBar = { CvTopBar("", onBack) },
        bottomBar = { if (state is Load.Ready) CvActionBar { CvButton("Book Service", { onBook(id, branchId) }) } },
    ) {
        LoadContent(vm) { garage -> CvScroll { GarageDetails(garage, garage.branch(branchId)) { branchId = it }; Register(garage.name, vm) } }
    }
}

/** For someone who wants the garage to know them before their first booking. */
@Composable
private fun Register(garageName: String, vm: GarageViewModel) {
    val registered by vm.registered.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    Column(Modifier.padding(top = CvSpacing.section), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        if (registered) {
            CvInfoRow(CvIcons.CircleCheck, "Registered", "$garageName has your name and mobile number.")
        } else {
            CvButton("Register With This Garage", vm::register, kind = ButtonKind.Outline, loading = action.busy)
            CvNote("Shares your name and mobile number with them, without booking.")
            action.error?.let { CvInlineError(it) }
        }
    }
}

@Composable
private fun GarageDetails(garage: Garage, branch: Branch, onBranch: (String) -> Unit) {
    val now = koinInject<Clock>().indiaNow()
    Row(Modifier.padding(bottom = CvSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        CvInitials(garage.name, large = true)
        Column {
            Text(garage.name, style = CvType.title, color = CvColors.ink, modifier = Modifier.semantics { heading() })
            val place = placeLine(branch.area, branch.city)
            if (place.isNotEmpty()) Text(place, style = CvType.body, color = CvColors.textSecondary)
        }
    }
    if (garage.hasBranches) {
        CvSelectField("Branch", garage.branches, branch, { onBranch(it.id) }, { it.label }, Modifier.padding(bottom = CvSpacing.lg))
    }
    CallAndDirections(garage.name, branch.phone, branch.fullAddress)
    CvCard(Modifier.padding(top = CvSpacing.lg)) {
        CvInfoRow(CvIcons.Clock, branch.hours.statusAt(now), branch.hours.summary)
        if (branch.fullAddress.isNotEmpty()) {
            CvDivider(Modifier.padding(vertical = CvSpacing.card))
            if (branch.address.isBlank() || branch.locality.isBlank()) CvInfoRow(CvIcons.MapPin, "Address", branch.fullAddress)
            else CvInfoRow(CvIcons.MapPin, branch.address, branch.locality)
        }
    }
    CvSectionTitle("Services")
    val services = garage.servicesAt(branch)
    if (services.isEmpty()) {
        if (garage.offers.isNotBlank()) CvCard { Text(garage.offers, style = CvType.item, color = CvColors.ink) }
        CvNote("Describe the problem when you book. The garage will tell you what it needs.", Modifier.padding(top = CvSpacing.md))
        return
    }
    CvCard {
        services.forEachIndexed { i, service ->
            if (i > 0) CvDivider(Modifier.padding(vertical = CvSpacing.card))
            ServiceRow(service, garage.visiblePrice(service))
        }
    }
    CvNote(if (garage.showsAnyPrice(branch)) "Prices may vary after the garage checks your car." else "The garage will tell you the price.", Modifier.padding(top = CvSpacing.md))
}

@Composable
private fun ServiceRow(service: GarageService, price: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(service.name, style = CvType.item, color = CvColors.ink)
            Text(formatDuration(service.minutes), style = CvType.body, color = CvColors.textSecondary)
        }
        if (price != null) Text(price, style = CvType.price, color = CvColors.ink)
    }
}
