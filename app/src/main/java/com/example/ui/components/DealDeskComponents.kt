package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.ClosingRoom
import com.example.data.model.DealAcceptedTermsSummary
import com.example.data.model.DealAuditEntry
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealDeskStatus
import com.example.data.model.DealOfferDraftInput
import com.example.data.model.DealPaymentScheduleSummary
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.MarketplaceConstants

@Composable
fun DealDeskBannerCard(
    deal: DealDeskNegotiation?,
    currentUserId: String,
    isOwner: Boolean,
    isListingActive: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = System.currentTimeMillis()
) {
    val canStartAsBuyer = deal == null && !isOwner && isListingActive
    if (deal == null && !canStartAsBuyer) return

    val status = deal?.statusEnum()
    val isExpired = deal?.expiredAt(nowMillis) == true
    val containerColor = when {
        status == DealDeskStatus.ACCEPTED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        status == DealDeskStatus.CANCELLED_TITLE_CONTINGENCY || status == DealDeskStatus.DECLINED ->
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        isExpired -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        deal != null -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deal_desk_banner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Handshake,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.deal_desk_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (deal != null) {
                        val badgeText = when {
                            isExpired -> "Expired"
                            else -> status?.shortLabel ?: deal.status
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = "v${deal.currentVersionNumber} · $badgeText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val summaryLine = if (deal == null) {
                    "Propose price, deposit credit, pickup date & optional payment plan."
                } else {
                    "${DealDeskEngine.formatUsd(deal.proposedPriceUsd)} · Deposit ${DealDeskEngine.formatUsd(deal.depositAmountUsd)} · Bal ${DealDeskEngine.formatUsd(deal.remainingBalanceUsd)}"
                }
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpen,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("deal_desk_banner_button")
            ) {
                Text(
                    text = if (deal == null) {
                        stringResource(R.string.deal_desk_make_offer_cta)
                    } else if (DealDeskEngine.canAccept(deal, currentUserId, nowMillis)) {
                        "Review"
                    } else {
                        "Open"
                    }
                )
            }
        }
    }
}

