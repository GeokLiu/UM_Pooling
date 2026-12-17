package com.fopgang.umpooling.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.fopgang.umpooling.ui.components.LocalCommuterNavigationPadding
import com.fopgang.umpooling.R
import com.fopgang.umpooling.ai.VoiceRequestScreen
import com.fopgang.umpooling.data.CampusLocationProvider
import java.time.temporal.ChronoUnit
import com.fopgang.umpooling.auth.*
import com.fopgang.umpooling.booking.*
import com.fopgang.umpooling.booking.DemoRideIds
import com.fopgang.umpooling.booking.RideMatchScreen
import com.fopgang.umpooling.booking.BookingConfirmationScreen
import com.fopgang.umpooling.booking.OfferRideScreen
import com.fopgang.umpooling.booking.ScheduleRideScreen
import com.fopgang.umpooling.booking.ConfirmedTripTicketScreen
import com.fopgang.umpooling.booking.RequestFutureRideScreen
import com.fopgang.umpooling.home.HomeScreen
import com.fopgang.umpooling.notifications.LiveNotificationScreen
import com.fopgang.umpooling.matching.SavedRoutesScreen
import com.fopgang.umpooling.profile.DemoProfileGateway
import com.fopgang.umpooling.profile.DisplayPreferences
import com.fopgang.umpooling.profile.DisplaySettingsScreen
import com.fopgang.umpooling.profile.ProfileEditScreen
import com.fopgang.umpooling.profile.ProfileScreen
import com.fopgang.umpooling.profile.ProfileViewModel
import com.fopgang.umpooling.data.repository.ProfileRepository
import com.fopgang.umpooling.safety.*
import com.fopgang.umpooling.ui.components.CommuterNavigation
import com.fopgang.umpooling.ui.components.CommuterTab
import com.fopgang.umpooling.ui.components.LoadingState
import com.fopgang.umpooling.ui.components.PeachBackground
import com.fopgang.umpooling.ui.matching.FeedScreen
import java.time.Instant
import com.fopgang.umpooling.chat.ChatScreen
import com.fopgang.umpooling.dashboard.GreenCommuterTierScreen
import com.fopgang.umpooling.dashboard.SustainabilityDashboardScreen
import com.fopgang.umpooling.notifications.NotificationPreferences
import com.fopgang.umpooling.notifications.NotificationSettingsScreen

import android.net.Uri
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import java.time.Clock
import com.fopgang.umpooling.coordination.*
import androidx.compose.ui.platform.LocalContext

/** Session access is decided before rendering destinations, including restored history. */
@Composable
internal fun UMPoolingApp(
    authViewModel: AuthViewModel,
    displayPreferences: State<DisplayPreferences>,
    saveDisplayPreferences: (DisplayPreferences) -> Unit
) {
    val state by authViewModel.state.collectAsState()
    if (state.access == AuthAccess.Restoring) {
        PeachBackground { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingState() } }
        return
    }
    val scopeKey = when (val access = state.access) {
        is AuthAccess.Authenticated -> "user/" + access.user.id
        is AuthAccess.VerificationRequired -> "verify/" + access.email
        AuthAccess.Demo -> "demo"
        else -> "signed-out"
    }
    // Discard the prior account's back stack and form state on every access-boundary change.
    key(scopeKey) { UMPoolingContent(authViewModel, state, displayPreferences, saveDisplayPreferences) }
}

