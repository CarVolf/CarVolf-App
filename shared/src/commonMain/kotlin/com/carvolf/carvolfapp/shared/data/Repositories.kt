package com.carvolf.carvolfapp.shared.data

import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.Consent
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDateTime

/*
 * Everything the screens know about data. The sample implementation is in shared/sample and the API's in
 * shared/api. Every suspend function throws DataException, and nothing else, when it fails.
 */

/** [message] is written for the customer and can be shown as it is. */
open class DataException(override val message: String, val kind: Kind = Kind.Unavailable) : Exception(message) {
    enum class Kind { Unavailable, Rejected, NotFound }
}

sealed interface Session {
    /** There is a saved sign-in, and CarVolf is being asked who it belongs to. */
    data object Checking : Session

    /** There is a saved sign-in, but CarVolf did not answer. Still signed in: [AuthRepository.reload] asks again. */
    data class Unavailable(val message: String) : Session

    data object SignedOut : Session

    /**
     * Signed in, but CarVolf doesn't have both a name and a mobile number for this [email] yet. [name] and [mobile] are
     * what it does have, or empty. A customer whose details are saved goes straight to [SignedIn].
     */
    data class NeedsDetails(val email: String, val name: String = "", val mobile: String = "") : Session

    /** [isNew] on the first sign-in, so the app can go on to Add Vehicle. */
    data class SignedIn(val customer: Customer, val isNew: Boolean) : Session
}

interface AuthRepository {
    val session: StateFlow<Session>

    /** Asks again who is signed in, after [Session.Unavailable]. Reports through [session] and never throws. */
    suspend fun reload()

    /** Emails a one-time code to this address. */
    suspend fun requestCode(email: String)
    suspend fun verifyCode(email: String, code: String)

    /** Signs in with the ID token Google gave the app. The same email is the same customer as with a code. */
    suspend fun signInWithGoogle(idToken: String)

    /** Finishes registration, which needs the version of the [Consent] they agreed to, or changes the details later. */
    suspend fun saveDetails(name: String, mobile: String, consentVersion: String? = null)

    /** Always works, without a connection too. */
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

    /** Gives the garage the customer's name and number, without booking. Doing it again changes nothing. */
    suspend fun register(id: String)
}

/** Exactly one of [serviceIds] and [problem] is given, depending on whether the branch has services. */
data class BookingRequest(
    val garageId: String,
    val vehicleId: String,
    val serviceIds: List<String>,
    val problem: String?,
    val preferredTime: LocalDateTime,
    /** Null for the garage's main branch. */
    val branchId: String? = null,
)

interface AppointmentRepository {
    suspend fun appointments(): List<Appointment>
    suspend fun appointment(id: String): Appointment

    /** Sends a request. The appointment comes back as Requested; only the garage confirms it. */
    suspend fun request(booking: BookingRequest): Appointment
    suspend fun cancel(id: String, reason: CancelReason): Appointment
}
