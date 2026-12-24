package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AuctionProxyBid
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.ChatMessage
import com.example.data.model.ClosingRoom
import com.example.data.model.Conversation
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealOfferDraftInput
import com.example.data.model.DeliveryMethod
import com.example.data.model.DriveSureInspection
import com.example.data.model.InspectionChecklistItem
import com.example.data.model.InspectionPhoto
import com.example.data.model.InsuranceSummaryDocument
import com.example.data.model.InsuranceSummaryDocumentCodec
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.RegistrationFeeBreakdown
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.ScamRiskAssessment
import com.example.data.model.SellerRatingSummary
import com.example.data.model.TestDriveAppointment
import com.example.data.model.TestDriveEngine
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsurancePass
import com.example.data.model.UiState
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleSaleConfirmation
import com.example.data.repository.MessagingRepository
import com.example.data.repository.TransitInsuranceRepository
import com.example.ui.components.BackupProtectionBannerCard
import com.example.ui.components.BackupProtectionConfiguratorSheet
import com.example.ui.components.BackupProtectionPdfDialog
import com.example.ui.components.CarPhoto
import com.example.ui.components.ClosingHandoffBannerCard
import com.example.ui.components.ConfirmVehicleSaleDialog
import com.example.ui.components.DealDeskBannerCard
import com.example.ui.components.DealDeskSheet
import com.example.ui.components.DigitalSaleCertificateDialog
import com.example.ui.components.DriveSureInspectionBanner
import com.example.ui.components.DriveSureInspectionSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EscrowDepositTrackerCard
import com.example.ui.components.Formatters
import com.example.ui.components.GenerateInsuranceFromSaleDialog
import com.example.ui.components.LiveAuctionArenaDialog
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.components.MessagingSaleConfirmationCard
import com.example.ui.components.PdfInsuranceFullPreviewDialog
import com.example.ui.components.PdfLikeInsuranceDocumentCard
import com.example.ui.components.PrintableTransitPassDialog
import com.example.ui.components.RegistrationPrepBannerCard
import com.example.ui.components.RegistrationPrepModalSheet
import com.example.ui.components.SellerRatingPill
import com.example.ui.components.SellerVerifiedBadge
import com.example.ui.components.TestDriveAppointmentBannerCard
import com.example.ui.components.TestDriveScheduleSheet
import com.example.ui.components.TitleClosingWizardSheet
import com.example.ui.components.TransitInsuranceBannerCard
import com.example.ui.components.TransitInsuranceFlowSheet
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

object ListingInquiryHelper {
    private const val MAX_MESSAGE_LENGTH = 1000

    fun resolveConversationId(listingId: String, buyerId: String): String =
        "${listingId}_${buyerId}".take(128)

    fun buildQuickQuestions(listing: CarListing): List<String> {
        val vehicleName = listOf(
            listing.year.takeIf { it > 0L }?.toString(),
            listing.make.takeIf { it.isNotBlank() },
            listing.model.takeIf { it.isNotBlank() }
        ).filterNotNull().joinToString(" ").ifBlank { listing.title }

        val questions = mutableListOf(
            "Hi! Is the $vehicleName still available?",
            if (listing.city.isNotBlank()) {
                "Can I schedule a test drive in ${listing.city}?"
            } else {
                "Can I schedule a local test drive this week?"
            }
        )
        if (listing.vin.isNullOrBlank()) {
            questions.add("Could you share the 17-character VIN or vehicle history report for $vehicleName?")
        } else {
            questions.add("Do you have recent maintenance or service records for $vehicleName?")
        }
        val firstPayment = listing.effectivePaymentMethods().firstOrNull()
        if (!firstPayment.isNullOrBlank()) {
            questions.add("Would you take $firstPayment at a local bank or public meetup?")
        }
        return questions
    }

    fun formatInquiryWithPaymentPreference(
        rawMessage: String,
        selectedPaymentMethod: String?,
        includePaymentTag: Boolean
    ): String {
        val trimmed = rawMessage.trim().take(MAX_MESSAGE_LENGTH)
        if (trimmed.isEmpty() || !includePaymentTag || selectedPaymentMethod.isNullOrBlank()) {
            return trimmed
        }
        if (trimmed.contains(selectedPaymentMethod, ignoreCase = true)) {
            return trimmed
        }
        val suffix = " (Preferred payment: $selectedPaymentMethod)"
        val maxBodyLen = (MAX_MESSAGE_LENGTH - suffix.length).coerceAtLeast(1)
        return trimmed.take(maxBodyLen) + suffix
    }
}

