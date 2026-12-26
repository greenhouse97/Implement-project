package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.AuthHelper
import com.example.data.model.CarListing
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.GigLeaseApplication
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.SellerTitlePrep
import com.example.data.model.UiState
import com.example.ui.components.DealerProfileSetupSheet
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.DriverLicenseVerificationDialog
import com.example.ui.components.EditActiveListingDialog
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GigLeaseApplicationScreen
import com.example.ui.components.GigLeaseHubCard
import com.example.ui.components.GigLeasePickupPaymentScreen
import com.example.ui.components.GigLeaseStatusAlertBanner
import com.example.ui.components.GigLeaseTrackingDashboardScreen
import com.example.ui.components.ListingPerformanceDashboardDialog
import com.example.ui.components.ListingPerformanceSummaryCard
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.components.ProfileHubHelpers
import com.example.ui.components.ProfileReceivedMessageCard
import com.example.ui.components.ProfileSavedCarRow
import com.example.ui.components.ProfileSavedSearchRow
import com.example.ui.components.ProfileSellerListingCard
import com.example.ui.components.SavedSearchAlertDialog
import com.example.ui.components.SellerFirstTimeTitleChecklistSheet
import com.example.ui.components.SellerReviewItemCard
import com.example.ui.components.HomeClosingProgressCard
import com.example.ui.components.SellerReviewSummaryCard
import com.example.ui.components.SellerTitlePrepHubCard
import com.example.ui.components.SellerVerificationPromptCard
import com.example.ui.components.SellerVerifiedBadge
import com.example.ui.components.OutStateImportChecklistSheet
import com.example.ui.components.OutStateImportPrepHubCardSection
import com.example.ui.components.TitleClosingWizardSheet
import com.example.data.model.OutStateImportPrep
import com.example.data.model.TransferType
import com.example.data.model.OutStateImportComplianceEngine
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

