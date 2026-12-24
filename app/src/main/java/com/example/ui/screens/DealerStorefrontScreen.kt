package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.DealershipDirectoryEngine
import com.example.data.model.DealershipProfile
import com.example.data.model.UiState
import com.example.location.GeoUtils
import com.example.ui.components.CarListingCard
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.SellerRatingPill
import com.example.ui.components.SellerVerifiedBadge
import com.example.ui.components.TestDriveScheduleSheet
import com.example.ui.components.TradeInEstimatorSheet
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DealerStorefrontScreen(
    dealerId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onMessageSeller: (String, String) -> Unit,
    onEditMyDealership: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDealerPortal: () -> Unit = {}
) {
    val context = LocalContext.current
    val dealershipsState by viewModel.dealershipsState.collectAsStateWithLifecycle()
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sellerRatingsMap by viewModel.sellerRatingsMap.collectAsStateWithLifecycle()
    val verifiedSellerIds by viewModel.verifiedSellerIds.collectAsStateWithLifecycle()

    val allActiveListings = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val directoryList = (dealershipsState as? UiState.Success)?.data.orEmpty()

    val matchedDealer: DealershipProfile? = remember(directoryList, myDealership, dealerId, allActiveListings) {
        directoryList.firstOrNull { it.effectiveDealerId() == dealerId }
            ?: myDealership?.takeIf { it.effectiveDealerId() == dealerId }
            ?: allActiveListings.firstOrNull { it.effectiveDealerId() == dealerId || it.sellerId == dealerId }
                ?.let { sampleCar ->
                    DealershipProfile(
                        id = dealerId,
                        dealerId = dealerId,
                        ownerUid = sampleCar.sellerId,
                        name = sampleCar.effectiveDealerName(),
                        city = sampleCar.city,
                        latitude = sampleCar.latitude,
                        longitude = sampleCar.longitude,
                        warrantySummary = sampleCar.dealerWarrantyLabel.orEmpty(),
                        verifiedDealer = sampleCar.sellerVerified || verifiedSellerIds.contains(sampleCar.sellerId),
                        active = true
                    )
                }
    }

    val dealerInventory = remember(allActiveListings, dealerId) {
        DealershipDirectoryEngine.inventoryForDealership(dealerId, allActiveListings)
    }

    val testDriveBusy by viewModel.testDriveActionBusy.collectAsStateWithLifecycle()

    var tradeInTargetListing by remember { mutableStateOf<CarListing?>(null) }
    var showTradeInSheet by remember { mutableStateOf(false) }
    var testDriveTargetListing by remember { mutableStateOf<CarListing?>(null) }

    val isOwner = matchedDealer?.ownerUid == viewModel.currentUserId || dealerId == viewModel.currentUserId

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(matchedDealer?.name ?: stringResource(R.string.dealership_storefront_title))
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dealer_storefront_back_button")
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
            if (dealershipsState is UiState.Loading && matchedDealer == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (matchedDealer == null) {
                EmptyStateCard(
                    icon = Icons.Rounded.Storefront,
                    title = stringResource(R.string.dealership_storefront_not_found),
                    subtitle = "Browse all verified dealerships or return to Explore.",
                    action = {
                        Button(onClick = onBack) { Text("Back to Directory") }
                    },
                    modifier = Modifier
                        .padding(16.dp)
                        .widthIn(max = 520.dp)
                )
            } else {
                val distMiles = GeoUtils.distanceMiles(
                    locationFilter.latitude,
                    locationFilter.longitude,
                    matchedDealer.latitude,
                    matchedDealer.longitude
                )
                val dealerRating = sellerRatingsMap[matchedDealer.ownerUid]
                val isDealerVerified = matchedDealer.verifiedDealer || verifiedSellerIds.contains(matchedDealer.ownerUid)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Storefront Hero Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dealer_storefront_hero_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = matchedDealer.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${matchedDealer.formattedFullAddress().ifBlank { matchedDealer.city }} · ${Formatters.distance(distMiles)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (dealerRating != null && dealerRating.reviewCount > 0) {
                                        SellerRatingPill(summary = dealerRating)
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isDealerVerified) {
                                        SellerVerifiedBadge()
                                    }
                                    if (matchedDealer.hasWarrantyCoverage()) {
                                        DealerWarrantyBadge(
                                            warrantyText = matchedDealer.warrantySummary,
                                            testTag = "storefront_warranty_badge"
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = matchedDealer.hoursLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (matchedDealer.description.isNotBlank()) {
                                    Text(
                                        text = matchedDealer.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (matchedDealer.specialtyMakes.isNotEmpty()) {
                                    Text(
                                        text = "Specializes in: ${matchedDealer.specialtyMakes.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val query = matchedDealer.formattedFullAddress().ifBlank { matchedDealer.name }
                                            val uri = Uri.parse(
                                                "geo:${matchedDealer.latitude},${matchedDealer.longitude}?q=${Uri.encode("${matchedDealer.name}, $query")}"
                                            )
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                                .onFailure {
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.dealership_no_maps_toast),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("storefront_directions_button")
                                    ) {
                                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.dealership_directions_cta))
                                    }

                                    val phone = matchedDealer.phone
                                    if (!phone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                                runCatching { context.startActivity(dialIntent) }
                                                    .onFailure {
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.dealership_no_dialer_toast),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("storefront_call_button")
                                        ) {
                                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.dealership_call_cta))
                                        }
                                    }

                                    if (isOwner) {
                                        FilledTonalButton(
                                            onClick = onEditMyDealership,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("storefront_manage_button")
                                        ) {
                                            Text(stringResource(R.string.dealer_setup_edit_cta))
                                        }
                                        Button(
                                            onClick = onOpenDealerPortal,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("storefront_open_portal_button")
                                        ) {
                                            Text(stringResource(R.string.dealer_portal_open_cta))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Trade-In Estimator Card (Buyer Tool Option B)
                    if (!isOwner) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("storefront_trade_in_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(R.string.trade_in_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.trade_in_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            tradeInTargetListing = dealerInventory.firstOrNull()
                                            showTradeInSheet = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("storefront_open_trade_in_button")
                                    ) {
                                        Text(stringResource(R.string.trade_in_cta))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dealership_storefront_inventory_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${dealerInventory.size} active",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (dealerInventory.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.DirectionsCar,
                                title = stringResource(R.string.dealership_storefront_inventory_empty),
                                subtitle = "Check back soon or call the dealership directly for upcoming arrivals."
                            )
                        }
                    } else {
                        items(dealerInventory, key = { it.id }) { car ->
                            val carDist = GeoUtils.distanceMiles(
                                locationFilter.latitude,
                                locationFilter.longitude,
                                car.latitude,
                                car.longitude
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CarListingCard(
                                    listing = car,
                                    distanceMiles = carDist,
                                    isFavorite = favoriteIds.contains(car.id),
                                    sellerRating = sellerRatingsMap[car.sellerId],
                                    isSellerVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId),
                                    onClick = { onOpenListing(car.id) },
                                    onToggleFavorite = { viewModel.toggleFavorite(car) }
                                )
                                if (!isOwner) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                tradeInTargetListing = car
                                                showTradeInSheet = true
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("storefront_car_trade_in_${car.id}")
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Trade-In")
                                        }
                                        FilledTonalButton(
                                            onClick = { testDriveTargetListing = car },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("storefront_car_test_drive_${car.id}")
                                        ) {
                                            Text(stringResource(R.string.test_drive_schedule_cta))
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

    if (showTradeInSheet && matchedDealer != null) {
        TradeInEstimatorSheet(
            dealerName = matchedDealer.name,
            targetListing = tradeInTargetListing,
            onSendTradeInMessage = { targetCar, prefillMessage ->
                val messageTarget = targetCar ?: dealerInventory.firstOrNull()
                if (messageTarget != null) {
                    onMessageSeller(messageTarget.id, prefillMessage)
                } else {
                    Toast.makeText(
                        context,
                        "This dealer has no active listing to attach a chat thread yet.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showTradeInSheet = false }
        )
    }

    val tdTarget = testDriveTargetListing
    if (tdTarget != null && matchedDealer != null) {
        TestDriveScheduleSheet(
            listingTitle = tdTarget.title,
            defaultLocation = matchedDealer.formattedFullAddress().ifBlank { tdTarget.city },
            isRescheduleMode = false,
            isBusy = testDriveBusy,
            onSubmit = { dateLabel, timeWindow, location, note, hasTradeIn, tradeInSummary ->
                viewModel.proposeOrReRequestTestDrive(
                    listing = tdTarget,
                    scheduledDateLabel = dateLabel,
                    timeWindowLabel = timeWindow,
                    meetupLocation = location,
                    buyerNote = note,
                    hasTradeIn = hasTradeIn,
                    tradeInSummary = tradeInSummary
                ) { result ->
                    if (result.isSuccess) {
                        testDriveTargetListing = null
                    }
                }
            },
            onDismiss = { if (!testDriveBusy) testDriveTargetListing = null }
        )
    }
}
