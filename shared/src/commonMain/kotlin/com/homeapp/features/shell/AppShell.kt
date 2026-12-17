package com.homeapp.features.shell

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import com.homeapp.core.icons.IconChat
import com.homeapp.core.icons.IconCreditCard
import com.homeapp.core.icons.IconHome
import com.homeapp.core.icons.IconPerson
import com.homeapp.core.icons.IconWrench
import com.homeapp.core.widgets.AppBottomBarItem
import com.homeapp.data.model.ServiceCategory

import com.homeapp.features.resident.ResidentHubScreen
import com.homeapp.features.chat.ChatListScreen
import com.homeapp.features.payments.PaymentsStorefrontScreen
import com.homeapp.features.profile.ProfileScreen
import com.homeapp.features.property.PropertyHubScreen
import com.homeapp.features.services.ServicesHubScreen

// Main storefront tabs; messages and profile are reached from the header.
private enum class ShellTab(val label: String, val icon: ImageVector) {
    HOME("Hive", IconHome),
    ARRIVAL("Destinations", IconHome),
    PROPERTY("Property", IconHome),
    SERVICES("Services", IconWrench),
    PAYMENTS("Payments", IconCreditCard),
    RESIDENT("My home", IconHome),
    CHAT("Chat", IconChat),
    PROFILE("Profile", IconPerson),
    SETTINGS("Settings", IconPerson),
    VERIFICATION("Verification", IconPerson),
    WORKSPACES("Workspaces", IconPerson),
    BOOKING_RULES("Booking rules", IconWrench),
    PLANS("Plans", IconCreditCard),
    LISTINGS("My listings", IconHome),
    ACTIVITY("My Activity", IconPerson),
}

