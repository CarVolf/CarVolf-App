package com.carvolf.carvolfapp.shared.model

/** The signed-in car owner. [mobile] is the ten digits, without +91. */
data class Customer(val mobile: String, val name: String)

enum class Fuel(val label: String) { Petrol("Petrol"), Diesel("Diesel"), Cng("CNG"), Electric("Electric") }

/** [registration] is stored without spaces ("RJ14CB7781"); show it with Registration.display. */
data class Vehicle(
    val id: String,
    val registration: String,
    val make: String,
    val model: String,
    val fuel: Fuel,
    val year: Int? = null,
) {
    /** "Maruti Swift VXi": the everyday name, so "Maruti Suzuki" loses its second word. */
    val name: String get() = "${CarCatalogue.shortName(make)} $model"

    /** "Petrol, 2021". */
    val summary: String get() = listOfNotNull(fuel.label, year?.toString()).joinToString(", ")
}

data class NewVehicle(val registration: String, val make: String, val model: String, val fuel: Fuel)

/** What a customer can filter garages by. */
enum class ServiceCategory(val label: String) {
    Periodic("Periodic"), Ac("AC"), Brakes("Brakes"), BodyWork("Body work"), Tyres("Tyres"), Engine("Engine")
}

/** [pricePaise] is null when the garage gave no price, or when it chose not to show prices. */
data class GarageService(val id: String, val name: String, val minutes: Int, val pricePaise: Long?)

/**
 * A garage that takes bookings. [showPrices] is the garage's own setting. An empty [services] means it has no
 * service list: the customer describes the problem instead, and [offers] says what the garage does.
 */
data class Garage(
    val id: String,
    val name: String,
    val area: String,
    val city: String,
    val pincode: String,
    val address: String,
    val phone: String,
    val hours: WeeklyHours,
    val categories: Set<ServiceCategory>,
    val offers: String,
    val services: List<GarageService>,
    val showPrices: Boolean,
) {
    val hasServiceList: Boolean get() = services.isNotEmpty()

    /** The price to show, or null. The only place that decides it. */
    fun visiblePrice(service: GarageService): Long? = service.pricePaise.takeIf { showPrices }
    val showsAnyPrice: Boolean get() = services.any { visiblePrice(it) != null }
}
