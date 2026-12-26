package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.GigWorkEngine
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.ListingShareHelper
import com.example.data.model.MarketplaceConstants
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.SellerRatingSummary
import com.example.data.model.TransitInsurancePass
import com.example.data.model.UiState
import com.example.data.model.VehicleSaleConfirmation
import com.example.data.remote.VehicleHistoryUiState
import com.example.data.repository.TransitInsuranceRepository
import com.example.location.GeoUtils
import com.example.ui.components.BackupProtectionBannerCard
import com.example.ui.components.BackupProtectionConfiguratorSheet
import com.example.ui.components.BackupProtectionPdfDialog
import com.example.ui.components.CarPhoto
import com.example.ui.components.ConfirmVehicleSaleDialog
import com.example.ui.components.DigitalSaleCertificateDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.GigLeaseApplicationScreen
import com.example.ui.components.GigProposalPdfDialog
import com.example.ui.components.GigWorkAgreementSheet
import com.example.ui.components.GigWorkBannerCard
import com.example.data.model.GigLeaseApplication
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.components.LoanLeaseCalculatorCard
import com.example.ui.components.MessagingSaleConfirmationCard
import com.example.ui.components.PrintableTransitPassDialog
import com.example.ui.components.RegistrationPrepBannerCard
import com.example.ui.components.RegistrationPrepModalSheet
import com.example.ui.components.SellerRatingPill
import com.example.ui.components.SellerReviewItemCard
import com.example.ui.components.SellerReviewSummaryCard
import com.example.ui.components.SellerVerifiedBadge
import com.example.ui.components.StarRatingRow
import com.example.ui.components.TransitInsuranceBannerCard
import com.example.ui.components.TransitInsuranceFlowSheet
import com.example.ui.components.VehicleHistoryReportCard
import com.example.ui.components.VehicleHistoryReportDialog
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionStatus
import com.example.data.model.ClosingRoom
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.SellerTitlePrep
import com.example.data.model.TestDriveAppointment
import com.example.data.model.VehicleAuction
import com.example.data.model.DriveSureInspection
import com.example.ui.components.CarDetailFirstTimeTitleCard
import com.example.ui.components.ClosingHandoffBannerCard
import com.example.ui.components.DriveSureInspectionBanner
import com.example.ui.components.DriveSureInspectionSheet
import com.example.ui.components.EditActiveListingDialog
import com.example.ui.components.LiveAuctionArenaDialog
import com.example.ui.components.HostAuctionDialog
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.ExpandedVehicleMapDialog
import com.example.ui.components.ReportListingSheet
import com.example.ui.components.SellerFirstTimeTitleChecklistSheet
import com.example.ui.components.SwipeableListingGallery
import com.example.ui.components.TestDriveAppointmentBannerCard
import com.example.ui.components.TestDriveScheduleSheet
import com.example.ui.components.TitleClosingWizardSheet
import com.example.ui.components.TradeInEstimatorSheet
import com.example.ui.components.VehicleLocationMapCard
import com.example.ui.components.WriteReviewDialog
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CarDetailScreen(
    listingId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onMessageSeller: (String, String) -> Unit,
    onOpenListing: ((String) -> Unit)? = null,
    onVideoCallSeller: ((CarListing) -> Unit)? = null,
    onOpenDirections: ((String) -> Unit)? = null,
    onOpenDealerStorefront: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val locationFilter by viewModel.locationFilter.collectAsStateWithLifecycle()
    val filteredListingsState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
    val sellerRatingsMap by viewModel.sellerRatingsMap.collectAsStateWithLifecycle()
    val sellerReviewsState by viewModel.sellerReviewsState.collectAsStateWithLifecycle()
    val hasMoreSellerReviews by viewModel.hasMoreSellerReviews.collectAsStateWithLifecycle()
    val isLoadingMoreSellerReviews by viewModel.isLoadingMoreSellerReviews.collectAsStateWithLifecycle()
    val vehicleHistoryState by viewModel.vehicleHistoryState.collectAsStateWithLifecycle()
    val verifiedSellerIds by viewModel.verifiedSellerIds.collectAsStateWithLifecycle()
    val transitPassesState by viewModel.transitPassesState.collectAsStateWithLifecycle()
    val transitActionBusy by viewModel.transitActionBusy.collectAsStateWithLifecycle()
    val saleConfirmationsState by viewModel.saleConfirmationsState.collectAsStateWithLifecycle()
    val saleActionBusy by viewModel.saleActionBusy.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val registrationDrafts by viewModel.registrationDrafts.collectAsStateWithLifecycle()
    val backupProtectionDrafts by viewModel.backupProtectionDrafts.collectAsStateWithLifecycle()
    val gigWorkDrafts by viewModel.gigWorkDrafts.collectAsStateWithLifecycle()
    val auctions by viewModel.auctions.collectAsStateWithLifecycle()
    val myProxyBids by viewModel.myProxyBids.collectAsStateWithLifecycle()
    val closingRooms by viewModel.closingRooms.collectAsStateWithLifecycle()
    val closingRoomBusy by viewModel.closingRoomBusy.collectAsStateWithLifecycle()
    val conversationsUi by viewModel.conversationsState.collectAsStateWithLifecycle()
    val sellerTitlePreps by viewModel.sellerTitlePreps.collectAsStateWithLifecycle()
    val sellerTitlePrepsState by viewModel.sellerTitlePrepsState.collectAsStateWithLifecycle()
    val titlePrepBusy by viewModel.titlePrepBusy.collectAsStateWithLifecycle()
    val gigLeaseApplications by viewModel.gigLeaseApplications.collectAsStateWithLifecycle()
    val gigLeaseSaveState by viewModel.gigLeaseSaveState.collectAsStateWithLifecycle()
    var activeGigLeaseApp by remember { mutableStateOf<GigLeaseApplication?>(null) }

    var listing by remember { mutableStateOf<CarListing?>(viewModel.findListingById(listingId)) }
    var isLoading by remember { mutableStateOf(listing == null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showTransitSheet by remember { mutableStateOf(false) }
    var showRegistrationSheet by remember { mutableStateOf(false) }
    var showPrintablePassDialog by remember { mutableStateOf(false) }
    var showBackupProtectionSheet by remember { mutableStateOf(false) }
    var showBackupProtectionPdf by remember { mutableStateOf(false) }
    var showGigAgreementSheet by remember { mutableStateOf(false) }
    var showGigProposalPdf by remember { mutableStateOf(false) }
    var showConfirmSaleDialog by remember { mutableStateOf(false) }
    var showSaleCertificateDialog by remember { mutableStateOf(false) }
    var showAuctionArena by remember { mutableStateOf(false) }
    var showHostAuctionDialog by remember { mutableStateOf(false) }
    var showExpandedMapDialog by remember { mutableStateOf(false) }
    var showMsoChecklistSheet by remember { mutableStateOf(false) }
    var showDriveSureSheet by remember { mutableStateOf(false) }
    var handoffClosingRoom by remember { mutableStateOf<ClosingRoom?>(null) }
    var showReportSheet by rememberSaveable { mutableStateOf(false) }
    var showTradeInSheet by rememberSaveable { mutableStateOf(false) }
    var reportError by remember { mutableStateOf<String?>(null) }
    val inspectionsState by viewModel.inspectionsState.collectAsStateWithLifecycle()
    val inspections by viewModel.inspections.collectAsStateWithLifecycle()
    val inspectionBusy by viewModel.inspectionActionBusy.collectAsStateWithLifecycle()
    val reportedListings by viewModel.reportedListings.collectAsStateWithLifecycle()
    val reportBusy by viewModel.reportActionBusy.collectAsStateWithLifecycle()
    val dealershipsState by viewModel.dealershipsState.collectAsStateWithLifecycle()
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val listingGalleriesCache by viewModel.listingGalleriesCache.collectAsStateWithLifecycle()
    val testDriveAppointments by viewModel.testDriveAppointments.collectAsStateWithLifecycle()
    val testDriveBusy by viewModel.testDriveActionBusy.collectAsStateWithLifecycle()
    var showTestDriveSheet by remember { mutableStateOf(false) }
    var reschedulingTestDrive by remember { mutableStateOf<TestDriveAppointment?>(null) }
    var showEditListingDialog by remember { mutableStateOf(false) }
    var selectedPaymentMethod by remember { mutableStateOf("Cash") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startLiveLocationUpdates()
        }
    }

    val onRecenterToMyLocation: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startLiveLocationUpdates()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(listingId) {
        viewModel.loadListingGallery(listingId)
        val loaded = viewModel.fetchListingById(listingId)
        listing = loaded
        isLoading = false
        if (loaded != null) {
            selectedPaymentMethod = loaded.effectivePaymentMethods().firstOrNull() ?: "Cash"
            viewModel.recordCarViewed(loaded)
            viewModel.checkCachedVehicleHistory(loaded)
        }
    }

    DisposableEffect(listingId) {
        onDispose {
            viewModel.resetVehicleHistory()
        }
    }

    val currentCar = listing
    LaunchedEffect(currentCar?.sellerId) {
        currentCar?.sellerId?.let { sellerId ->
            viewModel.observeSellerReviewsFor(sellerId)
        }
    }
    val isOwner = currentCar?.sellerId == viewModel.currentUserId
    val isFavorite = favoriteIds.contains(listingId)
    val transitPasses = (transitPassesState as? UiState.Success)?.data.orEmpty()
    val myExpectedPassId = remember(listingId, viewModel.currentUserId) {
        TransitInsuranceRepository.resolvePassId(listingId, viewModel.currentUserId)
    }
    val matchingPass: TransitInsurancePass? = remember(transitPasses, listingId, isOwner, viewModel.currentUserId, myExpectedPassId) {
        if (!isOwner) {
            transitPasses.firstOrNull {
                it.id == myExpectedPassId || (it.listingId == listingId && it.buyerId == viewModel.currentUserId)
            }
        } else {
            val listingPasses = transitPasses.filter { it.listingId == listingId }
            listingPasses.firstOrNull { it.status == "issued" }
                ?: listingPasses.firstOrNull { it.status == "pending_seller" }
                ?: listingPasses.firstOrNull { it.status == "pending_buyer" }
                ?: listingPasses.firstOrNull()
        }
    }
    val saleConfirmations = (saleConfirmationsState as? UiState.Success)?.data.orEmpty()
    val myExpectedSaleId = remember(listingId, viewModel.currentUserId) {
        SaleConfirmationHelpers.resolveSaleId(listingId, viewModel.currentUserId)
    }
    val matchingSaleConfirmation: VehicleSaleConfirmation? = remember(
        saleConfirmations,
        listingId,
        isOwner,
        viewModel.currentUserId,
        myExpectedSaleId
    ) {
        if (!isOwner) {
            saleConfirmations.firstOrNull {
                it.id == myExpectedSaleId || (it.listingId == listingId && it.buyerId == viewModel.currentUserId)
            }
        } else {
            val listingSales = saleConfirmations.filter { it.listingId == listingId }
            listingSales.firstOrNull { SaleConfirmationHelpers.isCompleted(it) }
                ?: listingSales.firstOrNull { it.status == "pending_seller" }
                ?: listingSales.firstOrNull { it.status == "pending_buyer" }
                ?: listingSales.firstOrNull()
        }
    }

    val matchingAuction: VehicleAuction? = remember(auctions, listingId, currentCar) {
        auctions.firstOrNull { it.listingId == listingId }
            ?: currentCar?.let { car ->
                auctions.firstOrNull { it.vehicleTitle.contains(car.title, ignoreCase = true) }
            }
    }
    val matchingClosingRoom: ClosingRoom? = remember(closingRooms, matchingAuction, listingId) {
        val byAuction = matchingAuction?.closingRoomId?.let { targetId ->
            closingRooms.firstOrNull { it.effectiveRoomId() == targetId }
        }
        byAuction ?: closingRooms.firstOrNull { it.listingId == listingId }
    }
    val matchingTestDrive: TestDriveAppointment? = remember(
        testDriveAppointments,
        listingId,
        isOwner,
        viewModel.currentUserId
    ) {
        if (!isOwner) {
            testDriveAppointments.firstOrNull {
                it.listingId == listingId && it.buyerId == viewModel.currentUserId
            }
        } else {
            val listingAppts = testDriveAppointments.filter { it.listingId == listingId }
            listingAppts.firstOrNull {
                it.status == "REQUESTED" || it.status == "RESCHEDULED" || it.status == "CONFIRMED"
            } ?: listingAppts.firstOrNull()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicle Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (currentCar != null) {
                        if (isOwner && currentCar.status == "active") {
                            IconButton(
                                onClick = { showEditListingDialog = true },
                                modifier = Modifier.testTag("detail_edit_listing_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit_listing_title)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val distMiles = GeoUtils.distanceMiles(
                                    locationFilter.latitude,
                                    locationFilter.longitude,
                                    currentCar.latitude,
                                    currentCar.longitude
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, currentCar.title)
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        ListingShareHelper.buildShareText(currentCar, distMiles)
                                    )
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, context.getString(R.string.detail_share_listing_cd))
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "No app available to share this listing.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.testTag("detail_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.detail_share_listing_cd)
                            )
                        }
                        if (!isOwner) {
                            IconButton(
                                onClick = {
                                    reportError = null
                                    showReportSheet = true
                                },
                                modifier = Modifier.testTag("detail_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = stringResource(R.string.detail_report_listing_cd),
                                    tint = if (reportedListings.containsKey(currentCar.id)) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.toggleFavorite(currentCar) },
                            modifier = Modifier.testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (currentCar != null) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Formatters.price(currentCar.price),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (currentCar.status == "sold") "Marked as sold" else currentCar.city,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isOwner) {
                            if (currentCar.status == "active") {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.markListingSold(currentCar.id)
                                        onBack()
                                    },
                                    modifier = Modifier.testTag("mark_sold_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark Sold")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.deleteListing(currentCar.id)
                                    onBack()
                                },
                                modifier = Modifier.testTag("delete_listing_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete")
                            }
                        } else {
                            if (onVideoCallSeller != null && currentCar.status == "active") {
                                FilledTonalIconButton(
                                    onClick = { onVideoCallSeller(currentCar) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("video_call_seller_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = "Start video call with seller"
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onMessageSeller(
                                        currentCar.id,
                                        "Hi ${currentCar.sellerName}! Is your ${currentCar.title} still available? (Preferred payment: $selectedPaymentMethod)"
                                    )
                                },
                                enabled = currentCar.status == "active",
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("message_seller_button")
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Message Seller")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                currentCar == null -> {
                    Column(Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            title = "Listing not available",
                            subtitle = "This vehicle may have been sold or removed by the seller."
                        )
                    }
                }

                else -> {
                    val distMiles = GeoUtils.distanceMiles(
                        locationFilter.latitude,
                        locationFilter.longitude,
                        currentCar.latitude,
                        currentCar.longitude
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SwipeableListingGallery(
                            listing = currentCar,
                            fetchedSlots = listingGalleriesCache[currentCar.id].orEmpty(),
                            heightDp = 260
                        )

                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${currentCar.city} · ${Formatters.distance(distMiles)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = currentCar.condition,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            val reportedReason = reportedListings[currentCar.id]
                            if (!reportedReason.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier.testTag("detail_reported_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Flag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.report_sheet_reported_badge, reportedReason),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            Text(
                                text = currentCar.title,
                                style = MaterialTheme.typography.headlineMedium
                            )

                            val sellerReviewsTop = (sellerReviewsState as? UiState.Success)?.data.orEmpty()
                            val sellerSummaryTop = sellerRatingsMap[currentCar.sellerId]
                                ?: currentCar.sellerRatingSummary()
                                ?: sellerReviewsTop.takeIf { it.isNotEmpty() }?.let { list ->
                                    SellerRatingSummary(
                                        averageRating = list.map { it.rating.toDouble() }.average(),
                                        reviewCount = list.size
                                    )
                                }
                            val listingReviewsTop = remember(sellerReviewsTop, currentCar.id) {
                                sellerReviewsTop.filter { it.listingId == currentCar.id }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_average_rating_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (sellerSummaryTop != null && sellerSummaryTop.reviewCount > 0) {
                                    StarRatingRow(rating = sellerSummaryTop.averageRating, starSize = 18.dp)
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%.1f avg · %d review%s",
                                            sellerSummaryTop.averageRating,
                                            sellerSummaryTop.reviewCount,
                                            if (sellerSummaryTop.reviewCount == 1) "" else "s"
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (listingReviewsTop.isNotEmpty()) {
                                        Text(
                                            text = "(${listingReviewsTop.size} on this car)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    StarRatingRow(rating = 0.0, starSize = 16.dp)
                                    Text(
                                        text = "No ratings yet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!isOwner) {
                                        TextButton(onClick = { showReviewDialog = true }) {
                                            Text("Leave first review")
                                        }
                                    }
                                }
                            }

                            // Pinned Compact Auction / Synced Closing Room Handoff Banner
                            ClosingHandoffBannerCard(
                                currentUserId = viewModel.currentUserId,
                                closingRoom = matchingClosingRoom,
                                auction = matchingAuction,
                                proxyBid = matchingAuction?.let { myProxyBids[it.id] },
                                saleConfirmation = matchingSaleConfirmation,
                                isBusy = closingRoomBusy,
                                onOpenClosingRoom = { room -> handoffClosingRoom = room },
                                onAcceptAuctionToClosing = { auctionToClose ->
                                    viewModel.acceptAuctionBidToClosingRoom(auctionToClose) { room ->
                                        handoffClosingRoom = room
                                    }
                                },
                                onEnterAuctionArena = { showAuctionArena = true },
                                onCreateClosingFromSale = matchingSaleConfirmation?.let { sale ->
                                    {
                                        viewModel.openOrCreateListingClosingRoom(
                                            listing = currentCar,
                                            buyerId = sale.buyerId,
                                            buyerName = sale.buyerName,
                                            sellerId = sale.sellerId,
                                            sellerName = sale.sellerName,
                                            agreedPriceUsd = sale.agreedPriceUsd
                                        ) { room ->
                                            handoffClosingRoom = room
                                        }
                                    }
                                }
                            )

                            val listingInspection = remember(inspections, listingId, currentCar.sellerId, viewModel.currentUserId, isOwner) {
                                inspections.firstOrNull { insp ->
                                    insp.listingId == listingId &&
                                        (isOwner || insp.buyerId == viewModel.currentUserId)
                                }
                            }
                            DriveSureInspectionBanner(
                                inspection = listingInspection,
                                isOwner = isOwner,
                                isListingActive = currentCar.status == "active",
                                isLoading = inspectionsState is UiState.Loading && listingInspection == null,
                                errorMessage = (inspectionsState as? UiState.Error)?.message,
                                onOpen = { showDriveSureSheet = true }
                            )

                            if (matchingAuction == null && isOwner && currentCar.status == "active") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_host_auction_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Host an Auction",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Launch an online countdown or local in-person meetup auction.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { showHostAuctionDialog = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("detail_host_auction_button")
                                        ) {
                                            Icon(imageVector = Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Host")
                                        }
                                    }
                                }
                            }

                            // Specs Grid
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
                                    SpecRow("Make & Model", "${currentCar.year} ${currentCar.make} ${currentCar.model}")
                                    HorizontalDivider()
                                    SpecRow("Mileage", Formatters.mileage(currentCar.mileage))
                                    HorizontalDivider()
                                    SpecRow("Body & Fuel", "${currentCar.bodyType} · ${currentCar.fuelType}")
                                    HorizontalDivider()
                                    SpecRow("Transmission", currentCar.transmission)
                                    HorizontalDivider()
                                    if (!currentCar.drivetrain.isNullOrBlank()) {
                                        SpecRow("Drivetrain", currentCar.drivetrain)
                                        HorizontalDivider()
                                    }
                                    if (currentCar.mpgCombined != null) {
                                        val unit = if (currentCar.fuelType.equals("Electric", ignoreCase = true)) "MPGe" else "MPG"
                                        SpecRow("Fuel Efficiency", "${currentCar.mpgCombined} $unit combined")
                                        HorizontalDivider()
                                    }
                                    if (!currentCar.color.isNullOrBlank()) {
                                        SpecRow("Exterior Color", currentCar.color)
                                        HorizontalDivider()
                                    }
                                    if (!currentCar.vin.isNullOrBlank()) {
                                        SpecRow("VIN", currentCar.vin)
                                        HorizontalDivider()
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Seller", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(currentCar.sellerName, style = MaterialTheme.typography.titleSmall)
                                            if (currentCar.sellerVerified || verifiedSellerIds.contains(currentCar.sellerId)) {
                                                SellerVerifiedBadge(compact = true)
                                            }
                                            if (sellerSummaryTop != null && sellerSummaryTop.reviewCount > 0) {
                                                SellerRatingPill(summary = sellerSummaryTop)
                                            }
                                        }
                                    }
                                }
                            }

                            val activeDealershipList = (dealershipsState as? UiState.Success)?.data.orEmpty()
                            val targetDealerId = currentCar.effectiveDealerId() ?: currentCar.sellerId
                            val matchedDealerProfile = remember(activeDealershipList, myDealership, targetDealerId, currentCar) {
                                activeDealershipList.firstOrNull { it.effectiveDealerId() == targetDealerId }
                                    ?: myDealership?.takeIf { it.effectiveDealerId() == targetDealerId && it.active }
                            }
                            if (currentCar.isDealerListing() || matchedDealerProfile != null) {
                                val resolvedDealerName = matchedDealerProfile?.name?.ifBlank { null }
                                    ?: currentCar.effectiveDealerName()
                                val resolvedWarranty = matchedDealerProfile?.warrantySummary?.ifBlank { null }
                                    ?: currentCar.dealerWarrantyLabel.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_dealer_storefront_card")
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
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Storefront,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                                Column {
                                                    Text(
                                                        text = resolvedDealerName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = matchedDealerProfile?.hoursLabel
                                                            ?: stringResource(R.string.dealership_verified_badge),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (onOpenDealerStorefront != null) {
                                                FilledTonalButton(
                                                    onClick = { onOpenDealerStorefront(targetDealerId) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("detail_visit_dealer_button")
                                                ) {
                                                    Text(stringResource(R.string.dealership_visit_storefront))
                                                }
                                            }
                                        }
                                        if (resolvedWarranty.isNotBlank()) {
                                            DealerWarrantyBadge(
                                                warrantyText = resolvedWarranty,
                                                testTag = "detail_dealer_warranty_badge"
                                            )
                                        }
                                        if (!isOwner && currentCar.status == "active") {
                                            OutlinedButton(
                                                onClick = { showTradeInSheet = true },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("detail_trade_in_button")
                                            ) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.trade_in_cta))
                                            }
                                        }
                                    }
                                }
                            }

                            if (matchingTestDrive != null) {
                                TestDriveAppointmentBannerCard(
                                    appointment = matchingTestDrive,
                                    currentUserId = viewModel.currentUserId,
                                    isBusy = testDriveBusy,
                                    onConfirm = { viewModel.confirmTestDrive(matchingTestDrive) },
                                    onOpenReschedule = { reschedulingTestDrive = matchingTestDrive },
                                    onDecline = { viewModel.declineTestDrive(matchingTestDrive) },
                                    onCancel = { viewModel.cancelTestDrive(matchingTestDrive) },
                                    onComplete = { viewModel.completeTestDrive(matchingTestDrive) },
                                    onOpenDirectionsFallback = onOpenDirections?.let { cb -> { cb(currentCar.id) } }
                                )
                            } else if (!isOwner && currentCar.status == "active") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_test_drive_prompt_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.test_drive_schedule_cta),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (currentCar.isDealerListing()) {
                                                    "Reserve a showroom appointment with ${currentCar.effectiveDealerName()} — syncs directly to chat."
                                                } else {
                                                    "Propose a day, time window & safe meetup spot with ${currentCar.sellerName}."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        FilledTonalButton(
                                            onClick = { showTestDriveSheet = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("detail_schedule_test_drive_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EventAvailable,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Schedule")
                                        }
                                    }
                                }
                            }

                            // Description
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Seller Notes", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = currentCar.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Dedicated Neighborhood Location Map Card
                            VehicleLocationMapCard(
                                car = currentCar,
                                distanceMiles = distMiles,
                                isSellerVerified = currentCar.sellerVerified || verifiedSellerIds.contains(currentCar.sellerId),
                                onExpandMap = { showExpandedMapDialog = true },
                                onOpenDirections = onOpenDirections?.let { cb -> { cb(currentCar.id) } }
                            )

                            // Vehicle History & Safety Recalls (NHTSA + CarsXE + CARFAX/AutoCheck)
                            VehicleHistoryReportCard(
                                listing = currentCar,
                                isOwner = isOwner,
                                historyState = vehicleHistoryState,
                                onViewReport = {
                                    showHistoryDialog = true
                                    viewModel.loadVehicleHistoryReport(currentCar)
                                },
                                onAskForVin = {
                                    onMessageSeller(
                                        currentCar.id,
                                        "Hi ${currentCar.sellerName}, could you share the 17-character VIN or a CARFAX/AutoCheck history report for ${currentCar.title}?"
                                    )
                                }
                            )

                            // Accepted Payment Methods & Buyer Preference Card
                            val acceptedMethods = currentCar.effectivePaymentMethods()
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_methods_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.accepted_payment_methods),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MarketplaceConstants.PAYMENT_METHODS.forEach { method ->
                                            val isAcceptedBySeller = acceptedMethods.contains(method)
                                            val isSelected = selectedPaymentMethod == method
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedPaymentMethod = method },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = paymentMethodIcon(method),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        if (isAcceptedBySeller) method else "$method (Ask)"
                                                    )
                                                },
                                                modifier = Modifier.testTag("detail_payment_chip_$method")
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = paymentMethodGuidance(
                                                method = selectedPaymentMethod,
                                                isAccepted = acceptedMethods.contains(selectedPaymentMethod)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.payment_safety_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            val ownerPrepForCar = remember(sellerTitlePreps, currentCar.id) {
                                sellerTitlePreps.firstOrNull {
                                    it.listingId == currentCar.id || it.effectivePrepId() == "prep_${currentCar.id}"
                                }
                            }
                            if (currentCar.firstTimeMsoTitle || (isOwner && (currentCar.status == "active" || ownerPrepForCar != null))) {
                                CarDetailFirstTimeTitleCard(
                                    listing = currentCar,
                                    isOwner = isOwner,
                                    ownerPrep = ownerPrepForCar,
                                    onOpenChecklist = { showMsoChecklistSheet = true }
                                )
                            }

                            val currentRegDraft = remember(registrationDrafts, currentCar) {
                                registrationDrafts[currentCar.id]
                                    ?: JurisdictionRegistrationEngine.defaultDraftForListing(currentCar)
                            }
                            val currentRegBreakdown = remember(currentCar.price, currentRegDraft) {
                                JurisdictionRegistrationEngine.calculateBreakdown(currentCar.price, currentRegDraft)
                            }
                            if (currentCar.status == "active" || matchingSaleConfirmation != null || matchingPass != null) {
                                RegistrationPrepBannerCard(
                                    listing = currentCar,
                                    draft = currentRegDraft,
                                    breakdown = currentRegBreakdown,
                                    compact = false,
                                    isOwner = isOwner,
                                    onConfigurePrep = { showRegistrationSheet = true },
                                    onOpenPrintablePass = { showPrintablePassDialog = true },
                                    onShareToChat = {
                                        val summaryMsg = JurisdictionRegistrationEngine.formatChatSummary(
                                            vehicleTitle = "${currentCar.year} ${currentCar.title}",
                                            draft = currentRegDraft,
                                            breakdown = currentRegBreakdown
                                        )
                                        onMessageSeller(currentCar.id, summaryMsg)
                                    }
                                )
                            }

                            val isSellerVerifiedForDetail = currentCar.sellerVerified ||
                                verifiedSellerIds.contains(currentCar.sellerId)
                            val currentProtectionDraft = remember(backupProtectionDrafts, currentCar) {
                                backupProtectionDrafts[currentCar.id]
                                    ?: BackupProtectionEngine.defaultDraftForListing(currentCar)
                            }
                            val currentProtectionAssessment = remember(currentCar, isSellerVerifiedForDetail, currentProtectionDraft) {
                                BackupProtectionEngine.assessProtection(
                                    listing = currentCar,
                                    isSellerVerified = isSellerVerifiedForDetail,
                                    draft = currentProtectionDraft
                                )
                            }
                            if (currentCar.status == "active" || matchingSaleConfirmation != null || matchingPass != null) {
                                BackupProtectionBannerCard(
                                    listing = currentCar,
                                    draft = currentProtectionDraft,
                                    assessment = currentProtectionAssessment,
                                    compact = false,
                                    isOwner = isOwner,
                                    onConfigure = { showBackupProtectionSheet = true },
                                    onOpenPdf = { showBackupProtectionPdf = true },
                                    onShareToChat = {
                                        val summaryMsg = BackupProtectionEngine.formatChatSummary(
                                            vehicleTitle = "${currentCar.year} ${currentCar.title}",
                                            draft = currentProtectionDraft,
                                            assessment = currentProtectionAssessment
                                        )
                                        onMessageSeller(currentCar.id, summaryMsg)
                                    }
                                )
                            }

                            if (currentCar.status == "active" || matchingPass != null) {
                                TransitInsuranceBannerCard(
                                    listing = currentCar,
                                    pass = matchingPass,
                                    currentUserId = viewModel.currentUserId,
                                    compact = false,
                                    onOpenFlow = { showTransitSheet = true }
                                )
                            }

                            if (matchingSaleConfirmation != null && matchingSaleConfirmation.status != "cancelled") {
                                MessagingSaleConfirmationCard(
                                    listing = currentCar,
                                    existingConfirmation = matchingSaleConfirmation,
                                    currentUserId = viewModel.currentUserId,
                                    counterpartyName = if (isOwner) matchingSaleConfirmation.buyerName else currentCar.sellerName,
                                    isSubmitting = saleActionBusy,
                                    onOpenConfirmDialog = { showConfirmSaleDialog = true },
                                    onWithdraw = {
                                        viewModel.withdrawSaleConfirmation(
                                            saleId = matchingSaleConfirmation.id,
                                            listingId = currentCar.id,
                                            buyerId = matchingSaleConfirmation.buyerId
                                        )
                                    },
                                    onOpenCertificate = { showSaleCertificateDialog = true }
                                )
                            }

                            val currentGigDraft = remember(gigWorkDrafts, currentCar) {
                                gigWorkDrafts[currentCar.id]
                                    ?: GigWorkEngine.defaultDraftForListing(currentCar)
                            }
                            val currentGigBreakdown = remember(currentCar, currentGigDraft) {
                                GigWorkEngine.calculateBreakdown(currentCar, currentGigDraft)
                            }
                            if (currentCar.status == "active") {
                                GigWorkBannerCard(
                                    listing = currentCar,
                                    draft = currentGigDraft,
                                    breakdown = currentGigBreakdown,
                                    isOwner = isOwner,
                                    onBuildPlan = { showGigAgreementSheet = true },
                                    onOpenProposalPdf = { showGigProposalPdf = true },
                                    onSendToChat = if (!isOwner) {
                                        {
                                            val summaryMsg = GigWorkEngine.formatChatSummary(
                                                listing = currentCar,
                                                draft = currentGigDraft,
                                                breakdown = currentGigBreakdown
                                            )
                                            onMessageSeller(currentCar.id, summaryMsg)
                                        }
                                    } else null
                                )
                                if (!isOwner) {
                                    val linkedGigApp = remember(gigLeaseApplications, currentCar.id) {
                                        gigLeaseApplications.firstOrNull { it.listingId == currentCar.id }
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = CobaltContainer.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("car_detail_gig_lease_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Rent-to-Own & Gig Approval",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = CobaltOnContainer
                                                )
                                                Text(
                                                    text = if (linkedGigApp != null) {
                                                        "Status: ${linkedGigApp.effectiveStatus().badgeLabel} · \$0 credit check"
                                                    } else {
                                                        "\$0 credit check · \$0 buyout · Due at pickup from \$645"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    viewModel.resetGigLeaseSaveState()
                                                    activeGigLeaseApp = linkedGigApp
                                                        ?: viewModel.createDraftGigLeaseApplication(
                                                            listingId = currentCar.id,
                                                            vehicleTitle = currentCar.title,
                                                            city = currentCar.city
                                                        )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CobaltPrimary
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("car_detail_apply_gig_lease_button")
                                            ) {
                                                Text(
                                                    text = if (linkedGigApp?.draftEditable() == true) {
                                                        "Resume"
                                                    } else if (linkedGigApp != null) {
                                                        "View"
                                                    } else {
                                                        "Apply"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Monthly Loan & Lease Payment Calculator (No Credit Check · No Work History Required)
                            LoanLeaseCalculatorCard(
                                listing = currentCar,
                                selectedPaymentMethod = selectedPaymentMethod,
                                isOwner = isOwner,
                                isSellerVerified = isSellerVerifiedForDetail,
                                protectionDraft = currentProtectionDraft,
                                onUpdateProtectionDraft = { updated ->
                                    viewModel.updateBackupProtectionDraft(currentCar.id, updated)
                                },
                                onOpenProtectionSheet = { downUsd, monthlyUsd, termMo ->
                                    viewModel.syncBackupProtectionFromCalculator(
                                        listing = currentCar,
                                        downPaymentUsd = downUsd,
                                        monthlyPaymentUsd = monthlyUsd,
                                        termMonths = termMo
                                    )
                                    showBackupProtectionSheet = true
                                },
                                onAskSeller = { prefillMessage ->
                                    onMessageSeller(currentCar.id, prefillMessage)
                                }
                            )

                            // Seller Ratings & Past Transaction Reviews
                            val sellerReviews = remember(sellerReviewsState, currentCar.sellerId) {
                                (sellerReviewsState as? UiState.Success)?.data
                                    ?.filter { it.sellerId == currentCar.sellerId }
                                    .orEmpty()
                            }
                            val myListingReview = remember(sellerReviews, currentCar.id, viewModel.currentUserId) {
                                sellerReviews.firstOrNull {
                                    it.listingId == currentCar.id && it.reviewerId == viewModel.currentUserId
                                }
                            }

                            SellerReviewSummaryCard(
                                reviews = sellerReviews,
                                title = stringResource(R.string.seller_ratings_reviews),
                                emptySubtitle = stringResource(R.string.no_seller_reviews_yet),
                                modifier = Modifier.testTag("seller_reviews_summary_card"),
                                actionButton = if (!isOwner) {
                                    {
                                        FilledTonalButton(
                                            onClick = { showReviewDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("write_review_button")
                                        ) {
                                            Text(
                                                stringResource(
                                                    if (myListingReview != null) R.string.edit_review else R.string.write_review
                                                )
                                            )
                                        }
                                    }
                                } else null
                            )

                            sellerReviews.forEach { review ->
                                val isMine = review.reviewerId == viewModel.currentUserId
                                SellerReviewItemCard(
                                    review = review,
                                    isOwnReview = isMine,
                                    onEdit = if (isMine && review.listingId == currentCar.id) {
                                        { showReviewDialog = true }
                                    } else null,
                                    onDelete = if (isMine) {
                                        { viewModel.deleteSellerReview(review.id) }
                                    } else null
                                )
                            }

                            if (hasMoreSellerReviews) {
                                LoadMoreActionButton(
                                    label = stringResource(R.string.load_more_reviews),
                                    isLoading = isLoadingMoreSellerReviews,
                                    onClick = { viewModel.loadMoreSellerReviews() },
                                    testTag = "load_more_reviews_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReviewDialog && currentCar != null && !isOwner) {
        val sellerReviews = (sellerReviewsState as? UiState.Success)?.data
            ?.filter { it.sellerId == currentCar.sellerId }
            .orEmpty()
        val existingMine = sellerReviews.firstOrNull {
            it.listingId == currentCar.id && it.reviewerId == viewModel.currentUserId
        }
        WriteReviewDialog(
            sellerName = currentCar.sellerName,
            listingTitle = currentCar.title,
            existingReview = existingMine,
            onDismiss = { showReviewDialog = false },
            onSubmit = { rating, comment, outcome ->
                viewModel.submitSellerReview(
                    listing = currentCar,
                    rating = rating,
                    comment = comment,
                    transactionOutcome = outcome
                ) { result ->
                    if (result.isSuccess) {
                        showReviewDialog = false
                    }
                }
            }
        )
    }
    if (showHistoryDialog && currentCar != null) {
        VehicleHistoryReportDialog(
            historyState = vehicleHistoryState,
            onRetry = { viewModel.loadVehicleHistoryReport(currentCar) },
            onRefresh = { viewModel.loadVehicleHistoryReport(currentCar, forceRefresh = true) },
            onDismiss = { showHistoryDialog = false }
        )
    }
    if (showTransitSheet && currentCar != null) {
        val currentDisplayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Buyer"
        TransitInsuranceFlowSheet(
            listing = currentCar,
            existingPass = matchingPass,
            currentUserId = viewModel.currentUserId,
            currentUserName = currentDisplayName,
            counterpartyId = if (!isOwner) currentCar.sellerId else matchingPass?.buyerId,
            counterpartyName = if (!isOwner) currentCar.sellerName else matchingPass?.buyerName,
            isSubmitting = transitActionBusy,
            onPropose = { buyerId, buyerName, duration, tier, deliveryMethod, handoffCity, handoffNotes ->
                viewModel.proposeTransitPass(
                    listing = currentCar,
                    buyerId = buyerId,
                    buyerName = buyerName,
                    duration = duration,
                    tier = tier,
                    deliveryMethod = deliveryMethod,
                    handoffCity = handoffCity,
                    handoffNotes = handoffNotes
                )
            },
            onConfirmAndFinalize = { pass ->
                viewModel.confirmAndFinalizeTransitPass(pass, listing = currentCar) { res ->
                    if (res.isSuccess) {
                        listing = currentCar.copy(status = "sold")
                    }
                }
            },
            onCancelPass = { passId ->
                viewModel.cancelTransitPass(passId)
            },
            onDismiss = { showTransitSheet = false }
        )
    }
    if (showRegistrationSheet && currentCar != null) {
        val currentRegDraft = registrationDrafts[currentCar.id]
            ?: JurisdictionRegistrationEngine.defaultDraftForListing(currentCar)
        val currentRegBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(currentCar.price, currentRegDraft)
        RegistrationPrepModalSheet(
            vehicleTitle = "${currentCar.year} ${currentCar.title}",
            vehiclePrice = currentCar.price,
            draft = currentRegDraft,
            onDraftChange = { updated -> viewModel.updateRegistrationDraft(currentCar.id, updated) },
            onOpenPrintablePass = {
                showRegistrationSheet = false
                showPrintablePassDialog = true
            },
            onShareToChat = if (!isOwner && currentCar.status == "active") {
                {
                    val summaryMsg = JurisdictionRegistrationEngine.formatChatSummary(
                        vehicleTitle = "${currentCar.year} ${currentCar.title}",
                        draft = currentRegDraft,
                        breakdown = currentRegBreakdown
                    )
                    showRegistrationSheet = false
                    onMessageSeller(currentCar.id, summaryMsg)
                }
            } else null,
            onDismiss = { showRegistrationSheet = false }
        )
    }
    if (showPrintablePassDialog && currentCar != null) {
        val currentRegDraft = registrationDrafts[currentCar.id]
            ?: JurisdictionRegistrationEngine.defaultDraftForListing(currentCar)
        val currentRegBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(currentCar.price, currentRegDraft)
        val currentDisplayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Buyer"
        val passDocument = remember(currentCar, matchingSaleConfirmation, matchingPass, currentRegDraft, currentRegBreakdown, currentDisplayName) {
            JurisdictionRegistrationEngine.buildPrintableTransitDocument(
                listing = currentCar,
                saleConfirmation = matchingSaleConfirmation,
                transitPass = matchingPass,
                buyerName = if (isOwner) matchingSaleConfirmation?.buyerName ?: "Buyer" else currentDisplayName,
                sellerName = currentCar.sellerName,
                draft = currentRegDraft,
                breakdown = currentRegBreakdown
            )
        }
        PrintableTransitPassDialog(
            document = passDocument,
            onDismiss = { showPrintablePassDialog = false }
        )
    }
    if (showBackupProtectionSheet && currentCar != null) {
        val isSellerVerifiedForDetail = currentCar.sellerVerified ||
            verifiedSellerIds.contains(currentCar.sellerId)
        val currentProtectionDraft = backupProtectionDrafts[currentCar.id]
            ?: BackupProtectionEngine.defaultDraftForListing(currentCar)
        val currentProtectionAssessment = BackupProtectionEngine.assessProtection(
            listing = currentCar,
            isSellerVerified = isSellerVerifiedForDetail,
            draft = currentProtectionDraft
        )
        BackupProtectionConfiguratorSheet(
            vehicleTitle = "${currentCar.year} ${currentCar.title}",
            vehiclePriceUsd = currentCar.price,
            hasVin = !currentCar.vin.isNullOrBlank(),
            isSellerVerified = isSellerVerifiedForDetail,
            draft = currentProtectionDraft,
            assessment = currentProtectionAssessment,
            onDraftChange = { updated -> viewModel.updateBackupProtectionDraft(currentCar.id, updated) },
            onOpenPdf = {
                showBackupProtectionSheet = false
                showBackupProtectionPdf = true
            },
            onShareToChat = if (!isOwner && currentCar.status == "active") {
                {
                    val summaryMsg = BackupProtectionEngine.formatChatSummary(
                        vehicleTitle = "${currentCar.year} ${currentCar.title}",
                        draft = currentProtectionDraft,
                        assessment = currentProtectionAssessment
                    )
                    showBackupProtectionSheet = false
                    onMessageSeller(currentCar.id, summaryMsg)
                }
            } else null,
            onDismiss = { showBackupProtectionSheet = false }
        )
    }
    if (showBackupProtectionPdf && currentCar != null) {
        val isSellerVerifiedForDetail = currentCar.sellerVerified ||
            verifiedSellerIds.contains(currentCar.sellerId)
        val currentProtectionDraft = backupProtectionDrafts[currentCar.id]
            ?: BackupProtectionEngine.defaultDraftForListing(currentCar)
        val currentProtectionAssessment = BackupProtectionEngine.assessProtection(
            listing = currentCar,
            isSellerVerified = isSellerVerifiedForDetail,
            draft = currentProtectionDraft
        )
        val currentDisplayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Buyer"
        val doc = remember(currentCar, isSellerVerifiedForDetail, currentDisplayName, currentProtectionDraft, currentProtectionAssessment) {
            BackupProtectionEngine.buildDocument(
                listing = currentCar,
                isSellerVerified = isSellerVerifiedForDetail,
                buyerName = if (isOwner) matchingSaleConfirmation?.buyerName ?: "Buyer" else currentDisplayName,
                sellerName = currentCar.sellerName,
                draft = currentProtectionDraft,
                assessment = currentProtectionAssessment
            )
        }
        BackupProtectionPdfDialog(
            document = doc,
            onDismiss = { showBackupProtectionPdf = false }
        )
    }
    if (showConfirmSaleDialog && currentCar != null && matchingSaleConfirmation != null) {
        val currentRegDraft = registrationDrafts[currentCar.id]
            ?: JurisdictionRegistrationEngine.defaultDraftForListing(currentCar)
        val currentRegBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(currentCar.price, currentRegDraft)
        val isSellerVerifiedForDetail = currentCar.sellerVerified ||
            verifiedSellerIds.contains(currentCar.sellerId)
        val currentProtectionDraft = backupProtectionDrafts[currentCar.id]
            ?: BackupProtectionEngine.defaultDraftForListing(currentCar)
        val currentProtectionAssessment = BackupProtectionEngine.assessProtection(
            listing = currentCar,
            isSellerVerified = isSellerVerifiedForDetail,
            draft = currentProtectionDraft
        )
        ConfirmVehicleSaleDialog(
            listing = currentCar,
            existingConfirmation = matchingSaleConfirmation,
            currentUserId = viewModel.currentUserId,
            isSubmitting = saleActionBusy,
            registrationDraft = currentRegDraft,
            registrationBreakdown = currentRegBreakdown,
            onEditRegistration = {
                showConfirmSaleDialog = false
                showRegistrationSheet = true
            },
            backupProtectionDraft = currentProtectionDraft,
            backupProtectionAssessment = currentProtectionAssessment,
            onEditBackupProtection = {
                showConfirmSaleDialog = false
                showBackupProtectionSheet = true
            },
            onDismiss = { showConfirmSaleDialog = false },
            onSubmit = { agreedPriceUsd, paymentMethod ->
                val regNote = buildString {
                    append("Reg: ${currentRegBreakdown.cityRule.cityName}, ${currentRegBreakdown.countyRule.countyName}, ${currentRegBreakdown.stateRule.stateCode}")
                    append(" (${currentRegBreakdown.titleServiceType.shortLabel}")
                    if (currentRegDraft.includeOnlineNotary) append(", Online Notary RON")
                    if (currentRegDraft.includePrintableTransitPass) append(", ${currentRegBreakdown.validPermitDays}d Pass")
                    if (currentRegDraft.secondaryHolder.isValid) append(", Sec. Holder: ${currentRegDraft.secondaryHolder.displaySummary}")
                    append(").")
                    append(" Backup Shield: ${currentProtectionAssessment.grade.label} (${currentProtectionDraft.titleSecurityMode.shortLabel}, ${currentProtectionDraft.cureGraceDays}d cure, ${currentProtectionDraft.voluntaryReturnWindowDays}d return).")
                }
                viewModel.confirmVehicleSale(
                    listing = currentCar,
                    existingConfirmation = matchingSaleConfirmation,
                    buyerId = matchingSaleConfirmation.buyerId,
                    buyerName = matchingSaleConfirmation.buyerName,
                    sellerId = currentCar.sellerId,
                    sellerName = currentCar.sellerName,
                    agreedPriceUsd = agreedPriceUsd,
                    paymentMethod = paymentMethod,
                    preSigningNote = regNote
                ) { res ->
                    val confirmed = res.getOrNull()
                    if (confirmed != null) {
                        showConfirmSaleDialog = false
                        if (SaleConfirmationHelpers.isCompleted(confirmed)) {
                            listing = currentCar.copy(status = "sold")
                            showSaleCertificateDialog = true
                        }
                    }
                }
            }
        )
    }
    if (showSaleCertificateDialog && matchingSaleConfirmation != null) {
        val isSellerVerified = (currentCar?.sellerVerified == true) ||
            verifiedSellerIds.contains(matchingSaleConfirmation.sellerId)
        val secSummary = registrationDrafts[matchingSaleConfirmation.listingId]?.secondaryHolder?.displaySummary
            ?.takeIf { registrationDrafts[matchingSaleConfirmation.listingId]?.secondaryHolder?.isValid == true }
        DigitalSaleCertificateDialog(
            confirmation = matchingSaleConfirmation,
            isSellerVerified = isSellerVerified,
            secondaryHolderSummary = secSummary,
            onDismiss = { showSaleCertificateDialog = false }
        )
    }

    if (showAuctionArena && matchingAuction != null) {
        LiveAuctionArenaDialog(
            auction = matchingAuction,
            currentUserId = viewModel.currentUserId,
            onPlaceBid = { amountUsd ->
                viewModel.placeAuctionBid(matchingAuction.id, amountUsd)
            },
            onRsvpAttendee = {
                viewModel.rsvpAuction(matchingAuction.id)
            },
            myProxyBid = myProxyBids[matchingAuction.id],
            onSetProxyBid = { maxUsd, enabled ->
                viewModel.setAuctionProxyBid(matchingAuction.id, maxUsd, enabled)
            },
            onAcceptToClosingRoom = {
                viewModel.acceptAuctionBidToClosingRoom(matchingAuction) { room ->
                    showAuctionArena = false
                    handoffClosingRoom = room
                }
            },
            isAcceptingClosingRoom = closingRoomBusy,
            onDismiss = { showAuctionArena = false }
        )
    }

    handoffClosingRoom?.let { activeRoom ->
        val liveRoom = closingRooms.firstOrNull {
            it.effectiveRoomId() == activeRoom.effectiveRoomId()
        } ?: activeRoom
        val conversationsList = (conversationsUi as? UiState.Success)?.data.orEmpty()
        val listingInspectionForRoom = inspections.firstOrNull {
            it.listingId == listingId && (isOwner || it.buyerId == viewModel.currentUserId)
        }
        TitleClosingWizardSheet(
            existingRoom = liveRoom,
            activeConversations = conversationsList,
            currentUserId = viewModel.currentUserId,
            onSaveClosingRoom = { updatedRoom, silent ->
                viewModel.saveClosingRoom(updatedRoom, silent = silent) { saved ->
                    handoffClosingRoom = saved
                    if (listingInspectionForRoom != null && listingInspectionForRoom.closingRoomId != saved.effectiveRoomId()) {
                        viewModel.linkInspectionToClosingRoom(listingInspectionForRoom, saved.effectiveRoomId())
                    }
                }
            },
            driveSureInspection = listingInspectionForRoom,
            onOpenDriveSureInspection = { showDriveSureSheet = true },
            onOpenListingForReview = {
                handoffClosingRoom = null
                if (!isOwner) {
                    showReviewDialog = true
                }
            },
            onDismiss = { handoffClosingRoom = null }
        )
    }

    if (showDriveSureSheet && currentCar != null) {
        val activeInspection = inspections.firstOrNull { insp ->
            insp.listingId == listingId && (isOwner || insp.buyerId == viewModel.currentUserId)
        }
        val activeRoomId = handoffClosingRoom?.effectiveRoomId() ?: matchingClosingRoom?.effectiveRoomId()
        DriveSureInspectionSheet(
            listing = currentCar,
            vehicleTitle = currentCar.title,
            currentUserId = viewModel.currentUserId,
            currentUserName = (userProfile?.displayName).orEmpty().ifBlank { "User" },
            inspection = activeInspection,
            isBusy = inspectionBusy,
            onDismiss = { showDriveSureSheet = false },
            onSubmitRequest = { dateTime, location, message ->
                viewModel.requestDriveSureInspection(
                    listing = currentCar,
                    proposedDateTimeLabel = dateTime,
                    proposedLocation = location,
                    buyerMessage = message,
                    closingRoomId = activeRoomId
                )
            },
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

    if (showHostAuctionDialog && currentCar != null) {
        HostAuctionDialog(
            sellerListings = listOf(currentCar),
            preselectedListing = currentCar,
            onHostAuction = { l, type, startBid, reserve, duration, venue, address, schedule, inc, note ->
                viewModel.hostAuction(l, type, startBid, reserve, duration, venue, address, schedule, inc, note)
                showHostAuctionDialog = false
            },
            onDismiss = { showHostAuctionDialog = false }
        )
    }

    if (showExpandedMapDialog && currentCar != null) {
        val nearbyItems = (filteredListingsState as? UiState.Success)?.data.orEmpty()
        ExpandedVehicleMapDialog(
            car = currentCar,
            nearbyListings = nearbyItems,
            locationFilter = locationFilter,
            favoriteIds = favoriteIds,
            sellerRatingsMap = sellerRatingsMap,
            verifiedSellerIds = verifiedSellerIds,
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onOpenListing = { selectedId ->
                showExpandedMapDialog = false
                onOpenListing?.invoke(selectedId)
            },
            onRadiusChange = { viewModel.updateRadiusMiles(it) },
            onToggleLimitByRadius = { viewModel.toggleLimitByRadius(it) },
            onRecenterToMyLocation = onRecenterToMyLocation,
            onDismiss = { showExpandedMapDialog = false },
            onOpenDirections = onOpenDirections?.let { cb -> { cb(currentCar.id) } }
        )
    }

    if (showGigAgreementSheet && currentCar != null) {
        val currentGigDraft = gigWorkDrafts[currentCar.id]
            ?: GigWorkEngine.defaultDraftForListing(currentCar)
        val currentGigBreakdown = GigWorkEngine.calculateBreakdown(currentCar, currentGigDraft)
        GigWorkAgreementSheet(
            vehicleTitle = "${currentCar.year} ${currentCar.title}",
            vehiclePriceUsd = currentCar.price,
            draft = currentGigDraft,
            breakdown = currentGigBreakdown,
            isOwner = isOwner,
            onDraftChange = { updated -> viewModel.updateGigWorkDraft(currentCar.id, updated) },
            onOpenPdf = {
                showGigAgreementSheet = false
                showGigProposalPdf = true
            },
            onSendToSeller = if (!isOwner && currentCar.status == "active") {
                {
                    val summaryMsg = GigWorkEngine.formatChatSummary(
                        listing = currentCar,
                        draft = currentGigDraft,
                        breakdown = currentGigBreakdown
                    )
                    showGigAgreementSheet = false
                    onMessageSeller(currentCar.id, summaryMsg)
                }
            } else null,
            onDismiss = { showGigAgreementSheet = false }
        )
    }

    if (showGigProposalPdf && currentCar != null) {
        val currentGigDraft = gigWorkDrafts[currentCar.id]
            ?: GigWorkEngine.defaultDraftForListing(currentCar)
        val currentGigBreakdown = GigWorkEngine.calculateBreakdown(currentCar, currentGigDraft)
        val currentDisplayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "First-Time Driver"
        val gigDoc = remember(currentCar, currentDisplayName, currentGigDraft, currentGigBreakdown) {
            GigWorkEngine.buildProposalDocument(
                listing = currentCar,
                buyerName = if (isOwner) matchingSaleConfirmation?.buyerName ?: "First-Time Driver" else currentDisplayName,
                sellerName = currentCar.sellerName,
                draft = currentGigDraft,
                breakdown = currentGigBreakdown
            )
        }
        GigProposalPdfDialog(
            document = gigDoc,
            onDismiss = { showGigProposalPdf = false }
        )
    }

    if (showMsoChecklistSheet && currentCar != null && isOwner) {
        val initialPrepForCar = sellerTitlePreps.firstOrNull {
            it.listingId == currentCar.id || it.effectivePrepId() == "prep_${currentCar.id}"
        } ?: FirstTimeTitleComplianceEngine.createDefaultPrep(
            sellerId = viewModel.currentUserId,
            cityLabel = currentCar.city,
            listing = currentCar
        )
        SellerFirstTimeTitleChecklistSheet(
            initialPrep = initialPrepForCar,
            allowEditingVehicleTitle = false,
            isSaving = titlePrepBusy,
            saveButtonLabel = stringResource(R.string.seller_mso_save_cta),
            onToggleItem = { currentPrep, itemId, note ->
                val linkedPrep = currentPrep.copy(
                    id = initialPrepForCar.effectivePrepId().ifBlank { "prep_${currentCar.id}" },
                    prepId = initialPrepForCar.effectivePrepId().ifBlank { "prep_${currentCar.id}" },
                    listingId = currentCar.id
                )
                viewModel.toggleChecklistItem(linkedPrep, itemId, itemNote = note)
            },
            onSave = { updated ->
                val targetPrepId = initialPrepForCar.effectivePrepId().ifBlank { "prep_${currentCar.id}" }
                val linked = updated.copy(
                    id = targetPrepId,
                    prepId = targetPrepId,
                    listingId = currentCar.id
                )
                viewModel.saveSellerTitlePrep(linked) { res ->
                    if (res.isSuccess) {
                        val normalized = FirstTimeTitleComplianceEngine.normalizePrep(linked)
                        viewModel.syncBadgeToListing(normalized, currentCar.id)
                        listing = currentCar.copy(
                            firstTimeMsoTitle = true,
                            titlePrepStatus = normalized.readinessStatus,
                            titlePrepVerifiedCount = normalized.verifiedCount,
                            titlePrepTotalCount = normalized.totalCount,
                            titlePrepJurisdiction = normalized.jurisdictionLabel()
                        )
                        showMsoChecklistSheet = false
                    }
                }
            },
            onDismiss = { showMsoChecklistSheet = false }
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

    if (showReportSheet && currentCar != null && !isOwner) {
        ReportListingSheet(
            listing = currentCar,
            alreadyReportedReason = reportedListings[currentCar.id],
            isSubmitting = reportBusy,
            errorMessage = reportError,
            onDismiss = { showReportSheet = false },
            onSubmit = { reason, details ->
                reportError = null
                viewModel.submitListingReport(
                    listing = currentCar,
                    reason = reason,
                    details = details
                ) { result ->
                    result.onSuccess {
                        showReportSheet = false
                    }.onFailure { err ->
                        reportError = err.localizedMessage ?: "Failed to submit report."
                    }
                }
            }
        )
    }

    if (showTradeInSheet && currentCar != null) {
        TradeInEstimatorSheet(
            dealerName = currentCar.effectiveDealerName(),
            targetListing = currentCar,
            onSendTradeInMessage = { _, message ->
                onMessageSeller(currentCar.id, message)
            },
            onDismiss = { showTradeInSheet = false }
        )
    }

    if ((showTestDriveSheet || reschedulingTestDrive != null) && currentCar != null) {
        val activeAppt = reschedulingTestDrive
        val activeDealershipList = (dealershipsState as? UiState.Success)?.data.orEmpty()
        val matchedDealer = activeDealershipList.firstOrNull {
            it.effectiveDealerId() == (currentCar.effectiveDealerId() ?: currentCar.sellerId)
        }
        val defaultSpot = activeAppt?.meetupLocation?.ifBlank { null }
            ?: matchedDealer?.formattedFullAddress()?.ifBlank { null }
            ?: "${currentCar.effectiveDealerName()} · ${currentCar.city}"
        TestDriveScheduleSheet(
            listingTitle = currentCar.title,
            defaultLocation = defaultSpot,
            isRescheduleMode = activeAppt != null,
            isBusy = testDriveBusy,
            initialDateLabel = activeAppt?.scheduledDateLabel.orEmpty(),
            initialTimeWindowLabel = activeAppt?.timeWindowLabel.orEmpty(),
            initialHasTradeIn = activeAppt?.hasTradeIn == true,
            initialTradeInSummary = activeAppt?.tradeInSummary.orEmpty(),
            onSubmit = { dateLabel, timeWindowLabel, location, note, hasTradeIn, tradeInSummary ->
                if (activeAppt != null) {
                    viewModel.rescheduleTestDrive(
                        appointment = activeAppt,
                        scheduledDateLabel = dateLabel,
                        timeWindowLabel = timeWindowLabel,
                        meetupLocation = location,
                        responseNote = note
                    ) { res ->
                        if (res.isSuccess) {
                            reschedulingTestDrive = null
                        }
                    }
                } else {
                    viewModel.proposeOrReRequestTestDrive(
                        listing = currentCar,
                        scheduledDateLabel = dateLabel,
                        timeWindowLabel = timeWindowLabel,
                        meetupLocation = location,
                        buyerNote = note,
                        hasTradeIn = hasTradeIn,
                        tradeInSummary = tradeInSummary.takeIf { hasTradeIn && it.isNotBlank() },
                        existingAppointment = matchingTestDrive
                    ) { res ->
                        if (res.isSuccess) {
                            showTestDriveSheet = false
                        }
                    }
                }
            },
            onDismiss = {
                showTestDriveSheet = false
                reschedulingTestDrive = null
            }
        )
    }

    if (showEditListingDialog && currentCar != null) {
        val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
        EditActiveListingDialog(
            listing = currentCar,
            allActiveListings = allActive,
            searchRadiusMiles = locationFilter.radiusMiles,
            onDismiss = { showEditListingDialog = false },
            onLoadGallerySlots = { id, cover ->
                viewModel.loadListingGalleryForEditor(id, cover)
            },
            onSaveWithGallery = { price, mileage, condition, desc, updatedSlots, onComplete ->
                viewModel.updateActiveListing(
                    listingId = currentCar.id,
                    price = price,
                    mileage = mileage,
                    condition = condition,
                    description = desc,
                    updatedGallerySlots = updatedSlots
                ) { res ->
                    res.onSuccess {
                        val populated = GuidedPhotoSlotEngine.populatedSlots(updatedSlots)
                        val newCover = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(updatedSlots)
                        listing = currentCar.copy(
                            price = price,
                            mileage = mileage,
                            condition = condition,
                            description = desc,
                            photoBase64 = newCover ?: currentCar.photoBase64,
                            photoCount = populated.size.coerceAtLeast(if (currentCar.photoBase64 != null) 1 else 0),
                            gallerySlotKeys = populated.map { it.slotType.slotKey }
                        )
                        showEditListingDialog = false
                    }
                    onComplete(res.isSuccess)
                }
            },
            onSave = { _, _, _, _, onComplete -> onComplete(true) }
        )
    }
}

private fun paymentMethodIcon(method: String) = when (method) {
    "Cash" -> Icons.Rounded.Payments
    "Cashier's Check" -> Icons.AutoMirrored.Rounded.ReceiptLong
    "Checking / ACH (At Bank)" -> Icons.Rounded.AccountBalance
    "Bank Wire" -> Icons.Rounded.AccountBalance
    "Certified Escrow" -> Icons.Rounded.VerifiedUser
    "Pre-Approved Loan" -> Icons.Rounded.RequestQuote
    "Debit / Card" -> Icons.Rounded.CreditCard
    else -> Icons.Rounded.Payments
}

private fun paymentMethodGuidance(method: String, isAccepted: Boolean): String {
    val prefix = if (isAccepted) "Seller accepts $method. " else "Not listed by seller yet — confirm $method in chat. "
    val tip = when (method) {
        "Cash" -> "Meet at a safe public location or bank lobby when exchanging cash and title."
        "Cashier's Check" -> "Verify the cashier's check together at the issuing bank before signing over the title."
        "Checking / ACH (At Bank)" -> "Coordinate bank-to-bank or checking verification directly at your bank branch — Local Lemon Car never asks for or stores account or routing numbers."
        "Bank Wire" -> "Confirm wire instructions in person at your bank branch during closing."
        "Certified Escrow" -> "Use an independent licensed vehicle escrow service to hold funds until title transfer."
        "Pre-Approved Loan" -> "Bring your bank or credit union check and review estimated payments below."
        "Debit / Card" -> "Confirm in-person card reader availability and any limits with the seller beforehand."
        else -> "Coordinate payment details directly with the seller."
    }
    return prefix + tip
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
