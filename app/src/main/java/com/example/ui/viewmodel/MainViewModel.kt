package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.CarSortOption
import com.example.data.model.CityPreset
import com.example.data.model.ClosingRoom
import com.example.data.model.Conversation
import com.example.data.model.DeliveryMethod
import com.example.data.model.FavoriteListing
import com.example.data.model.GigAgreementDraft
import com.example.data.model.HistoryEntry
import com.example.data.model.InsuranceSummaryDocumentCodec
import com.example.data.model.LocationFilterState
import com.example.data.model.FirestorePage
import com.example.data.model.MarketplaceConstants
import com.example.data.model.RecentSearch
import com.example.data.model.RegistrationFeeBreakdown
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.SavedSearch
import com.example.data.model.ScamRiskAssessment
import com.example.data.model.SellerRatingSummary
import com.example.data.model.SellerReview
import com.example.data.model.SellerVerificationUiState
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsurancePass
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VehicleSaleConfirmation
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.data.remote.SellerVerificationService
import com.example.data.remote.VehicleHistoryService
import com.example.data.remote.VehicleHistoryUiState
import com.example.data.remote.VinLookupService
import com.example.data.remote.VinLookupUiState
import com.example.data.model.AuctionAttendee
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionProxyBid
import com.example.data.model.AuctionProxyEngine
import com.example.data.model.AuctionStatus
import com.example.data.model.AuctionType
import com.example.data.model.ClosingRoomStatus
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleBid
import com.example.data.model.AchExceptionItem
import com.example.data.model.DueAtPickupDeferralRequest
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.FlexiblePaymentSubmission
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeaseEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeaseStatusAlert
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.OutStateImportPrep
import com.example.data.model.PaperMailPreferences
import com.example.data.model.SellerTitlePrep
import com.example.data.model.DriveSureInspection
import com.example.data.model.DriveSureInspectionEngine
import com.example.data.model.InspectionChecklistItem
import com.example.data.model.InspectionPhoto
import com.example.data.model.ListingDailyViewEvent
import com.example.data.model.ListingPerformanceEngine
import com.example.data.model.ListingSaveEvent
import com.example.data.model.PerformanceTimeRange
import com.example.data.model.SellerPerformanceDashboardData
import com.example.data.model.DealDeskClosingHandoffEngine
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealDeskStatus
import com.example.data.model.DealOfferDraftInput
import com.example.data.model.BulkPriceAdjustmentMode
import com.example.data.model.BulkVehicleDraftRow
import com.example.data.model.DealershipDirectoryEngine
import com.example.data.model.DealershipProfile
import com.example.data.model.DealershipWithStats
import com.example.data.model.EditableGallerySlot
import com.example.data.model.FavoritePriceStatus
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.ListingPhotoSlot
import com.example.data.model.ListingShareHelper
import com.example.data.model.PlacesDealerSpot
import com.example.data.model.SavedPriceDropEngine
import com.example.data.model.TestDriveAppointment
import com.example.data.model.TestDriveEngine
import com.example.data.model.UnreadConversationEngine
import com.example.data.repository.AuctionRepository
import com.example.data.repository.ClosingRoomRepository
import com.example.data.repository.DealDeskRepository
import com.example.data.repository.DealershipRepository
import com.example.data.repository.DriveSureInspectionRepository
import com.example.data.repository.GigLeaseApplicationRepository
import com.example.data.repository.GooglePlacesRepository
import com.example.data.repository.ListingPerformanceRepository
import com.example.data.repository.ListingRepository
import com.example.data.repository.MarketplaceLocalPrefsStore
import com.example.data.repository.MessagingRepository
import com.example.data.repository.OutStateImportPrepRepository
import com.example.data.repository.PlacesDealerSearchResult
import com.example.data.repository.ProfileRepository
import com.example.data.repository.ReviewRepository
import com.example.data.repository.SaleConfirmationRepository
import com.example.data.repository.SellerTitlePrepRepository
import com.example.data.repository.SupportRepository
import com.example.data.repository.TestDriveRepository
import com.example.data.repository.TransitInsuranceRepository
import com.example.data.repository.VehicleHistoryCacheStore
import com.example.data.repository.VideoCallRepository
import com.example.data.remote.VinValidator
import com.example.location.GeoUtils
import com.example.location.LocationTracker
import com.example.notifications.LocalNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.util.Locale

data class ListingWithDistance(
    val listing: CarListing,
    val distanceMiles: Double
)

sealed interface TrueCostSaveState {
    data object Idle : TrueCostSaveState
    data object Saving : TrueCostSaveState
    data class Saved(val message: String) : TrueCostSaveState
    data class Error(val message: String) : TrueCostSaveState
}

sealed interface PlacesDealerSearchUiState {
    data object Idle : PlacesDealerSearchUiState
    data object Loading : PlacesDealerSearchUiState
    data class Success(val spots: List<PlacesDealerSpot>) : PlacesDealerSearchUiState
    data class KeyNotConfigured(val message: String) : PlacesDealerSearchUiState
    data class Error(val message: String) : PlacesDealerSearchUiState
}

data class ExploreFilterState(
    val keyword: String = "",
    val bodyType: String = "All",
    val transmission: String = "All",
    val drivetrain: String = "All",
    val fuelType: String = "All",
    val color: String = "All",
    val paymentMethod: String = "All",
    val minPrice: Long = 0L,
    val maxPrice: Long = 150000L,
    val maxMileage: Long = 200000L,
    val minMpg: Int = 0,
    val onlyGigZeroDown: Boolean = false,
    val gigPlatformFilter: String = "All",
    val onlyVerifiedSellers: Boolean = false,
    val onlyDealers: Boolean = false,
    val targetMonthlyBudgetUsd: Long? = null,
    val sortOption: CarSortOption = CarSortOption.NEAREST
) {
    fun activeAdvancedFilterCount(): Int {
        var count = 0
        if (transmission != "All") count++
        if (drivetrain != "All") count++
        if (fuelType != "All") count++
        if (color != "All") count++
        if (paymentMethod != "All") count++
        if (minPrice > 0L) count++
        if (maxPrice < 150000L) count++
        if (maxMileage < 200000L) count++
        if (minMpg > 0) count++
        if (onlyGigZeroDown) count++
        if (gigPlatformFilter != "All") count++
        if (onlyVerifiedSellers) count++
        if (onlyDealers) count++
        return count
    }

    fun hasAnyFilter(): Boolean =
        keyword.isNotBlank() || bodyType != "All" || activeAdvancedFilterCount() > 0
}

internal fun matchesExploreKeyword(car: CarListing, keyword: String): Boolean {
    val terms = keyword
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true

    val searchableText = listOf(
        car.title,
        car.make,
        car.model,
        car.year.toString(),
        car.city,
        car.bodyType,
        car.fuelType,
        car.transmission,
        car.drivetrain,
        car.color,
        car.description,
        car.vin
    ).joinToString(" ") { it.orEmpty() }
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")

    return terms.all { term -> searchableText.contains(term) }
}

internal fun matchesExploreFilters(
    car: CarListing,
    distanceMiles: Double,
    loc: LocationFilterState,
    filter: ExploreFilterState,
    verifiedSellerIds: Set<String> = emptySet()
): Boolean {
    val matchesRadius = !loc.limitByRadius || distanceMiles <= loc.radiusMiles.toDouble()
    val matchesBody = filter.bodyType == "All" ||
        car.bodyType.equals(filter.bodyType, ignoreCase = true) ||
        (filter.bodyType == "EV" && car.fuelType.equals("Electric", ignoreCase = true))
    val matchesTransmission = filter.transmission == "All" ||
        car.transmission.equals(filter.transmission, ignoreCase = true)
    val matchesDrivetrain = filter.drivetrain == "All" ||
        car.drivetrain?.equals(filter.drivetrain, ignoreCase = true) == true
    val matchesFuel = filter.fuelType == "All" ||
        car.fuelType.equals(filter.fuelType, ignoreCase = true)
    val matchesColor = filter.color == "All" ||
        car.color?.equals(filter.color, ignoreCase = true) == true
    val matchesPayment = filter.paymentMethod == "All" ||
        car.effectivePaymentMethods().any { it.equals(filter.paymentMethod, ignoreCase = true) }
    val matchesPrice = car.price in filter.minPrice..filter.maxPrice
    val matchesMileage = filter.maxMileage >= 200000L || car.mileage <= filter.maxMileage
    val effectiveMpg = car.mpgCombined ?: if (car.fuelType.equals("Electric", ignoreCase = true)) 110L else null
    val matchesMpg = filter.minMpg <= 0 || (effectiveMpg != null && effectiveMpg >= filter.minMpg.toLong())
    val matchesGigZeroDown = !filter.onlyGigZeroDown || car.isGigZeroDownReady()
    val matchesGigPlatform = filter.gigPlatformFilter == "All" ||
        car.effectiveGigPlatforms().any { it.equals(filter.gigPlatformFilter, ignoreCase = true) }
    val matchesVerified = !filter.onlyVerifiedSellers ||
        car.sellerVerified ||
        verifiedSellerIds.contains(car.sellerId)
    val matchesDealer = !filter.onlyDealers || car.isDealerListing()
    val matchesKeyword = matchesExploreKeyword(car, filter.keyword)
    return matchesRadius &&
        matchesBody &&
        matchesTransmission &&
        matchesDrivetrain &&
        matchesFuel &&
        matchesColor &&
        matchesPayment &&
        matchesPrice &&
        matchesMileage &&
        matchesMpg &&
        matchesGigZeroDown &&
        matchesGigPlatform &&
        matchesVerified &&
        matchesDealer &&
        matchesKeyword
}

