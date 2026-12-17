package com.homeapp.navigation

import androidx.compose.runtime.collectAsState
import com.homeapp.data.model.AuthState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.*
import com.homeapp.core.widgets.LocalAccountAction
import androidx.navigation.compose.currentBackStackEntryAsState
import com.homeapp.core.theme.AppSection
import com.homeapp.core.theme.SectionTheme
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.homeapp.data.AppContainer
import com.homeapp.data.model.ServiceCategory
import com.homeapp.features.auth.AuthFlow
import com.homeapp.features.chat.ChatThreadScreen
import com.homeapp.features.payments.PaymentsHubScreen
import com.homeapp.features.payments.AddMoneyScreen
import com.homeapp.features.payments.PayProviderScreen
import com.homeapp.features.payments.RentPaymentScreen
import com.homeapp.features.payments.WithdrawMoneyScreen
import com.homeapp.features.payments.SendMoneyScreen
import com.homeapp.features.payments.TransactionsScreen
import com.homeapp.features.property.PropertyDetailScreen
import com.homeapp.features.property.PostPropertyScreen
import com.homeapp.features.property.SavedHomesScreen
import com.homeapp.features.services.MyBookingsScreen
import com.homeapp.features.services.ServiceBookingScreen
import com.homeapp.features.services.ServiceDetailScreen
import com.homeapp.features.services.ServicesCategoryScreen
import com.homeapp.features.services.map.ServiceMapScreen
import com.homeapp.features.services.provider.ProviderProfileScreen
import com.homeapp.features.services.booking2.RequestServiceScreen
import com.homeapp.features.services.booking2.ConfirmBookingScreen
import com.homeapp.features.services.tracking.LiveTrackingScreen
import com.homeapp.features.services.tracking.ServiceProgressScreen
import com.homeapp.features.services.payment2.ServicePaymentScreen
import com.homeapp.features.services.payment2.PaymentSuccessScreen
import com.homeapp.features.services.review.ReviewScreen
import com.homeapp.features.shell.AppShell
import com.homeapp.features.splash.SplashScreen
import kotlinx.coroutines.launch

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val arrivalInvite by com.homeapp.features.arrival.ArrivalRuntime.incomingInvite.collectAsState()
    androidx.compose.runtime.LaunchedEffect(arrivalInvite) {
        if(arrivalInvite!=null && navController.currentDestination!=null && navController.currentDestination?.route!=Routes.SPLASH) {
            navController.navigate(Routes.MAIN) {launchSingleTop=true}
        }
    }
    var requestedMainTab by rememberSaveable { mutableStateOf<String?>(null) }
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val signedIn = (auth as? AuthState.SignedIn)?.isOnboarded == true
    // Navigation destinations may retain the account-action callback across sign-in.
    // Read its current state instead of the value captured when the callback was provided.
    val currentSignedIn = rememberUpdatedState(signedIn)
    var authReason by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTab by rememberSaveable { mutableStateOf<String?>(null) }
    fun accountAction(reason: String, action: () -> Unit) {
        if (currentSignedIn.value) action() else authReason = reason
    }
    fun navigateAccount(destination: String, reason: String) {
        if (!currentSignedIn.value) pendingRoute = destination
        accountAction(reason) { navController.navigate(destination) }
    }
    fun browseHome() {
        requestedMainTab = "HOME"
        if (!navController.popBackStack(Routes.MAIN, inclusive = false)) {
            navController.navigate(Routes.MAIN) { popUpTo(Routes.WELCOME) { inclusive = true }; launchSingleTop = true }
        }
    }
    fun returnFromAuth() {
        val nextRoute = pendingRoute
        val nextTab = pendingTab
        pendingRoute = null; pendingTab = null
        if (navController.previousBackStackEntry?.destination?.route == Routes.WELCOME || !navController.popBackStack()) browseHome()
        if (nextRoute != null) navController.navigate(nextRoute) { launchSingleTop = true }
        if (nextTab != null) { requestedMainTab = nextTab; navController.popBackStack(Routes.MAIN, inclusive = false) }
    }
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty().lowercase()
    val paymentTab by com.homeapp.features.payments.security.PaymentSecurity.shellPayments.collectAsState()
    val paymentIdentity by com.homeapp.data.cloud.SupabaseGateway.identity.collectAsState()
    androidx.compose.runtime.LaunchedEffect(auth,paymentIdentity) {
        com.homeapp.features.payments.security.PaymentSecurity.access.bind(com.homeapp.features.payments.security.paymentOwner(auth,paymentIdentity))
    }
    androidx.compose.runtime.LaunchedEffect(route,paymentTab) {
        if(!com.homeapp.features.payments.security.isPaymentRoute(route) && !(route==Routes.MAIN && paymentTab))
            com.homeapp.features.payments.security.PaymentSecurity.access.lock()
    }
    val section = when {
        // Payment forms supply their own theme. Keep the shell's NavHost mounted so Back
        // restores the originating Payments or Property tab and its scroll position.
        route.startsWith("${Routes.PAYMENTS_HUB}/") -> AppSection.BRAND
        route.contains("property") || route.contains("saved") -> AppSection.PROPERTY
        route.contains("payment") || route.contains("money") || route.contains("transaction") -> AppSection.PAYMENTS
        route.contains("chat") || route.contains("call") || route.contains("service") || route.contains("provider") || route.contains("booking") || route.contains("tracking") -> AppSection.SERVICES
        else -> AppSection.BRAND
    }
    SectionTheme(section) {
    authReason?.let { reason -> AlertDialog(
        onDismissRequest = { authReason = null; pendingRoute = null; pendingTab = null },
        title = { Text("Sign in to continue") },
        text = { Text("Sign in or create an account to $reason. You can keep exploring without an account.") },
        confirmButton = { TextButton(onClick = { authReason = null; navController.navigate(Routes.AUTH) { launchSingleTop = true } }) { Text("Sign in / Sign up") } },
        dismissButton = { TextButton(onClick = { authReason = null; pendingRoute = null; pendingTab = null }) { Text("Keep browsing") } },
    ) }
    CompositionLocalProvider(LocalAccountAction provides ::accountAction) {
    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onFinished = { signedIn ->
                    val destination = if (signedIn || com.homeapp.features.arrival.ArrivalRuntime.incomingInvite.value!=null) Routes.MAIN else Routes.WELCOME
                    navController.navigate(destination) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.WELCOME) {
            com.homeapp.features.splash.WelcomeScreen(onContinue=::browseHome,onSkip=::browseHome,onSignIn={navController.navigate(Routes.AUTH)})
        }
        composable(Routes.PROPERTY_MAP) {
            com.homeapp.features.property.PropertyMapScreen(onBack={navController.navigateUp()},onProperty={navController.navigate(Routes.propertyDetail(it))})
        }
        composable(Routes.AUTH) {
            AuthFlow(
                onDone = ::returnFromAuth,
                onBrowse = { pendingRoute = null; pendingTab = null; browseHome() },
            )
        }
        composable(Routes.MAIN) {
            val scope = rememberCoroutineScope()
            AppShell(
                signedIn = signedIn,
                requestedTab = requestedMainTab,
                onTabRequestConsumed = { requestedMainTab = null },
                onPropertyClick = { propertyId -> navController.navigate(Routes.propertyDetail(propertyId)) },
                onSavedClick = { navigateAccount(Routes.SAVED_HOMES,"save and view favourite homes") },
                onCategoryClick = { category -> navController.navigate(Routes.homeServicesMap(category.name)) },
                onServiceClick = { serviceId -> navController.navigate(Routes.providerProfile(serviceId)) },
                onBookNow = { serviceId -> navigateAccount(Routes.requestService(serviceId),"book a service") },
                onPayments = { navigateAccount(Routes.PAYMENTS_HUB,"manage payments") },
                onAddMoney = { navigateAccount(Routes.ADD_MONEY,"add money") },
                onWithdraw = { navigateAccount(Routes.WITHDRAW, "withdraw money") },
                onPayProvider = { navigateAccount(Routes.PAY_PROVIDER, "pay a service provider") },
                onRentPayment = { navigateAccount(Routes.RENT_PAYMENT, "pay rent") },
                onSendMoney = { navigateAccount(Routes.SEND_MONEY,"send money") },
                onViewAllTransactions = { navigateAccount(Routes.TRANSACTIONS,"view your transactions") },
                onHomeServices = { navController.navigate(Routes.HOME_SERVICES_MAP_ALL) },
                onMyBookings = { navigateAccount(Routes.MY_BOOKINGS,"view your bookings") },
                onPostProperty = { navigateAccount(Routes.postProperty(),"post a property") },
                onPostPropertyForType = { navigateAccount(Routes.postProperty(it),"post a property") },
                onPropertyMap = { navController.navigate(Routes.PROPERTY_MAP) },
                onWelcome = { navController.navigate(Routes.WELCOME) },
                onPackersMovers = { navController.navigate(Routes.homeServicesMap(ServiceCategory.MOVING.name)) },
                onOpenThread = { conversationId -> navigateAccount(Routes.chatThread(conversationId),"send messages") },
                onRequestSignIn = { tab -> pendingTab = tab; authReason = "open your ${tab.lowercase().replace('_',' ')}" },
                onSignOut = {
                    scope.launch {
                        AppContainer.authRepository.signOut()
                        requestedMainTab = "HOME"
                        navController.navigate(Routes.MAIN) { popUpTo(0) { inclusive = true }; launchSingleTop = true }
                    }
                },
            )
        }
        composable(
            route = Routes.PROPERTY_DETAIL,
            arguments = listOf(navArgument("propertyId") { type = NavType.LongType }),
        ) {
            PropertyDetailScreen(onBack = { navController.navigateUp() }, onOpenThread = { navController.navigate(Routes.chatThread(it)) },onMap={navController.navigate(Routes.PROPERTY_MAP)})
        }
        composable(Routes.SAVED_HOMES) {
            SavedHomesScreen(
                onBack = { navController.navigateUp() },
                onPropertyClick = { propertyId -> navController.navigate(Routes.propertyDetail(propertyId)) },
            )
        }
        composable(Routes.POST_PROPERTY,arguments=listOf(navArgument("listingType"){type=NavType.StringType;defaultValue="RENT"})) { entry ->
            PostPropertyScreen(
                initialListingType=entry.arguments?.read{getString("listingType")}?:"RENT",
                onBack = { navController.navigateUp() },
                onDone = { navController.popBackStack() },
            )
        }
        composable(Routes.BOOKING_CONTROLS,arguments=listOf(navArgument("bookingId") {type=NavType.LongType})) { entry ->
            val id=entry.arguments?.read {getLong("bookingId")}?:0L
            com.homeapp.features.marketplace.CustomerBookingScreen(id,onBack={navController.navigateUp()},onReview={navController.navigate(Routes.rateProvider(id))},onRebook={navController.navigate(Routes.requestService(it))})
        }
        composable(Routes.MY_BOOKINGS) {
            MyBookingsScreen(onNavigateMain={tab -> if(tab!="BOOKINGS") {requestedMainTab=tab;navController.popBackStack(Routes.MAIN,inclusive=false)}},onBack = { navController.navigateUp() }, onBooking = { navController.navigate(Routes.bookingControls(it)) })
        }
        composable(
            route = Routes.SERVICES_CATEGORY,
            arguments = listOf(navArgument("category") { type = NavType.StringType }),
        ) {
            ServicesCategoryScreen(
                onBack = { navController.navigateUp() },
                onServiceClick = { serviceId -> navController.navigate(Routes.serviceDetail(serviceId)) },
            )
        }
        composable(
            route = Routes.SERVICE_DETAIL,
            arguments = listOf(navArgument("serviceId") { type = NavType.LongType }),
        ) {
            ServiceDetailScreen(
                onBack = { navController.navigateUp() },
                onBookNow = { serviceId -> navigateAccount(Routes.serviceBooking(serviceId),"book a service") },
            )
        }
        composable(
            route = Routes.SERVICE_BOOKING,
            arguments = listOf(navArgument("serviceId") { type = NavType.LongType }),
        ) {
            ServiceBookingScreen(
                onBack = { navController.navigateUp() },
                onDone = { navController.popBackStack(Routes.MAIN, inclusive = false) },
            )
        }
        composable(Routes.PAYMENTS_HUB) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            PaymentsHubScreen(onBack={navController.navigateUp()},onAddMoney = { navController.navigate(Routes.ADD_MONEY) }, onSendMoney = { navController.navigate(Routes.SEND_MONEY) }, onViewAll = { navController.navigate(Routes.TRANSACTIONS) })
            }
        }
        composable(Routes.ADD_MONEY) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            AddMoneyScreen(
                onBack = { navController.navigateUp() },
                onDone = { navController.popBackStack(Routes.MAIN, inclusive = false) },
            )
            }
        }
        composable(Routes.WITHDRAW) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            WithdrawMoneyScreen(
                onBack = { navController.navigateUp() },
                onAddMoney = { navigateAccount(Routes.ADD_MONEY, "add money") },
            )
            }
        }
        composable(Routes.PAY_PROVIDER) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            PayProviderScreen(onBack = { navController.navigateUp() })
            }
        }
        composable(Routes.RENT_PAYMENT) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            RentPaymentScreen(onBack = { navController.navigateUp() })
            }
        }
        composable(Routes.SEND_MONEY) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            SendMoneyScreen(
                onBack = { navController.navigateUp() },
                onDone = { navController.popBackStack(Routes.MAIN, inclusive = false) },
            )
            }
        }
        composable(Routes.TRANSACTIONS) {
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            TransactionsScreen(onBack = { navController.navigateUp() })
            }
        }
        composable(
            route = Routes.CHAT_THREAD,
            arguments = listOf(navArgument("conversationId") { type = NavType.LongType }),
        ) {
            ChatThreadScreen(onBack = { navController.navigateUp() })
        }

        // Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬ Home Services Marketplace Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬
        composable(
            route = Routes.HOME_SERVICES_MAP,
            arguments = listOf(
                navArgument(Routes.ARG_CATEGORY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val categoryName = entry.arguments?.read { getStringOrNull(Routes.ARG_CATEGORY) }
            ServiceMapScreen(
                onNavigateMain = { tab ->
                    if(tab=="BOOKINGS")navigateAccount(Routes.MY_BOOKINGS,"view your bookings") else {
                        requestedMainTab = tab
                        navController.popBackStack(Routes.MAIN, inclusive = false)
                    }
                },
                onProviderClick = { providerId -> navController.navigate(Routes.providerProfile(providerId)) },
                onRequestService = { providerId -> navigateAccount(Routes.requestService(providerId),"request a service") },
                onBack = { navController.navigateUp() },
                initialCategory = categoryName?.let { name ->
                    ServiceCategory.entries.firstOrNull { it.name == name }
                },
            )
        }
        composable(
            route = Routes.PROVIDER_PROFILE,
            arguments = listOf(navArgument("providerId") { type = NavType.LongType }),
        ) {
            // Path arguments live in `arguments` (a SavedState) for a
            // `composable()` destination. Reading them from `savedStateHandle`
            // silently yielded 0L, so every screen below received
            // providerId/bookingId = 0.
            val providerId = it.arguments?.read { getLong("providerId") } ?: 0L
            ProviderProfileScreen(
                onBack = { navController.navigateUp() },
                onRequestService = { navigateAccount(Routes.requestService(providerId),"request a service") },
                onScheduleService = { navigateAccount(Routes.requestService(providerId, scheduled=true),"schedule a service") },
            )
        }
        composable(
            route = Routes.REQUEST_SERVICE,
            arguments = listOf(navArgument("providerId") { type = NavType.LongType },navArgument("scheduled") {type=NavType.BoolType;defaultValue=false}),
        ) {
            RequestServiceScreen(
                onBack = { navController.navigateUp() },
                onSubmit = { bookingId -> navController.navigate(Routes.confirmBooking(bookingId)) },
            )
        }
        composable(
            route = Routes.REQUEST_SERVICE_SEARCH,
            arguments = listOf(navArgument("query") { type = NavType.StringType }),
        ) {
            RequestServiceScreen(
                onBack = { navController.navigateUp() },
                onSubmit = { bookingId -> navController.navigate(Routes.confirmBooking(bookingId)) },
            )
        }
        composable(
            route = Routes.CONFIRM_BOOKING,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            val bookingId = it.arguments?.read { getLong("bookingId") } ?: 0L
            ConfirmBookingScreen(
                onBack = { navController.navigateUp() },
                onConfirm = { navController.navigate(Routes.bookingControls(bookingId)) { popUpTo(Routes.MAIN);launchSingleTop=true } },
            )
        }
        composable(
            route = Routes.LIVE_TRACKING,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            val bookingId = it.arguments?.read { getLong("bookingId") } ?: 0L
            LiveTrackingScreen(
                onBack = { navController.navigateUp() },
                onServiceStarted = { navController.navigate(Routes.serviceProgress(bookingId)) },
                onChat = {requestedMainTab="CHAT";navController.popBackStack(Routes.MAIN,inclusive=false)},
            )
        }
        composable(
            route = Routes.SERVICE_PROGRESS,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            val bookingId = it.arguments?.read { getLong("bookingId") } ?: 0L
            com.homeapp.features.marketplace.CustomerBookingScreen(bookingId, onBack = { navController.navigateUp() }, onReview = { navController.navigate(Routes.rateProvider(bookingId)) }, onRebook = { providerId -> navController.navigate(Routes.requestService(providerId)) })
        }
        composable(
            route = Routes.SERVICE_PAYMENT,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            val bookingId = it.arguments?.read { getLong("bookingId") } ?: 0L
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            ServicePaymentScreen(
                onBack = { navController.navigateUp() },
                onPay = { navController.navigate(Routes.paymentSuccess(bookingId)) },
            )
            }
        }
        composable(
            route = Routes.PAYMENT_SUCCESS,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            val bookingId = it.arguments?.read { getLong("bookingId") } ?: 0L
            com.homeapp.features.payments.security.PaymentAccessGate(onCancel={navController.navigateUp()}) {
            PaymentSuccessScreen(
                onViewBooking = { navController.popBackStack(Routes.MAIN, inclusive = false) },
                onRateProvider = { navController.navigate(Routes.rateProvider(bookingId)) },
            )
            }
        }
        composable(
            route = Routes.RATE_PROVIDER,
            arguments = listOf(navArgument("bookingId") { type = NavType.LongType }),
        ) {
            ReviewScreen(
                onBack = { navController.popBackStack(Routes.MAIN, inclusive = false) },
                onSubmit = { navController.popBackStack(Routes.MAIN, inclusive = false) },
            )
        }
    }
    }
    }
}
