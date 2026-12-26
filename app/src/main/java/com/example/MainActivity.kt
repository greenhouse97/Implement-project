package com.example

import android.app.UiModeManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Person
import com.example.ui.screens.AuctionsScreen
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.configureAppCheck
import com.example.data.repository.ClosingRoomRepository
import com.example.data.repository.DealDeskRepository
import com.example.data.repository.DealershipRepository
import com.example.data.repository.DriveSureInspectionRepository
import com.example.data.repository.GigLeaseApplicationRepository
import com.example.data.repository.ListingPerformanceRepository
import com.example.data.repository.ListingRepository
import com.example.data.repository.MarketplaceLocalPrefsStore
import com.example.data.repository.MessagingRepository
import com.example.data.repository.OutStateImportPrepRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.ReviewRepository
import com.example.data.repository.SaleConfirmationRepository
import com.example.data.repository.SellerTitlePrepRepository
import com.example.data.repository.SupportRepository
import com.example.data.repository.TestDriveRepository
import com.example.data.repository.TransitInsuranceRepository
import com.example.data.repository.VehicleHistoryCacheStore
import com.example.data.repository.VideoCallRepository
import com.example.location.LocationTracker
import com.example.notifications.LocalNotificationHelper
import androidx.compose.foundation.layout.Box
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CarDetailScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreateListingScreen
import com.example.ui.screens.DealerPortalScreen
import com.example.ui.screens.DealerStorefrontScreen
import com.example.ui.screens.DealershipDirectoryScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FaqScreen
import com.example.ui.screens.ListingMessagingScreen
import com.example.ui.screens.LiveSupportScreen
import com.example.ui.screens.MeetupDirectionsScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.components.DealerProfileSetupSheet
import com.example.ui.components.GigLeaseStatusAlertBanner
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.IncomingVideoCallBanner
import com.example.ui.screens.VideoCallScreen
import com.example.util.ConnectivityMonitor
import com.example.ui.theme.DriveLocalTheme
import androidx.compose.ui.Alignment
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.LiveSupportViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_EXPLORE = "explore"
const val ROUTE_AUCTIONS = "auctions"
const val ROUTE_SAVED = "saved"
const val ROUTE_MESSAGES = "messages"
const val ROUTE_PROFILE = "profile"
const val ROUTE_CREATE_LISTING = "create_listing"
const val ROUTE_CAR_DETAIL = "car_detail/{listingId}"
const val ROUTE_CHAT_THREAD = "chat_thread/{conversationId}"
const val ROUTE_MESSAGE_SELLER = "message_seller/{listingId}?prefill={prefill}"
const val ROUTE_LIVE_SUPPORT = "live_support"
const val ROUTE_FAQ = "faq"
const val ROUTE_VIDEO_CALL = "video_call/{callId}"
const val ROUTE_DIRECTIONS = "directions/{listingId}?conversationId={conversationId}"
const val ROUTE_DEALERSHIPS = "dealerships"
const val ROUTE_DEALER_STOREFRONT = "dealer_storefront/{dealerId}"
const val ROUTE_DEALER_PORTAL = "dealer_portal"

private fun messageSellerRoute(listingId: String, prefill: String = ""): String =
    "message_seller/${Uri.encode(listingId)}?prefill=${Uri.encode(prefill)}"

private fun videoCallRoute(callId: String): String =
    "video_call/${Uri.encode(callId)}"

private fun directionsRoute(listingId: String, conversationId: String = ""): String =
    "directions/${Uri.encode(listingId)}?conversationId=${Uri.encode(conversationId)}"

