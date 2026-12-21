package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.CarListing
import com.example.data.model.MarketplaceConstants
import com.example.data.model.ProtectionGrade
import com.example.data.model.RegistrationFeeBreakdown
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.ScamRiskAssessment
import com.example.data.model.VehicleSaleConfirmation
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagingSaleConfirmationCard(
    listing: CarListing?,
    existingConfirmation: VehicleSaleConfirmation?,
    currentUserId: String,
    counterpartyName: String?,
    isSubmitting: Boolean,
    onOpenConfirmDialog: () -> Unit,
    onWithdraw: () -> Unit,
    onOpenCertificate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = SaleConfirmationHelpers.isCompleted(existingConfirmation)
    val needsMyConfirm = SaleConfirmationHelpers.isAwaitingMyConfirmation(existingConfirmation, currentUserId)
    val waitingOther = SaleConfirmationHelpers.isWaitingForCounterparty(existingConfirmation, currentUserId)
    val isCancelled = existingConfirmation?.status == "cancelled"
    val canInitiateOrRevise = !isCompleted && (listing == null || listing.status == "active" || existingConfirmation != null)

    val buyerConfirmed = existingConfirmation?.buyerConfirmed == true && !isCancelled
    val sellerConfirmed = existingConfirmation?.sellerConfirmed == true && !isCancelled

    val containerColor = when {
        isCompleted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        needsMyConfirm -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
        waitingOther -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        tonalElevation = if (isCompleted || needsMyConfirm) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sale_confirmation_card")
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.WorkspacePremium else Icons.Rounded.Handshake,
                        contentDescription = null,
                        tint = when {
                            isCompleted -> MaterialTheme.colorScheme.tertiary
                            needsMyConfirm -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.sale_confirm_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val pillText = when {
                    isCompleted -> "SALE FINALIZED"
                    needsMyConfirm -> "ACTION NEEDED"
                    waitingOther -> "PENDING"
                    isCancelled -> "WITHDRAWN"
                    else -> "CONFIRM SALE"
                }
                val pillBg = when {
                    isCompleted -> MaterialTheme.colorScheme.tertiary
                    needsMyConfirm -> MaterialTheme.colorScheme.secondary
                    waitingOther -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                }
                val pillFg = when {
                    isCompleted -> MaterialTheme.colorScheme.onTertiary
                    needsMyConfirm -> MaterialTheme.colorScheme.onSecondary
                    waitingOther -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = pillBg
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Dual-party confirmation status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PartyConfirmationChip(
                    label = if (buyerConfirmed) "Buyer Confirmed" else "Buyer Pending",
                    confirmed = buyerConfirmed,
                    modifier = Modifier.weight(1f)
                )
                PartyConfirmationChip(
                    label = if (sellerConfirmed) "Seller Confirmed" else "Seller Pending",
                    confirmed = sellerConfirmed,
                    modifier = Modifier.weight(1f)
                )
            }

            val summaryText = when {
                isCompleted && existingConfirmation != null ->
                    "${existingConfirmation.certificateCode ?: "Certificate Issued"} · ${Formatters.price(existingConfirmation.agreedPriceUsd)} (${existingConfirmation.paymentMethod})"
                needsMyConfirm && existingConfirmation != null -> {
                    val other = counterpartyName?.takeIf { it.isNotBlank() } ?: "Counterparty"
                    "$other confirmed ${Formatters.price(existingConfirmation.agreedPriceUsd)} via ${existingConfirmation.paymentMethod}. Tap Confirm to finalize sale & generate certificate."
                }
                waitingOther && existingConfirmation != null -> {
                    val waitingStr = if (existingConfirmation.status == "pending_seller") {
                        stringResource(R.string.sale_confirm_waiting_seller)
                    } else {
                        stringResource(R.string.sale_confirm_waiting_buyer)
                    }
                    "$waitingStr · ${Formatters.price(existingConfirmation.agreedPriceUsd)} (${existingConfirmation.paymentMethod})"
                }
                else -> stringResource(R.string.sale_confirm_subtitle)
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (isCompleted) {
                Button(
                    onClick = onOpenCertificate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("view_sale_certificate_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sale_confirm_view_certificate))
                }
            } else if (needsMyConfirm) {
                Button(
                    onClick = onOpenConfirmDialog,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_sale_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sale_confirm_finalize_cta))
                    }
                }
            } else if (waitingOther) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenConfirmDialog,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_sale_button")
                    ) {
                        Text("Update Terms")
                    }
                    TextButton(
                        onClick = onWithdraw,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("withdraw_sale_confirmation_button")
                    ) {
                        Text(
                            text = stringResource(R.string.sale_confirm_withdraw),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else if (canInitiateOrRevise) {
                FilledTonalButton(
                    onClick = onOpenConfirmDialog,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_sale_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Handshake,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sale_confirm_cta))
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyConfirmationChip(
    label: String,
    confirmed: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (confirmed) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (confirmed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (confirmed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (confirmed) FontWeight.SemiBold else FontWeight.Normal,
                color = if (confirmed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmVehicleSaleDialog(
    listing: CarListing?,
    existingConfirmation: VehicleSaleConfirmation?,
    currentUserId: String,
    isSubmitting: Boolean,
    registrationDraft: RegistrationPrepDraft? = null,
    registrationBreakdown: RegistrationFeeBreakdown? = null,
    onEditRegistration: (() -> Unit)? = null,
    backupProtectionDraft: BackupProtectionDraft? = null,
    backupProtectionAssessment: ScamRiskAssessment? = null,
    onEditBackupProtection: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSubmit: (agreedPriceUsd: Long, paymentMethod: String) -> Unit
) {
    val initialPrice = (existingConfirmation?.agreedPriceUsd?.takeIf { it > 0L }
        ?: listing?.price?.takeIf { it > 0L }
        ?: 1000L).toString()
    val availableMethods = remember(listing, existingConfirmation) {
        val base = listing?.effectivePaymentMethods()?.toMutableList()
            ?: MarketplaceConstants.DEFAULT_PAYMENT_METHODS.toMutableList()
        val existingMethod = existingConfirmation?.paymentMethod
        if (!existingMethod.isNullOrBlank() && !base.contains(existingMethod)) {
            base.add(0, existingMethod)
        }
        base.ifEmpty { listOf("Cash") }
    }
    var priceText by remember(initialPrice) { mutableStateOf(initialPrice) }
    var selectedPayment by remember(existingConfirmation?.paymentMethod, availableMethods) {
        mutableStateOf(
            existingConfirmation?.paymentMethod?.takeIf { it in availableMethods }
                ?: availableMethods.first()
        )
    }
    var localError by remember { mutableStateOf<String?>(null) }

    val parsedPrice = priceText.trim().toLongOrNull()
    val awaitingMyConfirm = SaleConfirmationHelpers.isAwaitingMyConfirmation(existingConfirmation, currentUserId)
    val matchingCounterpartyTerms = awaitingMyConfirm &&
        existingConfirmation != null &&
        parsedPrice == existingConfirmation.agreedPriceUsd &&
        selectedPayment == existingConfirmation.paymentMethod

    val vehicleSummary = when {
        listing != null -> "${listing.year} ${listing.title}"
        existingConfirmation != null -> "${existingConfirmation.listingYear} ${existingConfirmation.listingTitle}"
        else -> "Vehicle Sale"
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(
                    if (matchingCounterpartyTerms) {
                        R.string.sale_confirm_dialog_finalize_title
                    } else {
                        R.string.sale_confirm_dialog_title
                    }
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = vehicleSummary,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        priceText = input.filter { it.isDigit() }.take(8)
                        localError = null
                    },
                    label = { Text("Agreed Sale Price (USD)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = localError != null,
                    supportingText = localError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_sale_price_input")
                )

                Text(
                    text = "Agreed Payment Method",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableMethods.forEach { method ->
                        FilterChip(
                            selected = selectedPayment == method,
                            onClick = { selectedPayment = method },
                            label = { Text(method) },
                            modifier = Modifier.testTag("confirm_sale_payment_$method")
                        )
                    }
                }

                if (registrationDraft != null && registrationBreakdown != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_sale_registration_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pre-Signing Reg, Notary & Pass",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (onEditRegistration != null) {
                                    TextButton(
                                        onClick = onEditRegistration,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("confirm_sale_edit_registration_button")
                                    ) {
                                        Text("Edit")
                                    }
                                }
                            }
                            Text(
                                text = "${registrationBreakdown.cityRule.cityName}, ${registrationBreakdown.countyRule.countyName}, ${registrationBreakdown.stateRule.stateCode} · ${registrationBreakdown.titleServiceType.label}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = buildString {
                                    append("Est. Reg/Tax/Fees: ${Formatters.price(registrationBreakdown.totalEstimatedClosingFeesUsd)}")
                                    append(" · ")
                                    append(if (registrationDraft.includeOnlineNotary) "Verified Online Notary (RON)" else "In-person signing")
                                    if (registrationDraft.includePrintableTransitPass) {
                                        append(" · ${registrationBreakdown.validPermitDays}d Private Transit Pass")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (registrationDraft.secondaryHolder.isValid) {
                                Text(
                                    text = "Secondary Title Holder ($0 Free): ${registrationDraft.secondaryHolder.displaySummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (backupProtectionDraft != null && backupProtectionAssessment != null) {
                    val isWarning = backupProtectionAssessment.grade == ProtectionGrade.NEEDS_SAFEGUARDS
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isWarning) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_sale_backup_protection_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Anti-Scam Backup Protection (${backupProtectionAssessment.protectionScore}/100)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWarning) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    }
                                )
                                if (onEditBackupProtection != null) {
                                    TextButton(
                                        onClick = onEditBackupProtection,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("confirm_sale_edit_protection_button")
                                    ) {
                                        Text("Edit")
                                    }
                                }
                            }
                            Text(
                                text = "${backupProtectionAssessment.grade.label} · ${backupProtectionDraft.titleSecurityMode.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${backupProtectionDraft.cureGraceDays}d cure grace · ${backupProtectionDraft.voluntaryReturnWindowDays}d return clause${if (backupProtectionDraft.downPaymentUsd == 0L) " · $0 down" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            backupProtectionAssessment.redFlags.firstOrNull()?.let { flag ->
                                Text(
                                    text = "⚠ $flag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (matchingCounterpartyTerms) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            matchingCounterpartyTerms ->
                                "Both buyer and seller terms match. Confirming now finalizes the sale, marks the listing Sold, and immediately generates your Digital Vehicle Sale Certificate."
                            awaitingMyConfirm ->
                                "Editing price or payment method updates the terms and asks the other party to confirm the revised sale agreement."
                            else ->
                                "After you confirm, the other party must also tap Confirm in their chat thread before the listing is marked Sold and the Digital Certificate is generated."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.trim().toLongOrNull()
                    if (price == null || price !in 100L..10_000_000L) {
                        localError = "Enter an agreed price between $100 and $10,000,000."
                    } else {
                        onSubmit(price, selectedPayment)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_sale_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (matchingCounterpartyTerms) {
                                R.string.sale_confirm_finalize_cta
                            } else {
                                R.string.sale_confirm_cta
                            }
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DigitalSaleCertificateDialog(
    confirmation: VehicleSaleConfirmation,
    isSellerVerified: Boolean,
    secondaryHolderSummary: String? = null,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US) }
    val buyerConfirmedText = confirmation.buyerConfirmedAt?.toDate()?.let { dateFmt.format(it) } ?: "Confirmed"
    val sellerConfirmedText = confirmation.sellerConfirmedAt?.toDate()?.let { dateFmt.format(it) } ?: "Confirmed"
    val finalizedText = confirmation.finalizedAt?.toDate()?.let { dateFmt.format(it) } ?: "Finalized"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 540.dp)
                .testTag("digital_sale_certificate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sale_certificate_sealed_badge),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_sale_certificate_icon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close certificate",
                                    tint = Color.White
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.sale_certificate_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = confirmation.certificateCode ?: "LLC-SALE",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.testTag("sale_certificate_code")
                        )
                        Text(
                            text = "${confirmation.listingYear} ${confirmation.listingTitle} · ${Formatters.price(confirmation.agreedPriceUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val makeModel = listOf(
                        confirmation.listingYear.takeIf { it > 0L }?.toString(),
                        confirmation.listingMake.takeIf { it.isNotBlank() },
                        confirmation.listingModel.takeIf { it.isNotBlank() }
                    ).filterNotNull().joinToString(" ").ifBlank { confirmation.listingTitle }

                    CertificateRow("Vehicle", makeModel)
                    CertificateRow("Listing Title", confirmation.listingTitle)
                    CertificateRow("Odometer", Formatters.mileage(confirmation.listingMileage))
                    if (!confirmation.listingVin.isNullOrBlank()) {
                        CertificateRow("VIN", confirmation.listingVin)
                    }
                    HorizontalDivider()
                    CertificateRow("Agreed Sale Price", Formatters.price(confirmation.agreedPriceUsd))
                    CertificateRow("Payment Method", confirmation.paymentMethod)
                    HorizontalDivider()
                    CertificateRow("Buyer", "${confirmation.buyerName} ($buyerConfirmedText)")
                    if (!secondaryHolderSummary.isNullOrBlank()) {
                        CertificateRow("Secondary Title Holder", "$secondaryHolderSummary ($0 Free Local)")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Seller",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.38f)
                        )
                        Row(
                            modifier = Modifier.weight(0.62f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${confirmation.sellerName} ($sellerConfirmedText)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isSellerVerified) {
                                SellerVerifiedBadge(compact = true)
                            }
                        }
                    }
                    CertificateRow("Finalized", finalizedText)

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.sale_certificate_disclaimer),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("close_sale_certificate_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun CertificateRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}
