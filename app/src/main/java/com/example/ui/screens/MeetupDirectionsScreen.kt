package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.MapLayerStyle
import com.example.data.model.MeetupNavigationEngine
import com.example.data.model.MeetupRouteResult
import com.example.data.model.SafeExchangeZone
import com.example.data.model.SafeExchangeZoneType
import com.example.data.model.UiState
import com.example.data.repository.GooglePlacesRepository
import com.example.data.repository.GoogleRoutesRepository
import com.example.data.repository.PlacesSearchResult
import com.example.ui.components.CustomMeetupSpotDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineErrorRetryBanner
import com.example.ui.components.InlineSuccessActionBanner
import com.example.ui.components.MapViewHelpers
import com.example.ui.components.MeetupSpotSearchBar
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ErrorMessageMapper
import com.example.util.RapidTapGuard
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun MeetupDirectionsScreen(
    listingId: String,
    conversationId: String = "",
    mainViewModel: MainViewModel,
    routesRepository: GoogleRoutesRepository = remember { GoogleRoutesRepository() },
    placesRepository: GooglePlacesRepository = remember { GooglePlacesRepository() },
    onOpenChat: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeState by mainViewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by mainViewModel.myListingsState.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversationsState.collectAsStateWithLifecycle()
    val locationFilter by mainViewModel.locationFilter.collectAsStateWithLifecycle()

    val car = remember(activeState, myListingsState, listingId) {
        val active = (activeState as? UiState.Success)?.data.orEmpty()
        val mine = (myListingsState as? UiState.Success)?.data.orEmpty()
        (active + mine).firstOrNull { it.id == listingId }
    }

    val existingConversation = remember(conversationsState, conversationId, listingId) {
        val convs = (conversationsState as? UiState.Success)?.data.orEmpty()
        if (conversationId.isNotBlank()) {
            convs.firstOrNull { it.id == conversationId }
        } else {
            convs.firstOrNull { it.listingId == listingId }
        }
    }

    var hasCoarseLocation by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCoarseLocation = granted
        if (granted) {
            mainViewModel.startLiveLocationUpdates()
        }
    }

    val isMapsKeyConfigured = remember {
        MapViewHelpers.isMapsApiKeyConfigured(BuildConfig.MAPS_API_KEY)
    }

    if (car == null) {
        val isLoading = activeState is UiState.Loading || myListingsState is UiState.Loading
        DirectionsMissingListingScaffold(
            isLoading = isLoading,
            onRetry = { mainViewModel.retryActiveListings() },
            onBack = onBack
        )
        return
    }

    val baseZones = remember(car) {
        MeetupNavigationEngine.buildSafeExchangeZones(car)
    }
    var customAndPlaceZones by remember(car.id) { mutableStateOf<List<SafeExchangeZone>>(emptyList()) }
    val allZones = remember(customAndPlaceZones, baseZones) {
        (customAndPlaceZones + baseZones).distinctBy { it.id }
    }
    var selectedZoneId by rememberSaveable(car.id) {
        mutableStateOf(allZones.firstOrNull()?.id.orEmpty())
    }
    val selectedZone = remember(allZones, selectedZoneId) {
        allZones.firstOrNull { it.id == selectedZoneId } ?: allZones.first()
    }
    var mapLayer by rememberSaveable { mutableStateOf(MapLayerStyle.NORMAL) }
    var routeState by remember(car.id) { mutableStateOf<MeetupRouteResult?>(null) }
    var isLoadingRoute by remember(car.id) { mutableStateOf(true) }
    var routeRetryTick by remember { mutableIntStateOf(0) }
    var isSharingPin by remember { mutableStateOf(false) }
    var shareSuccessBanner by remember { mutableStateOf<String?>(null) }
    var inlineActionError by remember { mutableStateOf<String?>(null) }
    var launchFailed by remember { mutableStateOf(false) }

    var placeSearchQuery by rememberSaveable(car.id) { mutableStateOf("") }
    var isSearchingPlaces by remember { mutableStateOf(false) }
    var placeSearchStatus by remember { mutableStateOf<String?>(null) }
    var showCustomSpotDialog by remember { mutableStateOf(false) }
    var isResolvingCustomSpot by remember { mutableStateOf(false) }
    val shareTapGuard = remember { RapidTapGuard(700L) }

    val pinSharedMessage = stringResource(R.string.directions_pin_shared_title)
    val linkCopiedMessage = stringResource(R.string.directions_link_copied)

    LaunchedEffect(locationFilter.latitude, locationFilter.longitude, selectedZone.id, routeRetryTick) {
        isLoadingRoute = true
        inlineActionError = null
        routeState = runCatching {
            routesRepository.computeDrivingRoute(
                originLat = locationFilter.latitude,
                originLng = locationFilter.longitude,
                destLat = selectedZone.latitude,
                destLng = selectedZone.longitude
            )
        }.getOrElse { err ->
            inlineActionError = ErrorMessageMapper.toUserMessage(
                err,
                "Could not refresh driving route. Showing estimated distance."
            )
            MeetupNavigationEngine.estimateStraightLineRoute(
                originLat = locationFilter.latitude,
                originLng = locationFilter.longitude,
                destLat = selectedZone.latitude,
                destLng = selectedZone.longitude
            )
        }
        isLoadingRoute = false
    }

    val isOwnListing = car.sellerId == mainViewModel.currentUserId
    val canSharePin = !isOwnListing || existingConversation != null

    val runPlaceSearch: (String, SafeExchangeZoneType) -> Unit = { query, suggestedType ->
        if (!isSearchingPlaces) {
            isSearchingPlaces = true
            placeSearchStatus = "Searching nearby meetup spots…"
            coroutineScope.launch {
                when (val result = placesRepository.searchSafeMeetupSpots(
                    query = query,
                    nearLat = car.latitude,
                    nearLng = car.longitude,
                    cityLabel = car.city,
                    suggestedType = suggestedType
                )) {
                    is PlacesSearchResult.Success -> {
                        if (result.places.isEmpty()) {
                            placeSearchStatus = "No live places matched \"$query\". Try another search or add a Custom Spot."
                        } else {
                            customAndPlaceZones = (result.places + customAndPlaceZones.filter { it.isCustomManualSpot }).distinctBy { it.id }
                            selectedZoneId = result.places.first().id
                            placeSearchStatus = "Found ${result.places.size} Google Places near ${car.city}."
                        }
                    }
                    is PlacesSearchResult.KeyNotConfigured -> {
                        placeSearchStatus = result.message
                    }
                    is PlacesSearchResult.Error -> {
                        placeSearchStatus = result.message
                    }
                }
                isSearchingPlaces = false
            }
        }
    }

    val copyMapLinkAction: () -> Unit = {
        val webUrl = MeetupNavigationEngine.buildGoogleMapsWebDirectionsUrl(
            selectedZone.latitude,
            selectedZone.longitude
        )
        copyToClipboard(context, "Meetup Directions", webUrl)
        launchFailed = false
        inlineActionError = null
        shareSuccessBanner = linkCopiedMessage
    }

    val openExternalNavAction: () -> Unit = {
        val opened = launchGoogleMapsNavigation(
            context = context,
            destLat = selectedZone.latitude,
            destLng = selectedZone.longitude
        )
        if (opened) {
            launchFailed = false
            inlineActionError = null
        } else {
            launchFailed = true
            shareSuccessBanner = null
        }
    }

    MeetupDirectionsContent(
        car = car,
        originLat = locationFilter.latitude,
        originLng = locationFilter.longitude,
        originLabel = locationFilter.cityLabel.ifBlank { "Your Area" },
        zones = allZones,
        selectedZone = selectedZone,
        mapLayer = mapLayer,
        routeResult = routeState,
        isLoadingRoute = isLoadingRoute,
        isMapsKeyConfigured = isMapsKeyConfigured,
        hasCoarseLocation = hasCoarseLocation,
        canSharePin = canSharePin,
        isSharingPin = isSharingPin,
        launchFailed = launchFailed,
        inlineErrorMessage = inlineActionError,
        successBannerMessage = shareSuccessBanner,
        openChatConversationId = existingConversation?.id?.takeIf { it.isNotBlank() && onOpenChat != null },
        searchQuery = placeSearchQuery,
        isSearchingPlaces = isSearchingPlaces,
        searchStatusMessage = placeSearchStatus,
        onSearchQueryChange = { placeSearchQuery = it },
        onSearchPlaces = runPlaceSearch,
        onOpenCustomSpotDialog = { showCustomSpotDialog = true },
        onSelectZone = { zone ->
            selectedZoneId = zone.id
            launchFailed = false
            inlineActionError = null
            shareSuccessBanner = null
        },
        onSelectLayer = { layer -> mapLayer = layer },
        onRetryRoute = {
            inlineActionError = null
            routeRetryTick += 1
        },
        onCopyMapLink = copyMapLinkAction,
        onOpenChat = { convId -> onOpenChat?.invoke(convId) },
        onRecenterGps = {
            if (hasCoarseLocation) {
                mainViewModel.startLiveLocationUpdates()
            } else {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        },
        onSharePin = {
            if (!isSharingPin && canSharePin && shareTapGuard.allow()) {
                isSharingPin = true
                inlineActionError = null
                shareSuccessBanner = null
                mainViewModel.shareMeetupPinToChat(
                    listing = car,
                    zone = selectedZone,
                    route = routeState,
                    existingConversation = existingConversation
                ) { result ->
                    isSharingPin = false
                    result.onSuccess {
                        shareSuccessBanner = pinSharedMessage
                    }.onFailure { err ->
                        inlineActionError = ErrorMessageMapper.toUserMessage(
                            err,
                            "Could not share meetup pin. Check your signal and tap Retry."
                        )
                    }
                }
            }
        },
        onOpenExternalNavigation = openExternalNavAction,
        onBack = onBack
    )

    if (showCustomSpotDialog) {
        CustomMeetupSpotDialog(
            initialCity = car.city.ifBlank { "Local Area" },
            isResolving = isResolvingCustomSpot,
            onDismiss = { if (!isResolvingCustomSpot) showCustomSpotDialog = false },
            onConfirm = { spotName, address ->
                isResolvingCustomSpot = true
                coroutineScope.launch {
                    val resolvedCoords = resolveAddressCoordinates(
                        context = context,
                        query = if (address.contains(car.city, ignoreCase = true) || car.city.isBlank()) {
                            address
                        } else {
                            "$address, ${car.city}"
                        }
                    )
                    val customZone = SafeExchangeZone(
                        id = "custom_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                        name = spotName,
                        subtitle = if (resolvedCoords != null) {
                            address
                        } else {
                            "$address (approximate pin — confirm in Google Maps)"
                        },
                        type = SafeExchangeZoneType.VEHICLE_AREA,
                        latitude = resolvedCoords?.first ?: car.latitude,
                        longitude = resolvedCoords?.second ?: car.longitude,
                        cityLabel = car.city.ifBlank { "Local Area" },
                        address = address,
                        isCustomManualSpot = true
                    )
                    customAndPlaceZones = (listOf(customZone) + customAndPlaceZones).distinctBy { it.id }
                    selectedZoneId = customZone.id
                    placeSearchStatus = if (resolvedCoords != null) {
                        "Added custom meetup spot: $spotName"
                    } else {
                        "Added \"$spotName\" using approximate listing coordinates — verify address in Google Maps."
                    }
                    isResolvingCustomSpot = false
                    showCustomSpotDialog = false
                }
            }
        )
    }
}

