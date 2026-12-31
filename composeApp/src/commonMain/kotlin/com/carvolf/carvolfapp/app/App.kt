package com.carvolf.carvolfapp.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.carvolf.carvolfapp.app.account.AccountScreen
import com.carvolf.carvolfapp.app.appointments.AppointmentScreen
import com.carvolf.carvolfapp.app.appointments.AppointmentsScreen
import com.carvolf.carvolfapp.app.appointments.NotificationsScreen
import com.carvolf.carvolfapp.app.booking.BookScreen
import com.carvolf.carvolfapp.app.design.CarVolfTheme
import com.carvolf.carvolfapp.app.design.CvIcons
import com.carvolf.carvolfapp.app.design.components.CvBottomNav
import com.carvolf.carvolfapp.app.design.components.CvLoadError
import com.carvolf.carvolfapp.app.design.components.CvLoading
import com.carvolf.carvolfapp.app.design.components.CvScreen
import com.carvolf.carvolfapp.app.design.components.CvTab
import com.carvolf.carvolfapp.app.design.tokens.CvMotion
import com.carvolf.carvolfapp.app.design.tokens.CvSpacing
import com.carvolf.carvolfapp.app.garages.GarageScreen
import com.carvolf.carvolfapp.app.garages.GaragesScreen
import com.carvolf.carvolfapp.app.home.HomeScreen
import com.carvolf.carvolfapp.app.signin.DetailsScreen
import com.carvolf.carvolfapp.app.signin.FingerprintOffer
import com.carvolf.carvolfapp.app.signin.FingerprintViewModel
import com.carvolf.carvolfapp.app.signin.GoogleSignIn
import com.carvolf.carvolfapp.app.signin.LocalGoogleSignIn
import com.carvolf.carvolfapp.app.signin.SignInFlow
import com.carvolf.carvolfapp.app.splash.SplashIntro
import com.carvolf.carvolfapp.app.vehicles.AddVehicleScreen
import com.carvolf.carvolfapp.app.vehicles.VehiclesScreen
import com.carvolf.carvolfapp.shared.data.AuthRepository
import com.carvolf.carvolfapp.shared.data.Session
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable data object HomeRoute
@Serializable data object GaragesRoute
@Serializable data object AppointmentsRoute
@Serializable data object AccountRoute
@Serializable data object VehiclesRoute
@Serializable data object AddVehicleRoute
@Serializable data object NotificationsRoute
@Serializable data object EditDetailsRoute
@Serializable data class GarageRoute(val id: String)
/** [branchId] null: the garage's main branch. */
@Serializable data class BookRoute(val garageId: String, val branchId: String? = null)
@Serializable data class AppointmentRoute(val id: String)

private val TABS = listOf(
    CvTab("Home", CvIcons.House) to HomeRoute,
    CvTab("Garages", CvIcons.Store) to GaragesRoute,
    CvTab("Appointments", CvIcons.CalendarDays) to AppointmentsRoute,
    CvTab("Profile", CvIcons.User) to AccountRoute,
)

internal val screenEnter: EnterTransition = fadeIn(tween(CvMotion.FAST))
internal val screenExit: ExitTransition = fadeOut(tween(CvMotion.FAST))

/**
 * The whole app. What is open follows the session: sign-in, the new customer's details, or the main screens.
 * Without [google] there is no Google button. [playIntro] plays the launch intro over the app first: a fresh launch only,
 * never a recreated activity.
 */
@Composable
fun App(google: GoogleSignIn? = null, playIntro: Boolean = false) {
    CarVolfTheme {
        val auth = koinInject<AuthRepository>()
        val session by auth.session.collectAsStateWithLifecycle()
        // Of the whole app, not of a screen: the offer is made on Sign In and shown on the screen after it.
        val fingerprint = koinViewModel<FingerprintViewModel>()
        val scope = rememberCoroutineScope()
        var wasSignedIn by remember { mutableStateOf(false) }
        LaunchedEffect(session) {
            if (session == Session.SignedOut && wasSignedIn) google?.forget()
            wasSignedIn = session is Session.SignedIn || session is Session.NeedsDetails
        }
        var introShowing by remember { mutableStateOf(playIntro) }
        // The app is built once the intro's picture has settled, so its first composition can't stutter the motion.
        var appVisible by remember { mutableStateOf(!playIntro) }
        // Behind the intro the app loads, but a screen reader doesn't read it.
        Box(if (introShowing) Modifier.clearAndSetSemantics {} else Modifier) {
            if (appVisible) when (val s = session) {
                Session.Checking -> CvScreen { CvLoading() }
                is Session.Unavailable -> CvScreen { CvLoadError(s.message, { scope.launch { auth.reload() } }, Modifier.statusBarsPadding().padding(top = CvSpacing.huge)) }
                Session.SignedOut -> CompositionLocalProvider(LocalGoogleSignIn provides google) { SignInFlow(onSignedIn = fingerprint::offer) }
                is Session.NeedsDetails -> DetailsScreen(onBack = null, onDone = {})
                is Session.SignedIn -> {
                    Main(s)
                    FingerprintOffer(s.customer.email, fingerprint)
                }
            }
        }
        if (introShowing) {
            SplashIntro(ready = session != Session.Checking, onSettled = { appVisible = true }, onFinished = { introShowing = false })
        }
    }
}

