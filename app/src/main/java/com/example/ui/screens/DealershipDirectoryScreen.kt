package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DealershipWithStats
import com.example.data.model.PlacesDealerSpot
import com.example.data.model.SellerRatingSummary
import com.example.data.model.UiState
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.InlineErrorRetryBanner
import com.example.ui.components.SellerRatingPill
import com.example.ui.components.SellerVerifiedBadge
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PlacesDealerSearchUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DealershipDirectoryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenStorefront: (String) -> Unit,
    onManageMyDealership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val filteredDealershipsState by viewModel.filteredDealerships.collectAsStateWithLifecycle()
    val directoryQuery by viewModel.dealerDirectoryQuery.collectAsStateWithLifecycle()
    val verifiedOnly by viewModel.dealerVerifiedOnly.collectAsStateWithLifecycle()
    val warrantyOnly by viewModel.dealerWarrantyOnly.collectAsStateWithLifecycle()
    val placesDealersState by viewModel.placesDealersState.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dealerships_directory_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dealer_directory_back_button")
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
                .padding(innerPadding),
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.dealerships_directory_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = directoryQuery,
                            onValueChange = { viewModel.updateDealerDirectoryQuery(it) },
                            placeholder = { Text(stringResource(R.string.dealerships_search_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (directoryQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.updateDealerDirectoryQuery("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    viewModel.searchNearbyGoogleDealerships()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dealer_directory_search_input")
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = verifiedOnly,
                                onClick = { viewModel.toggleDealerVerifiedFilter() },
                                label = { Text(stringResource(R.string.dealerships_filter_verified)) },
                                modifier = Modifier.testTag("dealer_filter_verified_chip")
                            )
                            FilterChip(
                                selected = warrantyOnly,
                                onClick = { viewModel.toggleDealerWarrantyFilter() },
                                label = { Text(stringResource(R.string.dealerships_filter_warranty)) },
                                modifier = Modifier.testTag("dealer_filter_warranty_chip")
                            )
                        }
                    }
                }

                // My Storefront quick action banner
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = myDealership?.name?.ifBlank { null }
                                        ?: "Are you a local dealership?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (myDealership?.active == true) {
                                        "Your storefront is live (${myDealership?.warrantySummary})"
                                    } else {
                                        "Create a verified dealer storefront with warranty badges and inventory."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onManageMyDealership,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dealer_directory_manage_cta")
                            ) {
                                Text(
                                    if (myDealership != null) {
                                        stringResource(R.string.dealer_setup_edit_cta)
                                    } else {
                                        stringResource(R.string.dealer_setup_start_cta)
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.dealerships_registered_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (val state = filteredDealershipsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            InlineErrorRetryBanner(
                                title = "Could not load dealerships",
                                message = state.message,
                                onRetry = { viewModel.retryDealerships() },
                                testTag = "dealer_directory_error_banner"
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Storefront,
                                    title = stringResource(R.string.dealerships_empty_registered),
                                    subtitle = "Try clearing filters or search nearby Google Places dealerships below.",
                                    action = {
                                        if (myDealership == null) {
                                            Button(onClick = onManageMyDealership) {
                                                Text(stringResource(R.string.dealer_setup_start_cta))
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("dealer_directory_empty_card")
                                )
                            }
                        } else {
                            items(state.data, key = { it.profile.effectiveDealerId() }) { entry ->
                                RegisteredDealershipCard(
                                    entry = entry,
                                    onClick = { onOpenStorefront(entry.profile.effectiveDealerId()) }
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.dealerships_places_section),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Near ${locationFilter.cityLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.searchNearbyGoogleDealerships()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dealer_places_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.dealerships_places_search_cta))
                        }
                    }
                }

                when (val placesUi = placesDealersState) {
                    is PlacesDealerSearchUiState.Idle -> {
                        item {
                            Text(
                                text = "Tap \"Search Nearby Dealers\" to query live Google Places dealerships in ${locationFilter.cityLabel}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is PlacesDealerSearchUiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    is PlacesDealerSearchUiState.KeyNotConfigured -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dealer_places_key_missing_banner")
                            ) {
                                Text(
                                    text = placesUi.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    is PlacesDealerSearchUiState.Error -> {
                        item {
                            InlineErrorRetryBanner(
                                title = "Google Places dealership lookup",
                                message = placesUi.message,
                                onRetry = { viewModel.searchNearbyGoogleDealerships() },
                                testTag = "dealer_places_error_banner"
                            )
                        }
                    }
                    is PlacesDealerSearchUiState.Success -> {
                        if (placesUi.spots.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.dealerships_empty_places),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(placesUi.spots, key = { it.placeId }) { spot ->
                                PlacesDealerSpotCard(
                                    spot = spot,
                                    onDirections = {
                                        val uri = Uri.parse(
                                            "geo:${spot.latitude},${spot.longitude}?q=${Uri.encode("${spot.name}, ${spot.address}")}"
                                        )
                                        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                                        runCatching { context.startActivity(mapIntent) }
                                            .onFailure {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.dealership_no_maps_toast),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisteredDealershipCard(
    entry: DealershipWithStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dealer = entry.profile
    val dealerId = dealer.effectiveDealerId()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dealer_card_$dealerId")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dealer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(dealer.formattedFullAddress().ifBlank { dealer.city })
                            append(" · ")
                            append(Formatters.distance(entry.distanceMiles))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (entry.averageRating != null && entry.reviewCount > 0) {
                    SellerRatingPill(
                        summary = SellerRatingSummary(
                            averageRating = entry.averageRating,
                            reviewCount = entry.reviewCount
                        )
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dealer.verifiedDealer) {
                    SellerVerifiedBadge(compact = true)
                }
                if (dealer.hasWarrantyCoverage()) {
                    DealerWarrantyBadge(
                        warrantyText = dealer.warrantySummary,
                        testTag = "dealer_warranty_badge_$dealerId"
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.dealership_inventory_count, entry.activeInventoryCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dealer.hoursLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dealer_visit_button_$dealerId")
                ) {
                    Text(stringResource(R.string.dealership_visit_storefront))
                }
            }
        }
    }
}

@Composable
private fun PlacesDealerSpotCard(
    spot: PlacesDealerSpot,
    onDirections: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("places_dealer_card_${spot.placeId}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = spot.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${spot.address} · ${Formatters.distance(spot.distanceMiles)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onDirections,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("places_dealer_directions_${spot.placeId}")
            ) {
                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.dealership_directions_cta))
            }
        }
    }
}