@Composable
fun AppShell(
    modifier: Modifier = Modifier,
    signedIn: Boolean,
    requestedTab: String? = null,
    onTabRequestConsumed: () -> Unit = {},
    onPropertyClick: (Long) -> Unit = {},
    onSavedClick: () -> Unit = {},
    onCategoryClick: (ServiceCategory) -> Unit = {},
    onServiceClick: (Long) -> Unit = {},
    onBookNow: (Long) -> Unit = {},
    onMyBookings: () -> Unit = {},
    onPayments: () -> Unit = {},
    onAddMoney: () -> Unit = {},
    onWithdraw: () -> Unit = {},
    onPayProvider: () -> Unit = {},
    onRentPayment: () -> Unit = {},
    onSendMoney: () -> Unit = {},
    onViewAllTransactions: () -> Unit = {},
    onHomeServices: () -> Unit = {},
    onPackersMovers: () -> Unit = {},
    onPostProperty: () -> Unit = {},
    onOpenThread: (Long) -> Unit = {},
    onPostPropertyForType: (String)->Unit = {onPostProperty()},
    onPropertyMap: ()->Unit = {},
    onWelcome: ()->Unit = {},
    onSignOut: () -> Unit = {},
    onRequestSignIn: (String) -> Unit = {},
) {
    var tabName by rememberSaveable { mutableStateOf(ShellTab.HOME.name) }
    var settingsReturn by rememberSaveable { mutableStateOf(ShellTab.HOME.name) }
    var balanceOpen by rememberSaveable { mutableStateOf(false) }
    fun closeBalance() {
        com.homeapp.features.payments.security.PaymentSecurity.access.lock()
        balanceOpen=false
    }
    fun selectTab(destination: ShellTab) {
        if(balanceOpen)closeBalance()
        if(destination==ShellTab.SETTINGS && tabName!=ShellTab.SETTINGS.name)settingsReturn=tabName
        if(destination!=ShellTab.ARRIVAL)com.homeapp.features.arrival.ArrivalRuntime.incomingInvite.value=null
        val public = destination in setOf(ShellTab.HOME, ShellTab.PROPERTY, ShellTab.SERVICES, ShellTab.PLANS, ShellTab.ARRIVAL, ShellTab.SETTINGS)
        if (!signedIn && !public) onRequestSignIn(destination.name) else {
            if(destination!=ShellTab.PAYMENTS)com.homeapp.features.payments.security.PaymentSecurity.access.lock()
            tabName = destination.name
        }
    }
    LaunchedEffect(requestedTab, signedIn) {
        if (requestedTab != null) {
            selectTab(ShellTab.entries.firstOrNull { it.name == requestedTab } ?: ShellTab.HOME)
            onTabRequestConsumed()
        }
    }
    val arrivalInvite by com.homeapp.features.arrival.ArrivalRuntime.incomingInvite.collectAsState()
    LaunchedEffect(arrivalInvite) {if(arrivalInvite!=null)tabName=ShellTab.ARRIVAL.name}
    val tab = if (tabName == "WALLET") ShellTab.PAYMENTS else ShellTab.entries.firstOrNull { it.name == tabName } ?: ShellTab.HOME

    // Back from any tab returns to Home rather than exiting the app.
    @OptIn(ExperimentalComposeUiApi::class)
    BackHandler(enabled = balanceOpen || tab != ShellTab.HOME) {
        if(balanceOpen)closeBalance() else selectTab(ShellTab.HOME)
    }

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val accountAction=com.homeapp.core.widgets.LocalAccountAction.current
    LaunchedEffect(signedIn) {if(!signedIn)balanceOpen=false}
    androidx.compose.runtime.SideEffect { com.homeapp.features.payments.security.PaymentSecurity.shellPayments.value=tab==ShellTab.PAYMENTS || balanceOpen }
    var planPropertyType by rememberSaveable {mutableStateOf("Residential")}
    var planInfo by rememberSaveable { mutableStateOf<String?>(null) }
    if (planInfo != null) AlertDialog(onDismissRequest = { planInfo = null }, title = { Text(planInfo!!) }, text = { Text("Contact our team to discuss available plans for your property.") }, confirmButton = { TextButton(onClick = { planInfo = null; selectTab(ShellTab.CHAT) }) { Text("Contact team") } }, dismissButton = { TextButton(onClick = { planInfo = null }) { Text("Close") } })
    if(menuOpen) com.homeapp.core.theme.ServicesBrandTheme { StorefrontDrawer(onDismiss = { menuOpen = false }, onProfile = { selectTab(ShellTab.PROFILE) }, onPost = onPostProperty, onCategory = onCategoryClick, onDestination = { key ->
        when(key) {
            "arrival" -> selectTab(ShellTab.ARRIVAL)
            "property" -> selectTab(ShellTab.PROPERTY)
            "propertyMap" -> onPropertyMap()
            "activity" -> selectTab(ShellTab.ACTIVITY)
            "welcome" -> onWelcome()
            "verification" -> selectTab(ShellTab.VERIFICATION)
            "listings" -> selectTab(ShellTab.LISTINGS)
            "workspace" -> selectTab(ShellTab.WORKSPACES)
            "wallet" -> selectTab(ShellTab.PAYMENTS)
            "orders" -> onMyBookings()
            "saved" -> onSavedClick()
            "transactions" -> onViewAllTransactions()
            "map" -> onHomeServices()
            "services" -> selectTab(ShellTab.SERVICES)
            "payments" -> selectTab(ShellTab.PAYMENTS)
            "profile" -> selectTab(ShellTab.PROFILE)
            "settings" -> selectTab(ShellTab.SETTINGS)
            "chat" -> selectTab(ShellTab.CHAT)
            "plans" -> {planPropertyType="Residential";selectTab(ShellTab.PLANS)}
            "commercialPlans" -> {planPropertyType="Commercial";selectTab(ShellTab.PLANS)}
        }
    }) }
    CompositionLocalProvider(LocalOpenStorefrontMenu provides { menuOpen = true }, LocalOpenWalletBalance provides { accountAction("view your wallet balance") {
        com.homeapp.features.payments.security.PaymentSecurity.access.lock()
        balanceOpen=true
    } }) {
    com.homeapp.core.theme.SectionTheme(when (tab) {
        ShellTab.PROPERTY, ShellTab.WORKSPACES, ShellTab.LISTINGS, ShellTab.ACTIVITY -> com.homeapp.core.theme.AppSection.PROPERTY
        ShellTab.SERVICES, ShellTab.CHAT -> com.homeapp.core.theme.AppSection.SERVICES
        ShellTab.PAYMENTS -> com.homeapp.core.theme.AppSection.PAYMENTS
        else -> com.homeapp.core.theme.AppSection.BRAND
    }) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MainStorefrontBottomBar(tab.name) { destination ->
                selectTab(ShellTab.valueOf(destination))
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if(balanceOpen&&signedIn)com.homeapp.features.payments.security.PaymentAccessGate(onCancel={closeBalance()},destination="wallet") {
                    com.homeapp.features.payments.WalletBalanceDialog {closeBalance()}
                } else when (tab) {
                    ShellTab.HOME -> HomeDashboardScreen(
                        onArrival = { selectTab(ShellTab.ARRIVAL) },
                        onProperty = { selectTab(ShellTab.PROPERTY) },
                        onPostProperty = onPostProperty,
                        onProjects = { selectTab(ShellTab.PROPERTY) },
                        onServices = { selectTab(ShellTab.SERVICES) },
                        onCategory = onCategoryClick,
                        onMoving = onPackersMovers,
                        onPayments = { selectTab(ShellTab.PAYMENTS) },
                        onChat = { selectTab(ShellTab.CHAT) },
                        onProfile = { selectTab(ShellTab.PROFILE) },
                        onResident = { selectTab(ShellTab.RESIDENT) },
                        onSaved = onSavedClick,
                        onWorkspace = { selectTab(ShellTab.WORKSPACES) },
                        onVerification = { selectTab(ShellTab.VERIFICATION) },
                    )

                    ShellTab.ARRIVAL -> com.homeapp.features.arrival.ArrivalScreen { selectTab(ShellTab.HOME) }

                    ShellTab.PROPERTY -> PropertyHubScreen(
                        onHome = { selectTab(ShellTab.HOME) },
                        onPayments = { selectTab(ShellTab.PAYMENTS) },
                        onRentPayment = onRentPayment,
                        onChat = { selectTab(ShellTab.CHAT) },
                        onProfile = { selectTab(ShellTab.PROFILE) },
                        onActivity = { selectTab(ShellTab.ACTIVITY) },
                        onOpenMap = onPropertyMap,
                        onPlans = { selectTab(ShellTab.PLANS) },
                        onListings = { selectTab(ShellTab.LISTINGS) },
                        onPropertyClick = onPropertyClick,
                        onSavedClick = onSavedClick,
                        onHomeServices = { selectTab(ShellTab.SERVICES) },
                        onServiceCategoryClick = onCategoryClick,
                        onPostProperty = onPostProperty,
                        onNewListings = {},
                        onPackersMovers = onPackersMovers,
                    )

                    ShellTab.SERVICES -> ServicesHubScreen(
                        onHome = { selectTab(ShellTab.HOME) },
                        onProperty = { selectTab(ShellTab.PROPERTY) },
                        onPayments = { selectTab(ShellTab.PAYMENTS) },
                        onChat = { selectTab(ShellTab.CHAT) },
                        onProfile = { selectTab(ShellTab.PROFILE) },
                        onSaved = onSavedClick,
                        onCategoryClick = onCategoryClick,
                        onServiceClick = onServiceClick,
                        onBookNow = onBookNow,
                        onMyBookings = onMyBookings,
                        onOpenMap = onHomeServices,
                    )

                    ShellTab.PAYMENTS -> com.homeapp.features.payments.security.PaymentAccessGate(onCancel={selectTab(ShellTab.HOME)}) { PaymentsStorefrontScreen(
                        onHome = { selectTab(ShellTab.HOME) },
                        onProperty = { selectTab(ShellTab.PROPERTY) },
                        onServices = { selectTab(ShellTab.SERVICES) },
                        onChat = { selectTab(ShellTab.CHAT) },
                        onProfile = { selectTab(ShellTab.PROFILE) },
                        onSaved = onSavedClick,
                        onAddMoney = onAddMoney,
                        onWithdraw = onWithdraw,
                        onPayProvider = onPayProvider,
                        onRentPayment = onRentPayment,
                        onSendMoney = onSendMoney,
                        onViewAll = onViewAllTransactions,
                    ) }

                    ShellTab.RESIDENT -> ResidentHubScreen(
                        onServices = onHomeServices,
                        onBookings = onMyBookings,
                        onPayments = { selectTab(ShellTab.PAYMENTS) },
                    )

                    ShellTab.CHAT -> ChatListScreen(onOpenThread = onOpenThread, onBack = { selectTab(ShellTab.HOME) },onBrowse={selectTab(ShellTab.PROPERTY)},onBookings=onMyBookings,onProfile={selectTab(ShellTab.PROFILE)})

                    ShellTab.SETTINGS -> com.homeapp.features.settings.SettingsScreen(onBack={selectTab(ShellTab.entries.firstOrNull{it.name==settingsReturn}?:ShellTab.HOME)},onProfile={selectTab(ShellTab.PROFILE)},onVerification={selectTab(ShellTab.VERIFICATION)},onDeleted={tabName=ShellTab.HOME.name;onSignOut()})
                    ShellTab.PROFILE -> ProfileScreen(onSettings={selectTab(ShellTab.SETTINGS)},onSignOut = onSignOut, onBack = { selectTab(ShellTab.HOME) }, onVerification = { selectTab(ShellTab.VERIFICATION) }, onWorkspace = { selectTab(ShellTab.WORKSPACES) })
                    ShellTab.WORKSPACES -> com.homeapp.features.marketplace.WorkspaceScreen(onBack={selectTab(ShellTab.HOME)},onVerification={selectTab(ShellTab.VERIFICATION)},onPostProperty=onPostProperty,onBookings=onMyBookings,onServices=onHomeServices,onWorkflow={selectTab(ShellTab.BOOKING_RULES)},onPlans={selectTab(ShellTab.PLANS)},onChat={selectTab(ShellTab.CHAT)},onPropertyClick=onPropertyClick)
                    ShellTab.ACTIVITY -> com.homeapp.features.property.PropertyActivityScreen(
                        onBack={selectTab(ShellTab.HOME)},onBrowse={selectTab(ShellTab.PROPERTY)},onThread=onOpenThread,
                        onWorkspace={selectTab(ShellTab.WORKSPACES)},onProperty=onPropertyClick)
                    ShellTab.LISTINGS -> com.homeapp.features.property.MyListingsScreen(
                        onBack = { selectTab(ShellTab.PROPERTY) }, onPost = onPostProperty,
                        onVerification = { selectTab(ShellTab.VERIFICATION) }, onProperty = onPropertyClick,onPostForType=onPostPropertyForType)
                    ShellTab.PLANS -> com.homeapp.features.marketplace.PlansScreen(onBack={selectTab(ShellTab.HOME)},initialPropertyType=planPropertyType)
                    ShellTab.BOOKING_RULES -> com.homeapp.features.marketplace.BookingWorkflowScreen(onBack={selectTab(ShellTab.WORKSPACES)})
                    ShellTab.VERIFICATION -> com.homeapp.features.verification.VerificationScreen(onBack = { selectTab(ShellTab.HOME) }, onPostProperty = onPostProperty)
                }
            }
        }
    }
}
}
}
