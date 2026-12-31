package com.carvolf.carvolfapp.shared.sample

import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.AppointmentStatus
import com.carvolf.carvolfapp.shared.model.Branch
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.CancelledBy
import com.carvolf.carvolfapp.shared.model.DayHours
import com.carvolf.carvolfapp.shared.model.Fuel
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.GarageService
import com.carvolf.carvolfapp.shared.model.Holiday
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.model.WeeklyHours
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Invented people, cars and garages; the car owner and first garage are those in the approved designs. Garage phone
 * numbers are all zeros after the city code, which no real line uses, so a tap on Call can't reach anyone.
 */
object SampleData {
    /** Signs in as a customer who already has a car and appointments. */
    const val RETURNING_EMAIL = "ramesh@example.com"
    /** Made up, and works on sample data only. */
    const val RETURNING_PASSWORD = "Sample-2026"
    /** The one 6-digit code that is refused, to see what a wrong code does. */
    const val WRONG_CODE = "000000"
    internal const val RETURNING_MOBILE = "9829012345"
    const val RETURNING_NAME = "Ramesh Sharma"
    /** Who Continue with Google signs in: a new customer, whose name Google already gave. */
    const val GOOGLE_EMAIL = "asha@example.com"
    internal const val GOOGLE_NAME = "Asha Verma"
    internal const val FULLY_BOOKED = "Fully booked that day"

    val vehicles = listOf(
        Vehicle("vehicle-1", "RJ14CB7781", "Maruti Suzuki", "Swift VXi", Fuel.Petrol, 2021),
    )

    private fun hours(opens: LocalTime, closes: LocalTime, vararg closed: DayOfWeek) = WeeklyHours.daily(opens, closes, closed.toSet())
    private fun rupees(value: Long) = value * 100

    /** A garage whose main branch does everything it offers. */
    private fun garage(
        id: String, name: String, area: String, city: String, pincode: String, address: String, phone: String, hours: WeeklyHours,
        categories: Set<ServiceCategory>, offers: String, services: List<GarageService>, showPrices: Boolean, vararg otherBranches: Branch,
    ): Garage {
        val main = Branch("$id-main", "Main Branch", area, city, pincode, address, phone, hours, services.map { it.id }.toSet())
        return Garage(id, name, main.id, listOf(main) + otherBranches, categories, offers, services, showPrices)
    }