@Composable
fun ListingMessagingScreen(
    listingId: String,
    initialPrefill: String,
    mainViewModel: MainViewModel,
    messagingRepository: MessagingRepository,
    currentUserName: String,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onStartVideoCall: ((listingId: String, listingTitle: String, listingPrice: Long, calleeId: String, calleeName: String) -> Unit)? = null,
    onOpenDirections: ((listingId: String, conversationId: String) -> Unit)? = null
) {
    val conversationsState by mainViewModel.conversationsState.collectAsStateWithLifecycle()
    val sellerRatingsMap by mainViewModel.sellerRatingsMap.collectAsStateWithLifecycle()
    val verifiedSellerIds by mainViewModel.verifiedSellerIds.collectAsStateWithLifecycle()
    val transitPassesState by mainViewModel.transitPassesState.collectAsStateWithLifecycle()
    val transitActionBusy by mainViewModel.transitActionBusy.collectAsStateWithLifecycle()
    val saleConfirmationsState by mainViewModel.saleConfirmationsState.collectAsStateWithLifecycle()
    val saleActionBusy by mainViewModel.saleActionBusy.collectAsStateWithLifecycle()
    val registrationDrafts by mainViewModel.registrationDrafts.collectAsStateWithLifecycle()
    val backupProtectionDrafts by mainViewModel.backupProtectionDrafts.collectAsStateWithLifecycle()
    val auctions by mainViewModel.auctions.collectAsStateWithLifecycle()
    val myProxyBids by mainViewModel.myProxyBids.collectAsStateWithLifecycle()
    val closingRooms by mainViewModel.closingRooms.collectAsStateWithLifecycle()
    val closingRoomBusy by mainViewModel.closingRoomBusy.collectAsStateWithLifecycle()
    val inspections by mainViewModel.inspections.collectAsStateWithLifecycle()
    val inspectionBusy by mainViewModel.inspectionActionBusy.collectAsStateWithLifecycle()
    val dealDesks by mainViewModel.dealDesks.collectAsStateWithLifecycle()
    val dealDeskBusy by mainViewModel.dealDeskActionBusy.collectAsStateWithLifecycle()
    val testDriveAppointments by mainViewModel.testDriveAppointments.collectAsStateWithLifecycle()
    val testDriveBusy by mainViewModel.testDriveActionBusy.collectAsStateWithLifecycle()

    var listing by remember(listingId) { mutableStateOf<CarListing?>(mainViewModel.findListingById(listingId)) }
    var isLoadingListing by remember(listingId) { mutableStateOf(listing == null) }

    LaunchedEffect(listingId) {
        val fetched = mainViewModel.fetchListingById(listingId)
        if (fetched != null) {
            listing = fetched
        }
        isLoadingListing = false
    }

    val expectedConvId = remember(listingId, mainViewModel.currentUserId) {
        ListingInquiryHelper.resolveConversationId(listingId, mainViewModel.currentUserId)
    }
    val existingConversation = remember(conversationsState, expectedConvId, listingId, mainViewModel.currentUserId) {
        val list = (conversationsState as? UiState.Success)?.data.orEmpty()
        list.firstOrNull {
            it.id == expectedConvId ||
                (it.listingId == listingId && it.buyerId == mainViewModel.currentUserId)
        }
    }

    LaunchedEffect(existingConversation?.id, existingConversation?.updatedAt, existingConversation?.lastSenderId) {
        val activeConv = existingConversation ?: return@LaunchedEffect
        if (activeConv.id.isNotBlank()) {
            mainViewModel.markConversationRead(activeConv.id, activeConv.updatedAt)
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var extraOlderMessages by remember(existingConversation?.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var extraCursor by remember(existingConversation?.id) { mutableStateOf<DocumentSnapshot?>(null) }
    var extraHasMore by remember(existingConversation?.id) { mutableStateOf<Boolean?>(null) }
    var isLoadingMoreMessages by remember(existingConversation?.id) { mutableStateOf(false) }

    val firstMessagesPageState by produceState<UiState<com.example.data.model.FirestorePage<ChatMessage>>>(
        initialValue = if (existingConversation == null) {
            UiState.Success(com.example.data.model.FirestorePage(emptyList()))
        } else {
            UiState.Loading
        },
        key1 = existingConversation?.id,
        key2 = mainViewModel.currentUserId
    ) {
        val conv = existingConversation
        if (conv == null) {
            value = UiState.Success(com.example.data.model.FirestorePage(emptyList()))
        } else {
            value = UiState.Loading
            messagingRepository.observeMessagesPage(conv.id, mainViewModel.currentUserId)
                .catch { err ->
                    value = UiState.Error(err.localizedMessage ?: "Could not load conversation")
                }
                .collect { page ->
                    value = UiState.Success(page)
                }
        }
    }

    val liveMessagesState = remember(firstMessagesPageState, extraOlderMessages) {
        when (val pageState = firstMessagesPageState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> pageState
            is UiState.Success -> {
                val merged = (pageState.data.items + extraOlderMessages)
                    .distinctBy { it.id }
                    .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                UiState.Success(merged)
            }
        }
    }
    val hasMoreListingMessages = remember(firstMessagesPageState, extraHasMore, extraCursor) {
        val page = (firstMessagesPageState as? UiState.Success)?.data
        val hasMoreFlag = extraHasMore ?: (page?.hasMore == true)
        hasMoreFlag && (extraCursor != null || page?.lastVisible != null)
    }

    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

    val car = listing
    val sellerRating = car?.let { sellerRatingsMap[it.sellerId] }
    val isOwnListing = car != null && car.sellerId == mainViewModel.currentUserId
    val transitPasses = (transitPassesState as? UiState.Success)?.data.orEmpty()
    val expectedPassId = remember(listingId, mainViewModel.currentUserId) {
        TransitInsuranceRepository.resolvePassId(listingId, mainViewModel.currentUserId)
    }
    val matchingTransitPass = remember(transitPasses, expectedPassId, listingId, mainViewModel.currentUserId) {
        transitPasses.firstOrNull {
            it.id == expectedPassId || (it.listingId == listingId && it.buyerId == mainViewModel.currentUserId)
        }
    }
    val saleConfirmations = (saleConfirmationsState as? UiState.Success)?.data.orEmpty()
    val expectedSaleId = remember(listingId, mainViewModel.currentUserId) {
        SaleConfirmationHelpers.resolveSaleId(listingId, mainViewModel.currentUserId)
    }
    val matchingSaleConfirmation = remember(saleConfirmations, expectedSaleId, listingId, mainViewModel.currentUserId) {
        saleConfirmations.firstOrNull {
            it.id == expectedSaleId || (it.listingId == listingId && it.buyerId == mainViewModel.currentUserId)
        }
    }

    val matchingAuction = remember(auctions, listingId, car) {
        auctions.firstOrNull { it.listingId == listingId }
            ?: car?.let { c -> auctions.firstOrNull { it.vehicleTitle.contains(c.title, ignoreCase = true) } }
    }
    val expectedDealId = remember(listingId, mainViewModel.currentUserId) {
        DealDeskEngine.resolveDealId(listingId, mainViewModel.currentUserId)
    }
    val matchingDealDesk = remember(dealDesks, expectedDealId, listingId, mainViewModel.currentUserId) {
        dealDesks.firstOrNull { deal ->
            deal.effectiveId() == expectedDealId ||
                (deal.listingId == listingId && deal.buyerId == mainViewModel.currentUserId)
        }
    }
    val matchingClosingRoom = remember(closingRooms, matchingDealDesk, matchingAuction, listingId, mainViewModel.currentUserId) {
        matchingDealDesk?.closingRoomId?.takeIf { it.isNotBlank() }?.let { id ->
            closingRooms.firstOrNull { it.effectiveRoomId() == id }
        } ?: matchingDealDesk?.let { deal ->
            closingRooms.firstOrNull { it.dealDeskId == deal.effectiveId() }
        } ?: matchingAuction?.closingRoomId?.let { id ->
            closingRooms.firstOrNull { it.effectiveRoomId() == id }
        } ?: closingRooms.firstOrNull { it.listingId == listingId }
    }
    val matchingInspection = remember(inspections, listingId, mainViewModel.currentUserId) {
        inspections.firstOrNull { insp ->
            insp.listingId == listingId &&
                (insp.sellerId == mainViewModel.currentUserId || insp.buyerId == mainViewModel.currentUserId)
        }
    }
    val expectedAppointmentId = remember(listingId, mainViewModel.currentUserId) {
        TestDriveEngine.resolveAppointmentId(listingId, mainViewModel.currentUserId)
    }
    val matchingTestDrive = remember(testDriveAppointments, expectedAppointmentId, listingId, mainViewModel.currentUserId) {
        testDriveAppointments.firstOrNull { appt ->
            appt.effectiveId() == expectedAppointmentId ||
                (appt.listingId == listingId && appt.buyerId == mainViewModel.currentUserId)
        }
    }
    val allConversationsList = (conversationsState as? UiState.Success)?.data.orEmpty()

    ListingMessagingScaffold(
        otherPartyName = existingConversation?.let {
            if (it.buyerId == mainViewModel.currentUserId) it.sellerName else it.buyerName
        } ?: car?.sellerName ?: stringResource(R.string.message_seller_screen_title),
        listing = car,
        conversation = existingConversation,
        sellerRating = sellerRating,
        verifiedSellerIds = verifiedSellerIds,
        currentUserId = mainViewModel.currentUserId,
        currentUserDisplayName = currentUserName,
        counterpartyId = car?.sellerId,
        counterpartyName = car?.sellerName,
        transitPass = matchingTransitPass,
        transitActionBusy = transitActionBusy,
        saleConfirmation = matchingSaleConfirmation,
        saleActionBusy = saleActionBusy,
        isLoading = isLoadingListing,
        isOwnListing = isOwnListing,
        messagesState = liveMessagesState,
        hasMoreMessages = hasMoreListingMessages,
        isLoadingMoreMessages = isLoadingMoreMessages,
        closingRoom = matchingClosingRoom,
        closingRooms = closingRooms,
        closingRoomBusy = closingRoomBusy,
        driveSureInspection = matchingInspection,
        inspectionBusy = inspectionBusy,
        onSubmitInspectionRequest = { dt, loc, msg ->
            car?.let { targetCar ->
                mainViewModel.requestDriveSureInspection(
                    listing = targetCar,
                    proposedDateTimeLabel = dt,
                    proposedLocation = loc,
                    buyerMessage = msg,
                    closingRoomId = matchingClosingRoom?.effectiveRoomId()
                )
            }
        },
        onAcceptInspection = { insp, note -> mainViewModel.acceptDriveSureInspection(insp, note) },
        onCounterInspection = { insp, dt, loc, note -> mainViewModel.counterDriveSureInspection(insp, dt, loc, note) },
        onDeclineInspection = { insp, reason -> mainViewModel.declineDriveSureInspection(insp, reason) },
        onCancelInspection = { insp, reason -> mainViewModel.cancelDriveSureInspection(insp, reason) },
        onSaveInspectionDraft = { insp, name, creds, items, photos ->
            mainViewModel.saveDriveSureChecklistDraft(insp, name, creds, items, photos)
        },
        onFinalizeInspection = { insp, name, creds, items, photos, ack ->
            mainViewModel.finalizeDriveSureInspection(insp, name, creds, items, photos, ack)
        },
        dealDeskNegotiation = matchingDealDesk,
        dealDeskBusy = dealDeskBusy,
        onSubmitDealDeskOffer = { targetListing, convId, input ->
            mainViewModel.submitDealDeskOffer(targetListing, convId, input)
        },
        onSubmitRevisedDealDeskOffer = { deal, input ->
            mainViewModel.submitRevisedDealDeskOffer(deal, input)
        },
        onCounterDealDeskOffer = { deal, input ->
            mainViewModel.counterDealDeskOffer(deal, input)
        },
        onAcceptDealDeskOffer = { deal, note ->
            mainViewModel.acceptDealDeskOffer(deal, note)
        },
        onDeclineDealDeskOffer = { deal, reason ->
            mainViewModel.declineDealDeskOffer(deal, reason)
        },
        onWithdrawDealDeskOffer = { deal, reason ->
            mainViewModel.withdrawDealDeskOffer(deal, reason)
        },
        onCancelDealDeskTitleContingency = { deal, reason ->
            mainViewModel.cancelDealDeskTitleContingency(deal, reason)
        },
        testDriveAppointment = matchingTestDrive,
        testDriveBusy = testDriveBusy,
        onProposeOrReRequestTestDrive = { targetListing, dateLabel, timeWindow, location, note, hasTradeIn, tradeInSummary, existingAppt, onDone ->
            mainViewModel.proposeOrReRequestTestDrive(
                listing = targetListing,
                scheduledDateLabel = dateLabel,
                timeWindowLabel = timeWindow,
                meetupLocation = location,
                buyerNote = note,
                hasTradeIn = hasTradeIn,
                tradeInSummary = tradeInSummary,
                existingAppointment = existingAppt
            ) { res -> onDone(res.isSuccess) }
        },
        onRescheduleTestDrive = { appt, dateLabel, timeWindow, location, note, onDone ->
            mainViewModel.rescheduleTestDrive(appt, dateLabel, timeWindow, location, note) { res ->
                onDone(res.isSuccess)
            }
        },
        onConfirmTestDrive = { appt -> mainViewModel.confirmTestDrive(appt) },
        onDeclineTestDrive = { appt -> mainViewModel.declineTestDrive(appt) },
        onCancelTestDrive = { appt -> mainViewModel.cancelTestDrive(appt) },
        onCompleteTestDrive = { appt -> mainViewModel.completeTestDrive(appt) },
        matchingAuction = matchingAuction,
        matchingProxyBid = matchingAuction?.let { myProxyBids[it.id] },
        activeConversations = allConversationsList,
        onSaveClosingRoom = { updatedRoom, silent, onSaved ->
            mainViewModel.saveClosingRoom(updatedRoom, silent = silent, onSaved = onSaved)
        },
        onAcceptAuctionToClosing = { targetAuction, onReady ->
            mainViewModel.acceptAuctionBidToClosingRoom(targetAuction, onReady)
        },
        onCreateClosingFromSale = { sale, onReady ->
            mainViewModel.openOrCreateListingClosingRoom(
                listing = car,
                buyerId = sale.buyerId,
                buyerName = sale.buyerName,
                sellerId = sale.sellerId,
                sellerName = sale.sellerName,
                agreedPriceUsd = sale.agreedPriceUsd,
                onRoomReady = onReady
            )
        },
        onCreateClosingFromDealDesk = { deal, onReady ->
            mainViewModel.openOrCreateClosingRoomFromDealDesk(
                deal = deal,
                listing = car,
                onRoomReady = onReady
            )
        },
        onPlaceAuctionBid = { auctionId, amountUsd -> mainViewModel.placeAuctionBid(auctionId, amountUsd) },
        onRsvpAuction = { auctionId -> mainViewModel.rsvpAuction(auctionId) },
        onSetProxyBid = { auctionId, maxUsd, enabled -> mainViewModel.setAuctionProxyBid(auctionId, maxUsd, enabled) },
        onLoadEarlierMessages = {
            val conv = existingConversation ?: return@ListingMessagingScaffold
            val cursor = extraCursor ?: (firstMessagesPageState as? UiState.Success)?.data?.lastVisible
            if (!isLoadingMoreMessages && hasMoreListingMessages && cursor != null) {
                isLoadingMoreMessages = true
                coroutineScope.launch {
                    messagingRepository.loadMoreMessages(
                        conversationId = conv.id,
                        userId = mainViewModel.currentUserId,
                        cursor = cursor
                    ).onSuccess { nextPage ->
                        extraOlderMessages = (extraOlderMessages + nextPage.items).distinctBy { it.id }
                        extraCursor = nextPage.lastVisible
                        extraHasMore = nextPage.hasMore
                    }.onFailure { err ->
                        sendError = err.localizedMessage ?: "Failed to load earlier messages"
                    }
                    isLoadingMoreMessages = false
                }
            }
        },
        initialDraft = initialPrefill,
        showPaymentTagOption = existingConversation == null,
        isSending = isSending,
        sendError = sendError,
        onBack = onBack,
        onOpenListing = onOpenListing,
        onProposeTransitPass = { targetListing, buyerId, buyerName, duration, tier, deliveryMethod, handoffCity, handoffNotes ->
            mainViewModel.proposeTransitPass(
                listing = targetListing,
                buyerId = buyerId,
                buyerName = buyerName,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity,
                handoffNotes = handoffNotes
            )
        },
        onConfirmTransitPass = { pass ->
            mainViewModel.confirmAndFinalizeTransitPass(pass = pass, listing = car) { res ->
                if (res.isSuccess) {
                    listing = car?.copy(status = "sold")
                }
            }
        },
        onCancelTransitPass = { passId ->
            mainViewModel.cancelTransitPass(passId)
        },
        onPostIssuedTransitDocument = { pass ->
            mainViewModel.generateInsuranceCertificateFromPass(pass = pass, listing = car)
        },
        onGenerateInsuranceFromSale = { sale, duration, tier, deliveryMethod, handoffCity, onDone ->
            mainViewModel.generateInsuranceCertificateFromSale(
                sale = sale,
                listing = car,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity
            ) { res ->
                onDone(res.isSuccess)
            }
        },
        onConfirmSale = { agreedPriceUsd, paymentMethod, preSigningNote, onDone ->
            val buyerId = existingConversation?.buyerId ?: mainViewModel.currentUserId
            val buyerName = existingConversation?.buyerName ?: currentUserName
            val sellerId = car?.sellerId ?: existingConversation?.sellerId ?: matchingSaleConfirmation?.sellerId
            val sellerName = car?.sellerName ?: existingConversation?.sellerName ?: matchingSaleConfirmation?.sellerName
            if (sellerId.isNullOrBlank()) {
                onDone(null)
            } else {
                mainViewModel.confirmVehicleSale(
                    listing = car,
                    existingConfirmation = matchingSaleConfirmation,
                    buyerId = buyerId,
                    buyerName = buyerName,
                    sellerId = sellerId,
                    sellerName = sellerName.orEmpty(),
                    agreedPriceUsd = agreedPriceUsd,
                    paymentMethod = paymentMethod,
                    preSigningNote = preSigningNote
                ) { res ->
                    val confirmed = res.getOrNull()
                    if (confirmed != null && SaleConfirmationHelpers.isCompleted(confirmed)) {
                        listing = car?.copy(status = "sold")
                    }
                    onDone(confirmed)
                }
            }
        },
        onWithdrawSaleConfirmation = { saleId ->
            mainViewModel.withdrawSaleConfirmation(
                saleId = saleId,
                listingId = listingId,
                buyerId = existingConversation?.buyerId ?: mainViewModel.currentUserId
            )
        },
        registrationDraft = registrationDrafts[listingId],
        onUpdateRegistrationDraft = { targetId, updatedDraft ->
            mainViewModel.updateRegistrationDraft(targetId, updatedDraft)
        },
        onShareRegistrationToChat = { targetListing, regDraft, regBreakdown ->
            mainViewModel.shareRegistrationSummaryToChat(
                listing = targetListing,
                draft = regDraft,
                breakdown = regBreakdown,
                existingConversation = existingConversation
            )
        },
        backupProtectionDraft = backupProtectionDrafts[listingId],
        onUpdateBackupProtectionDraft = { targetId, updatedDraft ->
            mainViewModel.updateBackupProtectionDraft(targetId, updatedDraft)
        },
        onShareBackupProtectionToChat = { targetListing, bppDraft, assessment ->
            mainViewModel.shareBackupProtectionToChat(
                listing = targetListing,
                draft = bppDraft,
                assessment = assessment,
                existingConversation = existingConversation
            )
        },
        onStartVideoCall = if (!isOwnListing && car != null && car.status == "active" && onStartVideoCall != null) {
            {
                onStartVideoCall(
                    car.id,
                    car.title,
                    car.price,
                    car.sellerId,
                    car.sellerName
                )
            }
        } else null,
        onOpenDirections = if (car != null && onOpenDirections != null) {
            { onOpenDirections(car.id, existingConversation?.id.orEmpty()) }
        } else null,
        onSendMessage = { messageText, selectedPayment, includePaymentTag, onSent ->
            if (car == null) {
                sendError = "Listing details are still loading. Please try again."
                return@ListingMessagingScaffold
            }
            if (car.sellerId == mainViewModel.currentUserId) {
                sendError = "You cannot message yourself on your own listing."
                return@ListingMessagingScaffold
            }
            val payloadText = ListingInquiryHelper.formatInquiryWithPaymentPreference(
                rawMessage = messageText,
                selectedPaymentMethod = selectedPayment,
                includePaymentTag = includePaymentTag
            )
            if (payloadText.isBlank() || isSending) return@ListingMessagingScaffold

            isSending = true
            sendError = null
            coroutineScope.launch {
                val existing = existingConversation
                if (existing != null) {
                    val result = messagingRepository.sendMessage(
                        conversationId = existing.id,
                        senderName = currentUserName,
                        participantIds = existing.participantIds,
                        text = payloadText
                    )
                    isSending = false
                    if (result.isSuccess) {
                        onSent()
                    } else {
                        sendError = result.exceptionOrNull()?.localizedMessage ?: "Failed to send message"
                    }
                } else {
                    val result = messagingRepository.startOrSendInquiry(
                        listing = car,
                        buyerName = currentUserName,
                        initialMessage = payloadText
                    )
                    isSending = false
                    if (result.isSuccess) {
                        onSent()
                    } else {
                        sendError = result.exceptionOrNull()?.localizedMessage ?: "Failed to send message"
                    }
                }
            }
        }
    )
}

@Composable
fun ChatThreadScreen(
    chatViewModel: ChatViewModel,
    mainViewModel: MainViewModel,
    currentUserName: String,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onStartVideoCall: ((listingId: String, listingTitle: String, listingPrice: Long, calleeId: String, calleeName: String) -> Unit)? = null,
    onOpenDirections: ((listingId: String, conversationId: String) -> Unit)? = null
) {
    val convState by chatViewModel.conversationState.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
    val hasMoreMessages by chatViewModel.hasMoreMessages.collectAsStateWithLifecycle()
    val isLoadingMoreMessages by chatViewModel.isLoadingMoreMessages.collectAsStateWithLifecycle()
    val isSending by chatViewModel.isSending.collectAsStateWithLifecycle()
    val sendError by chatViewModel.sendError.collectAsStateWithLifecycle()
    val sellerRatingsMap by mainViewModel.sellerRatingsMap.collectAsStateWithLifecycle()
    val verifiedSellerIds by mainViewModel.verifiedSellerIds.collectAsStateWithLifecycle()
    val transitPassesState by mainViewModel.transitPassesState.collectAsStateWithLifecycle()
    val transitActionBusy by mainViewModel.transitActionBusy.collectAsStateWithLifecycle()
    val saleConfirmationsState by mainViewModel.saleConfirmationsState.collectAsStateWithLifecycle()
    val saleActionBusy by mainViewModel.saleActionBusy.collectAsStateWithLifecycle()
    val registrationDrafts by mainViewModel.registrationDrafts.collectAsStateWithLifecycle()
    val backupProtectionDrafts by mainViewModel.backupProtectionDrafts.collectAsStateWithLifecycle()
    val auctions by mainViewModel.auctions.collectAsStateWithLifecycle()
    val myProxyBids by mainViewModel.myProxyBids.collectAsStateWithLifecycle()
    val closingRooms by mainViewModel.closingRooms.collectAsStateWithLifecycle()
    val closingRoomBusy by mainViewModel.closingRoomBusy.collectAsStateWithLifecycle()
    val inspections by mainViewModel.inspections.collectAsStateWithLifecycle()
    val inspectionBusy by mainViewModel.inspectionActionBusy.collectAsStateWithLifecycle()
    val dealDesks by mainViewModel.dealDesks.collectAsStateWithLifecycle()
    val dealDeskBusy by mainViewModel.dealDeskActionBusy.collectAsStateWithLifecycle()
    val testDriveAppointments by mainViewModel.testDriveAppointments.collectAsStateWithLifecycle()
    val testDriveBusy by mainViewModel.testDriveActionBusy.collectAsStateWithLifecycle()
    val conversationsUi by mainViewModel.conversationsState.collectAsStateWithLifecycle()

    val conv = (convState as? UiState.Success)?.data
    var referencedListing by remember(conv?.listingId) {
        mutableStateOf<CarListing?>(conv?.listingId?.let { mainViewModel.findListingById(it) })
    }

    LaunchedEffect(conv?.listingId) {
        val id = conv?.listingId ?: return@LaunchedEffect
        if (referencedListing == null) {
            referencedListing = mainViewModel.fetchListingById(id)
        }
    }

    LaunchedEffect(conv?.id, conv?.updatedAt, conv?.lastSenderId) {
        val liveConv = conv ?: return@LaunchedEffect
        if (liveConv.id.isNotBlank()) {
            mainViewModel.markConversationRead(liveConv.id, liveConv.updatedAt)
        }
    }

    val otherPartyName = remember(conv, chatViewModel.currentUserId) {
        if (conv == null) "Chat"
        else if (conv.buyerId == chatViewModel.currentUserId) conv.sellerName else conv.buyerName
    }
    val transitPasses = (transitPassesState as? UiState.Success)?.data.orEmpty()
    val matchingTransitPass = remember(transitPasses, conv?.listingId, conv?.buyerId, chatViewModel.currentUserId) {
        val lId = conv?.listingId ?: return@remember null
        val buyerId = conv.buyerId.ifBlank { chatViewModel.currentUserId }
        val expectedId = TransitInsuranceRepository.resolvePassId(lId, buyerId)
        transitPasses.firstOrNull {
            it.id == expectedId || (it.listingId == lId && it.buyerId == buyerId)
        }
    }
    val saleConfirmations = (saleConfirmationsState as? UiState.Success)?.data.orEmpty()
    val matchingSaleConfirmation = remember(saleConfirmations, conv?.listingId, conv?.buyerId, chatViewModel.currentUserId) {
        val lId = conv?.listingId ?: return@remember null
        val buyerId = conv.buyerId.ifBlank { chatViewModel.currentUserId }
        val expectedId = SaleConfirmationHelpers.resolveSaleId(lId, buyerId)
        saleConfirmations.firstOrNull {
            it.id == expectedId || (it.listingId == lId && it.buyerId == buyerId)
        }
    }

    val matchingAuction = remember(auctions, conv?.listingId, referencedListing) {
        val targetListingId = conv?.listingId ?: referencedListing?.id
        if (!targetListingId.isNullOrBlank()) {
            auctions.firstOrNull { it.listingId == targetListingId }
        } else {
            null
        } ?: referencedListing?.let { c ->
            auctions.firstOrNull { it.vehicleTitle.contains(c.title, ignoreCase = true) }
        }
    }
    val matchingDealDesk = remember(dealDesks, conv?.listingId, conv?.buyerId, chatViewModel.currentUserId) {
        val lId = conv?.listingId ?: return@remember null
        val buyerId = conv.buyerId.ifBlank { chatViewModel.currentUserId }
        val expectedId = DealDeskEngine.resolveDealId(lId, buyerId)
        dealDesks.firstOrNull { deal ->
            deal.effectiveId() == expectedId || (deal.listingId == lId && deal.buyerId == buyerId)
        }
    }
    val matchingClosingRoom = remember(closingRooms, matchingDealDesk, matchingAuction, conv?.listingId, conv?.buyerId, conv?.sellerId) {
        matchingDealDesk?.closingRoomId?.takeIf { it.isNotBlank() }?.let { id ->
            closingRooms.firstOrNull { it.effectiveRoomId() == id }
        } ?: matchingDealDesk?.let { deal ->
            closingRooms.firstOrNull { it.dealDeskId == deal.effectiveId() }
        } ?: matchingAuction?.closingRoomId?.let { id ->
            closingRooms.firstOrNull { it.effectiveRoomId() == id }
        } ?: conv?.listingId?.let { lId ->
            closingRooms.firstOrNull { room ->
                room.listingId == lId &&
                    (conv.buyerId.isBlank() || conv.buyerId in room.participantIds || room.buyerId == conv.buyerId)
            }
        }
    }
    val matchingInspection = remember(inspections, conv?.listingId, conv?.buyerId, conv?.sellerId) {
        val lId = conv?.listingId ?: return@remember null
        inspections.firstOrNull { insp ->
            insp.listingId == lId &&
                (conv.buyerId.isBlank() || insp.buyerId == conv.buyerId)
        }
    }
    val matchingTestDrive = remember(testDriveAppointments, conv?.listingId, conv?.buyerId, chatViewModel.currentUserId) {
        val lId = conv?.listingId ?: return@remember null
        val buyerId = conv.buyerId.ifBlank { chatViewModel.currentUserId }
        val expectedId = TestDriveEngine.resolveAppointmentId(lId, buyerId)
        testDriveAppointments.firstOrNull { appt ->
            appt.effectiveId() == expectedId || (appt.listingId == lId && appt.buyerId == buyerId)
        }
    }
    val allConversationsList = (conversationsUi as? UiState.Success)?.data.orEmpty()

    ListingMessagingScaffold(
        otherPartyName = otherPartyName,
        listing = referencedListing,
        conversation = conv,
        sellerRating = referencedListing?.let { sellerRatingsMap[it.sellerId] },
        verifiedSellerIds = verifiedSellerIds,
        currentUserId = chatViewModel.currentUserId,
        currentUserDisplayName = currentUserName,
        counterpartyId = conv?.let {
            if (it.buyerId == chatViewModel.currentUserId) it.sellerId else it.buyerId
        },
        counterpartyName = otherPartyName,
        transitPass = matchingTransitPass,
        transitActionBusy = transitActionBusy,
        saleConfirmation = matchingSaleConfirmation,
        saleActionBusy = saleActionBusy,
        isLoading = convState is UiState.Loading,
        isOwnListing = false,
        messagesState = messagesState,
        hasMoreMessages = hasMoreMessages,
        isLoadingMoreMessages = isLoadingMoreMessages,
        closingRoom = matchingClosingRoom,
        closingRooms = closingRooms,
        closingRoomBusy = closingRoomBusy,
        driveSureInspection = matchingInspection,
        inspectionBusy = inspectionBusy,
        onSubmitInspectionRequest = { dt, loc, msg ->
            referencedListing?.let { targetCar ->
                mainViewModel.requestDriveSureInspection(
                    listing = targetCar,
                    proposedDateTimeLabel = dt,
                    proposedLocation = loc,
                    buyerMessage = msg,
                    closingRoomId = matchingClosingRoom?.effectiveRoomId()
                )
            }
        },
        onAcceptInspection = { insp, note -> mainViewModel.acceptDriveSureInspection(insp, note) },
        onCounterInspection = { insp, dt, loc, note -> mainViewModel.counterDriveSureInspection(insp, dt, loc, note) },
        onDeclineInspection = { insp, reason -> mainViewModel.declineDriveSureInspection(insp, reason) },
        onCancelInspection = { insp, reason -> mainViewModel.cancelDriveSureInspection(insp, reason) },
        onSaveInspectionDraft = { insp, name, creds, items, photos ->
            mainViewModel.saveDriveSureChecklistDraft(insp, name, creds, items, photos)
        },
        onFinalizeInspection = { insp, name, creds, items, photos, ack ->
            mainViewModel.finalizeDriveSureInspection(insp, name, creds, items, photos, ack)
        },
        dealDeskNegotiation = matchingDealDesk,
        dealDeskBusy = dealDeskBusy,
        onSubmitDealDeskOffer = { targetListing, convId, input ->
            mainViewModel.submitDealDeskOffer(targetListing, convId, input)
        },
        onSubmitRevisedDealDeskOffer = { deal, input ->
            mainViewModel.submitRevisedDealDeskOffer(deal, input)
        },
        onCounterDealDeskOffer = { deal, input ->
            mainViewModel.counterDealDeskOffer(deal, input)
        },
        onAcceptDealDeskOffer = { deal, note ->
            mainViewModel.acceptDealDeskOffer(deal, note)
        },
        onDeclineDealDeskOffer = { deal, reason ->
            mainViewModel.declineDealDeskOffer(deal, reason)
        },
        onWithdrawDealDeskOffer = { deal, reason ->
            mainViewModel.withdrawDealDeskOffer(deal, reason)
        },
        onCancelDealDeskTitleContingency = { deal, reason ->
            mainViewModel.cancelDealDeskTitleContingency(deal, reason)
        },
        testDriveAppointment = matchingTestDrive,
        testDriveBusy = testDriveBusy,
        onProposeOrReRequestTestDrive = { targetListing, dateLabel, timeWindow, location, note, hasTradeIn, tradeInSummary, existingAppt, onDone ->
            mainViewModel.proposeOrReRequestTestDrive(
                listing = targetListing,
                scheduledDateLabel = dateLabel,
                timeWindowLabel = timeWindow,
                meetupLocation = location,
                buyerNote = note,
                hasTradeIn = hasTradeIn,
                tradeInSummary = tradeInSummary,
                existingAppointment = existingAppt
            ) { res -> onDone(res.isSuccess) }
        },
        onRescheduleTestDrive = { appt, dateLabel, timeWindow, location, note, onDone ->
            mainViewModel.rescheduleTestDrive(appt, dateLabel, timeWindow, location, note) { res ->
                onDone(res.isSuccess)
            }
        },
        onConfirmTestDrive = { appt -> mainViewModel.confirmTestDrive(appt) },
        onDeclineTestDrive = { appt -> mainViewModel.declineTestDrive(appt) },
        onCancelTestDrive = { appt -> mainViewModel.cancelTestDrive(appt) },
        onCompleteTestDrive = { appt -> mainViewModel.completeTestDrive(appt) },
        matchingAuction = matchingAuction,
        matchingProxyBid = matchingAuction?.let { myProxyBids[it.id] },
        activeConversations = allConversationsList,
        onSaveClosingRoom = { updatedRoom, silent, onSaved ->
            mainViewModel.saveClosingRoom(updatedRoom, silent = silent, onSaved = onSaved)
        },
        onAcceptAuctionToClosing = { targetAuction, onReady ->
            mainViewModel.acceptAuctionBidToClosingRoom(targetAuction, onReady)
        },
        onCreateClosingFromSale = { sale, onReady ->
            mainViewModel.openOrCreateListingClosingRoom(
                listing = referencedListing,
                buyerId = sale.buyerId,
                buyerName = sale.buyerName,
                sellerId = sale.sellerId,
                sellerName = sale.sellerName,
                agreedPriceUsd = sale.agreedPriceUsd,
                onRoomReady = onReady
            )
        },
        onCreateClosingFromDealDesk = { deal, onReady ->
            mainViewModel.openOrCreateClosingRoomFromDealDesk(
                deal = deal,
                listing = referencedListing,
                onRoomReady = onReady
            )
        },
        onPlaceAuctionBid = { auctionId, amountUsd -> mainViewModel.placeAuctionBid(auctionId, amountUsd) },
        onRsvpAuction = { auctionId -> mainViewModel.rsvpAuction(auctionId) },
        onSetProxyBid = { auctionId, maxUsd, enabled -> mainViewModel.setAuctionProxyBid(auctionId, maxUsd, enabled) },
        onLoadEarlierMessages = { chatViewModel.loadEarlierMessages() },
        initialDraft = "",
        showPaymentTagOption = false,
        isSending = isSending,
        sendError = sendError,
        onBack = onBack,
        onOpenListing = onOpenListing,
        onProposeTransitPass = { targetListing, buyerId, buyerName, duration, tier, deliveryMethod, handoffCity, handoffNotes ->
            mainViewModel.proposeTransitPass(
                listing = targetListing,
                buyerId = buyerId,
                buyerName = buyerName,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity,
                handoffNotes = handoffNotes
            )
        },
        onConfirmTransitPass = { pass ->
            mainViewModel.confirmAndFinalizeTransitPass(pass = pass, listing = referencedListing) { res ->
                if (res.isSuccess) {
                    referencedListing = referencedListing?.copy(status = "sold")
                }
            }
        },
        onCancelTransitPass = { passId ->
            mainViewModel.cancelTransitPass(passId)
        },
        onPostIssuedTransitDocument = { pass ->
            mainViewModel.generateInsuranceCertificateFromPass(pass = pass, listing = referencedListing)
        },
        onGenerateInsuranceFromSale = { sale, duration, tier, deliveryMethod, handoffCity, onDone ->
            mainViewModel.generateInsuranceCertificateFromSale(
                sale = sale,
                listing = referencedListing,
                duration = duration,
                tier = tier,
                deliveryMethod = deliveryMethod,
                handoffCity = handoffCity
            ) { res ->
                onDone(res.isSuccess)
            }
        },
        onConfirmSale = { agreedPriceUsd, paymentMethod, preSigningNote, onDone ->
            val buyerId = conv?.buyerId ?: matchingSaleConfirmation?.buyerId ?: chatViewModel.currentUserId
            val buyerName = conv?.buyerName ?: matchingSaleConfirmation?.buyerName ?: currentUserName
            val sellerId = referencedListing?.sellerId ?: conv?.sellerId ?: matchingSaleConfirmation?.sellerId
            val sellerName = referencedListing?.sellerName ?: conv?.sellerName ?: matchingSaleConfirmation?.sellerName
            if (sellerId.isNullOrBlank()) {
                onDone(null)
            } else {
                mainViewModel.confirmVehicleSale(
                    listing = referencedListing,
                    existingConfirmation = matchingSaleConfirmation,
                    buyerId = buyerId,
                    buyerName = buyerName,
                    sellerId = sellerId,
                    sellerName = sellerName.orEmpty(),
                    agreedPriceUsd = agreedPriceUsd,
                    paymentMethod = paymentMethod,
                    preSigningNote = preSigningNote
                ) { res ->
                    val confirmed = res.getOrNull()
                    if (confirmed != null && SaleConfirmationHelpers.isCompleted(confirmed)) {
                        referencedListing = referencedListing?.copy(status = "sold")
                    }
                    onDone(confirmed)
                }
            }
        },
        onWithdrawSaleConfirmation = { saleId ->
            val targetListingId = conv?.listingId ?: referencedListing?.id ?: return@ListingMessagingScaffold
            val targetBuyerId = conv?.buyerId ?: matchingSaleConfirmation?.buyerId ?: chatViewModel.currentUserId
            mainViewModel.withdrawSaleConfirmation(
                saleId = saleId,
                listingId = targetListingId,
                buyerId = targetBuyerId
            )
        },
        registrationDraft = conv?.listingId?.let { registrationDrafts[it] },
        onUpdateRegistrationDraft = { targetId, updatedDraft ->
            mainViewModel.updateRegistrationDraft(targetId, updatedDraft)
        },
        onShareRegistrationToChat = { targetListing, regDraft, regBreakdown ->
            mainViewModel.shareRegistrationSummaryToChat(
                listing = targetListing,
                draft = regDraft,
                breakdown = regBreakdown,
                existingConversation = conv
            )
        },
        backupProtectionDraft = conv?.listingId?.let { backupProtectionDrafts[it] },
        onUpdateBackupProtectionDraft = { targetId, updatedDraft ->
            mainViewModel.updateBackupProtectionDraft(targetId, updatedDraft)
        },
        onShareBackupProtectionToChat = { targetListing, bppDraft, assessment ->
            mainViewModel.shareBackupProtectionToChat(
                listing = targetListing,
                draft = bppDraft,
                assessment = assessment,
                existingConversation = conv
            )
        },
        onStartVideoCall = if (conv != null && onStartVideoCall != null) {
            {
                val remoteId = if (conv.buyerId == chatViewModel.currentUserId) conv.sellerId else conv.buyerId
                val remoteName = if (conv.buyerId == chatViewModel.currentUserId) conv.sellerName else conv.buyerName
                onStartVideoCall(
                    conv.listingId,
                    referencedListing?.title ?: conv.listingTitle,
                    referencedListing?.price ?: conv.listingPrice,
                    remoteId,
                    remoteName
                )
            }
        } else null,
        onOpenDirections = if (conv != null && onOpenDirections != null) {
            { onOpenDirections(conv.listingId, conv.id) }
        } else null,
        onSendMessage = { messageText, _, _, onSent ->
            chatViewModel.sendMessage(currentUserName, messageText, onSent)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListingMessagingScaffold(
    otherPartyName: String,
    listing: CarListing?,
    conversation: Conversation?,
    sellerRating: SellerRatingSummary?,
    verifiedSellerIds: Set<String>,
    currentUserId: String,
    currentUserDisplayName: String,
    counterpartyId: String?,
    counterpartyName: String?,
    transitPass: TransitInsurancePass?,
    transitActionBusy: Boolean,
    saleConfirmation: VehicleSaleConfirmation?,
    saleActionBusy: Boolean,
    isLoading: Boolean,
    isOwnListing: Boolean,
    messagesState: UiState<List<ChatMessage>>,
    initialDraft: String,
    showPaymentTagOption: Boolean,
    isSending: Boolean,
    sendError: String?,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onProposeTransitPass: (
        listing: CarListing,
        buyerId: String,
        buyerName: String,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        handoffNotes: String?
    ) -> Unit,
    onConfirmTransitPass: (TransitInsurancePass) -> Unit,
    onCancelTransitPass: (String) -> Unit,
    onPostIssuedTransitDocument: (TransitInsurancePass) -> Unit,
    onGenerateInsuranceFromSale: (
        sale: VehicleSaleConfirmation,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onConfirmSale: (Long, String, String?, (VehicleSaleConfirmation?) -> Unit) -> Unit,
    onWithdrawSaleConfirmation: (String) -> Unit,
    registrationDraft: RegistrationPrepDraft? = null,
    onUpdateRegistrationDraft: (String, RegistrationPrepDraft) -> Unit = { _, _ -> },
    onShareRegistrationToChat: (CarListing, RegistrationPrepDraft, RegistrationFeeBreakdown) -> Unit = { _, _, _ -> },
    backupProtectionDraft: BackupProtectionDraft? = null,
    onUpdateBackupProtectionDraft: (String, BackupProtectionDraft) -> Unit = { _, _ -> },
    onShareBackupProtectionToChat: (CarListing, BackupProtectionDraft, ScamRiskAssessment) -> Unit = { _, _, _ -> },
    onStartVideoCall: (() -> Unit)? = null,
    onOpenDirections: (() -> Unit)? = null,
    hasMoreMessages: Boolean = false,
    isLoadingMoreMessages: Boolean = false,
    onLoadEarlierMessages: () -> Unit = {},
    closingRoom: ClosingRoom? = null,
    closingRooms: List<ClosingRoom> = emptyList(),
    closingRoomBusy: Boolean = false,
    driveSureInspection: DriveSureInspection? = null,
    inspectionBusy: Boolean = false,
    onSubmitInspectionRequest: (String, String, String) -> Unit = { _, _, _ -> },
    onAcceptInspection: (DriveSureInspection, String) -> Unit = { _, _ -> },
    onCounterInspection: (DriveSureInspection, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeclineInspection: (DriveSureInspection, String) -> Unit = { _, _ -> },
    onCancelInspection: (DriveSureInspection, String) -> Unit = { _, _ -> },
    onSaveInspectionDraft: (DriveSureInspection, String, String, List<InspectionChecklistItem>, List<InspectionPhoto>) -> Unit = { _, _, _, _, _ -> },
    onFinalizeInspection: (DriveSureInspection, String, String, List<InspectionChecklistItem>, List<InspectionPhoto>, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    dealDeskNegotiation: DealDeskNegotiation? = null,
    dealDeskBusy: Boolean = false,
    onSubmitDealDeskOffer: (CarListing, String, DealOfferDraftInput) -> Unit = { _, _, _ -> },
    onSubmitRevisedDealDeskOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit = { _, _ -> },
    onCounterDealDeskOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit = { _, _ -> },
    onAcceptDealDeskOffer: (DealDeskNegotiation, String) -> Unit = { _, _ -> },
    onDeclineDealDeskOffer: (DealDeskNegotiation, String) -> Unit = { _, _ -> },
    onWithdrawDealDeskOffer: (DealDeskNegotiation, String) -> Unit = { _, _ -> },
    onCancelDealDeskTitleContingency: (DealDeskNegotiation, String) -> Unit = { _, _ -> },
    testDriveAppointment: TestDriveAppointment? = null,
    testDriveBusy: Boolean = false,
    onProposeOrReRequestTestDrive: (CarListing, String, String, String, String, Boolean, String?, TestDriveAppointment?, (Boolean) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, cb -> cb(false) },
    onRescheduleTestDrive: (TestDriveAppointment, String, String, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false) },
    onConfirmTestDrive: (TestDriveAppointment) -> Unit = {},
    onDeclineTestDrive: (TestDriveAppointment) -> Unit = {},
    onCancelTestDrive: (TestDriveAppointment) -> Unit = {},
    onCompleteTestDrive: (TestDriveAppointment) -> Unit = {},
    matchingAuction: VehicleAuction? = null,
    matchingProxyBid: AuctionProxyBid? = null,
    activeConversations: List<Conversation> = emptyList(),
    onSaveClosingRoom: (ClosingRoom, Boolean, (ClosingRoom) -> Unit) -> Unit = { _, _, _ -> },
    onAcceptAuctionToClosing: (VehicleAuction, (ClosingRoom) -> Unit) -> Unit = { _, _ -> },
    onCreateClosingFromSale: (VehicleSaleConfirmation, (ClosingRoom) -> Unit) -> Unit = { _, _ -> },
    onCreateClosingFromDealDesk: (DealDeskNegotiation, (ClosingRoom) -> Unit) -> Unit = { _, _ -> },
    onPlaceAuctionBid: (String, Long) -> Unit = { _, _ -> },
    onRsvpAuction: (String) -> Unit = {},
    onSetProxyBid: (String, Long, Boolean) -> Unit = { _, _, _ -> },
    onSendMessage: (String, String?, Boolean, () -> Unit) -> Unit
) {
    val paymentMethods = remember(listing) { listing?.effectivePaymentMethods().orEmpty() }
    var selectedPayment by remember(paymentMethods) { mutableStateOf(paymentMethods.firstOrNull()) }
    var includePaymentTag by remember(showPaymentTagOption) { mutableStateOf(showPaymentTagOption) }
    var draft by remember(listing?.id, initialDraft) { mutableStateOf(initialDraft) }
    var showTransitSheet by remember { mutableStateOf(false) }
    var showRegistrationSheet by remember { mutableStateOf(false) }
    var showPrintablePassDialog by remember { mutableStateOf(false) }
    var showBackupProtectionSheet by remember { mutableStateOf(false) }
    var showBackupProtectionPdf by remember { mutableStateOf(false) }
    var showPreSigningTools by remember { mutableStateOf(false) }
    var showConfirmSaleDialog by remember { mutableStateOf(false) }
    var showSaleCertificateDialog by remember { mutableStateOf(false) }
    var showGenerateFromSaleDialog by remember { mutableStateOf(false) }
    var showAuctionArena by remember { mutableStateOf(false) }
    var showDriveSureSheet by remember { mutableStateOf(false) }
    var showDealDeskSheet by remember { mutableStateOf(false) }
    var showTestDriveSheet by remember { mutableStateOf(false) }
    var reschedulingTestDrive by remember { mutableStateOf<TestDriveAppointment?>(null) }
    var handoffClosingRoom by remember { mutableStateOf<ClosingRoom?>(null) }
    var previewInsuranceDoc by remember { mutableStateOf<InsuranceSummaryDocument?>(null) }
    val listState = rememberLazyListState()

    val effectiveRegDraft = remember(registrationDraft, listing, conversation) {
        registrationDraft ?: JurisdictionRegistrationEngine.defaultDraftForListing(listing)
    }
    val regVehiclePrice = listing?.price ?: conversation?.listingPrice ?: saleConfirmation?.agreedPriceUsd ?: 0L
    val regBreakdown = remember(regVehiclePrice, effectiveRegDraft) {
        JurisdictionRegistrationEngine.calculateBreakdown(regVehiclePrice, effectiveRegDraft)
    }
    val isSellerVerifiedForThread = (listing?.sellerVerified == true) ||
        (listing != null && verifiedSellerIds.contains(listing.sellerId))
    val effectiveProtectionDraft = remember(backupProtectionDraft, listing) {
        backupProtectionDraft ?: BackupProtectionEngine.defaultDraftForListing(listing)
    }
    val protectionAssessment = remember(listing, isSellerVerifiedForThread, effectiveProtectionDraft) {
        BackupProtectionEngine.assessProtection(
            listing = listing,
            isSellerVerified = isSellerVerifiedForThread,
            draft = effectiveProtectionDraft
        )
    }
    val escrowTrackerState = remember(listing, effectiveProtectionDraft, saleConfirmation) {
        BackupProtectionEngine.computeEscrowDepositProgress(
            listing = listing,
            draft = effectiveProtectionDraft,
            saleConfirmation = saleConfirmation
        )
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val hasInsuranceDocInThread = remember(messages) {
        messages.any { InsuranceSummaryDocumentCodec.isInsuranceCertificateMessage(it.text) }
    }
    val isDualConfirmedSale = SaleConfirmationHelpers.isCompleted(saleConfirmation)
    val targetListingId = listing?.id ?: conversation?.listingId.orEmpty()

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) {
            val offset = if (hasMoreMessages) 1 else 0
            listState.animateScrollToItem((offset + messages.lastIndex).coerceAtLeast(0))
        }
    }

    val quickQuestions = remember(listing, conversation) {
        when {
            listing != null -> ListingInquiryHelper.buildQuickQuestions(listing)
            conversation != null -> listOf(
                "Is ${conversation.listingTitle} still available?",
                "Can I schedule a test drive?",
                "Do you have service records?"
            )
            else -> emptyList()
        }
    }

    val canCompose = !isOwnListing &&
        (conversation != null || (listing != null && listing.status == "active"))

    val triggerSend: () -> Unit = {
        if (draft.isNotBlank() && !isSending && canCompose) {
            onSendMessage(draft, selectedPayment, includePaymentTag) {
                draft = ""
                includePaymentTag = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = otherPartyName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleTitle = listing?.title ?: conversation?.listingTitle.orEmpty()
                        val subtitlePrice = listing?.price ?: conversation?.listingPrice
                        if (subtitleTitle.isNotBlank() && subtitlePrice != null) {
                            Text(
                                text = "$subtitleTitle · ${Formatters.price(subtitlePrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(enabled = targetListingId.isNotBlank()) {
                                    onOpenListing(targetListingId)
                                }
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("messaging_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    val isTopBarOwner = listing?.sellerId == currentUserId || conversation?.sellerId == currentUserId
                    val canShowDealDeskAction = !isOwnListing &&
                        (dealDeskNegotiation != null || (!isTopBarOwner && listing != null && listing.status == "active"))
                    if (canShowDealDeskAction) {
                        TextButton(
                            onClick = { showDealDeskSheet = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deal_desk_open_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.deal_desk_open_cta))
                        }
                    }
                    if (onOpenDirections != null && targetListingId.isNotBlank()) {
                        IconButton(
                            onClick = onOpenDirections,
                            modifier = Modifier.testTag("chat_directions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = "Directions and meetup map",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (onStartVideoCall != null) {
                        IconButton(
                            onClick = onStartVideoCall,
                            modifier = Modifier.testTag("chat_video_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = stringResource(R.string.video_call_start),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (targetListingId.isNotBlank()) {
                        TextButton(
                            onClick = { onOpenListing(targetListingId) },
                            modifier = Modifier.testTag("chat_view_listing_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.view_listing))
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (canCompose) {
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sendError != null) {
                            Text(
                                text = sendError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("messaging_error_text")
                            )
                        }

                        if (showPaymentTagOption && paymentMethods.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = includePaymentTag,
                                    onClick = { includePaymentTag = !includePaymentTag },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (includePaymentTag && selectedPayment != null) {
                                                "Tag: $selectedPayment"
                                            } else {
                                                stringResource(R.string.include_payment_tag)
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_payment_tag_chip")
                                )
                                if (includePaymentTag) {
                                    paymentMethods.forEach { method ->
                                        FilterChip(
                                            selected = selectedPayment == method,
                                            onClick = { selectedPayment = method },
                                            label = { Text(method, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("composer_payment_$method")
                                        )
                                    }
                                }
                            }
                        }

                        if (quickQuestions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickQuestions.forEachIndexed { idx, prompt ->
                                    AssistChip(
                                        onClick = { draft = prompt },
                                        label = {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("quick_prompt_chip_$idx")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it.take(1000) },
                                placeholder = { Text(stringResource(R.string.message_composer_hint)) },
                                singleLine = false,
                                maxLines = 4,
                                supportingText = if (draft.length >= 800) {
                                    { Text("${draft.length}/1000") }
                                } else null,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { triggerSend() }),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                            FilledIconButton(
                                onClick = triggerSend,
                                enabled = draft.isNotBlank() && !isSending,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send message"
                                    )
                                }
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
            if (isLoading && listing == null && conversation == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (isOwnListing) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (listing != null) {
                        ReferencedCarListingCard(
                            listing = listing,
                            conversation = conversation,
                            sellerRating = sellerRating,
                            isSellerVerified = listing.sellerVerified || verifiedSellerIds.contains(listing.sellerId),
                            onClick = { onOpenListing(listing.id) }
                        )
                    }
                    EmptyStateCard(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "This is your listing",
                        subtitle = "Buyers who inquire about ${listing?.title ?: "this vehicle"} will appear in your Messages inbox."
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    if (listing != null || conversation != null) {
                        ReferencedCarListingCard(
                            listing = listing,
                            conversation = conversation,
                            sellerRating = sellerRating,
                            isSellerVerified = listing != null && (listing.sellerVerified || verifiedSellerIds.contains(listing.sellerId)),
                            onClick = if (targetListingId.isNotBlank()) {
                                { onOpenListing(targetListingId) }
                            } else null,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    // Safe meetup tip banner
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.messaging_safety_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    ClosingHandoffBannerCard(
                        currentUserId = currentUserId,
                        closingRoom = closingRoom,
                        auction = matchingAuction,
                        proxyBid = matchingProxyBid,
                        saleConfirmation = saleConfirmation,
                        dealDeskNegotiation = dealDeskNegotiation,
                        isBusy = closingRoomBusy,
                        onOpenClosingRoom = { room -> handoffClosingRoom = room },
                        onAcceptAuctionToClosing = { targetAuction ->
                            onAcceptAuctionToClosing(targetAuction) { room ->
                                handoffClosingRoom = room
                            }
                        },
                        onEnterAuctionArena = if (matchingAuction != null) {
                            { showAuctionArena = true }
                        } else null,
                        onCreateClosingFromSale = saleConfirmation?.takeIf { it.status != "cancelled" }?.let { activeSale ->
                            {
                                onCreateClosingFromSale(activeSale) { room ->
                                    handoffClosingRoom = room
                                }
                            }
                        },
                        onOpenClosingFromDealDesk = { acceptedDeal ->
                            onCreateClosingFromDealDesk(acceptedDeal) { room ->
                                handoffClosingRoom = room
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    val isInspectionOwner = listing?.sellerId == currentUserId || conversation?.sellerId == currentUserId
                    DriveSureInspectionBanner(
                        inspection = driveSureInspection,
                        isOwner = isInspectionOwner,
                        isListingActive = listing?.status == "active",
                        onOpen = { showDriveSureSheet = true },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    DealDeskBannerCard(
                        deal = dealDeskNegotiation,
                        currentUserId = currentUserId,
                        isOwner = isInspectionOwner,
                        isListingActive = listing?.status == "active",
                        onOpen = { showDealDeskSheet = true },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    if (testDriveAppointment != null) {
                        TestDriveAppointmentBannerCard(
                            appointment = testDriveAppointment,
                            currentUserId = currentUserId,
                            isBusy = testDriveBusy,
                            onConfirm = { onConfirmTestDrive(testDriveAppointment) },
                            onOpenReschedule = { reschedulingTestDrive = testDriveAppointment },
                            onDecline = { onDeclineTestDrive(testDriveAppointment) },
                            onCancel = { onCancelTestDrive(testDriveAppointment) },
                            onComplete = { onCompleteTestDrive(testDriveAppointment) },
                            onOpenDirectionsFallback = onOpenDirections,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    } else if (!isOwnListing && !isInspectionOwner && listing != null && listing.status == "active") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("chat_test_drive_prompt_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventAvailable,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.test_drive_schedule_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { showTestDriveSheet = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("chat_book_test_drive_button")
                                ) {
                                    Text("Schedule")
                                }
                            }
                        }
                    }

                    val showTransitBanner = (listing != null && listing.status == "active") ||
                        transitPass != null ||
                        isDualConfirmedSale
                    val showRegPrepBanner = !isOwnListing &&
                        (listing != null || conversation != null || saleConfirmation != null)

                    if (showRegPrepBanner) {
                        val isBuyerConfirmedInSale = saleConfirmation?.buyerConfirmed == true &&
                            saleConfirmation.status != "cancelled"
                        EscrowDepositTrackerCard(
                            trackerState = escrowTrackerState,
                            canToggleDepositReady = targetListingId.isNotBlank() && !isBuyerConfirmedInSale,
                            onToggleDepositReady = {
                                if (targetListingId.isNotBlank()) {
                                    onUpdateBackupProtectionDraft(
                                        targetListingId,
                                        effectiveProtectionDraft.copy(
                                            buyerEscrowDepositReady = !effectiveProtectionDraft.buyerEscrowDepositReady
                                        )
                                    )
                                }
                            },
                            onConfigureTerms = { showBackupProtectionSheet = true },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    if (showTransitBanner || showRegPrepBanner) {
                        Surface(
                            onClick = { showPreSigningTools = !showPreSigningTools },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                .testTag("pre_signing_tools_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val secHolderSnippet = if (effectiveRegDraft.secondaryHolder.isValid) {
                                        " · Co-Owner: ${effectiveRegDraft.secondaryHolder.fullName.take(12)}"
                                    } else ""
                                    Text(
                                        text = "Pre-Signing Tools · Reg (${regBreakdown.stateRule.stateCode}) · Shield ${protectionAssessment.protectionScore}/100$secHolderSnippet · Transit",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showPreSigningTools) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showPreSigningTools) "Collapse pre-signing tools" else "Expand pre-signing tools",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = showPreSigningTools) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (showTransitBanner) {
                                    val isBannerSeller = when {
                                        listing != null -> listing.sellerId == currentUserId
                                        transitPass != null -> transitPass.sellerId == currentUserId
                                        saleConfirmation != null -> saleConfirmation.sellerId == currentUserId
                                        else -> false
                                    }
                                    val transitNeedsMyConfirm = (transitPass?.status == "pending_seller" && isBannerSeller) ||
                                        (transitPass?.status == "pending_buyer" && !isBannerSeller)
                                    val generateCertificateAction: (() -> Unit)? = when {
                                        transitNeedsMyConfirm -> {
                                            { onConfirmTransitPass(transitPass) }
                                        }
                                        transitPass?.status == "issued" -> {
                                            { onPostIssuedTransitDocument(transitPass) }
                                        }
                                        isDualConfirmedSale && saleConfirmation != null -> {
                                            { showGenerateFromSaleDialog = true }
                                        }
                                        else -> null
                                    }
                                    TransitInsuranceBannerCard(
                                        listing = listing,
                                        pass = transitPass,
                                        currentUserId = currentUserId,
                                        compact = true,
                                        hasDualConfirmedSale = isDualConfirmedSale,
                                        hasDocumentInThread = hasInsuranceDocInThread,
                                        isGeneratingCertificate = transitActionBusy,
                                        onGenerateCertificate = generateCertificateAction,
                                        onOpenFlow = {
                                            if (transitPass != null && listing != null) {
                                                showTransitSheet = true
                                            } else if (listing != null) {
                                                showTransitSheet = true
                                            } else if (isDualConfirmedSale) {
                                                showGenerateFromSaleDialog = true
                                            }
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }

                                if (showRegPrepBanner) {
                                    RegistrationPrepBannerCard(
                                        listing = listing,
                                        draft = effectiveRegDraft,
                                        breakdown = regBreakdown,
                                        compact = true,
                                        isOwner = isOwnListing,
                                        onConfigurePrep = { showRegistrationSheet = true },
                                        onOpenPrintablePass = { showPrintablePassDialog = true },
                                        onShareToChat = if (listing != null && listing.status == "active") {
                                            { onShareRegistrationToChat(listing, effectiveRegDraft, regBreakdown) }
                                        } else null,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                    BackupProtectionBannerCard(
                                        listing = listing,
                                        draft = effectiveProtectionDraft,
                                        assessment = protectionAssessment,
                                        compact = true,
                                        isOwner = isOwnListing,
                                        onConfigure = { showBackupProtectionSheet = true },
                                        onOpenPdf = { showBackupProtectionPdf = true },
                                        onShareToChat = if (listing != null && listing.status == "active") {
                                            { onShareBackupProtectionToChat(listing, effectiveProtectionDraft, protectionAssessment) }
                                        } else null,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    val showSaleConfirmationCard = !isOwnListing &&
                        (saleConfirmation != null || (listing != null && listing.status == "active"))
                    if (showSaleConfirmationCard) {
                        MessagingSaleConfirmationCard(
                            listing = listing,
                            existingConfirmation = saleConfirmation,
                            currentUserId = currentUserId,
                            counterpartyName = counterpartyName ?: otherPartyName,
                            isSubmitting = saleActionBusy,
                            onOpenConfirmDialog = { showConfirmSaleDialog = true },
                            onWithdraw = {
                                saleConfirmation?.id?.let(onWithdrawSaleConfirmation)
                            },
                            onOpenCertificate = { showSaleCertificateDialog = true },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (messagesState) {
                            is UiState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }

                            is UiState.Error -> {
                                Column(Modifier.padding(16.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.ChatBubbleOutline,
                                        title = "Could not load messages",
                                        subtitle = messagesState.message
                                    )
                                }
                            }

                            is UiState.Success -> {
                                if (messages.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EmptyStateCard(
                                            icon = Icons.Outlined.ChatBubbleOutline,
                                            title = "Message ${listing?.sellerName ?: otherPartyName}",
                                            subtitle = "Ask about ${listing?.title ?: "this car"}, schedule a local test drive, or confirm payment options. Tap any quick question below or write your own message."
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("chat_messages_list"),
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (hasMoreMessages) {
                                            item(key = "load_earlier_chat_messages") {
                                                LoadMoreActionButton(
                                                    label = stringResource(R.string.load_earlier_messages),
                                                    isLoading = isLoadingMoreMessages,
                                                    onClick = onLoadEarlierMessages,
                                                    testTag = "load_earlier_messages_button"
                                                )
                                            }
                                        }
                                        items(messages, key = { it.id }) { msg ->
                                            ChatBubbleRow(
                                                message = msg,
                                                isMine = msg.senderId == currentUserId,
                                                onExpandInsuranceDoc = { doc -> previewInsuranceDoc = doc }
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
    if (showTransitSheet && listing != null) {
        TransitInsuranceFlowSheet(
            listing = listing,
            existingPass = transitPass,
            currentUserId = currentUserId,
            currentUserName = currentUserDisplayName,
            counterpartyId = counterpartyId,
            counterpartyName = counterpartyName,
            isSubmitting = transitActionBusy,
            onPropose = { buyerId, buyerName, duration, tier, deliveryMethod, handoffCity, handoffNotes ->
                onProposeTransitPass(
                    listing,
                    buyerId,
                    buyerName,
                    duration,
                    tier,
                    deliveryMethod,
                    handoffCity,
                    handoffNotes
                )
            },
            onConfirmAndFinalize = onConfirmTransitPass,
            onCancelPass = onCancelTransitPass,
            onDismiss = { showTransitSheet = false }
        )
    }
    if (showRegistrationSheet) {
        val sheetVehicleTitle = listing?.let { "${it.year} ${it.title}" }
            ?: conversation?.listingTitle
            ?: "Vehicle"
        val sheetListingId = listing?.id ?: conversation?.listingId.orEmpty()
        RegistrationPrepModalSheet(
            vehicleTitle = sheetVehicleTitle,
            vehiclePrice = regVehiclePrice,
            draft = effectiveRegDraft,
            onDraftChange = { updated ->
                if (sheetListingId.isNotBlank()) {
                    onUpdateRegistrationDraft(sheetListingId, updated)
                }
            },
            onOpenPrintablePass = {
                showRegistrationSheet = false
                showPrintablePassDialog = true
            },
            onShareToChat = if (listing != null && !isOwnListing) {
                {
                    onShareRegistrationToChat(listing, effectiveRegDraft, regBreakdown)
                    showRegistrationSheet = false
                }
            } else null,
            onDismiss = { showRegistrationSheet = false }
        )
    }
    if (showPrintablePassDialog) {
        val buyerDisplayName = when {
            saleConfirmation != null -> saleConfirmation.buyerName
            conversation != null -> conversation.buyerName
            else -> currentUserDisplayName
        }
        val sellerDisplayName = listing?.sellerName
            ?: saleConfirmation?.sellerName
            ?: conversation?.sellerName
            ?: otherPartyName
        val passDocument = remember(listing, saleConfirmation, transitPass, buyerDisplayName, sellerDisplayName, effectiveRegDraft, regBreakdown) {
            JurisdictionRegistrationEngine.buildPrintableTransitDocument(
                listing = listing,
                saleConfirmation = saleConfirmation,
                transitPass = transitPass,
                buyerName = buyerDisplayName,
                sellerName = sellerDisplayName,
                draft = effectiveRegDraft,
                breakdown = regBreakdown
            )
        }
        PrintableTransitPassDialog(
            document = passDocument,
            onDismiss = { showPrintablePassDialog = false }
        )
    }
    if (showBackupProtectionSheet) {
        val sheetVehicleTitle = listing?.let { "${it.year} ${it.title}" }
            ?: conversation?.listingTitle
            ?: "Vehicle"
        val sheetListingId = listing?.id ?: conversation?.listingId.orEmpty()
        BackupProtectionConfiguratorSheet(
            vehicleTitle = sheetVehicleTitle,
            vehiclePriceUsd = regVehiclePrice,
            hasVin = !listing?.vin.isNullOrBlank(),
            isSellerVerified = isSellerVerifiedForThread,
            draft = effectiveProtectionDraft,
            assessment = protectionAssessment,
            onDraftChange = { updated ->
                if (sheetListingId.isNotBlank()) {
                    onUpdateBackupProtectionDraft(sheetListingId, updated)
                }
            },
            onOpenPdf = {
                showBackupProtectionSheet = false
                showBackupProtectionPdf = true
            },
            onShareToChat = if (listing != null && !isOwnListing) {
                {
                    onShareBackupProtectionToChat(listing, effectiveProtectionDraft, protectionAssessment)
                    showBackupProtectionSheet = false
                }
            } else null,
            onDismiss = { showBackupProtectionSheet = false }
        )
    }
    if (showBackupProtectionPdf) {
        val buyerDisplayName = when {
            saleConfirmation != null -> saleConfirmation.buyerName
            conversation != null -> conversation.buyerName
            else -> currentUserDisplayName
        }
        val sellerDisplayName = listing?.sellerName
            ?: saleConfirmation?.sellerName
            ?: conversation?.sellerName
            ?: otherPartyName
        val doc = remember(listing, isSellerVerifiedForThread, buyerDisplayName, sellerDisplayName, effectiveProtectionDraft, protectionAssessment) {
            BackupProtectionEngine.buildDocument(
                listing = listing,
                isSellerVerified = isSellerVerifiedForThread,
                buyerName = buyerDisplayName,
                sellerName = sellerDisplayName,
                draft = effectiveProtectionDraft,
                assessment = protectionAssessment
            )
        }
        BackupProtectionPdfDialog(
            document = doc,
            onDismiss = { showBackupProtectionPdf = false }
        )
    }
    if (showConfirmSaleDialog) {
        ConfirmVehicleSaleDialog(
            listing = listing,
            existingConfirmation = saleConfirmation,
            currentUserId = currentUserId,
            isSubmitting = saleActionBusy,
            registrationDraft = effectiveRegDraft,
            registrationBreakdown = regBreakdown,
            onEditRegistration = {
                showConfirmSaleDialog = false
                showRegistrationSheet = true
            },
            backupProtectionDraft = effectiveProtectionDraft,
            backupProtectionAssessment = protectionAssessment,
            onEditBackupProtection = {
                showConfirmSaleDialog = false
                showBackupProtectionSheet = true
            },
            onDismiss = { showConfirmSaleDialog = false },
            onSubmit = { agreedPriceUsd, paymentMethod ->
                val preSigningNote = buildString {
                    append("Reg: ${regBreakdown.cityRule.cityName}, ${regBreakdown.countyRule.countyName}, ${regBreakdown.stateRule.stateCode}")
                    append(" (${regBreakdown.titleServiceType.shortLabel}")
                    if (effectiveRegDraft.includeOnlineNotary) append(", Online Notary RON")
                    if (effectiveRegDraft.includePrintableTransitPass) append(", ${regBreakdown.validPermitDays}d Pass")
                    if (effectiveRegDraft.secondaryHolder.isValid) append(", Sec. Holder: ${effectiveRegDraft.secondaryHolder.displaySummary}")
                    append(").")
                    append(" Backup Shield: ${protectionAssessment.grade.label} (${effectiveProtectionDraft.titleSecurityMode.shortLabel}, ${effectiveProtectionDraft.cureGraceDays}d cure, ${effectiveProtectionDraft.voluntaryReturnWindowDays}d return).")
                }
                onConfirmSale(agreedPriceUsd, paymentMethod, preSigningNote) { result ->
                    if (result != null) {
                        showConfirmSaleDialog = false
                        if (SaleConfirmationHelpers.isCompleted(result)) {
                            showSaleCertificateDialog = true
                        }
                    }
                }
            }
        )
    }
    if (showSaleCertificateDialog && saleConfirmation != null) {
        val sellerIdForBadge = saleConfirmation.sellerId
        val isSellerVerified = (listing != null && listing.sellerVerified) ||
            verifiedSellerIds.contains(sellerIdForBadge)
        DigitalSaleCertificateDialog(
            confirmation = saleConfirmation,
            isSellerVerified = isSellerVerified,
            secondaryHolderSummary = effectiveRegDraft.secondaryHolder.displaySummary.takeIf { effectiveRegDraft.secondaryHolder.isValid },
            onDismiss = { showSaleCertificateDialog = false }
        )
    }
    if (showGenerateFromSaleDialog && saleConfirmation != null) {
        GenerateInsuranceFromSaleDialog(
            vehicleTitle = listing?.title ?: saleConfirmation.listingTitle,
            vehiclePrice = listing?.price ?: saleConfirmation.agreedPriceUsd,
            vehicleYear = listing?.year ?: saleConfirmation.listingYear,
            defaultCity = listing?.city.orEmpty().ifBlank { "Local Meetup" },
            isSubmitting = transitActionBusy,
            onDismiss = { showGenerateFromSaleDialog = false },
            onGenerate = { duration, tier, deliveryMethod, handoffCity ->
                onGenerateInsuranceFromSale(
                    saleConfirmation,
                    duration,
                    tier,
                    deliveryMethod,
                    handoffCity
                ) { ok ->
                    if (ok) {
                        showGenerateFromSaleDialog = false
                    }
                }
            }
        )
    }
    previewInsuranceDoc?.let { doc ->
        PdfInsuranceFullPreviewDialog(
            document = doc,
            onDismiss = { previewInsuranceDoc = null }
        )
    }
    if (showAuctionArena && matchingAuction != null) {
        LiveAuctionArenaDialog(
            auction = matchingAuction,
            currentUserId = currentUserId,
            onPlaceBid = { amountUsd -> onPlaceAuctionBid(matchingAuction.id, amountUsd) },
            onRsvpAttendee = { onRsvpAuction(matchingAuction.id) },
            myProxyBid = matchingProxyBid,
            onSetProxyBid = { maxUsd, enabled -> onSetProxyBid(matchingAuction.id, maxUsd, enabled) },
            onAcceptToClosingRoom = {
                onAcceptAuctionToClosing(matchingAuction) { room ->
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
        TitleClosingWizardSheet(
            existingRoom = liveRoom,
            activeConversations = activeConversations,
            currentUserId = currentUserId,
            onSaveClosingRoom = { updatedRoom, silent ->
                onSaveClosingRoom(updatedRoom, silent) { saved ->
                    handoffClosingRoom = saved
                }
            },
            onSendSummaryToChat = { summary ->
                onSendMessage(summary, null, false) { }
            },
            driveSureInspection = driveSureInspection,
            onOpenDriveSureInspection = { showDriveSureSheet = true },
            dealDeskNegotiation = dealDeskNegotiation,
            onOpenDealDesk = if (dealDeskNegotiation != null) {
                {
                    handoffClosingRoom = null
                    showDealDeskSheet = true
                }
            } else null,
            onOpenListingForReview = { reviewListingId ->
                handoffClosingRoom = null
                onOpenListing(reviewListingId)
            },
            onDismiss = { handoffClosingRoom = null }
        )
    }

    if (showDriveSureSheet) {
        val sheetTitle = listing?.title ?: conversation?.listingTitle.orEmpty()
        DriveSureInspectionSheet(
            listing = listing,
            vehicleTitle = sheetTitle,
            currentUserId = currentUserId,
            currentUserName = currentUserDisplayName,
            inspection = driveSureInspection,
            isBusy = inspectionBusy,
            onDismiss = { showDriveSureSheet = false },
            onSubmitRequest = onSubmitInspectionRequest,
            onAccept = onAcceptInspection,
            onCounterProposal = onCounterInspection,
            onDecline = onDeclineInspection,
            onCancel = onCancelInspection,
            onSaveDraft = onSaveInspectionDraft,
            onFinalize = onFinalizeInspection
        )
    }

    if (showDealDeskSheet) {
        val isDealOwner = listing?.sellerId == currentUserId || conversation?.sellerId == currentUserId
        val activeConvId = conversation?.id ?: if (targetListingId.isNotBlank()) {
            ListingInquiryHelper.resolveConversationId(targetListingId, currentUserId)
        } else ""
        DealDeskSheet(
            listing = listing,
            conversationId = activeConvId,
            deal = dealDeskNegotiation,
            currentUserId = currentUserId,
            isOwner = isDealOwner,
            isBusy = dealDeskBusy,
            onSubmitInitialOffer = { input ->
                listing?.let { targetCar ->
                    onSubmitDealDeskOffer(targetCar, activeConvId, input)
                }
            },
            onSubmitRevisedOffer = onSubmitRevisedDealDeskOffer,
            onCounterOffer = onCounterDealDeskOffer,
            onAcceptOffer = onAcceptDealDeskOffer,
            onDeclineOffer = onDeclineDealDeskOffer,
            onWithdrawOffer = onWithdrawDealDeskOffer,
            onCancelTitleContingency = onCancelDealDeskTitleContingency,
            linkedClosingRoom = closingRoom,
            closingRoomBusy = closingRoomBusy,
            onOpenClosingRoom = { acceptedDeal ->
                showDealDeskSheet = false
                onCreateClosingFromDealDesk(acceptedDeal) { room ->
                    handoffClosingRoom = room
                }
            },
            onDismiss = { showDealDeskSheet = false }
        )
    }

    if ((showTestDriveSheet || reschedulingTestDrive != null) && listing != null) {
        val activeAppt = reschedulingTestDrive
        val defaultSpot = activeAppt?.meetupLocation?.ifBlank { null }
            ?: "${listing.effectiveDealerName()} · ${listing.city}"
        TestDriveScheduleSheet(
            listingTitle = listing.title,
            defaultLocation = defaultSpot,
            isRescheduleMode = activeAppt != null,
            isBusy = testDriveBusy,
            initialDateLabel = activeAppt?.scheduledDateLabel.orEmpty(),
            initialTimeWindowLabel = activeAppt?.timeWindowLabel.orEmpty(),
            initialHasTradeIn = activeAppt?.hasTradeIn == true,
            initialTradeInSummary = activeAppt?.tradeInSummary.orEmpty(),
            onSubmit = { dateLabel, timeWindowLabel, location, note, hasTradeIn, tradeInSummary ->
                if (activeAppt != null) {
                    onRescheduleTestDrive(
                        activeAppt,
                        dateLabel,
                        timeWindowLabel,
                        location,
                        note
                    ) { ok ->
                        if (ok) reschedulingTestDrive = null
                    }
                } else {
                    onProposeOrReRequestTestDrive(
                        listing,
                        dateLabel,
                        timeWindowLabel,
                        location,
                        note,
                        hasTradeIn,
                        tradeInSummary.takeIf { hasTradeIn && it.isNotBlank() },
                        testDriveAppointment
                    ) { ok ->
                        if (ok) showTestDriveSheet = false
                    }
                }
            },
            onDismiss = {
                showTestDriveSheet = false
                reschedulingTestDrive = null
            }
        )
    }
}

@Composable
private fun ReferencedCarListingCard(
    listing: CarListing?,
    conversation: Conversation?,
    sellerRating: SellerRatingSummary?,
    isSellerVerified: Boolean = false,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val title = listing?.title ?: conversation?.listingTitle.orEmpty()
    val price = listing?.price ?: conversation?.listingPrice ?: 0L
    val imageKey = listing?.imageKey ?: conversation?.listingImageKey ?: "sedan"
    val photoBase64 = listing?.photoBase64

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("referenced_listing_card")
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.referencing_listing_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (listing != null && listing.status != "active") {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = listing.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = Formatters.price(price),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (listing != null) {
                        Text(
                            text = buildString {
                                append(Formatters.mileage(listing.mileage))
                                if (listing.city.isNotBlank()) append(" · ${listing.city}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (listing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Seller: ${listing.sellerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSellerVerified) {
                            SellerVerifiedBadge(compact = true)
                        }
                        if (sellerRating != null) {
                            SellerRatingPill(summary = sellerRating)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    onExpandInsuranceDoc: (InsuranceSummaryDocument) -> Unit
) {
    val parsedInsuranceDoc = remember(message.text) {
        InsuranceSummaryDocumentCodec.parse(message.text)
    }
    if (parsedInsuranceDoc != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PdfLikeInsuranceDocumentCard(
                document = parsedInsuranceDoc,
                senderTimestamp = Formatters.relativeTime(message.createdAt),
                onExpandPreview = { onExpandInsuranceDoc(parsedInsuranceDoc) },
                modifier = Modifier.widthIn(max = 460.dp)
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier
                .widthIn(max = 310.dp)
                .testTag("chat_message_bubble_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isMine && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = Formatters.relativeTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    }
                )
            }
        }
    }
}
