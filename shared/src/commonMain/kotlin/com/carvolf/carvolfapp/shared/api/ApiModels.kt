package com.carvolf.carvolfapp.shared.api

import com.carvolf.carvolfapp.shared.format.placeLine
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.AppointmentGarage
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.AppointmentVehicle
import com.carvolf.carvolfapp.shared.model.Branch
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.CarCatalogue
import com.carvolf.carvolfapp.shared.model.DayHours
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.GarageService
import com.carvolf.carvolfapp.shared.model.Holiday
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.model.WeeklyHours
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/*
 * What /api/customer/v1 sends and takes (apps/api-carvolf/openapi.json in API-CarVolf), and how it becomes the app's
 * models. Times are India time without a zone.
 */

@Serializable internal data class ErrorBody(val error: ErrorDetail)
@Serializable internal data class ErrorDetail(val code: String = "", val message: String = "")

@Serializable internal data class EmailBody(val email: String)
@Serializable internal data class CodeBody(val email: String, val code: String)
@Serializable internal data class SignInBody(val email: String, val password: String)
@Serializable internal data class PasswordBody(val ticket: String, val password: String)
@Serializable internal data class KeyBody(val publicKey: String)
@Serializable internal data class ProofBody(val publicKey: String, val challenge: String, val signature: String)
@Serializable internal data class TicketDto(val ticket: String)
@Serializable internal data class ChallengeDto(val challenge: String)
@Serializable internal data class GoogleBody(val idToken: String)
@Serializable internal data class DetailsBody(val name: String, val mobile: String, val consentVersion: String?)
@Serializable internal data class VehicleBody(val registration: String, val make: String, val model: String, val fuel: String)
@Serializable internal data class SearchBody(val query: String, val category: String?)
@Serializable internal data class CancelBody(val reason: String)

@Serializable
internal data class BookingBody(
    val garageId: String,
    val branchId: String?,
    val vehicleId: String,
    val serviceIds: List<String>,
    val problem: String?,
    val preferredTime: String,
)

@Serializable internal data class CustomerDto(val email: String, val mobile: String? = null, val name: String = "")

/** The answer to a right code or a Google sign-in has a [token]; the other sign-in answers don't. */
@Serializable internal data class SessionDto(val state: String, val customer: CustomerDto, val token: String? = null)

@Serializable
internal data class VehicleDto(val id: String, val registration: String, val make: String, val model: String, val fuel: String? = null) {
    fun toModel() = Vehicle(id, registration, make, model, Fuel.entries.firstOrNull { it.label == fuel })
}

@Serializable internal data class DayDto(val open: Boolean, val from: String, val to: String)
@Serializable internal data class HolidayDto(val day: String, val name: String)

@Serializable
internal data class ServiceDto(
    val id: String, val name: String, val minutes: Int, val pricePaise: Long? = null, val priceIncludesTax: Boolean? = null, val priceFrom: Boolean = false,
) {
    fun toModel() = GarageService(id, name, minutes, pricePaise, priceIncludesTax, priceFrom)
}

@Serializable
internal data class BranchDto(
    val id: String,
    val name: String,
    val area: String,
    val city: String,
    val pincode: String,
    val address: String,
    val phone: String,
    val hours: Map<String, DayDto>,
    val serviceIds: List<String>,
) {
    fun toModel(holidays: List<Holiday>) = Branch(id, name, area, city, pincode, address, phone, hours.toModel(holidays), serviceIds.toSet())
}

/** The garage's own place and hours are left out: they repeat its main branch. */
@Serializable
internal data class GarageDto(
    val id: String,
    val name: String,
    val branchId: String,
    val branches: List<BranchDto>,
    val holidays: List<HolidayDto>,
    val categories: List<String>,
    val offers: String,
    val services: List<ServiceDto>,
    val showPrices: Boolean,
) {
    fun toModel(): Garage {
        val closed = holidays.map { Holiday(LocalDate.parse(it.day), it.name) }
        return Garage(
            id, name, branchId, branches.map { it.toModel(closed) },
            ServiceCategory.entries.filter { it.label in categories }.toSet(), offers, services.map { it.toModel() }, showPrices,
        )
    }
}

/** Days are "mon" to "sun". */
private fun Map<String, DayDto>.toModel(holidays: List<Holiday>) = WeeklyHours(
    DayOfWeek.entries.mapNotNull { day ->
        this[day.name.take(3).lowercase()]?.takeIf { it.open }?.let { day to DayHours(LocalTime.parse(it.from), LocalTime.parse(it.to)) }
    }.toMap(),
    holidays,
)

@Serializable internal data class AppointmentGarageDto(val id: String, val name: String, val area: String, val city: String, val address: String, val phone: String)
@Serializable internal data class AppointmentVehicleDto(val id: String? = null, val registration: String, val name: String)

@Serializable
internal data class AppointmentDto(
    val id: String,
    val garage: AppointmentGarageDto,
    val vehicle: AppointmentVehicleDto,
    val services: List<String>,
    val problem: String? = null,
    val requestedFor: String,
    val status: String,
    val requestedAt: String,
    val confirmedFor: String? = null,
    val confirmedAt: String? = null,
    val closedAt: String? = null,
    val cancelledBy: String? = null,
    val cancelReason: String? = null,
    val declineReason: String? = null,
) {
    fun toModel() = Appointment(
        id = id,
        garage = garage.run { AppointmentGarage(id, name, area, placeLine(address, area, city), phone) },
        vehicle = vehicle.run { AppointmentVehicle(id, registration, CarCatalogue.everydayName(name)) },
        services = services,
        problem = problem,
        requestedFor = LocalDateTime.parse(requestedFor),
        status = STATUSES.getValue(status),
        requestedAt = LocalDateTime.parse(requestedAt),
        confirmedFor = confirmedFor?.let(LocalDateTime::parse),
        confirmedAt = confirmedAt?.let(LocalDateTime::parse),
        closedAt = closedAt?.let(LocalDateTime::parse),
        cancelledBy = when (cancelledBy) { "garage" -> CancelledBy.Garage; "customer" -> CancelledBy.Customer; else -> null },
        cancelReason = cancelReason,
        declineReason = declineReason,
    )
}

private val STATUSES = mapOf(
    "requested" to AppointmentStatus.Requested,
    "confirmed" to AppointmentStatus.Confirmed,
    "declined" to AppointmentStatus.Declined,
    "cancelled" to AppointmentStatus.Cancelled,
    "checked_in" to AppointmentStatus.CheckedIn,
    "no_show" to AppointmentStatus.NoShow,
)