internal enum class DealEditorMode {
    NONE,
    CREATE_INITIAL,
    COUNTER,
    REVISED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealDeskSheet(
    listing: CarListing?,
    conversationId: String,
    deal: DealDeskNegotiation?,
    currentUserId: String,
    isOwner: Boolean,
    isBusy: Boolean,
    onSubmitInitialOffer: (DealOfferDraftInput) -> Unit,
    onSubmitRevisedOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit,
    onCounterOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit,
    onAcceptOffer: (DealDeskNegotiation, String) -> Unit,
    onDeclineOffer: (DealDeskNegotiation, String) -> Unit,
    onWithdrawOffer: (DealDeskNegotiation, String) -> Unit,
    onCancelTitleContingency: (DealDeskNegotiation, String) -> Unit,
    linkedClosingRoom: ClosingRoom? = null,
    closingRoomBusy: Boolean = false,
    onOpenClosingRoom: ((DealDeskNegotiation) -> Unit)? = null,
    onDismiss: () -> Unit,
    nowMillis: Long = System.currentTimeMillis()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editorMode by remember(deal?.effectiveId(), deal?.currentVersionNumber) {
        mutableStateOf(
            if (deal == null && !isOwner && listing?.status == "active") {
                DealEditorMode.CREATE_INITIAL
            } else {
                DealEditorMode.NONE
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("deal_desk_sheet")
    ) {
        DealDeskSheetBody(
            listing = listing,
            conversationId = conversationId,
            deal = deal,
            currentUserId = currentUserId,
            isOwner = isOwner,
            isBusy = isBusy,
            editorMode = editorMode,
            onEditorModeChange = { editorMode = it },
            onSubmitInitialOffer = onSubmitInitialOffer,
            onSubmitRevisedOffer = onSubmitRevisedOffer,
            onCounterOffer = onCounterOffer,
            onAcceptOffer = onAcceptOffer,
            onDeclineOffer = onDeclineOffer,
            onWithdrawOffer = onWithdrawOffer,
            onCancelTitleContingency = onCancelTitleContingency,
            linkedClosingRoom = linkedClosingRoom,
            closingRoomBusy = closingRoomBusy,
            onOpenClosingRoom = onOpenClosingRoom,
            onDismiss = onDismiss,
            nowMillis = nowMillis
        )
    }
}

@Composable
internal fun DealDeskSheetBody(
    listing: CarListing?,
    conversationId: String,
    deal: DealDeskNegotiation?,
    currentUserId: String,
    isOwner: Boolean,
    isBusy: Boolean,
    editorMode: DealEditorMode? = null,
    onEditorModeChange: ((DealEditorMode) -> Unit)? = null,
    onSubmitInitialOffer: (DealOfferDraftInput) -> Unit,
    onSubmitRevisedOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit,
    onCounterOffer: (DealDeskNegotiation, DealOfferDraftInput) -> Unit,
    onAcceptOffer: (DealDeskNegotiation, String) -> Unit,
    onDeclineOffer: (DealDeskNegotiation, String) -> Unit,
    onWithdrawOffer: (DealDeskNegotiation, String) -> Unit,
    onCancelTitleContingency: (DealDeskNegotiation, String) -> Unit,
    linkedClosingRoom: ClosingRoom? = null,
    closingRoomBusy: Boolean = false,
    onOpenClosingRoom: ((DealDeskNegotiation) -> Unit)? = null,
    onDismiss: () -> Unit,
    nowMillis: Long = System.currentTimeMillis()
) {
    var localEditorMode by remember(deal?.effectiveId(), deal?.currentVersionNumber) {
        mutableStateOf(
            if (deal == null && !isOwner && listing?.status == "active") {
                DealEditorMode.CREATE_INITIAL
            } else {
                DealEditorMode.NONE
            }
        )
    }
    val activeEditorMode = editorMode ?: localEditorMode
    val setEditorMode: (DealEditorMode) -> Unit = onEditorModeChange ?: { localEditorMode = it }

    var actionNote by remember(deal?.currentVersionNumber) { mutableStateOf("") }
    var showDeclineDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showTitleCancelDialog by remember { mutableStateOf(false) }
    var dialogReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.deal_desk_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = deal?.vehicleTitle ?: listing?.let { "${it.year} ${it.title}" }
                        ?: stringResource(R.string.deal_desk_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("deal_desk_close_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Deal Desk")
            }
        }

        // Permanent payment/refund & non-binding guardrail notice
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = DealDeskEngine.PAYMENT_HANDLING_DISCLOSURE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (deal != null) {
            val status = deal.statusEnum()
            val isExpired = deal.expiredAt(nowMillis)
            val acceptedSummary = remember(deal) { DealDeskEngine.buildAcceptedTermsSummary(deal) }

            if (acceptedSummary != null) {
                DealAcceptedTermsSummaryCard(
                    summary = acceptedSummary,
                    linkedClosingRoomCode = linkedClosingRoom?.roomCode
                        ?: deal.closingRoomId?.takeIf { it.isNotBlank() },
                    hasExistingClosingRoom = linkedClosingRoom != null || deal.hasClosingHandoff(),
                    isClosingRoomBusy = closingRoomBusy,
                    onOpenClosingRoom = if (
                        acceptedSummary.status == DealDeskStatus.ACCEPTED &&
                        onOpenClosingRoom != null
                    ) {
                        { onOpenClosingRoom(deal) }
                    } else null
                )
            }

            if (isExpired) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deal_desk_expired_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Offer v${deal.currentVersionNumber} expired on ${deal.expiresAtLabel}. Stale offers cannot be accepted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Current Version Overview Card
            CurrentDealTermsCard(deal = deal, isExpired = isExpired)

            // Action Buttons (when not actively editing)
            if (activeEditorMode == DealEditorMode.NONE) {
                val canAccept = DealDeskEngine.canAccept(deal, currentUserId, nowMillis)
                val canCounter = DealDeskEngine.canCounter(deal, currentUserId)
                val canDecline = DealDeskEngine.canDecline(deal, currentUserId)
                val canWithdraw = DealDeskEngine.canWithdraw(deal, currentUserId)
                val canRevise = DealDeskEngine.canSubmitRevisedOffer(deal, currentUserId, nowMillis)
                val canCancelTitle = DealDeskEngine.canCancelUnderTitleContingency(deal, currentUserId)

                if (status.openForResponse && deal.lastActorUid != currentUserId) {
                    OutlinedTextField(
                        value = actionNote,
                        onValueChange = { actionNote = it.take(300) },
                        label = { Text("Response note (optional)") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deal_desk_response_note_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onAcceptOffer(deal, actionNote) },
                            enabled = !isBusy && canAccept,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("deal_desk_accept_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(if (isExpired) "Expired" else "Accept")
                            }
                        }

                        FilledTonalButton(
                            onClick = { setEditorMode(DealEditorMode.COUNTER) },
                            enabled = !isBusy && canCounter,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("deal_desk_counter_button")
                        ) {
                            Text("Counter")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            dialogReason = actionNote
                            showDeclineDialog = true
                        },
                        enabled = !isBusy && canDecline,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_decline_button")
                    ) {
                        Text("Decline Offer")
                    }
                } else if (status.openForResponse && canWithdraw) {
                    Text(
                        text = if (isExpired) {
                            "Waiting on buyer revised offer or withdraw this expired proposal."
                        } else {
                            "Awaiting response from the other party before this offer expires (${deal.expiresAtLabel})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            dialogReason = ""
                            showWithdrawDialog = true
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_withdraw_button")
                    ) {
                        Text("Withdraw Offer")
                    }
                }

                if (canRevise) {
                    Button(
                        onClick = { setEditorMode(DealEditorMode.REVISED) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_revise_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit New Offer")
                    }
                }

                if (canCancelTitle) {
                    OutlinedButton(
                        onClick = {
                            dialogReason = ""
                            showTitleCancelDialog = true
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_title_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel Under Clean-Title Contingency")
                    }
                }
            }
        }

        // Offer / Counter / Revised Offer Editor Form
        if (activeEditorMode != DealEditorMode.NONE) {
            DealOfferEditorCard(
                mode = activeEditorMode,
                listing = listing,
                existingDeal = deal,
                isBusy = isBusy,
                nowMillis = nowMillis,
                onCancel = if (deal != null) {
                    { setEditorMode(DealEditorMode.NONE) }
                } else null,
                onSubmit = { input ->
                    when (activeEditorMode) {
                        DealEditorMode.CREATE_INITIAL -> onSubmitInitialOffer(input)
                        DealEditorMode.COUNTER -> deal?.let { onCounterOffer(it, input) }
                        DealEditorMode.REVISED -> deal?.let { onSubmitRevisedOffer(it, input) }
                        DealEditorMode.NONE -> Unit
                    }
                    if (deal != null) {
                        setEditorMode(DealEditorMode.NONE)
                    }
                }
            )
        }

        // Visible Audit Trail
        if (deal != null && deal.auditTrail.isNotEmpty()) {
            DealDeskAuditTimeline(
                auditTrail = deal.auditTrail,
                versionsCount = deal.versions.size
            )
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showDeclineDialog && deal != null) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            title = { Text("Decline Offer v${deal.currentVersionNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optionally include a brief note for the other party.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = dialogReason,
                        onValueChange = { dialogReason = it.take(300) },
                        label = { Text("Reason (optional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deal_desk_decline_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeclineDialog = false
                        onDeclineOffer(deal, dialogReason)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_decline_confirm_button")
                ) {
                    Text("Decline")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeclineDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Keep Open") }
            }
        )
    }

    if (showWithdrawDialog && deal != null) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("Withdraw Offer v${deal.currentVersionNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Withdrawing closes your open proposal. The buyer can submit a revised offer later.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = dialogReason,
                        onValueChange = { dialogReason = it.take(300) },
                        label = { Text("Note (optional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deal_desk_withdraw_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWithdrawDialog = false
                        onWithdrawOffer(deal, dialogReason)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_withdraw_confirm_button")
                ) {
                    Text("Withdraw")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWithdrawDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Keep Open") }
            }
        )
    }

    if (showTitleCancelDialog && deal != null) {
        val reasonTrimmed = dialogReason.trim()
        AlertDialog(
            onDismissRequest = { showTitleCancelDialog = false },
            title = { Text("Cancel Under Clean-Title Contingency") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Document the title-verification issue triggering this contingency cancellation. Note: Payment and refund handling is not yet enabled inside this app.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = dialogReason,
                        onValueChange = { dialogReason = it.take(300) },
                        label = { Text("Title issue reason (min 4 characters)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deal_desk_title_cancel_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showTitleCancelDialog = false
                        onCancelTitleContingency(deal, reasonTrimmed)
                    },
                    enabled = reasonTrimmed.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_title_cancel_confirm_button")
                ) {
                    Text("Confirm Cancellation")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTitleCancelDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Back") }
            }
        )
    }
}

@Composable
private fun CurrentDealTermsCard(
    deal: DealDeskNegotiation,
    isExpired: Boolean
) {
    val schedule = remember(deal) {
        DealDeskEngine.calculatePaymentScheduleSummary(
            proposedPriceUsd = deal.proposedPriceUsd,
            depositAmountUsd = deal.depositAmountUsd,
            rolloverEnabled = deal.paymentPlanRolloverEnabled,
            cadence = deal.cadence,
            termMonths = deal.termMonths,
            startEpochMs = deal.pickupDateEpochMs.coerceAtLeast(1L)
        )
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deal_desk_current_terms_card")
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
                Text(
                    text = "Offer v${deal.currentVersionNumber} · ${if (isExpired) "Expired" else deal.statusEnum().label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "By ${deal.lastActorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TermRow("Proposed Purchase Price", DealDeskEngine.formatUsd(deal.proposedPriceUsd))
            TermRow(
                "Credited Deposit (Reduces Balance)",
                "−${DealDeskEngine.formatUsd(deal.depositAmountUsd)}"
            )
            TermRow(
                "Remaining Balance",
                DealDeskEngine.formatUsd(schedule.remainingBalanceUsd),
                emphasize = true
            )
            TermRow("Pickup Date", deal.pickupDateLabel)
            TermRow(
                "Clean-Title Contingency",
                if (deal.cleanTitleContingency) "Stated contingency (Active)" else "Off"
            )
            if (deal.titleContingencyNote.isNotBlank()) {
                Text(
                    text = "Title note: ${deal.titleContingencyNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TermRow("Expiration", deal.expiresAtLabel)

            if (schedule.rolloverEnabled && schedule.illustrativeSchedule != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Illustrative Payment-Plan Rollover (${schedule.cadence} · ${schedule.termMonths} mo)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${DealDeskEngine.formatUsd(schedule.periodicInstallmentUsd)} / ${schedule.cadence.lowercase()} × ${schedule.installmentCount} installments on remaining ${DealDeskEngine.formatUsd(schedule.remainingBalanceUsd)} balance.",
                    style = MaterialTheme.typography.bodySmall
                )
                IllustrativeSchedulePreview(schedule = schedule)
            }

            if (deal.responseNote.isNotBlank()) {
                Text(
                    text = "Note: ${deal.responseNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DealOfferEditorCard(
    mode: DealEditorMode,
    listing: CarListing?,
    existingDeal: DealDeskNegotiation?,
    isBusy: Boolean,
    nowMillis: Long,
    onCancel: (() -> Unit)?,
    onSubmit: (DealOfferDraftInput) -> Unit
) {
    val defaultPrice = existingDeal?.proposedPriceUsd
        ?: listing?.price?.takeIf { it > 0L }
        ?: 15000L
    val defaultDeposit = existingDeal?.depositAmountUsd ?: 0L
    val defaultPickupMs = existingDeal?.pickupDateEpochMs?.takeIf { it > nowMillis }
        ?: (nowMillis + 3L * 24L * 3600L * 1000L)

    var priceText by remember { mutableStateOf(defaultPrice.toString()) }
    var depositText by remember { mutableStateOf(defaultDeposit.toString()) }
    var pickupEpochMs by remember { mutableLongStateOf(defaultPickupMs) }
    var cleanTitleContingency by remember {
        mutableStateOf(existingDeal?.cleanTitleContingency ?: true)
    }
    var titleContingencyNote by remember {
        mutableStateOf(existingDeal?.titleContingencyNote ?: "")
    }
    var rolloverEnabled by remember {
        mutableStateOf(existingDeal?.paymentPlanRolloverEnabled ?: false)
    }
    var selectedCadence by remember {
        mutableStateOf(
            existingDeal?.cadence?.takeIf { it in MarketplaceConstants.INSTALLMENT_CADENCES }
                ?: InstallmentPromissoryNoteEngine.CADENCE_MONTHLY
        )
    }
    var selectedTermMonths by remember {
        mutableIntStateOf(existingDeal?.termMonths?.coerceIn(6, 60) ?: 24)
    }
    var selectedExpiryHours by remember { mutableIntStateOf(24) }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val parsedDeposit = depositText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val pickupLabel = remember(pickupEpochMs) { DealDeskEngine.formatDateLabel(pickupEpochMs) }
    val expiresAtEpochMs = nowMillis + selectedExpiryHours * 3600_000L
    val scheduleSummary = remember(
        parsedPrice,
        parsedDeposit,
        rolloverEnabled,
        selectedCadence,
        selectedTermMonths,
        pickupEpochMs
    ) {
        DealDeskEngine.calculatePaymentScheduleSummary(
            proposedPriceUsd = parsedPrice,
            depositAmountUsd = parsedDeposit,
            rolloverEnabled = rolloverEnabled,
            cadence = selectedCadence,
            termMonths = selectedTermMonths,
            startEpochMs = pickupEpochMs
        )
    }

    val draftInput = DealOfferDraftInput(
        proposedPriceUsd = parsedPrice,
        depositAmountUsd = parsedDeposit,
        pickupDateEpochMs = pickupEpochMs,
        pickupDateLabel = pickupLabel,
        cleanTitleContingency = cleanTitleContingency,
        titleContingencyNote = titleContingencyNote,
        paymentPlanRolloverEnabled = rolloverEnabled,
        cadence = selectedCadence,
        termMonths = selectedTermMonths,
        expiresAtEpochMs = expiresAtEpochMs,
        notes = notes
    )
    val validationError = DealDeskEngine.validateOfferInput(draftInput, nowMillis)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deal_desk_editor_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when (mode) {
                    DealEditorMode.CREATE_INITIAL -> "Submit Initial Offer"
                    DealEditorMode.COUNTER -> "Propose Counter-Offer"
                    DealEditorMode.REVISED -> "Submit Revised Offer"
                    DealEditorMode.NONE -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Offer Price ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("deal_desk_price_input")
                )
                OutlinedTextField(
                    value = depositText,
                    onValueChange = { depositText = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Deposit Credit ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("deal_desk_deposit_input")
                )
            }

            // Live deposit credit -> remaining balance math banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Remaining Balance After Credited Deposit: ${DealDeskEngine.formatUsd(scheduleSummary.remainingBalanceUsd)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("deal_desk_remaining_balance_text")
                    )
                    Text(
                        text = "Deposit (${DealDeskEngine.formatUsd(parsedDeposit.coerceAtMost(parsedPrice))}) is credited toward the purchase price (${DealDeskEngine.formatUsd(parsedPrice)}). Payment collection is not yet enabled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pickup date presets + M3 date picker
            Text(
                text = "Proposed Pickup Date: $pickupLabel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DealDeskEngine.PICKUP_OFFSET_DAYS.forEach { days ->
                    val targetMs = nowMillis + days * 24L * 3600L * 1000L
                    val selected = kotlin.math.abs(pickupEpochMs - targetMs) < 12L * 3600L * 1000L
                    FilterChip(
                        selected = selected,
                        onClick = { pickupEpochMs = targetMs },
                        label = { Text("+${days}d") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_pickup_${days}d")
                    )
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_pickup_picker_button")
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }

            // Required Expiration window
            Text(
                text = "Offer Expiration (Required): ${DealDeskEngine.formatTimestamp(expiresAtEpochMs)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DealDeskEngine.EXPIRY_PRESET_HOURS.forEach { hrs ->
                    FilterChip(
                        selected = selectedExpiryHours == hrs,
                        onClick = { selectedExpiryHours = hrs },
                        label = { Text("${hrs}h") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_expiry_${hrs}h")
                    )
                }
            }

            // Clean-title contingency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clean-Title Contingency",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "States that closing remains contingent on verified clean-title status.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = cleanTitleContingency,
                    onCheckedChange = { cleanTitleContingency = it },
                    modifier = Modifier.testTag("deal_desk_title_contingency_switch")
                )
            }
            if (cleanTitleContingency) {
                OutlinedTextField(
                    value = titleContingencyNote,
                    onValueChange = { titleContingencyNote = it.take(240) },
                    label = { Text("Title contingency note (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deal_desk_title_note_input")
                )
            }

            // Optional Payment-Plan Rollover
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Roll Over Balance to Payment Plan",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Illustrative installment schedule after deducting deposit credit.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = rolloverEnabled,
                    onCheckedChange = { rolloverEnabled = it },
                    modifier = Modifier.testTag("deal_desk_rollover_switch")
                )
            }

            if (rolloverEnabled) {
                Text(
                    text = "Cadence",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceConstants.INSTALLMENT_CADENCES.forEach { cadence ->
                        FilterChip(
                            selected = selectedCadence == cadence,
                            onClick = { selectedCadence = cadence },
                            label = { Text(cadence) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deal_desk_cadence_$cadence")
                        )
                    }
                }

                Text(
                    text = "Term Length (Months)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(6, 12, 24, 36, 48, 60).forEach { months ->
                        FilterChip(
                            selected = selectedTermMonths == months,
                            onClick = { selectedTermMonths = months },
                            label = { Text("${months}m") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deal_desk_term_${months}m")
                        )
                    }
                }

                if (scheduleSummary.illustrativeSchedule != null) {
                    IllustrativeSchedulePreview(schedule = scheduleSummary)
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Offer note (optional)") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deal_desk_offer_notes_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("deal_desk_validation_error")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("deal_desk_cancel_edit_button")
                    ) {
                        Text("Cancel")
                    }
                }
                Button(
                    onClick = { onSubmit(draftInput) },
                    enabled = !isBusy && validationError == null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_submit_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            when (mode) {
                                DealEditorMode.CREATE_INITIAL -> "Submit Offer"
                                DealEditorMode.COUNTER -> "Send Counter"
                                DealEditorMode.REVISED -> "Submit New Offer"
                                DealEditorMode.NONE -> "Submit"
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = pickupEpochMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            pickupEpochMs = chosen.coerceAtLeast(nowMillis + 3600_000L)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Set Pickup")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun IllustrativeSchedulePreview(schedule: DealPaymentScheduleSummary) {
    val fullSchedule = schedule.illustrativeSchedule ?: return
    val installments = remember(fullSchedule) {
        fullSchedule.milestones.filter { !it.isDownPayment }
    }
    val previewRows = remember(installments) {
        val firstRows = installments.take(3)
        val lastRow = installments.lastOrNull()
        if (lastRow != null && installments.size > 3) {
            firstRows + lastRow
        } else {
            firstRows
        }
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deal_desk_schedule_preview")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Illustrative Schedule (${schedule.installmentCount} × ${schedule.cadence})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            previewRows.forEachIndexed { idx, row ->
                if (idx == 3 && installments.size > 4) {
                    Text(
                        text = "…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${row.title} · ${row.formattedDueDate()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${DealDeskEngine.formatUsd(row.amountUsd)} (rem ${DealDeskEngine.formatUsd(row.remainingBalanceUsd)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = "0% illustrative schedule on ${DealDeskEngine.formatUsd(schedule.remainingBalanceUsd)} remaining balance after credited deposit. Not a loan origination or autopay commitment.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DealAcceptedTermsSummaryCard(
    summary: DealAcceptedTermsSummary,
    modifier: Modifier = Modifier,
    linkedClosingRoomCode: String? = null,
    hasExistingClosingRoom: Boolean = false,
    isClosingRoomBusy: Boolean = false,
    onOpenClosingRoom: (() -> Unit)? = null
) {
    val isCancelled = summary.status == DealDeskStatus.CANCELLED_TITLE_CONTINGENCY
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCancelled) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            1.5.dp,
            if (isCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deal_desk_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isCancelled) Icons.Rounded.Warning else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = if (isCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCancelled) {
                            "Terms Cancelled (Clean-Title Contingency)"
                        } else {
                            "Accepted Terms Summary (Read-Only)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${summary.dealCode} · Approved ${summary.acceptedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = summary.informationalContractDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            TermRow("Vehicle", summary.vehicleTitle)
            summary.vin?.let { TermRow("VIN", it) }
            TermRow("Buyer", summary.buyerName)
            TermRow("Seller", summary.sellerName)
            TermRow("Accepted By", summary.acceptedByLabel)
            TermRow("Agreed Purchase Price", DealDeskEngine.formatUsd(summary.agreedPriceUsd))
            TermRow("Credited Deposit", "−${DealDeskEngine.formatUsd(summary.creditedDepositUsd)}")
            TermRow(
                "Remaining Balance",
                DealDeskEngine.formatUsd(summary.remainingBalanceUsd),
                emphasize = true
            )
            TermRow("Scheduled Pickup", summary.pickupDateLabel)

            if (summary.scheduleSummary.rolloverEnabled && summary.scheduleSummary.installmentCount > 0) {
                TermRow(
                    "Illustrative Rollover Plan",
                    "${DealDeskEngine.formatUsd(summary.scheduleSummary.periodicInstallmentUsd)}/${summary.scheduleSummary.cadence} × ${summary.scheduleSummary.installmentCount}"
                )
            }

            if (isCancelled && !summary.cancellationReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cancellation Reason: ${summary.cancellationReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isCancelled && onOpenClosingRoom != null) {
                if (!linkedClosingRoomCode.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.deal_desk_closing_room_linked, linkedClosingRoomCode),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = onOpenClosingRoom,
                    enabled = !isClosingRoomBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("deal_desk_open_closing_room_button")
                ) {
                    if (isClosingRoomBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Handshake,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hasExistingClosingRoom) {
                                stringResource(R.string.deal_desk_resume_closing_room_cta)
                            } else {
                                stringResource(R.string.deal_desk_open_closing_room_cta)
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = summary.titleContingencyStatement,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = summary.titleContingencyDisclosure,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.paymentHandlingDisclosure,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DealDeskAuditTimeline(
    auditTrail: List<DealAuditEntry>,
    versionsCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deal_desk_audit_trail")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Offer Audit Trail ($versionsCount version${if (versionsCount == 1) "" else "s"})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            auditTrail.asReversed().forEachIndexed { idx, entry ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "v${entry.versionNumber} · ${entry.actionType.replace('_', ' ')}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = entry.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${entry.actorName} (${entry.actorRole}): ${entry.summary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun TermRow(
    label: String,
    value: String,
    emphasize: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