private fun dealerStorefrontRoute(dealerId: String): String =
    "dealer_storefront/${Uri.encode(dealerId)}"

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(ROUTE_EXPLORE, "Explore", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar),
    TopLevelTab(ROUTE_AUCTIONS, "Auctions", Icons.Rounded.Gavel, Icons.Rounded.Gavel),
    TopLevelTab(ROUTE_SAVED, "Saved", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    TopLevelTab(ROUTE_MESSAGES, "Messages", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    TopLevelTab(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

private val TOP_LEVEL_ROUTES: Set<String> = TOP_LEVEL_TABS.map { it.route }.toSet()

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java)
                ?.setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
        }
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.WHITE,
                AndroidColor.WHITE
            )
        )
        setContent {
            DriveLocalTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedApp(currentUserId: String) {
    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    listingRepository = ListingRepository(db),
                    profileRepository = ProfileRepository(db),
                    messagingRepository = MessagingRepository(db),
                    reviewRepository = ReviewRepository(db),
                    locationTracker = LocationTracker(app),
                    notificationHelper = LocalNotificationHelper(app),
                    currentUserId = currentUserId,
                    videoCallRepository = VideoCallRepository(db),
                    transitInsuranceRepository = TransitInsuranceRepository(db),
                    saleConfirmationRepository = SaleConfirmationRepository(db),
                    auctionRepository = com.example.data.repository.AuctionRepository(db),
                    sellerTitlePrepRepository = SellerTitlePrepRepository(db),
                    outStateImportPrepRepository = OutStateImportPrepRepository(db),
                    closingRoomRepository = ClosingRoomRepository(db),
                    gigLeaseApplicationRepository = GigLeaseApplicationRepository(db),
                    inspectionRepository = DriveSureInspectionRepository(db),
                    listingPerformanceRepository = ListingPerformanceRepository(db),
                    dealDeskRepository = DealDeskRepository(db),
                    supportRepository = SupportRepository(db),
                    localPrefsStore = MarketplaceLocalPrefsStore(app),
                    vehicleHistoryCacheStore = VehicleHistoryCacheStore(app),
                    dealershipRepository = DealershipRepository(db),
                    testDriveRepository = TestDriveRepository(db)
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TOP_LEVEL_ROUTES

    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()
    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val incomingCalls by mainViewModel.incomingCalls.collectAsStateWithLifecycle()
    val activeGigLeaseAlert by mainViewModel.activeGigLeaseAlert.collectAsStateWithLifecycle()
    val unreadMessagesCount by mainViewModel.unreadConversationCount.collectAsStateWithLifecycle()
    val myDealership by mainViewModel.myDealership.collectAsStateWithLifecycle()
    val dealershipSaveBusy by mainViewModel.dealershipSaveBusy.collectAsStateWithLifecycle()
    val locationFilterState by mainViewModel.locationFilter.collectAsStateWithLifecycle()
    var showDealerSetupSheet by remember { mutableStateOf(false) }
    val appContext = LocalContext.current.applicationContext
    val connectivityMonitor = remember(appContext) { ConnectivityMonitor(appContext) }
    val isOnline by connectivityMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)
    var manuallyOfflineCheck by remember { mutableStateOf(false) }
    val showOfflineBanner = !isOnline || manuallyOfflineCheck

    LaunchedEffect(isOnline) {
        if (isOnline) manuallyOfflineCheck = false
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp && showTopLevelNav

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val showBadge = tab.route == ROUTE_MESSAGES && unreadMessagesCount > 0
                                    BadgedBox(
                                        badge = {
                                            if (showBadge) {
                                                Badge(modifier = Modifier.testTag("messages_nav_unread_badge")) {
                                                    Text(if (unreadMessagesCount > 99) "99+" else unreadMessagesCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = if (showBadge) {
                                                "${tab.label}, $unreadMessagesCount unread"
                                            } else {
                                                tab.label
                                            }
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val showBadge = tab.route == ROUTE_MESSAGES && unreadMessagesCount > 0
                                    BadgedBox(
                                        badge = {
                                            if (showBadge) {
                                                Badge(modifier = Modifier.testTag("messages_rail_unread_badge")) {
                                                    Text(if (unreadMessagesCount > 99) "99+" else unreadMessagesCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = if (showBadge) {
                                                "${tab.label}, $unreadMessagesCount unread"
                                            } else {
                                                tab.label
                                            }
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    OfflineStatusBanner(
                        isOffline = showOfflineBanner,
                        onRetryConnection = {
                            val onlineNow = connectivityMonitor.isCurrentlyOnline()
                            manuallyOfflineCheck = !onlineNow
                            if (onlineNow) {
                                mainViewModel.refreshAllPausedStreams()
                            }
                        }
                    )
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_EXPLORE,
                        modifier = Modifier.weight(1f)
                    ) {
                    composable(ROUTE_EXPLORE) {
                        ExploreScreen(
                            viewModel = mainViewModel,
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id")
                            },
                            onCreateListing = {
                                navController.navigate(ROUTE_CREATE_LISTING)
                            },
                            onOpenFaq = {
                                navController.navigate(ROUTE_FAQ)
                            },
                            onOpenDirections = { id ->
                                navController.navigate(directionsRoute(id))
                            },
                            onOpenDealerships = {
                                navController.navigate(ROUTE_DEALERSHIPS)
                            }
                        )
                    }

                    composable(ROUTE_AUCTIONS) {
                        val auctions by mainViewModel.auctions.collectAsStateWithLifecycle()
                        val selectedAuction by mainViewModel.selectedAuction.collectAsStateWithLifecycle()
                        val myProxyBids by mainViewModel.myProxyBids.collectAsStateWithLifecycle()
                        val closingRooms by mainViewModel.closingRooms.collectAsStateWithLifecycle()
                        val closingRoomBusy by mainViewModel.closingRoomBusy.collectAsStateWithLifecycle()
                        val conversationsUi by mainViewModel.conversationsState.collectAsStateWithLifecycle()
                        val activeListingsUi by mainViewModel.activeListingsState.collectAsStateWithLifecycle()
                        val userListings = (activeListingsUi as? com.example.data.model.UiState.Success)?.data?.filter { it.sellerId == mainViewModel.currentUserId } ?: emptyList()
                        var handoffClosingRoom by remember { mutableStateOf<com.example.data.model.ClosingRoom?>(null) }

                        AuctionsScreen(
                            auctions = auctions,
                            selectedAuction = selectedAuction,
                            userListings = userListings,
                            currentUserId = mainViewModel.currentUserId,
                            onSelectAuction = { auctionId -> mainViewModel.selectAuction(auctionId) },
                            onPlaceBid = { auctionId, amountUsd -> mainViewModel.placeAuctionBid(auctionId, amountUsd) },
                            onRsvpAttendee = { auctionId -> mainViewModel.rsvpAuction(auctionId) },
                            myProxyBids = myProxyBids,
                            onSetProxyBid = { auctionId, maxUsd, enabled ->
                                mainViewModel.setAuctionProxyBid(auctionId, maxUsd, enabled)
                            },
                            onAcceptToClosingRoom = { targetAuction ->
                                mainViewModel.acceptAuctionBidToClosingRoom(targetAuction) { room ->
                                    mainViewModel.selectAuction(null)
                                    handoffClosingRoom = room
                                }
                            },
                            isAcceptingClosingRoom = closingRoomBusy,
                            onHostAuction = { listing, type, startBid, reserve, duration, venue, address, schedule, inc, note ->
                                mainViewModel.hostAuction(listing, type, startBid, reserve, duration, venue, address, schedule, inc, note)
                            }
                        )

                        handoffClosingRoom?.let { activeRoom ->
                            val liveRoom = closingRooms.firstOrNull {
                                it.effectiveRoomId() == activeRoom.effectiveRoomId()
                            } ?: activeRoom
                            val conversationsList = (conversationsUi as? com.example.data.model.UiState.Success)?.data.orEmpty()
                            com.example.ui.components.TitleClosingWizardSheet(
                                existingRoom = liveRoom,
                                activeConversations = conversationsList,
                                currentUserId = mainViewModel.currentUserId,
                                onSaveClosingRoom = { updatedRoom, silent ->
                                    mainViewModel.saveClosingRoom(updatedRoom, silent = silent) { saved ->
                                        handoffClosingRoom = saved
                                    }
                                },
                                onOpenListingForReview = { listingId ->
                                    handoffClosingRoom = null
                                    navController.navigate("car_detail/$listingId")
                                },
                                onDismiss = { handoffClosingRoom = null }
                            )
                        }
                    }

                    composable(ROUTE_SAVED) {
                        SavedScreen(
                            viewModel = mainViewModel,
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id")
                            },
                            onApplySearch = {
                                navController.navigate(ROUTE_EXPLORE) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_MESSAGES) {
                        MessagesScreen(
                            viewModel = mainViewModel,
                            onOpenConversation = { convId ->
                                navController.navigate("chat_thread/$convId")
                            },
                            onOpenListingMessaging = { listingId ->
                                navController.navigate(messageSellerRoute(listingId))
                            },
                            onOpenLiveSupport = {
                                navController.navigate(ROUTE_LIVE_SUPPORT)
                            }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            viewModel = mainViewModel,
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id")
                            },
                            onOpenSaved = {
                                navController.navigate(ROUTE_SAVED) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onApplySavedSearch = {
                                navController.navigate(ROUTE_EXPLORE) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenConversation = { convId ->
                                navController.navigate("chat_thread/$convId")
                            },
                            onOpenMessages = {
                                navController.navigate(ROUTE_MESSAGES) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCreateListing = {
                                navController.navigate(ROUTE_CREATE_LISTING)
                            },
                            onOpenLiveSupport = {
                                navController.navigate(ROUTE_LIVE_SUPPORT)
                            },
                            onOpenFaq = {
                                navController.navigate(ROUTE_FAQ)
                            },
                            onOpenDealershipDirectory = {
                                navController.navigate(ROUTE_DEALERSHIPS)
                            },
                            onOpenDealerStorefront = { dealerId ->
                                navController.navigate(dealerStorefrontRoute(dealerId))
                            },
                            onOpenDealerPortal = {
                                navController.navigate(ROUTE_DEALER_PORTAL)
                            }
                        )
                    }

                    composable(ROUTE_CREATE_LISTING) {
                        CreateListingScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onCreated = { newId ->
                                navController.popBackStack()
                                navController.navigate("car_detail/$newId")
                            }
                        )
                    }

                    composable(
                        route = ROUTE_CAR_DETAIL,
                        arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                    ) { entry ->
                        val listingId = entry.arguments?.getString("listingId") ?: return@composable
                        CarDetailScreen(
                            listingId = listingId,
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onMessageSeller = { targetListingId, prefill ->
                                navController.navigate(messageSellerRoute(targetListingId, prefill))
                            },
                            onOpenListing = { targetListingId ->
                                navController.navigate("car_detail/$targetListingId")
                            },
                            onVideoCallSeller = { car ->
                                mainViewModel.startVideoCall(
                                    listingId = car.id,
                                    listingTitle = car.title,
                                    listingPrice = car.price,
                                    calleeId = car.sellerId,
                                    calleeName = car.sellerName
                                ) { callId ->
                                    navController.navigate(videoCallRoute(callId))
                                }
                            },
                            onOpenDirections = { targetListingId ->
                                navController.navigate(directionsRoute(targetListingId))
                            },
                            onOpenDealerStorefront = { dealerId ->
                                navController.navigate(dealerStorefrontRoute(dealerId))
                            }
                        )
                    }

                    composable(
                        route = ROUTE_MESSAGE_SELLER,
                        arguments = listOf(
                            navArgument("listingId") { type = NavType.StringType },
                            navArgument("prefill") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val listingId = entry.arguments?.getString("listingId") ?: return@composable
                        val prefill = entry.arguments?.getString("prefill").orEmpty()
                        val appContext = LocalContext.current.applicationContext
                        val messagingRepository = remember(appContext) {
                            val db = FirebaseFirestore.getInstance(
                                appContext.getString(R.string.firestore_database_id)
                            )
                            MessagingRepository(db)
                        }
                        val senderName = userProfile?.displayName?.takeIf { it.isNotBlank() }
                            ?: Firebase.auth.currentUser?.displayName
                            ?: "Local Lemon Car Member"

                        ListingMessagingScreen(
                            listingId = listingId,
                            initialPrefill = prefill,
                            mainViewModel = mainViewModel,
                            messagingRepository = messagingRepository,
                            currentUserName = senderName,
                            onBack = { navController.popBackStack() },
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id") {
                                    launchSingleTop = true
                                }
                            },
                            onStartVideoCall = { carId, carTitle, carPrice, calleeId, calleeName ->
                                mainViewModel.startVideoCall(
                                    listingId = carId,
                                    listingTitle = carTitle,
                                    listingPrice = carPrice,
                                    calleeId = calleeId,
                                    calleeName = calleeName
                                ) { callId ->
                                    navController.navigate(videoCallRoute(callId))
                                }
                            },
                            onOpenDirections = { targetListingId, convId ->
                                navController.navigate(directionsRoute(targetListingId, convId))
                            }
                        )
                    }

                    composable(
                        route = ROUTE_CHAT_THREAD,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { entry ->
                        val conversationId = entry.arguments?.getString("conversationId") ?: return@composable
                        val chatViewModel: ChatViewModel = viewModel(
                            key = "${currentUserId}_$conversationId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(
                                        app.getString(R.string.firestore_database_id)
                                    )
                                    ChatViewModel(
                                        messagingRepository = MessagingRepository(db),
                                        conversationId = conversationId,
                                        currentUserId = currentUserId
                                    )
                                }
                            }
                        )
                        val senderName = userProfile?.displayName?.takeIf { it.isNotBlank() }
                            ?: Firebase.auth.currentUser?.displayName
                            ?: "Local Lemon Car Member"

                        ChatThreadScreen(
                            chatViewModel = chatViewModel,
                            mainViewModel = mainViewModel,
                            currentUserName = senderName,
                            onBack = { navController.popBackStack() },
                            onOpenListing = { listingId ->
                                navController.navigate("car_detail/$listingId") {
                                    launchSingleTop = true
                                }
                            },
                            onStartVideoCall = { carId, carTitle, carPrice, calleeId, calleeName ->
                                mainViewModel.startVideoCall(
                                    listingId = carId,
                                    listingTitle = carTitle,
                                    listingPrice = carPrice,
                                    calleeId = calleeId,
                                    calleeName = calleeName
                                ) { callId ->
                                    navController.navigate(videoCallRoute(callId))
                                }
                            },
                            onOpenDirections = { targetListingId, convId ->
                                navController.navigate(directionsRoute(targetListingId, convId))
                            }
                        )
                    }

                    composable(ROUTE_LIVE_SUPPORT) {
                        val supportViewModel: LiveSupportViewModel = viewModel(
                            key = "${currentUserId}_live_support",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(
                                        app.getString(R.string.firestore_database_id)
                                    )
                                    LiveSupportViewModel(
                                        supportRepository = SupportRepository(db),
                                        currentUserId = currentUserId
                                    )
                                }
                            }
                        )
                        LiveSupportScreen(
                            viewModel = supportViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_FAQ) {
                        FaqScreen(
                            onBack = { navController.popBackStack() },
                            onOpenLiveSupport = { navController.navigate(ROUTE_LIVE_SUPPORT) }
                        )
                    }

                    composable(
                        route = ROUTE_VIDEO_CALL,
                        arguments = listOf(navArgument("callId") { type = NavType.StringType })
                    ) { entry ->
                        val callId = entry.arguments?.getString("callId") ?: return@composable
                        val appContext = LocalContext.current.applicationContext
                        val videoCallRepository = remember(appContext) {
                            val db = FirebaseFirestore.getInstance(
                                appContext.getString(R.string.firestore_database_id)
                            )
                            VideoCallRepository(db)
                        }
                        VideoCallScreen(
                            callId = callId,
                            currentUserId = currentUserId,
                            videoCallRepository = videoCallRepository,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = ROUTE_DIRECTIONS,
                        arguments = listOf(
                            navArgument("listingId") { type = NavType.StringType },
                            navArgument("conversationId") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val listingId = entry.arguments?.getString("listingId") ?: return@composable
                        val conversationId = entry.arguments?.getString("conversationId").orEmpty()
                        MeetupDirectionsScreen(
                            listingId = listingId,
                            conversationId = conversationId,
                            mainViewModel = mainViewModel,
                            onOpenChat = { convId ->
                                navController.navigate("chat_thread/$convId") {
                                    launchSingleTop = true
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_DEALERSHIPS) {
                        DealershipDirectoryScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenStorefront = { dealerId ->
                                navController.navigate(dealerStorefrontRoute(dealerId))
                            },
                            onManageMyDealership = { showDealerSetupSheet = true }
                        )
                    }

                    composable(
                        route = ROUTE_DEALER_STOREFRONT,
                        arguments = listOf(navArgument("dealerId") { type = NavType.StringType })
                    ) { entry ->
                        val dealerId = entry.arguments?.getString("dealerId") ?: return@composable
                        DealerStorefrontScreen(
                            dealerId = dealerId,
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id")
                            },
                            onMessageSeller = { targetListingId, prefill ->
                                navController.navigate(messageSellerRoute(targetListingId, prefill))
                            },
                            onEditMyDealership = { showDealerSetupSheet = true },
                            onOpenDealerPortal = {
                                navController.navigate(ROUTE_DEALER_PORTAL)
                            }
                        )
                    }

                    composable(ROUTE_DEALER_PORTAL) {
                        DealerPortalScreen(
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenListing = { id ->
                                navController.navigate("car_detail/$id")
                            },
                            onCreateSingleListing = {
                                navController.navigate(ROUTE_CREATE_LISTING)
                            },
                            onConfigureDealership = { showDealerSetupSheet = true },
                            onOpenDirections = { targetListingId ->
                                navController.navigate(directionsRoute(targetListingId))
                            }
                        )
                    }
                }
                }
            }
        }

        if (showDealerSetupSheet) {
            DealerProfileSetupSheet(
                existingProfile = myDealership,
                defaultCity = userProfile?.city?.ifBlank { null } ?: locationFilterState.cityLabel,
                isSaving = dealershipSaveBusy,
                onSave = { name, city, address, phone, hours, warranty, months, makes, desc, active ->
                    mainViewModel.saveMyDealershipProfile(
                        name = name,
                        city = city,
                        streetAddress = address,
                        phone = phone,
                        hoursLabel = hours,
                        warrantySummary = warranty,
                        warrantyMonths = months,
                        specialtyMakes = makes,
                        description = desc,
                        active = active
                    ) { success ->
                        if (success) showDealerSetupSheet = false
                    }
                },
                onDeactivate = if (myDealership?.active == true) {
                    {
                        mainViewModel.deactivateMyDealership { success ->
                            if (success) showDealerSetupSheet = false
                        }
                    }
                } else null,
                onDismiss = { showDealerSetupSheet = false }
            )
        }

        val activeIncomingCall = incomingCalls.firstOrNull()
        if (activeIncomingCall != null && currentRoute != ROUTE_VIDEO_CALL) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
            ) {
                IncomingVideoCallBanner(
                    call = activeIncomingCall,
                    onAccept = {
                        navController.navigate(videoCallRoute(activeIncomingCall.id)) {
                            launchSingleTop = true
                        }
                    },
                    onDecline = {
                        mainViewModel.declineIncomingCall(activeIncomingCall.id)
                    }
                )
            }
        }
        if (activeIncomingCall == null && activeGigLeaseAlert != null && currentRoute != ROUTE_PROFILE && currentRoute != ROUTE_VIDEO_CALL) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GigLeaseStatusAlertBanner(
                    alert = activeGigLeaseAlert,
                    onOpenTracker = {
                        mainViewModel.dismissGigLeaseAlert()
                        navController.navigate(ROUTE_PROFILE) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onDismiss = { mainViewModel.dismissGigLeaseAlert() }
                )
            }
        }
    }
}
