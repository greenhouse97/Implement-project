package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.DeliveryMethod
import com.example.data.model.InsuranceSummaryDocumentCodec
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsurancePass
import com.example.data.model.TransitInsuranceQuoteCalculator

@Composable
fun TransitInsuranceBannerCard(
    listing: CarListing?,
    pass: TransitInsurancePass?,
    currentUserId: String,
    compact: Boolean = false,
    hasDualConfirmedSale: Boolean = false,
    hasDocumentInThread: Boolean = false,
    isGeneratingCertificate: Boolean = false,
    onGenerateCertificate: (() -> Unit)? = null,
    onOpenFlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOwner = when {
        listing != null -> listing.sellerId == currentUserId
        pass != null -> pass.sellerId == currentUserId
        else -> false
    }
    val isIssued = pass?.status == "issued"
    val needsMyConfirm = (pass?.status == "pending_seller" && isOwner) ||
        (pass?.status == "pending_buyer" && !isOwner)
    val waitingOther = (pass?.status == "pending_seller" && !isOwner) ||
        (pass?.status == "pending_buyer" && isOwner)
    val canGenerateCertificateInThread = onGenerateCertificate != null && (
        needsMyConfirm ||
            (isIssued && !hasDocumentInThread) ||
            (hasDualConfirmedSale && !hasDocumentInThread && (pass == null || pass.status == "cancelled"))
        )

    val containerColor = when {
        isIssued || (hasDualConfirmedSale && hasDocumentInThread) ->
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        needsMyConfirm || canGenerateCertificateInThread ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        tonalElevation = if (isIssued || needsMyConfirm || canGenerateCertificateInThread) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("transit_insurance_banner_card")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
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
                        imageVector = if (isIssued || hasDocumentInThread) {
                            Icons.Rounded.VerifiedUser
                        } else {
                            Icons.Rounded.HealthAndSafety
                        },
                        contentDescription = null,
                        tint = when {
                            isIssued || hasDocumentInThread -> MaterialTheme.colorScheme.tertiary
                            needsMyConfirm || canGenerateCertificateInThread -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                    )
                    Text(
                        text = stringResource(R.string.transit_insurance_title),
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val pillText = when {
                    isIssued && hasDocumentInThread -> "PDF IN CHAT"
                    isIssued -> "DUAL-CONFIRMED"
                    needsMyConfirm -> "ACTION NEEDED"
                    hasDualConfirmedSale && hasDocumentInThread -> "PDF IN CHAT"
                    hasDualConfirmedSale -> "READY FOR PDF"
                    waitingOther -> "PENDING"
                    else -> "OPTIONAL"
                }
                val pillBg = when {
                    isIssued || (hasDualConfirmedSale && hasDocumentInThread) -> MaterialTheme.colorScheme.tertiary
                    needsMyConfirm || hasDualConfirmedSale -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                }
                val pillFg = when {
                    isIssued || (hasDualConfirmedSale && hasDocumentInThread) -> MaterialTheme.colorScheme.onTertiary
                    needsMyConfirm || hasDualConfirmedSale -> MaterialTheme.colorScheme.onSecondary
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

            val statusSubtitle = when {
                isIssued && pass != null ->
                    "${pass.certificateCode ?: "Pass"} · ${pass.durationEnum().label} ${pass.tierEnum().label} · Delivery ${pass.deliveryEnum().shortLabel}"
                needsMyConfirm && pass != null ->
                    "${if (isOwner) pass.buyerName else pass.sellerName} proposed ${pass.durationEnum().label} ${pass.tierEnum().label} ($${pass.estimatedPremiumUsd}) via ${pass.deliveryEnum().shortLabel}. Confirm to create the PDF summary in chat."
                hasDualConfirmedSale && !hasDocumentInThread ->
                    "Both parties confirmed this sale. Generate your digital PDF-like insurance summary document in this thread."
                hasDualConfirmedSale && hasDocumentInThread ->
                    "Digital PDF-like insurance summary document is attached in this messaging thread."
                waitingOther && pass != null ->
                    "${pass.durationEnum().label} ${pass.tierEnum().label} ($${pass.estimatedPremiumUsd}) sent — ${if (pass.status == "pending_seller") stringResource(R.string.transit_insurance_pending_seller) else stringResource(R.string.transit_insurance_pending_buyer)}."
                else -> stringResource(R.string.transit_insurance_subtitle)
            }
            Text(
                text = statusSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (compact) 2 else 4,
                overflow = TextOverflow.Ellipsis
            )

            if (canGenerateCertificateInThread && onGenerateCertificate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onGenerateCertificate,
                        enabled = !isGeneratingCertificate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("generate_insurance_certificate_button")
                    ) {
                        if (isGeneratingCertificate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onTertiary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.generate_insurance_certificate_cta),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (needsMyConfirm && listing != null) {
                        OutlinedButton(
                            onClick = onOpenFlow,
                            enabled = !isGeneratingCertificate,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("transit_insurance_open_button")
                        ) {
                            Text("Review")
                        }
                    }
                }
            } else if (listing != null || pass != null) {
                val buttonLabel = when {
                    isIssued && hasDocumentInThread -> stringResource(R.string.transit_insurance_cta_certificate)
                    isIssued -> stringResource(R.string.generate_insurance_certificate_cta)
                    needsMyConfirm -> stringResource(R.string.generate_insurance_certificate_cta)
                    waitingOther -> "View or Edit Request"
                    isOwner -> stringResource(R.string.transit_insurance_cta_seller)
                    else -> stringResource(R.string.transit_insurance_cta_buyer)
                }

                if (compact) {
                    FilledTonalButton(
                        onClick = onOpenFlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("transit_insurance_open_button")
                    ) {
                        Icon(
                            imageVector = if (isIssued) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(buttonLabel)
                    }
                } else {
                    Button(
                        onClick = onOpenFlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("transit_insurance_open_button")
                    ) {
                        Icon(
                            imageVector = if (isIssued) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(buttonLabel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransitInsuranceFlowSheet(
    listing: CarListing,
    existingPass: TransitInsurancePass?,
    currentUserId: String,
    currentUserName: String? = null,
    counterpartyId: String?,
    counterpartyName: String?,
    isSubmitting: Boolean,
    onPropose: (
        buyerId: String,
        buyerName: String,
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String,
        handoffNotes: String?
    ) -> Unit,
    onConfirmAndFinalize: (TransitInsurancePass) -> Unit,
    onCancelPass: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isOwner = listing.sellerId == currentUserId
    val isIssued = existingPass?.status == "issued"
    val isPending = existingPass != null &&
        (existingPass.status == "pending_seller" || existingPass.status == "pending_buyer")

    var forceEditMode by remember(existingPass?.id, existingPass?.status) {
        mutableStateOf(!isIssued && !isPending)
    }

    var selectedDuration by remember(existingPass?.durationKey) {
        mutableStateOf(existingPass?.durationEnum() ?: TransitDuration.DAYS_3)
    }
    var selectedTier by remember(existingPass?.coverageTier) {
        mutableStateOf(existingPass?.tierEnum() ?: TransitCoverageTier.FULL)
    }
    var selectedDelivery by remember(existingPass?.deliveryMethod) {
        mutableStateOf(existingPass?.deliveryEnum() ?: DeliveryMethod.IN_PERSON)
    }
    var handoffCity by remember(existingPass?.handoffCity, listing.city) {
        mutableStateOf(existingPass?.handoffCity?.ifBlank { listing.city } ?: listing.city)
    }
    var handoffNotes by remember(existingPass?.handoffNotes) {
        mutableStateOf(existingPass?.handoffNotes.orEmpty())
    }
    var showBreakdown by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val resolvedBuyerId = when {
        existingPass != null -> existingPass.buyerId
        !isOwner -> currentUserId
        else -> counterpartyId.orEmpty()
    }
    val resolvedBuyerName = when {
        existingPass != null -> existingPass.buyerName
        !isOwner -> currentUserName?.takeIf { it.isNotBlank() } ?: "Buyer"
        else -> counterpartyName?.takeIf { it.isNotBlank() } ?: "Interested Buyer"
    }
    val canProposeAsSeller = !isOwner || resolvedBuyerId.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("transit_insurance_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIssued) {
                            stringResource(R.string.transit_insurance_certificate_title)
                        } else {
                            stringResource(R.string.transit_insurance_title)
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${listing.title} · ${Formatters.price(listing.price)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (isIssued && existingPass != null) {
                PdfLikeInsuranceDocumentCard(
                    document = InsuranceSummaryDocumentCodec.fromTransitPass(existingPass)
                )
            } else if (isPending && existingPass != null && !forceEditMode) {
                val waitingOnMe = (existingPass.status == "pending_seller" && isOwner) ||
                    (existingPass.status == "pending_buyer" && !isOwner)

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (waitingOnMe) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (waitingOnMe) {
                                "Ready for Your Final Confirmation"
                            } else {
                                if (existingPass.status == "pending_seller") {
                                    stringResource(R.string.transit_insurance_pending_seller)
                                } else {
                                    stringResource(R.string.transit_insurance_pending_buyer)
                                }
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (waitingOnMe) {
                                "Confirming issues the Digital Transit Shield Pass and marks this vehicle as Sold for both parties."
                            } else {
                                "Your proposal is locked and shared with the other party. You can update terms or cancel before confirmation."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider()

                        PassSummaryRow("Duration", existingPass.durationEnum().label)
                        PassSummaryRow("Coverage Tier", existingPass.tierEnum().label)
                        PassSummaryRow("Estimated One-Time Pass", "$${existingPass.estimatedPremiumUsd}")
                        PassSummaryRow(
                            "Deductible",
                            if (existingPass.deductibleUsd == 0L) "$0 (No Deductible)" else "$${existingPass.deductibleUsd}"
                        )
                        PassSummaryRow("Limits", existingPass.liabilityLimitLabel)
                        PassSummaryRow("Delivery Handoff", existingPass.deliveryEnum().label)
                        PassSummaryRow("Handoff Location", existingPass.handoffCity)
                        if (!existingPass.handoffNotes.isNullOrBlank()) {
                            PassSummaryRow("Notes", existingPass.handoffNotes)
                        }
                    }
                }

                if (waitingOnMe) {
                    Button(
                        onClick = { onConfirmAndFinalize(existingPass) },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("transit_confirm_issue_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onTertiary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.generate_insurance_certificate_cta))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { forceEditMode = true },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("transit_edit_terms_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Terms")
                    }
                    OutlinedButton(
                        onClick = { onCancelPass(existingPass.id) },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("transit_cancel_button")
                    ) {
                        Text(stringResource(R.string.transit_insurance_cancel_button))
                    }
                }
            } else {
                // Quote Estimator & Proposal Builder
                if (!canProposeAsSeller) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Open any buyer's chat thread in Messages to propose a temporary transit pass directly to that buyer, or wait for an interested buyer to submit a coverage request on this listing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    val quote = TransitInsuranceQuoteCalculator.calculate(
                        vehiclePrice = listing.price,
                        vehicleYear = listing.year,
                        duration = selectedDuration,
                        tier = selectedTier
                    )

                    Text("1. Coverage Duration", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransitDuration.entries.forEach { dur ->
                            FilterChip(
                                selected = selectedDuration == dur,
                                onClick = { selectedDuration = dur },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${dur.label} ($${dur.baseRateUsd}+)") },
                                modifier = Modifier.testTag("transit_duration_${dur.key}")
                            )
                        }
                    }

                    Text("2. Coverage Tier", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TransitCoverageTier.entries.forEach { tier ->
                            val selected = selectedTier == tier
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = if (selected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTier = tier }
                                    .testTag("transit_tier_${tier.key}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val tierQuote = TransitInsuranceQuoteCalculator.calculate(
                                        listing.price,
                                        listing.year,
                                        selectedDuration,
                                        tier
                                    )
                                    Text(
                                        text = tier.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$${tierQuote.totalPremiumUsd} one-time",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = tier.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text("3. Delivery & Key Handoff", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DeliveryMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedDelivery == method,
                                onClick = { selectedDelivery = method },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (method == DeliveryMethod.IN_PERSON) {
                                            Icons.Rounded.DirectionsCar
                                        } else {
                                            Icons.Rounded.LocalShipping
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(method.shortLabel) },
                                modifier = Modifier.testTag("transit_delivery_${method.key}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = handoffCity,
                        onValueChange = {
                            handoffCity = it.take(80)
                            localError = null
                        },
                        label = { Text("Handoff City / Meetup Spot") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transit_handoff_city_input")
                    )

                    OutlinedTextField(
                        value = handoffNotes,
                        onValueChange = { handoffNotes = it.take(300) },
                        label = { Text("Delivery Window or Instructions (Optional)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transit_handoff_notes_input")
                    )

                    // Live Quote Breakdown Card
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transit_quote_summary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Estimated One-Time Pass", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = "$${quote.totalPremiumUsd}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(onClick = { showBreakdown = !showBreakdown }) {
                                    Text(if (showBreakdown) "Hide details" else "Show details")
                                }
                            }
                            AnimatedVisibility(visible = showBreakdown) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    HorizontalDivider()
                                    PassSummaryRow("Base ${quote.duration.label} ${quote.tier.label}", "$${quote.baseRateUsd}")
                                    PassSummaryRow("Vehicle Value & Year Factor", "$${quote.vehicleValueFactorUsd}")
                                    PassSummaryRow("Coverage Limit", quote.liabilityLimitLabel)
                                    PassSummaryRow(
                                        "Deductible",
                                        if (quote.deductibleUsd == 0L) "$0" else "$${quote.deductibleUsd}"
                                    )
                                }
                            }
                        }
                    }

                    if (localError != null) {
                        Text(
                            text = localError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            if (handoffCity.trim().isEmpty()) {
                                localError = "Enter a handoff city or meetup location."
                            } else {
                                onPropose(
                                    resolvedBuyerId,
                                    resolvedBuyerName,
                                    selectedDuration,
                                    selectedTier,
                                    selectedDelivery,
                                    handoffCity.trim(),
                                    handoffNotes.trim().takeIf { it.isNotEmpty() }
                                )
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("transit_propose_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.transit_insurance_propose_button))
                        }
                    }
                }
            }

            // Policy & Privacy Disclosure Footer
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                        text = stringResource(R.string.transit_insurance_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PassSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}
