package com.carvolf.carvolfapp.shared.data

import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDateTime

/*
 * Everything the screens know about data. The sample implementation is in shared/sample; the API client will
 * implement the same interfaces. Every suspend function throws DataException, and nothing else, when it fails.
 */

/** [message] is written for the customer and can be shown as it is. */
class DataException(override val message: String, val kind: Kind = Kind.Unavailable) : Exception(message) {
    enum class Kind { Unavailable, Rejected, NotFound }
}

sealed interface Session {
    data object SignedOut : Session

    /** The code was right, but this is a new customer who has not given a name yet. */
    data class NeedsDetails(val mobile: String) : Session

    /** [isNew] on the first sign-in, so the app can go on to Add Vehicle. */
    data class SignedIn(val customer: Customer, val isNew: Boolean) : Session
}

interface AuthRepository {
    val session: StateFlow<Session>

    /** Sends a one-time code to this ten-digit number. */
    suspend fun requestCode(mobile: String)
    suspend fun verifyCode(mobile: String, code: String)

    /** Saves the customer's name: finishes registration, or changes it later. */
    suspend fun saveName(name: String)
    suspend fun signOut()

    /** Removes the account, its vehicles and its links to garages. Garages keep their own job and invoice records. */
    suspend fun deleteAccount()
}

interface VehicleRepository {
    /** The current vehicle first. */
    suspend fun vehicles(): List<Vehicle>
    suspend fun add(vehicle: NewVehicle): Vehicle

    /** Makes it the current vehicle: the one shown on Home and picked first when booking. */
    suspend fun makeCurrent(id: String)

    /** Refused while the vehicle has an appointment that is still active. */
    suspend fun remove(id: String)
}

interface GarageRepository {
    /** Garages that take bookings. [query] matches a city, area, pincode or garage name; blank means all. */
    suspend fun search(query: String, category: ServiceCategory?): List<Garage>
    suspend fun garage(id: String): Garage

    /** The garage the customer booked with last, if any. */
    suspend fun yourGarage(): Garage?
}

/** Exactly one of [serviceIds] and [problem] is given, depending on whether the garage has a service list. */
data class BookingRequest(
    val garageId: String,
    val vehicleId: String,
    val serviceIds: List<String>,
    val problem: String?,
    val preferredTime: LocalDateTime,
)

interface AppointmentRepository {
    suspend fun appointments(): List<Appointment>
    suspend fun appointment(id: String): Appointment

    /** Sends a request. The appointment comes back as Requested; only the garage confirms it. */
    suspend fun request(booking: BookingRequest): Appointment
    suspend fun cancel(id: String, reason: CancelReason): Appointment
}
