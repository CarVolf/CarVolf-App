package com.carvolf.carvolfapp.shared.model

import com.carvolf.carvolfapp.shared.format.formatPrice
import com.carvolf.carvolfapp.shared.format.placeLine

/**
 * The signed-in car owner. [email] is who they are: proven by a code or by Google. [mobile] is the ten digits, without
 * +91, for garages to call. Nobody has checked it, so it never decides whose records these are.
 */
data class Customer(val email: String, val mobile: String, val name: String)

enum class Fuel(val label: String) { Petrol("Petrol"), Diesel("Diesel"), Cng("CNG"), Electric("Electric") }

/** A car as shown beside its plate: one of the customer's own, or the one an appointment was booked for. */
interface NamedCar {
    val name: String
    val registration: String
}

/** [registration] is stored without spaces ("RJ14CB7781"); show it with Registration.display. */
data class Vehicle(
    val id: String,
    override val registration: String,
    val make: String,
    val model: String,
    /** Null when CarVolf has a fuel this app does not know. */
    val fuel: Fuel?,
    val year: Int? = null,
) : NamedCar {
    /** "Maruti Swift VXi": the everyday name, so "Maruti Suzuki" loses its second word. */
    override val name: String get() = "${CarCatalogue.shortName(make)} $model"

    /** "Petrol, 2021". */
    val summary: String get() = listOfNotNull(fuel?.label, year?.toString()).joinToString(", ")
}

data class NewVehicle(val registration: String, val make: String, val model: String, val fuel: Fuel)

/** What a customer can filter garages by. */
enum class ServiceCategory(val label: String) {
    Periodic("Periodic"), Ac("AC"), Brakes("Brakes"), BodyWork("Body work"), Tyres("Tyres"), Engine("Engine")
}

/**
 * [pricePaise] is null when the garage gave no price, or keeps its prices to itself. [priceIncludesTax] false: GST is
 * added to it; null: not known. [priceFrom]: it is the lowest, because the price depends on the size of the car.
 */
data class GarageService(
    val id: String, val name: String, val minutes: Int, val pricePaise: Long?, val priceIncludesTax: Boolean? = false, val priceFrom: Boolean = false,
)

/** One place of a garage. Garages don't always fill in their details, so any of the texts can be empty. */
data class Branch(
    val id: String,
    val name: String,
    val area: String,
    val city: String,
    val pincode: String,
    val address: String,
    val phone: String,
    /** With the garage's holidays. */
    val hours: WeeklyHours,
    /** Which of the garage's services it does. None: the customer describes the problem instead. */
    val serviceIds: Set<String>,
) {
    /** To choose it from a list: "Ratanada, Jodhpur". */
    val label: String get() = placeLine(name, city)

    /** "Malviya Nagar, Jaipur 302017". */
    val locality: String get() = placeLine(area, "$city $pincode")
    val fullAddress: String get() = placeLine(address, locality)
}

/**
 * A garage that takes bookings, with at least one branch; [mainBranchId] is the one shown first. [showPrices] is the
 * garage's own setting. [offers] says what the garage does, for one without a service list.
 */
data class Garage(
    val id: String,
    val name: String,
    val mainBranchId: String,
    val branches: List<Branch>,
    val categories: Set<ServiceCategory>,
    val offers: String,
    /** What is offered at any branch. Show [servicesAt] instead. */
    val services: List<GarageService>,
    val showPrices: Boolean,
) {
    init { require(branches.isNotEmpty()) { "A garage has at least one branch." } }

    val main: Branch get() = branch(mainBranchId)
    val hasBranches: Boolean get() = branches.size > 1

    /** The branch chosen, or the main one when none is or it is gone. */
    fun branch(id: String?): Branch = branches.firstOrNull { it.id == id } ?: branches.firstOrNull { it.id == mainBranchId } ?: branches.first()

    fun servicesAt(branch: Branch): List<GarageService> = services.filter { it.id in branch.serviceIds }

    /**
     * "₹3,499 + GST", "From ₹3,499 + GST", or null for no price. The only place that decides it. A price of 0 means the garage never filled
     * it in, not that the work is free.
     */
    fun visiblePrice(service: GarageService): String? {
        val paise = service.pricePaise?.takeIf { showPrices && it > 0 } ?: return null
        return (if (service.priceFrom) "From " else "") + formatPrice(paise) + if (service.priceIncludesTax == false) " + GST" else ""
    }

    fun showsAnyPrice(branch: Branch): Boolean = servicesAt(branch).any { visiblePrice(it) != null }
}
