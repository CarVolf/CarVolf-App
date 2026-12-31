package com.carvolf.carvolfapp.app

import com.carvolf.carvolfapp.app.account.AccountViewModel
import com.carvolf.carvolfapp.app.booking.BookViewModel
import com.carvolf.carvolfapp.app.garages.GarageViewModel
import com.carvolf.carvolfapp.app.home.HomeViewModel
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class KoinTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theScreensCanBeMadeWithAndWithoutABranch() {
        val app = koinApplication { modules(appModule(AppEnvironment(sampleData = true)), sampleDataModule) }
        val koin = app.koin
        assertEquals(null, koin.get<BookViewModel> { parametersOf("garage-1", null) }.form.value.branchId)
        assertEquals("branch-2", koin.get<BookViewModel> { parametersOf("garage-1", "branch-2") }.form.value.branchId)
        koin.get<GarageViewModel> { parametersOf("garage-1") }
        koin.get<HomeViewModel>()
        koin.get<AccountViewModel>()
        assertEquals(Session.SignedOut, koin.get<AuthRepository>().session.value)
        app.close()
    }
}
