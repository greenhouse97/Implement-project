package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.FavoritePriceStatus
import com.example.data.model.UiState
import com.example.location.GeoUtils
import com.example.ui.components.CarPhoto
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.InlineErrorRetryBanner
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.components.SavedSearchAlertDialog
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SavedScreen(
    viewModel: MainViewModel,
    onOpenListing: (String) -> Unit,
    onApplySearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val hasMoreFavorites by viewModel.hasMoreFavorites.collectAsStateWithLifecycle()
    val isLoadingMoreFavorites by viewModel.isLoadingMoreFavorites.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val hasMoreHistory by viewModel.hasMoreHistory.collectAsStateWithLifecycle()
    val isLoadingMoreHistory by viewModel.isLoadingMoreHistory.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val savedSearchesState by viewModel.savedSearchesState.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val exploreFilter by viewModel.exploreFilter.collectAsStateWithLifecycle()
    val favoritePriceStatuses by viewModel.favoritePriceStatuses.collectAsStateWithLifecycle()

    val listingPhotoLookup = remember(activeListingsState) {
        (activeListingsState as? UiState.Success)?.data.orEmpty()
            .associate { it.id to it.photoBase64 }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateAlertDialog by remember { mutableStateOf(false) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    val tabs = listOf("Saved Cars", "History", "Alerts")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrandLogoBadge(
                    size = 34.dp,
                    cornerRadius = 9.dp,
                    testTag = "saved_brand_logo"
                )
                Text(
                    text = "Saved Cars & Activity",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("saved_tab_$title")
                    ) {
                        Text(title)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    when (val state = favoritesState) {
                        is UiState.Loading -> LoadingBox()
                        is UiState.Error -> InlineErrorRetryBanner(
                            title = "Could not load favorites",
                            message = state.message,
                            onRetry = { viewModel.retryFavorites() },
                            testTag = "saved_favorites_error_banner"
                        )
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.FavoriteBorder,
                                    title = "No saved cars yet",
                                    subtitle = "Tap the heart icon on any car listing in Explore to bookmark it here."
                                )
                            } else {
                                val priceDropCount = remember(state.data, favoritePriceStatuses) {
                                    state.data.count { favoritePriceStatuses[it.listingId]?.hasPriceDrop == true }
                                }
                                if (priceDropCount > 0) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("saved_price_drops_summary_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.saved_price_drops_banner_title, priceDropCount),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                                Text(
                                                    text = stringResource(R.string.saved_price_drops_banner_subtitle),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.data, key = { it.listingId }) { fav ->
                                        val dist = GeoUtils.distanceMiles(
                                            locationFilter.latitude,
                                            locationFilter.longitude,
                                            fav.latitude,
                                            fav.longitude
                                        )
                                        val priceStatus = favoritePriceStatuses[fav.listingId]
                                        SavedCarRowCard(
                                            listingId = fav.listingId,
                                            title = fav.title,
                                            price = priceStatus?.livePriceUsd ?: fav.price,
                                            subtitle = "${Formatters.mileage(fav.mileage)} · ${fav.city} (${Formatters.distance(dist)})",
                                            imageKey = fav.imageKey,
                                            photoBase64 = fav.photoBase64 ?: listingPhotoLookup[fav.listingId],
                                            priceStatus = priceStatus,
                                            onClick = { onOpenListing(fav.listingId) },
                                            trailingAction = {
                                                IconButton(
                                                    onClick = { viewModel.removeFavorite(fav.listingId) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Favorite,
                                                        contentDescription = "Remove favorite",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        )
                                    }
                                    if (hasMoreFavorites) {
                                        item(key = "load_more_favorites") {
                                            LoadMoreActionButton(
                                                label = stringResource(R.string.load_more_favorites),
                                                isLoading = isLoadingMoreFavorites,
                                                onClick = { viewModel.loadMoreFavorites() },
                                                testTag = "load_more_favorites_button"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    when (val state = historyState) {
                        is UiState.Loading -> LoadingBox()
                        is UiState.Error -> InlineErrorRetryBanner(
                            title = "Could not load browsing history",
                            message = state.message,
                            onRetry = { viewModel.retryHistory() },
                            testTag = "saved_history_error_banner"
                        )
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.History,
                                    title = "No browsing history yet",
                                    subtitle = "Cars you inspect in Explore will automatically appear here for quick reference."
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${state.data.size} recently viewed",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    TextButton(
                                        onClick = { viewModel.clearHistory() },
                                        modifier = Modifier.testTag("clear_history_button")
                                    ) {
                                        Text("Clear History")
                                    }
                                }
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.data, key = { it.listingId }) { entry ->
                                        SavedCarRowCard(
                                            listingId = entry.listingId,
                                            title = entry.title,
                                            price = entry.price,
                                            subtitle = "Viewed ${Formatters.relativeTime(entry.viewedAt)} · ${entry.city}",
                                            imageKey = entry.imageKey,
                                            photoBase64 = entry.photoBase64 ?: listingPhotoLookup[entry.listingId],
                                            onClick = { onOpenListing(entry.listingId) }
                                        )
                                    }
                                    if (hasMoreHistory) {
                                        item(key = "load_more_history") {
                                            LoadMoreActionButton(
                                                label = stringResource(R.string.load_more_history),
                                                isLoading = isLoadingMoreHistory,
                                                onClick = { viewModel.loadMoreHistory() },
                                                testTag = "load_more_history_button"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Enable system notifications",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Allow notifications for matching car alerts and seller messages.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    },
                                    modifier = Modifier.testTag("enable_notifications_button")
                                ) {
                                    Text("Allow")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saved Searches",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FilledTonalButton(
                            onClick = { showCreateAlertDialog = true },
                            modifier = Modifier.testTag("create_saved_search_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Alert")
                        }
                    }

                    when (val state = savedSearchesState) {
                        is UiState.Loading -> LoadingBox()
                        is UiState.Error -> InlineErrorRetryBanner(
                            title = "Could not load saved searches",
                            message = state.message,
                            onRetry = { viewModel.retrySavedSearches() },
                            testTag = "saved_searches_error_banner"
                        )
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.NotificationsActive,
                                    title = "No saved search alerts",
                                    subtitle = "Tap \"New Alert\" above or \"Save Alert\" in Explore to get notified when matching cars are listed nearby."
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.data, key = { it.id }) { search ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.NotificationsActive,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = search.label,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Switch(
                                                        checked = search.alertsEnabled,
                                                        onCheckedChange = { enabled ->
                                                            viewModel.toggleSavedSearchAlert(search.id, enabled)
                                                        }
                                                    )
                                                }
                                                Text(
                                                    text = buildString {
                                                        val locName = search.locationLabel?.takeIf { it.isNotBlank() } ?: "Saved Area"
                                                        append("$locName (${search.radiusMiles} mi)")
                                                        val makeModel = listOfNotNull(
                                                            search.make?.takeIf { it.isNotBlank() },
                                                            search.model?.takeIf { it.isNotBlank() }
                                                        ).joinToString(" ")
                                                        if (makeModel.isNotBlank()) append(" · $makeModel")
                                                        else if (search.keyword.isNotBlank()) append(" · \"${search.keyword}\"")
                                                        if (search.bodyType != "All") append(" · ${search.bodyType}")
                                                        val minP = search.minPrice ?: 0L
                                                        if (minP > 0L) append(" · ${Formatters.price(minP)}–${Formatters.price(search.maxPrice)}")
                                                        else append(" · Max ${Formatters.price(search.maxPrice)}")
                                                        search.maxMileage?.takeIf { it < 200000L }?.let {
                                                            append(" · ≤ ${it / 1000}k mi")
                                                        }
                                                        search.transmission?.takeIf { it != "All" }?.let { append(" · $it") }
                                                        search.drivetrain?.takeIf { it != "All" }?.let { append(" · $it") }
                                                        search.minMpg?.takeIf { it > 0L }?.let { append(" · ${it}+ MPG") }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            viewModel.applySavedSearch(search)
                                                            onApplySearch()
                                                        }
                                                    ) {
                                                        Text("Apply Filters")
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    IconButton(
                                                        onClick = { viewModel.deleteSavedSearch(search.id) }
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete saved search"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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
}

@Composable
fun SavedCarRowCard(
    listingId: String = "",
    title: String,
    price: Long,
    subtitle: String,
    imageKey: String,
    photoBase64: String?,
    onClick: () -> Unit,
    priceStatus: FavoritePriceStatus? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarPhoto(
                imageKey = imageKey,
                photoBase64 = photoBase64,
                contentDescription = title,
                modifier = Modifier
                    .size(width = 96.dp, height = 74.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = Formatters.price(price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (priceStatus?.hasPriceDrop == true) {
                        Text(
                            text = "Was ${Formatters.price(priceStatus.baselinePriceUsd)}",
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (priceStatus?.hasPriceDrop == true || priceStatus?.isSold == true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (priceStatus.hasPriceDrop) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = MaterialTheme.shapes.extraSmall,
                                modifier = Modifier.testTag("saved_price_drop_badge_$listingId")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.saved_price_drop_badge,
                                            Formatters.price(priceStatus.dropUsd)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                        if (priceStatus.isSold) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.extraSmall,
                                modifier = Modifier.testTag("saved_sold_badge_$listingId")
                            ) {
                                Text(
                                    text = stringResource(R.string.saved_sold_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingAction != null) {
                trailingAction()
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}