@Suppress("DEPRECATION")
private suspend fun resolveAddressCoordinates(
    context: Context,
    query: String
): Pair<Double, Double>? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
        val geocoder = Geocoder(context, Locale.US)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            null // Avoid blocking callback; fallback safely keeps manual label honest
        } else {
            val matches = geocoder.getFromLocationName(query, 1)
            val first = matches?.firstOrNull() ?: return@runCatching null
            first.latitude to first.longitude
        }
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectionsMissingListingScaffold(
    isLoading: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.directions_screen_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("directions_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyStateCard(
                        title = "Listing unavailable",
                        subtitle = "Go back or retry loading active vehicles to plan directions and a safe meetup spot."
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("directions_missing_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry_action))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetupDirectionsContent(
    car: CarListing,
    originLat: Double,
    originLng: Double,
    originLabel: String,
    zones: List<SafeExchangeZone>,
    selectedZone: SafeExchangeZone,
    mapLayer: MapLayerStyle,
    routeResult: MeetupRouteResult?,
    isLoadingRoute: Boolean,
    isMapsKeyConfigured: Boolean,
    hasCoarseLocation: Boolean,
    canSharePin: Boolean,
    isSharingPin: Boolean,
    onSelectZone: (SafeExchangeZone) -> Unit,
    onSelectLayer: (MapLayerStyle) -> Unit,
    onRecenterGps: () -> Unit,
    onSharePin: () -> Unit,
    onOpenExternalNavigation: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    launchFailed: Boolean = false,
    inlineErrorMessage: String? = null,
    successBannerMessage: String? = null,
    openChatConversationId: String? = null,
    onRetryRoute: () -> Unit = {},
    onCopyMapLink: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    searchQuery: String = "",
    isSearchingPlaces: Boolean = false,
    searchStatusMessage: String? = null,
    onSearchQueryChange: (String) -> Unit = {},
    onSearchPlaces: (String, SafeExchangeZoneType) -> Unit = { _, _ -> },
    onOpenCustomSpotDialog: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.directions_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = car.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("directions_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCopyMapLink,
                        modifier = Modifier.testTag("directions_copy_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.directions_copy_link_cta),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenExternalNavigation,
                        modifier = Modifier.testTag("directions_open_external_gmaps_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.directions_open_external_gmaps_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (!isMapsKeyConfigured) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directions_missing_key_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.directions_maps_key_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isMapsKeyConfigured) {
                    LiveGoogleDirectionsMap(
                        originLat = originLat,
                        originLng = originLng,
                        originLabel = originLabel,
                        zones = zones,
                        selectedZone = selectedZone,
                        mapLayer = mapLayer,
                        routeResult = routeResult,
                        hasCoarseLocation = hasCoarseLocation,
                        onSelectZone = onSelectZone,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DirectionsRouteRadarPreview(
                        originLat = originLat,
                        originLng = originLng,
                        originLabel = originLabel,
                        zones = zones,
                        selectedZone = selectedZone,
                        mapLayer = mapLayer,
                        routeResult = routeResult,
                        onSelectZone = onSelectZone,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Map layer toggles overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapLayerStyle.entries.forEach { style ->
                        val selected = mapLayer == style
                        val tag = when (style) {
                            MapLayerStyle.NORMAL -> "directions_layer_normal"
                            MapLayerStyle.SATELLITE -> "directions_layer_satellite"
                            MapLayerStyle.TRAFFIC -> "directions_layer_traffic"
                        }
                        val icon = when (style) {
                            MapLayerStyle.NORMAL -> Icons.Rounded.Directions
                            MapLayerStyle.SATELLITE -> Icons.Rounded.Layers
                            MapLayerStyle.TRAFFIC -> Icons.Rounded.Traffic
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectLayer(style) },
                            label = { Text(style.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tag)
                        )
                    }
                }

                SmallFloatingActionButton(
                    onClick = onRecenterGps,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("directions_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.directions_recenter_cd)
                    )
                }
            }

            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (launchFailed) {
                        InlineErrorRetryBanner(
                            title = stringResource(R.string.directions_launch_failed_title),
                            message = stringResource(R.string.directions_launch_failed_body),
                            retryLabel = stringResource(R.string.retry_action),
                            onRetry = onOpenExternalNavigation,
                            secondaryLabel = stringResource(R.string.directions_copy_link_cta),
                            onSecondaryAction = onCopyMapLink,
                            testTag = "directions_launch_error_banner"
                        )
                    } else if (inlineErrorMessage != null) {
                        InlineErrorRetryBanner(
                            title = stringResource(R.string.directions_route_retry_title),
                            message = inlineErrorMessage,
                            retryLabel = stringResource(R.string.directions_retry_route_cta),
                            onRetry = onRetryRoute,
                            testTag = "directions_inline_error_banner"
                        )
                    }

                    if (successBannerMessage != null) {
                        InlineSuccessActionBanner(
                            message = successBannerMessage,
                            actionLabel = if (!openChatConversationId.isNullOrBlank()) {
                                stringResource(R.string.directions_open_chat_cta)
                            } else null,
                            onAction = if (!openChatConversationId.isNullOrBlank()) {
                                { onOpenChat(openChatConversationId) }
                            } else null,
                            testTag = "directions_success_banner"
                        )
                    }

                    MeetupSpotSearchBar(
                        searchQuery = searchQuery,
                        isSearching = isSearchingPlaces,
                        searchStatusMessage = searchStatusMessage,
                        onQueryChange = onSearchQueryChange,
                        onSearch = onSearchPlaces,
                        onOpenCustomSpotDialog = onOpenCustomSpotDialog
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (isLoadingRoute && routeResult == null) {
                                Text(
                                    text = "Calculating route…",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("directions_route_summary")
                                )
                            } else if (routeResult != null) {
                                Text(
                                    text = MeetupNavigationEngine.formatEtaSummary(routeResult),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("directions_route_summary")
                                )
                                Text(
                                    text = routeResult.sourceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (routeResult.isLiveGoogleRoute) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (routeResult != null && !routeResult.isLiveGoogleRoute && isMapsKeyConfigured) {
                                TextButton(
                                    onClick = onRetryRoute,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("directions_retry_route_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.retry_action))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = mapLayer.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("directions_active_layer_badge")
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.directions_safe_zones_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(zones, key = { it.id }) { zone ->
                            val isSelected = zone.id == selectedZone.id
                            SafeExchangeZoneCard(
                                zone = zone,
                                isSelected = isSelected,
                                onClick = { onSelectZone(zone) }
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.directions_safe_zones_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSharePin,
                            enabled = canSharePin && !isSharingPin,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("directions_share_pin_button")
                        ) {
                            if (isSharingPin) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ShareLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.directions_share_pin_cta),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onOpenExternalNavigation,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("directions_start_navigation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.directions_start_turn_by_turn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeExchangeZoneCard(
    zone: SafeExchangeZone,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val badgeText = when {
        zone.isLivePlace -> stringResource(R.string.directions_live_place_badge)
        zone.isCustomManualSpot -> stringResource(R.string.directions_custom_spot_badge)
        else -> zone.type.label
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .width(220.dp)
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .testTag("directions_zone_${zone.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = zoneIcon(zone.type),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = zone.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (zone.address.isNotBlank()) zone.address else badgeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveGoogleDirectionsMap(
    originLat: Double,
    originLng: Double,
    originLabel: String,
    zones: List<SafeExchangeZone>,
    selectedZone: SafeExchangeZone,
    mapLayer: MapLayerStyle,
    routeResult: MeetupRouteResult?,
    hasCoarseLocation: Boolean,
    onSelectZone: (SafeExchangeZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val originLatLng = remember(originLat, originLng) { LatLng(originLat, originLng) }
    val destLatLng = remember(selectedZone.latitude, selectedZone.longitude) {
        LatLng(selectedZone.latitude, selectedZone.longitude)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(destLatLng, 11.5f)
    }

    LaunchedEffect(routeResult, originLatLng, destLatLng) {
        runCatching {
            val builder = LatLngBounds.Builder()
            builder.include(originLatLng)
            builder.include(destLatLng)
            routeResult?.encodedPolylinePoints?.forEach { pt ->
                builder.include(LatLng(pt.latitude, pt.longitude))
            }
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngBounds(builder.build(), 120)
            )
        }
    }

    val polylineColor = if (mapLayer == MapLayerStyle.TRAFFIC) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val mapType = when (mapLayer) {
        MapLayerStyle.SATELLITE -> MapType.SATELLITE
        MapLayerStyle.NORMAL, MapLayerStyle.TRAFFIC -> MapType.NORMAL
    }

    GoogleMap(
        modifier = modifier.testTag("directions_google_map"),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            mapType = mapType,
            isTrafficEnabled = mapLayer == MapLayerStyle.TRAFFIC,
            isMyLocationEnabled = hasCoarseLocation
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    ) {
        val polylinePoints = routeResult?.encodedPolylinePoints
            ?.map { LatLng(it.latitude, it.longitude) }
            .orEmpty()
        if (polylinePoints.size >= 2) {
            Polyline(
                points = polylinePoints,
                color = polylineColor,
                width = 11f
            )
        }

        val originState = rememberUpdatedMarkerState(position = originLatLng)
        MarkerComposable(
            keys = arrayOf<Any>(originLabel, originLat, originLng),
            state = originState
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier.size(20.dp)
            ) {}
        }

        zones.forEach { zone ->
            val isSelected = zone.id == selectedZone.id
            val markerState = rememberUpdatedMarkerState(
                position = LatLng(zone.latitude, zone.longitude)
            )
            MarkerComposable(
                keys = arrayOf<Any>(zone.id, isSelected),
                state = markerState,
                onClick = {
                    onSelectZone(zone)
                    true
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    shadowElevation = if (isSelected) 6.dp else 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = zoneIcon(zone.type),
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = zone.type.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionsRouteRadarPreview(
    originLat: Double,
    originLng: Double,
    originLabel: String,
    zones: List<SafeExchangeZone>,
    selectedZone: SafeExchangeZone,
    mapLayer: MapLayerStyle,
    routeResult: MeetupRouteResult?,
    onSelectZone: (SafeExchangeZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (mapLayer) {
        MapLayerStyle.NORMAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        MapLayerStyle.SATELLITE -> MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.14f)
        MapLayerStyle.TRAFFIC -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val routeColor = if (mapLayer == MapLayerStyle.TRAFFIC) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val originColor = MaterialTheme.colorScheme.secondary

    BoxWithConstraints(
        modifier = modifier
            .background(bgColor)
            .testTag("directions_radar_preview")
    ) {
        val allLats = remember(originLat, zones) { listOf(originLat) + zones.map { it.latitude } }
        val allLngs = remember(originLng, zones) { listOf(originLng) + zones.map { it.longitude } }
        val minLat = allLats.minOrNull() ?: originLat
        val maxLat = allLats.maxOrNull() ?: originLat
        val minLng = allLngs.minOrNull() ?: originLng
        val maxLng = allLngs.maxOrNull() ?: originLng
        val latSpan = (maxLat - minLat).coerceAtLeast(0.025)
        val lngSpan = (maxLng - minLng).coerceAtLeast(0.025) *
            cos(Math.toRadians((minLat + maxLat) / 2.0)).coerceAtLeast(0.35)

        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val padX = widthPx * 0.16f
        val padY = heightPx * 0.24f
        val usableW = (widthPx - padX * 2f).coerceAtLeast(1f)
        val usableH = (heightPx - padY * 2f).coerceAtLeast(1f)

        fun toOffset(lat: Double, lng: Double): Offset {
            val nx = (((lng - minLng) * cos(Math.toRadians((minLat + maxLat) / 2.0)).coerceAtLeast(0.35)) / lngSpan)
                .toFloat()
                .coerceIn(0f, 1f)
            val ny = (1.0 - (lat - minLat) / latSpan).toFloat().coerceIn(0f, 1f)
            return Offset(padX + nx * usableW, padY + ny * usableH)
        }

        val originPt = toOffset(originLat, originLng)
        val routePoints = routeResult?.encodedPolylinePoints.orEmpty()
        val isLive = routeResult?.isLiveGoogleRoute == true

        Canvas(modifier = Modifier.fillMaxSize()) {
            val steps = 5
            for (i in 1 until steps) {
                val x = size.width * (i.toFloat() / steps)
                val y = size.height * (i.toFloat() / steps)
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
            }

            if (routePoints.size >= 2) {
                val path = Path().apply {
                    val first = toOffset(routePoints.first().latitude, routePoints.first().longitude)
                    moveTo(first.x, first.y)
                    routePoints.drop(1).forEach { pt ->
                        val next = toOffset(pt.latitude, pt.longitude)
                        lineTo(next.x, next.y)
                    }
                }
                drawPath(
                    path = path,
                    color = routeColor,
                    style = Stroke(
                        width = 8f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (isLive) null else PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )
            } else {
                val destPt = toOffset(selectedZone.latitude, selectedZone.longitude)
                drawLine(
                    color = routeColor,
                    start = originPt,
                    end = destPt,
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            }

            drawCircle(
                color = originColor.copy(alpha = 0.24f),
                radius = 24f,
                center = originPt
            )
            drawCircle(
                color = originColor,
                radius = 10f,
                center = originPt
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (originPt.x.roundToInt() - 46).coerceIn(8, (widthPx - 140).roundToInt().coerceAtLeast(8)),
                        y = (originPt.y.roundToInt() + 18).coerceIn(8, (heightPx - 60).roundToInt().coerceAtLeast(8))
                    )
                }
        ) {
            Text(
                text = originLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        zones.forEach { zone ->
            val pt = toOffset(zone.latitude, zone.longitude)
            val isSelected = zone.id == selectedZone.id
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                ),
                shadowElevation = if (isSelected) 6.dp else 2.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (pt.x.roundToInt() - 56).coerceIn(8, (widthPx - 160).roundToInt().coerceAtLeast(8)),
                            y = (pt.y.roundToInt() - 22).coerceIn(58, (heightPx - 76).roundToInt().coerceAtLeast(58))
                        )
                    }
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectZone(zone) }
                    .testTag("directions_preview_pin_${zone.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = zoneIcon(zone.type),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = zone.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

private fun zoneIcon(type: SafeExchangeZoneType): ImageVector = when (type) {
    SafeExchangeZoneType.VEHICLE_AREA -> Icons.Rounded.DirectionsCar
    SafeExchangeZoneType.POLICE_SAFE_ZONE -> Icons.Rounded.LocalPolice
    SafeExchangeZoneType.BANK_BRANCH -> Icons.Rounded.AccountBalance
    SafeExchangeZoneType.DMV_OFFICE -> Icons.Rounded.Gavel
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun launchGoogleMapsNavigation(
    context: Context,
    destLat: Double,
    destLng: Double
): Boolean {
    val navUri = Uri.parse(MeetupNavigationEngine.buildGoogleMapsNavigationUriString(destLat, destLng))
    val gmapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    val openedApp = runCatching {
        context.startActivity(gmapsIntent)
        true
    }.getOrDefault(false)
    if (openedApp) return true

    val webUri = Uri.parse(MeetupNavigationEngine.buildGoogleMapsWebDirectionsUrl(destLat, destLng))
    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
    return runCatching {
        context.startActivity(webIntent)
        true
    }.getOrDefault(false)
}
