package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.PromissoryMilestone
import com.example.data.model.PromissoryNoteDocument
import com.example.data.model.PromissoryPartySignature
import com.example.data.model.PromissorySchedule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ClosingConfirmationEngine
import com.example.data.model.ClosingDocumentVault
import com.example.data.model.ClosingKnowledgeQuizEngine
import com.example.data.model.ClosingPacketTab
import com.example.data.model.ClosingPartyRole
import com.example.data.model.ClosingPaymentMethod
import com.example.data.model.ClosingRoom
import com.example.data.model.ClosingStage
import com.example.data.model.ClosingWizardProgressCalculator
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.CoSignerRole
import com.example.data.model.Conversation
import com.example.data.model.DealDeskClosingHandoffEngine
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealDeskStatus
import com.example.data.model.DriveSureInspection
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.NoteSignatureSnapshot
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.NotaryWitnessRecord
import com.example.data.model.PhysicalHandoverChecklistEngine
import com.example.data.model.OdometerBrandStatus
import com.example.data.model.StateRuleComparisonEngine
import com.example.data.model.VerificationDocStatus
import com.example.data.model.VerificationDocumentAttachment
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val WizardStepLabels = ClosingStage.all.map { it.label }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TitleClosingWizardSheet(
    initialOriginState: String = "CA",
    initialDestinationState: String = "KY",
    initialVehicleTitle: String = "",
    initialVin: String = "",
    initialSalePriceUsd: Long = 18_000L,
    initialBuyerName: String = "",
    initialSellerName: String = "",
    existingRoom: ClosingRoom? = null,
    activeConversations: List<Conversation> = emptyList(),
    currentUserId: String = "",
    initialStep: Int = 0,
    onSaveClosingRoom: ((ClosingRoom, Boolean) -> Unit)? = null,
    onSendSummaryToChat: ((String) -> Unit)? = null,
    driveSureInspection: DriveSureInspection? = null,
    onOpenDriveSureInspection: (() -> Unit)? = null,
    dealDeskNegotiation: DealDeskNegotiation? = null,
    onOpenDealDesk: (() -> Unit)? = null,
    onOpenListingForReview: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    var activeRoomId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(
            existingRoom?.effectiveRoomId()?.takeIf { it.isNotBlank() }
                ?: "room_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        )
    }
    var activeRoomCode by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(
            existingRoom?.roomCode?.takeIf { it.isNotBlank() }
                ?: ClosingRoom.buildRoomCode(
                    origin = existingRoom?.originStateCode ?: initialOriginState,
                    dest = existingRoom?.destinationStateCode ?: initialDestinationState,
                    seed = existingRoom?.effectiveRoomId().orEmpty().ifBlank { initialVehicleTitle.ifBlank { "NEW" } }
                )
        )
    }
    var activeCreatorId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.creatorId?.takeIf { it.isNotBlank() } ?: currentUserId)
    }
    var linkedBuyerId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.buyerId.orEmpty())
    }
    var linkedSellerId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.sellerId.orEmpty())
    }
    var linkedListingId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.listingId)
    }
    var linkedDealDeskId by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskId)
    }
    var linkedDealDeskVersion by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskVersionNumber)
    }
    var linkedDealDeskAgreedPrice by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskAgreedPriceUsd)
    }
    var linkedDealDeskCreditedDeposit by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskCreditedDepositUsd)
    }
    var linkedDealDeskPickupDate by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskPickupDateLabel)
    }
    var linkedDealDeskCleanTitleContingency by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskCleanTitleContingency ?: false)
    }
    var linkedDealDeskTitleContingencyNote by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskTitleContingencyNote)
    }
    var linkedDealDeskHandoffStatus by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom?.dealDeskHandoffStatus)
    }
    var hasDirtyOrSynced by rememberSaveable(existingRoom?.effectiveRoomId()) {
        mutableStateOf(existingRoom != null)
    }

    var currentStep by rememberSaveable {
        mutableIntStateOf(ClosingStage.fromLegacyStep(initialStep).index)
    }
    var originState by rememberSaveable {
        mutableStateOf((existingRoom?.originStateCode ?: initialOriginState).uppercase(Locale.US))
    }
    var destState by rememberSaveable {
        mutableStateOf((existingRoom?.destinationStateCode ?: initialDestinationState).uppercase(Locale.US))
    }
    var vehicleTitle by rememberSaveable { mutableStateOf(existingRoom?.vehicleTitle ?: initialVehicleTitle) }
    var vin by rememberSaveable { mutableStateOf(existingRoom?.vin ?: initialVin) }
    var odometerMilesInput by rememberSaveable {
        mutableStateOf((existingRoom?.odometerMiles ?: 42_500L).toString())
    }
    var odometerBrand by rememberSaveable {
        mutableStateOf(existingRoom?.effectiveOdometerBrand() ?: OdometerBrandStatus.ACTUAL)
    }
    var salePriceInput by rememberSaveable {
        mutableStateOf((existingRoom?.salePriceUsd ?: initialSalePriceUsd).toString())
    }
    var buyerName by rememberSaveable { mutableStateOf(existingRoom?.buyerName ?: initialBuyerName) }
    var sellerName by rememberSaveable { mutableStateOf(existingRoom?.sellerName ?: initialSellerName) }
    var hasLienholder by rememberSaveable { mutableStateOf(existingRoom?.hasLienholder ?: false) }
    var lienPayoffInput by rememberSaveable { mutableStateOf((existingRoom?.lienPayoffUsd ?: 0L).toString()) }

    // Payment Milestones State
    var paymentMethod by rememberSaveable {
        mutableStateOf(
            ClosingPaymentMethod.entries.firstOrNull { it.name == existingRoom?.paymentMethodName }
                ?: ClosingPaymentMethod.CASHIERS_CHECK
        )
    }
    var completedPaymentIds by remember {
        mutableStateOf(existingRoom?.completedPaymentIds?.toSet() ?: emptySet())
    }
    var paymentTimestamps by remember {
        mutableStateOf(existingRoom?.paymentTimestamps ?: emptyMap())
    }
    var buyerSentPaymentIds by remember {
        mutableStateOf(existingRoom?.buyerSentPaymentIds?.toSet() ?: emptySet())
    }
    var sellerConfirmedPaymentIds by remember {
        mutableStateOf(existingRoom?.sellerConfirmedPaymentIds?.toSet() ?: emptySet())
    }
    var paymentReferenceNotes by remember {
        mutableStateOf(existingRoom?.paymentReferenceNotes ?: emptyMap())
    }

    // Required Signatures State
    var completedSignatureIds by remember {
        mutableStateOf(existingRoom?.completedSignatureIds?.toSet() ?: emptySet())
    }
    var signatureTimestamps by remember {
        mutableStateOf(existingRoom?.signatureTimestamps ?: emptyMap())
    }

    // Co-Signer & Guarantor Electronic Approval State
    var coSignerApproval by remember {
        mutableStateOf(
            if (existingRoom == null) CoSignerApprovalRecord()
            else CoSignerApprovalRecord(
                required = existingRoom.coSignerRequired,
                role = CoSignerRole.entries.firstOrNull { it.name == existingRoom.coSignerRoleName } ?: CoSignerRole.CO_BUYER,
                fullName = existingRoom.coSignerName,
                contact = existingRoom.coSignerContact,
                status = ElectronicApprovalStatus.entries.firstOrNull { it.name == existingRoom.coSignerStatusName }
                    ?: ElectronicApprovalStatus.NOT_REQUIRED,
                typedSignature = existingRoom.coSignerTypedSig,
                approvalCode = existingRoom.coSignerApprovalCode,
                approvedAtFormatted = existingRoom.coSignerApprovedAt
            )
        )
    }

    // Buyer & Co-Signer ID / Proof of Residence Vault Attachments
    var verificationAttachments by remember { mutableStateOf(emptyList<VerificationDocumentAttachment>()) }

    // Notary & Witness Execution State
    var notaryModeOverride by remember {
        mutableStateOf(
            existingRoom?.let { room ->
                NotaryExecutionMode.entries.firstOrNull { it.name == room.notaryModeName }
            }
        )
    }
    var notaryName by rememberSaveable { mutableStateOf(existingRoom?.notaryName.orEmpty()) }
    var commissionExpiry by rememberSaveable { mutableStateOf(existingRoom?.commissionExpiry.orEmpty()) }
    var witness1Name by rememberSaveable { mutableStateOf(existingRoom?.witness1Name.orEmpty()) }
    var witness2Name by rememberSaveable { mutableStateOf(existingRoom?.witness2Name.orEmpty()) }
    var confirmedNotPreSigned by rememberSaveable { mutableStateOf(existingRoom?.confirmedNotPreSigned ?: false) }

    // Pre-Signing Knowledge Quiz State
    var quizAnswers by remember { mutableStateOf(existingRoom?.quizAnswers ?: emptyMap()) }

    // Compliance Readiness Checklist State
    var completedChecklistIds by remember {
        mutableStateOf(existingRoom?.completedChecklistIds?.toSet() ?: emptySet())
    }
    var handoverChecklistIds by remember {
        mutableStateOf(existingRoom?.handoverChecklistIds?.toSet() ?: emptySet())
    }
    var handoverTimestamps by remember {
        mutableStateOf(existingRoom?.handoverTimestamps ?: emptyMap())
    }
    var billOfSaleGeneratedAt by rememberSaveable {
        mutableStateOf(existingRoom?.billOfSaleGeneratedAt)
    }
    var showBillOfSalePreview by rememberSaveable { mutableStateOf(false) }
    var lastAutoCheckedModelYear by rememberSaveable { mutableStateOf<Int?>(null) }

    // Get Now Pay Later (Promissory Note Agreement) State
    var payLaterEnabled by rememberSaveable { mutableStateOf(existingRoom?.payLaterEnabled ?: false) }
    var payLaterDownPaymentUsd by rememberSaveable {
        mutableStateOf(existingRoom?.payLaterDownPaymentUsd ?: (initialSalePriceUsd * 10 / 100))
    }
    var payLaterTermMonths by rememberSaveable { mutableStateOf(existingRoom?.payLaterTermMonths ?: 36) }
    var payLaterCadence by rememberSaveable { mutableStateOf(existingRoom?.payLaterCadence ?: "Monthly") }
    var payLaterCureGraceDays by rememberSaveable { mutableStateOf(existingRoom?.payLaterCureGraceDays ?: 7) }
    var showUnifiedPacket by rememberSaveable { mutableStateOf(false) }
    var unifiedPacketInitialTab by rememberSaveable { mutableStateOf(ClosingPacketTab.BILL_OF_SALE) }

    // Dual-party Promissory Note typed e-signatures & ESIGN intent attestation
    var buyerNoteTypedSig by rememberSaveable {
        mutableStateOf(
            existingRoom?.buyerNoteTypedSig?.ifBlank {
                existingRoom.signatureTimestamps[PromissoryNotePdfExporter.KEY_BUYER_NOTE_SIG].orEmpty()
            }.orEmpty()
        )
    }
    var buyerNoteSignedAt by rememberSaveable { mutableStateOf(existingRoom?.buyerNoteSignedAt) }
    var buyerNoteIntentAttested by rememberSaveable { mutableStateOf(existingRoom?.buyerNoteIntentAttested ?: false) }
    var sellerNoteTypedSig by rememberSaveable {
        mutableStateOf(
            existingRoom?.sellerNoteTypedSig?.ifBlank {
                existingRoom.signatureTimestamps[PromissoryNotePdfExporter.KEY_SELLER_NOTE_SIG].orEmpty()
            }.orEmpty()
        )
    }
    var sellerNoteSignedAt by rememberSaveable { mutableStateOf(existingRoom?.sellerNoteSignedAt) }
    var sellerNoteIntentAttested by rememberSaveable { mutableStateOf(existingRoom?.sellerNoteIntentAttested ?: false) }

    val noteSignatures = remember(
        buyerNoteTypedSig, buyerNoteSignedAt, buyerNoteIntentAttested,
        sellerNoteTypedSig, sellerNoteSignedAt, sellerNoteIntentAttested
    ) {
        NoteSignatureSnapshot(
            buyerTypedSig = buyerNoteTypedSig,
            buyerSignedAt = buyerNoteSignedAt,
            buyerIntentAttested = buyerNoteIntentAttested,
            sellerTypedSig = sellerNoteTypedSig,
            sellerSignedAt = sellerNoteSignedAt,
            sellerIntentAttested = sellerNoteIntentAttested
        )
    }

    val partyRole = remember(activeCreatorId, linkedBuyerId, linkedSellerId, currentUserId) {
        ClosingConfirmationEngine.resolvePartyRole(
            creatorId = activeCreatorId,
            buyerId = linkedBuyerId,
            sellerId = linkedSellerId,
            currentUserId = currentUserId
        )
    }

    // Pull incoming live Firestore updates from the other party if updated remotely
    LaunchedEffect(existingRoom?.updatedAt) {
        val remote = existingRoom ?: return@LaunchedEffect
        if (remote.effectiveRoomId() != activeRoomId) return@LaunchedEffect
        completedPaymentIds = remote.completedPaymentIds.toSet()
        paymentTimestamps = remote.paymentTimestamps
        buyerSentPaymentIds = remote.buyerSentPaymentIds.toSet()
        sellerConfirmedPaymentIds = remote.sellerConfirmedPaymentIds.toSet()
        paymentReferenceNotes = remote.paymentReferenceNotes
        completedSignatureIds = remote.completedSignatureIds.toSet()
        signatureTimestamps = remote.signatureTimestamps
        completedChecklistIds = remote.completedChecklistIds.toSet()
        handoverChecklistIds = remote.handoverChecklistIds.toSet()
        handoverTimestamps = remote.handoverTimestamps
        quizAnswers = remote.quizAnswers
        if (remote.billOfSaleGeneratedAt != null) {
            billOfSaleGeneratedAt = remote.billOfSaleGeneratedAt
        }
        if (remote.payLaterEnabled != payLaterEnabled) {
            payLaterEnabled = remote.payLaterEnabled
        }
        payLaterDownPaymentUsd = remote.payLaterDownPaymentUsd
        payLaterTermMonths = remote.payLaterTermMonths
        payLaterCadence = remote.payLaterCadence
        payLaterCureGraceDays = remote.payLaterCureGraceDays
        if (remote.buyerNoteTypedSig.isNotBlank() || remote.buyerNoteSignedAt != null) {
            buyerNoteTypedSig = remote.buyerNoteTypedSig
            buyerNoteSignedAt = remote.buyerNoteSignedAt
            buyerNoteIntentAttested = remote.buyerNoteIntentAttested
        }
        if (remote.sellerNoteTypedSig.isNotBlank() || remote.sellerNoteSignedAt != null) {
            sellerNoteTypedSig = remote.sellerNoteTypedSig
            sellerNoteSignedAt = remote.sellerNoteSignedAt
            sellerNoteIntentAttested = remote.sellerNoteIntentAttested
        }
        if (remote.coSignerRequired || remote.coSignerStatusName != ElectronicApprovalStatus.NOT_REQUIRED.name) {
            coSignerApproval = CoSignerApprovalRecord(
                required = remote.coSignerRequired,
                role = CoSignerRole.entries.firstOrNull { it.name == remote.coSignerRoleName } ?: CoSignerRole.CO_BUYER,
                fullName = remote.coSignerName,
                contact = remote.coSignerContact,
                status = ElectronicApprovalStatus.entries.firstOrNull { it.name == remote.coSignerStatusName }
                    ?: ElectronicApprovalStatus.NOT_REQUIRED,
                typedSignature = remote.coSignerTypedSig,
                approvalCode = remote.coSignerApprovalCode,
                approvedAtFormatted = remote.coSignerApprovedAt
            )
        }
        if (remote.dealDeskId != null) {
            linkedDealDeskId = remote.dealDeskId
            linkedDealDeskVersion = remote.dealDeskVersionNumber
            linkedDealDeskAgreedPrice = remote.dealDeskAgreedPriceUsd
            linkedDealDeskCreditedDeposit = remote.dealDeskCreditedDepositUsd
            linkedDealDeskPickupDate = remote.dealDeskPickupDateLabel
            linkedDealDeskCleanTitleContingency = remote.dealDeskCleanTitleContingency
            linkedDealDeskTitleContingencyNote = remote.dealDeskTitleContingencyNote
            linkedDealDeskHandoffStatus = remote.dealDeskHandoffStatus
        }
    }

    val salePrice = salePriceInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val lienPayoff = lienPayoffInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val odometerMiles = odometerMilesInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

    val promissorySchedule = remember(salePrice, payLaterDownPaymentUsd, payLaterTermMonths, payLaterCadence, payLaterCureGraceDays) {
        InstallmentPromissoryNoteEngine.calculateSchedule(
            purchasePriceUsd = salePrice,
            downPaymentUsd = payLaterDownPaymentUsd,
            termMonths = payLaterTermMonths,
            cadence = payLaterCadence,
            cureGraceDays = payLaterCureGraceDays
        )
    }

    val comparison = remember(originState, destState, vehicleTitle, salePrice) {
        StateRuleComparisonEngine.compare(
            originStateCode = originState,
            destinationStateCode = destState,
            vehicleTitle = vehicleTitle,
            salePriceUsd = salePrice
        )
    }

    val promissoryDocument = remember(
        activeRoomCode, vehicleTitle, vin, buyerName, sellerName,
        salePrice, comparison.originRule.stateCode, comparison.destinationRule.stateCode,
        promissorySchedule, noteSignatures
    ) {
        val buyerSig = noteSignatures.takeIf { it.buyerSigned }?.let {
            PromissoryPartySignature(
                name = buyerName.ifBlank { "Buyer" },
                role = "Buyer / Debtor",
                typedSignature = it.buyerTypedSig,
                signedAtFormatted = it.buyerSignedAt.orEmpty()
            )
        }
        val sellerSig = noteSignatures.takeIf { it.sellerSigned }?.let {
            PromissoryPartySignature(
                name = sellerName.ifBlank { "Seller" },
                role = "Seller / Secured Party",
                typedSignature = it.sellerTypedSig,
                signedAtFormatted = it.sellerSignedAt.orEmpty()
            )
        }
        InstallmentPromissoryNoteEngine.buildDocument(
            roomCode = activeRoomCode,
            vehicleTitle = vehicleTitle,
            vin = vin,
            governingState = comparison.destinationRule.stateCode.ifBlank { comparison.originRule.stateCode },
            buyerName = buyerName,
            sellerName = sellerName,
            schedule = promissorySchedule,
            buyerSignature = buyerSig,
            sellerSignature = sellerSig
        )
    }

    val wizardChecklist = remember(comparison) {
        StateRuleComparisonEngine.buildWizardChecklist(comparison)
    }
    val defaultPaymentMilestones = remember(salePrice, hasLienholder, lienPayoff) {
        StateRuleComparisonEngine.buildDefaultPaymentMilestones(
            salePriceUsd = salePrice,
            hasLienholder = hasLienholder,
            lienPayoffUsd = lienPayoff
        )
    }
    val paymentMilestones = remember(payLaterEnabled, defaultPaymentMilestones, promissorySchedule) {
        if (payLaterEnabled) {
            promissorySchedule.milestones.map { ms ->
                com.example.data.model.PaymentMilestoneItem(
                    id = ms.id,
                    title = ms.title,
                    detail = ms.detail,
                    amountUsd = ms.amountUsd,
                    isVerificationStep = false
                )
            }
        } else {
            defaultPaymentMilestones
        }
    }
    val signatureItems = remember(comparison, hasLienholder) {
        StateRuleComparisonEngine.buildSignatureRequirements(
            comparison = comparison,
            hasLienholder = hasLienholder
        )
    }
    val effectiveNotaryMode = notaryModeOverride ?: remember(comparison) {
        StateRuleComparisonEngine.defaultNotaryMode(comparison)
    }
    val notaryWitnessRecord = remember(
        effectiveNotaryMode, notaryName, commissionExpiry, witness1Name, witness2Name, confirmedNotPreSigned
    ) {
        NotaryWitnessRecord(
            mode = effectiveNotaryMode,
            notaryName = notaryName,
            commissionExpiry = commissionExpiry,
            witness1Name = witness1Name,
            witness2Name = witness2Name,
            confirmedNotPreSigned = confirmedNotPreSigned
        )
    }
    val quizQuestions = remember(comparison, paymentMethod, hasLienholder) {
        ClosingKnowledgeQuizEngine.buildQuestions(
            comparison = comparison,
            paymentMethod = paymentMethod,
            hasLienholder = hasLienholder
        )
    }
    val quizEvaluation = remember(quizQuestions, quizAnswers) {
        ClosingKnowledgeQuizEngine.evaluate(quizQuestions, quizAnswers)
    }

    val binderDoc = remember(
        vehicleTitle, vin, buyerName, sellerName, comparison, wizardChecklist,
        completedChecklistIds, paymentMethod, paymentMilestones, completedPaymentIds,
        signatureItems, completedSignatureIds, notaryWitnessRecord, coSignerApproval,
        verificationAttachments
    ) {
        UnifiedClosingBinderPdfExporter.buildDocument(
            vehicleTitle = vehicleTitle,
            vin = vin,
            buyerName = buyerName,
            sellerName = sellerName,
            comparison = comparison,
            checklistItems = wizardChecklist,
            completedItemIds = completedChecklistIds,
            paymentMethod = paymentMethod,
            paymentMilestones = paymentMilestones,
            completedPaymentIds = completedPaymentIds,
            signatureItems = signatureItems,
            completedSignatureIds = completedSignatureIds,
            notaryWitnessRecord = notaryWitnessRecord,
            coSignerApproval = coSignerApproval,
            verificationAttachments = verificationAttachments
        )
    }

    val auditTrailDoc = remember(binderDoc, signatureTimestamps, paymentTimestamps) {
        ClosingAuditTrailPdfExporter.buildDocument(
            binderDoc = binderDoc,
            signatureTimestamps = signatureTimestamps,
            paymentTimestamps = paymentTimestamps
        )
    }

    LaunchedEffect(comparison.modelYear) {
        val my = comparison.modelYear ?: return@LaunchedEffect
        if (lastAutoCheckedModelYear == my) return@LaunchedEffect
        lastAutoCheckedModelYear = my
        if (!comparison.odometerEvaluation.disclosureRequired && odometerBrand == OdometerBrandStatus.ACTUAL) {
            odometerBrand = OdometerBrandStatus.EXEMPT
            hasDirtyOrSynced = true
        } else if (comparison.odometerEvaluation.disclosureRequired && odometerBrand == OdometerBrandStatus.EXEMPT) {
            odometerBrand = OdometerBrandStatus.ACTUAL
            hasDirtyOrSynced = true
        }
    }

    val billOfSaleDoc = remember(
        activeRoomCode, vehicleTitle, vin, buyerName, sellerName, odometerMiles, odometerBrand,
        comparison, paymentMethod, hasLienholder, lienPayoff, completedSignatureIds,
        signatureTimestamps, coSignerApproval, notaryWitnessRecord
    ) {
        StateBillOfSalePdfExporter.buildDocument(
            roomCode = activeRoomCode,
            vehicleTitle = vehicleTitle,
            vin = vin,
            buyerName = buyerName,
            sellerName = sellerName,
            odometerMiles = odometerMiles,
            odometerBrand = odometerBrand,
            comparison = comparison,
            paymentMethod = paymentMethod,
            hasLienholder = hasLienholder,
            lienPayoffUsd = lienPayoff,
            completedSignatureIds = completedSignatureIds,
            signatureTimestamps = signatureTimestamps,
            coSignerApproval = coSignerApproval,
            notaryWitnessRecord = notaryWitnessRecord
        )
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = UnifiedClosingBinderPdfExporter.savePdfToUri(context, uri, binderDoc)
            Toast.makeText(
                context,
                if (res.isSuccess) "Unified Closing Binder PDF saved." else "Could not save Closing Binder PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val saveAuditPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = ClosingAuditTrailPdfExporter.savePdfToUri(context, uri, auditTrailDoc)
            Toast.makeText(
                context,
                if (res.isSuccess) "Secure Audit Trail PDF saved." else "Could not save Audit Trail PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val saveBillOfSaleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = StateBillOfSalePdfExporter.savePdfToUri(context, uri, billOfSaleDoc)
            if (res.isSuccess) {
                billOfSaleGeneratedAt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                hasDirtyOrSynced = true
            }
            Toast.makeText(
                context,
                if (res.isSuccess) "Auto-filled Bill of Sale PDF saved." else "Could not save Bill of Sale PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val saveNotePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = PromissoryNotePdfExporter.savePdfToUri(context, uri, promissoryDocument)
            Toast.makeText(
                context,
                if (res.isSuccess) "Promissory Note PDF saved." else "Could not save Promissory Note PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val progressSummary = remember(
        paymentMilestones,
        completedPaymentIds,
        signatureItems,
        completedSignatureIds,
        coSignerApproval,
        comparison.requiresNotaryBlockInBinder,
        notaryWitnessRecord,
        wizardChecklist,
        completedChecklistIds,
        verificationAttachments
    ) {
        ClosingWizardProgressCalculator.compute(
            paymentMilestones = paymentMilestones,
            completedPaymentIds = completedPaymentIds,
            signatureItems = signatureItems,
            completedSignatureIds = completedSignatureIds,
            coSignerApproval = coSignerApproval,
            requiresNotaryBlock = comparison.requiresNotaryBlockInBinder,
            notaryWitnessRecord = notaryWitnessRecord,
            checklistItems = wizardChecklist,
            completedChecklistIds = completedChecklistIds,
            verificationAttachments = verificationAttachments,
            trackVerificationDocs = true
        )
    }
    val approvalChecklist = remember(
        signatureItems,
        completedSignatureIds,
        coSignerApproval,
        comparison.requiresNotaryBlockInBinder,
        notaryWitnessRecord,
        wizardChecklist,
        completedChecklistIds,
        verificationAttachments
    ) {
        ClosingWizardProgressCalculator.buildApprovalChecklist(
            signatureItems = signatureItems,
            completedSignatureIds = completedSignatureIds,
            coSignerApproval = coSignerApproval,
            requiresNotaryBlock = comparison.requiresNotaryBlockInBinder,
            notaryWitnessRecord = notaryWitnessRecord,
            checklistItems = wizardChecklist,
            completedChecklistIds = completedChecklistIds,
            verificationAttachments = verificationAttachments,
            includeVerificationSlots = true
        )
    }
    val pillScrollState = rememberScrollState()
    val bodyScrollState = rememberScrollState()

    LaunchedEffect(currentStep) {
        if (currentStep > 0) {
            hasDirtyOrSynced = true
        }
        bodyScrollState.animateScrollTo(
            value = 0,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        )
        val estimatedPillOffset = ((currentStep - 1).coerceAtLeast(0) * 180)
            .coerceAtMost(pillScrollState.maxValue)
        pillScrollState.animateScrollTo(
            value = estimatedPillOffset,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        )
    }

    fun buildRoomSnapshot(): ClosingRoom {
        val creator = activeCreatorId.ifBlank { currentUserId }
        val participants = ClosingRoom.resolveParticipants(creator, linkedBuyerId, linkedSellerId)
        val status = ClosingRoom.computeRoomStatus(
            completionPercent = progressSummary.completionPercent,
            remainingSignatures = progressSummary.remainingSignatures,
            billOfSaleGeneratedAt = billOfSaleGeneratedAt
        )
        val docSummaries = verificationAttachments.map { att ->
            "${att.party.name}:${att.docType.name}:${att.status.name.lowercase(Locale.US)}"
        }
        return ClosingRoom(
            id = activeRoomId,
            roomId = activeRoomId,
            roomCode = activeRoomCode,
            creatorId = creator,
            buyerId = linkedBuyerId,
            sellerId = linkedSellerId,
            participantIds = participants,
            listingId = linkedListingId,
            originStateCode = originState,
            destinationStateCode = destState,
            vehicleTitle = vehicleTitle,
            vin = vin,
            odometerMiles = odometerMiles,
            odometerBrand = odometerBrand.key,
            salePriceUsd = salePrice,
            buyerName = buyerName,
            sellerName = sellerName,
            hasLienholder = hasLienholder,
            lienPayoffUsd = lienPayoff,
            paymentMethodName = if (payLaterEnabled) "PROMISSORY_NOTE_INSTALLMENTS" else paymentMethod.name,
            completedPaymentIds = completedPaymentIds.toList(),
            paymentTimestamps = paymentTimestamps,
            buyerSentPaymentIds = buyerSentPaymentIds.toList(),
            sellerConfirmedPaymentIds = sellerConfirmedPaymentIds.toList(),
            paymentReferenceNotes = paymentReferenceNotes,
            completedSignatureIds = completedSignatureIds.toList(),
            signatureTimestamps = signatureTimestamps,
            coSignerRequired = coSignerApproval.required,
            coSignerRoleName = coSignerApproval.role.name,
            coSignerName = coSignerApproval.fullName,
            coSignerContact = coSignerApproval.contact,
            coSignerStatusName = coSignerApproval.status.name,
            coSignerTypedSig = coSignerApproval.typedSignature,
            coSignerApprovalCode = coSignerApproval.approvalCode,
            coSignerApprovedAt = coSignerApproval.approvedAtFormatted,
            notaryModeName = effectiveNotaryMode.name,
            notaryName = notaryName,
            commissionExpiry = commissionExpiry,
            witness1Name = witness1Name,
            witness2Name = witness2Name,
            confirmedNotPreSigned = confirmedNotPreSigned,
            completedChecklistIds = completedChecklistIds.toList(),
            handoverChecklistIds = handoverChecklistIds.toList(),
            handoverTimestamps = handoverTimestamps,
            quizAnswers = quizAnswers,
            attachedDocSummaries = docSummaries,
            completionPercent = progressSummary.completionPercent,
            remainingSignatures = progressSummary.remainingSignatures,
            estimatedMinutesRemaining = progressSummary.estimatedMinutesRemaining,
            billOfSaleGeneratedAt = billOfSaleGeneratedAt,
            roomStatus = status.key,
            payLaterEnabled = payLaterEnabled,
            payLaterDownPaymentUsd = promissorySchedule.downPaymentUsd,
            payLaterFinancedAmountUsd = promissorySchedule.financedAmountUsd,
            payLaterTermMonths = promissorySchedule.termMonths,
            payLaterCadence = promissorySchedule.cadence,
            payLaterInstallmentAmountUsd = promissorySchedule.regularInstallmentUsd,
            payLaterTotalInstallments = promissorySchedule.totalInstallments,
            payLaterCureGraceDays = promissorySchedule.cureGraceDays,
            payLaterNoteAgreementCode = promissorySchedule.agreementCode,
            buyerNoteTypedSig = buyerNoteTypedSig,
            buyerNoteSignedAt = buyerNoteSignedAt,
            buyerNoteIntentAttested = buyerNoteIntentAttested,
            sellerNoteTypedSig = sellerNoteTypedSig,
            sellerNoteSignedAt = sellerNoteSignedAt,
            sellerNoteIntentAttested = sellerNoteIntentAttested,
            dealDeskId = linkedDealDeskId,
            dealDeskVersionNumber = linkedDealDeskVersion,
            dealDeskAgreedPriceUsd = linkedDealDeskAgreedPrice,
            dealDeskCreditedDepositUsd = linkedDealDeskCreditedDeposit,
            dealDeskPickupDateLabel = linkedDealDeskPickupDate,
            dealDeskCleanTitleContingency = linkedDealDeskCleanTitleContingency,
            dealDeskTitleContingencyNote = linkedDealDeskTitleContingencyNote,
            dealDeskHandoffStatus = linkedDealDeskHandoffStatus
        )
    }

    val snapshotRoom = remember(
        activeRoomId, activeRoomCode, activeCreatorId, linkedBuyerId, linkedSellerId, linkedListingId,
        originState, destState, vehicleTitle, vin, odometerMiles, odometerBrand, salePrice,
        buyerName, sellerName, hasLienholder, lienPayoff, paymentMethod,
        completedPaymentIds, paymentTimestamps, buyerSentPaymentIds, sellerConfirmedPaymentIds, paymentReferenceNotes,
        completedSignatureIds, signatureTimestamps,
        coSignerApproval, effectiveNotaryMode, notaryName, commissionExpiry, witness1Name,
        witness2Name, confirmedNotPreSigned, completedChecklistIds, handoverChecklistIds, handoverTimestamps, quizAnswers,
        verificationAttachments, progressSummary, billOfSaleGeneratedAt,
        payLaterEnabled, payLaterDownPaymentUsd, payLaterTermMonths, payLaterCadence,
        payLaterCureGraceDays, promissorySchedule, noteSignatures,
        linkedDealDeskId, linkedDealDeskVersion, linkedDealDeskAgreedPrice, linkedDealDeskCreditedDeposit,
        linkedDealDeskPickupDate, linkedDealDeskCleanTitleContingency, linkedDealDeskTitleContingencyNote,
        linkedDealDeskHandoffStatus
    ) {
        buildRoomSnapshot()
    }

    val coachPrompt = remember(
        partyRole, payLaterEnabled, paymentMilestones,
        buyerSentPaymentIds, sellerConfirmedPaymentIds, completedPaymentIds,
        progressSummary, noteSignatures, billOfSaleGeneratedAt
    ) {
        ClosingConfirmationEngine.buildCoachPrompt(
            role = partyRole,
            payLaterEnabled = payLaterEnabled,
            paymentMilestones = paymentMilestones,
            buyerSentIds = buyerSentPaymentIds,
            sellerConfirmedIds = sellerConfirmedPaymentIds,
            legacyCompletedIds = completedPaymentIds,
            remainingBillSignatures = progressSummary.remainingSignatures,
            noteSignatures = noteSignatures,
            coSignerPending = progressSummary.coSignerPending,
            notaryPending = progressSummary.notaryGuardrailPending,
            billOfSaleGeneratedAt = billOfSaleGeneratedAt
        )
    }

    // Auto-sync live closing room to Firestore after user interacts or advances steps
    LaunchedEffect(snapshotRoom, hasDirtyOrSynced) {
        val saver = onSaveClosingRoom ?: return@LaunchedEffect
        if (!hasDirtyOrSynced || currentUserId.isBlank()) return@LaunchedEffect
        delay(800L)
        saver(snapshotRoom, true)
    }

    val paidTotalUsd = remember(paymentMilestones, completedPaymentIds) {
        paymentMilestones.filter { completedPaymentIds.contains(it.id) }.sumOf { it.amountUsd }
    }
    val remainingUsd = (salePrice - paidTotalUsd).coerceAtLeast(0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("title_closing_wizard_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 790.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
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
                    BrandLogoBadge(size = 30.dp, cornerRadius = 8.dp)
                    Column {
                        Text(
                            text = "Title Closing Wizard",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                val vSpring = spring<IntOffset>(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                                (slideInVertically(vSpring) { if (forward) it else -it } + fadeIn(spring(stiffness = Spring.StiffnessMedium)))
                                    .togetherWith(
                                        slideOutVertically(vSpring) { if (forward) -it else it } + fadeOut(spring(stiffness = Spring.StiffnessHigh))
                                    )
                            },
                            label = "wizard_step_subtitle"
                        ) { step ->
                            Text(
                                text = "Step ${step + 1} of ${WizardStepLabels.size} · ${WizardStepLabels[step]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (onSaveClosingRoom != null && currentUserId.isNotBlank()) {
                    FilledTonalButton(
                        onClick = {
                            hasDirtyOrSynced = true
                            onSaveClosingRoom(snapshotRoom, false)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wizard_sync_room_button")
                    ) {
                        Icon(
                            imageVector = if (hasDirtyOrSynced) Icons.Rounded.CloudDone else Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasDirtyOrSynced) "Synced" else "Save Room", maxLines = 1)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wizard_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close title closing wizard")
                }
            }

            // Quick-Jump Step Pills with smooth spring scale & auto-scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(pillScrollState),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WizardStepLabels.forEachIndexed { idx, label ->
                    val selected = idx == currentStep
                    val pillScale by animateFloatAsState(
                        targetValue = if (selected) 1.0f else 0.94f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "wizard_pill_scale_$idx"
                    )
                    FilterChip(
                        selected = selected,
                        onClick = { currentStep = idx },
                        label = { Text("${idx + 1}. $label", maxLines = 1) },
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .heightIn(min = 48.dp)
                            .testTag("wizard_step_pill_$idx")
                    )
                }
            }

            ClosingCoachBanner(
                prompt = coachPrompt,
                onActionClick = { currentStep = coachPrompt.targetStage.index }
            )

            if (driveSureInspection != null && onOpenDriveSureInspection != null) {
                DriveSureInspectionBanner(
                    inspection = driveSureInspection,
                    isOwner = existingRoom?.sellerId == currentUserId,
                    isListingActive = false,
                    onOpen = onOpenDriveSureInspection,
                    modifier = Modifier.testTag("closing_room_drivesure_banner")
                )
            }

            val isDealDeskTitleCancelled =
                linkedDealDeskHandoffStatus.equals(DealDeskStatus.CANCELLED_TITLE_CONTINGENCY.key, ignoreCase = true) ||
                    (dealDeskNegotiation?.statusEnum() == DealDeskStatus.CANCELLED_TITLE_CONTINGENCY &&
                        (linkedDealDeskId == dealDeskNegotiation.effectiveId() ||
                            activeRoomId == dealDeskNegotiation.closingRoomId))
            val canSyncDealTerms = dealDeskNegotiation?.statusEnum() == DealDeskStatus.ACCEPTED &&
                DealDeskClosingHandoffEngine.canSyncAcceptedDeal(snapshotRoom, dealDeskNegotiation)
            val showDealDeskBanner = linkedDealDeskId != null ||
                dealDeskNegotiation?.statusEnum() == DealDeskStatus.ACCEPTED ||
                isDealDeskTitleCancelled

            if (showDealDeskBanner) {
                val displayAgreed = linkedDealDeskAgreedPrice ?: dealDeskNegotiation?.proposedPriceUsd ?: salePrice
                val displayDeposit = linkedDealDeskCreditedDeposit ?: dealDeskNegotiation?.depositAmountUsd ?: 0L
                val displayBalance = (displayAgreed - displayDeposit).coerceAtLeast(0L)
                val displayVersion = linkedDealDeskVersion ?: dealDeskNegotiation?.currentVersionNumber ?: 1
                val displayPickup = linkedDealDeskPickupDate ?: dealDeskNegotiation?.pickupDateLabel.orEmpty()
                val displayContingency = linkedDealDeskCleanTitleContingency || (dealDeskNegotiation?.cleanTitleContingency == true)
                val displayNote = linkedDealDeskTitleContingencyNote ?: dealDeskNegotiation?.cancellationReason
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDealDeskTitleCancelled) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isDealDeskTitleCancelled) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("closing_room_deal_desk_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isDealDeskTitleCancelled) {
                                    "Deal Desk v$displayVersion · Paused (Clean-Title Contingency)"
                                } else {
                                    "Deal Desk Terms Linked · v$displayVersion"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDealDeskTitleCancelled) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (displayContingency && !isDealDeskTitleCancelled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                ) {
                                    Text(
                                        text = "Title Contingency",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isDealDeskTitleCancelled) {
                                "Cancelled under stated clean-title contingency${if (!displayNote.isNullOrBlank()) ": $displayNote" else "."} Payments and refunds are not handled in-app."
                            } else {
                                buildString {
                                    append("Price ${DealDeskEngine.formatUsd(displayAgreed)} · Deposit credit −${DealDeskEngine.formatUsd(displayDeposit)} · Balance ${DealDeskEngine.formatUsd(displayBalance)}")
                                    if (displayPickup.isNotBlank()) append(" · Pickup $displayPickup")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isDealDeskTitleCancelled) {
                            Text(
                                text = "Informational terms only — not a legally binding contract. Deposits and refunds are not processed in-app.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canSyncDealTerms) {
                                Button(
                                    onClick = {
                                        val synced = DealDeskClosingHandoffEngine.applyAcceptedDealToRoom(
                                            currentRoom = buildRoomSnapshot(),
                                            deal = dealDeskNegotiation
                                        ).getOrNull() ?: return@Button
                                        salePriceInput = synced.salePriceUsd.toString()
                                        payLaterEnabled = synced.payLaterEnabled
                                        payLaterDownPaymentUsd = synced.payLaterDownPaymentUsd
                                        payLaterTermMonths = synced.payLaterTermMonths
                                        payLaterCadence = synced.payLaterCadence
                                        payLaterCureGraceDays = synced.payLaterCureGraceDays
                                        linkedDealDeskId = synced.dealDeskId
                                        linkedDealDeskVersion = synced.dealDeskVersionNumber
                                        linkedDealDeskAgreedPrice = synced.dealDeskAgreedPriceUsd
                                        linkedDealDeskCreditedDeposit = synced.dealDeskCreditedDepositUsd
                                        linkedDealDeskPickupDate = synced.dealDeskPickupDateLabel
                                        linkedDealDeskCleanTitleContingency = synced.dealDeskCleanTitleContingency
                                        linkedDealDeskTitleContingencyNote = synced.dealDeskTitleContingencyNote
                                        linkedDealDeskHandoffStatus = synced.dealDeskHandoffStatus
                                        hasDirtyOrSynced = true
                                        onSaveClosingRoom?.invoke(synced, false)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("closing_room_sync_deal_desk_button")
                                ) {
                                    Text("Sync Terms")
                                }
                            }
                            if (onOpenDealDesk != null) {
                                OutlinedButton(
                                    onClick = onOpenDealDesk,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("closing_room_open_deal_desk_button")
                                ) {
                                    Text("View Deal Desk")
                                }
                            }
                        }
                    }
                }
            }

            ClosingWizardProgressTracker(
                progressSummary = progressSummary,
                approvalChecklist = approvalChecklist,
                onJumpToStep = { targetStep ->
                    currentStep = ClosingStage.fromLegacyStep(targetStep).index
                },
                onToggleSignature = { sigId ->
                    val stamp = ClosingConfirmationEngine.nowTimestamp()
                    if (completedSignatureIds.contains(sigId)) {
                        completedSignatureIds = completedSignatureIds - sigId
                        signatureTimestamps = signatureTimestamps - sigId
                    } else {
                        completedSignatureIds = completedSignatureIds + sigId
                        signatureTimestamps = signatureTimestamps + (sigId to stamp)
                    }
                    hasDirtyOrSynced = true
                },
                onToggleChecklistItem = { docId ->
                    completedChecklistIds = if (completedChecklistIds.contains(docId)) {
                        completedChecklistIds - docId
                    } else {
                        completedChecklistIds + docId
                    }
                    hasDirtyOrSynced = true
                }
            )

            // Step Body (scrollable with spring-driven directional slide + scale + height morph)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(bodyScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val slideSpring = spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        val fadeSpring = spring<Float>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                        val enter = slideInHorizontally(slideSpring) { width ->
                            if (forward) (width * 0.45f).toInt() else -(width * 0.45f).toInt()
                        } + fadeIn(fadeSpring) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        val exit = slideOutHorizontally(slideSpring) { width ->
                            if (forward) -(width * 0.35f).toInt() else (width * 0.35f).toInt()
                        } + fadeOut(fadeSpring) + scaleOut(
                            targetScale = 0.97f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                        (enter togetherWith exit).using(
                            SizeTransform(clip = true) { _, _ ->
                                spring<IntSize>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            }
                        )
                    },
                    label = "wizard_step_content"
                ) { step ->
                    when (step) {
                        // STEP 1: VEHICLE, STATES & LIENHOLDER
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Set the origin and destination states, vehicle details, and sale price to tailor payment milestones, signatures, and notary requirements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatePickerButton(
                                    label = "Origin State",
                                    selectedCode = originState,
                                    onSelect = {
                                        originState = it
                                        notaryModeOverride = null
                                    },
                                    testTag = "wizard_origin_state_picker",
                                    modifier = Modifier.weight(1f)
                                )
                                StatePickerButton(
                                    label = "Destination State",
                                    selectedCode = destState,
                                    onSelect = {
                                        destState = it
                                        notaryModeOverride = null
                                    },
                                    testTag = "wizard_dest_state_picker",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = vehicleTitle,
                                onValueChange = { vehicleTitle = it },
                                label = { Text("Vehicle Year, Make & Model") },
                                placeholder = { Text("e.g., 2022 Dodge Challenger R/T") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_vehicle_title_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = vin,
                                    onValueChange = { vin = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() }.take(17) },
                                    label = { Text("17-Char VIN") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("wizard_vin_input")
                                )
                                OutlinedTextField(
                                    value = salePriceInput,
                                    onValueChange = { salePriceInput = it.filter { ch -> ch.isDigit() }.take(7) },
                                    label = { Text("Price ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("wizard_price_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = buyerName,
                                    onValueChange = { buyerName = it; hasDirtyOrSynced = true },
                                    label = { Text("Buyer Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = sellerName,
                                    onValueChange = { sellerName = it; hasDirtyOrSynced = true },
                                    label = { Text("Seller Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // Odometer Disclosure Reading & Brand (for auto-filled Bill of Sale & 49 CFR § 580.17)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = odometerMilesInput,
                                    onValueChange = {
                                        odometerMilesInput = it.filter { ch -> ch.isDigit() }.take(7)
                                        hasDirtyOrSynced = true
                                    },
                                    label = { Text("Odometer (mi)") },
                                    leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wizard_odometer_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.weight(1.1f)
                                ) {
                                    Text(
                                        text = if (comparison.odometerEvaluation.disclosureRequired) {
                                            "49 CFR § 580.17: Disclosure Required"
                                        } else {
                                            "Vehicle Exempt (>= 20 yrs)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Odometer Certification Checkboxes",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OdometerBrandStatus.entries.forEach { brand ->
                                        val isChecked = odometerBrand == brand
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    odometerBrand = brand
                                                    hasDirtyOrSynced = true
                                                }
                                                .padding(horizontal = 4.dp)
                                                .testTag("wizard_odometer_brand_${brand.key}")
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = {
                                                    odometerBrand = brand
                                                    hasDirtyOrSynced = true
                                                }
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = brand.label,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (activeConversations.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Sync With Active Buyer / Seller Thread",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            activeConversations.take(6).forEach { conv ->
                                                val isLinked = linkedListingId == conv.listingId &&
                                                    linkedBuyerId == conv.buyerId &&
                                                    linkedSellerId == conv.sellerId
                                                FilterChip(
                                                    selected = isLinked,
                                                    onClick = {
                                                        linkedBuyerId = conv.buyerId
                                                        linkedSellerId = conv.sellerId
                                                        linkedListingId = conv.listingId
                                                        if (conv.buyerName.isNotBlank()) buyerName = conv.buyerName
                                                        if (conv.sellerName.isNotBlank()) sellerName = conv.sellerName
                                                        if (conv.listingTitle.isNotBlank()) vehicleTitle = conv.listingTitle
                                                        if (conv.listingPrice > 0L) salePriceInput = conv.listingPrice.toString()
                                                        hasDirtyOrSynced = true
                                                    },
                                                    label = {
                                                        Text(
                                                            text = "${conv.listingTitle.take(18)} (${if (currentUserId == conv.sellerId) conv.buyerName else conv.sellerName})",
                                                            maxLines = 1
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("wizard_link_conv_${conv.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Active Lienholder / Loan Payoff?",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = "Adds a direct payoff milestone and lien release signature check.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = hasLienholder,
                                            onCheckedChange = { hasLienholder = it; hasDirtyOrSynced = true },
                                            modifier = Modifier.testTag("wizard_lienholder_switch")
                                        )
                                    }
                                    if (hasLienholder) {
                                        OutlinedTextField(
                                            value = lienPayoffInput,
                                            onValueChange = { lienPayoffInput = it.filter { ch -> ch.isDigit() }.take(7); hasDirtyOrSynced = true },
                                            label = { Text("Estimated Lien Payoff ($)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("wizard_lien_payoff_input")
                                        )
                                    }
                                }
                            }
                            ExtrasProgressiveCard(
                                title = "State Rules & Comparison",
                                subtitle = "${comparison.originRule.stateCode} → ${comparison.destinationRule.stateCode} · ${if (comparison.requiresNotaryBlockInBinder) "Notary required" else "No notary needed"}",
                                statusLabel = if (comparison.requiresNotaryBlockInBinder) "Important" else "Plain guide",
                                isRequired = comparison.requiresNotaryBlockInBinder,
                                isDone = false,
                                icon = Icons.Rounded.Gavel,
                                initiallyExpanded = comparison.requiresNotaryBlockInBinder,
                                testTag = "wizard_stage0_rules_card"
                            ) {
                                StateComparisonMatrixContent(comparison = comparison)
                            }
                        }

                        // STAGE 2: PAYMENT MILESTONES & GET NOW PAY LATER (GNPL)
                        1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (payLaterEnabled) "GNPL PROMISSORY NOTE SCHEDULE" else "PAYMENT PROGRESS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Paid: \$${nf.format(paidTotalUsd)} of \$${nf.format(salePrice)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (payLaterEnabled) {
                                            Text(
                                                text = "${promissorySchedule.agreementCode} · ${promissorySchedule.termMonths} mos (${promissorySchedule.cadence})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Rem: \$${nf.format(remainingUsd)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (remainingUsd == 0L) MaterialTheme.colorScheme.primary else Color(0xFFB45309),
                                        modifier = Modifier.testTag("wizard_payment_remaining_label")
                                    )
                                }
                            }

                            // Get Now Pay Later (Promissory Note Agreement) Toggle Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (payLaterEnabled) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (payLaterEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Security,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Get Now Pay Later (GNPL) Note",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = "Installment promissory note with seller UCC title retention",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = payLaterEnabled,
                                            onCheckedChange = {
                                                payLaterEnabled = it
                                                hasDirtyOrSynced = true
                                            },
                                            modifier = Modifier.testTag("wizard_pay_later_switch")
                                        )
                                    }

                                    if (payLaterEnabled) {
                                        HorizontalDivider()

                                        // Down payment chips
                                        Text(
                                            text = "Down Payment",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val zeroDown = 0L
                                            val tenPct = (salePrice * 10 / 100)
                                            val twentyPct = (salePrice * 20 / 100)
                                            listOf(
                                                zeroDown to "\$0 Down",
                                                tenPct to "10% (\$${nf.format(tenPct)})",
                                                twentyPct to "20% (\$${nf.format(twentyPct)})"
                                            ).forEach { (amt, label) ->
                                                FilterChip(
                                                    selected = payLaterDownPaymentUsd == amt,
                                                    onClick = {
                                                        payLaterDownPaymentUsd = amt
                                                        hasDirtyOrSynced = true
                                                    },
                                                    label = { Text(label) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("wizard_pay_later_down_${amt}")
                                                )
                                            }
                                        }

                                        // Term length chips
                                        Text(
                                            text = "Financing Term Length",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(12, 24, 36, 48, 60).forEach { mos ->
                                                FilterChip(
                                                    selected = payLaterTermMonths == mos,
                                                    onClick = {
                                                        payLaterTermMonths = mos
                                                        hasDirtyOrSynced = true
                                                    },
                                                    label = { Text("${mos} mos") },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("wizard_pay_later_term_${mos}")
                                                )
                                            }
                                        }

                                        // Cadence chips
                                        Text(
                                            text = "Payment Cadence",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("Monthly", "Every 2 Weeks", "Weekly").forEach { cad ->
                                                FilterChip(
                                                    selected = payLaterCadence == cad,
                                                    onClick = {
                                                        payLaterCadence = cad
                                                        hasDirtyOrSynced = true
                                                    },
                                                    label = { Text(cad) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("wizard_pay_later_cadence_${cad.lowercase(Locale.US).replace(" ", "_")}")
                                                )
                                            }
                                        }

                                        // Default cure grace days chips
                                        Text(
                                            text = "Statutory Default Cure Grace Window",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(3, 7, 14).forEach { days ->
                                                FilterChip(
                                                    selected = payLaterCureGraceDays == days,
                                                    onClick = {
                                                        payLaterCureGraceDays = days
                                                        hasDirtyOrSynced = true
                                                    },
                                                    label = { Text("$days Days Grace") },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("wizard_pay_later_grace_${days}")
                                                )
                                            }
                                        }

                                        // Key Metrics Box
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Principal Financed:", style = MaterialTheme.typography.bodySmall)
                                                    Text(
                                                        "\$${nf.format(promissorySchedule.financedAmountUsd)} (0% Private APR)",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Installment:", style = MaterialTheme.typography.bodySmall)
                                                    Text(
                                                        "~\$${nf.format(promissorySchedule.regularInstallmentUsd)} / ${promissorySchedule.cadence}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Total Payments:", style = MaterialTheme.typography.bodySmall)
                                                    Text(
                                                        "${promissorySchedule.totalInstallments} scheduled installments",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                                    )
                                                }
                                            }
                                        }

                                        // Title Retention Security Notice (UCC Article 9)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Security,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "Title Ownership Security Clause",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                    Text(
                                                        text = "Seller (${sellerName.ifBlank { "Seller" }}) holds the physical Certificate of Title as a UCC Article 9 purchase-money security interest. Buyer (${buyerName.ifBlank { "Buyer" }}) obtains full possession and driving rights. Final title transfer executed upon full installment payoff.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                }
                                            }
                                        }

                                        // Promissory Note PDF Quick Actions
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    unifiedPacketInitialTab = ClosingPacketTab.PROMISSORY_NOTE
                                                    showUnifiedPacket = true
                                                },
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("wizard_preview_promissory_note_button")
                                            ) {
                                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Preview & Sign", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    saveNotePdfLauncher.launch(PromissoryNotePdfExporter.suggestedFileName(promissoryDocument))
                                                },
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("wizard_save_promissory_note_button")
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Save", maxLines = 1)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    PromissoryNotePdfExporter.sharePdf(context, promissoryDocument)
                                                },
                                                modifier = Modifier
                                                    .weight(0.9f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("wizard_share_promissory_note_button")
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Share", maxLines = 1)
                                            }
                                        }

                                        // Next Due Installment Banner
                                        val nextUnpaidMilestone = promissorySchedule.milestones.firstOrNull { !completedPaymentIds.contains(it.id) }
                                        if (nextUnpaidMilestone != null) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "NEXT INSTALLMENT DUE",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = "${nextUnpaidMilestone.title} · \$${nf.format(nextUnpaidMilestone.amountUsd)}",
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                        )
                                                        Text(
                                                            text = "Due ${nextUnpaidMilestone.formattedDueDate()}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Button(
                                                        onClick = {
                                                            val update = if (partyRole == ClosingPartyRole.SELLER) {
                                                                ClosingConfirmationEngine.markSellerConfirmed(
                                                                    milestoneId = nextUnpaidMilestone.id,
                                                                    buyerSentIds = buyerSentPaymentIds,
                                                                    sellerConfirmedIds = sellerConfirmedPaymentIds,
                                                                    completedIds = completedPaymentIds,
                                                                    timestamps = paymentTimestamps,
                                                                    referenceNotes = paymentReferenceNotes
                                                                )
                                                            } else {
                                                                ClosingConfirmationEngine.markBuyerSent(
                                                                    milestoneId = nextUnpaidMilestone.id,
                                                                    referenceNote = "",
                                                                    buyerSentIds = buyerSentPaymentIds,
                                                                    sellerConfirmedIds = sellerConfirmedPaymentIds,
                                                                    completedIds = completedPaymentIds,
                                                                    timestamps = paymentTimestamps,
                                                                    referenceNotes = paymentReferenceNotes
                                                                )
                                                            }
                                                            buyerSentPaymentIds = update.buyerSentIds
                                                            sellerConfirmedPaymentIds = update.sellerConfirmedIds
                                                            completedPaymentIds = update.completedIds
                                                            paymentTimestamps = update.timestamps
                                                            paymentReferenceNotes = update.referenceNotes
                                                            hasDirtyOrSynced = true
                                                        },
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("wizard_mark_next_installment_paid_button")
                                                    ) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (partyRole == ClosingPartyRole.SELLER) "Confirm Paid" else "Mark Sent")
                                                    }
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFDCFCE7),
                                                border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(0xFF15803D),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = "All ${promissorySchedule.milestones.size} installments fully paid! Seller is authorized to sign over and release physical Title Certificate.",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFF14532D)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!payLaterEnabled) {
                                Text(
                                    text = "Preferred Settlement Method",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ClosingPaymentMethod.entries.forEach { method ->
                                        FilterChip(
                                            selected = paymentMethod == method,
                                            onClick = { paymentMethod = method },
                                            label = { Text(method.label) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.AccountBalanceWallet,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_payment_method_${method.name.lowercase(Locale.US)}")
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (payLaterEnabled) "Promissory Note Installments (${paymentMilestones.size} items)" else "Payment Milestones",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            paymentMilestones.forEach { pm ->
                                val milestoneState = ClosingConfirmationEngine.resolveMilestoneState(
                                    milestoneId = pm.id,
                                    buyerSentIds = buyerSentPaymentIds,
                                    sellerConfirmedIds = sellerConfirmedPaymentIds,
                                    legacyCompletedIds = completedPaymentIds
                                )
                                DualPartyPaymentMilestoneCard(
                                    milestone = pm,
                                    state = milestoneState,
                                    role = partyRole,
                                    timestampLabel = paymentTimestamps[pm.id],
                                    referenceNote = paymentReferenceNotes[pm.id],
                                    onMarkSent = { refNote ->
                                        val update = ClosingConfirmationEngine.markBuyerSent(
                                            milestoneId = pm.id,
                                            referenceNote = refNote,
                                            buyerSentIds = buyerSentPaymentIds,
                                            sellerConfirmedIds = sellerConfirmedPaymentIds,
                                            completedIds = completedPaymentIds,
                                            timestamps = paymentTimestamps,
                                            referenceNotes = paymentReferenceNotes
                                        )
                                        buyerSentPaymentIds = update.buyerSentIds
                                        sellerConfirmedPaymentIds = update.sellerConfirmedIds
                                        completedPaymentIds = update.completedIds
                                        paymentTimestamps = update.timestamps
                                        paymentReferenceNotes = update.referenceNotes
                                        hasDirtyOrSynced = true
                                    },
                                    onConfirmReceived = {
                                        val update = ClosingConfirmationEngine.markSellerConfirmed(
                                            milestoneId = pm.id,
                                            buyerSentIds = buyerSentPaymentIds,
                                            sellerConfirmedIds = sellerConfirmedPaymentIds,
                                            completedIds = completedPaymentIds,
                                            timestamps = paymentTimestamps,
                                            referenceNotes = paymentReferenceNotes
                                        )
                                        buyerSentPaymentIds = update.buyerSentIds
                                        sellerConfirmedPaymentIds = update.sellerConfirmedIds
                                        completedPaymentIds = update.completedIds
                                        paymentTimestamps = update.timestamps
                                        paymentReferenceNotes = update.referenceNotes
                                        hasDirtyOrSynced = true
                                    },
                                    onUndo = {
                                        val update = ClosingConfirmationEngine.undoMilestone(
                                            milestoneId = pm.id,
                                            buyerSentIds = buyerSentPaymentIds,
                                            sellerConfirmedIds = sellerConfirmedPaymentIds,
                                            completedIds = completedPaymentIds,
                                            timestamps = paymentTimestamps,
                                            referenceNotes = paymentReferenceNotes
                                        )
                                        buyerSentPaymentIds = update.buyerSentIds
                                        sellerConfirmedPaymentIds = update.sellerConfirmedIds
                                        completedPaymentIds = update.completedIds
                                        paymentTimestamps = update.timestamps
                                        paymentReferenceNotes = update.referenceNotes
                                        hasDirtyOrSynced = true
                                    }
                                )
                            }
                        }

                        // STAGE 3: SIGN & CONFIRM (Bill of Sale + Dual-Party Promissory Note)
                        2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (payLaterEnabled) {
                                DualPartyPromissorySignatureCard(
                                    agreementCode = promissoryDocument.agreementCode,
                                    buyerName = buyerName,
                                    sellerName = sellerName,
                                    role = partyRole,
                                    signatures = noteSignatures,
                                    onBuyerSignatureChange = { raw ->
                                        buyerNoteTypedSig = raw
                                        if (raw.isNotBlank() && buyerNoteIntentAttested) {
                                            buyerNoteSignedAt = ClosingConfirmationEngine.nowTimestamp()
                                        } else if (raw.isBlank()) {
                                            buyerNoteSignedAt = null
                                        }
                                        hasDirtyOrSynced = true
                                    },
                                    onBuyerAttestChange = { attested ->
                                        buyerNoteIntentAttested = attested
                                        buyerNoteSignedAt = if (attested && buyerNoteTypedSig.isNotBlank()) {
                                            ClosingConfirmationEngine.nowTimestamp()
                                        } else null
                                        hasDirtyOrSynced = true
                                    },
                                    onSellerSignatureChange = { raw ->
                                        sellerNoteTypedSig = raw
                                        if (raw.isNotBlank() && sellerNoteIntentAttested) {
                                            sellerNoteSignedAt = ClosingConfirmationEngine.nowTimestamp()
                                        } else if (raw.isBlank()) {
                                            sellerNoteSignedAt = null
                                        }
                                        hasDirtyOrSynced = true
                                    },
                                    onSellerAttestChange = { attested ->
                                        sellerNoteIntentAttested = attested
                                        sellerNoteSignedAt = if (attested && sellerNoteTypedSig.isNotBlank()) {
                                            ClosingConfirmationEngine.nowTimestamp()
                                        } else null
                                        hasDirtyOrSynced = true
                                    },
                                    onSendSummaryToChat = onSendSummaryToChat?.let { sendFn ->
                                        {
                                            val summary = ClosingConfirmationEngine.formatDualSignedNoteChatMessage(
                                                roomCode = activeRoomCode,
                                                vehicleTitle = vehicleTitle,
                                                agreementCode = promissoryDocument.agreementCode,
                                                principalFinancedUsd = promissorySchedule.principalFinancedUsd,
                                                periodicAmountUsd = promissorySchedule.periodicInstallmentAmountUsd,
                                                cadence = promissorySchedule.cadence,
                                                totalInstallments = promissorySchedule.totalInstallments,
                                                noteSignatures = noteSignatures
                                            )
                                            sendFn(summary)
                                        }
                                    }
                                )
                            }
                            Text(
                                text = "Confirm each required wet-ink signature below. ${binderDoc.signaturesCompletedCount}/${signatureItems.size} signed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            signatureItems.forEach { sig ->
                                val isSigned = completedSignatureIds.contains(sig.id)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSigned -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        sig.requiresNotaryPresence -> Color(0xFFFEF3C7)
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSigned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                            sig.requiresNotaryPresence -> Color(0xFFF59E0B).copy(alpha = 0.5f)
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            val stamp = java.text.SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(java.util.Date())
                                            if (isSigned) {
                                                completedSignatureIds = completedSignatureIds - sig.id
                                                signatureTimestamps = signatureTimestamps - sig.id
                                            } else {
                                                completedSignatureIds = completedSignatureIds + sig.id
                                                signatureTimestamps = signatureTimestamps + (sig.id to stamp)
                                            }
                                        }
                                        .testTag("wizard_sig_${sig.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = if (isSigned) Icons.Rounded.CheckCircle else Icons.Rounded.Draw,
                                            contentDescription = if (isSigned) "Signed" else "Pending signature",
                                            tint = when {
                                                isSigned -> MaterialTheme.colorScheme.primary
                                                sig.requiresNotaryPresence -> Color(0xFFB45309)
                                                else -> MaterialTheme.colorScheme.secondary
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "[${sig.partyLabel}] ${sig.title}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = sig.instruction,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (sig.requiresNotaryPresence) "${sig.formRef} · Sign Before Notary/Witness" else sig.formRef,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (sig.requiresNotaryPresence) Color(0xFF92400E) else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            // Optional Electronic Signatures Embedded on Auto-Filled Bill of Sale PDF
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_party_esign_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Optional Party E-Signatures (Paired with Wet-Ink Fallback)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Capture typed ESIGN signatures to embed on the Bill of Sale PDF alongside printable wet-ink signature lines.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = signatureTimestamps[StateBillOfSalePdfExporter.KEY_SELLER_ESIGN].orEmpty(),
                                        onValueChange = { raw ->
                                            val clean = raw.take(40)
                                            signatureTimestamps = if (clean.isBlank()) {
                                                signatureTimestamps - StateBillOfSalePdfExporter.KEY_SELLER_ESIGN
                                            } else {
                                                signatureTimestamps + (StateBillOfSalePdfExporter.KEY_SELLER_ESIGN to clean)
                                            }
                                            hasDirtyOrSynced = true
                                        },
                                        label = { Text("Seller E-Signature (/s/ Legal Name)") },
                                        singleLine = true,
                                        trailingIcon = {
                                            TextButton(
                                                onClick = {
                                                    val fallbackName = sellerName.ifBlank { "Seller" }.take(34)
                                                    signatureTimestamps = signatureTimestamps + (StateBillOfSalePdfExporter.KEY_SELLER_ESIGN to "/s/ $fallbackName")
                                                    hasDirtyOrSynced = true
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Sign") }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_seller_esign_input")
                                    )
                                    OutlinedTextField(
                                        value = signatureTimestamps[StateBillOfSalePdfExporter.KEY_BUYER_ESIGN].orEmpty(),
                                        onValueChange = { raw ->
                                            val clean = raw.take(40)
                                            signatureTimestamps = if (clean.isBlank()) {
                                                signatureTimestamps - StateBillOfSalePdfExporter.KEY_BUYER_ESIGN
                                            } else {
                                                signatureTimestamps + (StateBillOfSalePdfExporter.KEY_BUYER_ESIGN to clean)
                                            }
                                            hasDirtyOrSynced = true
                                        },
                                        label = { Text("Buyer E-Signature (/s/ Legal Name)") },
                                        singleLine = true,
                                        trailingIcon = {
                                            TextButton(
                                                onClick = {
                                                    val fallbackName = buyerName.ifBlank { "Buyer" }.take(34)
                                                    signatureTimestamps = signatureTimestamps + (StateBillOfSalePdfExporter.KEY_BUYER_ESIGN to "/s/ $fallbackName")
                                                    hasDirtyOrSynced = true
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Sign") }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_buyer_esign_input")
                                    )
                                }
                            }
                        }

                        // STAGE 4: EXTRAS & OPTIONAL CHECKS (Progressive disclosure)
                        3 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Only open the extras your deal or state requires. Everything else stays out of your way.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            ExtrasProgressiveCard(
                                title = "Co-Signer or Guarantor",
                                subtitle = if (coSignerApproval.required) "Required for this deal — capture approval." else "Add a co-buyer or backup guarantor if needed.",
                                statusLabel = when {
                                    !coSignerApproval.required -> "Optional"
                                    progressSummary.coSignerPending -> "Pending"
                                    else -> "Done"
                                },
                                isRequired = coSignerApproval.required,
                                isDone = coSignerApproval.required && !progressSummary.coSignerPending,
                                icon = Icons.Rounded.SupervisedUserCircle,
                                initiallyExpanded = coSignerApproval.required,
                                testTag = "wizard_extra_cosigner_card"
                            ) {
                                CoSignerApprovalStepContent(
                                    record = coSignerApproval,
                                    vehicleTitle = vehicleTitle,
                                    originStateCode = originState,
                                    destinationStateCode = destState,
                                    salePriceUsd = salePrice,
                                    onUpdate = { coSignerApproval = it; hasDirtyOrSynced = true }
                                )
                            }

                            ExtrasProgressiveCard(
                                title = "ID & Proof of Residence Vault",
                                subtitle = "${verificationAttachments.size} document${if (verificationAttachments.size == 1) "" else "s"} attached privately for closing hashes.",
                                statusLabel = if (verificationAttachments.isNotEmpty()) "${verificationAttachments.size} added" else "Optional",
                                isRequired = false,
                                isDone = verificationAttachments.isNotEmpty() && progressSummary.remainingVerificationDocs == 0,
                                icon = Icons.Rounded.Badge,
                                initiallyExpanded = false,
                                testTag = "wizard_extra_docs_card"
                            ) {
                                DocumentVerificationStepContent(
                                    attachments = verificationAttachments,
                                    buyerName = buyerName,
                                    coSignerRequired = coSignerApproval.required,
                                    coSignerName = coSignerApproval.fullName,
                                    coSignerContact = coSignerApproval.contact,
                                    coSignerRoleLabel = coSignerApproval.role.label,
                                    vehicleTitle = vehicleTitle,
                                    destinationStateCode = destState,
                                    onAttach = { newDoc ->
                                        verificationAttachments = verificationAttachments
                                            .filterNot { it.party == newDoc.party && it.docType == newDoc.docType } + newDoc
                                    },
                                    onToggleVerified = { docId ->
                                        verificationAttachments = verificationAttachments.map { att ->
                                            if (att.id == docId) {
                                                att.copy(
                                                    status = if (att.status == VerificationDocStatus.VERIFIED) {
                                                        VerificationDocStatus.ATTACHED
                                                    } else {
                                                        VerificationDocStatus.VERIFIED
                                                    }
                                                )
                                            } else att
                                        }
                                    },
                                    onRemove = { removed ->
                                        ClosingDocumentVault.deleteFromVault(removed)
                                        verificationAttachments = verificationAttachments.filterNot { it.id == removed.id }
                                    },
                                    onOpenCoSignerStep = { currentStep = ClosingStage.EXTRAS.index }
                                )
                            }

                            ExtrasProgressiveCard(
                                title = "Notary & Witnesses",
                                subtitle = if (comparison.requiresNotaryBlockInBinder) "Required by ${comparison.destinationRule.stateCode} — do not pre-sign." else "Optional unless meeting at a bank or notary.",
                                statusLabel = when {
                                    comparison.requiresNotaryBlockInBinder && progressSummary.notaryGuardrailPending -> "Required"
                                    comparison.requiresNotaryBlockInBinder -> "Ready"
                                    else -> "Optional"
                                },
                                isRequired = comparison.requiresNotaryBlockInBinder,
                                isDone = comparison.requiresNotaryBlockInBinder && !progressSummary.notaryGuardrailPending,
                                icon = Icons.Rounded.Gavel,
                                initiallyExpanded = comparison.requiresNotaryBlockInBinder,
                                testTag = "wizard_extra_notary_card"
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (comparison.requiresNotaryBlockInBinder) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (comparison.requiresNotaryBlockInBinder) Color(0xFFF59E0B).copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (comparison.requiresNotaryBlockInBinder) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (comparison.requiresNotaryBlockInBinder) Color(0xFFB45309) else MaterialTheme.colorScheme.primary
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${comparison.destinationRule.stateCode}: ${comparison.destinationProfile.notarizationMandate.badgeLabel}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (comparison.requiresNotaryBlockInBinder) Color(0xFF78350F) else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = comparison.destinationProfile.notarizationMandate.detailSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (comparison.requiresNotaryBlockInBinder) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Execution Method",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NotaryExecutionMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = effectiveNotaryMode == mode,
                                        onClick = { notaryModeOverride = mode },
                                        label = { Text(mode.label) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("wizard_notary_mode_${mode.name.lowercase(Locale.US)}")
                                    )
                                }
                            }

                            if (effectiveNotaryMode == NotaryExecutionMode.IN_PERSON_NOTARY ||
                                effectiveNotaryMode == NotaryExecutionMode.ONLINE_RON
                            ) {
                                OutlinedTextField(
                                    value = notaryName,
                                    onValueChange = { notaryName = it },
                                    label = { Text("Notary Public Full Name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wizard_notary_name_input")
                                )
                                OutlinedTextField(
                                    value = commissionExpiry,
                                    onValueChange = { commissionExpiry = it },
                                    label = { Text("Commission Expiration Date (optional)") },
                                    placeholder = { Text("MM/YYYY") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (effectiveNotaryMode == NotaryExecutionMode.TWO_WITNESSES) {
                                OutlinedTextField(
                                    value = witness1Name,
                                    onValueChange = { witness1Name = it },
                                    label = { Text("Witness #1 Full Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wizard_witness1_input")
                                )
                                OutlinedTextField(
                                    value = witness2Name,
                                    onValueChange = { witness2Name = it },
                                    label = { Text("Witness #2 Full Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wizard_witness2_input")
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { confirmedNotPreSigned = !confirmedNotPreSigned }
                                    .testTag("wizard_not_presigned_guardrail")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = confirmedNotPreSigned,
                                        onCheckedChange = { confirmedNotPreSigned = it }
                                    )
                                    Text(
                                        text = "I confirm the title has NOT been pre-signed before meeting the notary or required witnesses.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                    )
                                }
                            }
                                }
                            }

                            val quizAllAnswered = quizEvaluation.totalQuestions > 0 &&
                                quizEvaluation.answeredCount >= quizEvaluation.totalQuestions
                            ExtrasProgressiveCard(
                                title = "Quick Safety Check Quiz",
                                subtitle = "Short refresher on as-is rules, title release, and safe payments.",
                                statusLabel = if (quizAllAnswered) quizEvaluation.summaryBadge() else "Optional",
                                isRequired = false,
                                isDone = quizEvaluation.passed,
                                icon = Icons.Rounded.Quiz,
                                initiallyExpanded = false,
                                testTag = "wizard_extra_quiz_card"
                            ) {
                                ClosingKnowledgeQuizStepContent(
                                    questions = quizQuestions,
                                    selectedAnswers = quizAnswers,
                                    evaluation = quizEvaluation,
                                    onSelectAnswer = { questionId, optionIdx ->
                                        quizAnswers = quizAnswers + (questionId to optionIdx)
                                        hasDirtyOrSynced = true
                                    },
                                    onResetQuiz = { quizAnswers = emptyMap() }
                                )
                            }
                        }

                        // STAGE 5: UNIFIED CLOSING PACKET & EXPORT
                        4 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    unifiedPacketInitialTab = ClosingPacketTab.BILL_OF_SALE
                                    showUnifiedPacket = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("wizard_open_unified_packet_button")
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (payLaterEnabled) "Open Packet (Bill, Note & Log)" else "Open Packet (Bill & Log)",
                                    maxLines = 1
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_binder_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "3-Page Unified Closing Binder PDF",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Text(
                                        text = "• Payment Milestones: ${paymentMethod.label} — \$${nf.format(paidTotalUsd)} / \$${nf.format(salePrice)} marked paid (${binderDoc.paymentsCompletedCount}/${paymentMilestones.size} steps)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Required Signatures: ${binderDoc.signaturesCompletedCount}/${signatureItems.size} confirmed",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Co-Signer / Guarantor: ${coSignerApproval.summaryLabel()}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Execution Mode: ${notaryWitnessRecord.summaryLabel()} (Not pre-signed: ${if (confirmedNotPreSigned) "Yes" else "Pending"})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Pre-Signing Quiz: ${quizEvaluation.summaryBadge()}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Rules & Taxes: ${comparison.originRule.stateCode} → ${comparison.destinationRule.stateCode} · Est. fees + tax \$${nf.format(comparison.estimatedDestClosingFeesUsd)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            var handoverPhotoUris by remember(activeRoomId) {
                                mutableStateOf<Map<String, android.net.Uri>>(emptyMap())
                            }
                            PhysicalHandoverChecklistCard(
                                completedIds = handoverChecklistIds,
                                timestamps = handoverTimestamps,
                                isSyncedWithCounterparty = linkedBuyerId.isNotBlank() && linkedSellerId.isNotBlank(),
                                attachedPhotoUris = handoverPhotoUris,
                                onAttachPhoto = { itemId, uri ->
                                    handoverPhotoUris = handoverPhotoUris + (itemId to uri)
                                },
                                onRemovePhoto = { itemId ->
                                    handoverPhotoUris = handoverPhotoUris - itemId
                                },
                                onLeaveReview = if (
                                    onOpenListingForReview != null &&
                                    !linkedListingId.isNullOrBlank() &&
                                    currentUserId != linkedSellerId
                                ) {
                                    {
                                        onDismiss()
                                        onOpenListingForReview(linkedListingId.orEmpty())
                                    }
                                } else null,
                                onToggleItem = { itemId ->
                                    val actorTag = when {
                                        currentUserId.isNotBlank() && currentUserId == linkedSellerId -> "Seller"
                                        currentUserId.isNotBlank() && currentUserId == linkedBuyerId -> "Buyer"
                                        else -> "Party"
                                    }
                                    val (nextIds, nextStamps) = PhysicalHandoverChecklistEngine.toggleItem(
                                        completedIds = handoverChecklistIds,
                                        timestamps = handoverTimestamps,
                                        itemId = itemId,
                                        actorLabel = actorTag
                                    )
                                    handoverChecklistIds = nextIds
                                    handoverTimestamps = nextStamps
                                    hasDirtyOrSynced = true
                                    onSaveClosingRoom?.invoke(buildRoomSnapshot(), true)
                                }
                            )

                            Text(
                                text = "Quick Readiness Check Before Printing",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            wizardChecklist.take(4).forEach { item ->
                                val isDone = completedChecklistIds.contains(item.id)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            completedChecklistIds = if (isDone) completedChecklistIds - item.id else completedChecklistIds + item.id
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        savePdfLauncher.launch(UnifiedClosingBinderPdfExporter.suggestedFileName(binderDoc))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("wizard_save_binder_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        UnifiedClosingBinderPdfExporter.sharePdf(context, binderDoc)
                                    },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("wizard_share_binder_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        UnifiedClosingBinderPdfExporter.printPdf(context, binderDoc)
                                    },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("wizard_print_binder_button")
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Print", maxLines = 1)
                                }
                            }

                            // Auto-Filled State Bill of Sale & Federal Odometer Disclosure PDF Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_bill_of_sale_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Gavel,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Auto-Filled ${comparison.destinationRule.stateCode} Bill of Sale & Odometer PDF",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${billOfSaleDoc.officialFormRef} · ${nf.format(odometerMiles)} mi (${odometerBrand.label}) · ${if (comparison.requiresNotaryBlockInBinder) "Notary Jurat Included" else "Standard Transfer"}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val esignCount = listOf(
                                            billOfSaleDoc.sellerSignature.hasESignature,
                                            billOfSaleDoc.buyerSignature.hasESignature,
                                            coSignerApproval.required && coSignerApproval.status == ElectronicApprovalStatus.APPROVED
                                        ).count { it }
                                        SummaryCompliancePill(
                                            text = if (comparison.odometerEvaluation.disclosureRequired) {
                                                "49 CFR § 580.17: Disclosure"
                                            } else {
                                                "20-Yr Odometer Exempt"
                                            },
                                            highlighted = !comparison.odometerEvaluation.disclosureRequired
                                        )
                                        SummaryCompliancePill(
                                            text = if (esignCount > 0) {
                                                "$esignCount E-Sign + Wet-Ink"
                                            } else {
                                                "Wet-Ink Ready"
                                            },
                                            highlighted = esignCount > 0
                                        )
                                        if (billOfSaleGeneratedAt != null) {
                                            SummaryCompliancePill(
                                                text = "Exported ${billOfSaleGeneratedAt.orEmpty()}",
                                                highlighted = true
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { showBillOfSalePreview = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("wizard_preview_bill_of_sale_button")
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Preview, Check Brand & Sign Bill of Sale", maxLines = 1)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                saveBillOfSaleLauncher.launch(StateBillOfSalePdfExporter.suggestedFileName(billOfSaleDoc))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_save_bill_of_sale_button")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                billOfSaleGeneratedAt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                                                hasDirtyOrSynced = true
                                                StateBillOfSalePdfExporter.sharePdf(context, billOfSaleDoc)
                                            },
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_share_bill_of_sale_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                billOfSaleGeneratedAt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                                                hasDirtyOrSynced = true
                                                StateBillOfSalePdfExporter.printPdf(context, billOfSaleDoc)
                                            },
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_print_bill_of_sale_button")
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Print", maxLines = 1)
                                        }
                                    }
                                }
                            }

                            // State-Compliant Promissory Note & Security Agreement PDF Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_promissory_note_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Security,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "State-Compliant Promissory Note & Security Agreement PDF",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${promissorySchedule.agreementCode} · \$${nf.format(promissorySchedule.financedAmountUsd)} (${promissorySchedule.termMonths}m ${promissorySchedule.cadence}) · UCC Art. 9 Title Retention",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SummaryCompliancePill(
                                            text = if (payLaterEnabled) "GNPL Financing Enabled" else "Available On Request",
                                            highlighted = payLaterEnabled
                                        )
                                        SummaryCompliancePill(
                                            text = "Seller Title Retention",
                                            highlighted = true
                                        )
                                        SummaryCompliancePill(
                                            text = "${promissorySchedule.totalInstallments} Installments",
                                            highlighted = false
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            unifiedPacketInitialTab = ClosingPacketTab.PROMISSORY_NOTE
                                            showUnifiedPacket = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("wizard_binder_preview_note_button")
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Preview & Sign in Packet", maxLines = 1)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                saveNotePdfLauncher.launch(PromissoryNotePdfExporter.suggestedFileName(promissoryDocument))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_binder_save_note_button")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                PromissoryNotePdfExporter.sharePdf(context, promissoryDocument)
                                            },
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_binder_share_note_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                PromissoryNotePdfExporter.printPdf(context, promissoryDocument)
                                            },
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_binder_print_note_button")
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Print", maxLines = 1)
                                        }
                                    }
                                }
                            }

                            // Secure Audit Trail PDF Quick-Action Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_audit_trail_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Secure Audit Trail PDF",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${verificationAttachments.size} ID/doc hashes · ${binderDoc.signaturesCompletedCount} signature timestamps · Seal ${auditTrailDoc.integritySealSha256.take(12)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                saveAuditPdfLauncher.launch(ClosingAuditTrailPdfExporter.suggestedFileName(auditTrailDoc))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_export_audit_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Export Audit Trail PDF", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ClosingAuditTrailPdfExporter.sharePdf(context, auditTrailDoc)
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("wizard_share_audit_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share Secure Audit Trail PDF", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Wizard Navigation Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (currentStep > 0) currentStep -= 1 else onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wizard_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (currentStep > 0) "Back" else "Close")
                }

                if (currentStep < WizardStepLabels.lastIndex) {
                    Button(
                        onClick = { currentStep += 1 },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wizard_next_button")
                    ) {
                        AnimatedContent(
                            targetState = WizardStepLabels[currentStep + 1],
                            transitionSpec = {
                                (fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideInHorizontally(spring(stiffness = Spring.StiffnessMedium)) { it / 4 })
                                    .togetherWith(
                                        fadeOut(spring(stiffness = Spring.StiffnessHigh)) +
                                            slideOutHorizontally(spring(stiffness = Spring.StiffnessHigh)) { -it / 4 }
                                    )
                            },
                            label = "wizard_next_button_label"
                        ) { nextLabel ->
                            Text("Next: $nextLabel", maxLines = 1)
                        }
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wizard_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }

    if (showBillOfSalePreview || showUnifiedPacket) {
        UnifiedClosingPacketDialog(
            payLaterEnabled = payLaterEnabled,
            initialTab = if (showBillOfSalePreview) ClosingPacketTab.BILL_OF_SALE else unifiedPacketInitialTab,
            billOfSaleDoc = billOfSaleDoc,
            promissoryDoc = promissoryDocument,
            auditTrailDoc = auditTrailDoc,
            role = partyRole,
            odometerMilesInput = odometerMilesInput,
            odometerBrand = odometerBrand,
            sellerTypedESig = signatureTimestamps[StateBillOfSalePdfExporter.KEY_SELLER_ESIGN].orEmpty(),
            buyerTypedESig = signatureTimestamps[StateBillOfSalePdfExporter.KEY_BUYER_ESIGN].orEmpty(),
            noteSignatures = noteSignatures,
            buyerSentPaymentIds = buyerSentPaymentIds,
            sellerConfirmedPaymentIds = sellerConfirmedPaymentIds,
            paymentReferenceNotes = paymentReferenceNotes,
            onOdometerMilesChange = {
                odometerMilesInput = it
                hasDirtyOrSynced = true
            },
            onOdometerBrandChange = {
                odometerBrand = it
                hasDirtyOrSynced = true
            },
            onSellerESigChange = { raw ->
                val clean = raw.take(40)
                signatureTimestamps = if (clean.isBlank()) {
                    signatureTimestamps - StateBillOfSalePdfExporter.KEY_SELLER_ESIGN
                } else {
                    signatureTimestamps + (StateBillOfSalePdfExporter.KEY_SELLER_ESIGN to clean)
                }
                hasDirtyOrSynced = true
            },
            onBuyerESigChange = { raw ->
                val clean = raw.take(40)
                signatureTimestamps = if (clean.isBlank()) {
                    signatureTimestamps - StateBillOfSalePdfExporter.KEY_BUYER_ESIGN
                } else {
                    signatureTimestamps + (StateBillOfSalePdfExporter.KEY_BUYER_ESIGN to clean)
                }
                hasDirtyOrSynced = true
            },
            onBuyerNoteSigChange = { raw ->
                buyerNoteTypedSig = raw
                buyerNoteSignedAt = if (raw.isNotBlank() && buyerNoteIntentAttested) {
                    ClosingConfirmationEngine.nowTimestamp()
                } else if (raw.isBlank()) null else buyerNoteSignedAt
                hasDirtyOrSynced = true
            },
            onBuyerNoteAttestChange = { attested ->
                buyerNoteIntentAttested = attested
                buyerNoteSignedAt = if (attested && buyerNoteTypedSig.isNotBlank()) {
                    ClosingConfirmationEngine.nowTimestamp()
                } else null
                hasDirtyOrSynced = true
            },
            onSellerNoteSigChange = { raw ->
                sellerNoteTypedSig = raw
                sellerNoteSignedAt = if (raw.isNotBlank() && sellerNoteIntentAttested) {
                    ClosingConfirmationEngine.nowTimestamp()
                } else if (raw.isBlank()) null else sellerNoteSignedAt
                hasDirtyOrSynced = true
            },
            onSellerNoteAttestChange = { attested ->
                sellerNoteIntentAttested = attested
                sellerNoteSignedAt = if (attested && sellerNoteTypedSig.isNotBlank()) {
                    ClosingConfirmationEngine.nowTimestamp()
                } else null
                hasDirtyOrSynced = true
            },
            onSaveBillOfSale = {
                saveBillOfSaleLauncher.launch(StateBillOfSalePdfExporter.suggestedFileName(billOfSaleDoc))
            },
            onShareBillOfSale = {
                billOfSaleGeneratedAt = ClosingConfirmationEngine.nowTimestamp()
                hasDirtyOrSynced = true
                StateBillOfSalePdfExporter.sharePdf(context, billOfSaleDoc)
            },
            onPrintBillOfSale = {
                billOfSaleGeneratedAt = ClosingConfirmationEngine.nowTimestamp()
                hasDirtyOrSynced = true
                StateBillOfSalePdfExporter.printPdf(context, billOfSaleDoc)
            },
            onSavePromissoryNote = {
                saveNotePdfLauncher.launch(PromissoryNotePdfExporter.suggestedFileName(promissoryDocument))
            },
            onSharePromissoryNote = {
                PromissoryNotePdfExporter.sharePdf(context, promissoryDocument)
            },
            onPrintPromissoryNote = {
                PromissoryNotePdfExporter.printPdf(context, promissoryDocument)
            },
            onSaveAuditTrail = {
                saveAuditPdfLauncher.launch(ClosingAuditTrailPdfExporter.suggestedFileName(auditTrailDoc))
            },
            onShareAuditTrail = {
                ClosingAuditTrailPdfExporter.sharePdf(context, auditTrailDoc)
            },
            onSendNoteSummaryToChat = onSendSummaryToChat?.let { sendFn ->
                {
                    val summary = ClosingConfirmationEngine.formatDualSignedNoteChatMessage(
                        roomCode = activeRoomCode,
                        vehicleTitle = vehicleTitle,
                        agreementCode = promissoryDocument.agreementCode,
                        principalFinancedUsd = promissorySchedule.principalFinancedUsd,
                        periodicAmountUsd = promissorySchedule.periodicInstallmentAmountUsd,
                        cadence = promissorySchedule.cadence,
                        totalInstallments = promissorySchedule.totalInstallments,
                        noteSignatures = noteSignatures
                    )
                    sendFn(summary)
                }
            },
            onDismiss = {
                showBillOfSalePreview = false
                showUnifiedPacket = false
            }
        )
    }
}

@Composable
private fun SummaryCompliancePill(
    text: String,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
