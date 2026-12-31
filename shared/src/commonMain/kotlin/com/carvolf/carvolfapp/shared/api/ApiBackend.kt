package com.carvolf.carvolfapp.shared.api

import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.BookingRequest
import com.carvolf.carvolfapp.shared.data.DataException
import com.carvolf.carvolfapp.shared.data.FingerprintEnded
import com.carvolf.carvolfapp.shared.data.FingerprintRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.PasswordTicket
import com.carvolf.carvolfapp.shared.data.Session
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.model.Appointment
import com.carvolf.carvolfapp.shared.model.CancelReason
import com.carvolf.carvolfapp.shared.model.Customer
import com.carvolf.carvolfapp.shared.model.Garage
import com.carvolf.carvolfapp.shared.model.NewVehicle
import com.carvolf.carvolfapp.shared.model.ServiceCategory
import com.carvolf.carvolfapp.shared.model.Vehicle
import com.carvolf.carvolfapp.shared.validation.Email
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.Registration
import io.ktor.client.engine.HttpClientEngine
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.JsonElement
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * CarVolf's customer API (docs/architecture/customer-api-v1.md in API-CarVolf). One for the whole app, used from the
 * main thread only. [scope] lives as long as the app: it reads a saved sign-in on opening, and tells the server about a
 * sign-out after the screens are gone.
 */
