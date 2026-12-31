package com.carvolf.carvolfapp.shared.sample

import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.DataException.Kind
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.format.indiaNow
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.AppointmentGarage
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.AppointmentVehicle
import com.carvolf.carvolfapp.shared.model.BookingTimes
import com.carvolf.carvolfapp.shared.model.Branch
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.PersonName
import com.carvolf.carvolfapp.shared.validation.Problem
import com.carvolf.carvolfapp.shared.validation.Registration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Stands in for the server: everything is kept in memory and is gone when the app is closed. It applies the rules the
 * real server will, so screens meet the same refusals. Any 6-digit code signs in. [SampleData.RETURNING_MOBILE] is a
 * customer with a car and appointments; every other number is a new customer.
 */
class SampleBackend(
    private val clock: Clock = Clock.System,
    private val latency: Duration = 500.milliseconds,
) : AuthRepository, VehicleRepository, GarageRepository, AppointmentRepository {

    private val sessionState = MutableStateFlow<Session>(Session.SignedOut)
    override val session: StateFlow<Session> = sessionState.asStateFlow()

    private var vehicles = listOf<Vehicle>()
    private var appointments = listOf<Appointment>()
    private var nextId = 1

    /** Debug control: every call fails, to see the error states. */
    val failing = MutableStateFlow(false)

    private fun now(): LocalDateTime = clock.indiaNow()

    private suspend fun call() {
        delay(latency)
        if (failing.value) throw DataException("Could not connect. Check your internet and try again.")
    }

    private fun refuse(message: String): Nothing = throw DataException(message, Kind.Rejected)

    private fun requireSignedIn() {
        if (sessionState.value !is Session.SignedIn) refuse("Sign in again.")
    }

    // Sign-in

    /** Nothing is saved between runs, so there is never anything to ask about. */
    override suspend fun reload() = Unit

    override suspend fun requestCode(mobile: String) {
        call()
        Mobile.error(mobile)?.let(::refuse)
    }

    override suspend fun verifyCode(mobile: String, code: String) {
        call()
        Mobile.error(mobile)?.let(::refuse)
        if (!OneTimeCode.isComplete(code)) refuse("Enter the 6-digit code.")
        if (mobile == SampleData.RETURNING_MOBILE) {
            vehicles = SampleData.vehicles
            appointments = SampleData.appointments(now())
            sessionState.value = Session.SignedIn(Customer(mobile, SampleData.RETURNING_NAME), isNew = false)
        } else {
            clear()
            sessionState.value = Session.NeedsDetails(mobile)
        }
    }

    override suspend fun saveName(name: String, consentVersion: String?) {
        call()
        PersonName.error(name)?.let(::refuse)
        sessionState.value = when (val s = sessionState.value) {
            is Session.NeedsDetails -> {
                if (consentVersion == null) refuse("Agree to how CarVolf uses your details first.")
                Session.SignedIn(Customer(s.mobile, name.trim()), isNew = true)
            }
            is Session.SignedIn -> s.copy(customer = s.customer.copy(name = name.trim()))
            Session.SignedOut, Session.Checking, is Session.Unavailable -> refuse("Sign in again.")
        }
    }

    /** Works without a connection: the customer must always be able to leave. */
    override suspend fun signOut() {
        clear()
        sessionState.value = Session.SignedOut
    }

    override suspend fun deleteAccount() {
        call()
        requireSignedIn()
        clear()
        sessionState.value = Session.SignedOut
    }

    private fun clear() {
        vehicles = emptyList()
        appointments = emptyList()
    }

    // Vehicles

    override suspend fun vehicles(): List<Vehicle> {
        call()
        requireSignedIn()
        return vehicles
    }

    override suspend fun add(vehicle: NewVehicle): Vehicle {
        call()
        requireSignedIn()
        Registration.error(vehicle.registration)?.let(::refuse)
        val registration = Registration.normalise(vehicle.registration)
        if (vehicles.any { it.registration == registration }) refuse("You have already added this vehicle.")
        val added = Vehicle("new-vehicle-${nextId++}", registration, vehicle.make, vehicle.model, vehicle.fuel)
        vehicles = listOf(added) + vehicles
        return added
    }

    override suspend fun makeCurrent(id: String) {
        call()
        vehicles = vehicles.sortedByDescending { it.id == id }
    }

    override suspend fun remove(id: String) {
        call()
        if (appointments.any { it.vehicle.id == id && it.status.isActive }) {
            refuse("This vehicle has an appointment. Cancel the appointment first.")
        }
        vehicles = vehicles.filterNot { it.id == id }
    }

    // Garages

    override suspend fun search(query: String, category: ServiceCategory?): List<Garage> {
        call()
        val words = query.trim()
        return SampleData.garages.filter { g ->
            (category == null || category in g.categories) &&
                (words.isEmpty() || (g.branches.flatMap { listOf(it.city, it.area, it.pincode) } + g.name).any { it.contains(words, ignoreCase = true) })
        }
    }

    override suspend fun garage(id: String): Garage {
        call()
        return findGarage(id)
    }

    override suspend fun yourGarage(): Garage? {
        call()
        return appointments.maxByOrNull { it.requestedAt }?.let { last -> SampleData.garages.firstOrNull { it.id == last.garage.id } }
    }

    override suspend fun register(id: String) {
        call()
        requireSignedIn()
        findGarage(id)
    }

    private fun findGarage(id: String): Garage =
        SampleData.garages.firstOrNull { it.id == id } ?: throw DataException("This garage no longer takes bookings.", Kind.NotFound)

    // Appointments

    override suspend fun appointments(): List<Appointment> {
        call()
        requireSignedIn()
        return appointments
    }

    override suspend fun appointment(id: String): Appointment {
        call()
        return findAppointment(id)
    }

    private fun findAppointment(id: String): Appointment =
        appointments.firstOrNull { it.id == id } ?: throw DataException("This appointment was not found.", Kind.NotFound)

    override suspend fun request(booking: BookingRequest): Appointment {
        call()
        requireSignedIn()
        val garage = findGarage(booking.garageId)
        val vehicle = vehicles.firstOrNull { it.id == booking.vehicleId } ?: refuse("Choose a vehicle.")
        if (booking.branchId != null && garage.branches.none { it.id == booking.branchId }) refuse("This branch no longer takes bookings. Choose another.")
        val branch = garage.branch(booking.branchId)
        val offered = garage.servicesAt(branch)
        val services = offered.filter { it.id in booking.serviceIds }.map { it.name }
        if (offered.isNotEmpty()) {
            if (booking.serviceIds.any { id -> offered.none { it.id == id } }) refuse("A service you chose isn't offered at this branch. Choose again.")
            if (services.isEmpty()) refuse("Choose at least one service.")
        } else {
            Problem.error(booking.problem.orEmpty())?.let(::refuse)
        }
        val now = now()
        if (!BookingTimes.isBookable(branch.hours, booking.preferredTime, now)) refuse("The garage is closed at that time. Choose another.")
        val appointment = Appointment(
            id = "new-appointment-${nextId++}",
            garage = garage.forAppointment(branch),
            vehicle = vehicle.forAppointment(),
            services = services,
            problem = booking.problem?.trim().takeIf { offered.isEmpty() },
            requestedFor = booking.preferredTime,
            status = AppointmentStatus.Requested,
            requestedAt = now,
        )
        appointments = appointments + appointment
        return appointment
    }

    override suspend fun cancel(id: String, reason: CancelReason): Appointment {
        call()
        return change(id, AppointmentStatus.Cancelled) { it.copy(closedAt = now(), cancelledBy = CancelledBy.Customer, cancelReason = reason.label) }
    }

    /** Debug control: what the garage does. [time] is the time it confirms, when it differs from the requested one. */
    fun garageResponds(id: String, status: AppointmentStatus, time: LocalDateTime? = null): Appointment = change(id, status) {
        when (status) {
            AppointmentStatus.Confirmed -> it.copy(confirmedAt = now(), confirmedFor = time ?: it.requestedFor)
            AppointmentStatus.Declined -> it.copy(closedAt = now(), declineReason = SampleData.FULLY_BOOKED)
            AppointmentStatus.Cancelled -> it.copy(closedAt = now(), cancelledBy = CancelledBy.Garage)
            else -> it.copy(closedAt = now())
        }
    }

    private fun change(id: String, status: AppointmentStatus, update: (Appointment) -> Appointment): Appointment {
        val current = findAppointment(id)
        if (!current.status.canBecome(status)) refuse("This appointment is already ${current.status.label.lowercase()}.")
        val changed = update(current).copy(status = status)
        appointments = appointments.map { if (it.id == id) changed else it }
        return changed
    }
}

internal fun Garage.forAppointment(branch: Branch = main) = AppointmentGarage(id, name, branch.area, branch.fullAddress, branch.phone)
internal fun Vehicle.forAppointment() = AppointmentVehicle(id, registration, "$make $model")