@Composable
private fun UMPoolingContent(
    authViewModel: AuthViewModel,
    authState: AuthUiState,
    displayPreferences: State<DisplayPreferences>,
    saveDisplayPreferences: (DisplayPreferences) -> Unit
) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTab = CommuterTab.entries.firstOrNull { it.route == currentRoute }
    val start = when(authState.access) {
        is AuthAccess.Authenticated, AuthAccess.Demo -> "home"
        is AuthAccess.VerificationRequired -> "verify"
        else -> "welcome"
    }
    val demo = authState.access == AuthAccess.Demo
    val protected = demo || authState.access is AuthAccess.Authenticated
    var notice by rememberSaveable { mutableIntStateOf(0) }
    var pendingOffer by rememberSaveable(stateSaver = OfferRideDraftSaver) { mutableStateOf(OfferRideDraft()) }
    var criteria by rememberSaveable(stateSaver = FindRideCriteriaSaver) { mutableStateOf(FindRideCriteria()) }
    var transcript by rememberSaveable { mutableStateOf("") }
    var voiceHasDate by rememberSaveable { mutableStateOf(false) }
    var voiceHasTime by rememberSaveable { mutableStateOf(false) }
    var pendingGroups by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var activeBooking by rememberSaveable { mutableStateOf<String?>(null) }
    var completed by rememberSaveable { mutableStateOf(false) }
    var cancelled by rememberSaveable { mutableStateOf(false) }
    var bookedSeats by rememberSaveable { mutableIntStateOf(1) }
    val owner=(authState.access as? AuthAccess.Authenticated)?.user?.id
    val context=LocalContext.current
    val accountStoreOwner=remember {
        object: androidx.lifecycle.ViewModelStoreOwner {
            override val viewModelStore=androidx.lifecycle.ViewModelStore()
        }
    }
    DisposableEffect(accountStoreOwner) { onDispose {accountStoreOwner.viewModelStore.clear()} }
    val accountViewModel: AccountViewModel = androidx.lifecycle.viewmodel.compose.viewModel(viewModelStoreOwner=accountStoreOwner,key="account/"+(owner ?: "demo"),
        factory=object: androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T: androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return AccountViewModel(AccountStorage(context.applicationContext,owner ?: "demo"), owner) as T
            }
        })
    val profileViewModel: ProfileViewModel = androidx.lifecycle.viewmodel.compose.viewModel(viewModelStoreOwner=accountStoreOwner,key="profile/"+(owner ?: "demo"),
        factory=object: androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T: androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ProfileViewModel(if(owner!=null) ProfileRepository() else DemoProfileGateway()) as T
            }
        })
    val profile by profileViewModel.state.collectAsState()
    var impact by remember(owner) { mutableStateOf<com.fopgang.umpooling.data.repository.PersonalImpact?>(null) }
    var impactLoaded by remember(owner) { mutableStateOf(false) }
    val routeEntry by nav.currentBackStackEntryAsState()
    LaunchedEffect(owner, routeEntry?.destination?.route) {
        if (owner != null) {
            profileViewModel.load()
            impactLoaded = false
            impact = null
            com.fopgang.umpooling.data.repository.ImpactRepository().personal()
                .onSuccess { impact = it; impactLoaded = true }
        }
    }
    val account by accountViewModel.state.collectAsState()
    val notificationPreferences=account.preferences
    val savePreferences:(NotificationPreferences)->Unit=accountViewModel::savePreferences
    LaunchedEffect(account.saveFailed) {
        if(account.saveFailed) {notice=R.string.not_connected;accountViewModel.dismissError()}
    }
    val link by com.fopgang.umpooling.notifications.NotificationLinks.pending.collectAsState()
    val unavailable: () -> Unit = { notice = R.string.not_connected }
    val message: (Int) -> Unit = { notice = it }
    val navigate: (String) -> Unit = navigate@{ requested ->
        if(requested == "demo") { authViewModel.enterDemo(); return@navigate }
        val legacy = when(requested) {
            "ticket" -> "my_trips"
            "request_current_ride" -> if (demo) BookingRoute.OfferDetails(DemoRideIds.HOME_OFFER).encode() else "find_ride"
            else -> requested
        }
        val booking = BookingRoute.decode(legacy)
        val destination = if(booking != null) {
            val prefix = when(booking) {
                is BookingRoute.OfferDetails -> "offer_details"
                is BookingRoute.Confirmation -> "booking_confirmation"
                is BookingRoute.Ticket -> "confirmed_ticket"
            }
            prefix + "/" + Uri.encode(booking.resourceId)
        } else legacy
        val gated = authState.access.destinationFor(destination)
        nav.navigate(gated) {
            launchSingleTop = true
            if(gated in setOf("home","my_trips","notifications","profile","dashboard")) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                restoreState = true
            } else if(gated in setOf("find_ride","offer_ride","search_rides") &&
                nav.currentDestination?.route in setOf("find_ride","offer_ride","search_rides")) {
                popUpTo(nav.currentDestination!!.id) { inclusive = true; saveState = true }
                restoreState = true
            }
        }
    }
    val back: () -> Unit = { nav.popBackStack(); Unit }
    val home: () -> Unit = {
        if (!nav.popBackStack("home", inclusive = false)) {
            navigate("home")
        }
    }
    val openOffer: (String) -> Unit = { navigate(BookingRoute.OfferDetails(it).encode()) }
    LaunchedEffect(link,owner) {if(owner!=null && link!=null) navigate("notification_open")}
    val showNavigation = protected && (selectedTab != null || currentRoute == "dashboard")
    var navigationHeight by remember { mutableIntStateOf(0) }
    val navigationPadding = if (showNavigation) with(LocalDensity.current) { navigationHeight.toDp() } else 0.dp
    CompositionLocalProvider(LocalCommuterNavigationPadding provides navigationPadding) {
    PeachBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if(demo) Row(Modifier.fillMaxWidth().padding(horizontal=16.dp), verticalAlignment=Alignment.CenterVertically) {
                Text(stringResource(R.string.auth_demo_banner),Modifier.weight(1f))
                TextButton(authViewModel::logout) { Text(stringResource(R.string.auth_exit_demo)) }
            }
            if(authState.busy && protected) LinearProgressIndicator(Modifier.fillMaxWidth())
            Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().weight(1f)) {
            NavHost(navController=nav, startDestination=start, modifier=Modifier.fillMaxSize()) {
                if(!protected && authState.access !is AuthAccess.VerificationRequired) {
                    composable("welcome") { WelcomeScreen(navigate) }
                    composable("login") { AuthScreen(false,navigate,back,message,authState) { authViewModel.submit(false,it) } }
                    composable("register") { AuthScreen(true,navigate,back,message,authState) { authViewModel.submit(true,it) } }
                    composable("forgot") {
                        ForgotPasswordScreen(navigate,back,authState,authViewModel::requestReset,authViewModel::completeReset)
                    }
                } else if(authState.access is AuthAccess.VerificationRequired) {
                    composable("verify") { VerificationScreen(authViewModel::logout,message,navigate,authState,authViewModel::verify,authViewModel::resend) }
                } else {
                    composable("home") {
                        HomeScreen(
                            navigate, unavailable,
                            onSearch = { criteria = it; navigate("find_ride") },
                            showSampleRide = demo,
                            profileName = profile.profile?.displayName,
                        )
                    }
                    composable("find_ride") {
                        FeedScreen(
                            onOfferClicked = { offer -> offer.tripOfferId?.let(openOffer) },
                            onBack = home,
                            onNeedRide = { navigate("search_rides") },
                            onOfferRide = { navigate("offer_ride") }
                        )
                    }
                    composable("search_rides") {
                        ScheduleRideScreen(
                            back = home,
                            onModeChange = { navigate("offer_ride") },
                            onFind = {
                                criteria = it
                                navigate("live_offers")
                            },
                            initialCriteria = criteria,
                            requestText = transcript,
                            onAvailableRides = { navigate("find_ride") },
                            onOfferRide = { navigate("offer_ride") }
                        )
                    }
                    composable("offer_ride") {
                        OfferRideScreen(
                            back = home,
                            onModeChange = { navigate("search_rides") },
                            onPost = { pendingOffer = it; if (demo) navigate("posted_offer") },
                            onOfferCreated = { navigate("my_trips") },
                            initialDraft = pendingOffer,
                            onAvailableRides = { navigate("find_ride") },
                            onNeedRide = { navigate("search_rides") }
                        )
                    }
                    composable("posted_offer") {
                        FlowDestination("Offer preview",back,"Demo offer only. A live post requires the ride repository.",
                            listOf("View offer" to { openOffer(DemoRideIds.HOME_OFFER) }, stringResource(R.string.home) to home))
                    }
                    composable("live_offers") {
                        if (owner != null) {
                            val now = Instant.now()
                            FeedScreen(
                                onOfferClicked = { offer -> offer.tripOfferId?.let(openOffer) },
                                onBack = home,
                                onNeedRide = { navigate("search_rides") },
                                onOfferRide = { navigate("offer_ride") },
                                offerFilter = { offer ->
                                    val departure = offer.departureInstant()
                                    offer.tripOfferId != null && offer.driverId != owner &&
                                        offer.availableSeats >= criteria.seats &&
                                        departure != null && departure.isAfter(now) &&
                                        departure.atZone(CAMPUS_ZONE).toLocalDate() == criteria.departureDate
                                },
                            )
                        }
                    }
                    composable("voice_offers") {
                        val pickup = voiceZoneIds(criteria.origin.name)
                        val destination = voiceZoneIds(criteria.destination.name)
                        FeedScreen(
                            allowDemoFallback = demo,
                            onOfferClicked = { offer -> offer.tripOfferId?.let(openOffer) },
                            onBack = back,
                            onNeedRide = { navigate("search_rides") },
                            onOfferRide = { navigate("offer_ride") },
                            offerFilter = { offer ->
                                val departure = offer.departureInstant()?.atZone(CAMPUS_ZONE)
                                offer.tripOfferId != null && offer.driverId != owner &&
                                    offer.availableSeats >= criteria.seats &&
                                    (pickup == null || offer.originZone in pickup) &&
                                    (destination == null || offer.destinationZone in destination) &&
                                    departure != null && (!voiceHasDate || departure.toLocalDate() == criteria.departureDate) &&
                                    (!voiceHasTime || kotlin.math.abs(ChronoUnit.MINUTES.between(
                                        criteria.departureTime, departure.toLocalTime()
                                    )) <= 60)
                            },
                        )
                    }
                    composable("immediate_results") {
                        FlowDestination(stringResource(R.string.live_offer_feed),back,"Immediate ride results · demo listings",
                            listOf("View driver and ride details" to { openOffer(DemoRideIds.HOME_OFFER) },
                                "Adjust search" to back,"Save a route" to { navigate("saved") },
                                "Request a ride" to unavailable))
                    }
                    composable("request_future_ride") {
                        ScheduleRideScreen(
                            back = home,
                            onModeChange = { navigate("offer_ride") },
                            onFind = { criteria = it },
                            onRequestCreated = { navigate("my_trips") },
                            initialCriteria = criteria,
                            onAvailableRides = { navigate("find_ride") },
                            onOfferRide = { navigate("offer_ride") }
                        )
                    }
                    composable("offer_details/{id}",arguments=listOf(navArgument("id"){type=NavType.StringType})) { entry ->
                        val id=entry.arguments!!.getString("id")!!
                        if (!demo && owner != null) {
                            LiveBookingScreen(
                                id, owner, criteria, reviewing = false, back = back,
                                onReview = { navigate(BookingRoute.Confirmation(id).encode()) },
                                onBooked = {}, onMyTrips = { navigate("my_trips") },
                            )
                        } else {
                            RideMatchScreen(id,back,{ navigate(BookingRoute.Confirmation(it).encode()) },
                                { navigate("chat/offer/"+Uri.encode(it)) },unavailable)
                        }
                    }
                    composable("booking_confirmation/{id}",arguments=listOf(navArgument("id"){type=NavType.StringType})) { entry ->
                        val id=entry.arguments!!.getString("id")!!
                        if (!demo && owner != null) {
                            LiveBookingScreen(
                                id, owner, criteria, reviewing = true, back = back, onReview = {},
                                onBooked = { bookingId ->
                                    nav.navigate("my_trips") { popUpTo("home"); launchSingleTop = true }
                                    navigate(BookingRoute.Ticket(bookingId).encode())
                                },
                                onMyTrips = { navigate("my_trips") },
                            )
                        } else {
                            BookingConfirmationScreen(id,back,{
                                if(demo) {
                                    completed=false;cancelled=false;bookedSeats=criteria.seats
                                    nav.navigate("my_trips") { popUpTo("home"); launchSingleTop=true }
                                    navigate(BookingRoute.Ticket(DemoRideIds.CONFIRMED_BOOKING).encode())
                                } else unavailable()
                            },{ navigate("chat/offer/"+Uri.encode(it)) },unavailable, requestedSeats=criteria.seats)
                        }
                    }
                    composable("confirmed_ticket/{id}",arguments=listOf(navArgument("id"){type=NavType.StringType})) { entry ->
                        val id=entry.arguments!!.getString("id")!!
                        if(!demo && owner!=null) LiveTripsScreen(owner,back,navigate,bookingId=id)
                        else ConfirmedTripTicketScreen(id,back,{navigate("chat/booking/"+Uri.encode(it))},{
                            if(activeBooking==it) navigate("sos/"+Uri.encode(it)) else navigate("active_trip/"+Uri.encode(it))
                        },reservedSeats=bookedSeats)
                    }
                    composable("my_trips") {
                        if(!demo && owner!=null) LiveTripsScreen(owner,back,navigate)
                        else {
                        val cards=demoTripItems().filterNot {it.status==MyTripStatus.Active && (completed || cancelled)}.map {item->
                            if(item.status==MyTripStatus.Confirmed) item.copy(
                                seats=bookedSeats,
                                status=when {cancelled->MyTripStatus.Cancelled;completed->MyTripStatus.Completed;else->item.status},
                                detailRoute=when {cancelled->"cancelled_trip";completed->"review";else->item.detailRoute})
                            else item
                        } + pendingGroups.map {id->
                            MyTripItem("group/"+id,MyTripStatus.Pending,stringResource(R.string.trips_pickup_group),id,
                                summary=stringResource(R.string.trips_no_driver),detailRoute="pending_group/"+Uri.encode(id))
                        }
                        MyTripsScreen(cards,navigate={route->
                            if(route=="active_trip/demo-active") activeBooking="demo-active"
                            navigate(route)
                        },onSos={_->
                            activeBooking="demo-active"
                            message(R.string.sos_demo)
                        })
                        }
                    }
                    composable("pending_group/{id}",arguments=listOf(navArgument("id"){type=NavType.StringType})) {
                        FlowDestination("Pending group",back,"No driver assigned. No seat has been reserved.",
                            listOf(stringResource(R.string.my_trips) to {navigate("my_trips")},"Adjust search" to {navigate("find_ride")}))
                    }
                    composable("active_trip/{id}",arguments=listOf(navArgument("id"){type=NavType.StringType})) { entry ->
                        val id=entry.arguments!!.getString("id")!!
                        FlowDestination("Trip status",back,if(activeBooking==id) "Active demo trip" else "The driver must start the trip before SOS is available.",
                            if(demo) listOf("Start demo trip" to {if(!completed && !cancelled) activeBooking=id else unavailable()},
                                "Cancel demo trip" to {activeBooking=null;cancelled=true;navigate("my_trips")},
                                "SOS" to {if(activeBooking==id) navigate("sos/"+Uri.encode(id)) else unavailable()},
                                "Complete demo trip" to {if(activeBooking==id){activeBooking=null;completed=true;navigate("review")} else unavailable()})
                            else emptyList())
                    }
                    composable("cancelled_trip") { FlowDestination("Cancelled trip",back,"This demo record is cancelled.",emptyList()) }
                    composable("notifications") {
                        if(!demo && owner!=null) LiveNotificationScreen(owner,back,navigate)
                        else com.fopgang.umpooling.notifications.DemoNotificationScreen(back,navigate)
                    }
                    composable("notification_open") { if(owner!=null) LiveNotificationScreen(owner,back,navigate,link?.payload) }
                    composable("driver_offer/{id}") {entry->if(owner!=null) LiveTripsScreen(owner,back,navigate,offerId=entry.arguments?.getString("id"))}
                    composable("trip/{id}") {entry->if(owner!=null) LiveTripsScreen(owner,back,navigate,tripId=entry.arguments?.getString("id"))}
                    composable("trip_impact/{id}") { entry ->
                        if (owner != null) TripImpactScreen(owner, entry.arguments?.getString("id").orEmpty(), back) {
                            navigate("dashboard")
                        }
                    }
                    composable(
                        "sos_trip/{id}?prepared={prepared}",
                        arguments = listOf(
                            navArgument("prepared") {
                                type = NavType.BoolType
                                defaultValue = false
                            }
                        )
                    ) { entry ->
                        if (owner != null) {
                            LiveTripsScreen(
                                owner = owner,
                                back = back,
                                navigate = navigate,
                                tripId = entry.arguments?.getString("id"),
                                sos = true,
                                sosPrepared = entry.arguments?.getBoolean("prepared") == true,
                                emergencyContact = profile.contact
                            )
                        }
                    }
                    composable("chat/trip/{id}") {entry->if(owner!=null) LiveChatScreen(owner,ConversationKind.TRIP,entry.arguments!!.getString("id")!!,back)}
                    composable("profile") {
                        LaunchedEffect(Unit) { profileViewModel.refreshImpact() }
                        ProfileScreen(navigate,unavailable,message,
                        notificationPreferences.push,{savePreferences(notificationPreferences.copy(push=it))},authViewModel::logout,
                        name=profile.profile?.displayName,role=profile.profile?.usersRole,impact=profile.impact,
                        email=profile.profile?.usersEmail, notificationsEditable=account.pushReady && !account.pushBusy) }
                    composable("interface_display") {
                        DisplaySettingsScreen(displayPreferences.value, saveDisplayPreferences, back)
                    }
                    composable("profile_setup") { ProfileEditScreen(profile,{profileViewModel.clearMessages();back()},profileViewModel::edit,profileViewModel::save,profileViewModel::load) }
                    composable("emergency_contacts") { EmergencyContactScreen(owner ?: "demo",profile,{profileViewModel.clearMessages();back()},profileViewModel::saveContact,profileViewModel::load) }
                    composable("saved") { SavedRoutesScreen(back,unavailable,onNavigate=navigate,initialRoutes=account.routes,showSamples=demo,onRoutesChanged=accountViewModel::saveRoutes) }
                    composable("voice") {
                        VoiceRequestScreen(
                            back = back,
                            unavailable = unavailable,
                            onManual = { transcript = it; navigate("search_rides") },
                            onConfirmCriteria = { newCriteria, query, hasDate, hasTime ->
                                transcript = query
                                criteria = newCriteria
                                voiceHasDate = hasDate
                                voiceHasTime = hasTime
                                navigate("voice_offers")
                            }
                        )
                    }
                    listOf("chat","chat/offer/{id}","chat/booking/{id}").forEach { path ->
                        composable(path) { entry ->
                            if(!demo && owner!=null && path=="chat/booking/{id}") LiveChatScreen(owner,ConversationKind.BOOKING,entry.arguments!!.getString("id")!!,back)
                            else if(!demo) FlowDestination("Conversation",back,"Open an existing booking or active trip to chat.",emptyList())
                            else ChatScreen(back,unavailable,conversationId=path+"/"+entry.arguments?.getString("id").orEmpty())
                        }
                    }
                    composable("sos/{id}") { entry ->
                        if(activeBooking==entry.arguments?.getString("id")) SosScreen(back,message)
                        else FlowDestination("SOS unavailable",back,"SOS is available during an active trip.",emptyList())
                    }

                    composable("review") {
                        ReviewScreen(
                            back = home,
                            message = message,
                            onSubmit = { _ ->
                                if (demo) home() else unavailable()
                            }
                        )
                    }

                    composable(
                        route = "review_trip/{tripId}/{revieweeId}",
                        arguments = listOf(
                            navArgument("tripId") {
                                type = NavType.StringType
                            },
                            navArgument("revieweeId") {
                                type = NavType.StringType
                            }
                        )
                    ) { entry ->
                        val tripId = entry.arguments?.getString("tripId")
                        val revieweeId = entry.arguments?.getString("revieweeId")

                        if (
                            !demo &&
                            owner != null &&
                            !tripId.isNullOrBlank() &&
                            !revieweeId.isNullOrBlank()
                        ) {
                            LiveRatingScreen(
                                owner = owner,
                                tripId = tripId,
                                revieweeId = revieweeId,
                                back = back,
                                message = message
                            )
                        } else {
                            FlowDestination(
                                "Review unavailable",
                                back,
                                "A valid completed trip is required.",
                                emptyList()
                            )
                        }
                    }
                    composable("dashboard") {
                        SustainabilityDashboardScreen(navigate, owner = owner, demo = demo,
                            staff = profile.profile?.usersRole == "staffAnalyst")
                    }
                    composable("tier") { GreenCommuterTierScreen(demo = demo, back = back) }
                    composable("notification_settings") {
                        LaunchedEffect(Unit) { accountViewModel.refreshPushPreferences() }
                        NotificationSettingsScreen(
                            preferences = notificationPreferences, change = savePreferences, back = back,
                            live = owner != null, ready = account.pushReady, busy = account.pushBusy,
                            failed = account.pushFailed, retry = accountViewModel::refreshPushPreferences,
                        )
                    }
                }
            }
            if (showNavigation) {
                CommuterNavigation(selectedTab, navigate,
                    Modifier.align(Alignment.BottomCenter)
                        .onSizeChanged { navigationHeight = it.height }
                        .padding(horizontal = 8.dp, vertical = 4.dp))
            }
            }
        }
    }
    }
    if(authState.issue!=null && authState.access is AuthAccess.Authenticated) AlertDialog(
        onDismissRequest=authViewModel::dismissMessage,text={Text(stringResource(authState.issue.stringId()))},
        confirmButton={TextButton(authViewModel::dismissMessage){Text(stringResource(R.string.close))}})
    if(notice!=0) AlertDialog(onDismissRequest={notice=0},title={Text(stringResource(R.string.demo_title))},
        text={Text(stringResource(notice))},confirmButton={TextButton({notice=0}){Text(stringResource(R.string.close))}})
}

private fun voiceZoneIds(name: String): Set<String>? {
    val query = name.trim().takeIf { it.isNotEmpty() } ?: return null
    val locations = CampusLocationProvider.allLocations
    val exact = locations.filter {
        it.id.equals(query, ignoreCase = true) || it.name.equals(query, ignoreCase = true) ||
            it.name.substringBefore('(').trim().equals(query, ignoreCase = true)
    }
    return exact.ifEmpty { CampusLocationProvider.search(query) }.mapTo(mutableSetOf()) { it.id }
}