class MainViewModel(
    private val listingRepository: ListingRepository,
    private val profileRepository: ProfileRepository,
    private val messagingRepository: MessagingRepository,
    private val reviewRepository: ReviewRepository,
    private val locationTracker: LocationTracker,
    private val notificationHelper: LocalNotificationHelper,
    val currentUserId: String,
    private val vinLookupService: VinLookupService = VinLookupService(),
    vehicleHistoryService: VehicleHistoryService = VehicleHistoryService(),
    private val sellerVerificationService: SellerVerificationService = SellerVerificationService(),
    private val videoCallRepository: VideoCallRepository? = null,
    private val transitInsuranceRepository: TransitInsuranceRepository? = null,
    private val saleConfirmationRepository: SaleConfirmationRepository? = null,
    private val auctionRepository: AuctionRepository = AuctionRepository(),
    private val sellerTitlePrepRepository: SellerTitlePrepRepository? = null,
    private val outStateImportPrepRepository: OutStateImportPrepRepository? = null,
    private val closingRoomRepository: ClosingRoomRepository? = null,
    private val gigLeaseApplicationRepository: GigLeaseApplicationRepository? = null,
    private val inspectionRepository: DriveSureInspectionRepository? = null,
    private val listingPerformanceRepository: ListingPerformanceRepository? = null,
    private val dealDeskRepository: DealDeskRepository? = null,
    private val supportRepository: SupportRepository? = null,
    private val localPrefsStore: MarketplaceLocalPrefsStore? = null,
    private val vehicleHistoryCacheStore: VehicleHistoryCacheStore? = null,
    private val dealershipRepository: DealershipRepository? = null,
    private val placesRepository: GooglePlacesRepository = GooglePlacesRepository(),
    private val testDriveRepository: TestDriveRepository? = null
) : ViewModel() {

    private val vehicleHistoryService: VehicleHistoryService =
        if (vehicleHistoryCacheStore != null && vehicleHistoryService.cacheStore == null) {
            vehicleHistoryService.withCacheStore(vehicleHistoryCacheStore)
        } else {
            vehicleHistoryService
        }

    private val _locationFilter = MutableStateFlow(LocationFilterState())
    val locationFilter: StateFlow<LocationFilterState> = _locationFilter.asStateFlow()

    private val _exploreFilter = MutableStateFlow(ExploreFilterState())
    val exploreFilter: StateFlow<ExploreFilterState> = _exploreFilter.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _vinLookupState = MutableStateFlow<VinLookupUiState>(VinLookupUiState.Idle)
    val vinLookupState: StateFlow<VinLookupUiState> = _vinLookupState.asStateFlow()

    private val _vehicleHistoryState = MutableStateFlow<VehicleHistoryUiState>(VehicleHistoryUiState.Idle)
    val vehicleHistoryState: StateFlow<VehicleHistoryUiState> = _vehicleHistoryState.asStateFlow()

    private val _sellerVerificationState = MutableStateFlow<SellerVerificationUiState>(SellerVerificationUiState.Idle)
    val sellerVerificationState: StateFlow<SellerVerificationUiState> = _sellerVerificationState.asStateFlow()

    private val _transitActionBusy = MutableStateFlow(false)
    val transitActionBusy: StateFlow<Boolean> = _transitActionBusy.asStateFlow()

    private val _saleActionBusy = MutableStateFlow(false)
    val saleActionBusy: StateFlow<Boolean> = _saleActionBusy.asStateFlow()

    private val _titlePrepBusy = MutableStateFlow(false)
    val titlePrepBusy: StateFlow<Boolean> = _titlePrepBusy.asStateFlow()

    private val _closingRoomBusy = MutableStateFlow(false)
    val closingRoomBusy: StateFlow<Boolean> = _closingRoomBusy.asStateFlow()

    private val _compareListingIds = MutableStateFlow<List<String>>(emptyList())
    val compareListingIds: StateFlow<List<String>> = _compareListingIds.asStateFlow()

    private val _optimisticTitlePreps = MutableStateFlow<Map<String, SellerTitlePrep>>(emptyMap())

    private val _registrationDrafts = MutableStateFlow<Map<String, RegistrationPrepDraft>>(emptyMap())
    val registrationDrafts: StateFlow<Map<String, RegistrationPrepDraft>> = _registrationDrafts.asStateFlow()

    private val _backupProtectionDrafts = MutableStateFlow<Map<String, BackupProtectionDraft>>(emptyMap())
    val backupProtectionDrafts: StateFlow<Map<String, BackupProtectionDraft>> = _backupProtectionDrafts.asStateFlow()

    private val _gigWorkDrafts = MutableStateFlow<Map<String, GigAgreementDraft>>(emptyMap())
    val gigWorkDrafts: StateFlow<Map<String, GigAgreementDraft>> = _gigWorkDrafts.asStateFlow()

    private val _readConversationTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val readConversationTimestamps: StateFlow<Map<String, Long>> =
        _readConversationTimestamps.asStateFlow()

    private val _savedBaselinePrices = MutableStateFlow<Map<String, Long>>(emptyMap())

    private val _reportedListings = MutableStateFlow<Map<String, String>>(emptyMap())
    val reportedListings: StateFlow<Map<String, String>> = _reportedListings.asStateFlow()

    private val _reportActionBusy = MutableStateFlow(false)
    val reportActionBusy: StateFlow<Boolean> = _reportActionBusy.asStateFlow()

    val auctions: StateFlow<List<VehicleAuction>> = auctionRepository.auctions
        .catch { error ->
            unwrapFirestoreError(error, "auctions")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myProxyBids: StateFlow<Map<String, AuctionProxyBid>> = auctionRepository.observeMyProxyBids(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "myProxyBids")
            emit(emptyMap())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private val dispatchedAutoProxyKeys = mutableSetOf<String>()

    private val _selectedAuctionId = MutableStateFlow<String?>(null)
    val selectedAuctionId: StateFlow<String?> = _selectedAuctionId.asStateFlow()

    val selectedAuction: StateFlow<VehicleAuction?> = combine(auctions, _selectedAuctionId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private var locationJob: Job? = null
    private var vinLookupJob: Job? = null
    private var historyLookupJob: Job? = null
    private var verificationJob: Job? = null
    private var hasSeededInitialMessages = false
    private var hasSeededInitialListings = false
    private val seenConversationTimestamps = mutableMapOf<String, Long>()
    private val seenListingIds = mutableSetOf<String>()

    private inner class PaginatedCollectionState<T>(
        private val key: (T) -> String,
        page1Source: Flow<FirestorePage<T>>,
        fallbackError: String,
        private val loadNextPage: suspend (DocumentSnapshot) -> Result<FirestorePage<T>>,
        private val failureMessage: String
    ) {
        private val _extraItems = MutableStateFlow<List<T>>(emptyList())
        private val _extraCursor = MutableStateFlow<DocumentSnapshot?>(null)
        private val _extraHasMore = MutableStateFlow<Boolean?>(null)
        private val _isLoadingMore = MutableStateFlow(false)
        private val _retryTick = MutableStateFlow(0)

        @OptIn(ExperimentalCoroutinesApi::class)
        val page1State: StateFlow<UiState<FirestorePage<T>>> = _retryTick
            .flatMapLatest { page1Source }
            .toUiState(fallbackError)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

        fun retry() {
            resetExtra()
            _retryTick.update { it + 1 }
        }

        val itemsState: StateFlow<UiState<List<T>>> = combine(page1State, _extraItems) { p1, extra ->
            when (p1) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> p1
                is UiState.Success -> UiState.Success((p1.data.items + extra).distinctBy(key))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

        val hasMore: StateFlow<Boolean> = combine(page1State, _extraHasMore) { p1, extraHasMore ->
            when (p1) {
                is UiState.Success -> {
                    val hasMoreFlag = extraHasMore ?: p1.data.hasMore
                    hasMoreFlag && (_extraCursor.value != null || p1.data.lastVisible != null)
                }
                else -> false
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

        val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

        fun resetExtra() {
            _extraItems.value = emptyList()
            _extraCursor.value = null
            _extraHasMore.value = null
            _isLoadingMore.value = false
        }

        fun loadMore() {
            if (_isLoadingMore.value || !hasMore.value) return
            val cursor = _extraCursor.value
                ?: (page1State.value as? UiState.Success)?.data?.lastVisible
                ?: return
            _isLoadingMore.value = true
            viewModelScope.launch {
                loadNextPage(cursor).onSuccess { nextPage ->
                    _extraItems.value = (_extraItems.value + nextPage.items).distinctBy(key)
                    _extraCursor.value = nextPage.lastVisible
                    _extraHasMore.value = nextPage.hasMore
                }.onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: failureMessage
                }
                _isLoadingMore.value = false
            }
        }
    }

    fun deferGigLeaseDueAtPickup(
        application: GigLeaseApplication,
        request: DueAtPickupDeferralRequest
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            _actionMessage.value = "Due-at-pickup storage is unavailable right now."
            return
        }
        val appId = application.effectiveId()
        if (appId.isBlank()) return
        val outcomeResult = GigLeaseBillingEngine.applyDueAtPickupDeferral(application, request)
        outcomeResult.onFailure { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not defer due-at-pickup balance."
            return
        }
        val outcome = outcomeResult.getOrThrow()
        viewModelScope.launch {
            repo.saveDueAtPickupDeferral(appId, outcome)
                .onSuccess { saved ->
                    _actionMessage.value = if (saved.deferredAmountUsd > 0L) {
                        "Due-at-pickup rollover confirmed: \$${saved.deferredAmountUsd} deferred to first bill (due ${saved.firstDueDateIso})."
                    } else {
                        "Due-at-pickup paid in full: \$${saved.paidTodayUsd} recorded."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to save due-at-pickup rollover."
                }
        }
    }

    val userProfile: StateFlow<UserProfile?> = profileRepository.observeProfile(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "observeProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _trueCostPrefsRetry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val trueCostPrefsState: StateFlow<UiState<TrueCostAssumptions?>> = _trueCostPrefsRetry
        .flatMapLatest {
            profileRepository.observeTrueCostAssumptions(currentUserId)
                .map<TrueCostAssumptions?, UiState<TrueCostAssumptions?>> { UiState.Success(it) }
                .catch { error ->
                    val cause = unwrapFirestoreError(error, "observeTrueCostAssumptions")
                    val msg = cause.localizedMessage.orEmpty()
                        .ifBlank { "Could not load saved cost assumptions." }
                    emit(UiState.Error(msg))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _trueCostSaveState = MutableStateFlow<TrueCostSaveState>(TrueCostSaveState.Idle)
    val trueCostSaveState: StateFlow<TrueCostSaveState> = _trueCostSaveState.asStateFlow()

    fun retryTrueCostAssumptions() {
        _trueCostPrefsRetry.update { it + 1 }
    }

    fun clearTrueCostSaveState() {
        _trueCostSaveState.value = TrueCostSaveState.Idle
    }

    fun saveTrueCostAssumptions(assumptions: TrueCostAssumptions) {
        viewModelScope.launch {
            _trueCostSaveState.value = TrueCostSaveState.Saving
            val result = profileRepository.saveTrueCostAssumptions(currentUserId, assumptions)
            result.onSuccess {
                _trueCostSaveState.value = TrueCostSaveState.Saved("Saved assumptions to your profile")
                _actionMessage.value = "Saved True-Cost assumptions"
            }.onFailure { err ->
                val msg = err.localizedMessage.orEmpty()
                    .ifBlank { "Could not save assumptions. Please try again." }
                _trueCostSaveState.value = TrueCostSaveState.Error(msg)
                _actionMessage.value = msg
            }
        }
    }

    fun resetSavedTrueCostAssumptions() {
        viewModelScope.launch {
            _trueCostSaveState.value = TrueCostSaveState.Saving
            val result = profileRepository.resetTrueCostAssumptions(currentUserId)
            result.onSuccess {
                _trueCostSaveState.value = TrueCostSaveState.Saved("Cleared saved assumptions")
                _actionMessage.value = "Reset saved True-Cost assumptions"
            }.onFailure { err ->
                val msg = err.localizedMessage.orEmpty()
                    .ifBlank { "Could not clear saved assumptions. Please try again." }
                _trueCostSaveState.value = TrueCostSaveState.Error(msg)
                _actionMessage.value = msg
            }
        }
    }

    private val activeListingsPaginator = PaginatedCollectionState(
        key = { it.id },
        page1Source = listingRepository.observeActiveListingsPage(currentUserId),
        fallbackError = "Failed to load local car listings",
        loadNextPage = { cursor -> listingRepository.loadMoreActiveListings(cursor) },
        failureMessage = "Failed to load more listings"
    )
    val activeListingsState: StateFlow<UiState<List<CarListing>>> = activeListingsPaginator.itemsState
    val hasMoreActiveListings: StateFlow<Boolean> = activeListingsPaginator.hasMore
    val isLoadingMoreActiveListings: StateFlow<Boolean> = activeListingsPaginator.isLoadingMore
    fun loadMoreActiveListings() = activeListingsPaginator.loadMore()
    fun retryActiveListings() = activeListingsPaginator.retry()

    private val myListingsPaginator = PaginatedCollectionState(
        key = { it.id },
        page1Source = listingRepository.observeMyListingsPage(currentUserId),
        fallbackError = "Failed to load your listings",
        loadNextPage = { cursor -> listingRepository.loadMoreMyListings(currentUserId, cursor) },
        failureMessage = "Failed to load more of your listings"
    )
    val myListingsState: StateFlow<UiState<List<CarListing>>> = myListingsPaginator.itemsState
    val hasMoreMyListings: StateFlow<Boolean> = myListingsPaginator.hasMore
    val isLoadingMoreMyListings: StateFlow<Boolean> = myListingsPaginator.isLoadingMore
    fun loadMoreMyListings() = myListingsPaginator.loadMore()

    private val favoritesPaginator = PaginatedCollectionState(
        key = { it.listingId },
        page1Source = profileRepository.observeFavoritesPage(currentUserId),
        fallbackError = "Failed to load favorites",
        loadNextPage = { cursor -> profileRepository.loadMoreFavorites(currentUserId, cursor) },
        failureMessage = "Failed to load more saved cars"
    )
    val favoritesState: StateFlow<UiState<List<FavoriteListing>>> = favoritesPaginator.itemsState
    val hasMoreFavorites: StateFlow<Boolean> = favoritesPaginator.hasMore
    val isLoadingMoreFavorites: StateFlow<Boolean> = favoritesPaginator.isLoadingMore
    fun loadMoreFavorites() = favoritesPaginator.loadMore()
    fun retryFavorites() = favoritesPaginator.retry()

    private val historyPaginator = PaginatedCollectionState(
        key = { it.listingId },
        page1Source = profileRepository.observeHistoryPage(currentUserId),
        fallbackError = "Failed to load browsing history",
        loadNextPage = { cursor -> profileRepository.loadMoreHistory(currentUserId, cursor) },
        failureMessage = "Failed to load more history"
    )
    val historyState: StateFlow<UiState<List<HistoryEntry>>> = historyPaginator.itemsState
    val hasMoreHistory: StateFlow<Boolean> = historyPaginator.hasMore
    val isLoadingMoreHistory: StateFlow<Boolean> = historyPaginator.isLoadingMore
    fun loadMoreHistory() = historyPaginator.loadMore()
    fun retryHistory() = historyPaginator.retry()

    private val _savedSearchesRetry = MutableStateFlow(0)
    @OptIn(ExperimentalCoroutinesApi::class)
    val savedSearchesState: StateFlow<UiState<List<SavedSearch>>> = _savedSearchesRetry
        .flatMapLatest { profileRepository.observeSavedSearches(currentUserId) }
        .toUiState("Failed to load saved searches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    fun retrySavedSearches() { _savedSearchesRetry.update { it + 1 } }

    val recentSearchesState: StateFlow<UiState<List<RecentSearch>>> =
        profileRepository.observeRecentSearches(currentUserId)
            .toUiState("Failed to load recent searches")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val conversationsPaginator = PaginatedCollectionState(
        key = { it.id },
        page1Source = messagingRepository.observeConversationsPage(currentUserId),
        fallbackError = "Failed to load messages",
        loadNextPage = { cursor -> messagingRepository.loadMoreConversations(currentUserId, cursor) },
        failureMessage = "Failed to load more conversations"
    )
    val conversationsState: StateFlow<UiState<List<Conversation>>> = conversationsPaginator.itemsState
    val hasMoreConversations: StateFlow<Boolean> = conversationsPaginator.hasMore
    val isLoadingMoreConversations: StateFlow<Boolean> = conversationsPaginator.isLoadingMore
    val unreadConversationCount: StateFlow<Int> = combine(
        conversationsState,
        _readConversationTimestamps
    ) { state, readMap ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        UnreadConversationEngine.unreadCount(list, currentUserId, readMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val favoritePriceStatuses: StateFlow<Map<String, FavoritePriceStatus>> = combine(
        favoritesState,
        activeListingsState,
        _savedBaselinePrices
    ) { favsState, activeState, baselineMap ->
        val favs = (favsState as? UiState.Success)?.data.orEmpty()
        val active = (activeState as? UiState.Success)?.data.orEmpty()
        SavedPriceDropEngine.evaluate(favs, active, baselineMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun loadMoreConversations() = conversationsPaginator.loadMore()
    fun retryConversations() = conversationsPaginator.retry()

    fun refreshAllPausedStreams() {
        retryActiveListings()
        myListingsPaginator.retry()
        retryFavorites()
        retryHistory()
        retrySavedSearches()
        retryConversations()
        retryListingPerformance()
        retryGigLeaseApplications()
        retryDealerships()
    }

    private val mySellerReviewsPaginator = PaginatedCollectionState(
        key = { it.id },
        page1Source = reviewRepository.observeSellerReviewsPage(currentUserId, currentUserId),
        fallbackError = "Failed to load your seller reviews",
        loadNextPage = { cursor -> reviewRepository.loadMoreSellerReviews(currentUserId, cursor) },
        failureMessage = "Failed to load more reviews"
    )
    val mySellerReviewsState: StateFlow<UiState<List<SellerReview>>> = mySellerReviewsPaginator.itemsState
    val hasMoreMySellerReviews: StateFlow<Boolean> = mySellerReviewsPaginator.hasMore
    val isLoadingMoreMySellerReviews: StateFlow<Boolean> = mySellerReviewsPaginator.isLoadingMore
    fun loadMoreMySellerReviews() = mySellerReviewsPaginator.loadMore()

    private val _observedSellerId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sellerReviewsPaginator = PaginatedCollectionState(
        key = { it.id },
        page1Source = _observedSellerId.flatMapLatest { sellerId ->
            if (sellerId.isNullOrBlank()) {
                flowOf(FirestorePage(emptyList(), lastVisible = null, hasMore = false))
            } else {
                reviewRepository.observeSellerReviewsPage(sellerId, currentUserId)
            }
        },
        fallbackError = "Failed to load seller reviews",
        loadNextPage = { cursor ->
            val sellerId = _observedSellerId.value
            if (sellerId.isNullOrBlank()) {
                Result.success(FirestorePage(emptyList()))
            } else {
                reviewRepository.loadMoreSellerReviews(sellerId, cursor)
            }
        },
        failureMessage = "Failed to load more seller reviews"
    )
    val sellerReviewsState: StateFlow<UiState<List<SellerReview>>> = sellerReviewsPaginator.itemsState
    val hasMoreSellerReviews: StateFlow<Boolean> = sellerReviewsPaginator.hasMore
    val isLoadingMoreSellerReviews: StateFlow<Boolean> = sellerReviewsPaginator.isLoadingMore
    fun loadMoreSellerReviews() = sellerReviewsPaginator.loadMore()

    fun observeSellerReviewsFor(sellerId: String) {
        if (sellerId.isBlank() || _observedSellerId.value == sellerId) return
        sellerReviewsPaginator.resetExtra()
        _observedSellerId.value = sellerId
    }

    val incomingCalls: StateFlow<List<VideoCallSession>> =
        (videoCallRepository?.observeIncomingCalls(currentUserId) ?: flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _dealershipsRetry = MutableStateFlow(0)
    private val _dealershipSaveBusy = MutableStateFlow(false)
    val dealershipSaveBusy: StateFlow<Boolean> = _dealershipSaveBusy.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val dealershipsState: StateFlow<UiState<List<DealershipProfile>>> = _dealershipsRetry
        .flatMapLatest {
            (dealershipRepository?.observeActiveDealerships(currentUserId) ?: flowOf(emptyList()))
                .toUiState("Failed to load verified dealerships")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myDealership: StateFlow<DealershipProfile?> =
        (dealershipRepository?.observeMyDealership(currentUserId) ?: flowOf(null))
            .catch { error ->
                unwrapFirestoreError(error, "observeMyDealership")
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun retryDealerships() {
        _dealershipsRetry.update { it + 1 }
    }

    private val _bulkActionBusy = MutableStateFlow(false)
    val bulkActionBusy: StateFlow<Boolean> = _bulkActionBusy.asStateFlow()

    private val _testDriveActionBusy = MutableStateFlow(false)
    val testDriveActionBusy: StateFlow<Boolean> = _testDriveActionBusy.asStateFlow()

    val testDriveAppointmentsState: StateFlow<UiState<List<TestDriveAppointment>>> =
        (testDriveRepository?.observeMyAppointments(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load test-drive appointments")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val testDriveAppointments: StateFlow<List<TestDriveAppointment>> = testDriveAppointmentsState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _listingGalleriesCache = MutableStateFlow<Map<String, List<ListingPhotoSlot>>>(emptyMap())
    val listingGalleriesCache: StateFlow<Map<String, List<ListingPhotoSlot>>> =
        _listingGalleriesCache.asStateFlow()

    private val _dealerDirectoryQuery = MutableStateFlow("")
    val dealerDirectoryQuery: StateFlow<String> = _dealerDirectoryQuery.asStateFlow()

    private val _dealerVerifiedOnly = MutableStateFlow(false)
    val dealerVerifiedOnly: StateFlow<Boolean> = _dealerVerifiedOnly.asStateFlow()

    private val _dealerWarrantyOnly = MutableStateFlow(false)
    val dealerWarrantyOnly: StateFlow<Boolean> = _dealerWarrantyOnly.asStateFlow()

    private val _placesDealersState = MutableStateFlow<PlacesDealerSearchUiState>(PlacesDealerSearchUiState.Idle)
    val placesDealersState: StateFlow<PlacesDealerSearchUiState> = _placesDealersState.asStateFlow()
    private var placesDealerJob: Job? = null

    val verifiedSellerIds: StateFlow<Set<String>> = combine(
        userProfile,
        activeListingsState,
        myListingsState
    ) { profile, activeUi, myUi ->
        buildSet {
            if (profile?.verifiedSeller == true) add(currentUserId)
            (activeUi as? UiState.Success)?.data.orEmpty().forEach {
                if (it.sellerVerified) add(it.sellerId)
            }
            (myUi as? UiState.Success)?.data.orEmpty().forEach {
                if (it.sellerVerified) add(it.sellerId)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val isCurrentUserVerified: StateFlow<Boolean> = combine(
        userProfile,
        verifiedSellerIds
    ) { profile, verifiedIds ->
        profile?.verifiedSeller == true || verifiedIds.contains(currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val transitPassesState: StateFlow<UiState<List<TransitInsurancePass>>> =
        (transitInsuranceRepository?.observeMyTransitPasses(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load temporary transit passes")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val saleConfirmationsState: StateFlow<UiState<List<VehicleSaleConfirmation>>> =
        (saleConfirmationRepository?.observeMySaleConfirmations(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load sale confirmations")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sellerTitlePrepsState: StateFlow<UiState<List<SellerTitlePrep>>> = combine(
        (sellerTitlePrepRepository?.observeSellerTitlePreps(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load first-time title checklists"),
        _optimisticTitlePreps
    ) { baseState, overrides ->
        when (baseState) {
            is UiState.Success -> {
                if (overrides.isEmpty()) {
                    baseState
                } else {
                    val merged = baseState.data.map { prep ->
                        overrides[prep.effectivePrepId()] ?: prep
                    }
                    val existingKeys = merged.map { it.effectivePrepId() }.toSet()
                    val extras = overrides.filterKeys { it !in existingKeys }.values.toList()
                    UiState.Success(extras + merged)
                }
            }
            else -> baseState
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sellerTitlePreps: StateFlow<List<SellerTitlePrep>> = sellerTitlePrepsState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val outStateImportPrepsState: StateFlow<UiState<List<OutStateImportPrep>>> =
        (outStateImportPrepRepository?.observeOutStateImportPreps(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load out-of-state & import checklists")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val closingRoomsState: StateFlow<UiState<List<ClosingRoom>>> =
        (closingRoomRepository?.observeMyClosingRooms(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load synced closing rooms")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val closingRooms: StateFlow<List<ClosingRoom>> = closingRoomsState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _inspectionActionBusy = MutableStateFlow(false)
    val inspectionActionBusy: StateFlow<Boolean> = _inspectionActionBusy.asStateFlow()

    val inspectionsState: StateFlow<UiState<List<DriveSureInspection>>> =
        (inspectionRepository?.observeMyInspections(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load DriveSure inspections")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val inspections: StateFlow<List<DriveSureInspection>> = inspectionsState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _dealDeskActionBusy = MutableStateFlow(false)
    val dealDeskActionBusy: StateFlow<Boolean> = _dealDeskActionBusy.asStateFlow()

    val dealDesksState: StateFlow<UiState<List<DealDeskNegotiation>>> =
        (dealDeskRepository?.observeMyDealDesks(currentUserId) ?: flowOf(emptyList()))
            .toUiState("Failed to load Deal Desk offers")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val dealDesks: StateFlow<List<DealDeskNegotiation>> = dealDesksState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _performanceTimeRange = MutableStateFlow(PerformanceTimeRange.SEVEN_DAYS)
    val performanceTimeRange: StateFlow<PerformanceTimeRange> = _performanceTimeRange.asStateFlow()

    private val _performanceRefreshTick = MutableStateFlow(0)

    fun selectPerformanceTimeRange(range: PerformanceTimeRange) {
        _performanceTimeRange.value = range
    }

    fun retryListingPerformance() {
        _performanceRefreshTick.update { it + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val listingPerformanceViewsState: StateFlow<UiState<List<ListingDailyViewEvent>>> =
        _performanceRefreshTick
            .flatMapLatest {
                (listingPerformanceRepository?.observeSellerViews(currentUserId) ?: flowOf(emptyList()))
                    .toUiState("Failed to load listing views")
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val listingPerformanceSavesState: StateFlow<UiState<List<ListingSaveEvent>>> =
        _performanceRefreshTick
            .flatMapLatest {
                (listingPerformanceRepository?.observeSellerSaves(currentUserId) ?: flowOf(emptyList()))
                    .toUiState("Failed to load listing saves")
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val listingPerformanceDashboardState: StateFlow<UiState<SellerPerformanceDashboardData>> = combine(
        myListingsState,
        conversationsState,
        listingPerformanceViewsState,
        listingPerformanceSavesState,
        _performanceTimeRange,
        activeListingsState
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val myListingsUi = args[0] as UiState<List<CarListing>>
        @Suppress("UNCHECKED_CAST")
        val convsUi = args[1] as UiState<List<Conversation>>
        @Suppress("UNCHECKED_CAST")
        val viewsUi = args[2] as UiState<List<ListingDailyViewEvent>>
        @Suppress("UNCHECKED_CAST")
        val savesUi = args[3] as UiState<List<ListingSaveEvent>>
        val range = args[4] as PerformanceTimeRange
        @Suppress("UNCHECKED_CAST")
        val activeListingsUi = args[5] as UiState<List<CarListing>>
        val activeListings = (activeListingsUi as? UiState.Success)?.data.orEmpty()

        when {
            myListingsUi is UiState.Error -> UiState.Error(myListingsUi.message)
            viewsUi is UiState.Error -> UiState.Error(viewsUi.message)
            savesUi is UiState.Error -> UiState.Error(savesUi.message)
            convsUi is UiState.Error -> UiState.Error(convsUi.message)
            myListingsUi is UiState.Success &&
                viewsUi is UiState.Success &&
                savesUi is UiState.Success &&
                convsUi is UiState.Success -> {
                UiState.Success(
                    ListingPerformanceEngine.aggregateDashboard(
                        sellerId = currentUserId,
                        myListings = myListingsUi.data,
                        viewEvents = viewsUi.data,
                        saveEvents = savesUi.data,
                        conversations = convsUi.data,
                        timeRange = range,
                        allActiveListings = activeListings
                    )
                )
            }
            else -> UiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _gigLeaseRefreshTick = MutableStateFlow(0)
    private var lastObservedGigLeaseStatuses: Map<String, GigLeaseApplicationStatus>? = null

    private val _activeGigLeaseAlert = MutableStateFlow<GigLeaseStatusAlert?>(null)
    val activeGigLeaseAlert: StateFlow<GigLeaseStatusAlert?> = _activeGigLeaseAlert.asStateFlow()

    fun dismissGigLeaseAlert() {
        _activeGigLeaseAlert.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val gigLeaseApplicationsState: StateFlow<UiState<List<GigLeaseApplication>>> =
        _gigLeaseRefreshTick
            .flatMapLatest {
                (gigLeaseApplicationRepository?.observeMyApplications(currentUserId) ?: flowOf(emptyList()))
                    .map { apps ->
                        val transitions = GigLeasePickupPaymentEngine.detectStatusTransitions(
                            previousStatuses = lastObservedGigLeaseStatuses,
                            currentApplications = apps
                        )
                        lastObservedGigLeaseStatuses = apps
                            .filter { it.effectiveId().isNotBlank() }
                            .associate { it.effectiveId() to it.effectiveStatus() }
                        val latestAlert = transitions.firstOrNull()
                        if (latestAlert != null) {
                            _activeGigLeaseAlert.value = latestAlert
                            notificationHelper.notifyGigLeaseStatusChange(
                                applicationId = latestAlert.applicationId,
                                title = latestAlert.title,
                                body = latestAlert.body
                            )
                        }
                        apps
                    }
                    .toUiState("Failed to load Rent-to-Own applications")
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun retryGigLeaseApplications() {
        _gigLeaseRefreshTick.update { it + 1 }
    }

    val gigLeaseApplications: StateFlow<List<GigLeaseApplication>> = gigLeaseApplicationsState
        .map { (it as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _gigLeaseSaveState = MutableStateFlow<UiState<GigLeaseApplication>>(UiState.Loading)
    val gigLeaseSaveState: StateFlow<UiState<GigLeaseApplication>> = _gigLeaseSaveState.asStateFlow()

    fun resetGigLeaseSaveState() {
        _gigLeaseSaveState.value = UiState.Loading
    }

    fun duplicateGigLeaseAsDraft(source: GigLeaseApplication): GigLeaseApplication {
        return source.copy(
            id = "",
            applicationId = GigLeaseEngine.newApplicationId(),
            userId = currentUserId,
            status = GigLeaseApplicationStatus.DRAFT.key,
            reviewStage = "DRAFT",
            reviewerNote = null,
            mvrVerificationStatus = null,
            withdrawnAt = null,
            pickupChecklistIds = emptyList(),
            pickupScheduleNote = "",
            pickupSettlementConfirmed = false,
            leasePaymentLogs = emptyList(),
            carriedForwardShortfallUsd = 0L,
            lastShortfallNote = "",
            insufficientFundsDeclaredAtIso = "",
            achExceptionItems = emptyList(),
            bankInstitutionLabel = "",
            bankAccountLast4 = "",
            paperMailEnabled = false,
            paperMailTrackingRef = "",
            paperMailUpdatedIso = "",
            firstDueDateIso = "",
            createdAt = null,
            updatedAt = null
        )
    }

    fun createDraftGigLeaseApplication(
        listingId: String? = null,
        vehicleTitle: String = "",
        city: String = "",
        stateCode: String = ""
    ): GigLeaseApplication {
        val existing = if (!listingId.isNullOrBlank()) {
            gigLeaseApplications.value.firstOrNull {
                it.listingId == listingId && it.draftEditable()
            }
        } else {
            null
        }
        if (existing != null) return existing
        val normalizedState = GigLeaseEngine.normalizeStateCode(
            stateCode.ifBlank {
                JurisdictionRegistrationEngine.defaultDraftForListing(CarListing(city = city)).stateCode
            }
        )
        return GigLeaseApplication(
            id = "",
            applicationId = GigLeaseEngine.newApplicationId(),
            userId = currentUserId,
            listingId = listingId?.takeIf { it.isNotBlank() },
            vehicleTitle = vehicleTitle.trim().take(120),
            status = GigLeaseApplicationStatus.DRAFT.key,
            reviewStage = "DRAFT",
            city = city.trim().take(80),
            stateCode = normalizedState
        )
    }

    fun saveGigLeaseApplication(
        application: GigLeaseApplication,
        submitForReview: Boolean,
        onResult: (Result<GigLeaseApplication>) -> Unit = {}
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            val err = IllegalStateException("Rent-to-Own application storage is unavailable right now.")
            _gigLeaseSaveState.value = UiState.Error(err.message ?: "Storage unavailable")
            _actionMessage.value = err.message
            onResult(Result.failure(err))
            return
        }
        val targetStatus = if (submitForReview) {
            GigLeaseApplicationStatus.SUBMITTED.key
        } else {
            GigLeaseApplicationStatus.DRAFT.key
        }
        val staged = application.copy(
            userId = currentUserId,
            status = targetStatus,
            reviewStage = if (submitForReview) "SUBMITTED" else "DRAFT"
        )
        viewModelScope.launch {
            _gigLeaseSaveState.value = UiState.Loading
            val result = repo.saveApplication(staged)
            result.onSuccess { saved ->
                _gigLeaseSaveState.value = UiState.Success(saved)
                _actionMessage.value = if (submitForReview) {
                    "Rent-to-Own application submitted for MVR & fleet review."
                } else {
                    "Rent-to-Own draft saved."
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to save Rent-to-Own application."
                _gigLeaseSaveState.value = UiState.Error(msg)
                _actionMessage.value = msg
            }
            onResult(result)
        }
    }

    fun withdrawGigLeaseApplication(
        applicationId: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            val err = IllegalStateException("Rent-to-Own application storage is unavailable right now.")
            _actionMessage.value = err.message
            onResult(Result.failure(err))
            return
        }
        if (applicationId.isBlank()) return
        viewModelScope.launch {
            val result = repo.withdrawApplication(applicationId)
            _actionMessage.value = if (result.isSuccess) {
                "Application withdrawn from active review."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to withdraw application."
            }
            onResult(result)
        }
    }

    fun saveGigLeasePickupProgress(
        applicationId: String,
        completedChecklistIds: List<String>,
        pickupScheduleNote: String,
        pickupSettlementConfirmed: Boolean,
        silent: Boolean = false
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            _actionMessage.value = "Pickup checklist storage is unavailable right now."
            return
        }
        if (applicationId.isBlank()) return
        viewModelScope.launch {
            val result = repo.savePickupProgress(
                applicationId = applicationId,
                completedChecklistIds = completedChecklistIds,
                pickupScheduleNote = pickupScheduleNote,
                pickupSettlementConfirmed = pickupSettlementConfirmed
            )
            result.onSuccess {
                if (!silent) {
                    _actionMessage.value = "Pickup checklist saved."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save pickup checklist."
            }
        }
    }

    fun logGigLeasePayment(
        application: GigLeaseApplication,
        amountUsd: Long,
        daysCovered: Int,
        referenceNote: String,
        onResult: (Result<List<GigLeasePaymentLog>>) -> Unit = {}
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            val err = IllegalStateException("Payment tracking storage is unavailable right now.")
            _actionMessage.value = err.message
            onResult(Result.failure(err))
            return
        }
        val appId = application.effectiveId()
        if (appId.isBlank()) return
        val newEntry = GigLeasePickupPaymentEngine.sanitizePaymentLog(
            GigLeasePaymentLog(
                paymentId = GigLeasePickupPaymentEngine.newPaymentId(),
                amountUsd = amountUsd,
                daysCovered = daysCovered,
                paidDateIso = GigLeasePickupPaymentEngine.todayIsoDate(),
                referenceNote = referenceNote,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        val updatedLogs = listOf(newEntry) + application.leasePaymentLogs
        viewModelScope.launch {
            val result = repo.savePaymentLogs(appId, updatedLogs)
            result.onSuccess {
                _actionMessage.value = "Payment logged to your tracker."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to log payment."
            }
            onResult(result)
        }
    }

    fun removeGigLeasePayment(
        application: GigLeaseApplication,
        paymentId: String
    ) {
        val repo = gigLeaseApplicationRepository ?: return
        val appId = application.effectiveId()
        if (appId.isBlank() || paymentId.isBlank()) return
        val updatedLogs = application.leasePaymentLogs.filterNot { it.paymentId == paymentId }
        viewModelScope.launch {
            val result = repo.savePaymentLogs(appId, updatedLogs)
            _actionMessage.value = if (result.isSuccess) {
                "Payment entry removed."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to remove payment entry."
            }
        }
    }

    fun logFlexibleGigLeasePayment(
        application: GigLeaseApplication,
        submission: FlexiblePaymentSubmission
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            _actionMessage.value = "Payment tracking storage is unavailable right now."
            return
        }
        val appId = application.effectiveId()
        if (appId.isBlank()) return
        val outcomeResult = GigLeaseBillingEngine.applyFlexiblePayment(application, submission)
        outcomeResult.onFailure { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not log payment."
            return
        }
        val outcome = outcomeResult.getOrThrow()
        viewModelScope.launch {
            repo.saveFlexibleBillingPayment(appId, outcome)
                .onSuccess { saved ->
                    _actionMessage.value = if (saved.shortfallAddedUsd > 0L) {
                        "Shortfall \$${saved.shortfallAddedUsd} rolled to next due bill."
                    } else {
                        "Payment logged to your flexible billing ledger."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to save payment."
                }
        }
    }

    fun saveAchExceptionDecisions(
        application: GigLeaseApplication,
        items: List<AchExceptionItem>,
        carriedForwardShortfallUsd: Long,
        successMessage: String = "ACH cutoff decision saved."
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            _actionMessage.value = "ACH exception storage is unavailable right now."
            return
        }
        val appId = application.effectiveId()
        if (appId.isBlank()) return
        viewModelScope.launch {
            repo.saveAchExceptionDecisions(appId, items, carriedForwardShortfallUsd)
                .onSuccess { _actionMessage.value = successMessage }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to save ACH decision."
                }
        }
    }

    fun saveGigLeasePaperMail(
        application: GigLeaseApplication,
        preferences: PaperMailPreferences,
        successMessage: String = "Paper billing & legal mail preferences saved."
    ) {
        val repo = gigLeaseApplicationRepository ?: run {
            _actionMessage.value = "Paper mail preferences storage is unavailable right now."
            return
        }
        val appId = application.effectiveId()
        if (appId.isBlank()) return
        viewModelScope.launch {
            repo.savePaperMailPreferences(appId, preferences)
                .onSuccess { _actionMessage.value = successMessage }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to save mailing preferences."
                }
        }
    }

    fun deleteGigLeaseApplication(applicationId: String) {
        val repo = gigLeaseApplicationRepository ?: return
        if (applicationId.isBlank()) return
        viewModelScope.launch {
            val result = repo.deleteApplication(applicationId)
            _actionMessage.value = if (result.isSuccess) {
                "Draft application deleted."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to delete draft application."
            }
        }
    }

    fun saveClosingRoom(
        room: ClosingRoom,
        silent: Boolean = false,
        onSaved: ((ClosingRoom) -> Unit)? = null
    ) {
        val repo = closingRoomRepository ?: return
        viewModelScope.launch {
            if (!silent) _closingRoomBusy.value = true
            repo.saveClosingRoom(room)
                .onSuccess { saved ->
                    onSaved?.invoke(saved)
                    if (!silent) {
                        _actionMessage.value = "Closing room ${saved.roomCode} synced across buyer & seller."
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        _actionMessage.value = err.localizedMessage ?: "Could not sync closing room."
                    }
                }
            if (!silent) _closingRoomBusy.value = false
        }
    }

    fun deleteClosingRoom(roomId: String) {
        val repo = closingRoomRepository ?: return
        viewModelScope.launch {
            _closingRoomBusy.value = true
            repo.deleteClosingRoom(roomId)
                .onSuccess { _actionMessage.value = "Closing room removed." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not remove closing room." }
            _closingRoomBusy.value = false
        }
    }

    fun saveOutStateImportPrep(prep: OutStateImportPrep) {
        val repo = outStateImportPrepRepository ?: return
        viewModelScope.launch {
            _titlePrepBusy.value = true
            repo.savePrep(currentUserId, prep)
                .onSuccess { _actionMessage.value = "Out-of-state & import compliance saved!" }
                .onFailure { err -> _actionMessage.value = "Failed to save compliance: ${err.localizedMessage}" }
            _titlePrepBusy.value = false
        }
    }

    fun deleteOutStateImportPrep(prepId: String) {
        val repo = outStateImportPrepRepository ?: return
        viewModelScope.launch {
            _titlePrepBusy.value = true
            repo.deletePrep(currentUserId, prepId)
                .onSuccess { _actionMessage.value = "Compliance checklist removed" }
                .onFailure { err -> _actionMessage.value = "Failed to remove checklist: ${err.localizedMessage}" }
            _titlePrepBusy.value = false
        }
    }

    val sellerRatingsMap: StateFlow<Map<String, SellerRatingSummary>> = combine(
        activeListingsState,
        myListingsState,
        mySellerReviewsState,
        sellerReviewsState,
        _observedSellerId
    ) { activeUi, myUi, myReviewsUi, selectedReviewsUi, observedSellerId ->
        val result = mutableMapOf<String, SellerRatingSummary>()
        (activeUi as? UiState.Success)?.data.orEmpty().forEach { car ->
            car.sellerRatingSummary()?.let { summary ->
                result[car.sellerId] = summary
            }
        }
        (myUi as? UiState.Success)?.data.orEmpty().forEach { car ->
            car.sellerRatingSummary()?.let { summary ->
                result.putIfAbsent(car.sellerId, summary)
            }
        }
        val myReviews = (myReviewsUi as? UiState.Success)?.data.orEmpty()
        if (myReviews.isNotEmpty() && (!hasMoreMySellerReviews.value || !result.containsKey(currentUserId))) {
            result[currentUserId] = SellerRatingSummary(
                averageRating = myReviews.map { it.rating.toDouble() }.average(),
                reviewCount = myReviews.size
            )
        }
        val selectedReviews = (selectedReviewsUi as? UiState.Success)?.data.orEmpty()
        if (!observedSellerId.isNullOrBlank() && selectedReviews.isNotEmpty() &&
            (!hasMoreSellerReviews.value || !result.containsKey(observedSellerId))
        ) {
            result[observedSellerId] = SellerRatingSummary(
                averageRating = selectedReviews.map { it.rating.toDouble() }.average(),
                reviewCount = selectedReviews.size
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val favoriteIds: StateFlow<Set<String>> = favoritesState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data.map { it.listingId }.toSet()
                else -> emptySet()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val filteredListingsState: StateFlow<UiState<List<ListingWithDistance>>> = combine(
        activeListingsState,
        _locationFilter,
        _exploreFilter,
        verifiedSellerIds
    ) { listingsUi, loc, filter, verifiedIds ->
        when (listingsUi) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> listingsUi
            is UiState.Success -> {
                val items = listingsUi.data
                    .map { car ->
                        val dist = GeoUtils.distanceMiles(
                            loc.latitude,
                            loc.longitude,
                            car.latitude,
                            car.longitude
                        )
                        ListingWithDistance(car, dist)
                    }
                    .filter { (car, dist) ->
                        matchesExploreFilters(car, dist, loc, filter, verifiedIds)
                    }
                    .let { list ->
                        when (filter.sortOption) {
                            CarSortOption.NEAREST -> list.sortedBy { it.distanceMiles }
                            CarSortOption.PRICE_LOW -> list.sortedBy { it.listing.price }
                            CarSortOption.PRICE_HIGH -> list.sortedByDescending { it.listing.price }
                            CarSortOption.LOWEST_MILEAGE -> list.sortedBy { it.listing.mileage }
                            CarSortOption.NEWEST -> list.sortedByDescending {
                                it.listing.createdAt ?: Timestamp(0, 0)
                            }
                        }
                    }
                UiState.Success(items)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val dealerDirectoryFiltersFlow = combine(
        _dealerDirectoryQuery,
        _locationFilter,
        _dealerVerifiedOnly,
        _dealerWarrantyOnly
    ) { query, loc, verifiedOnly, warrantyOnly ->
        Triple(query, loc, verifiedOnly to warrantyOnly)
    }

    val filteredDealerships: StateFlow<UiState<List<DealershipWithStats>>> = combine(
        dealershipsState,
        activeListingsState,
        sellerRatingsMap,
        verifiedSellerIds,
        dealerDirectoryFiltersFlow
    ) { dealersUi, activeUi, ratingsMap, verifiedIds, filterTuple ->
        when (dealersUi) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> dealersUi
            is UiState.Success -> {
                val activeList = (activeUi as? UiState.Success)?.data.orEmpty()
                val (query, loc, flags) = filterTuple
                UiState.Success(
                    DealershipDirectoryEngine.filterAndRankDealerships(
                        dealerships = dealersUi.data,
                        activeListings = activeList,
                        sellerRatingsMap = ratingsMap,
                        verifiedSellerIds = verifiedIds,
                        searchQuery = query,
                        userLat = loc.latitude,
                        userLng = loc.longitude,
                        onlyVerified = flags.first,
                        onlyWithWarranty = flags.second
                    )
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        Firebase.auth.currentUser?.let { user ->
            viewModelScope.launch(Dispatchers.IO) {
                profileRepository.ensureProfile(user)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val store = localPrefsStore ?: return@launch
            val loadedReadTimestamps = store.loadReadConversationTimestamps(currentUserId)
            val loadedBaselines = store.loadSavedBaselinePrices(currentUserId)
            val loadedReports = store.loadReportedListings(currentUserId)

            if (loadedReadTimestamps.isNotEmpty()) {
                _readConversationTimestamps.update { current -> loadedReadTimestamps + current }
            }
            if (loadedBaselines.isNotEmpty()) {
                _savedBaselinePrices.update { current -> loadedBaselines + current }
            }
            if (loadedReports.isNotEmpty()) {
                _reportedListings.update { current -> loadedReports + current }
            }
        }
        viewModelScope.launch {
            delay(300L)
            observeNotificationTriggers()
            observeAutoProxyTriggers()
        }
    }

    private fun observeAutoProxyTriggers() {
        viewModelScope.launch {
            combine(auctions, myProxyBids) { liveAuctions, proxies ->
                liveAuctions to proxies
            }.collect { (liveAuctions, proxies) ->
                val now = System.currentTimeMillis()
                val bidderName = userProfile.value?.displayName?.ifBlank { "Auto-Bidder" }
                    ?: Firebase.auth.currentUser?.displayName
                    ?: "Auto-Bidder"
                liveAuctions.forEach { auction ->
                    val proxy = proxies[auction.id]
                    val autoBidUsd = AuctionProxyEngine.computeAutoCounterBidUsd(auction, proxy, now)
                    if (autoBidUsd != null) {
                        val key = "${auction.id}:${auction.totalBidsCount}:$autoBidUsd"
                        if (dispatchedAutoProxyKeys.add(key)) {
                            viewModelScope.launch {
                                auctionRepository.placeBid(
                                    auctionId = auction.id,
                                    bidderId = currentUserId,
                                    bidderName = bidderName,
                                    amountUsd = autoBidUsd,
                                    isOnline = true,
                                    isAutoProxy = true
                                ).onSuccess { (updated, _) ->
                                    _actionMessage.value = "Auto-proxy placed ${AuctionFormatters.formatUsd(updated.currentHighBidUsd)} on ${updated.vehicleTitle}"
                                }
                            }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            favoritesState.collect { favsState ->
                if (favsState is UiState.Success) {
                    val current = _savedBaselinePrices.value.toMutableMap()
                    var changed = false
                    favsState.data.forEach { fav ->
                        if (fav.listingId.isNotBlank() && !current.containsKey(fav.listingId)) {
                            current[fav.listingId] = fav.price
                            changed = true
                        }
                    }
                    if (changed) {
                        _savedBaselinePrices.value = current
                        localPrefsStore?.saveSavedBaselinePrices(currentUserId, current)
                    }
                }
            }
        }
    }

    private fun observeNotificationTriggers() {
        viewModelScope.launch {
            combine(conversationsState, userProfile) { convState, profile ->
                convState to profile
            }.collect { (convState, profile) ->
                if (convState is UiState.Success) {
                    val notifyEnabled = profile?.notifyMessages ?: true
                    if (!hasSeededInitialMessages) {
                        convState.data.forEach { conv ->
                            seenConversationTimestamps[conv.id] = conv.updatedAt?.seconds ?: 0L
                        }
                        hasSeededInitialMessages = true
                    } else {
                        convState.data.forEach { conv ->
                            val updatedSec = conv.updatedAt?.seconds ?: 0L
                            val previousSec = seenConversationTimestamps[conv.id] ?: -1L
                            if (updatedSec > previousSec) {
                                seenConversationTimestamps[conv.id] = updatedSec
                                if (notifyEnabled &&
                                    conv.lastSenderId.isNotBlank() &&
                                    conv.lastSenderId != currentUserId
                                ) {
                                    val senderName = if (conv.lastSenderId == conv.sellerId) {
                                        conv.sellerName
                                    } else {
                                        conv.buyerName
                                    }
                                    notificationHelper.notifyNewMessage(
                                        conversationId = conv.id,
                                        senderName = senderName,
                                        listingTitle = conv.listingTitle,
                                        messagePreview = conv.lastMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(
                activeListingsState,
                savedSearchesState,
                userProfile
            ) { listingsState, searchesState, profile ->
                Triple(listingsState, searchesState, profile)
            }.collect { (listingsState, searchesState, profile) ->
                if (listingsState is UiState.Success && searchesState is UiState.Success) {
                    val notifyEnabled = profile?.notifySavedSearches ?: true
                    if (!hasSeededInitialListings) {
                        listingsState.data.forEach { seenListingIds.add(it.id) }
                        hasSeededInitialListings = true
                    } else {
                        val activeAlerts = searchesState.data.filter { it.alertsEnabled }
                        val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US).apply {
                            maximumFractionDigits = 0
                        }
                        listingsState.data.forEach { car ->
                            if (seenListingIds.add(car.id) &&
                                notifyEnabled &&
                                car.sellerId != currentUserId
                            ) {
                                val matchingSearch = activeAlerts.firstOrNull { search ->
                                    matchesSavedSearch(car, search)
                                }
                                if (matchingSearch != null) {
                                    notificationHelper.notifyMatchingListing(
                                        listingId = car.id,
                                        searchLabel = matchingSearch.label,
                                        listingTitle = car.title,
                                        formattedPrice = currencyFmt.format(car.price),
                                        city = car.city
                                    )
                                    _actionMessage.value =
                                        "Alert match (${matchingSearch.label}): ${car.title} · ${currencyFmt.format(car.price)}"
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object MatcherHelpers {
        private const val TAG = "MainViewModel"

        internal fun matchesSavedSearch(car: CarListing, search: SavedSearch): Boolean {
            val dist = GeoUtils.distanceMiles(
                search.centerLat,
                search.centerLng,
                car.latitude,
                car.longitude
            )
            if (dist > search.radiusMiles.toDouble()) return false
            val minPrice = search.minPrice ?: 0L
            if (car.price < minPrice || car.price > search.maxPrice) return false
            val maxMileage = search.maxMileage
            if (maxMileage != null && maxMileage < 200000L && car.mileage > maxMileage) return false
            if (search.bodyType != "All" &&
                !car.bodyType.equals(search.bodyType, ignoreCase = true) &&
                !(search.bodyType == "EV" && car.fuelType.equals("Electric", ignoreCase = true))
            ) {
                return false
            }
            val trans = search.transmission?.takeIf { it != "All" && it.isNotBlank() }
            if (trans != null && !car.transmission.equals(trans, ignoreCase = true)) return false
            val fuel = search.fuelType?.takeIf { it != "All" && it.isNotBlank() }
            if (fuel != null && !car.fuelType.equals(fuel, ignoreCase = true)) return false
            val drive = search.drivetrain?.takeIf { it != "All" && it.isNotBlank() }
            if (drive != null && car.drivetrain?.equals(drive, ignoreCase = true) != true) return false
            val minMpg = search.minMpg ?: 0L
            if (minMpg > 0L) {
                val effectiveMpg = car.mpgCombined ?: if (car.fuelType.equals("Electric", ignoreCase = true)) 110L else null
                if (effectiveMpg == null || effectiveMpg < minMpg) return false
            }
            val reqMake = search.make?.trim().orEmpty()
            if (reqMake.isNotEmpty() && !car.make.contains(reqMake, ignoreCase = true)) return false
            val reqModel = search.model?.trim().orEmpty()
            if (reqModel.isNotEmpty() && !car.model.contains(reqModel, ignoreCase = true)) return false
            if (!matchesExploreKeyword(car, search.keyword)) return false
            return true
        }
    }

    fun startLiveLocationUpdates() {
        if (locationJob?.isActive == true) return
        locationJob = viewModelScope.launch {
            locationTracker.observeLiveLocation().collect { coords ->
                _locationFilter.update { current ->
                    current.copy(
                        latitude = coords.latitude,
                        longitude = coords.longitude,
                        cityLabel = coords.cityLabel ?: "Live GPS (${String.format(Locale.US, "%.2f, %.2f", coords.latitude, coords.longitude)})",
                        isLiveGps = true
                    )
                }
            }
        }
    }

    fun selectCityPreset(preset: CityPreset) {
        locationJob?.cancel()
        locationJob = null
        _locationFilter.update {
            it.copy(
                latitude = preset.latitude,
                longitude = preset.longitude,
                cityLabel = preset.label,
                isLiveGps = false
            )
        }
    }

    fun updateRadiusMiles(miles: Int) {
        _locationFilter.update { it.copy(radiusMiles = miles.coerceIn(5, 250), limitByRadius = true) }
    }

    fun toggleLimitByRadius(limit: Boolean) {
        _locationFilter.update { it.copy(limitByRadius = limit) }
    }

    fun updateKeyword(keyword: String) {
        _exploreFilter.update { it.copy(keyword = keyword) }
    }

    fun submitSearchQuery(rawQuery: String) {
        val trimmed = rawQuery.trim()
        _exploreFilter.update { it.copy(keyword = trimmed) }
        if (trimmed.length >= 2) {
            viewModelScope.launch {
                profileRepository.recordRecentSearch(currentUserId, trimmed)
            }
        }
    }

    fun applyRecentSearch(query: String) {
        submitSearchQuery(query)
    }

    fun deleteRecentSearch(searchId: String) {
        viewModelScope.launch {
            profileRepository.deleteRecentSearch(currentUserId, searchId)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            profileRepository.clearRecentSearches(currentUserId)
        }
    }

    fun updateBodyType(bodyType: String) {
        _exploreFilter.update { it.copy(bodyType = bodyType) }
    }

    fun updateTransmission(transmission: String) {
        _exploreFilter.update { it.copy(transmission = transmission) }
    }

    fun updateDrivetrain(drivetrain: String) {
        _exploreFilter.update { it.copy(drivetrain = drivetrain) }
    }

    fun updateMinMpg(minMpg: Int) {
        _exploreFilter.update { it.copy(minMpg = minMpg) }
    }

    fun updateMaxMileage(maxMileage: Long) {
        _exploreFilter.update { it.copy(maxMileage = maxMileage) }
    }

    fun updateFuelType(fuelType: String) {
        _exploreFilter.update { it.copy(fuelType = fuelType) }
    }

    fun updateColor(color: String) {
        _exploreFilter.update { it.copy(color = color) }
    }

    fun updatePaymentMethod(paymentMethod: String) {
        _exploreFilter.update { it.copy(paymentMethod = paymentMethod) }
    }

    fun updateMinPrice(minPrice: Long) {
        _exploreFilter.update { current ->
            val adjustedMax = current.maxPrice.coerceAtLeast(minPrice.coerceAtLeast(1000L))
            current.copy(minPrice = minPrice, maxPrice = adjustedMax)
        }
    }

    fun updateMaxPrice(maxPrice: Long) {
        _exploreFilter.update { current ->
            val adjustedMin = current.minPrice.coerceAtMost(maxPrice)
            current.copy(minPrice = adjustedMin, maxPrice = maxPrice, targetMonthlyBudgetUsd = null)
        }
    }

    fun applyMonthlyBudgetFilter(monthlyBudgetUsd: Long, derivedMaxPrice: Long) {
        _exploreFilter.update { current ->
            val adjustedMin = current.minPrice.coerceAtMost(derivedMaxPrice)
            current.copy(
                minPrice = adjustedMin,
                maxPrice = derivedMaxPrice,
                targetMonthlyBudgetUsd = monthlyBudgetUsd
            )
        }
    }

    fun clearMonthlyBudgetFilter() {
        _exploreFilter.update { current ->
            current.copy(maxPrice = 150000L, targetMonthlyBudgetUsd = null)
        }
    }

    fun toggleOnlyVerifiedSellers() {
        _exploreFilter.update { current ->
            current.copy(onlyVerifiedSellers = !current.onlyVerifiedSellers)
        }
    }

    fun toggleOnlyDealersExploreFilter() {
        _exploreFilter.update { current ->
            current.copy(onlyDealers = !current.onlyDealers)
        }
    }

    fun updateDealerDirectoryQuery(query: String) {
        _dealerDirectoryQuery.value = query
    }

    fun toggleDealerVerifiedFilter() {
        _dealerVerifiedOnly.value = !_dealerVerifiedOnly.value
    }

    fun toggleDealerWarrantyFilter() {
        _dealerWarrantyOnly.value = !_dealerWarrantyOnly.value
    }

    fun searchNearbyGoogleDealerships(queryOverride: String? = null) {
        val loc = _locationFilter.value
        val query = (queryOverride ?: _dealerDirectoryQuery.value).trim()
        placesDealerJob?.cancel()
        placesDealerJob = viewModelScope.launch {
            _placesDealersState.value = PlacesDealerSearchUiState.Loading
            _placesDealersState.value = when (
                val res = placesRepository.searchNearbyDealerships(
                    query = query,
                    nearLat = loc.latitude,
                    nearLng = loc.longitude,
                    cityLabel = loc.cityLabel
                )
            ) {
                is PlacesDealerSearchResult.Success -> PlacesDealerSearchUiState.Success(res.spots)
                is PlacesDealerSearchResult.KeyNotConfigured ->
                    PlacesDealerSearchUiState.KeyNotConfigured(res.message)
                is PlacesDealerSearchResult.Error ->
                    PlacesDealerSearchUiState.Error(res.message)
            }
        }
    }

    fun saveMyDealershipProfile(
        name: String,
        city: String,
        streetAddress: String,
        phone: String?,
        hoursLabel: String,
        warrantySummary: String,
        warrantyMonths: Int,
        specialtyMakes: List<String>,
        description: String,
        active: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        val repo = dealershipRepository
        if (repo == null) {
            _actionMessage.value = "Dealership storefront storage is unavailable."
            onDone(false)
            return
        }
        val loc = _locationFilter.value
        val existing = myDealership.value
        val profile = DealershipProfile(
            id = currentUserId,
            dealerId = currentUserId,
            ownerUid = currentUserId,
            name = name,
            city = city.ifBlank { loc.cityLabel },
            streetAddress = streetAddress,
            latitude = existing?.latitude ?: loc.latitude,
            longitude = existing?.longitude ?: loc.longitude,
            phone = phone,
            hoursLabel = hoursLabel,
            warrantySummary = warrantySummary,
            warrantyMonths = warrantyMonths,
            specialtyMakes = specialtyMakes,
            description = description,
            verifiedDealer = isCurrentUserVerified.value,
            active = active
        )
        viewModelScope.launch {
            _dealershipSaveBusy.value = true
            val result = repo.saveDealershipProfile(
                profile = profile,
                verifiedDealer = isCurrentUserVerified.value
            )
            _dealershipSaveBusy.value = false
            if (result.isSuccess) {
                _actionMessage.value = if (active) {
                    "Dealership storefront saved & active in directory!"
                } else {
                    "Dealership storefront saved (currently paused)."
                }
                onDone(true)
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not save dealership storefront."
                onDone(false)
            }
        }
    }

    fun deactivateMyDealership(onDone: (Boolean) -> Unit = {}) {
        val repo = dealershipRepository ?: return onDone(false)
        viewModelScope.launch {
            _dealershipSaveBusy.value = true
            val result = repo.deactivateDealership(currentUserId)
            _dealershipSaveBusy.value = false
            if (result.isSuccess) {
                _actionMessage.value = "Dealership storefront paused from public directory."
                onDone(true)
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not pause dealership storefront."
                onDone(false)
            }
        }
    }

    fun toggleCompareListing(listingId: String) {
        val cleanId = listingId.trim()
        if (cleanId.isEmpty()) return
        val current = _compareListingIds.value
        if (current.contains(cleanId)) {
            _compareListingIds.value = current.filterNot { it == cleanId }
        } else if (current.size >= 3) {
            _actionMessage.value = "Compare supports up to 3 cars at once. Remove one first."
        } else {
            _compareListingIds.value = current + cleanId
        }
    }

    fun clearCompareListings() {
        _compareListingIds.value = emptyList()
    }

    fun updateSortOption(option: CarSortOption) {
        _exploreFilter.update { it.copy(sortOption = option) }
    }

    fun toggleOnlyGigZeroDown() {
        _exploreFilter.update { current ->
            val nextEnabled = !current.onlyGigZeroDown
            current.copy(
                onlyGigZeroDown = nextEnabled,
                gigPlatformFilter = if (nextEnabled) current.gigPlatformFilter else "All"
            )
        }
    }

    fun updateGigPlatformFilter(platform: String) {
        _exploreFilter.update { current ->
            current.copy(
                onlyGigZeroDown = if (platform != "All") true else current.onlyGigZeroDown,
                gigPlatformFilter = platform
            )
        }
    }

    fun clearAllFilters() {
        _exploreFilter.update {
            ExploreFilterState()
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun toggleFavorite(listing: CarListing) {
        val isFav = favoriteIds.value.contains(listing.id)
        viewModelScope.launch {
            val result = profileRepository.toggleFavorite(currentUserId, listing, isFav)
            if (result.isFailure) {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update favorite."
            } else {
                val updatedBaselines = _savedBaselinePrices.value.toMutableMap()
                if (isFav) {
                    updatedBaselines.remove(listing.id)
                } else if (listing.id.isNotBlank()) {
                    updatedBaselines[listing.id] = listing.price
                }
                _savedBaselinePrices.value = updatedBaselines
                localPrefsStore?.saveSavedBaselinePrices(currentUserId, updatedBaselines)
                _actionMessage.value = if (isFav) "Removed from favorites" else "Saved to favorites"
            }
        }
    }

    fun removeFavorite(listingId: String) {
        viewModelScope.launch {
            val result = profileRepository.removeFavorite(currentUserId, listingId)
            if (result.isFailure) {
                _actionMessage.value = "Unable to remove favorite."
            } else {
                val updatedBaselines = _savedBaselinePrices.value - listingId
                _savedBaselinePrices.value = updatedBaselines
                localPrefsStore?.saveSavedBaselinePrices(currentUserId, updatedBaselines)
            }
        }
    }

    fun markConversationRead(conversationId: String, updatedAt: Timestamp? = null) {
        if (conversationId.isBlank()) return
        val convTs = updatedAt?.toDate()?.time ?: 0L
        val targetTs = maxOf(System.currentTimeMillis(), convTs + 1L)
        val existing = _readConversationTimestamps.value[conversationId] ?: 0L
        if (targetTs <= existing) return
        val next = _readConversationTimestamps.value + (conversationId to targetTs)
        _readConversationTimestamps.value = next
        localPrefsStore?.saveReadConversationTimestamps(currentUserId, next)
    }

    fun markAllConversationsRead() {
        val list = (conversationsState.value as? UiState.Success)?.data.orEmpty()
        if (list.isEmpty()) return
        val now = System.currentTimeMillis()
        val next = _readConversationTimestamps.value.toMutableMap()
        list.forEach { conv ->
            if (conv.id.isNotBlank()) {
                val convTs = UnreadConversationEngine.conversationTimestampMs(conv)
                next[conv.id] = maxOf(next[conv.id] ?: 0L, convTs + 1L, now)
            }
        }
        _readConversationTimestamps.value = next
        localPrefsStore?.saveReadConversationTimestamps(currentUserId, next)
        _actionMessage.value = "All messages marked as read"
    }

    fun submitListingReport(
        listing: CarListing,
        reason: String,
        details: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        if (_reportActionBusy.value) return
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            val err = IllegalArgumentException("Select a report reason first.")
            onResult(Result.failure(err))
            return
        }
        _reportActionBusy.value = true
        viewModelScope.launch {
            val repo = supportRepository
            val reportText = ListingShareHelper.buildSupportReportText(listing, cleanReason, details)
            val result = if (repo != null) {
                repo.addSupportMessage(
                    role = "user",
                    text = reportText,
                    topic = "Listing Report"
                )
            } else {
                Result.success(Unit)
            }
            _reportActionBusy.value = false
            result.onSuccess {
                val next = _reportedListings.value + (listing.id to cleanReason)
                _reportedListings.value = next
                localPrefsStore?.saveReportedListings(currentUserId, next)
                _actionMessage.value = "Listing report logged with Local Lemon Car Safety."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not submit listing report."
            }
            onResult(result)
        }
    }

    fun recordCarViewed(listing: CarListing) {
        viewModelScope.launch {
            profileRepository.recordHistoryView(currentUserId, listing)
            listingPerformanceRepository?.recordUniqueDailyView(listing)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val result = profileRepository.clearHistory(currentUserId)
            if (result.isSuccess) {
                historyPaginator.resetExtra()
                _actionMessage.value = "Browsing history cleared"
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to clear history"
            }
        }
    }

    fun saveCurrentSearchAsAlert(
        customLabel: String? = null,
        customLocationLabel: String? = null,
        customCenterLat: Double? = null,
        customCenterLng: Double? = null,
        customRadiusMiles: Int? = null,
        customMake: String? = null,
        customModel: String? = null,
        customKeyword: String? = null,
        customBodyType: String? = null,
        customMinPrice: Long? = null,
        customMaxPrice: Long? = null,
        customMaxMileage: Long? = null,
        customTransmission: String? = null,
        customFuelType: String? = null,
        customDrivetrain: String? = null,
        customMinMpg: Int? = null
    ) {
        val filter = _exploreFilter.value
        val loc = _locationFilter.value
        val makeVal = customMake ?: ""
        val modelVal = customModel ?: ""
        val keywordVal = customKeyword ?: filter.keyword
        val bodyVal = customBodyType ?: filter.bodyType
        val minPriceVal = (customMinPrice ?: filter.minPrice).coerceAtLeast(0L)
        val maxPriceVal = (customMaxPrice ?: filter.maxPrice).coerceAtLeast(minPriceVal.coerceAtLeast(1000L))
        val maxMileageVal = customMaxMileage ?: filter.maxMileage
        val transVal = customTransmission ?: filter.transmission
        val fuelVal = customFuelType ?: filter.fuelType
        val driveVal = customDrivetrain ?: filter.drivetrain
        val minMpgVal = customMinMpg ?: filter.minMpg
        val radiusVal = customRadiusMiles ?: loc.radiusMiles
        val locLabelVal = customLocationLabel ?: loc.cityLabel
        val latVal = customCenterLat ?: loc.latitude
        val lngVal = customCenterLng ?: loc.longitude

        val label = customLabel?.takeIf { it.isNotBlank() } ?: buildString {
            val makeModel = listOf(makeVal.trim(), modelVal.trim()).filter { it.isNotBlank() }.joinToString(" ")
            when {
                makeModel.isNotBlank() -> append(makeModel)
                keywordVal.isNotBlank() -> append(keywordVal.trim())
                bodyVal != "All" -> append(bodyVal)
                else -> append("Local Cars")
            }
            append(" · $radiusVal mi")
        }
        viewModelScope.launch {
            val result = profileRepository.createSavedSearch(
                userId = currentUserId,
                label = label,
                locationLabel = locLabelVal,
                make = makeVal,
                model = modelVal,
                keyword = keywordVal,
                bodyType = bodyVal,
                minPrice = minPriceVal,
                maxPrice = maxPriceVal,
                maxMileage = maxMileageVal,
                transmission = transVal,
                fuelType = fuelVal,
                drivetrain = driveVal,
                minMpg = minMpgVal,
                radiusMiles = radiusVal,
                centerLat = latVal,
                centerLng = lngVal
            )
            _actionMessage.value = if (result.isSuccess) {
                "Saved search alert created!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to save search alert"
            }
        }
    }

    fun applySavedSearch(search: SavedSearch) {
        val combinedKeyword = search.keyword.ifBlank {
            listOfNotNull(search.make?.takeIf { it.isNotBlank() }, search.model?.takeIf { it.isNotBlank() })
                .joinToString(" ")
        }
        _exploreFilter.update {
            it.copy(
                keyword = combinedKeyword,
                bodyType = search.bodyType,
                minPrice = search.minPrice ?: 0L,
                maxPrice = search.maxPrice,
                maxMileage = search.maxMileage ?: 200000L,
                transmission = search.transmission ?: "All",
                fuelType = search.fuelType ?: "All",
                drivetrain = search.drivetrain ?: "All",
                minMpg = (search.minMpg ?: 0L).toInt()
            )
        }
        _locationFilter.update {
            it.copy(
                latitude = search.centerLat,
                longitude = search.centerLng,
                cityLabel = search.locationLabel?.takeIf { lbl -> lbl.isNotBlank() } ?: it.cityLabel,
                radiusMiles = search.radiusMiles.toInt(),
                limitByRadius = true,
                isLiveGps = false
            )
        }
        _actionMessage.value = "Applied saved search: ${search.label}"
    }

    fun toggleSavedSearchAlert(searchId: String, enabled: Boolean) {
        viewModelScope.launch {
            val result = profileRepository.toggleSavedSearchAlert(currentUserId, searchId, enabled)
            if (result.isFailure) {
                _actionMessage.value = "Failed to update alert setting"
            }
        }
    }

    fun deleteSavedSearch(searchId: String) {
        viewModelScope.launch {
            profileRepository.deleteSavedSearch(currentUserId, searchId)
        }
    }

    fun updateProfile(
        displayName: String,
        city: String,
        bio: String,
        preferredRadiusMiles: Int,
        notifyMessages: Boolean,
        notifySavedSearches: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = profileRepository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                city = city,
                bio = bio,
                preferredRadiusMiles = preferredRadiusMiles,
                notifyMessages = notifyMessages,
                notifySavedSearches = notifySavedSearches
            )
            if (result.isSuccess) {
                _actionMessage.value = "Profile updated"
                onDone(true)
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update profile"
                onDone(false)
            }
        }
    }

    fun updateNotificationPrefs(notifyMessages: Boolean, notifySavedSearches: Boolean) {
        viewModelScope.launch {
            val result = profileRepository.updateNotificationPrefs(
                userId = currentUserId,
                notifyMessages = notifyMessages,
                notifySavedSearches = notifySavedSearches
            )
            if (result.isFailure) {
                _actionMessage.value = "Could not update notification preferences"
            }
        }
    }

    fun lookupVin(vin: String) {
        vinLookupJob?.cancel()
        vinLookupJob = viewModelScope.launch {
            _vinLookupState.value = VinLookupUiState.Loading(vin)
            val result = vinLookupService.decodeVin(vin)
            _vinLookupState.value = result.fold(
                onSuccess = { VinLookupUiState.Success(it) },
                onFailure = { VinLookupUiState.Error(it.localizedMessage ?: "VIN lookup failed.") }
            )
        }
    }

    fun resetVinLookup() {
        vinLookupJob?.cancel()
        _vinLookupState.value = VinLookupUiState.Idle
    }

    fun loadVehicleHistoryReport(listing: CarListing, forceRefresh: Boolean = false) {
        historyLookupJob?.cancel()
        historyLookupJob = viewModelScope.launch {
            _vehicleHistoryState.value = VehicleHistoryUiState.Loading(listing.id)
            val result = vehicleHistoryService.fetchReport(listing, forceRefresh = forceRefresh)
            _vehicleHistoryState.value = result.fold(
                onSuccess = { VehicleHistoryUiState.Success(it) },
                onFailure = {
                    VehicleHistoryUiState.Error(
                        it.localizedMessage ?: "Failed to load vehicle history report."
                    )
                }
            )
        }
    }

    fun checkCachedVehicleHistory(listing: CarListing) {
        val cleanVin = listing.vin
            ?.let { VinValidator.sanitizeInput(it) }
            ?.takeIf { VinValidator.isValid(it) }
            ?: return

        val syncEntry = vehicleHistoryCacheStore?.getInMemory(cleanVin)
        if (syncEntry != null) {
            val current = _vehicleHistoryState.value
            if (current is VehicleHistoryUiState.Idle || (current is VehicleHistoryUiState.Success && current.report.listingId != listing.id)) {
                _vehicleHistoryState.value = VehicleHistoryUiState.Success(syncEntry.toReport(listing))
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val diskEntry = vehicleHistoryCacheStore?.get(cleanVin) ?: return@launch
            val report = diskEntry.toReport(listing)
            withContext(Dispatchers.Main) {
                val current = _vehicleHistoryState.value
                if (current is VehicleHistoryUiState.Idle || (current is VehicleHistoryUiState.Success && current.report.listingId != listing.id)) {
                    _vehicleHistoryState.value = VehicleHistoryUiState.Success(report)
                }
            }
        }
    }

    fun resetVehicleHistory() {
        historyLookupJob?.cancel()
        _vehicleHistoryState.value = VehicleHistoryUiState.Idle
    }

    fun createListing(
        title: String,
        make: String,
        model: String,
        year: Long,
        price: Long,
        mileage: Long,
        bodyType: String,
        fuelType: String,
        transmission: String,
        drivetrain: String? = null,
        mpgCombined: Long? = null,
        condition: String,
        color: String? = null,
        city: String,
        latitude: Double,
        longitude: Double,
        description: String,
        imageKey: String,
        photoBase64: String?,
        gallerySlots: List<EditableGallerySlot> = emptyList(),
        vin: String? = null,
        acceptedPaymentMethods: List<String> = MarketplaceConstants.DEFAULT_PAYMENT_METHODS,
        installmentCadences: List<String> = emptyList(),
        allowZeroDepositPlan: Boolean = false,
        gigWorkEligible: Boolean = false,
        gigPlatforms: List<String> = emptyList(),
        allowRentToOwnZeroDown: Boolean = false,
        pendingTitlePrep: SellerTitlePrep? = null,
        listAsDealership: Boolean = false,
        onResult: (Result<String>) -> Unit
    ) {
        val dealer = myDealership.value?.takeIf { listAsDealership && it.active }
        val sellerName = dealer?.name?.takeIf { it.isNotBlank() }
            ?: userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Local Lemon Car Seller"
        val normalizedPrep = pendingTitlePrep?.let {
            FirstTimeTitleComplianceEngine.normalizePrep(
                it.copy(
                    sellerId = currentUserId,
                    vehicleTitle = title,
                    vin = vin ?: it.vin
                )
            )
        }
        viewModelScope.launch {
            val result = listingRepository.createListing(
                sellerName = sellerName,
                title = title,
                make = make,
                model = model,
                year = year,
                price = price,
                mileage = mileage,
                bodyType = bodyType,
                fuelType = fuelType,
                transmission = transmission,
                drivetrain = drivetrain,
                mpgCombined = mpgCombined,
                condition = condition,
                color = color,
                city = city,
                latitude = latitude,
                longitude = longitude,
                description = description,
                imageKey = imageKey,
                photoBase64 = photoBase64,
                gallerySlots = gallerySlots,
                vin = vin,
                acceptedPaymentMethods = acceptedPaymentMethods,
                installmentCadences = installmentCadences,
                allowZeroDepositPlan = allowZeroDepositPlan,
                gigWorkEligible = gigWorkEligible,
                gigPlatforms = gigPlatforms,
                allowRentToOwnZeroDown = allowRentToOwnZeroDown,
                firstTimeMsoTitle = normalizedPrep != null,
                titlePrepStatus = normalizedPrep?.readinessStatus,
                titlePrepVerifiedCount = normalizedPrep?.verifiedCount,
                titlePrepTotalCount = normalizedPrep?.totalCount,
                titlePrepJurisdiction = normalizedPrep?.jurisdictionLabel(),
                sellerVerified = isCurrentUserVerified.value,
                pendingTitlePrep = normalizedPrep,
                sellerType = if (dealer != null) "DEALER" else "PRIVATE",
                dealerId = dealer?.let { currentUserId },
                dealerName = dealer?.name,
                dealerWarrantyLabel = dealer?.warrantySummary?.takeIf { it.isNotBlank() }
            )
            if (result.isSuccess) {
                val createdId = result.getOrNull()
                if (!createdId.isNullOrBlank() && gallerySlots.isNotEmpty()) {
                    loadListingGallery(createdId, forceRefresh = true)
                }
                _actionMessage.value = if (normalizedPrep != null) {
                    "Car listing & MSO title checklist published!"
                } else if (dealer != null) {
                    "Dealership listing published under ${dealer.name}!"
                } else {
                    "Car listing published!"
                }
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to publish listing"
            }
            onResult(result)
        }
    }

    fun verifyDriverLicenseFromUri(
        context: Context,
        imageUri: Uri,
        tempFileToDelete: File? = null
    ) {
        val sellerDisplayName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: ""
        verificationJob?.cancel()
        verificationJob = viewModelScope.launch {
            _sellerVerificationState.value = SellerVerificationUiState.Inspecting
            val outcome = withContext(Dispatchers.IO) {
                var decodedBitmap: android.graphics.Bitmap? = null
                try {
                    decodedBitmap = com.example.ui.components.ImageCompressUtils.decodeBoundedBitmapForAi(
                        context = context,
                        uri = imageUri
                    ) ?: return@withContext Result.failure(
                        IllegalStateException("Could not read captured ID image. Please retake the photo.")
                    )
                    sellerVerificationService.inspectDriverLicense(
                        bitmap = decodedBitmap,
                        sellerDisplayName = sellerDisplayName
                    )
                } finally {
                    decodedBitmap?.recycle()
                    tempFileToDelete?.delete()
                }
            }
            outcome.fold(
                onSuccess = { check ->
                    if (check.verified) {
                        val persistResult = profileRepository.markSellerVerified(currentUserId)
                        if (persistResult.isSuccess) {
                            _sellerVerificationState.value = SellerVerificationUiState.Verified
                            _actionMessage.value = "Seller identity verified — Verified badge is now active!"
                        } else {
                            _sellerVerificationState.value = SellerVerificationUiState.Error(
                                persistResult.exceptionOrNull()?.localizedMessage
                                    ?: "Could not save Verified Seller badge."
                            )
                        }
                    } else {
                        _sellerVerificationState.value = SellerVerificationUiState.Rejected(
                            check.rejectionReason ?: "Unable to verify your driver's license."
                        )
                    }
                },
                onFailure = { err ->
                    _sellerVerificationState.value = SellerVerificationUiState.Error(
                        err.localizedMessage ?: "Verification check could not complete. Please try again."
                    )
                }
            )
        }
    }

    fun resetSellerVerificationState() {
        verificationJob?.cancel()
        _sellerVerificationState.value =
            if (isCurrentUserVerified.value) SellerVerificationUiState.Verified
            else SellerVerificationUiState.Idle
    }

    fun proposeTransitPass(
        listing: CarListing,
        buyerId: String,
        buyerName: String,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        handoffNotes: String?,
        postSummaryToChat: Boolean = true,
        onDone: (Result<TransitInsurancePass>) -> Unit = {}
    ) {
        val repo = transitInsuranceRepository ?: run {
            val err = IllegalStateException("Transit pass service is unavailable.")
            _actionMessage.value = err.message
            onDone(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _transitActionBusy.value = true
            val result = repo.proposeOrUpdatePass(
                listing = listing,
                buyerId = buyerId,
                buyerName = buyerName,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity,
                handoffNotes = handoffNotes
            )
            result.onSuccess { pass ->
                if (postSummaryToChat) {
                    val summaryMsg = "Proposed ${pass.durationEnum().label} ${pass.tierEnum().label} transit coverage (est. $${pass.estimatedPremiumUsd}) · ${pass.deliveryEnum().shortLabel} in ${pass.handoffCity}."
                    if (currentUserId == buyerId) {
                        messagingRepository.startOrSendInquiry(
                            listing = listing,
                            buyerName = buyerName,
                            initialMessage = summaryMsg
                        )
                    } else if (currentUserId == listing.sellerId) {
                        val convId = "${listing.id}_$buyerId".take(128)
                        val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                            ?: listing.sellerName
                        messagingRepository.sendMessage(
                            conversationId = convId,
                            senderName = senderName,
                            participantIds = listOf(buyerId, listing.sellerId),
                            text = summaryMsg
                        )
                    }
                }
                _actionMessage.value = "Transit insurance & delivery proposal sent!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to propose transit pass"
            }
            _transitActionBusy.value = false
            onDone(result)
        }
    }

    fun confirmAndFinalizeTransitPass(
        pass: TransitInsurancePass,
        listing: CarListing? = null,
        onDone: (Result<TransitInsurancePass>) -> Unit = {}
    ) {
        val repo = transitInsuranceRepository ?: run {
            val err = IllegalStateException("Transit pass service is unavailable.")
            _actionMessage.value = err.message
            onDone(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _transitActionBusy.value = true
            val result = repo.confirmAndFinalizePass(pass)
            result.onSuccess { issuedPass ->
                val convId = "${issuedPass.listingId}_${issuedPass.buyerId}".take(128)
                val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                    ?: Firebase.auth.currentUser?.displayName
                    ?: "Member"
                val doc = InsuranceSummaryDocumentCodec.fromTransitPass(issuedPass)
                val certMessage = InsuranceSummaryDocumentCodec.formatMessage(doc)
                val hasConversation = (conversationsState.value as? UiState.Success)?.data
                    ?.any { it.id == convId } == true
                if (currentUserId == issuedPass.buyerId && listing != null && !hasConversation) {
                    messagingRepository.startOrSendInquiry(
                        listing = listing,
                        buyerName = issuedPass.buyerName,
                        initialMessage = certMessage
                    )
                } else {
                    messagingRepository.sendMessage(
                        conversationId = convId,
                        senderName = senderName,
                        participantIds = issuedPass.participantIds,
                        text = certMessage
                    )
                }
                _actionMessage.value = "Insurance Certificate generated in chat & listing marked Sold!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not finalize transit pass"
            }
            _transitActionBusy.value = false
            onDone(result)
        }
    }

    fun generateInsuranceCertificateFromPass(
        pass: TransitInsurancePass,
        listing: CarListing? = null,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        if (pass.status != "issued" || !pass.buyerConfirmed || !pass.sellerConfirmed) {
            val err = IllegalStateException("Dual-party confirmation is required before generating the certificate.")
            _actionMessage.value = err.message
            onDone(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _transitActionBusy.value = true
            val convId = "${pass.listingId}_${pass.buyerId}".take(128)
            val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName
                ?: "Member"
            val doc = InsuranceSummaryDocumentCodec.fromTransitPass(pass)
            val certMessage = InsuranceSummaryDocumentCodec.formatMessage(doc)
            val hasConversation = (conversationsState.value as? UiState.Success)?.data
                ?.any { it.id == convId } == true
            val sendRes = if (currentUserId == pass.buyerId && listing != null && !hasConversation) {
                messagingRepository.startOrSendInquiry(
                    listing = listing,
                    buyerName = pass.buyerName,
                    initialMessage = certMessage
                ).map { Unit }
            } else {
                messagingRepository.sendMessage(
                    conversationId = convId,
                    senderName = senderName,
                    participantIds = pass.participantIds,
                    text = certMessage
                )
            }
            sendRes.onSuccess {
                _actionMessage.value = "Digital PDF-like Insurance Certificate added to thread!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not post insurance certificate"
            }
            _transitActionBusy.value = false
            onDone(sendRes)
        }
    }

    fun generateInsuranceCertificateFromSale(
        sale: VehicleSaleConfirmation,
        listing: CarListing?,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        if (!SaleConfirmationHelpers.isCompleted(sale)) {
            val err = IllegalStateException("Both buyer and seller must confirm the sale before generating the certificate.")
            _actionMessage.value = err.message
            onDone(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _transitActionBusy.value = true
            val convId = SaleConfirmationHelpers.resolveSaleId(sale.listingId, sale.buyerId)
            val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName
                ?: if (currentUserId == sale.sellerId) sale.sellerName else sale.buyerName
            val doc = InsuranceSummaryDocumentCodec.fromSaleConfirmation(
                sale = sale,
                listingPrice = listing?.price ?: sale.agreedPriceUsd,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity
            )
            val certMessage = InsuranceSummaryDocumentCodec.formatMessage(doc)
            val hasConversation = (conversationsState.value as? UiState.Success)?.data
                ?.any { it.id == convId } == true
            val sendRes = if (currentUserId == sale.buyerId && listing != null && !hasConversation) {
                messagingRepository.startOrSendInquiry(
                    listing = listing,
                    buyerName = sale.buyerName,
                    initialMessage = certMessage
                ).map { Unit }
            } else {
                messagingRepository.sendMessage(
                    conversationId = convId,
                    senderName = senderName,
                    participantIds = sale.participantIds,
                    text = certMessage
                )
            }
            sendRes.onSuccess {
                _actionMessage.value = "Digital PDF-like Insurance Certificate added to thread!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not generate insurance certificate"
            }
            _transitActionBusy.value = false
            onDone(sendRes)
        }
    }

    fun cancelTransitPass(
        passId: String,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val repo = transitInsuranceRepository ?: return
        viewModelScope.launch {
            _transitActionBusy.value = true
            val result = repo.cancelPendingPass(passId)
            _actionMessage.value = if (result.isSuccess) {
                "Transit insurance request cancelled"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to cancel transit request"
            }
            _transitActionBusy.value = false
            onDone(result)
        }
    }

    fun updateRegistrationDraft(listingId: String, draft: RegistrationPrepDraft) {
        if (listingId.isBlank()) return
        _registrationDrafts.update { current ->
            current + (listingId to draft.copy(listingId = listingId))
        }
    }

    fun shareRegistrationSummaryToChat(
        listing: CarListing,
        draft: RegistrationPrepDraft,
        breakdown: RegistrationFeeBreakdown,
        existingConversation: Conversation?,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val vehicleName = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title
        }
        val summaryMsg = JurisdictionRegistrationEngine.formatChatSummary(
            vehicleTitle = vehicleName,
            draft = draft,
            breakdown = breakdown
        )
        viewModelScope.launch {
            val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName
                ?: "Buyer"
            val result = if (existingConversation != null) {
                messagingRepository.sendMessage(
                    conversationId = existingConversation.id,
                    senderName = senderName,
                    participantIds = existingConversation.participantIds,
                    text = summaryMsg
                )
            } else {
                messagingRepository.startOrSendInquiry(
                    listing = listing,
                    buyerName = senderName,
                    initialMessage = summaryMsg
                ).map { Unit }
            }
            if (result.isSuccess) {
                _actionMessage.value = "Registration & Online Notary prep shared in chat!"
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not share registration prep to chat"
            }
            onDone(result)
        }
    }

    fun shareMeetupPinToChat(
        listing: CarListing,
        zone: com.example.data.model.SafeExchangeZone,
        route: com.example.data.model.MeetupRouteResult?,
        existingConversation: Conversation?,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val vehicleName = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title
        }
        val pinMessage = com.example.data.model.MeetupNavigationEngine.buildSharePinMessage(
            vehicleTitle = vehicleName,
            zone = zone,
            route = route
        )
        viewModelScope.launch {
            val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName
                ?: "Buyer"
            val result = if (existingConversation != null) {
                messagingRepository.sendMessage(
                    conversationId = existingConversation.id,
                    senderName = senderName,
                    participantIds = existingConversation.participantIds,
                    text = pinMessage
                )
            } else {
                messagingRepository.startOrSendInquiry(
                    listing = listing,
                    buyerName = senderName,
                    initialMessage = pinMessage
                ).map { Unit }
            }
            if (result.isSuccess) {
                _actionMessage.value = "Meetup pin shared in chat!"
            } else {
                _actionMessage.value = com.example.util.ErrorMessageMapper.toUserMessage(
                    result.exceptionOrNull(),
                    "Could not share meetup pin to chat. Please try again."
                )
            }
            onDone(result)
        }
    }

    fun selectAuction(auctionId: String?) {
        _selectedAuctionId.value = auctionId
    }

    fun placeAuctionBid(
        auctionId: String,
        amountUsd: Long,
        isOnline: Boolean = true
    ) {
        val bidderName = userProfile.value?.displayName?.ifBlank { "Buyer" }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Buyer"
        viewModelScope.launch {
            val result = auctionRepository.placeBid(
                auctionId = auctionId,
                bidderId = currentUserId,
                bidderName = bidderName,
                amountUsd = amountUsd,
                isOnline = isOnline
            )
            result.onSuccess { (_, antiSnipingTriggered) ->
                _actionMessage.value = if (antiSnipingTriggered) {
                    "Bid placed! Anti-sniping active: clock extended +2m!"
                } else {
                    "Bid of ${AuctionFormatters.formatUsd(amountUsd)} placed successfully!"
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to place bid"
            }
        }
    }

    fun setAuctionProxyBid(
        auctionId: String,
        maxBidUsd: Long,
        enabled: Boolean = true
    ) {
        val bidderName = userProfile.value?.displayName?.ifBlank { "Auto-Bidder" }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Auto-Bidder"
        viewModelScope.launch {
            auctionRepository.setProxyBid(
                auctionId = auctionId,
                bidderId = currentUserId,
                bidderName = bidderName,
                maxBidUsd = maxBidUsd,
                enabled = enabled
            ).onSuccess { saved ->
                _actionMessage.value = if (saved.enabled) {
                    "Private Auto-Proxy active up to ${AuctionFormatters.formatUsd(saved.maxBidUsd)}!"
                } else {
                    "Auto-Proxy bidding paused."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update Auto-Proxy bid"
            }
        }
    }

    fun rsvpAuction(auctionId: String) {
        val userName = userProfile.value?.displayName?.ifBlank { "Buyer" }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Buyer"
        viewModelScope.launch {
            val result = auctionRepository.rsvpAttendee(
                auctionId = auctionId,
                userId = currentUserId,
                displayName = userName
            )
            result.onSuccess { attendee ->
                _actionMessage.value = "RSVP Confirmed! Assigned Paddle #${attendee.paddleNumber}"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to RSVP"
            }
        }
    }

    fun hostAuction(
        listing: CarListing,
        auctionType: AuctionType,
        startingBidUsd: Long,
        reservePriceUsd: Long?,
        durationHours: Long,
        venueName: String? = null,
        venueAddress: String? = null,
        eventDateLabel: String? = null,
        bidIncrementUsd: Long = 250L,
        note: String = ""
    ) {
        val now = System.currentTimeMillis()
        val sellerName = userProfile.value?.displayName?.ifBlank { listing.sellerName }
            ?: listing.sellerName
        val auction = VehicleAuction(
            listingId = listing.id,
            sellerId = currentUserId,
            sellerName = sellerName,
            sellerVerified = listing.sellerVerified || (userProfile.value?.verifiedSeller == true),
            vehicleTitle = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
                "${listing.year} ${listing.title}".trim()
            } else {
                listing.title
            },
            vehicleYear = listing.year,
            vehicleImageKey = listing.imageKey,
            vehiclePrice = listing.price,
            vehicleMileage = listing.mileage,
            vehicleCity = listing.city,
            startingBidUsd = startingBidUsd,
            reservePriceUsd = reservePriceUsd,
            currentHighBidUsd = startingBidUsd,
            highBidderId = null,
            highBidderName = null,
            totalBidsCount = 0,
            auctionType = auctionType,
            status = AuctionStatus.LIVE,
            startTimeMillis = now,
            endTimeMillis = now + (durationHours * 3600_000L).coerceAtLeast(600_000L),
            antiSnipingWindowSeconds = 120,
            bidIncrementUsd = bidIncrementUsd,
            venueName = venueName,
            venueAddress = venueAddress,
            eventDateLabel = eventDateLabel,
            note = note
        )
        viewModelScope.launch {
            val result = auctionRepository.hostAuction(auction)
            result.onSuccess { created ->
                _actionMessage.value = "Auction launched for ${created.vehicleTitle}!"
                _selectedAuctionId.value = created.id
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to launch auction"
            }
        }
    }

    fun acceptAuctionBidToClosingRoom(
        auction: VehicleAuction,
        onRoomReady: (ClosingRoom) -> Unit
    ) {
        val winnerId = auction.resolvedWinnerId()
        val winnerName = auction.resolvedWinnerName().orEmpty().ifBlank { "Winning Buyer" }
        if (winnerId.isNullOrBlank()) {
            _actionMessage.value = "Wait for at least one valid bid before opening a closing room."
            return
        }
        viewModelScope.launch {
            _closingRoomBusy.value = true
            val existingRoom = closingRooms.value.firstOrNull { room ->
                (!auction.closingRoomId.isNullOrBlank() && room.effectiveRoomId() == auction.closingRoomId) ||
                    (auction.listingId.isNotBlank() && room.listingId == auction.listingId &&
                        winnerId in room.participantIds && auction.sellerId in room.participantIds)
            }
            if (existingRoom != null) {
                if (!auction.hasClosingHandoff()) {
                    auctionRepository.acceptBidForClosingRoom(
                        auctionId = auction.id,
                        closingRoomId = existingRoom.effectiveRoomId(),
                        acceptedBidUsd = auction.resolvedAcceptedAmountUsd(),
                        winningBuyerId = winnerId,
                        winningBuyerName = winnerName
                    )
                }
                _closingRoomBusy.value = false
                onRoomReady(existingRoom)
                return@launch
            }

            val linkedListing = auction.listingId.takeIf { it.isNotBlank() }?.let { fetchListingById(it) }
            val originState = resolveSupportedStateCode(linkedListing?.city ?: auction.vehicleCity, "CA")
            val destState = resolveSupportedStateCode(locationFilter.value.cityLabel, originState)
            val targetRoomId = auction.closingRoomId?.takeIf { it.isNotBlank() }
                ?: auction.deterministicClosingRoomId()
            val acceptedAmount = auction.resolvedAcceptedAmountUsd()
            val newRoom = ClosingRoom(
                id = targetRoomId,
                roomId = targetRoomId,
                roomCode = ClosingRoom.buildRoomCode(originState, destState, targetRoomId),
                creatorId = currentUserId,
                buyerId = winnerId,
                sellerId = auction.sellerId,
                participantIds = ClosingRoom.resolveParticipants(currentUserId, winnerId, auction.sellerId),
                listingId = auction.listingId.takeIf { it.isNotBlank() },
                originStateCode = originState,
                destinationStateCode = destState,
                vehicleTitle = auction.vehicleTitle,
                vin = linkedListing?.vin.orEmpty(),
                odometerMiles = linkedListing?.mileage ?: auction.vehicleMileage,
                salePriceUsd = acceptedAmount,
                buyerName = winnerName,
                sellerName = auction.sellerName,
                completionPercent = 15,
                remainingSignatures = 2,
                estimatedMinutesRemaining = 12,
                roomStatus = ClosingRoomStatus.ACTIVE.key
            )

            val savedRoom = if (closingRoomRepository != null) {
                val saveRes = closingRoomRepository.saveClosingRoom(newRoom)
                saveRes.getOrElse { err ->
                    _closingRoomBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Could not sync closing room"
                    return@launch
                }
            } else {
                newRoom
            }

            auctionRepository.acceptBidForClosingRoom(
                auctionId = auction.id,
                closingRoomId = savedRoom.effectiveRoomId(),
                acceptedBidUsd = acceptedAmount,
                winningBuyerId = winnerId,
                winningBuyerName = winnerName
            )
            _closingRoomBusy.value = false
            _actionMessage.value = "Closing room ${savedRoom.roomCode} synced at ${AuctionFormatters.formatUsd(acceptedAmount)}!"
            onRoomReady(savedRoom)
        }
    }

    fun openOrCreateListingClosingRoom(
        listing: CarListing?,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String,
        agreedPriceUsd: Long,
        onRoomReady: (ClosingRoom) -> Unit
    ) {
        val cleanListingId = listing?.id?.trim().orEmpty()
        viewModelScope.launch {
            _closingRoomBusy.value = true
            val existingRoom = closingRooms.value.firstOrNull { room ->
                cleanListingId.isNotBlank() && room.listingId == cleanListingId &&
                    (buyerId.isBlank() || buyerId in room.participantIds || room.buyerId == buyerId)
            }
            if (existingRoom != null) {
                _closingRoomBusy.value = false
                onRoomReady(existingRoom)
                return@launch
            }

            val originState = resolveSupportedStateCode(listing?.city.orEmpty(), "CA")
            val destState = resolveSupportedStateCode(locationFilter.value.cityLabel, originState)
            val seed = if (cleanListingId.isNotBlank() && buyerId.isNotBlank()) {
                "room_${cleanListingId}_$buyerId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
            } else {
                "room_${System.currentTimeMillis()}"
            }
            val isGnplSuggested = listing?.allowRentToOwnZeroDown == true || listing?.allowZeroDepositPlan == true
            val initialDownPayment = if (listing?.allowRentToOwnZeroDown == true) 0L else (agreedPriceUsd.coerceAtLeast(100L) * 10 / 100)
            val schedule = if (isGnplSuggested) {
                InstallmentPromissoryNoteEngine.calculateSchedule(
                    purchasePriceUsd = agreedPriceUsd.coerceAtLeast(100L),
                    downPaymentUsd = initialDownPayment,
                    termMonths = 36,
                    cadence = "Monthly",
                    cureGraceDays = 7
                )
            } else null

            val newRoom = ClosingRoom(
                id = seed,
                roomId = seed,
                roomCode = ClosingRoom.buildRoomCode(originState, destState, seed),
                creatorId = currentUserId,
                buyerId = buyerId,
                sellerId = sellerId,
                participantIds = ClosingRoom.resolveParticipants(currentUserId, buyerId, sellerId),
                listingId = cleanListingId.takeIf { it.isNotBlank() },
                originStateCode = originState,
                destinationStateCode = destState,
                vehicleTitle = listing?.let {
                    if (it.year > 0L && !it.title.startsWith(it.year.toString())) "${it.year} ${it.title}" else it.title
                } ?: "Vehicle Sale",
                vin = listing?.vin.orEmpty(),
                odometerMiles = listing?.mileage ?: 42_500L,
                salePriceUsd = agreedPriceUsd.coerceAtLeast(100L),
                buyerName = buyerName.ifBlank { "Buyer" },
                sellerName = sellerName.ifBlank { "Seller" },
                completionPercent = 10,
                remainingSignatures = 2,
                estimatedMinutesRemaining = 14,
                roomStatus = ClosingRoomStatus.ACTIVE.key,
                payLaterEnabled = isGnplSuggested,
                payLaterDownPaymentUsd = schedule?.downPaymentUsd ?: 0L,
                payLaterFinancedAmountUsd = schedule?.financedAmountUsd ?: 0L,
                payLaterTermMonths = schedule?.termMonths ?: 36,
                payLaterCadence = schedule?.cadence ?: "Monthly",
                payLaterInstallmentAmountUsd = schedule?.regularInstallmentUsd ?: 0L,
                payLaterTotalInstallments = schedule?.totalInstallments ?: 36,
                payLaterCureGraceDays = schedule?.cureGraceDays ?: 7,
                payLaterNoteAgreementCode = schedule?.agreementCode
            )

            val savedRoom = if (closingRoomRepository != null) {
                closingRoomRepository.saveClosingRoom(newRoom).getOrElse { err ->
                    _closingRoomBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Could not open synced closing room"
                    return@launch
                }
            } else {
                newRoom
            }
            _closingRoomBusy.value = false
            _actionMessage.value = "Closing room ${savedRoom.roomCode} synced!"
            onRoomReady(savedRoom)
        }
    }

    private fun resolveSupportedStateCode(cityOrLabel: String, fallback: String): String {
        val matched = JurisdictionRegistrationEngine.SUPPORTED_STATES.firstOrNull { rule ->
            cityOrLabel.contains(rule.stateName, ignoreCase = true) ||
                Regex("\\b${rule.stateCode}\\b", RegexOption.IGNORE_CASE).containsMatchIn(cityOrLabel)
        }
        return matched?.stateCode ?: fallback
    }

    fun updateBackupProtectionDraft(listingId: String, draft: BackupProtectionDraft) {
        if (listingId.isBlank()) return
        _backupProtectionDrafts.update { current ->
            current + (listingId to draft.copy(listingId = listingId))
        }
    }

    fun updateGigWorkDraft(listingId: String, draft: GigAgreementDraft) {
        if (listingId.isBlank()) return
        _gigWorkDrafts.update { current ->
            current + (listingId to draft.copy(listingId = listingId))
        }
    }

    fun syncBackupProtectionFromCalculator(
        listing: CarListing,
        downPaymentUsd: Long,
        monthlyPaymentUsd: Long,
        termMonths: Int,
        paymentCadence: String = "Monthly"
    ) {
        if (listing.id.isBlank()) return
        _backupProtectionDrafts.update { current ->
            val existing = current[listing.id]
                ?: BackupProtectionEngine.defaultDraftForListing(
                    listing = listing,
                    downPaymentUsd = downPaymentUsd,
                    monthlyPaymentUsd = monthlyPaymentUsd,
                    termMonths = termMonths,
                    paymentCadence = paymentCadence
                )
            val updated = existing.copy(
                listingId = listing.id,
                downPaymentUsd = downPaymentUsd.coerceAtLeast(0L),
                monthlyPaymentUsd = monthlyPaymentUsd.coerceAtLeast(0L),
                termMonths = termMonths.coerceIn(1, 84),
                paymentCadence = paymentCadence.takeIf { it in BackupProtectionEngine.PAYMENT_CADENCE_OPTIONS }
                    ?: existing.paymentCadence
            )
            current + (listing.id to updated)
        }
    }

    fun shareBackupProtectionToChat(
        listing: CarListing,
        draft: BackupProtectionDraft,
        assessment: ScamRiskAssessment,
        existingConversation: Conversation?,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val vehicleName = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title
        }
        val summaryMsg = BackupProtectionEngine.formatChatSummary(
            vehicleTitle = vehicleName,
            draft = draft,
            assessment = assessment
        )
        viewModelScope.launch {
            val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName
                ?: "Buyer"
            val result = if (existingConversation != null) {
                messagingRepository.sendMessage(
                    conversationId = existingConversation.id,
                    senderName = senderName,
                    participantIds = existingConversation.participantIds,
                    text = summaryMsg
                )
            } else {
                messagingRepository.startOrSendInquiry(
                    listing = listing,
                    buyerName = senderName,
                    initialMessage = summaryMsg
                ).map { Unit }
            }
            if (result.isSuccess) {
                _actionMessage.value = "Backup Protection Plan shared in chat!"
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not share Backup Protection Plan"
            }
            onDone(result)
        }
    }

    fun confirmVehicleSale(
        listing: CarListing?,
        existingConfirmation: VehicleSaleConfirmation?,
        buyerId: String,
        buyerName: String,
        sellerId: String,
        sellerName: String,
        agreedPriceUsd: Long,
        paymentMethod: String,
        preSigningNote: String? = null,
        onDone: (Result<VehicleSaleConfirmation>) -> Unit = {}
    ) {
        val repo = saleConfirmationRepository ?: run {
            val err = IllegalStateException("Sale confirmation service is unavailable.")
            _actionMessage.value = err.message
            onDone(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _saleActionBusy.value = true
            val result = repo.confirmVehicleSale(
                listing = listing,
                existingConfirmation = existingConfirmation,
                buyerId = buyerId,
                buyerName = buyerName,
                sellerId = sellerId,
                sellerName = sellerName,
                agreedPriceUsd = agreedPriceUsd,
                paymentMethod = paymentMethod
            )
            result.onSuccess { confirmation ->
                val priceStr = NumberFormat.getCurrencyInstance(Locale.US).apply {
                    maximumFractionDigits = 0
                }.format(confirmation.agreedPriceUsd)
                val noteSuffix = preSigningNote?.trim()?.takeIf { it.isNotEmpty() }?.let { " $it" } ?: ""
                val summaryMsg = (if (SaleConfirmationHelpers.isCompleted(confirmation)) {
                    "Confirmed vehicle sale for $priceStr (${confirmation.paymentMethod}). Digital Vehicle Sale Certificate ${confirmation.certificateCode ?: "ISSUED"} generated and listing marked Sold.$noteSuffix"
                } else {
                    val waitingRole = if (confirmation.status == "pending_seller") "seller" else "buyer"
                    "Confirmed vehicle sale for $priceStr (${confirmation.paymentMethod}).$noteSuffix Waiting for $waitingRole confirmation to finalize sale and generate certificate."
                }).take(1000)
                val convId = SaleConfirmationHelpers.resolveSaleId(confirmation.listingId, confirmation.buyerId)
                val hasConversation = (conversationsState.value as? UiState.Success)?.data
                    ?.any { it.id == convId } == true
                if (currentUserId == confirmation.buyerId && listing != null && !hasConversation) {
                    messagingRepository.startOrSendInquiry(
                        listing = listing,
                        buyerName = confirmation.buyerName,
                        initialMessage = summaryMsg
                    )
                } else if (hasConversation || currentUserId == confirmation.sellerId) {
                    val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                        ?: Firebase.auth.currentUser?.displayName
                        ?: if (currentUserId == confirmation.sellerId) confirmation.sellerName else confirmation.buyerName
                    messagingRepository.sendMessage(
                        conversationId = convId,
                        senderName = senderName,
                        participantIds = confirmation.participantIds,
                        text = summaryMsg
                    )
                }
                _actionMessage.value = if (SaleConfirmationHelpers.isCompleted(confirmation)) {
                    "Sale finalized — Digital Certificate issued & listing marked Sold!"
                } else {
                    "Your confirmation was recorded — waiting for the other party to confirm."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not confirm vehicle sale"
            }
            _saleActionBusy.value = false
            onDone(result)
        }
    }

    fun withdrawSaleConfirmation(
        saleId: String,
        listingId: String,
        buyerId: String,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val repo = saleConfirmationRepository ?: return
        viewModelScope.launch {
            _saleActionBusy.value = true
            val result = repo.withdrawSaleConfirmation(saleId)
            result.onSuccess {
                val convId = SaleConfirmationHelpers.resolveSaleId(listingId, buyerId)
                val existingConv = (conversationsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.id == convId }
                if (existingConv != null) {
                    val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
                        ?: Firebase.auth.currentUser?.displayName
                        ?: "Member"
                    messagingRepository.sendMessage(
                        conversationId = convId,
                        senderName = senderName,
                        participantIds = existingConv.participantIds,
                        text = "Withdrew pending sale confirmation."
                    )
                }
                _actionMessage.value = "Sale confirmation withdrawn"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to withdraw sale confirmation"
            }
            _saleActionBusy.value = false
            onDone(result)
        }
    }

    fun markListingSold(listingId: String) {
        viewModelScope.launch {
            val result = listingRepository.markListingSold(listingId)
            _actionMessage.value = if (result.isSuccess) "Marked as sold" else "Failed to mark as sold"
        }
    }

    fun updateActiveListing(
        listingId: String,
        price: Long,
        mileage: Long,
        condition: String,
        description: String,
        updatedGallerySlots: List<EditableGallerySlot>? = null,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = listingRepository.updateActiveListing(
                listingId = listingId,
                price = price,
                mileage = mileage,
                condition = condition,
                description = description,
                updatedGallerySlots = updatedGallerySlots
            )
            if (result.isSuccess && updatedGallerySlots != null) {
                loadListingGallery(listingId, forceRefresh = true)
            }
            _actionMessage.value = if (result.isSuccess) {
                "Listing updated!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to update listing"
            }
            onDone(result)
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            val result = listingRepository.deleteListing(listingId)
            _actionMessage.value = if (result.isSuccess) "Listing removed" else "Failed to delete listing"
        }
    }

    fun startConversationWithSeller(
        listing: CarListing,
        initialMessage: String,
        onFailure: (Throwable) -> Unit = {},
        onOpened: (String) -> Unit
    ) {
        val buyerName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Interested Buyer"
        viewModelScope.launch {
            val result = messagingRepository.startOrSendInquiry(
                listing = listing,
                buyerName = buyerName,
                initialMessage = initialMessage
            )
            result.onSuccess { convId ->
                onOpened(convId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not start conversation"
                onFailure(err)
            }
        }
    }

    fun submitSellerReview(
        listing: CarListing,
        rating: Int,
        comment: String,
        transactionOutcome: String,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val reviewerName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Local Lemon Car Buyer"
        viewModelScope.launch {
            val result = reviewRepository.submitReview(
                listing = listing,
                reviewerName = reviewerName,
                rating = rating,
                comment = comment,
                transactionOutcome = transactionOutcome
            )
            _actionMessage.value = if (result.isSuccess) {
                "Seller review saved!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to submit review"
            }
            onDone(result)
        }
    }

    fun deleteSellerReview(reviewId: String) {
        viewModelScope.launch {
            val result = reviewRepository.deleteReview(reviewId)
            _actionMessage.value = if (result.isSuccess) {
                "Review deleted"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to delete review"
            }
        }
    }

    fun findListingById(listingId: String): CarListing? {
        val active = (activeListingsState.value as? UiState.Success)?.data.orEmpty()
        val mine = (myListingsState.value as? UiState.Success)?.data.orEmpty()
        return active.firstOrNull { it.id == listingId } ?: mine.firstOrNull { it.id == listingId }
    }

    fun startVideoCall(
        listingId: String,
        listingTitle: String,
        listingPrice: Long,
        calleeId: String,
        calleeName: String,
        onStarted: (String) -> Unit
    ) {
        val repo = videoCallRepository ?: run {
            _actionMessage.value = "Video calling is unavailable right now."
            return
        }
        val callerName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Local Lemon Car Member"
        viewModelScope.launch {
            val result = repo.createOutgoingCall(
                listingId = listingId,
                listingTitle = listingTitle,
                listingPrice = listingPrice,
                callerName = callerName,
                calleeId = calleeId,
                calleeName = calleeName
            )
            result.onSuccess { callId ->
                onStarted(callId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not start video call"
            }
        }
    }

    fun declineIncomingCall(callId: String) {
        val repo = videoCallRepository ?: return
        viewModelScope.launch {
            repo.updateCallStatus(callId, VideoCallStatus.DECLINED)
        }
    }

    suspend fun fetchListingById(listingId: String): CarListing? {
        findListingById(listingId)?.let { return it }
        return listingRepository.getListing(listingId).getOrNull()
    }

    fun saveSellerTitlePrep(
        prep: SellerTitlePrep,
        successMessage: String = "First-time MSO title checklist saved!",
        onResult: (Result<String>) -> Unit = {}
    ) {
        val repo = sellerTitlePrepRepository ?: run {
            val err = IllegalStateException("Title readiness sync is unavailable right now.")
            _actionMessage.value = err.message
            onResult(Result.failure(err))
            return
        }
        val normalized = FirstTimeTitleComplianceEngine.normalizePrep(prep.copy(sellerId = currentUserId))
        val key = normalized.effectivePrepId()
        viewModelScope.launch {
            if (key.isNotBlank()) {
                _optimisticTitlePreps.value = _optimisticTitlePreps.value + (key to normalized)
            }
            _titlePrepBusy.value = true
            val result = repo.saveTitlePrep(normalized)
            _titlePrepBusy.value = false
            if (key.isNotBlank()) {
                _optimisticTitlePreps.value = _optimisticTitlePreps.value - key
            }
            if (result.isSuccess) {
                _actionMessage.value = successMessage
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Failed to save title readiness checklist."
            }
            onResult(result)
        }
    }

    fun toggleChecklistItem(
        prep: SellerTitlePrep,
        itemId: String,
        completed: Boolean? = null,
        itemNote: String? = null
    ) {
        val repo = sellerTitlePrepRepository ?: run {
            _actionMessage.value = "Title readiness sync is unavailable right now."
            return
        }
        val nextIds = when (completed) {
            true -> (prep.completedItemIds + itemId).distinct()
            false -> prep.completedItemIds - itemId
            null -> if (itemId in prep.completedItemIds) {
                prep.completedItemIds - itemId
            } else {
                prep.completedItemIds + itemId
            }
        }
        val nextNotes = if (itemNote != null) {
            val trimmed = itemNote.trim().take(250)
            if (trimmed.isEmpty()) prep.itemNotes - itemId else prep.itemNotes + (itemId to trimmed)
        } else {
            prep.itemNotes
        }
        val optimistic = FirstTimeTitleComplianceEngine.normalizePrep(
            prep.copy(
                sellerId = currentUserId,
                completedItemIds = nextIds,
                itemNotes = nextNotes
            )
        )
        val key = optimistic.effectivePrepId()
        viewModelScope.launch {
            if (key.isNotBlank()) {
                _optimisticTitlePreps.value = _optimisticTitlePreps.value + (key to optimistic)
            }
            val result = repo.toggleChecklistItem(
                prep = prep,
                itemId = itemId,
                completed = completed,
                itemNote = itemNote
            )
            if (key.isNotBlank()) {
                _optimisticTitlePreps.value = _optimisticTitlePreps.value - key
            }
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update checklist item."
            }
        }
    }

    fun syncBadgeToListing(
        prep: SellerTitlePrep,
        listingId: String? = prep.listingId,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val repo = sellerTitlePrepRepository ?: run {
            val err = IllegalStateException("Title readiness sync is unavailable right now.")
            _actionMessage.value = err.message
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _titlePrepBusy.value = true
            val result = repo.syncBadgeToListing(prep, listingId)
            _titlePrepBusy.value = false
            if (result.isSuccess) {
                _actionMessage.value = "Listing title readiness badge synced."
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Failed to sync badge to listing."
            }
            onResult(result)
        }
    }

    fun deleteSellerTitlePrep(prep: SellerTitlePrep) {
        val repo = sellerTitlePrepRepository ?: return
        val targetId = prep.effectivePrepId()
        if (targetId.isBlank()) return
        viewModelScope.launch {
            _titlePrepBusy.value = true
            val result = repo.deleteTitlePrep(targetId, prep.listingId)
            _titlePrepBusy.value = false
            _actionMessage.value = if (result.isSuccess) {
                "Title readiness checklist removed."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not delete title checklist."
            }
        }
    }

    fun saveTitleDeadline(prep: SellerTitlePrep, item: com.example.data.model.TitleDeadlineItem) {
        val updated = com.example.data.model.TitleDeadlineEngine.saveDeadline(prep, item)
        saveSellerTitlePrep(updated, successMessage = "Deadline scheduled & reminders set")
    }

    fun removeTitleDeadline(prep: SellerTitlePrep, deadlineId: String) {
        val updated = com.example.data.model.TitleDeadlineEngine.removeDeadline(prep, deadlineId)
        saveSellerTitlePrep(updated, successMessage = "Deadline removed")
    }

    fun toggleTitleDeadlineDone(prep: SellerTitlePrep, deadlineId: String) {
        val updated = com.example.data.model.TitleDeadlineEngine.toggleDeadline(prep, deadlineId)
        saveSellerTitlePrep(updated, successMessage = "Deadline updated")
    }

    // --- DriveSure Pre-Purchase Vehicle Inspections ---

    private fun currentUserDisplayName(): String =
        userProfile.value?.displayName?.takeIf { it.isNotBlank() } ?: "User"

    fun requestDriveSureInspection(
        listing: CarListing,
        proposedDateTimeLabel: String,
        proposedLocation: String,
        buyerMessage: String,
        closingRoomId: String? = null,
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository
        if (repo == null) {
            val err = IllegalStateException("Inspection sync is unavailable right now.")
            _actionMessage.value = err.message
            onComplete?.invoke(Result.failure(err))
            return
        }
        val validationError = DriveSureInspectionEngine.validateRequestInput(
            proposedDateTimeLabel = proposedDateTimeLabel,
            proposedLocation = proposedLocation
        )
        if (validationError != null) {
            _actionMessage.value = validationError
            onComplete?.invoke(Result.failure(IllegalArgumentException(validationError)))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val newReq = DriveSureInspectionEngine.buildNewRequest(
                listing = listing,
                buyerId = currentUserId,
                buyerName = currentUserDisplayName(),
                proposedDateTimeLabel = proposedDateTimeLabel,
                proposedLocation = proposedLocation,
                buyerMessage = buyerMessage,
                closingRoomId = closingRoomId
            )
            val result = repo.createRequest(newReq)
            result
                .onSuccess { _actionMessage.value = "Inspection request sent to seller." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not submit inspection request." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun acceptDriveSureInspection(
        inspection: DriveSureInspection,
        note: String = "",
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyAccept(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            note = note
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not accept inspection time."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.acceptProposal(updated)
            result
                .onSuccess { _actionMessage.value = "Inspection time accepted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not accept inspection time." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun counterDriveSureInspection(
        inspection: DriveSureInspection,
        proposedDateTimeLabel: String,
        proposedLocation: String,
        note: String,
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyCounterProposal(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            proposedDateTimeLabel = proposedDateTimeLabel,
            proposedLocation = proposedLocation,
            note = note
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not propose a different time."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.counterProposal(updated)
            result
                .onSuccess { _actionMessage.value = "Updated inspection time proposed." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not propose a different time." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun declineDriveSureInspection(
        inspection: DriveSureInspection,
        reason: String,
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyDecline(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            reason = reason
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not decline request."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.declineOrCancel(updated)
            result
                .onSuccess { _actionMessage.value = "Inspection request declined." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not decline request." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun cancelDriveSureInspection(
        inspection: DriveSureInspection,
        reason: String = "",
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyCancel(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            reason = reason
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not cancel request."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.declineOrCancel(updated)
            result
                .onSuccess { _actionMessage.value = "Inspection request cancelled." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not cancel request." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun saveDriveSureChecklistDraft(
        inspection: DriveSureInspection,
        inspectorName: String,
        inspectorCredentials: String,
        checklistItems: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>,
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyChecklistDraft(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            inspectorName = inspectorName,
            inspectorCredentials = inspectorCredentials,
            checklistItems = checklistItems,
            photos = photos
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not save checklist draft."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.saveChecklistDraft(updated)
            result
                .onSuccess { _actionMessage.value = "Inspection draft saved." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not save checklist draft." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun finalizeDriveSureInspection(
        inspection: DriveSureInspection,
        inspectorName: String,
        inspectorCredentials: String,
        checklistItems: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>,
        disclaimerAcknowledged: Boolean,
        onComplete: ((Result<DriveSureInspection>) -> Unit)? = null
    ) {
        val repo = inspectionRepository ?: return
        val updatedResult = DriveSureInspectionEngine.applyFinalize(
            current = inspection,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            inspectorName = inspectorName,
            inspectorCredentials = inspectorCredentials,
            checklistItems = checklistItems,
            photos = photos,
            disclaimerAcknowledged = disclaimerAcknowledged
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not finalize inspection report."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _inspectionActionBusy.value = true
            val result = repo.finalizeReport(updated)
            result
                .onSuccess { _actionMessage.value = "DriveSure Inspection report finalized." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not finalize inspection report." }
            _inspectionActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun linkInspectionToClosingRoom(inspection: DriveSureInspection, closingRoomId: String) {
        val repo = inspectionRepository ?: return
        if (inspection.closingRoomId == closingRoomId || inspection.statusEnum().isTerminal) return
        viewModelScope.launch {
            repo.linkClosingRoom(inspection.effectiveId(), closingRoomId)
        }
    }

    fun submitDealDeskOffer(
        listing: CarListing,
        conversationId: String,
        input: DealOfferDraftInput,
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val createdResult = DealDeskEngine.createInitialOffer(
            listing = listing,
            buyerId = currentUserId,
            buyerName = currentUserDisplayName(),
            conversationId = conversationId,
            input = input
        )
        val created = createdResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not submit Deal Desk offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.createOffer(created)
            result
                .onSuccess { _actionMessage.value = "Deal Desk offer submitted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not submit Deal Desk offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun submitRevisedDealDeskOffer(
        deal: DealDeskNegotiation,
        input: DealOfferDraftInput,
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyRevisedOffer(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            input = input
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not submit revised offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.submitRevisedOffer(updated)
            result
                .onSuccess { _actionMessage.value = "Revised offer v${updated.currentVersionNumber} submitted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not submit revised offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun counterDealDeskOffer(
        deal: DealDeskNegotiation,
        input: DealOfferDraftInput,
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyCounter(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            input = input
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not submit counter-offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.counterOffer(updated)
            result
                .onSuccess { _actionMessage.value = "Counter-offer v${updated.currentVersionNumber} sent." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not submit counter-offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun acceptDealDeskOffer(
        deal: DealDeskNegotiation,
        note: String = "",
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyAccept(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            note = note
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not accept offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.acceptOffer(updated)
            result
                .onSuccess { _actionMessage.value = "Offer accepted. Informational summary generated." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not accept offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun declineDealDeskOffer(
        deal: DealDeskNegotiation,
        reason: String = "",
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyDecline(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            reason = reason
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not decline offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.declineOrWithdraw(updated)
            result
                .onSuccess { _actionMessage.value = "Offer declined." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not decline offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun withdrawDealDeskOffer(
        deal: DealDeskNegotiation,
        reason: String = "",
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyWithdraw(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            reason = reason
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not withdraw offer."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.declineOrWithdraw(updated)
            result
                .onSuccess { _actionMessage.value = "Offer withdrawn." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not withdraw offer." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun cancelDealDeskTitleContingency(
        deal: DealDeskNegotiation,
        reason: String,
        onComplete: ((Result<DealDeskNegotiation>) -> Unit)? = null
    ) {
        val repo = dealDeskRepository ?: return
        val updatedResult = DealDeskEngine.applyCancelTitleContingency(
            current = deal,
            actorUid = currentUserId,
            actorName = currentUserDisplayName(),
            reason = reason
        )
        val updated = updatedResult.getOrElse { err ->
            _actionMessage.value = err.localizedMessage ?: "Could not cancel under clean-title contingency."
            onComplete?.invoke(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _dealDeskActionBusy.value = true
            val result = repo.cancelUnderTitleContingency(updated)
            result
                .onSuccess { cancelledDeal ->
                    val linkedRoom = closingRooms.value.firstOrNull { room ->
                        (!cancelledDeal.closingRoomId.isNullOrBlank() && room.effectiveRoomId() == cancelledDeal.closingRoomId) ||
                            room.dealDeskId == cancelledDeal.effectiveId()
                    }
                    if (linkedRoom != null && closingRoomRepository != null) {
                        val syncedRoom = DealDeskClosingHandoffEngine.syncTitleContingencyCancellation(
                            currentRoom = linkedRoom,
                            deal = cancelledDeal
                        )
                        closingRoomRepository.saveClosingRoom(syncedRoom)
                    }
                    _actionMessage.value = if (linkedRoom != null) {
                        "Terms cancelled under clean-title contingency. Linked Closing Room paused."
                    } else {
                        "Terms cancelled under clean-title contingency."
                    }
                }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Could not cancel under clean-title contingency." }
            _dealDeskActionBusy.value = false
            onComplete?.invoke(result)
        }
    }

    fun openOrCreateClosingRoomFromDealDesk(
        deal: DealDeskNegotiation,
        listing: CarListing?,
        onRoomReady: (ClosingRoom) -> Unit
    ) {
        if (deal.statusEnum() != DealDeskStatus.ACCEPTED) {
            _actionMessage.value = "Only accepted Deal Desk terms can open a Closing Room."
            return
        }
        viewModelScope.launch {
            _closingRoomBusy.value = true
            val resolvedListing = listing ?: deal.listingId.takeIf { it.isNotBlank() }?.let { fetchListingById(it) }
            val existingRoom = closingRooms.value.firstOrNull { room ->
                (!deal.closingRoomId.isNullOrBlank() && room.effectiveRoomId() == deal.closingRoomId) ||
                    room.dealDeskId == deal.effectiveId() ||
                    (deal.listingId.isNotBlank() && room.listingId == deal.listingId &&
                        deal.buyerId in room.participantIds && deal.sellerId in room.participantIds)
            }
            val originState = existingRoom?.originStateCode
                ?: resolveSupportedStateCode(resolvedListing?.city.orEmpty(), "CA")
            val destState = existingRoom?.destinationStateCode
                ?: resolveSupportedStateCode(locationFilter.value.cityLabel, originState)

            val preparedRoom = DealDeskClosingHandoffEngine.buildClosingRoomFromAcceptedDeal(
                deal = deal,
                listing = resolvedListing,
                actorUid = currentUserId,
                originStateCode = originState,
                destinationStateCode = destState,
                existingRoom = existingRoom
            ).getOrElse { err ->
                _closingRoomBusy.value = false
                _actionMessage.value = err.localizedMessage ?: "Could not prepare Closing Room from Deal Desk."
                return@launch
            }

            val shouldPersistRoom = existingRoom == null ||
                DealDeskClosingHandoffEngine.canSyncAcceptedDeal(existingRoom, deal)
            val savedRoom = if (shouldPersistRoom && closingRoomRepository != null) {
                closingRoomRepository.saveClosingRoom(preparedRoom).getOrElse { err ->
                    _closingRoomBusy.value = false
                    _actionMessage.value = err.localizedMessage ?: "Could not sync Closing Room."
                    return@launch
                }
            } else {
                preparedRoom
            }

            val roomId = savedRoom.effectiveRoomId()
            if (dealDeskRepository != null && deal.closingRoomId != roomId) {
                val linkedDeal = DealDeskEngine.applyLinkClosingRoom(
                    current = deal,
                    closingRoomId = roomId,
                    roomCode = savedRoom.roomCode,
                    actorUid = currentUserId,
                    actorName = currentUserDisplayName()
                ).getOrNull()
                if (linkedDeal != null) {
                    dealDeskRepository.linkClosingRoom(linkedDeal)
                }
            }

            _closingRoomBusy.value = false
            _actionMessage.value = "Closing Room ${savedRoom.roomCode} synced with Deal Desk v${deal.currentVersionNumber}!"
            onRoomReady(savedRoom)
        }
    }

    // --- Listing Multi-Photo Gallery, Dealer Portal Bulk Operations & Synced Test-Drive Appointments ---

    fun loadListingGallery(listingId: String, forceRefresh: Boolean = false) {
        if (listingId.isBlank()) return
        if (!forceRefresh && _listingGalleriesCache.value.containsKey(listingId)) return
        viewModelScope.launch {
            listingRepository.getListingGallery(listingId).onSuccess { slots ->
                _listingGalleriesCache.update { current ->
                    current + (listingId to slots)
                }
            }
        }
    }

    suspend fun loadListingGalleryForEditor(
        listingId: String,
        coverPhotoBase64: String?
    ): List<EditableGallerySlot> {
        val slots = listingRepository.getListingGallery(listingId).getOrElse {
            _listingGalleriesCache.value[listingId].orEmpty()
        }
        _listingGalleriesCache.update { current -> current + (listingId to slots) }
        return GuidedPhotoSlotEngine.initialEditableSlots(
            coverPhotoBase64 = coverPhotoBase64,
            existingSubcollectionSlots = slots
        )
    }

    fun bulkCreateDealerListings(
        rows: List<BulkVehicleDraftRow>,
        onComplete: (Result<List<String>>) -> Unit = {}
    ) {
        val dealer = myDealership.value
        val sellerName = dealer?.name?.takeIf { it.isNotBlank() } ?: currentUserDisplayName()
        val loc = locationFilter.value
        viewModelScope.launch {
            _bulkActionBusy.value = true
            val result = listingRepository.bulkCreateDealerListings(
                sellerName = sellerName,
                dealerProfile = dealer,
                rows = rows,
                latitude = loc.latitude,
                longitude = loc.longitude,
                sellerVerified = isCurrentUserVerified.value
            )
            _bulkActionBusy.value = false
            result.onSuccess { created ->
                _actionMessage.value = "Published ${created.size} vehicle(s) to your lot!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to publish bulk inventory."
            }
            onComplete(result)
        }
    }

    fun batchUpdateDealerListings(
        listings: List<CarListing>,
        priceMode: BulkPriceAdjustmentMode? = null,
        priceValue: Long? = null,
        linkToDealership: Boolean = false,
        applyWarrantyLabel: String? = null,
        clearWarrantyLabel: Boolean = false,
        markSold: Boolean = false,
        onComplete: (Result<Int>) -> Unit = {}
    ) {
        viewModelScope.launch {
            _bulkActionBusy.value = true
            val result = listingRepository.batchUpdateDealerListings(
                listings = listings,
                priceMode = priceMode,
                priceValue = priceValue,
                dealerProfile = myDealership.value,
                linkToDealership = linkToDealership,
                applyWarrantyLabel = applyWarrantyLabel,
                clearWarrantyLabel = clearWarrantyLabel,
                markSold = markSold
            )
            _bulkActionBusy.value = false
            result.onSuccess { count ->
                _actionMessage.value = if (markSold) {
                    "Marked $count vehicle(s) as sold."
                } else {
                    "Updated $count vehicle(s) in batch."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Batch update failed."
            }
            onComplete(result)
        }
    }

    fun proposeOrReRequestTestDrive(
        listing: CarListing,
        scheduledDateLabel: String,
        timeWindowLabel: String,
        meetupLocation: String,
        buyerNote: String,
        hasTradeIn: Boolean,
        tradeInSummary: String?,
        existingAppointment: TestDriveAppointment? = null,
        onComplete: (Result<String>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: run {
            val err = IllegalStateException("Test-drive scheduling is unavailable right now.")
            _actionMessage.value = err.message
            onComplete(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.proposeOrReRequestAppointment(
                listingId = listing.id,
                vehicleTitle = listing.title,
                listingPrice = listing.price,
                dealerId = listing.dealerId,
                dealerName = listing.dealerName,
                buyerName = existingAppointment?.buyerName ?: currentUserDisplayName(),
                sellerId = listing.sellerId,
                sellerName = listing.sellerName,
                scheduledDateLabel = scheduledDateLabel,
                timeWindowLabel = timeWindowLabel,
                meetupLocation = meetupLocation,
                buyerNote = buyerNote,
                hasTradeIn = hasTradeIn,
                tradeInSummary = tradeInSummary,
                existingAppointment = existingAppointment
            )
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = if (existingAppointment == null) {
                    "Test-drive request sent & synced to chat!"
                } else {
                    "New test-drive time proposed!"
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not schedule test drive."
            }
            onComplete(result)
        }
    }

    fun rescheduleTestDrive(
        appointment: TestDriveAppointment,
        scheduledDateLabel: String,
        timeWindowLabel: String,
        meetupLocation: String,
        responseNote: String,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: return
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.rescheduleAppointment(
                appointment = appointment,
                scheduledDateLabel = scheduledDateLabel,
                timeWindowLabel = timeWindowLabel,
                meetupLocation = meetupLocation,
                responseNote = responseNote
            )
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Proposed new appointment time."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not propose new time."
            }
            onComplete(result)
        }
    }

    fun confirmTestDrive(
        appointment: TestDriveAppointment,
        responseNote: String = "Confirmed — see you at the showroom!",
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: return
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.confirmAppointment(appointment, responseNote)
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Test drive confirmed! Add it to your calendar."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not confirm test drive."
            }
            onComplete(result)
        }
    }

    fun declineTestDrive(
        appointment: TestDriveAppointment,
        responseNote: String = "Slot unavailable — please propose another time.",
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: return
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.declineAppointment(appointment, responseNote)
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Appointment declined."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not decline appointment."
            }
            onComplete(result)
        }
    }

    fun cancelTestDrive(
        appointment: TestDriveAppointment,
        responseNote: String = "Cancelled by buyer.",
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: return
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.cancelAppointment(appointment, responseNote)
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Test-drive appointment cancelled."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not cancel appointment."
            }
            onComplete(result)
        }
    }

    fun completeTestDrive(
        appointment: TestDriveAppointment,
        responseNote: String = "Test drive completed.",
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = testDriveRepository ?: return
        viewModelScope.launch {
            _testDriveActionBusy.value = true
            val result = repo.completeAppointment(appointment, responseNote)
            _testDriveActionBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Marked test drive as completed."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update appointment."
            }
            onComplete(result)
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapFirestoreError(error, fallbackError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }

    private fun unwrapFirestoreError(error: Throwable, tagContext: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error in $tagContext", rootError)
        return rootError
    }
}