class ApiBackend internal constructor(
    baseUrl: String,
    userAgent: String,
    private val tokens: TokenStore,
    private val scope: CoroutineScope,
    engine: HttpClientEngine,
    private val newKey: () -> String,
) : AuthRepository, FingerprintRepository, VehicleRepository, GarageRepository, AppointmentRepository {

    @OptIn(ExperimentalUuidApi::class)
    constructor(baseUrl: String, userAgent: String, tokens: TokenStore, scope: CoroutineScope) :
        this(baseUrl, userAgent, tokens, scope, apiEngine(), { Uuid.random().toString() })

    private val client = CustomerClient(baseUrl, userAgent, engine)
    private var token: String? = tokens.read()

    private val sessionState = MutableStateFlow(if (token == null) Session.SignedOut else Session.Checking)
    override val session: StateFlow<Session> = sessionState.asStateFlow()

    init {
        if (token != null) scope.launch { reload() }
    }

    private suspend fun <T, R> send(
        method: HttpMethod, path: String, answer: KSerializer<T>, body: String? = null, idempotencyKey: String? = null, read: (T) -> R,
    ): R {
        val sent = token
        try {
            return client.send(method, path, sent, answer, body, idempotencyKey, read)
        } catch (e: ApiException) {
            // Only the token that was refused: a late answer must not end a newer sign-in.
            if (e.status == 401 && sent != null && sent == token) forget()
            throw e
        }
    }

    /** For calls whose answer holds nothing the app needs. */
    private suspend fun tell(method: HttpMethod, path: String, body: String? = null) = send(method, path, JsonElement.serializer().nullable, body) { }

    private fun forget() {
        token = null
        unanswered = null
        tokens.clear()
        sessionState.value = Session.SignedOut
    }

    // Sign-in

    /** The server decides whether anything is still missing: it knows what is saved for this email. */
    private fun show(answer: SessionDto, isNew: Boolean) {
        val (email, mobile, name) = answer.customer.run { Triple(email, Mobile.normalise(mobile.orEmpty()), name) }
        sessionState.value = when (answer.state) {
            "signed_in" -> Session.SignedIn(Customer(email, mobile, name), isNew)
            else -> Session.NeedsDetails(email, name, mobile)
        }
    }

    override suspend fun reload() {
        val asked = token ?: return
        if (sessionState.value is Session.Unavailable) sessionState.value = Session.Checking
        try {
            val answer = send(HttpMethod.Get, "me", SessionDto.serializer()) { it }
            if (asked == token) show(answer, isNew = false)
        } catch (e: DataException) {
            // Never from a signed-in screen: that would close whatever the customer has open.
            if (asked == token && sessionState.value == Session.Checking) sessionState.value = Session.Unavailable(e.message)
        }
    }

    override suspend fun requestCode(email: String) =
        tell(HttpMethod.Post, "auth/code", client.encode(EmailBody.serializer(), EmailBody(Email.normalise(email))))

    override suspend fun verifyCode(email: String, code: String): PasswordTicket =
        send(HttpMethod.Post, "auth/password/verify", TicketDto.serializer(), client.encode(CodeBody.serializer(), CodeBody(Email.normalise(email), code))) { PasswordTicket(it.ticket) }

    override suspend fun setPassword(ticket: PasswordTicket, password: String) =
        enter("auth/password", client.encode(PasswordBody.serializer(), PasswordBody(ticket.value, password)))

    override suspend fun signIn(email: String, password: String) =
        enter("auth/sign-in", client.encode(SignInBody.serializer(), SignInBody(Email.normalise(email), password)))

    override suspend fun signInWithGoogle(idToken: String) =
        enter("auth/google", client.encode(GoogleBody.serializer(), GoogleBody(idToken)))

    /** Every way in ends here: the answer is the session with its token. */
    private suspend fun enter(path: String, body: String) {
        val (answer, new) = send(HttpMethod.Post, path, SessionDto.serializer(), body) { it to requireNotNull(it.token) }
        val old = token
        token = new
        tokens.save(new)
        if (old != null) end(old)
        show(answer, isNew = false)
    }

    // The phone's fingerprint key

    override suspend fun enrol(publicKey: String) = tell(HttpMethod.Post, "auth/fingerprint", client.encode(KeyBody.serializer(), KeyBody(publicKey)))
    override suspend fun forgetKey(publicKey: String) = tell(HttpMethod.Post, "auth/fingerprint/forget", client.encode(KeyBody.serializer(), KeyBody(publicKey)))

    override suspend fun challenge(publicKey: String): String = try {
        send(HttpMethod.Post, "auth/fingerprint/challenge", ChallengeDto.serializer(), client.encode(KeyBody.serializer(), KeyBody(publicKey))) { it.challenge }
    } catch (e: ApiException) {
        throw if (e.code == "fingerprint_refused") FingerprintEnded() else e
    }

    override suspend fun signInWithKey(publicKey: String, challenge: String, signature: String) = try {
        enter("auth/fingerprint/sign-in", client.encode(ProofBody.serializer(), ProofBody(publicKey, challenge, signature)))
    } catch (e: ApiException) {
        // Here it can just mean that the prompt was open too long. If the key has ended, the next challenge says so.
        throw if (e.code == "fingerprint_refused") DataException("That took too long. Try again.", DataException.Kind.Rejected) else e
    }

    override suspend fun saveDetails(name: String, mobile: String, consentVersion: String?) {
        val asked = token
        val body = DetailsBody(name.trim(), Mobile.normalise(mobile), consentVersion)
        val answer = send(HttpMethod.Patch, "me", SessionDto.serializer(), client.encode(DetailsBody.serializer(), body)) { it }
        if (asked != token) return
        val before = sessionState.value
        show(answer, isNew = before is Session.NeedsDetails || (before as? Session.SignedIn)?.isNew == true)
    }

    /** Signed out here at once, whatever the connection. The server is told if it can be reached. */
    override suspend fun signOut() {
        val old = token
        forget()
        if (old != null) end(old)
    }

    /** Tells the server that a sign-in is over, if it can be reached. */
    private fun end(old: String) {
        scope.launch {
            try { client.send(HttpMethod.Post, "auth/sign-out", old, JsonElement.serializer().nullable) { } } catch (_: DataException) { }
        }
    }

    override suspend fun deleteAccount() {
        tell(HttpMethod.Delete, "me")
        forget()
    }

    // Vehicles

    override suspend fun vehicles(): List<Vehicle> = send(HttpMethod.Get, "vehicles", ListSerializer(VehicleDto.serializer())) { list -> list.map { it.toModel() } }

    override suspend fun add(vehicle: NewVehicle): Vehicle {
        val body = VehicleBody(Registration.normalise(vehicle.registration), vehicle.make, vehicle.model, vehicle.fuel.label)
        return send(HttpMethod.Post, "vehicles", VehicleDto.serializer(), client.encode(VehicleBody.serializer(), body)) { it.toModel() }
    }

    override suspend fun makeCurrent(id: String) = tell(HttpMethod.Post, "vehicles/${id.encodeURLPathPart()}/current")
    override suspend fun remove(id: String) = tell(HttpMethod.Delete, "vehicles/${id.encodeURLPathPart()}")

    // Garages

    override suspend fun search(query: String, category: ServiceCategory?): List<Garage> {
        val body = client.encode(SearchBody.serializer(), SearchBody(query.trim(), category?.label))
        return send(HttpMethod.Post, "garages/search", ListSerializer(GarageDto.serializer()), body) { list -> list.map { it.toModel() } }
    }

    override suspend fun garage(id: String): Garage = send(HttpMethod.Get, "garages/${id.encodeURLPathPart()}", GarageDto.serializer()) { it.toModel() }
    override suspend fun yourGarage(): Garage? = send(HttpMethod.Get, "garages/recent", GarageDto.serializer().nullable) { it?.toModel() }
    override suspend fun register(id: String) = tell(HttpMethod.Post, "garages/${id.encodeURLPathPart()}/registration", "{}")

    // Appointments

    override suspend fun appointments(): List<Appointment> = send(HttpMethod.Get, "appointments", ListSerializer(AppointmentDto.serializer())) { list -> list.map { it.toModel() } }
    override suspend fun appointment(id: String): Appointment = send(HttpMethod.Get, "appointments/${id.encodeURLPathPart()}", AppointmentDto.serializer()) { it.toModel() }

    private class Unanswered(val body: String, val key: String)

    /** The last booking nobody knows the outcome of. The same one sent again carries the same key, so it can't book twice. */
    private var unanswered: Unanswered? = null

    override suspend fun request(booking: BookingRequest): Appointment {
        // Sorted, because the same services ticked in another order are the same booking.
        val body = client.encode(
            BookingBody.serializer(),
            booking.run { BookingBody(garageId, branchId, vehicleId, serviceIds.sorted(), problem?.trim(), preferredTime.toString()) },
        )
        val attempt = unanswered?.takeIf { it.body == body } ?: Unanswered(body, newKey())
        unanswered = attempt
        return try {
            send(HttpMethod.Post, "appointments", AppointmentDto.serializer(), body, attempt.key) { it.toModel() }.also { settled(attempt) }
        } catch (e: ApiException) {
            // Refused: the next try is a new request, or the API would repeat the refusal. "In progress" is no refusal:
            // an earlier try is still running, and a new key would book a second time.
            if (e.status != null && e.status < 500 && e.code != "request_in_progress") settled(attempt)
            throw e
        }
    }

    private fun settled(attempt: Unanswered) {
        if (unanswered === attempt) unanswered = null
    }

    override suspend fun cancel(id: String, reason: CancelReason): Appointment =
        send(HttpMethod.Post, "appointments/${id.encodeURLPathPart()}/cancel", AppointmentDto.serializer(), client.encode(CancelBody.serializer(), CancelBody(reason.label))) { it.toModel() }
}
