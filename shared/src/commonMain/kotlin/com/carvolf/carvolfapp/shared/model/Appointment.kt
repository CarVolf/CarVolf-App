package com.carvolf.carvolfapp.shared.model

import com.carvolf.carvolfapp.shared.format.formatDayTime
import com.carvolf.carvolfapp.shared.format.placeLine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Where a booking stands. A booking starts as a request; only the garage confirms it. */
enum class AppointmentStatus(val label: String) {
    Requested("Requested"),
    Confirmed("Confirmed"),
    Declined("Declined"),
    Cancelled("Cancelled"),
    CheckedIn("Checked In"),
    NoShow("No Show");

    private val next: Set<AppointmentStatus>
        get() = when (this) {
            Requested -> setOf(Confirmed, Declined, Cancelled)
            Confirmed -> setOf(CheckedIn, Cancelled, NoShow)
            Declined, Cancelled, CheckedIn, NoShow -> emptySet()
        }

    fun canBecome(status: AppointmentStatus): Boolean = status in next

    /** Still ahead: the garage or the customer has something left to do. */
    val isActive: Boolean get() = next.isNotEmpty()
    val canCancel: Boolean get() = canBecome(Cancelled)
}

/** Why the customer cancels: picked from a list, never typed. */
enum class CancelReason(val label: String) {
    ChangeOfPlans("Change of plans"),
    TimeDoesNotSuit("The time does not suit me"),
    OtherGarage("Going to another garage"),
    AlreadyFixed("The car is already fixed"),
    BookedByMistake("Booked by mistake"),
    Other("Other"),
}

enum class CancelledBy { Customer, Garage }

/**
 * The part of a garage an appointment needs, as booked, so it still reads right if the garage stops taking bookings.
 * [address] is the whole of it, for Directions. Any of the texts can be empty except the name.
 */
data class AppointmentGarage(val id: String, val name: String, val area: String, val address: String, val phone: String) {
    val place: String get() = placeLine(name, area)
}

/** The car as booked. [id] is null once the customer removes it from their account. */
data class AppointmentVehicle(val id: String?, override val registration: String, override val name: String) : NamedCar

/**
 * [requestedFor] is what the customer asked for; [confirmedFor] is what the garage agreed, which can differ.
 * Times are India time.
 */
data class Appointment(
    val id: String,
    val garage: AppointmentGarage,
    val vehicle: AppointmentVehicle,
    val services: List<String>,
    val problem: String?,
    val requestedFor: LocalDateTime,
    val status: AppointmentStatus,
    val requestedAt: LocalDateTime,
    val confirmedFor: LocalDateTime? = null,
    /** When the garage confirmed, if it did. */
    val confirmedAt: LocalDateTime? = null,
    /** When it was declined, cancelled, checked in or marked as a no show. */
    val closedAt: LocalDateTime? = null,
    val cancelledBy: CancelledBy? = null,
    /** Only the customer's own reason: the garage's is not sent. */
    val cancelReason: String? = null,
    val declineReason: String? = null,
) {
    /** The confirmed time once there is one, else the requested time. */
    val time: LocalDateTime get() = confirmedFor ?: requestedFor
    val timeChanged: Boolean get() = confirmedFor != null && confirmedFor != requestedFor

    /** "Periodic service, AC service", or "Problem described" for a garage without a service list. */
    val work: String get() = if (services.isEmpty()) "Problem described" else services.joinToString(", ")
}

enum class StepState { Done, Current, Next, Stopped }

data class TimelineStep(val title: String, val detail: String?, val state: StepState)

/** The steps shown on the Appointment screen, for every status. */
fun Appointment.timeline(): List<TimelineStep> {
    val sent = TimelineStep("Request sent", formatDayTime(requestedAt), StepState.Done)
    val confirmed = confirmedAt?.let { TimelineStep("Garage confirmed", formatDayTime(it), StepState.Done) }
    fun closed(title: String, reason: String?, state: StepState) =
        TimelineStep(title, listOfNotNull(closedAt?.let(::formatDayTime), reason).joinToString(". ").ifEmpty { null }, state)
    return when (status) {
        AppointmentStatus.Requested -> listOf(
            sent,
            TimelineStep("Waiting for the garage", "It will confirm the time", StepState.Current),
            TimelineStep("Bring your car in", null, StepState.Next),
            TimelineStep("Checked in at the garage", null, StepState.Next),
        )
        AppointmentStatus.Confirmed -> listOfNotNull(
            sent,
            confirmed,
            TimelineStep("Bring your car in", formatDayTime(time), StepState.Current),
            TimelineStep("Checked in at the garage", null, StepState.Next),
        )
        AppointmentStatus.CheckedIn -> listOfNotNull(sent, confirmed, closed("Checked in at the garage", null, StepState.Done))
        AppointmentStatus.Declined -> listOf(sent, closed("Garage declined", declineReason, StepState.Stopped))
        AppointmentStatus.Cancelled -> listOfNotNull(sent, confirmed, closed(if (cancelledBy == CancelledBy.Garage) "The garage cancelled" else "You cancelled", cancelReason, StepState.Stopped))
        AppointmentStatus.NoShow -> listOfNotNull(sent, confirmed, closed("Car not brought in", null, StepState.Stopped))
    }
}

/** Upcoming: still active, soonest first. Past: everything else, latest first. */
fun List<Appointment>.upcoming(): List<Appointment> = filter { it.status.isActive }.sortedBy { it.time }
fun List<Appointment>.past(): List<Appointment> = filterNot { it.status.isActive }.sortedByDescending { it.time }

/** The day a garage last checked in one of the customer's cars; null if none has. */
fun List<Appointment>.lastVisit(): LocalDate? = filter { it.status == AppointmentStatus.CheckedIn }.maxOfOrNull { (it.closedAt ?: it.time).date }

/** Something the garage did, for the Notifications screen. */
data class GarageUpdate(val appointmentId: String, val title: String, val detail: String, val at: LocalDateTime)

/** Latest first. The customer's own actions are left out: they know about those. */
fun List<Appointment>.garageUpdates(): List<GarageUpdate> = flatMap { a ->
    val confirmed = a.confirmedAt?.let {
        GarageUpdate(a.id, "Appointment confirmed", "${a.garage.name} confirmed ${formatDayTime(a.confirmedFor ?: a.requestedFor)}.", it)
    }
    val closed = a.closedAt?.let { at ->
        when (a.status) {
            AppointmentStatus.Declined -> GarageUpdate(a.id, "Request declined", "${a.garage.name}: ${a.declineReason ?: "no reason given"}.", at)
            AppointmentStatus.Cancelled if a.cancelledBy == CancelledBy.Garage -> GarageUpdate(a.id, "Appointment cancelled", "${a.garage.name} cancelled ${formatDayTime(a.time)}.", at)
            AppointmentStatus.CheckedIn -> GarageUpdate(a.id, "Car checked in", "${a.garage.name} has your ${a.vehicle.name}.", at)
            AppointmentStatus.NoShow -> GarageUpdate(a.id, "Appointment missed", "${a.garage.name} marked your car as not brought in.", at)
            else -> null
        }
    }
    listOfNotNull(confirmed, closed)
}.sortedByDescending { it.at }
