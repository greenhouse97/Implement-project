package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BulkInventoryEngine
import com.example.data.model.BulkPriceAdjustmentMode
import com.example.data.model.CarListing
import com.example.data.model.DealershipProfile
import com.example.data.model.TestDriveAppointment
import com.example.data.model.UiState
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.EditActiveListingDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.ImageCompressUtils
import com.example.ui.components.TestDriveAppointmentBannerCard
import com.example.ui.components.TestDriveScheduleSheet
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DealerPortalScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onCreateSingleListing: () -> Unit,
    onConfigureDealership: () -> Unit,
    onOpenDirections: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val bulkBusy by viewModel.bulkActionBusy.collectAsStateWithLifecycle()
    val testDrives by viewModel.testDriveAppointments.collectAsStateWithLifecycle()
    val testDriveBusy by viewModel.testDriveActionBusy.collectAsStateWithLifecycle()

    val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val allActiveMarketplace = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val activeDealerListings = remember(myListings) { myListings.filter { it.status == "active" } }
    val soldDealerListings = remember(myListings) { myListings.filter { it.status == "sold" } }
    val dealerIncomingDrives = remember(testDrives, viewModel.currentUserId) {
        testDrives.filter { it.sellerId == viewModel.currentUserId }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showBatchEditDialog by remember { mutableStateOf(false) }
    var listingToEdit by remember { mutableStateOf<CarListing?>(null) }
    var appointmentToReschedule by remember { mutableStateOf<TestDriveAppointment?>(null) }

    val selectedListings = remember(activeDealerListings, selectedIds) {
        activeDealerListings.filter { it.id in selectedIds }
    }
    val totalLotValue = remember(activeDealerListings) {
        activeDealerListings.sumOf { it.price }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dealer_portal_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dealer_portal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCreateSingleListing,
                        modifier = Modifier.testTag("dealer_portal_add_single_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.sell_car)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dealer_portal_kpi_card")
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = myDealership?.name?.ifBlank { null } ?: "Your Dealership Lot",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (myDealership?.active == true) {
                                            "Active storefront · ${myDealership?.city}"
                                        } else {
                                            "Set up your dealership profile to tag lot cars"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(
                                onClick = onConfigureDealership,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dealer_portal_setup_button")
                            ) {
                                Text(if (myDealership != null) "Storefront" else "Configure")
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PortalKpiPill("Active", "${activeDealerListings.size}")
                            PortalKpiPill("Sold", "${soldDealerListings.size}")
                            PortalKpiPill("Lot Value", Formatters.price(totalLotValue))
                            PortalKpiPill("Test Drives", "${dealerIncomingDrives.size}")
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dealer_portal_tabs")
                ) {
                    val tabs = listOf(
                        stringResource(R.string.dealer_portal_tab_lot),
                        stringResource(R.string.dealer_portal_tab_import),
                        stringResource(R.string.dealer_portal_tab_drives)
                    )
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dealer_portal_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeDealerListings.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FlowRow(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                selectedIds = if (selectedIds.size == activeDealerListings.size) {
                                                    emptySet()
                                                } else {
                                                    activeDealerListings.map { it.id }.toSet()
                                                }
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("dealer_portal_select_all_button")
                                        ) {
                                            Text(
                                                if (selectedIds.size == activeDealerListings.size) {
                                                    stringResource(R.string.dealer_portal_clear_selection)
                                                } else {
                                                    stringResource(R.string.dealer_portal_select_all)
                                                }
                                            )
                                        }

                                        Button(
                                            onClick = { showBatchEditDialog = true },
                                            enabled = selectedListings.isNotEmpty() && !bulkBusy,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("dealer_open_batch_dialog_button")
                                        ) {
                                            Icon(Icons.Rounded.PriceChange, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Batch Edit (${selectedListings.size})")
                                        }
                                    }
                                }
                            }
                        }

                        if (myListings.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.DirectionsCar,
                                    title = "No dealership inventory yet",
                                    subtitle = "Add individual vehicles or switch to Bulk Import to upload up to 25 cars at once.",
                                    action = {
                                        Button(onClick = { selectedTab = 1 }) {
                                            Text("Go to Bulk Import")
                                        }
                                    }
                                )
                            }
                        } else {
                            items(myListings, key = { "portal_car_${it.id}" }) { car ->
                                val isActive = car.status == "active"
                                val checked = car.id in selectedIds
                                val thumb = remember(car.photoBase64) {
                                    car.photoBase64?.let { ImageCompressUtils.decodeBase64Bitmap(it) }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (checked) 1.5.dp else 1.dp,
                                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenListing(car.id) }
                                        .testTag("dealer_lot_row_${car.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isActive) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = { next ->
                                                        selectedIds = if (next) selectedIds + car.id else selectedIds - car.id
                                                    },
                                                    modifier = Modifier.testTag("dealer_lot_select_${car.id}")
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 76.dp, height = 56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb.asImageBitmap(),
                                                        contentDescription = car.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DirectionsCar,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = car.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${Formatters.price(car.price)} · ${Formatters.mileage(car.mileage)} · ${car.effectivePhotoCount()} photo(s)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isActive) "Active" else "Sold",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                                    )
                                                    if (!car.dealerWarrantyLabel.isNullOrBlank()) {
                                                        DealerWarrantyBadge(warrantyText = car.dealerWarrantyLabel)
                                                    }
                                                }
                                            }
                                        }

                                        if (isActive) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = { listingToEdit = car },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("dealer_lot_edit_${car.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Edit & Photos")
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.markListingSold(car.id) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("dealer_lot_sold_${car.id}")
                                                ) {
                                                    Text("Mark Sold")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    DealerPortalBulkImportTab(
                        dealerProfile = myDealership,
                        defaultCity = locationFilter.cityLabel,
                        isBusy = bulkBusy,
                        onBulkPublish = { rows, onDone ->
                            viewModel.bulkCreateDealerListings(rows) { result ->
                                if (result.isSuccess) {
                                    onDone()
                                    selectedTab = 0
                                }
                            }
                        }
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (dealerIncomingDrives.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.EventAvailable,
                                    title = "No incoming test-drive bookings",
                                    subtitle = stringResource(R.string.test_drive_empty_queue)
                                )
                            }
                        } else {
                            items(dealerIncomingDrives, key = { it.effectiveId() }) { appt ->
                                TestDriveAppointmentBannerCard(
                                    appointment = appt,
                                    currentUserId = viewModel.currentUserId,
                                    isBusy = testDriveBusy,
                                    onConfirm = { viewModel.confirmTestDrive(appt) },
                                    onOpenReschedule = { appointmentToReschedule = appt },
                                    onDecline = { viewModel.declineTestDrive(appt) },
                                    onCancel = { viewModel.cancelTestDrive(appt) },
                                    onComplete = { viewModel.completeTestDrive(appt) },
                                    onOpenDirectionsFallback = { onOpenDirections(appt.listingId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchEditDialog && selectedListings.isNotEmpty()) {
        BatchInventoryEditDialog(
            selectedListings = selectedListings,
            dealerProfile = myDealership,
            isBusy = bulkBusy,
            onApply = { mode, value, linkDealer, warrantyText, clearWarranty, markSold ->
                viewModel.batchUpdateDealerListings(
                    listings = selectedListings,
                    priceMode = mode,
                    priceValue = value,
                    linkToDealership = linkDealer,
                    applyWarrantyLabel = warrantyText,
                    clearWarrantyLabel = clearWarranty,
                    markSold = markSold
                ) { result ->
                    if (result.isSuccess) {
                        selectedIds = emptySet()
                        showBatchEditDialog = false
                    }
                }
            },
            onDismiss = { if (!bulkBusy) showBatchEditDialog = false }
        )
    }

    val editingListing = listingToEdit
    if (editingListing != null) {
        EditActiveListingDialog(
            listing = editingListing,
            allActiveListings = allActiveMarketplace,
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

    val rescheduling = appointmentToReschedule
    if (rescheduling != null) {
        TestDriveScheduleSheet(
            listingTitle = rescheduling.vehicleTitle,
            defaultLocation = rescheduling.meetupLocation,
            isRescheduleMode = true,
            isBusy = testDriveBusy,
            initialDateLabel = rescheduling.scheduledDateLabel,
            initialTimeWindowLabel = rescheduling.timeWindowLabel,
            onSubmit = { dateLabel, timeWindow, location, note, _, _ ->
                viewModel.rescheduleTestDrive(
                    appointment = rescheduling,
                    scheduledDateLabel = dateLabel,
                    timeWindowLabel = timeWindow,
                    meetupLocation = location,
                    responseNote = note.ifBlank { "Dealer proposed a new showroom window." }
                ) { result ->
                    if (result.isSuccess) appointmentToReschedule = null
                }
            },
            onDismiss = { if (!testDriveBusy) appointmentToReschedule = null }
        )
    }
}

@Composable
private fun PortalKpiPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BatchInventoryEditDialog(
    selectedListings: List<CarListing>,
    dealerProfile: DealershipProfile?,
    isBusy: Boolean,
    onApply: (
        priceMode: BulkPriceAdjustmentMode?,
        priceValue: Long?,
        linkDealer: Boolean,
        warrantyLabel: String?,
        clearWarranty: Boolean,
        markSold: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var adjustPrice by remember { mutableStateOf(true) }
    var priceMode by remember { mutableStateOf(BulkPriceAdjustmentMode.PERCENT_DECREASE) }
    var priceValueText by remember { mutableStateOf("5") }
    var linkDealer by remember { mutableStateOf(dealerProfile?.active == true) }
    var warrantyInput by remember { mutableStateOf(dealerProfile?.warrantySummary.orEmpty()) }
    var clearWarranty by remember { mutableStateOf(false) }
    var markAllSold by remember { mutableStateOf(false) }

    val sampleCar = selectedListings.first()
    val parsedValue = priceValueText.toLongOrNull()
    val previewAdjustedPrice = if (adjustPrice && parsedValue != null && parsedValue > 0L) {
        BulkInventoryEngine.computeAdjustedPrice(sampleCar.price, priceMode, parsedValue)
    } else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Batch Edit ${selectedListings.size} Listing(s)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark selected vehicles as Sold", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = markAllSold,
                        onCheckedChange = { markAllSold = it },
                        modifier = Modifier.testTag("batch_mark_sold_switch")
                    )
                }

                if (!markAllSold) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Adjust Asking Prices", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = adjustPrice, onCheckedChange = { adjustPrice = it })
                    }

                    if (adjustPrice) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BulkPriceAdjustmentMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = priceMode == mode,
                                    onClick = { priceMode = mode },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = priceValueText,
                            onValueChange = { priceValueText = it.filter(Char::isDigit).take(6) },
                            label = {
                                Text(
                                    if (priceMode == BulkPriceAdjustmentMode.PERCENT_DECREASE ||
                                        priceMode == BulkPriceAdjustmentMode.PERCENT_INCREASE
                                    ) "Percentage (%)" else "Amount ($)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_price_value_input")
                        )

                        if (previewAdjustedPrice != null) {
                            Text(
                                text = "Preview on ${sampleCar.title}: ${Formatters.price(sampleCar.price)} -> ${Formatters.price(previewAdjustedPrice)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (dealerProfile?.active == true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Link to ${dealerProfile.name}", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = linkDealer, onCheckedChange = { linkDealer = it })
                        }
                    }

                    OutlinedTextField(
                        value = warrantyInput,
                        onValueChange = {
                            warrantyInput = it.take(120)
                            clearWarranty = false
                        },
                        label = { Text("Dealer Warranty Badge Label (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onApply(
                                if (!markAllSold && adjustPrice) priceMode else null,
                                if (!markAllSold && adjustPrice) parsedValue else null,
                                !markAllSold && linkDealer,
                                if (!markAllSold && warrantyInput.isNotBlank()) warrantyInput.trim() else null,
                                clearWarranty,
                                markAllSold
                            )
                        },
                        enabled = !isBusy && (markAllSold || !adjustPrice || (parsedValue != null && parsedValue > 0L) || linkDealer || warrantyInput.isNotBlank()),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dealer_apply_batch_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.dealer_portal_batch_apply_cta))
                        }
                    }
                }
            }
        }
    }
}
