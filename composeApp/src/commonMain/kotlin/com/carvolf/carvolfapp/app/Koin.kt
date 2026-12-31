package com.carvolf.carvolfapp.app

import com.carvolf.carvolfapp.app.account.AccountViewModel
import com.carvolf.carvolfapp.app.appointments.AppointmentViewModel
import com.carvolf.carvolfapp.app.appointments.AppointmentsViewModel
import com.carvolf.carvolfapp.app.booking.BookViewModel
import com.carvolf.carvolfapp.app.garages.GarageViewModel
import com.carvolf.carvolfapp.app.garages.GaragesViewModel
import com.carvolf.carvolfapp.app.home.HomeViewModel
import com.carvolf.carvolfapp.app.signin.DetailsViewModel
import com.carvolf.carvolfapp.app.signin.FingerprintViewModel
import com.carvolf.carvolfapp.app.signin.NoPasswordSaver
import com.carvolf.carvolfapp.app.signin.PasswordSaver
import com.carvolf.carvolfapp.app.signin.SignInViewModel
import com.carvolf.carvolfapp.app.vehicles.AddVehicleViewModel
import com.carvolf.carvolfapp.app.vehicles.VehiclesViewModel
import com.carvolf.carvolfapp.shared.api.ApiBackend
import com.carvolf.carvolfapp.shared.api.TokenStore
import com.carvolf.carvolfapp.shared.data.AppointmentRepository
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.FingerprintRepository
import com.carvolf.carvolfapp.shared.data.GarageRepository
import com.carvolf.carvolfapp.shared.data.VehicleRepository
import com.carvolf.carvolfapp.shared.sample.SampleBackend
import com.carvolf.carvolfapp.shared.signin.FingerprintKey
import com.carvolf.carvolfapp.shared.signin.FingerprintSignIn
import com.carvolf.carvolfapp.shared.signin.NoFingerprintKey
import kotlinx.coroutines.MainScope
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlin.time.Clock

/** [sampleData] shows the sample notices and the debug controls. */
data class AppEnvironment(val sampleData: Boolean, val version: String = "")

/** What the phone brings to signing in. Without either, the choice is not shown. */
class Phone(val fingerprint: FingerprintKey = NoFingerprintKey, val passwords: PasswordSaver = NoPasswordSaver)

/** Every screen's view model. Needs a data module beside it: [apiDataModule] or [sampleDataModule]. */
fun appModule(environment: AppEnvironment, phone: Phone = Phone()) = module {
    single { environment }
    single { phone.passwords }
    single {
        // Sample data forgets its keys when the app closes, so one left from the last run would only be refused.
        if (environment.sampleData) phone.fingerprint.forget()
        FingerprintSignIn(get(), phone.fingerprint)
    }
    viewModelOf(::FingerprintViewModel)
    single<Clock> { Clock.System }
    viewModelOf(::SignInViewModel)
    viewModelOf(::DetailsViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::VehiclesViewModel)
    viewModelOf(::AddVehicleViewModel)
    viewModelOf(::GaragesViewModel)
    viewModel { (id: String) -> GarageViewModel(id, get()) }
    viewModel { (garageId: String, branchId: String?) -> BookViewModel(garageId, branchId, get(), get(), get(), get()) }
    viewModelOf(::AppointmentsViewModel)
    viewModel { (id: String) -> AppointmentViewModel(id, get()) }
    viewModelOf(::AccountViewModel)
}

/** CarVolf's customer API at [baseUrl]. [tokens] is made when it is first needed. */
fun apiDataModule(baseUrl: String, userAgent: String, tokens: () -> TokenStore) = module {
    single { ApiBackend(baseUrl, userAgent, tokens(), MainScope()) } binds arrayOf(AuthRepository::class, FingerprintRepository::class, VehicleRepository::class, GarageRepository::class, AppointmentRepository::class)
}

/** In-memory data for debug builds. */
val sampleDataModule = module {
    single { SampleBackend(get()) } binds arrayOf(AuthRepository::class, FingerprintRepository::class, VehicleRepository::class, GarageRepository::class, AppointmentRepository::class)
}