private fun NavController.openTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun Main(session: Session.SignedIn) {
    val nav = rememberNavController()
    val bar: @Composable (Any) -> Unit = { route ->
        CvBottomNav(TABS.map { it.first }, TABS.indexOfFirst { it.second == route }, { nav.openTab(TABS[it].second) })
    }
    val back: () -> Unit = { nav.popBackStack() }

    // A new customer goes straight on to adding a car; Back from there is Home.
    var welcomed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (session.isNew && !welcomed) nav.navigate(AddVehicleRoute)
        welcomed = true
    }

    NavHost(nav, startDestination = HomeRoute, enterTransition = { screenEnter }, exitTransition = { screenExit }) {
        composable<HomeRoute> {
            HomeScreen(
                name = session.customer.name,
                onNotifications = { nav.navigate(NotificationsRoute) },
                onVehicles = { nav.navigate(VehiclesRoute) },
                onAddVehicle = { nav.navigate(AddVehicleRoute) },
                onBook = { garageId -> if (garageId == null) nav.openTab(GaragesRoute) else nav.navigate(BookRoute(garageId)) },
                onAppointment = { nav.navigate(AppointmentRoute(it)) },
                onGarage = { nav.navigate(GarageRoute(it)) },
                bottomBar = { bar(HomeRoute) },
            )
        }
        composable<GaragesRoute> { GaragesScreen(onGarage = { nav.navigate(GarageRoute(it)) }, bottomBar = { bar(GaragesRoute) }) }
        composable<AppointmentsRoute> {
            AppointmentsScreen(onAppointment = { nav.navigate(AppointmentRoute(it)) }, onFindGarage = { nav.openTab(GaragesRoute) }, bottomBar = { bar(AppointmentsRoute) })
        }
        composable<AccountRoute> {
            AccountScreen(
                session.customer,
                onEditDetails = { nav.navigate(EditDetailsRoute) },
                onVehicles = { nav.navigate(VehiclesRoute) },
                onAddVehicle = { nav.navigate(AddVehicleRoute) },
                onNotifications = { nav.navigate(NotificationsRoute) },
                onGarage = { nav.navigate(GarageRoute(it)) },
                bottomBar = { bar(AccountRoute) },
            )
        }
        composable<NotificationsRoute> { NotificationsScreen(back, onAppointment = { nav.navigate(AppointmentRoute(it)) }) }
        composable<EditDetailsRoute> { DetailsScreen(onBack = back, onDone = back) }
        composable<VehiclesRoute> { VehiclesScreen(back, onAdd = { nav.navigate(AddVehicleRoute) }) }
        composable<AddVehicleRoute> { AddVehicleScreen(onBack = back, onSaved = back) }
        composable<GarageRoute> { entry -> GarageScreen(entry.toRoute<GarageRoute>().id, back, onBook = { garageId, branchId -> nav.navigate(BookRoute(garageId, branchId)) }) }
        composable<BookRoute> { entry ->
            val route = entry.toRoute<BookRoute>()
            BookScreen(
                route.garageId, route.branchId, back,
                onAddVehicle = { nav.navigate(AddVehicleRoute) },
                // The request is sent: Back from the appointment must not return to the form.
                onSent = { id -> nav.navigate(AppointmentRoute(id)) { popUpTo(HomeRoute) } },
            )
        }
        composable<AppointmentRoute> { entry ->
            AppointmentScreen(entry.toRoute<AppointmentRoute>().id, back, onBookAgain = { nav.navigate(GarageRoute(it)) })
        }
    }
}
