package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.EditableGallerySlot
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.GuidedPhotoSlotType
import com.example.data.model.ListingCoachEngine
import com.example.data.model.ListingCoachFieldTarget
import com.example.data.model.ListingCoachInput
import com.example.data.model.MarketplaceConstants
import com.example.data.model.UiState
import com.example.data.remote.VinLookupUiState
import com.example.data.remote.VinValidator
import com.example.data.repository.ListingDraftData
import com.example.data.repository.ListingDraftStore
import com.example.ui.components.CarPhoto
import com.example.ui.components.CreateListingFirstTimeMsoCard
import com.example.ui.components.DealerWarrantyBadge
import com.example.ui.components.DriverLicenseVerificationDialog
import com.example.ui.components.GuidedPhotoSlotPickerRow
import com.example.ui.components.ImageCompressUtils
import com.example.ui.components.ListingBuyerPreviewDialog
import com.example.ui.components.ListingCoachCard
import com.example.ui.components.SellerFirstTimeTitleChecklistSheet
import com.example.ui.components.SellerVerificationPromptCard
import com.example.ui.components.defaultImageKeyForBodyType
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CreateListingScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val currentLoc by viewModel.locationFilter.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val vinLookupState by viewModel.vinLookupState.collectAsStateWithLifecycle()
    val isCurrentUserVerified by viewModel.isCurrentUserVerified.collectAsStateWithLifecycle()
    val sellerVerificationState by viewModel.sellerVerificationState.collectAsStateWithLifecycle()
    val myDealership by viewModel.myDealership.collectAsStateWithLifecycle()
    var listAsDealership by rememberSaveable(myDealership?.dealerId) {
        mutableStateOf(myDealership?.active == true)
    }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var showBuyerPreviewDialog by remember { mutableStateOf(false) }

    var vinText by rememberSaveable { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("2022") }
    var priceText by remember { mutableStateOf("") }
    var mileageText by remember { mutableStateOf("") }
    var bodyType by remember { mutableStateOf("Sedan") }
    var fuelType by remember { mutableStateOf("Gasoline") }
    var transmission by remember { mutableStateOf("Automatic") }
    var drivetrain by remember { mutableStateOf("FWD") }
    var mpgText by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("Excellent") }
    var color by remember { mutableStateOf("Silver") }
    var selectedCity by remember { mutableStateOf(currentLoc.cityLabel) }
    var selectedLat by remember { mutableStateOf(currentLoc.latitude) }
    var selectedLng by remember { mutableStateOf(currentLoc.longitude) }
    var selectedPaymentMethods by remember {
        mutableStateOf(MarketplaceConstants.DEFAULT_PAYMENT_METHODS.toSet())
    }
    var selectedInstallmentCadences by remember { mutableStateOf(emptySet<String>()) }
    var allowZeroDepositPlan by remember { mutableStateOf(false) }
    var gigWorkEligible by remember { mutableStateOf(false) }
    var allowRentToOwnZeroDown by remember { mutableStateOf(false) }
    var selectedGigPlatforms by remember {
        mutableStateOf(setOf("Food Delivery", "Package Courier"))
    }
    var description by remember { mutableStateOf("") }
    var photoBase64 by rememberSaveable { mutableStateOf<String?>(null) }
    var gallerySlots by remember {
        mutableStateOf<List<EditableGallerySlot>>(GuidedPhotoSlotEngine.initialEditableSlots())
    }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var draftRestoredBanner by remember { mutableStateOf(false) }
    var draftSavedMessage by remember { mutableStateOf<String?>(null) }
    var firstTimeMsoEnabled by remember { mutableStateOf(false) }
    var showMsoChecklistSheet by remember { mutableStateOf(false) }
    var pendingTitlePrep by remember {
        mutableStateOf(
            FirstTimeTitleComplianceEngine.createDefaultPrep(
                sellerId = viewModel.currentUserId,
                cityLabel = currentLoc.cityLabel
            )
        )
    }
    val coroutineScope = rememberCoroutineScope()

    val photoBringIntoView = remember { BringIntoViewRequester() }
    val vinBringIntoView = remember { BringIntoViewRequester() }
    val basicsBringIntoView = remember { BringIntoViewRequester() }
    val priceMileageBringIntoView = remember { BringIntoViewRequester() }
    val detailsBringIntoView = remember { BringIntoViewRequester() }
    val paymentBringIntoView = remember { BringIntoViewRequester() }
    val locationBringIntoView = remember { BringIntoViewRequester() }
    val descriptionBringIntoView = remember { BringIntoViewRequester() }

    val vinFocus = remember { FocusRequester() }
    val makeFocus = remember { FocusRequester() }
    val priceFocus = remember { FocusRequester() }
    val mileageFocus = remember { FocusRequester() }
    val mpgFocus = remember { FocusRequester() }
    val descriptionFocus = remember { FocusRequester() }

    LaunchedEffect(viewModel.currentUserId) {
        val savedDraft = withContext(Dispatchers.IO) {
            ListingDraftStore.loadDraft(context, viewModel.currentUserId)
        }
        if (savedDraft != null) {
            vinText = savedDraft.vinText
            make = savedDraft.make
            model = savedDraft.model
            yearText = savedDraft.yearText.ifBlank { "2022" }
            priceText = savedDraft.priceText
            mileageText = savedDraft.mileageText
            if (savedDraft.bodyType in MarketplaceConstants.LISTING_BODY_TYPES) bodyType = savedDraft.bodyType
            if (savedDraft.fuelType in MarketplaceConstants.FUEL_TYPES) fuelType = savedDraft.fuelType
            if (savedDraft.transmission in MarketplaceConstants.TRANSMISSIONS) transmission = savedDraft.transmission
            if (savedDraft.drivetrain in MarketplaceConstants.DRIVETRAINS) drivetrain = savedDraft.drivetrain
            mpgText = savedDraft.mpgText
            if (savedDraft.condition in MarketplaceConstants.CONDITIONS) condition = savedDraft.condition
            if (savedDraft.color in MarketplaceConstants.EXTERIOR_COLORS) color = savedDraft.color
            if (savedDraft.selectedCity.isNotBlank()) {
                selectedCity = savedDraft.selectedCity
                selectedLat = savedDraft.selectedLat
                selectedLng = savedDraft.selectedLng
            }
            if (savedDraft.selectedPaymentMethods.isNotEmpty()) {
                selectedPaymentMethods = savedDraft.selectedPaymentMethods.toSet()
            }
            selectedInstallmentCadences = savedDraft.selectedInstallmentCadences.toSet()
            allowZeroDepositPlan = savedDraft.allowZeroDepositPlan
            gigWorkEligible = savedDraft.gigWorkEligible
            allowRentToOwnZeroDown = savedDraft.allowRentToOwnZeroDown
            if (savedDraft.selectedGigPlatforms.isNotEmpty()) {
                selectedGigPlatforms = savedDraft.selectedGigPlatforms.toSet()
            }
            description = savedDraft.description
            photoBase64 = savedDraft.photoBase64
            gallerySlots = GuidedPhotoSlotEngine.initialEditableSlots(coverPhotoBase64 = savedDraft.photoBase64)
            firstTimeMsoEnabled = savedDraft.firstTimeMsoEnabled
            draftRestoredBanner = true
        }
    }

    LaunchedEffect(selectedCity) {
        if (pendingTitlePrep.completedItemIds.isEmpty()) {
            val synced = FirstTimeTitleComplianceEngine.createDefaultPrep(
                sellerId = viewModel.currentUserId,
                cityLabel = selectedCity
            )
            pendingTitlePrep = pendingTitlePrep.copy(
                stateCode = synced.stateCode,
                countyName = synced.countyName,
                cityName = synced.cityName
            ).let { FirstTimeTitleComplianceEngine.normalizePrep(it) }
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.resetVinLookup() }
    }

    LaunchedEffect(vinLookupState) {
        val successState = vinLookupState as? VinLookupUiState.Success ?: return@LaunchedEffect
        val decoded = successState.decoded
        yearText = decoded.year
        make = decoded.make
        model = decoded.model
        decoded.suggestedBodyType
            ?.takeIf { it in MarketplaceConstants.LISTING_BODY_TYPES }
            ?.let { bodyType = it }
        decoded.suggestedFuelType
            ?.takeIf { it in MarketplaceConstants.FUEL_TYPES }
            ?.let { fuelType = it }
        decoded.suggestedTransmission
            ?.takeIf { it in MarketplaceConstants.TRANSMISSIONS }
            ?.let { transmission = it }
        decoded.suggestedDrivetrain
            ?.takeIf { it in MarketplaceConstants.DRIVETRAINS }
            ?.let { drivetrain = it }
    }

    fun processPhotoUri(uri: Uri, tempFileToDelete: File? = null) {
        isProcessingPhoto = true
        errorMsg = null
        coroutineScope.launch {
            val encoded = withContext(Dispatchers.IO) {
                val result = ImageCompressUtils.encodeUriToCompactBase64(context, uri)
                tempFileToDelete?.delete()
                result
            }
            isProcessingPhoto = false
            if (encoded != null) {
                gallerySlots = GuidedPhotoSlotEngine.updateSlotPhoto(
                    slots = gallerySlots,
                    targetType = GuidedPhotoSlotType.COVER_FRONT,
                    newPhotoBase64 = encoded
                )
                photoBase64 = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(gallerySlots) ?: encoded
            } else {
                errorMsg = context.getString(R.string.photo_processing_error)
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processPhotoUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val filePath = pendingCameraFilePath
        pendingCameraFilePath = null
        val file = filePath?.let { File(it) }
        if (success && file != null && file.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            processPhotoUri(uri, tempFileToDelete = file)
        } else {
            file?.delete()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("List Your Car") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            val coachInput = remember(
                photoBase64,
                make,
                model,
                yearText,
                priceText,
                mileageText,
                vinText,
                bodyType,
                fuelType,
                transmission,
                drivetrain,
                mpgText,
                color,
                condition,
                selectedCity,
                selectedLat,
                selectedLng,
                selectedPaymentMethods,
                selectedInstallmentCadences,
                allowZeroDepositPlan,
                gigWorkEligible,
                selectedGigPlatforms,
                allowRentToOwnZeroDown,
                description,
                userProfile,
                isCurrentUserVerified
            ) {
                ListingCoachInput(
                    sellerId = viewModel.currentUserId,
                    sellerName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: "You (Seller)",
                    sellerVerified = isCurrentUserVerified,
                    hasPhoto = !photoBase64.isNullOrBlank(),
                    photoBase64 = photoBase64,
                    make = make,
                    model = model,
                    year = yearText.toLongOrNull(),
                    price = priceText.toLongOrNull(),
                    mileage = mileageText.toLongOrNull(),
                    vin = vinText.ifBlank { null },
                    bodyType = bodyType,
                    fuelType = fuelType,
                    transmission = transmission,
                    drivetrain = drivetrain,
                    mpgCombined = mpgText.toLongOrNull(),
                    color = color,
                    condition = condition,
                    city = selectedCity,
                    latitude = selectedLat,
                    longitude = selectedLng,
                    acceptedPaymentMethods = MarketplaceConstants.PAYMENT_METHODS.filter {
                        selectedPaymentMethods.contains(it)
                    },
                    installmentCadences = MarketplaceConstants.INSTALLMENT_CADENCES.filter {
                        selectedInstallmentCadences.contains(it)
                    },
                    allowZeroDepositPlan = allowZeroDepositPlan,
                    gigWorkEligible = gigWorkEligible,
                    gigPlatforms = if (gigWorkEligible) {
                        MarketplaceConstants.GIG_PLATFORMS.filter { selectedGigPlatforms.contains(it) }
                    } else emptyList(),
                    allowRentToOwnZeroDown = gigWorkEligible && allowRentToOwnZeroDown,
                    description = description
                )
            }
            val coachAssessment = remember(coachInput) {
                ListingCoachEngine.evaluate(coachInput)
            }
            val activeListings = (activeListingsState as? UiState.Success)?.data.orEmpty()
            val localPriceComparison = remember(
                activeListings,
                make,
                model,
                yearText,
                selectedCity,
                selectedLat,
                selectedLng,
                currentLoc.radiusMiles,
                priceText
            ) {
                ListingCoachEngine.computeLocalPriceComparison(
                    activeListings = activeListings,
                    make = make,
                    model = model,
                    year = yearText.toLongOrNull(),
                    cityLabel = selectedCity,
                    latitude = selectedLat,
                    longitude = selectedLng,
                    radiusMiles = currentLoc.radiusMiles.coerceAtLeast(ListingCoachEngine.DEFAULT_COMPARISON_RADIUS_MILES),
                    sellerPriceUsd = priceText.toLongOrNull()
                )
            }

            fun saveCurrentDraftLocally() {
                val draft = ListingDraftData(
                    vinText = vinText,
                    make = make,
                    model = model,
                    yearText = yearText,
                    priceText = priceText,
                    mileageText = mileageText,
                    bodyType = bodyType,
                    fuelType = fuelType,
                    transmission = transmission,
                    drivetrain = drivetrain,
                    mpgText = mpgText,
                    condition = condition,
                    color = color,
                    selectedCity = selectedCity,
                    selectedLat = selectedLat,
                    selectedLng = selectedLng,
                    selectedPaymentMethods = selectedPaymentMethods.toList(),
                    selectedInstallmentCadences = selectedInstallmentCadences.toList(),
                    allowZeroDepositPlan = allowZeroDepositPlan,
                    gigWorkEligible = gigWorkEligible,
                    allowRentToOwnZeroDown = allowRentToOwnZeroDown,
                    selectedGigPlatforms = selectedGigPlatforms.toList(),
                    description = description,
                    photoBase64 = photoBase64,
                    firstTimeMsoEnabled = firstTimeMsoEnabled,
                    savedAtEpochMs = System.currentTimeMillis()
                )
                coroutineScope.launch(Dispatchers.IO) {
                    ListingDraftStore.saveDraft(context, viewModel.currentUserId, draft)
                }
                draftSavedMessage = context.getString(R.string.listing_coach_draft_saved)
                draftRestoredBanner = false
            }

            fun jumpToFieldTarget(target: ListingCoachFieldTarget) {
                coroutineScope.launch {
                    when (target) {
                        ListingCoachFieldTarget.PHOTO -> photoBringIntoView.bringIntoView()
                        ListingCoachFieldTarget.VIN -> {
                            vinBringIntoView.bringIntoView()
                            vinFocus.requestFocus()
                        }
                        ListingCoachFieldTarget.BASICS -> {
                            basicsBringIntoView.bringIntoView()
                            makeFocus.requestFocus()
                        }
                        ListingCoachFieldTarget.PRICE -> {
                            priceMileageBringIntoView.bringIntoView()
                            priceFocus.requestFocus()
                        }
                        ListingCoachFieldTarget.MILEAGE -> {
                            priceMileageBringIntoView.bringIntoView()
                            mileageFocus.requestFocus()
                        }
                        ListingCoachFieldTarget.DETAILS -> {
                            detailsBringIntoView.bringIntoView()
                            mpgFocus.requestFocus()
                        }
                        ListingCoachFieldTarget.PAYMENT -> paymentBringIntoView.bringIntoView()
                        ListingCoachFieldTarget.LOCATION -> locationBringIntoView.bringIntoView()
                        ListingCoachFieldTarget.DESCRIPTION -> {
                            descriptionBringIntoView.bringIntoView()
                            descriptionFocus.requestFocus()
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (draftRestoredBanner) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_listing_draft_restored_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.listing_coach_draft_restored),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            TextButton(
                                onClick = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        ListingDraftStore.clearDraft(context, viewModel.currentUserId)
                                    }
                                    vinText = ""
                                    make = ""
                                    model = ""
                                    yearText = "2022"
                                    priceText = ""
                                    mileageText = ""
                                    mpgText = ""
                                    description = ""
                                    photoBase64 = null
                                    gallerySlots = GuidedPhotoSlotEngine.initialEditableSlots()
                                    draftRestoredBanner = false
                                    draftSavedMessage = null
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_listing_discard_draft_button")
                            ) {
                                Text(stringResource(R.string.listing_coach_discard_draft))
                            }
                        }
                    }
                }

                ListingCoachCard(
                    assessment = coachAssessment,
                    priceComparison = localPriceComparison,
                    onJumpToField = ::jumpToFieldTarget,
                    onOpenBuyerPreview = { showBuyerPreviewDialog = true },
                    onSaveDraft = ::saveCurrentDraftLocally,
                    draftSavedMessage = draftSavedMessage,
                    isBusy = isSubmitting
                )

                // Vehicle photo preview + device camera & gallery upload controls
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(photoBringIntoView)
                        .testTag("camera_upload_section")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.camera_photo_section_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.camera_photo_section_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(MaterialTheme.shapes.medium)
                    ) {
                        CarPhoto(
                            imageKey = defaultImageKeyForBodyType(bodyType),
                            photoBase64 = photoBase64,
                            contentDescription = "Vehicle preview photo",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.45f)
                                        ),
                                        startY = 200f
                                    )
                                )
                        )

                        Surface(
                            color = if (photoBase64 != null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                            },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (photoBase64 != null) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.CameraAlt
                                    },
                                    contentDescription = null,
                                    tint = if (photoBase64 != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (photoBase64 != null) {
                                        val approxKb = ((photoBase64?.length ?: 0) * 3 / 4) / 1024
                                        "${stringResource(R.string.photo_attached_badge)} (~${approxKb.coerceAtLeast(1)} KB upload)"
                                    } else {
                                        stringResource(R.string.photo_preview_hint)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (photoBase64 != null) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        if (photoBase64 != null && !isProcessingPhoto) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        gallerySlots = GuidedPhotoSlotEngine.updateSlotPhoto(
                                            slots = gallerySlots,
                                            targetType = GuidedPhotoSlotType.COVER_FRONT,
                                            newPhotoBase64 = null
                                        )
                                        photoBase64 = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(gallerySlots)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_car_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.remove_photo),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (isProcessingPhoto) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(
                                        text = stringResource(R.string.processing_photo),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                errorMsg = null
                                try {
                                    val (tempFile, tempUri) = ImageCompressUtils.createCameraPhotoTarget(context)
                                    pendingCameraFilePath = tempFile.absolutePath
                                    takePictureLauncher.launch(tempUri)
                                } catch (_: ActivityNotFoundException) {
                                    pendingCameraFilePath = null
                                    errorMsg = context.getString(R.string.camera_unavailable_error)
                                } catch (_: Exception) {
                                    pendingCameraFilePath = null
                                    errorMsg = context.getString(R.string.camera_unavailable_error)
                                }
                            },
                            enabled = !isProcessingPhoto && !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("take_car_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    if (photoBase64 == null) R.string.take_photo else R.string.retake_photo
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                errorMsg = null
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto && !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pick_car_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.choose_from_gallery))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

                    GuidedPhotoSlotPickerRow(
                        slots = gallerySlots,
                        onSlotsChange = { updated ->
                            gallerySlots = updated
                            photoBase64 = GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(updated)
                        }
                    )
                    }
                }

                // Quick-Fill with VIN (Optional)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(vinBringIntoView)
                        .testTag("vin_quick_fill_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.vin_quick_fill_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "Enter a 17-character VIN to auto-fill year, make, and model.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = vinText,
                                onValueChange = { raw ->
                                    val sanitized = VinValidator.sanitizeInput(raw)
                                    if (sanitized != vinText) {
                                        vinText = sanitized
                                        if (sanitized.length == 17) {
                                            viewModel.lookupVin(sanitized)
                                        } else {
                                            viewModel.resetVinLookup()
                                        }
                                    }
                                },
                                label = { Text(stringResource(R.string.vin_field_label)) },
                                placeholder = { Text("1HGCV1F34LA012345") },
                                supportingText = { Text("${vinText.length}/17") },
                                trailingIcon = if (vinText.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = {
                                                vinText = ""
                                                viewModel.resetVinLookup()
                                            },
                                            modifier = Modifier.testTag("clear_vin_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear VIN"
                                            )
                                        }
                                    }
                                } else null,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(vinFocus)
                                    .testTag("listing_vin_input")
                            )
                            FilledTonalButton(
                                onClick = { viewModel.lookupVin(vinText) },
                                enabled = VinValidator.isValid(vinText) &&
                                    vinLookupState !is VinLookupUiState.Loading &&
                                    !isSubmitting,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("vin_lookup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.vin_lookup_button))
                            }
                        }

                        when (val state = vinLookupState) {
                            is VinLookupUiState.Idle -> Unit
                            is VinLookupUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = stringResource(R.string.vin_decoding),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is VinLookupUiState.Success -> {
                                val decoded = state.decoded
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vin_lookup_success_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Matched ${decoded.year} ${decoded.make} ${decoded.model}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            is VinLookupUiState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vin_lookup_error_banner")
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.bringIntoViewRequester(basicsBringIntoView)
                ) {
                    OutlinedTextField(
                        value = make,
                        onValueChange = { make = it },
                        label = { Text("Make (e.g. Honda)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(makeFocus)
                            .testTag("listing_make_input")
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model (e.g. Civic)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listing_model_input")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.bringIntoViewRequester(priceMileageBringIntoView)
                ) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listing_year_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Price (USD)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(priceFocus)
                            .testTag("listing_price_input")
                    )
                    OutlinedTextField(
                        value = mileageText,
                        onValueChange = { mileageText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Mileage") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(mileageFocus)
                            .testTag("listing_mileage_input")
                    )
                }

                ChipSelectorSection(
                    title = "Body Type",
                    options = MarketplaceConstants.LISTING_BODY_TYPES,
                    selected = bodyType,
                    onSelect = { bodyType = it }
                )

                ChipSelectorSection(
                    title = "Fuel / Powertrain",
                    options = MarketplaceConstants.FUEL_TYPES,
                    selected = fuelType,
                    onSelect = { fuelType = it }
                )

                ChipSelectorSection(
                    title = "Transmission",
                    options = MarketplaceConstants.TRANSMISSIONS,
                    selected = transmission,
                    onSelect = { transmission = it }
                )

                ChipSelectorSection(
                    title = "Drivetrain",
                    options = MarketplaceConstants.DRIVETRAINS,
                    selected = drivetrain,
                    onSelect = { drivetrain = it }
                )

                OutlinedTextField(
                    value = mpgText,
                    onValueChange = { mpgText = it.filter(Char::isDigit).take(3) },
                    label = {
                        Text(
                            if (fuelType == "Electric") "Efficiency MPGe (Optional, e.g. 114)"
                            else "Combined MPG (Optional, e.g. 34)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(detailsBringIntoView)
                        .focusRequester(mpgFocus)
                        .testTag("listing_mpg_input")
                )

                ChipSelectorSection(
                    title = "Condition",
                    options = MarketplaceConstants.CONDITIONS,
                    selected = condition,
                    onSelect = { condition = it }
                )

                ChipSelectorSection(
                    title = "Exterior Color",
                    options = MarketplaceConstants.EXTERIOR_COLORS,
                    selected = color,
                    onSelect = { color = it }
                )

                // Accepted payment methods (multi-select)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.bringIntoViewRequester(paymentBringIntoView)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.accepted_payment_methods),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = stringResource(R.string.payment_methods_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.PAYMENT_METHODS.forEach { method ->
                            val isSelected = selectedPaymentMethods.contains(method)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedPaymentMethods = if (isSelected) {
                                        selectedPaymentMethods - method
                                    } else {
                                        selectedPaymentMethods + method
                                    }
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(method) },
                                modifier = Modifier.testTag("payment_method_chip_$method")
                            )
                        }
                    }
                }

                // Seller-arranged flexible schedule options (informational)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("installment_options_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.installment_seller_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.installment_zero_deposit_label),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = stringResource(R.string.installment_zero_deposit_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = allowZeroDepositPlan,
                                onCheckedChange = { enabled ->
                                    allowZeroDepositPlan = enabled
                                    if (enabled && selectedInstallmentCadences.isEmpty()) {
                                        selectedInstallmentCadences = MarketplaceConstants.INSTALLMENT_CADENCES.toSet()
                                    }
                                },
                                modifier = Modifier.testTag("zero_deposit_plan_switch")
                            )
                        }
                        Text(
                            text = "Preferred payment schedule cadences (no app credit check):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MarketplaceConstants.INSTALLMENT_CADENCES.forEach { cadence ->
                                val isSelected = selectedInstallmentCadences.contains(cadence)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedInstallmentCadences = if (isSelected) {
                                            selectedInstallmentCadences - cadence
                                        } else {
                                            selectedInstallmentCadences + cadence
                                        }
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(cadence) },
                                    modifier = Modifier.testTag("cadence_chip_$cadence")
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.gig_create_toggle_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.gig_create_toggle_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = gigWorkEligible,
                                onCheckedChange = { enabled ->
                                    gigWorkEligible = enabled
                                    if (enabled) {
                                        allowZeroDepositPlan = true
                                        allowRentToOwnZeroDown = true
                                        selectedInstallmentCadences = selectedInstallmentCadences + setOf("Weekly", "Every 2 Weeks")
                                    } else {
                                        allowRentToOwnZeroDown = false
                                    }
                                },
                                modifier = Modifier.testTag("gig_work_eligible_switch")
                            )
                        }
                        if (gigWorkEligible) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = "Weekly / Biweekly Rent-to-Own ($0 Down)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Allow drivers to build buyout equity credits from weekly or biweekly payments.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = allowRentToOwnZeroDown,
                                    onCheckedChange = { allowRentToOwnZeroDown = it },
                                    modifier = Modifier.testTag("gig_rent_to_own_switch")
                                )
                            }
                            Text(
                                text = "Authorized third-party gig platforms:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MarketplaceConstants.GIG_PLATFORMS.forEach { platform ->
                                    val isSelected = selectedGigPlatforms.contains(platform)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedGigPlatforms = if (isSelected && selectedGigPlatforms.size > 1) {
                                                selectedGigPlatforms - platform
                                            } else {
                                                selectedGigPlatforms + platform
                                            }
                                        },
                                        leadingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(platform) },
                                        modifier = Modifier.testTag("gig_platform_chip_$platform")
                                    )
                                }
                            }
                        }
                    }
                }

                // Location selector
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.bringIntoViewRequester(locationBringIntoView)
                ) {
                    Text("Vehicle Location", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCity == currentLoc.cityLabel,
                            onClick = {
                                selectedCity = currentLoc.cityLabel
                                selectedLat = currentLoc.latitude
                                selectedLng = currentLoc.longitude
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Current (${currentLoc.cityLabel})") }
                        )
                        MarketplaceConstants.CITY_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = selectedCity == preset.label,
                                onClick = {
                                    selectedCity = preset.label
                                    selectedLat = preset.latitude
                                    selectedLng = preset.longitude
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1000) },
                    label = { Text("Seller description & maintenance notes") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(descriptionBringIntoView)
                        .focusRequester(descriptionFocus)
                        .testTag("listing_description_input")
                )

                CreateListingFirstTimeMsoCard(
                    enabled = firstTimeMsoEnabled,
                    prep = pendingTitlePrep,
                    onToggleEnabled = { checked ->
                        firstTimeMsoEnabled = checked
                        if (checked) {
                            val titleHint = listOf(yearText.trim(), make.trim(), model.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                                .ifBlank { "First-Time MSO Vehicle" }
                            pendingTitlePrep = FirstTimeTitleComplianceEngine.normalizePrep(
                                pendingTitlePrep.copy(
                                    vehicleTitle = titleHint,
                                    vin = vinText.trim().takeIf { it.isNotEmpty() }
                                )
                            )
                        }
                    },
                    onUpdatePrep = { updated ->
                        pendingTitlePrep = updated
                    },
                    onOpenChecklist = {
                        val titleHint = listOf(yearText.trim(), make.trim(), model.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { "First-Time MSO Vehicle" }
                        pendingTitlePrep = FirstTimeTitleComplianceEngine.normalizePrep(
                            pendingTitlePrep.copy(
                                vehicleTitle = titleHint,
                                vin = vinText.trim().takeIf { it.isNotEmpty() }
                            )
                        )
                        showMsoChecklistSheet = true
                    }
                )

                val activeStorefront = myDealership?.takeIf { it.active }
                if (activeStorefront != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_as_dealer_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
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
                                            text = stringResource(R.string.post_as_dealer_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.post_as_dealer_subtitle,
                                                activeStorefront.name,
                                                activeStorefront.warrantySummary
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = listAsDealership,
                                    onCheckedChange = { listAsDealership = it },
                                    modifier = Modifier.testTag("post_as_dealer_switch")
                                )
                            }
                            if (listAsDealership && activeStorefront.hasWarrantyCoverage()) {
                                DealerWarrantyBadge(warrantyText = activeStorefront.warrantySummary)
                            }
                        }
                    }
                }

                SellerVerificationPromptCard(
                    isVerified = isCurrentUserVerified,
                    isListingContext = true,
                    onVerifyClick = {
                        viewModel.resetSellerVerificationState()
                        showVerifyDialog = true
                    }
                )

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val yr = yearText.toLongOrNull()
                        val pr = priceText.toLongOrNull()
                        val mi = mileageText.toLongOrNull()
                        val parsedMpg = mpgText.toLongOrNull()
                        val orderedMethods = MarketplaceConstants.PAYMENT_METHODS
                            .filter { selectedPaymentMethods.contains(it) }
                        when {
                            vinText.isNotEmpty() && !VinValidator.isValid(vinText) -> {
                                errorMsg = context.getString(R.string.vin_invalid_error)
                            }
                            make.isBlank() || model.isBlank() -> errorMsg = "Enter both vehicle make and model."
                            yr == null || yr !in 1950..2030 -> errorMsg = "Enter a valid year (1950–2030)."
                            pr == null || pr < 100 -> errorMsg = "Enter a valid price ($100+)."
                            mi == null || mi < 0 -> errorMsg = "Enter valid mileage."
                            parsedMpg != null && parsedMpg !in 1L..300L -> {
                                errorMsg = "Enter a combined MPG / MPGe between 1 and 300."
                            }
                            orderedMethods.isEmpty() -> errorMsg = context.getString(R.string.select_payment_method_error)
                            description.isBlank() -> errorMsg = "Add a short description for buyers."
                            else -> {
                                errorMsg = null
                                isSubmitting = true
                                val title = "$yr ${make.trim()} ${model.trim()}".take(100)
                                viewModel.createListing(
                                    title = title,
                                    make = make.trim(),
                                    model = model.trim(),
                                    year = yr,
                                    price = pr,
                                    mileage = mi,
                                    bodyType = bodyType,
                                    fuelType = fuelType,
                                    transmission = transmission,
                                    drivetrain = drivetrain,
                                    mpgCombined = parsedMpg,
                                    condition = condition,
                                    color = color,
                                    city = selectedCity,
                                    latitude = selectedLat,
                                    longitude = selectedLng,
                                    description = description.trim(),
                                    imageKey = defaultImageKeyForBodyType(bodyType),
                                    photoBase64 = photoBase64,
                                    gallerySlots = gallerySlots,
                                    vin = vinText.ifBlank { null },
                                    acceptedPaymentMethods = orderedMethods,
                                    installmentCadences = MarketplaceConstants.INSTALLMENT_CADENCES.filter {
                                        selectedInstallmentCadences.contains(it)
                                    },
                                    allowZeroDepositPlan = allowZeroDepositPlan,
                                    gigWorkEligible = gigWorkEligible,
                                    gigPlatforms = if (gigWorkEligible) {
                                        MarketplaceConstants.GIG_PLATFORMS.filter { selectedGigPlatforms.contains(it) }
                                    } else {
                                        emptyList()
                                    },
                                    allowRentToOwnZeroDown = gigWorkEligible && allowRentToOwnZeroDown,
                                    pendingTitlePrep = if (firstTimeMsoEnabled) pendingTitlePrep else null,
                                    listAsDealership = listAsDealership && myDealership?.active == true
                                ) { result ->
                                    isSubmitting = false
                                    result.onSuccess { newId ->
                                        coroutineScope.launch(Dispatchers.IO) {
                                            ListingDraftStore.clearDraft(context, viewModel.currentUserId)
                                        }
                                        onCreated(newId)
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage ?: "Failed to publish car listing."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_listing_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Publish Car Listing")
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showBuyerPreviewDialog) {
        val previewInput = ListingCoachInput(
            sellerId = viewModel.currentUserId,
            sellerName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: "You (Seller)",
            sellerVerified = isCurrentUserVerified,
            hasPhoto = !photoBase64.isNullOrBlank(),
            photoBase64 = photoBase64,
            make = make,
            model = model,
            year = yearText.toLongOrNull(),
            price = priceText.toLongOrNull(),
            mileage = mileageText.toLongOrNull(),
            vin = vinText.ifBlank { null },
            bodyType = bodyType,
            fuelType = fuelType,
            transmission = transmission,
            drivetrain = drivetrain,
            mpgCombined = mpgText.toLongOrNull(),
            color = color,
            condition = condition,
            city = selectedCity,
            latitude = selectedLat,
            longitude = selectedLng,
            acceptedPaymentMethods = MarketplaceConstants.PAYMENT_METHODS.filter {
                selectedPaymentMethods.contains(it)
            },
            installmentCadences = MarketplaceConstants.INSTALLMENT_CADENCES.filter {
                selectedInstallmentCadences.contains(it)
            },
            allowZeroDepositPlan = allowZeroDepositPlan,
            gigWorkEligible = gigWorkEligible,
            gigPlatforms = if (gigWorkEligible) {
                MarketplaceConstants.GIG_PLATFORMS.filter { selectedGigPlatforms.contains(it) }
            } else emptyList(),
            allowRentToOwnZeroDown = gigWorkEligible && allowRentToOwnZeroDown,
            description = description
        )
        ListingBuyerPreviewDialog(
            input = previewInput,
            onDismiss = { showBuyerPreviewDialog = false }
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

    if (showMsoChecklistSheet) {
        SellerFirstTimeTitleChecklistSheet(
            initialPrep = pendingTitlePrep,
            allowEditingVehicleTitle = false,
            isSaving = false,
            saveButtonLabel = "Apply Checklist to Listing",
            onSave = { updated ->
                pendingTitlePrep = updated
                firstTimeMsoEnabled = true
                showMsoChecklistSheet = false
            },
            onDismiss = { showMsoChecklistSheet = false }
        )
    }
}

@Composable
private fun ChipSelectorSection(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}