private enum class ProfileHubMode {
    OVERVIEW,
    SELLER,
    BUYER
}

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenListing: (String) -> Unit,
    onOpenSaved: () -> Unit,
    onApplySavedSearch: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenMessages: () -> Unit,
    onCreateListing: () -> Unit,
    onOpenLiveSupport: () -> Unit,
    onOpenFaq: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDealershipDirectory: () -> Unit = {},
    onOpenDealerStorefront: (String) -> Unit = {},
    onOpenDealerPortal: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val hasMoreMyListings by viewModel.hasMoreMyListings.collectAsStateWithLifecycle()
    val isLoadingMoreMyListings by viewModel.isLoadingMoreMyListings.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val savedSearchesState by viewModel.savedSearchesState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val mySellerReviewsState by viewModel.mySellerReviewsState.collectAsStateWithLifecycle()
    val hasMoreMySellerReviews by viewModel.hasMoreMySellerReviews.collectAsStateWithLifecycle()
    val isLoadingMoreMySellerReviews by viewModel.isLoadingMoreMySellerReviews.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val exploreFilter by viewModel.exploreFilter.collectAsStateWithLifecycle()
    val isCurrentUserVerified by viewModel.isCurrentUserVerified.collectAsStateWithLifecycle()
    val sellerVerificationState by viewModel.sellerVerificationState.collectAsStateWithLifecycle()
    val titlePrepBusy by viewModel.titlePrepBusy.collectAsStateWithLifecycle()

    val authUser = Firebase.auth.currentUser
    var hubMode by remember { mutableStateOf(ProfileHubMode.OVERVIEW) }
    var showActiveOnlyListings by remember { mutableStateOf(true) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var showCreateAlertDialog by remember { mutableStateOf(false) }
    var showDealerSetupSheet by remember { mutableStateOf(false) }
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()
    val dealershipSaveBusy by viewModel.dealershipSaveBusy.collectAsStateWithLifecycle()
    var listingToEdit by remember { mutableStateOf<CarListing?>(null) }
    var listingToDelete by remember { mutableStateOf<CarListing?>(null) }
    var activeTitlePrepForSheet by remember { mutableStateOf<SellerTitlePrep?>(null) }

    var notifPermissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
    }

    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: authUser?.displayName
        ?: "Local Lemon Car Member"
    val email = userProfile?.email ?: authUser?.email ?: ""
    val city = userProfile?.city ?: "Marksville, LA"
    val bio = userProfile?.bio ?: "Local car shopper & seller on Local Lemon Car"
    val notifyMessages = userProfile?.notifyMessages ?: true
    val notifySavedSearches = userProfile?.notifySavedSearches ?: true

    val savedCars = (favoritesState as? UiState.Success)?.data.orEmpty()
    val savedSearches = (savedSearchesState as? UiState.Success)?.data.orEmpty()
    val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val sellerTitlePreps by viewModel.sellerTitlePreps.collectAsStateWithLifecycle()
    val closingRooms by viewModel.closingRooms.collectAsStateWithLifecycle()
    val gigLeaseApplicationsState by viewModel.gigLeaseApplicationsState.collectAsStateWithLifecycle()
    val gigLeaseSaveState by viewModel.gigLeaseSaveState.collectAsStateWithLifecycle()
    val activeGigLeaseAlert by viewModel.activeGigLeaseAlert.collectAsStateWithLifecycle()
    var activeGigLeaseApp by remember { mutableStateOf<GigLeaseApplication?>(null) }
    var showGigLeaseDashboard by remember { mutableStateOf(false) }
    var showFinancingOverview by remember { mutableStateOf(false) }
    var activePickupAppId by remember { mutableStateOf<String?>(null) }
    val outStateImportPrepsState by viewModel.outStateImportPrepsState.collectAsStateWithLifecycle()
    val outStateImportPreps = (outStateImportPrepsState as? UiState.Success)?.data.orEmpty()
    var activeOutStatePrepForSheet by remember { mutableStateOf<OutStateImportPrep?>(null) }
    var activeProfileWizardRoomId by remember { mutableStateOf<String?>(null) }
    var profileWizardInitialStep by remember { mutableStateOf(0) }
    val listingPerformanceDashboardState by viewModel.listingPerformanceDashboardState.collectAsStateWithLifecycle()
    val performanceTimeRange by viewModel.performanceTimeRange.collectAsStateWithLifecycle()
    var showPerformanceDashboard by remember { mutableStateOf(false) }
    val activeMyListings = remember(myListings) { myListings.filter { it.status == "active" } }
    val soldMyListings = remember(myListings) { myListings.filter { it.status != "active" } }
    val displayedListings = if (showActiveOnlyListings) activeMyListings else myListings

    val allConversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val receivedMessages = remember(allConversations, viewModel.currentUserId) {
        ProfileHubHelpers.filterReceivedMessages(allConversations, viewModel.currentUserId)
    }

    val allMarketplaceCars = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val photoLookup = remember(allMarketplaceCars, myListings) {
        (allMarketplaceCars + myListings).associate { it.id to it.photoBase64 }
    }

    val mySellerReviews = remember(mySellerReviewsState, viewModel.currentUserId) {
        (mySellerReviewsState as? UiState.Success)?.data
            ?.filter { it.sellerId == viewModel.currentUserId }
            .orEmpty()
    }

    val showSellerSections = hubMode != ProfileHubMode.BUYER
    val showBuyerSections = hubMode != ProfileHubMode.SELLER

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrandLogoBadge(
                        size = 34.dp,
                        cornerRadius = 9.dp,
                        testTag = "profile_brand_logo"
                    )
                    Text("Profile", style = MaterialTheme.typography.headlineMedium)
                }
            }

            // Profile Header Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = displayName, style = MaterialTheme.typography.titleLarge)
                                    if (isCurrentUserVerified) {
                                        SellerVerifiedBadge(compact = true)
                                    }
                                }
                                if (email.isNotBlank()) {
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = city,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }

                        if (bio.isNotBlank()) {
                            Text(
                                text = bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Active Cars", activeMyListings.size) { hubMode = ProfileHubMode.SELLER }
                            StatPill("Received", receivedMessages.size, onClick = onOpenMessages)
                            StatPill("Saved Cars", savedCars.size, onClick = onOpenSaved)
                            StatPill("Alerts", savedSearches.size) { hubMode = ProfileHubMode.BUYER }
                        }
                    }
                }
            }

            // Hub Role Switcher
            item {
                val modes = listOf(
                    ProfileHubMode.OVERVIEW to stringResource(R.string.profile_mode_overview),
                    ProfileHubMode.SELLER to stringResource(R.string.profile_mode_seller),
                    ProfileHubMode.BUYER to stringResource(R.string.profile_mode_buyer)
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_mode_switcher")
                ) {
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = hubMode == mode,
                            onClick = { hubMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            modifier = Modifier.testTag("profile_mode_${mode.name.lowercase()}")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Live Synced Closing Rooms Card
            item {
                HomeClosingProgressCard(
                    closingRooms = closingRooms,
                    currentUserId = viewModel.currentUserId,
                    onResumeRoom = { room, stepIdx ->
                        profileWizardInitialStep = stepIdx
                        activeProfileWizardRoomId = room.effectiveRoomId()
                    },
                    onStartNewRoom = {
                        profileWizardInitialStep = 0
                        activeProfileWizardRoomId = ""
                    }
                )
            }

            // Live Status Change Banner (ACTION_NEEDED / APPROVED)
            item(key = "gig_lease_alert_banner") {
                GigLeaseStatusAlertBanner(
                    alert = activeGigLeaseAlert,
                    onOpenTracker = {
                        viewModel.dismissGigLeaseAlert()
                        showGigLeaseDashboard = true
                    },
                    onDismiss = { viewModel.dismissGigLeaseAlert() }
                )
            }

            // Rent-to-Own & Gig-Approval Compact Tracker Card (visible in Overview & Buyer modes)
            if (showBuyerSections) {
                item {
                    GigLeaseHubCard(
                        applicationsState = gigLeaseApplicationsState,
                        onOpenTracker = { showGigLeaseDashboard = true },
                        onStartNew = {
                            viewModel.resetGigLeaseSaveState()
                            activeGigLeaseApp = viewModel.createDraftGigLeaseApplication(city = city)
                        },
                        onRetry = { viewModel.retryGigLeaseApplications() }
                    )
                }
                item(key = "financing_options_hub_card") {
                    FinancingOptionsHubCard(
                        onOpenOverview = { showFinancingOverview = true }
                    )
                }
            }

            // SELLER HUB: Verification Prompt + Manage Active & Sold Listings
            if (showSellerSections) {
                item(key = "seller_dealership_hub_card") {
                    val dealer = myDealership
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_dealership_hub_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dealer?.name?.ifBlank { null }
                                            ?: stringResource(R.string.dealer_setup_hub_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when {
                                            dealer == null -> stringResource(R.string.dealer_setup_hub_subtitle)
                                            dealer.active -> "Active storefront · ${dealer.hoursLabel}"
                                            else -> "Paused storefront (hidden from public directory)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (dealer != null && dealer.hasWarrantyCoverage()) {
                                DealerWarrantyBadge(warrantyText = dealer.warrantySummary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showDealerSetupSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_manage_dealership_button")
                                ) {
                                    Text(
                                        if (dealer != null) stringResource(R.string.dealer_setup_edit_cta)
                                        else stringResource(R.string.dealer_setup_start_cta)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (dealer != null) {
                                            onOpenDealerStorefront(dealer.effectiveDealerId())
                                        } else {
                                            onOpenDealershipDirectory()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_view_dealerships_button")
                                ) {
                                    Text(
                                        if (dealer != null) stringResource(R.string.dealership_visit_storefront)
                                        else stringResource(R.string.explore_dealerships_shortcut)
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenDealerPortal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_open_dealer_portal_button")
                            ) {
                                Text(stringResource(R.string.dealer_portal_open_cta))
                            }
                        }
                    }
                }
                item {
                    SellerVerificationPromptCard(
                        isVerified = isCurrentUserVerified,
                        onVerifyClick = {
                            viewModel.resetSellerVerificationState()
                            showVerifyDialog = true
                        }
                    )
                }
                item {
                    SellerTitlePrepHubCard(
                        preps = sellerTitlePreps,
                        onStartNewPrep = {
                            activeTitlePrepForSheet = FirstTimeTitleComplianceEngine.createDefaultPrep(
                                sellerId = viewModel.currentUserId,
                                cityLabel = city
                            )
                        },
                        onOpenPrep = { prep ->
                            activeTitlePrepForSheet = prep
                        },
                        onDeletePrep = { prep ->
                            viewModel.deleteSellerTitlePrep(prep)
                        },
                        onToggleItem = { prep, itemId ->
                            viewModel.toggleChecklistItem(prep, itemId)
                        },
                        onSaveDeadline = { prep, item ->
                            viewModel.saveTitleDeadline(prep, item)
                        },
                        onDeleteDeadline = { prep, deadlineId ->
                            viewModel.removeTitleDeadline(prep, deadlineId)
                        },
                        onToggleDeadlineDone = { prep, deadlineId ->
                            viewModel.toggleTitleDeadlineDone(prep, deadlineId)
                        },
                        defaultStateCode = remember(city) {
                            JurisdictionRegistrationEngine.defaultDraftForListing(
                                CarListing(city = city)
                            ).stateCode
                        },
                        closingRooms = closingRooms,
                        activeConversations = allConversations,
                        currentUserId = viewModel.currentUserId,
                        onSaveClosingRoom = { room, silent ->
                            viewModel.saveClosingRoom(room, silent = silent)
                        }
                    )
                }
                item {
                    OutStateImportPrepHubCardSection(
                        preps = outStateImportPreps,
                        onStartNewPrep = {
                            activeOutStatePrepForSheet = OutStateImportComplianceEngine.createDefaultPrep(
                                userId = viewModel.currentUserId,
                                transferType = TransferType.OUT_OF_STATE,
                                sourceStateOrCountry = "TX",
                                cityLabel = city,
                                vehicleTitle = "Out-of-State Transfer"
                            )
                        },
                        onOpenPrep = { prep ->
                            activeOutStatePrepForSheet = prep
                        },
                        onDeletePrep = { prep ->
                            viewModel.deleteOutStateImportPrep(prep.id)
                        }
                    )
                }
                item(key = "seller_listing_performance_summary") {
                    ListingPerformanceSummaryCard(
                        dashboardState = listingPerformanceDashboardState,
                        selectedRange = performanceTimeRange,
                        onOpenDashboard = { showPerformanceDashboard = true },
                        onRetry = { viewModel.retryListingPerformance() },
                        onCreateListing = onCreateListing
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.profile_active_listings),
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = onCreateListing,
                                modifier = Modifier.testTag("profile_list_car_button")
                            ) {
                                Text("+ List a Car")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = showActiveOnlyListings,
                                onClick = { showActiveOnlyListings = true },
                                label = { Text("Active (${activeMyListings.size})") },
                                modifier = Modifier.testTag("profile_listings_active_tab")
                            )
                            FilterChip(
                                selected = !showActiveOnlyListings,
                                onClick = { showActiveOnlyListings = false },
                                label = { Text("All (${myListings.size} · ${soldMyListings.size} Sold)") },
                                modifier = Modifier.testTag("profile_listings_all_tab")
                            )
                        }
                    }
                }

                if (displayedListings.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.DirectionsCar,
                            title = if (showActiveOnlyListings && soldMyListings.isNotEmpty()) {
                                "No active listings right now"
                            } else {
                                "You haven't listed any cars"
                            },
                            subtitle = "Post your vehicle so local buyers can message you, or switch to All to view sold cars.",
                            action = {
                                Button(onClick = onCreateListing) {
                                    Text("Post Your Car")
                                }
                            },
                            modifier = Modifier.testTag("profile_listings_empty")
                        )
                    }
                } else {
                    items(displayedListings, key = { "my_${it.id}" }) { car ->
                        ProfileSellerListingCard(
                            car = car,
                            onOpen = { onOpenListing(car.id) },
                            onEdit = { listingToEdit = car },
                            onMarkSold = { viewModel.markListingSold(car.id) },
                            onDelete = { listingToDelete = car }
                        )
                    }
                    if (hasMoreMyListings) {
                        item(key = "load_more_my_listings") {
                            LoadMoreActionButton(
                                label = stringResource(R.string.load_more_my_listings),
                                isLoading = isLoadingMoreMyListings,
                                onClick = { viewModel.loadMoreMyListings() },
                                testTag = "load_more_my_listings_button"
                            )
                        }
                    }
                }

                // SELLER HUB: Received Messages
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_received_messages_header"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.profile_received_messages)} (${receivedMessages.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = onOpenMessages,
                            modifier = Modifier.testTag("profile_open_inbox_button")
                        ) {
                            Text(stringResource(R.string.open_inbox))
                        }
                    }
                }

                if (receivedMessages.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "No received messages yet",
                            subtitle = "Buyer inquiries on your active car listings and incoming replies will appear right here.",
                            modifier = Modifier.testTag("profile_received_messages_empty")
                        )
                    }
                } else {
                    val visibleMsgs = if (hubMode == ProfileHubMode.OVERVIEW) {
                        receivedMessages.take(3)
                    } else {
                        receivedMessages
                    }
                    items(visibleMsgs, key = { "recv_${it.id}" }) { conv ->
                        ProfileReceivedMessageCard(
                            conv = conv,
                            photoBase64 = photoLookup[conv.listingId],
                            currentUserId = viewModel.currentUserId,
                            onOpenThread = { onOpenConversation(conv.id) }
                        )
                    }
                }
            }

            // BUYER HUB: Saved Cars & Saved Searches
            if (showBuyerSections) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_saved_cars_header"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.saved_cars_title)} (${savedCars.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = onOpenSaved,
                            modifier = Modifier.testTag("profile_view_all_saved_button")
                        ) {
                            Text(stringResource(R.string.view_all_saved))
                        }
                    }
                }

                if (savedCars.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "No saved cars yet",
                            subtitle = "Tap the heart icon on any vehicle in Explore to keep track of it here.",
                            modifier = Modifier.testTag("profile_saved_cars_empty")
                        )
                    }
                } else {
                    val visibleCars = if (hubMode == ProfileHubMode.OVERVIEW) savedCars.take(3) else savedCars
                    items(visibleCars, key = { "saved_${it.listingId}" }) { fav ->
                        ProfileSavedCarRow(
                            fav = fav,
                            onOpenListing = { onOpenListing(fav.listingId) },
                            onRemove = { viewModel.removeFavorite(fav.listingId) },
                            fallbackPhotoBase64 = photoLookup[fav.listingId]
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_saved_searches_header"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.profile_saved_searches)} (${savedSearches.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = { showCreateAlertDialog = true },
                            modifier = Modifier.testTag("profile_new_saved_search_button")
                        ) {
                            Text("+ New Alert")
                        }
                    }
                }

                if (savedSearches.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "No saved searches yet",
                            subtitle = "Save your location, make, model, and budget filters to receive instant match alerts.",
                            action = {
                                OutlinedButton(onClick = { showCreateAlertDialog = true }) {
                                    Text("Create Search Alert")
                                }
                            },
                            modifier = Modifier.testTag("profile_saved_searches_empty")
                        )
                    }
                } else {
                    val visibleSearches = if (hubMode == ProfileHubMode.OVERVIEW) {
                        savedSearches.take(3)
                    } else {
                        savedSearches
                    }
                    items(visibleSearches, key = { "search_${it.id}" }) { search ->
                        ProfileSavedSearchRow(
                            search = search,
                            onRunSearch = {
                                viewModel.applySavedSearch(search)
                                onApplySavedSearch()
                            },
                            onToggleAlerts = { enabled ->
                                viewModel.toggleSavedSearchAlert(search.id, enabled)
                            },
                            onDelete = { viewModel.deleteSavedSearch(search.id) }
                        )
                    }
                }
            }

            // Seller Reputation & Received Reviews
            if (showSellerSections) {
                item {
                    SellerReviewSummaryCard(
                        reviews = mySellerReviews,
                        title = stringResource(R.string.your_seller_reputation),
                        emptySubtitle = "Once buyers rate a test drive, chat, or purchase, your star score and reviews will appear here.",
                        modifier = Modifier.testTag("profile_seller_reputation_card")
                    )
                }

                if (mySellerReviews.isNotEmpty()) {
                    items(mySellerReviews, key = { "received_${it.id}" }) { review ->
                        SellerReviewItemCard(review = review, isOwnReview = false)
                    }
                }
                if (hasMoreMySellerReviews) {
                    item(key = "load_more_my_reviews") {
                        LoadMoreActionButton(
                            label = stringResource(R.string.load_more_reviews),
                            isLoading = isLoadingMoreMySellerReviews,
                            onClick = { viewModel.loadMoreMySellerReviews() },
                            testTag = "load_more_my_reviews_button"
                        )
                    }
                }
            }

            // Notification Preferences Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                        }

                        if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Grant System Notification Permission")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Direct seller messages", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Notify when a seller or buyer sends a message",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notifyMessages,
                                onCheckedChange = { checked ->
                                    viewModel.updateNotificationPrefs(checked, notifySavedSearches)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Saved search matches", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Notify when new cars match your saved alerts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notifySavedSearches,
                                onCheckedChange = { checked ->
                                    viewModel.updateNotificationPrefs(notifyMessages, checked)
                                }
                            )
                        }
                    }
                }
            }

            // Help, FAQ & Live Support Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.live_support_title), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = stringResource(R.string.live_support_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = onOpenLiveSupport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_live_support_button")
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.live_support_cta))
                        }
                        OutlinedButton(
                            onClick = onOpenFaq,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_faq_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.faq_title))
                        }
                    }
                }
            }

            // Sign Out
            item {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        AuthHelper.signOut(credentialManager = credentialManager, scope = scope)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(displayName) }
        var cityInput by remember { mutableStateOf(city) }
        var bioInput by remember { mutableStateOf(bio) }
        var radiusInput by remember { mutableIntStateOf(userProfile?.preferredRadiusMiles?.toInt() ?: 25) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(50) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it.take(80) },
                        label = { Text("Home City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it.take(250) },
                        label = { Text("Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Preferred Radius: $radiusInput mi", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = radiusInput.toFloat(),
                        onValueChange = { radiusInput = it.roundToInt() },
                        valueRange = 5f..250f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            displayName = nameInput,
                            city = cityInput,
                            bio = bioInput,
                            preferredRadiusMiles = radiusInput,
                            notifyMessages = notifyMessages,
                            notifySavedSearches = notifySavedSearches
                        ) { success ->
                            if (success) showEditDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    val editingListing = listingToEdit
    if (editingListing != null) {
        EditActiveListingDialog(
            listing = editingListing,
            allActiveListings = allMarketplaceCars,
            searchRadiusMiles = locationFilter.radiusMiles,
            onLoadGallerySlots = { targetId, coverBase64 ->
                viewModel.loadListingGalleryForEditor(targetId, coverBase64)
            },
            onDismiss = { listingToEdit = null },
            onSave = { price, mileage, condition, description, onComplete ->
                viewModel.updateActiveListing(
                    listingId = editingListing.id,
                    price = price,
                    mileage = mileage,
                    condition = condition,
                    description = description
                ) { result ->
                    onComplete(result.isSuccess)
                }
            },
            onSaveWithGallery = { price, mileage, condition, description, gallerySlots, onComplete ->
                viewModel.updateActiveListing(
                    listingId = editingListing.id,
                    price = price,
                    mileage = mileage,
                    condition = condition,
                    description = description,
                    updatedGallerySlots = gallerySlots
                ) { result ->
                    onComplete(result.isSuccess)
                }
            }
        )
    }

    val deletingListing = listingToDelete
    if (deletingListing != null) {
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            title = { Text("Delete Listing?") },
            text = {
                Text("Remove ${deletingListing.title} permanently from Local Lemon Car?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteListing(deletingListing.id)
                        listingToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_listing_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showCreateAlertDialog) {
        SavedSearchAlertDialog(
            initialLocation = locationFilter,
            initialFilter = exploreFilter,
            onDismiss = { showCreateAlertDialog = false },
            onSave = { label, locLabel, lat, lng, radius, makeVal, modelVal, kwVal, bodyVal, minP, maxP, maxMi, transVal, fuelVal, driveVal, mpgVal ->
                viewModel.saveCurrentSearchAsAlert(
                    customLabel = label,
                    customLocationLabel = locLabel,
                    customCenterLat = lat,
                    customCenterLng = lng,
                    customRadiusMiles = radius,
                    customMake = makeVal,
                    customModel = modelVal,
                    customKeyword = kwVal,
                    customBodyType = bodyVal,
                    customMinPrice = minP,
                    customMaxPrice = maxP,
                    customMaxMileage = maxMi,
                    customTransmission = transVal,
                    customFuelType = fuelVal,
                    customDrivetrain = driveVal,
                    customMinMpg = mpgVal
                )
                showCreateAlertDialog = false
            }
        )
    }

    if (showVerifyDialog) {
        DriverLicenseVerificationDialog(
            verificationState = sellerVerificationState,
            onCaptureUri = { uri, tempFile ->
                viewModel.verifyDriverLicenseFromUri(
                    context = context,
                    imageUri = uri,
                    tempFileToDelete = tempFile
                )
            },
            onReset = { viewModel.resetSellerVerificationState() },
            onDismiss = { showVerifyDialog = false }
        )
    }

    val editingPrep = activeTitlePrepForSheet
    if (editingPrep != null) {
        SellerFirstTimeTitleChecklistSheet(
            initialPrep = editingPrep,
            allowEditingVehicleTitle = editingPrep.listingId.isNullOrBlank(),
            isSaving = titlePrepBusy,
            saveButtonLabel = stringResource(R.string.seller_mso_save_cta),
            onToggleItem = { currentPrep, itemId, note ->
                viewModel.toggleChecklistItem(currentPrep, itemId, itemNote = note)
            },
            onSave = { updated ->
                viewModel.saveSellerTitlePrep(updated) { res ->
                    if (res.isSuccess) {
                        activeTitlePrepForSheet = null
                    }
                }
            },
            onDismiss = { activeTitlePrepForSheet = null }
        )
    }

    val outStatePrep = activeOutStatePrepForSheet
    if (outStatePrep != null) {
        OutStateImportChecklistSheet(
            initialPrep = outStatePrep,
            defaultCityLabel = city,
            onDismiss = { activeOutStatePrepForSheet = null },
            onSave = { saved ->
                viewModel.saveOutStateImportPrep(saved)
                activeOutStatePrepForSheet = null
            }
        )
    }

    val wizardTargetId = activeProfileWizardRoomId
    if (wizardTargetId != null) {
        val selectedRoom = closingRooms.firstOrNull { it.effectiveRoomId() == wizardTargetId }
        val profileStateCode = remember(city) {
            JurisdictionRegistrationEngine.defaultDraftForListing(CarListing(city = city)).stateCode
        }
        val inspections by viewModel.inspections.collectAsStateWithLifecycle()
        val inspectionBusy by viewModel.inspectionActionBusy.collectAsStateWithLifecycle()
        var showProfileInspectionSheet by remember { mutableStateOf(false) }
        val roomInspection = remember(inspections, selectedRoom?.effectiveRoomId(), selectedRoom?.listingId) {
            selectedRoom?.let { r ->
                inspections.firstOrNull { insp ->
                    (r.effectiveRoomId().isNotBlank() && insp.closingRoomId == r.effectiveRoomId()) ||
                        (!r.listingId.isNullOrBlank() && insp.listingId == r.listingId)
                }
            }
        }
        TitleClosingWizardSheet(
            initialOriginState = selectedRoom?.originStateCode ?: profileStateCode,
            initialDestinationState = selectedRoom?.destinationStateCode ?: if (profileStateCode == "KY") "CA" else "KY",
            initialVehicleTitle = selectedRoom?.vehicleTitle.orEmpty(),
            initialVin = selectedRoom?.vin.orEmpty(),
            initialSalePriceUsd = selectedRoom?.salePriceUsd ?: 18_000L,
            initialSellerName = selectedRoom?.sellerName ?: displayName,
            existingRoom = selectedRoom,
            activeConversations = allConversations,
            currentUserId = viewModel.currentUserId,
            initialStep = profileWizardInitialStep,
            onSaveClosingRoom = { room, silent ->
                viewModel.saveClosingRoom(room, silent = silent) { saved ->
                    if (activeProfileWizardRoomId == "") {
                        activeProfileWizardRoomId = saved.effectiveRoomId()
                    }
                }
            },
            driveSureInspection = roomInspection,
            onOpenDriveSureInspection = { showProfileInspectionSheet = true },
            onOpenListingForReview = { reviewListingId ->
                activeProfileWizardRoomId = null
                onOpenListing(reviewListingId)
            },
            onDismiss = { activeProfileWizardRoomId = null }
        )
        if (showProfileInspectionSheet && roomInspection != null) {
            com.example.ui.components.DriveSureInspectionSheet(
                listing = roomInspection.listingId.let { viewModel.findListingById(it) },
                vehicleTitle = roomInspection.vehicleTitle,
                currentUserId = viewModel.currentUserId,
                currentUserName = displayName.ifBlank { "User" },
                inspection = roomInspection,
                isBusy = inspectionBusy,
                onDismiss = { showProfileInspectionSheet = false },
                onSubmitRequest = { _, _, _ -> },
                onAccept = { insp, note -> viewModel.acceptDriveSureInspection(insp, note) },
                onCounterProposal = { insp, dt, loc, note -> viewModel.counterDriveSureInspection(insp, dt, loc, note) },
                onDecline = { insp, reason -> viewModel.declineDriveSureInspection(insp, reason) },
                onCancel = { insp, reason -> viewModel.cancelDriveSureInspection(insp, reason) },
                onSaveDraft = { insp, name, creds, items, photos ->
                    viewModel.saveDriveSureChecklistDraft(insp, name, creds, items, photos)
                },
                onFinalize = { insp, name, creds, items, photos, ack ->
                    viewModel.finalizeDriveSureInspection(insp, name, creds, items, photos, ack)
                }
            )
        }
    }

    if (showGigLeaseDashboard) {
        GigLeaseTrackingDashboardScreen(
            applicationsState = gigLeaseApplicationsState,
            onStartNew = {
                viewModel.resetGigLeaseSaveState()
                activeGigLeaseApp = viewModel.createDraftGigLeaseApplication(city = city)
            },
            onOpenApplication = { app ->
                viewModel.resetGigLeaseSaveState()
                activeGigLeaseApp = app
            },
            onOpenPickupPayments = { app ->
                activePickupAppId = app.effectiveId()
            },
            onDuplicateAsDraft = { source ->
                viewModel.resetGigLeaseSaveState()
                activeGigLeaseApp = viewModel.duplicateGigLeaseAsDraft(source)
            },
            onWithdrawApplication = { target ->
                viewModel.withdrawGigLeaseApplication(target.effectiveId())
            },
            onDeleteDraft = { target ->
                viewModel.deleteGigLeaseApplication(target.effectiveId())
            },
            onRetry = { viewModel.retryGigLeaseApplications() },
            onDismiss = { showGigLeaseDashboard = false }
        )
    }

    if (showFinancingOverview) {
        FinancingLandingScreen(
            onCheckOptions = {
                showFinancingOverview = false
                viewModel.resetGigLeaseSaveState()
                activeGigLeaseApp = viewModel.createDraftGigLeaseApplication(city = city)
            },
            onCheckOptionsWithPreCheck = { preCheck ->
                showFinancingOverview = false
                viewModel.resetGigLeaseSaveState()
                activeGigLeaseApp = viewModel.createDraftGigLeaseApplication(city = city).copy(
                    dateOfBirth = preCheck.dateOfBirth,
                    stateCode = preCheck.stateCode,
                    driverLicenseNumber = preCheck.driverLicenseNumber,
                    licenseExpiration = preCheck.licenseExpiration,
                    licenseValidNonSuspended = preCheck.licenseValidNonSuspended,
                    noDuiPast5Years = preCheck.noDuiPast5Years,
                    noMajorAccidentsPast3Years = preCheck.noMajorAccidentsPast3Years
                )
            },
            onDismiss = { showFinancingOverview = false }
        )
    }

    val openGigLeaseApp = activeGigLeaseApp
    if (openGigLeaseApp != null) {
        GigLeaseApplicationScreen(
            initialApplication = openGigLeaseApp,
            saveState = gigLeaseSaveState,
            onSaveApplication = { updated, submitForReview, callback ->
                viewModel.saveGigLeaseApplication(
                    application = updated,
                    submitForReview = submitForReview,
                    onResult = { res ->
                        callback(res)
                        if (res.isSuccess && submitForReview) {
                            activeGigLeaseApp = null
                        } else if (res.isSuccess) {
                            res.getOrNull()?.let { activeGigLeaseApp = it }
                        }
                    }
                )
            },
            onDismiss = { activeGigLeaseApp = null }
        )
    }

    val targetPickupId = activePickupAppId
    if (targetPickupId != null) {
        val livePickupApp = (gigLeaseApplicationsState as? UiState.Success)?.data
            ?.firstOrNull { it.effectiveId() == targetPickupId }
        if (livePickupApp != null) {
            GigLeasePickupPaymentScreen(
                application = livePickupApp,
                onSavePickupProgress = { ids, note, confirmed ->
                    viewModel.saveGigLeasePickupProgress(
                        applicationId = livePickupApp.effectiveId(),
                        completedChecklistIds = ids,
                        pickupScheduleNote = note,
                        pickupSettlementConfirmed = confirmed
                    )
                },
                onLogPayment = { amountUsd, daysCovered, note ->
                    viewModel.logGigLeasePayment(
                        application = livePickupApp,
                        amountUsd = amountUsd,
                        daysCovered = daysCovered,
                        referenceNote = note
                    )
                },
                onRemovePayment = { paymentId ->
                    viewModel.removeGigLeasePayment(
                        application = livePickupApp,
                        paymentId = paymentId
                    )
                },
                onLogFlexiblePayment = { submission ->
                    viewModel.logFlexibleGigLeasePayment(
                        application = livePickupApp,
                        submission = submission
                    )
                },
                onSaveAchDecisions = { items, carriedUsd, message ->
                    viewModel.saveAchExceptionDecisions(
                        application = livePickupApp,
                        items = items,
                        carriedForwardShortfallUsd = carriedUsd,
                        successMessage = message
                    )
                },
                onSavePaperMail = { prefs, message ->
                    viewModel.saveGigLeasePaperMail(
                        application = livePickupApp,
                        preferences = prefs,
                        successMessage = message
                    )
                },
                onDeferDueAtPickup = { request ->
                    viewModel.deferGigLeaseDueAtPickup(
                        application = livePickupApp,
                        request = request
                    )
                },
                onDismiss = { activePickupAppId = null }
            )
        }
    }

    if (showPerformanceDashboard) {
        ListingPerformanceDashboardDialog(
            dashboardState = listingPerformanceDashboardState,
            selectedRange = performanceTimeRange,
            onSelectRange = { viewModel.selectPerformanceTimeRange(it) },
            onRetry = { viewModel.retryListingPerformance() },
            onEditListing = { target ->
                showPerformanceDashboard = false
                listingToEdit = target
            },
            onOpenListing = onOpenListing,
            onOpenInbox = onOpenMessages,
            onCreateListing = onCreateListing,
            onDismiss = { showPerformanceDashboard = false }
        )
    }

    if (showDealerSetupSheet) {
        DealerProfileSetupSheet(
            existingProfile = myDealership,
            defaultCity = city.ifBlank { locationFilter.cityLabel },
            isSaving = dealershipSaveBusy,
            onSave = { name, dCity, address, phone, hours, warranty, months, makes, desc, active ->
                viewModel.saveMyDealershipProfile(
                    name = name,
                    city = dCity,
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
                    viewModel.deactivateMyDealership { success ->
                        if (success) showDealerSetupSheet = false
                    }
                }
            } else null,
            onDismiss = { showDealerSetupSheet = false }
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    count: Int,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) {
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        } else {
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        }
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
