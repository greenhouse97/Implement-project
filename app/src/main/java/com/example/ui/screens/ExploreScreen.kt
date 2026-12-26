package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import com.example.data.model.CarSortOption
import com.example.data.model.GigLeaseApplication
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.MarketplaceConstants
import com.example.data.model.SavedSearchMatchEngine
import com.example.data.model.UiState
import com.example.location.GeoUtils
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.CarListingCard
import com.example.ui.components.EmptyFilterRecoveryActions
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExploreFilterSidebar
import com.example.ui.components.Formatters
import com.example.ui.components.GigLeaseApplicationScreen
import com.example.ui.components.GigLeasePickupPaymentScreen
import com.example.ui.components.GigLeaseTrackingDashboardScreen
import com.example.ui.components.HomeClosingProgressCard
import com.example.ui.components.HomeGigLeaseShortcutCard
import com.example.ui.components.InlineErrorRetryBanner
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.components.MonthlyBudgetFilterCard
import com.example.ui.components.NearbyCarsMapView
import com.example.ui.components.PickupPaymentTab
import com.example.ui.components.PriceTrendsCard
import com.example.ui.components.QuickCompareFloatingTray
import com.example.ui.components.QuickCompareModalSheet
import com.example.ui.components.SavedSearchAlertDialog
import com.example.ui.components.SidebarColorSwatchDot
import com.example.ui.components.TitleClosingWizardSheet
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    onOpenListing: (String) -> Unit,
    onCreateListing: () -> Unit,
    onOpenFaq: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDirections: (String) -> Unit = {},
    onOpenDealerships: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val exploreFilter by viewModel.exploreFilter.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val hasMoreActiveListings by viewModel.hasMoreActiveListings.collectAsStateWithLifecycle()
    val isLoadingMoreActiveListings by viewModel.isLoadingMoreActiveListings.collectAsStateWithLifecycle()
    val filteredState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val recentSearchesState by viewModel.recentSearchesState.collectAsStateWithLifecycle()
    val sellerRatingsMap by viewModel.sellerRatingsMap.collectAsStateWithLifecycle()
    val verifiedSellerIds by viewModel.verifiedSellerIds.collectAsStateWithLifecycle()
    val closingRooms by viewModel.closingRooms.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val compareListingIds by viewModel.compareListingIds.collectAsStateWithLifecycle()
    val trueCostPrefsState by viewModel.trueCostPrefsState.collectAsStateWithLifecycle()
    val trueCostSaveState by viewModel.trueCostSaveState.collectAsStateWithLifecycle()
    val gigLeaseApplicationsState by viewModel.gigLeaseApplicationsState.collectAsStateWithLifecycle()
    val gigLeaseSaveState by viewModel.gigLeaseSaveState.collectAsStateWithLifecycle()
    val savedSearchesState by viewModel.savedSearchesState.collectAsStateWithLifecycle()

    val allActiveListings = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val gigLeaseApplications = (gigLeaseApplicationsState as? UiState.Success)?.data.orEmpty()
    val savedSearches = (savedSearchesState as? UiState.Success)?.data.orEmpty()
    val savedSearchMatches = remember(savedSearches, allActiveListings) {
        SavedSearchMatchEngine.findMatches(savedSearches, allActiveListings)
    }
    val uniqueSavedMatchCount = remember(savedSearchMatches) {
        SavedSearchMatchEngine.uniqueMatchCount(savedSearchMatches)
    }
    val topSavedSearchMatch = savedSearchMatches.firstOrNull()
    val matchingCount = (filteredState as? UiState.Success)?.data?.size ?: 0
    val recentSearches = (recentSearchesState as? UiState.Success)?.data.orEmpty()
    val allConversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val availableCompareListings = remember(allActiveListings, locationFilter) {
        allActiveListings.map { car ->
            ListingWithDistance(
                listing = car,
                distanceMiles = GeoUtils.distanceMiles(
                    locationFilter.latitude,
                    locationFilter.longitude,
                    car.latitude,
                    car.longitude
                )
            )
        }
    }
    val compareListings = remember(compareListingIds, availableCompareListings) {
        compareListingIds.mapNotNull { id ->
            availableCompareListings.firstOrNull { it.listing.id == id }
        }
    }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showWideSidebar by remember { mutableStateOf(true) }
    var showSaveAlertDialog by remember { mutableStateOf(false) }
    var showBudgetTool by rememberSaveable { mutableStateOf(false) }
    var showCompareModal by rememberSaveable { mutableStateOf(false) }
    var isMapView by rememberSaveable { mutableStateOf(false) }
    var activeWizardRoomId by rememberSaveable { mutableStateOf<String?>(null) }
    var wizardInitialStep by rememberSaveable { mutableStateOf(0) }
    var showHomeGigLeaseTracker by rememberSaveable { mutableStateOf(false) }
    var activeHomePickupAppId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeHomePickupInitialTab by rememberSaveable { mutableStateOf(PickupPaymentTab.PAYMENTS) }
    var activeHomeGigLeaseApp by remember { mutableStateOf<GigLeaseApplication?>(null) }
    var dismissedMatchAlertId by rememberSaveable { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startLiveLocationUpdates()
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startLiveLocationUpdates()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val usePersistentSidebar = maxWidth >= 840.dp

        val openFilterSidebar: () -> Unit = {
            if (usePersistentSidebar) {
                showWideSidebar = !showWideSidebar
            } else {
                coroutineScope.launch { drawerState.open() }
            }
        }

        val feedContent: @Composable (Modifier) -> Unit = { hostModifier ->
            Scaffold(
                modifier = hostModifier,
                containerColor = MaterialTheme.colorScheme.background,
                floatingActionButton = {
                    if (!isMapView) {
                        FloatingActionButton(
                            onClick = onCreateListing,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("sell_car_fab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Sell Car", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            ) { innerPadding ->
                if (isMapView) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BrandLogoBadge(
                                        size = 34.dp,
                                        cornerRadius = 9.dp,
                                        testTag = "explore_map_brand_logo"
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Local Lemon Car",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "Interactive nearby car map",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val firstMapListingId = (filteredState as? UiState.Success)?.data?.firstOrNull()?.listing?.id
                                    if (!firstMapListingId.isNullOrBlank()) {
                                        IconButton(
                                            onClick = { onOpenDirections(firstMapListingId) },
                                            modifier = Modifier.testTag("explore_directions_shortcut_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Directions,
                                                contentDescription = "Directions and meetup map",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onOpenFaq,
                                        modifier = Modifier.testTag("explore_faq_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = "Help and FAQ"
                                        )
                                    }
                                    BadgedBox(
                                        badge = {
                                            if (uniqueSavedMatchCount > 0) {
                                                Badge(
                                                    modifier = Modifier.testTag("save_alert_match_badge")
                                                ) {
                                                    Text(
                                                        if (uniqueSavedMatchCount > 99) "99+" else uniqueSavedMatchCount.toString()
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        AssistChip(
                                            onClick = { showSaveAlertDialog = true },
                                            label = { Text("Save Alert") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.NotificationsActive,
                                                    contentDescription = if (uniqueSavedMatchCount > 0) {
                                                        "$uniqueSavedMatchCount saved alert matches"
                                                    } else {
                                                        null
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            modifier = Modifier.testTag("save_alert_chip")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExploreViewModeToggle(
                                    isMapView = true,
                                    onSelectMap = { isMapView = it }
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showCityPicker = true }
                                        .testTag("map_location_picker_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (locationFilter.limitByRadius) {
                                                "${locationFilter.cityLabel} · ${locationFilter.radiusMiles} mi"
                                            } else {
                                                "${locationFilter.cityLabel} · All"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val activeFilterCount = exploreFilter.activeAdvancedFilterCount()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable { openFilterSidebar() }
                                        .testTag("map_filter_sort_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        BadgedBox(
                                            badge = {
                                                if (activeFilterCount > 0) {
                                                    Badge { Text(activeFilterCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Open filter sidebar",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when (val state = filteredState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    InlineErrorRetryBanner(
                                        title = "Unable to load local cars",
                                        message = state.message,
                                        onRetry = { viewModel.retryActiveListings() },
                                        testTag = "explore_map_error_banner"
                                    )
                                }
                            }
                            is UiState.Success -> {
                                NearbyCarsMapView(
                                    listings = state.data,
                                    locationFilter = locationFilter,
                                    favoriteIds = favoriteIds,
                                    sellerRatingsMap = sellerRatingsMap,
                                    verifiedSellerIds = verifiedSellerIds,
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onOpenListing = onOpenListing,
                                    onOpenDirections = onOpenDirections,
                                    onRadiusChange = { miles -> viewModel.updateRadiusMiles(miles) },
                                    onToggleLimitByRadius = { limit -> viewModel.toggleLimitByRadius(limit) },
                                    onRecenterToMyLocation = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.startLiveLocationUpdates()
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = if (compareListings.isNotEmpty()) 168.dp else 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        BrandLogoBadge(
                                            size = 38.dp,
                                            cornerRadius = 10.dp,
                                            testTag = "explore_brand_logo"
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Local Lemon Car",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "Real-time cars near you",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = onOpenFaq,
                                            modifier = Modifier.testTag("explore_faq_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                                contentDescription = "Help and FAQ"
                                            )
                                        }
                                        BadgedBox(
                                            badge = {
                                                if (uniqueSavedMatchCount > 0) {
                                                    Badge(
                                                        modifier = Modifier.testTag("save_alert_match_badge")
                                                    ) {
                                                        Text(
                                                            if (uniqueSavedMatchCount > 99) "99+" else uniqueSavedMatchCount.toString()
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            AssistChip(
                                                onClick = { showSaveAlertDialog = true },
                                                label = { Text("Save Alert") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Outlined.NotificationsActive,
                                                        contentDescription = if (uniqueSavedMatchCount > 0) {
                                                            "$uniqueSavedMatchCount saved alert matches"
                                                        } else {
                                                            null
                                                        },
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                modifier = Modifier.testTag("save_alert_chip")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExploreViewModeToggle(
                                        isMapView = false,
                                        onSelectMap = { isMapView = it }
                                    )
                                    Text(
                                        text = "$matchingCount nearby",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                // Live Saved Search Alert Matches Banner
                if (topSavedSearchMatch != null && dismissedMatchAlertId != topSavedSearchMatch.savedSearch.id) {
                    item(key = "explore_saved_match_banner") {
                        val alertLabel = topSavedSearchMatch.savedSearch.label
                            .ifBlank { topSavedSearchMatch.savedSearch.keyword }
                            .ifBlank { topSavedSearchMatch.savedSearch.bodyType }
                            .ifBlank { "Saved Alert" }
                        val matchWord = if (topSavedSearchMatch.matchCount == 1) "car matches" else "cars match"
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_saved_match_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${topSavedSearchMatch.matchCount} $matchWord \"$alertLabel\"",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topSavedSearchMatch.sampleListingTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.applySavedSearch(topSavedSearchMatch.savedSearch) },
                                    modifier = Modifier.testTag("explore_saved_match_view_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.explore_saved_match_cta),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = { dismissedMatchAlertId = topSavedSearchMatch.savedSearch.id },
                                    modifier = Modifier.testTag("explore_saved_match_dismiss_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss match alert",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Synced Closing Room Progress Card
                item {
                    HomeClosingProgressCard(
                        closingRooms = closingRooms,
                        currentUserId = viewModel.currentUserId,
                        onResumeRoom = { room, stepIdx ->
                            wizardInitialStep = stepIdx
                            activeWizardRoomId = room.effectiveRoomId()
                        },
                        onStartNewRoom = {
                            wizardInitialStep = 0
                            activeWizardRoomId = ""
                        }
                    )
                }

                // Direct 1-Tap Rent-to-Own Payments, Statements & Pickup Shortcut
                if (gigLeaseApplications.isNotEmpty()) {
                    item(key = "home_gig_lease_shortcut") {
                        HomeGigLeaseShortcutCard(
                            applications = gigLeaseApplications,
                            onOpenPickupPayments = { app, tab ->
                                activeHomePickupInitialTab = tab
                                activeHomePickupAppId = app.effectiveId()
                            },
                            onOpenTracker = { showHomeGigLeaseTracker = true }
                        )
                    }
                }

                // Live Location & Radius Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showCityPicker = true }
                                        .testTag("location_picker_row"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (locationFilter.isLiveGps) Icons.Rounded.GpsFixed else Icons.Rounded.LocationOn,
                                        contentDescription = "Current location",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = locationFilter.cityLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (locationFilter.isLiveGps) "Live GPS active · Tap to switch city"
                                            else "Tap to switch city or enable GPS",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (!locationFilter.isLiveGps) {
                                    TextButton(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.startLiveLocationUpdates()
                                            } else {
                                                locationPermissionLauncher.launch(
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("enable_gps_button")
                                    ) {
                                        Text("Use GPS")
                                    }
                                }
                            }

                            // Radius filter bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (locationFilter.limitByRadius) {
                                        "Within ${locationFilter.radiusMiles} miles"
                                    } else {
                                        "Any distance"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Radius filter",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = locationFilter.limitByRadius,
                                        onCheckedChange = { viewModel.toggleLimitByRadius(it) },
                                        modifier = Modifier.testTag("radius_filter_switch")
                                    )
                                }
                            }

                            if (locationFilter.limitByRadius) {
                                Slider(
                                    value = locationFilter.radiusMiles.toFloat(),
                                    onValueChange = { viewModel.updateRadiusMiles(it.roundToInt()) },
                                    valueRange = 5f..250f,
                                    modifier = Modifier.testTag("radius_slider")
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MarketplaceConstants.RADIUS_OPTIONS.forEach { miles ->
                                        FilterChip(
                                            selected = locationFilter.radiusMiles == miles,
                                            onClick = { viewModel.updateRadiusMiles(miles) },
                                            label = { Text("$miles mi") },
                                            modifier = Modifier.testTag("radius_chip_$miles")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Search & Advanced Filters Bar + Recent Searches Quick Access
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = exploreFilter.keyword,
                                onValueChange = { viewModel.updateKeyword(it) },
                                placeholder = { Text("Search make, model, or city...") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (exploreFilter.keyword.trim().length >= 2) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.submitSearchQuery(exploreFilter.keyword)
                                                    focusManager.clearFocus()
                                                },
                                                modifier = Modifier.testTag("submit_search_button")
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = "Save & search")
                                            }
                                        }
                                        if (exploreFilter.keyword.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateKeyword("") }) {
                                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                            }
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        viewModel.submitSearchQuery(exploreFilter.keyword)
                                        focusManager.clearFocus()
                                    }
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { isSearchFocused = it.isFocused }
                                    .testTag("explore_search_input")
                            )

                            val activeFilterCount = exploreFilter.activeAdvancedFilterCount()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clickable { openFilterSidebar() }
                                    .testTag("filter_sort_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BadgedBox(
                                        badge = {
                                            if (activeFilterCount > 0) {
                                                Badge { Text(activeFilterCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Open filter sidebar",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (isSearchFocused && recentSearches.isNotEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recent_searches_panel")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Recent Searches",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = { viewModel.clearRecentSearches() },
                                            modifier = Modifier.testTag("clear_recent_searches_button")
                                        ) {
                                            Text("Clear all")
                                        }
                                    }
                                    recentSearches.forEach { item ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.applyRecentSearch(item.query)
                                                    focusManager.clearFocus()
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                                .testTag("recent_search_item_${item.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = item.query,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteRecentSearch(item.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove ${item.query}",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (recentSearches.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Recent searches",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                recentSearches.forEach { item ->
                                    AssistChip(
                                        onClick = {
                                            viewModel.applyRecentSearch(item.query)
                                            focusManager.clearFocus()
                                        },
                                        label = { Text(item.query) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${item.query}",
                                                modifier = Modifier
                                                    .size(15.dp)
                                                    .clickable { viewModel.deleteRecentSearch(item.id) }
                                            )
                                        },
                                        modifier = Modifier.testTag("recent_chip_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline Sort, Smart Buyer Presets, Body Types & Monthly Budget Tool
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Inline Sort Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sort:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CarSortOption.entries.forEach { option ->
                                FilterChip(
                                    selected = exploreFilter.sortOption == option,
                                    onClick = { viewModel.updateSortOption(option) },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("inline_sort_${option.name.lowercase()}")
                                )
                            }
                        }

                        // Smart Buyer Presets Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = showBudgetTool || exploreFilter.targetMonthlyBudgetUsd != null,
                                onClick = { showBudgetTool = !showBudgetTool },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        exploreFilter.targetMonthlyBudgetUsd?.let { budgetUsd ->
                                            "≤ ${Formatters.price(budgetUsd)}/mo"
                                        } ?: "Budget $/mo"
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_monthly_budget_chip")
                            )

                            val under15kSelected = exploreFilter.maxPrice == 15_000L &&
                                exploreFilter.targetMonthlyBudgetUsd == null
                            FilterChip(
                                selected = under15kSelected,
                                onClick = {
                                    viewModel.updateMaxPrice(if (under15kSelected) 150_000L else 15_000L)
                                },
                                label = { Text("Under $15k") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_under_15k_chip")
                            )

                            val lowMileageSelected = exploreFilter.maxMileage == 50_000L
                            FilterChip(
                                selected = lowMileageSelected,
                                onClick = {
                                    viewModel.updateMaxMileage(if (lowMileageSelected) 200_000L else 50_000L)
                                },
                                label = { Text("≤ 50k mi") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_low_mileage_chip")
                            )

                            FilterChip(
                                selected = exploreFilter.onlyVerifiedSellers,
                                onClick = { viewModel.toggleOnlyVerifiedSellers() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Verified Sellers") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_verified_sellers_chip")
                            )

                            FilterChip(
                                selected = exploreFilter.onlyDealers,
                                onClick = { viewModel.toggleOnlyDealersExploreFilter() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(stringResource(R.string.explore_dealers_only_chip)) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("explore_dealers_only_chip")
                            )

                            AssistChip(
                                onClick = onOpenDealerships,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(stringResource(R.string.explore_dealerships_shortcut)) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("explore_dealerships_shortcut")
                            )

                            val electricSelected = exploreFilter.fuelType.equals("Electric", ignoreCase = true)
                            FilterChip(
                                selected = electricSelected,
                                onClick = {
                                    viewModel.updateFuelType(if (electricSelected) "All" else "Electric")
                                },
                                label = { Text("Electric") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_electric_chip")
                            )

                            if (exploreFilter.hasAnyFilter()) {
                                AssistChip(
                                    onClick = {
                                        showBudgetTool = false
                                        viewModel.clearAllFilters()
                                    },
                                    label = { Text("Reset All") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("preset_reset_all_chip")
                                )
                            }
                        }

                        AnimatedVisibility(visible = showBudgetTool) {
                            MonthlyBudgetFilterCard(
                                activeBudgetUsd = exploreFilter.targetMonthlyBudgetUsd,
                                onApplyBudget = { monthlyUsd, derivedMax ->
                                    viewModel.applyMonthlyBudgetFilter(monthlyUsd, derivedMax)
                                    showBudgetTool = false
                                },
                                onClearBudget = {
                                    viewModel.clearMonthlyBudgetFilter()
                                    showBudgetTool = false
                                },
                                onClose = { showBudgetTool = false }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarketplaceConstants.BODY_TYPES.forEach { bodyType ->
                                FilterChip(
                                    selected = exploreFilter.bodyType == bodyType,
                                    onClick = { viewModel.updateBodyType(bodyType) },
                                    label = { Text(bodyType) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("body_chip_$bodyType")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssistChip(
                                onClick = { openFilterSidebar() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Filters · Mileage · MPG · Drivetrain") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("open_advanced_filters_chip")
                            )
                            FilterChip(
                                selected = exploreFilter.onlyGigZeroDown,
                                onClick = { viewModel.toggleOnlyGigZeroDown() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(stringResource(R.string.gig_filter_chip_label)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltContainer,
                                    selectedLabelColor = CobaltOnContainer,
                                    selectedLeadingIconColor = CobaltPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_zero_down_filter_chip")
                            )
                            if (exploreFilter.maxMileage < 200000L) {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateMaxMileage(200000L) },
                                    label = { Text("≤ ${exploreFilter.maxMileage / 1000}k mi") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear mileage filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_mileage_chip")
                                )
                            }
                            if (exploreFilter.drivetrain != "All") {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateDrivetrain("All") },
                                    label = { Text("Drive: ${exploreFilter.drivetrain}") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear drivetrain filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_drivetrain_chip")
                                )
                            }
                            if (exploreFilter.minMpg > 0) {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateMinMpg(0) },
                                    label = { Text("${exploreFilter.minMpg}+ MPG") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear MPG filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_mpg_chip")
                                )
                            }
                            if (exploreFilter.transmission != "All") {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateTransmission("All") },
                                    label = { Text("Trans: ${exploreFilter.transmission}") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear transmission filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_transmission_chip")
                                )
                            }
                            if (exploreFilter.fuelType != "All") {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateFuelType("All") },
                                    label = { Text("Fuel: ${exploreFilter.fuelType}") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear fuel type filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_fuel_chip")
                                )
                            }
                            if (exploreFilter.color != "All") {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updateColor("All") },
                                    leadingIcon = { SidebarColorSwatchDot(exploreFilter.color) },
                                    label = { Text("Color: ${exploreFilter.color}") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear color filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_color_chip")
                                )
                            }
                            if (exploreFilter.paymentMethod != "All") {
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.updatePaymentMethod("All") },
                                    label = { Text(exploreFilter.paymentMethod) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear payment method filter",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_payment_chip")
                                )
                            }
                        }

                        if (exploreFilter.onlyGigZeroDown || exploreFilter.gigPlatformFilter != "All") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Work Type:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                (listOf("All") + MarketplaceConstants.GIG_PLATFORMS).forEach { platform ->
                                    FilterChip(
                                        selected = exploreFilter.gigPlatformFilter == platform,
                                        onClick = { viewModel.updateGigPlatformFilter(platform) },
                                        label = { Text(platform) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        modifier = Modifier.testTag("gig_platform_filter_$platform")
                                    )
                                }
                            }
                        }
                    }
                }

                // Local Average Price Trends Visualization by Car Model
                item(key = "price_trends_visualization") {
                    PriceTrendsCard(
                        allListings = allActiveListings,
                        locationFilter = locationFilter,
                        initialKeyword = exploreFilter.keyword
                    )
                }

                // Active Listings Feed
                when (val state = filteredState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            InlineErrorRetryBanner(
                                title = "Unable to load local cars",
                                message = state.message,
                                onRetry = { viewModel.retryActiveListings() },
                                testTag = "explore_list_error_banner"
                            )
                        }
                    }

                    is UiState.Success -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.data.size} ${if (state.data.size == 1) "car" else "cars"} matching",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = buildString {
                                        append("Sorted: ${exploreFilter.sortOption.label}")
                                        append(" · Max ${Formatters.price(exploreFilter.maxPrice)}")
                                        if (exploreFilter.transmission != "All") {
                                            append(" · ${exploreFilter.transmission}")
                                        }
                                        if (exploreFilter.fuelType != "All") {
                                            append(" · ${exploreFilter.fuelType}")
                                        }
                                        if (exploreFilter.color != "All") {
                                            append(" · ${exploreFilter.color}")
                                        }
                                        if (exploreFilter.paymentMethod != "All") {
                                            append(" · ${exploreFilter.paymentMethod}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (state.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No local cars match your filters",
                                    subtitle = "Remove a constraint below, widen your radius, or list the first car nearby.",
                                    action = {
                                        EmptyFilterRecoveryActions(
                                            exploreFilter = exploreFilter,
                                            locationFilter = locationFilter,
                                            onClearKeyword = { viewModel.updateKeyword("") },
                                            onResetBodyType = { viewModel.updateBodyType("All") },
                                            onResetMaxPrice = { viewModel.updateMaxPrice(150_000L) },
                                            onResetMileage = { viewModel.updateMaxMileage(200_000L) },
                                            onToggleVerified = { viewModel.toggleOnlyVerifiedSellers() },
                                            onExpandRadius = { viewModel.toggleLimitByRadius(false) },
                                            onResetAll = {
                                                viewModel.toggleLimitByRadius(false)
                                                viewModel.clearAllFilters()
                                            },
                                            onCreateListing = onCreateListing
                                        )
                                    }
                                )
                            }
                        } else {
                            items(
                                items = state.data,
                                key = { it.listing.id }
                            ) { item ->
                                CarListingCard(
                                    listing = item.listing,
                                    distanceMiles = item.distanceMiles,
                                    isFavorite = favoriteIds.contains(item.listing.id),
                                    onToggleFavorite = { viewModel.toggleFavorite(item.listing) },
                                    onClick = { onOpenListing(item.listing.id) },
                                    sellerRating = sellerRatingsMap[item.listing.sellerId],
                                    isSellerVerified = item.listing.sellerVerified || verifiedSellerIds.contains(item.listing.sellerId),
                                    isComparing = compareListingIds.contains(item.listing.id),
                                    onToggleCompare = { viewModel.toggleCompareListing(item.listing.id) }
                                )
                            }
                        }
                        if (hasMoreActiveListings) {
                            item(key = "load_more_active_listings") {
                                LoadMoreActionButton(
                                    label = stringResource(R.string.load_more_listings),
                                    isLoading = isLoadingMoreActiveListings,
                                    onClick = { viewModel.loadMoreActiveListings() },
                                    testTag = "load_more_listings_button"
                                )
                            }
                        }
                    }
                }
            }
                    QuickCompareFloatingTray(
                        selectedListings = compareListings,
                        onOpenCompare = { showCompareModal = true },
                        onClearCompare = { viewModel.clearCompareListings() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 720.dp)
                            .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                    )
                }
        }
        }
        }

        if (usePersistentSidebar) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showWideSidebar) {
                    ExploreFilterSidebar(
                        filter = exploreFilter,
                        matchingCount = matchingCount,
                        onUpdateSort = viewModel::updateSortOption,
                        onUpdateMinPrice = viewModel::updateMinPrice,
                        onUpdateMaxPrice = viewModel::updateMaxPrice,
                        onUpdateMaxMileage = viewModel::updateMaxMileage,
                        onUpdateTransmission = viewModel::updateTransmission,
                        onUpdateMinMpg = viewModel::updateMinMpg,
                        onUpdateDrivetrain = viewModel::updateDrivetrain,
                        onUpdateFuelType = viewModel::updateFuelType,
                        onUpdateColor = viewModel::updateColor,
                        onUpdatePaymentMethod = viewModel::updatePaymentMethod,
                        onToggleVerifiedSellers = viewModel::toggleOnlyVerifiedSellers,
                        onResetAll = viewModel::clearAllFilters,
                        onClose = { showWideSidebar = false },
                        modifier = Modifier.width(308.dp)
                    )
                    VerticalDivider()
                }
                feedContent(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        ExploreFilterSidebar(
                            filter = exploreFilter,
                            matchingCount = matchingCount,
                            onUpdateSort = viewModel::updateSortOption,
                            onUpdateMinPrice = viewModel::updateMinPrice,
                            onUpdateMaxPrice = viewModel::updateMaxPrice,
                            onUpdateMaxMileage = viewModel::updateMaxMileage,
                            onUpdateTransmission = viewModel::updateTransmission,
                            onUpdateMinMpg = viewModel::updateMinMpg,
                            onUpdateDrivetrain = viewModel::updateDrivetrain,
                            onUpdateFuelType = viewModel::updateFuelType,
                            onUpdateColor = viewModel::updateColor,
                            onUpdatePaymentMethod = viewModel::updatePaymentMethod,
                            onToggleVerifiedSellers = viewModel::toggleOnlyVerifiedSellers,
                            onResetAll = viewModel::clearAllFilters,
                            onClose = { coroutineScope.launch { drawerState.close() } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            ) {
                feedContent(Modifier.fillMaxSize())
            }
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text("Choose Search Location") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceConstants.CITY_PRESETS.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectCityPreset(preset)
                                    showCityPicker = false
                                }
                                .testTag("city_preset_${preset.label}"),
                            shape = MaterialTheme.shapes.small,
                            color = if (locationFilter.cityLabel == preset.label) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showSaveAlertDialog) {
        SavedSearchAlertDialog(
            initialLocation = locationFilter,
            initialFilter = exploreFilter,
            onDismiss = { showSaveAlertDialog = false },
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
                showSaveAlertDialog = false
            }
        )
    }

    val wizardRoomTarget = activeWizardRoomId
    if (wizardRoomTarget != null) {
        val selectedRoom = closingRooms.firstOrNull { it.effectiveRoomId() == wizardRoomTarget }
        val homeStateCode = remember(locationFilter.cityLabel) {
            JurisdictionRegistrationEngine.defaultDraftForListing(
                com.example.data.model.CarListing(city = locationFilter.cityLabel)
            ).stateCode
        }
        val inspections by viewModel.inspections.collectAsStateWithLifecycle()
        val inspectionBusy by viewModel.inspectionActionBusy.collectAsStateWithLifecycle()
        var showWizardInspectionSheet by remember { mutableStateOf(false) }
        val roomInspection = remember(inspections, selectedRoom?.effectiveRoomId(), selectedRoom?.listingId) {
            selectedRoom?.let { r ->
                inspections.firstOrNull { insp ->
                    (r.effectiveRoomId().isNotBlank() && insp.closingRoomId == r.effectiveRoomId()) ||
                        (!r.listingId.isNullOrBlank() && insp.listingId == r.listingId)
                }
            }
        }
        TitleClosingWizardSheet(
            initialOriginState = selectedRoom?.originStateCode ?: homeStateCode,
            initialDestinationState = selectedRoom?.destinationStateCode ?: if (homeStateCode == "KY") "CA" else "KY",
            initialVehicleTitle = selectedRoom?.vehicleTitle.orEmpty(),
            initialVin = selectedRoom?.vin.orEmpty(),
            initialSalePriceUsd = selectedRoom?.salePriceUsd ?: 18_000L,
            initialBuyerName = selectedRoom?.buyerName ?: userProfile?.displayName.orEmpty(),
            existingRoom = selectedRoom,
            activeConversations = allConversations,
            currentUserId = viewModel.currentUserId,
            initialStep = wizardInitialStep,
            onSaveClosingRoom = { room, silent ->
                viewModel.saveClosingRoom(room, silent = silent) { saved ->
                    if (activeWizardRoomId == "") {
                        activeWizardRoomId = saved.effectiveRoomId()
                    }
                }
            },
            driveSureInspection = roomInspection,
            onOpenDriveSureInspection = { showWizardInspectionSheet = true },
            onOpenListingForReview = { reviewListingId ->
                activeWizardRoomId = null
                onOpenListing(reviewListingId)
            },
            onDismiss = { activeWizardRoomId = null }
        )
        if (showWizardInspectionSheet && roomInspection != null) {
            com.example.ui.components.DriveSureInspectionSheet(
                listing = roomInspection.listingId.let { viewModel.findListingById(it) },
                vehicleTitle = roomInspection.vehicleTitle,
                currentUserId = viewModel.currentUserId,
                currentUserName = userProfile?.displayName.orEmpty().ifBlank { "User" },
                inspection = roomInspection,
                isBusy = inspectionBusy,
                onDismiss = { showWizardInspectionSheet = false },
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

    if (showCompareModal) {
        QuickCompareModalSheet(
            selectedListings = compareListings,
            sellerRatingsMap = sellerRatingsMap,
            verifiedSellerIds = verifiedSellerIds,
            availableListings = availableCompareListings,
            onAddListing = { viewModel.toggleCompareListing(it) },
            onRemoveListing = { viewModel.toggleCompareListing(it) },
            onOpenListing = { listingId ->
                showCompareModal = false
                onOpenListing(listingId)
            },
            onClearAll = {
                viewModel.clearCompareListings()
                showCompareModal = false
            },
            onDismiss = { showCompareModal = false },
            savedPrefsState = trueCostPrefsState,
            saveState = trueCostSaveState,
            onSaveAssumptions = { viewModel.saveTrueCostAssumptions(it) },
            onResetSavedAssumptions = { viewModel.resetSavedTrueCostAssumptions() },
            onRetryLoadPrefs = { viewModel.retryTrueCostAssumptions() },
            onClearSaveState = { viewModel.clearTrueCostSaveState() }
        )
    }

    if (showHomeGigLeaseTracker) {
        GigLeaseTrackingDashboardScreen(
            applicationsState = gigLeaseApplicationsState,
            onStartNew = {
                viewModel.resetGigLeaseSaveState()
                activeHomeGigLeaseApp = viewModel.createDraftGigLeaseApplication(city = locationFilter.cityLabel)
            },
            onOpenApplication = { app ->
                viewModel.resetGigLeaseSaveState()
                activeHomeGigLeaseApp = app
            },
            onOpenPickupPayments = { app ->
                activeHomePickupInitialTab = PickupPaymentTab.PAYMENTS
                activeHomePickupAppId = app.effectiveId()
            },
            onDuplicateAsDraft = { source ->
                viewModel.resetGigLeaseSaveState()
                activeHomeGigLeaseApp = viewModel.duplicateGigLeaseAsDraft(source)
            },
            onWithdrawApplication = { target ->
                viewModel.withdrawGigLeaseApplication(target.effectiveId())
            },
            onDeleteDraft = { target ->
                viewModel.deleteGigLeaseApplication(target.effectiveId())
            },
            onRetry = { viewModel.retryGigLeaseApplications() },
            onDismiss = { showHomeGigLeaseTracker = false }
        )
    }

    val openHomeApp = activeHomeGigLeaseApp
    if (openHomeApp != null) {
        GigLeaseApplicationScreen(
            initialApplication = openHomeApp,
            saveState = gigLeaseSaveState,
            onSaveApplication = { updated, submitForReview, callback ->
                viewModel.saveGigLeaseApplication(
                    application = updated,
                    submitForReview = submitForReview,
                    onResult = { res ->
                        callback(res)
                        if (res.isSuccess && submitForReview) {
                            activeHomeGigLeaseApp = null
                        } else if (res.isSuccess) {
                            res.getOrNull()?.let { activeHomeGigLeaseApp = it }
                        }
                    }
                )
            },
            onDismiss = { activeHomeGigLeaseApp = null }
        )
    }

    val targetHomePickupId = activeHomePickupAppId
    if (targetHomePickupId != null) {
        val livePickupApp = gigLeaseApplications.firstOrNull { it.effectiveId() == targetHomePickupId }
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
                initialTab = activeHomePickupInitialTab,
                onDismiss = { activeHomePickupAppId = null }
            )
        }
    }
}

@Composable
private fun ExploreViewModeToggle(
    isMapView: Boolean,
    onSelectMap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.testTag("explore_view_mode_toggle")
    ) {
        SegmentedButton(
            selected = !isMapView,
            onClick = { onSelectMap(false) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {
                SegmentedButtonDefaults.Icon(active = !isMapView) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            modifier = Modifier.testTag("explore_list_mode_button")
        ) {
            Text(stringResource(R.string.explore_view_list))
        }
        SegmentedButton(
            selected = isMapView,
            onClick = { onSelectMap(true) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {
                SegmentedButtonDefaults.Icon(active = isMapView) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            modifier = Modifier.testTag("explore_map_mode_button")
        ) {
            Text(stringResource(R.string.explore_view_map))
        }
    }
}