    val garages = listOf(
        garage(
            "garage-1", "Shree Auto Care", "Malviya Nagar", "Jaipur", "302017", "Plot 14, Calgary Road", "+911410000001",
            hours(LocalTime(9, 30), LocalTime(19, 30), DayOfWeek.SUNDAY),
            setOf(ServiceCategory.Periodic, ServiceCategory.Ac, ServiceCategory.Brakes), "Periodic service, AC, brakes",
            listOf(
                GarageService("periodic", "Periodic service", 180, rupees(3499), priceFrom = true),
                GarageService("ac", "AC service", 120, rupees(1899)),
                GarageService("brake-pads", "Brake pads, front", 60, rupees(2250)),
            ),
            showPrices = true,
        ),
        // Has prices but chose not to show them.
        garage(
            "garage-2", "Rajasthan Motors", "Vaishali Nagar", "Jaipur", "302021", "Shop 6, Gandhi Path", "+911410000002",
            hours(LocalTime(10, 0), LocalTime(20, 0), DayOfWeek.SUNDAY),
            setOf(ServiceCategory.BodyWork), "Body work, painting, denting",
            listOf(
                GarageService("dent", "Dent removal", 240, rupees(1500)),
                GarageService("panel-paint", "Painting, one panel", 480, rupees(3200)),
                GarageService("polish", "Polish and wax", 150, rupees(1800)),
            ),
            showPrices = false,
        ),
        garage(
            "garage-3", "Pink City Car Clinic", "Mansarovar", "Jaipur", "302020", "41, Madhyam Marg", "+911410000003",
            hours(LocalTime(9, 30), LocalTime(18, 30), DayOfWeek.THURSDAY),
            setOf(ServiceCategory.Periodic, ServiceCategory.Tyres), "Periodic service, tyres, battery",
            listOf(
                GarageService("periodic", "Periodic service", 180, rupees(2999)),
                GarageService("alignment", "Wheel alignment and balancing", 45, rupees(899)),
                GarageService("battery", "Battery replacement", 30, null),
            ),
            showPrices = true,
        ),
        // No service list: the customer describes the problem.
        garage(
            "garage-4", "Balaji Motor Works", "Sanganer", "Jaipur", "302029", "Near Sanganer Stadium, Tonk Road", "+911410000004",
            hours(LocalTime(9, 0), LocalTime(19, 0), DayOfWeek.SUNDAY),
            setOf(ServiceCategory.Engine), "Engine, clutch, suspension", emptyList(), showPrices = false,
        ),
        garage(
            "garage-5", "Marwar Car Care", "Sardarpura", "Jodhpur", "342003", "9th C Road", "+912910000005",
            hours(LocalTime(9, 0), LocalTime(19, 0), DayOfWeek.SUNDAY),
            setOf(ServiceCategory.Periodic, ServiceCategory.Ac), "Periodic service, AC",
            listOf(
                GarageService("periodic", "Periodic service", 180, rupees(3199)),
                GarageService("ac", "AC service", 90, rupees(1699)),
            ),
            showPrices = true,
            // Offers less, and keeps other hours each day.
            Branch(
                "garage-5-ratanada", "Ratanada", "Ratanada", "Jodhpur", "342011", "Airport Road", "+912910000007",
                WeeklyHours(
                    WeeklyHours.daily(LocalTime(10, 0), LocalTime(17, 0), setOf(DayOfWeek.SUNDAY)).days +
                        (DayOfWeek.SATURDAY to DayHours(LocalTime(10, 0), LocalTime(13, 0))),
                    listOf(Holiday(LocalDate(2027, 1, 14), "Makar Sankranti"), Holiday(LocalDate(2027, 1, 26), "Republic Day")),
                ),
                setOf("periodic"),
            ),
            // Has no service list of its own, and left some of its details empty.
            Branch("garage-5-basni", "Basni", "", "Jodhpur", "", "", "", hours(LocalTime(9, 0), LocalTime(19, 0), DayOfWeek.SUNDAY), emptySet()),
        ),
        garage(
            "garage-6", "Lake City Motors", "Hiran Magri", "Udaipur", "313002", "Sector 4, Main Road", "+912940000006",
            hours(LocalTime(10, 0), LocalTime(19, 30)),
            setOf(ServiceCategory.Periodic, ServiceCategory.Brakes, ServiceCategory.Tyres), "Periodic service, brakes, tyres",
            listOf(
                GarageService("periodic", "Periodic service", 180, rupees(3299)),
                GarageService("brakes", "Brake service, all wheels", 120, rupees(1200)),
            ),
            showPrices = false,
        ),
    )

    private fun openDay(garage: Garage, from: LocalDate, step: Int): LocalDate {
        var day = from
        while (!garage.main.hours.isOpenOn(day)) day = day.plus(step, DateTimeUnit.DAY)
        return day
    }

    /** Placed around [now], so there is always one ahead and a few behind. */
    fun appointments(now: LocalDateTime): List<Appointment> {
        val today = now.date
        val (first, second, third) = garages
        val car = vehicles.first().forAppointment()
        fun before(days: Int) = today.minus(days, DateTimeUnit.DAY)
        val next = openDay(first, today.plus(2, DateTimeUnit.DAY), 1).atTime(10, 0)
        val served = openDay(first, before(180), -1)
        val cancelled = openDay(third, before(60), -1)
        val declined = openDay(second, before(30), -1)
        return listOf(
            Appointment(
                "appointment-1", first.forAppointment(), car, listOf("Periodic service"), null, next, AppointmentStatus.Confirmed,
                requestedAt = before(1).atTime(18, 12), confirmedFor = next, confirmedAt = before(1).atTime(18, 40),
            ),
            Appointment(
                "appointment-2", second.forAppointment(), car, listOf("Dent removal"), null, declined.atTime(12, 0), AppointmentStatus.Declined,
                requestedAt = before(33).atTime(11, 5), closedAt = before(33).atTime(16, 30),
                declineReason = FULLY_BOOKED,
            ),
            Appointment(
                "appointment-3", third.forAppointment(), car, listOf("Wheel alignment and balancing"), null, cancelled.atTime(15, 0), AppointmentStatus.Cancelled,
                requestedAt = before(70).atTime(9, 45), closedAt = before(69).atTime(8, 20), cancelledBy = CancelledBy.Customer, cancelReason = CancelReason.ChangeOfPlans.label,
            ),
            Appointment(
                "appointment-4", first.forAppointment(), car, listOf("Periodic service", "AC service"), null, served.atTime(10, 0), AppointmentStatus.CheckedIn,
                requestedAt = before(190).atTime(19, 2), confirmedFor = served.atTime(10, 0), confirmedAt = before(189).atTime(10, 15), closedAt = served.atTime(10, 8),
            ),
        )
    }
}
