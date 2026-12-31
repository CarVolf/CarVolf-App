package com.carvolf.carvolfapp.shared.sample

import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.DataException.Kind
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.FingerprintRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.PasswordTicket
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.data.email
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
import com.carvolf.carvolfapp.shared.validation.Email
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.Password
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Stands in for the server: everything is kept in memory and is gone when the app is closed. It applies the rules the
 * real server will, so screens meet the same refusals. Any 6-digit code but [SampleData.WRONG_CODE] is right.
 * [SampleData.RETURNING_EMAIL] is a customer with a password, a car and appointments; every other email is a new customer
 * the first time, and is remembered after.
 */
class SampleBackend(
    private val clock: Clock = Clock.System,
    private val latency: Duration = 500.milliseconds,
) : AuthRepository, FingerprintRepository, VehicleRepository, GarageRepository, AppointmentRepository {

    private val sessionState = MutableStateFlow<Session>(Session.SignedOut)
    override val session: StateFlow<Session> = sessionState.asStateFlow()

    private var vehicles = listOf<Vehicle>()
    private var appointments = listOf<Appointment>()
    private var nextId = 1

    /** What is saved for a customer who signed out, by email. */
    private class Saved(val customer: Customer, val vehicles: List<Vehicle>, val appointments: List<Appointment>)
    private val saved = mutableMapOf<String, Saved>()

    private val passwords = mutableMapOf(SampleData.RETURNING_EMAIL to SampleData.RETURNING_PASSWORD)
    private val wrongTries = mutableMapOf<String, List<Instant>>()
    /** The email a code was right for, and until when. */
    private val tickets = mutableMapOf<String, Pair<String, Instant>>()
    /** Emails by fingerprint key. */
    private val keys = mutableMapOf<String, String>()
    private val challenges = mutableMapOf<String, String>()
    private var enteredAt: Instant? = null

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

    override suspend fun requestCode(email: String) {
        call()
        Email.error(email)?.let(::refuse)
    }

    override suspend fun verifyCode(email: String, code: String): PasswordTicket {
        call()
        Email.error(email)?.let(::refuse)
        if (!OneTimeCode.isComplete(code)) refuse("Enter the 6-digit code.")
        if (code == SampleData.WRONG_CODE) refuse("That code is wrong or has expired. Check it, or ask for a new one.")
        val ticket = "ticket-${nextId++}"
        tickets[ticket] = Email.normalise(email) to clock.now() + TICKET_LIFE
        return PasswordTicket(ticket)
    }

    override suspend fun setPassword(ticket: PasswordTicket, password: String) {
        call()
        val (email, until) = tickets[ticket.value] ?: refuse(TICKET_ENDED)
        if (clock.now() >= until) refuse(TICKET_ENDED)
        // A refused password doesn't use the ticket up.
        Password.error(password, email)?.let(::refuse)
        tickets -= ticket.value
        passwords[email] = password
        wrongTries -= email
        keys.values.removeAll { it == email }
        enter(email)
    }

    override suspend fun signIn(email: String, password: String) {
        call()
        val address = Email.normalise(email)
        val recent = wrongTries[address].orEmpty().filter { clock.now() - it < TRIES_WINDOW }
        if (recent.size >= MAX_TRIES) refuse("Too many tries. Try again in 15 minutes, or use Forgot Password.")
        if (passwords[address] != password) {
            wrongTries[address] = recent + clock.now()
            refuse("That email and password don't match. Check them, or use Forgot Password.")
        }
        wrongTries -= address
        enter(address)
    }

    /** The email of whoever is signed in. */
    private fun signedInEmail(): String = sessionState.value.email ?: refuse("Sign in again.")

    override suspend fun enrol(publicKey: String) {
        call()
        val email = signedInEmail()
        if (enteredAt.let { it == null || clock.now() - it > RECENT }) refuse("Log out and sign in again to turn this on.")
        keys[publicKey] = email
    }

    override suspend fun forgetKey(publicKey: String) {
        call()
        if (keys[publicKey] == signedInEmail()) keys -= publicKey
    }

    override suspend fun challenge(publicKey: String): String {
        call()
        if (publicKey !in keys) throw FingerprintEnded()
        return "challenge-${nextId++}".also { challenges[it] = publicKey }
    }

    /** The signature isn't checked: sample data has no server to do it. */
    override suspend fun signInWithKey(publicKey: String, challenge: String, signature: String) {
        call()
        val email = keys[publicKey]
        if (challenges.remove(challenge) != publicKey || email == null) refuse("That took too long. Try again.")
        enter(email)
    }

    /** The token isn't read: it is always the same made-up person. */
    override suspend fun signInWithGoogle(idToken: String) {
        call()
        enter(SampleData.GOOGLE_EMAIL, SampleData.GOOGLE_NAME)
    }

    /** A known email gets everything saved for it. Only an unknown one is asked for details. */
    private fun enter(email: String, name: String = "") {
        keep()
        clear()
        enteredAt = clock.now()
        val known = saved[email] ?: returning().takeIf { email == SampleData.RETURNING_EMAIL }
        if (known == null) {
            sessionState.value = Session.NeedsDetails(email, name)
            return
        }
        vehicles = known.vehicles
        appointments = known.appointments
        sessionState.value = Session.SignedIn(known.customer, isNew = false)
    }

    private fun returning() = Saved(
        Customer(SampleData.RETURNING_EMAIL, SampleData.RETURNING_MOBILE, SampleData.RETURNING_NAME), SampleData.vehicles, SampleData.appointments(now()),
    )

    override suspend fun saveDetails(name: String, mobile: String, consentVersion: String?) {
        call()
        PersonName.error(name)?.let(::refuse)
        Mobile.error(mobile)?.let(::refuse)
        val number = Mobile.normalise(mobile)
        sessionState.value = when (val s = sessionState.value) {
            is Session.NeedsDetails -> {
                if (consentVersion == null) refuse("Agree to how CarVolf uses your details first.")
                Session.SignedIn(Customer(s.email, number, name.trim()), isNew = true)
            }
            is Session.SignedIn -> s.copy(customer = s.customer.copy(name = name.trim(), mobile = number))
            Session.SignedOut, Session.Checking, is Session.Unavailable -> refuse("Sign in again.")
        }
    }

    /** Works without a connection: the customer must always be able to leave. */
    override suspend fun signOut() {
        keep()
        clear()
        sessionState.value = Session.SignedOut
    }

    override suspend fun deleteAccount() {
        call()
        requireSignedIn()
        val email = signedInEmail()
        saved -= email
        passwords -= email
        keys.values.removeAll { it == email }
        clear()
        sessionState.value = Session.SignedOut
    }

    private fun keep() {
        (sessionState.value as? Session.SignedIn)?.let { saved[it.customer.email] = Saved(it.customer, vehicles, appointments) }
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

    private companion object {
        val TICKET_LIFE = 10.minutes
        val TRIES_WINDOW = 15.minutes
        val RECENT = 15.minutes
        const val MAX_TRIES = 10
        const val TICKET_ENDED = "That took too long. Go back and ask for a new code."
    }
}

internal fun Garage.forAppointment(branch: Branch = main) = AppointmentGarage(id, name, branch.area, branch.fullAddress, branch.phone)
internal fun Vehicle.forAppointment() = AppointmentVehicle(id, registration, name)
