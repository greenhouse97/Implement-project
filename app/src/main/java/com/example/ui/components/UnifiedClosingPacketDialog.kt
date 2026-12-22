package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ClosingConfirmationEngine
import com.example.data.model.ClosingPacketTab
import com.example.data.model.ClosingPartyRole
import com.example.data.model.NoteSignatureSnapshot
import com.example.data.model.OdometerBrandStatus
import com.example.data.model.PromissoryNoteDocument
import java.text.NumberFormat
import java.util.Locale

/**
 * Single tabbed Closing Packet preview replacing stacked modal dialogs.
 * Shows Bill of Sale, Promissory Note (only for Get Now Pay Later deals),
 * and Audit Log inside one consistent header & sticky export bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedClosingPacketDialog(
    payLaterEnabled: Boolean,
    initialTab: ClosingPacketTab = ClosingPacketTab.BILL_OF_SALE,
    billOfSaleDoc: StateBillOfSaleDocument,
    promissoryDoc: PromissoryNoteDocument,
    auditTrailDoc: ClosingAuditTrailDocument,
    role: ClosingPartyRole,
    odometerMilesInput: String,
    odometerBrand: OdometerBrandStatus,
    sellerTypedESig: String,
    buyerTypedESig: String,
    noteSignatures: NoteSignatureSnapshot,
    buyerSentPaymentIds: Set<String>,
    sellerConfirmedPaymentIds: Set<String>,
    paymentReferenceNotes: Map<String, String>,
    onOdometerMilesChange: (String) -> Unit,
    onOdometerBrandChange: (OdometerBrandStatus) -> Unit,
    onSellerESigChange: (String) -> Unit,
    onBuyerESigChange: (String) -> Unit,
    onBuyerNoteSigChange: (String) -> Unit,
    onBuyerNoteAttestChange: (Boolean) -> Unit,
    onSellerNoteSigChange: (String) -> Unit,
    onSellerNoteAttestChange: (Boolean) -> Unit,
    onSaveBillOfSale: () -> Unit,
    onShareBillOfSale: () -> Unit,
    onPrintBillOfSale: () -> Unit,
    onSavePromissoryNote: () -> Unit,
    onSharePromissoryNote: () -> Unit,
    onPrintPromissoryNote: () -> Unit,
    onSaveAuditTrail: () -> Unit,
    onShareAuditTrail: () -> Unit,
    onSendNoteSummaryToChat: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tabs = remember(payLaterEnabled) { ClosingConfirmationEngine.packetTabs(payLaterEnabled) }
    var selectedTab by rememberSaveable(payLaterEnabled) {
        mutableStateOf(if (tabs.contains(initialTab)) initialTab else tabs.first())
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val numNf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("unified_closing_packet_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = "Closing Packet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${billOfSaleDoc.roomCode} · ${billOfSaleDoc.vehicleTitle.ifBlank { "Vehicle" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("packet_close_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close closing packet")
                                }
                            }
                        )
                        PrimaryTabRow(selectedTabIndex = selectedIndex) {
                            tabs.forEach { tab ->
                                Tab(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    text = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("packet_tab_${tab.name.lowercase(Locale.US)}")
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    Surface(
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    when (selectedTab) {
                                        ClosingPacketTab.BILL_OF_SALE -> onSaveBillOfSale()
                                        ClosingPacketTab.PROMISSORY_NOTE -> onSavePromissoryNote()
                                        ClosingPacketTab.AUDIT_LOG -> onSaveAuditTrail()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("packet_save_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save PDF", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    when (selectedTab) {
                                        ClosingPacketTab.BILL_OF_SALE -> onShareBillOfSale()
                                        ClosingPacketTab.PROMISSORY_NOTE -> onSharePromissoryNote()
                                        ClosingPacketTab.AUDIT_LOG -> onShareAuditTrail()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("packet_share_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", maxLines = 1)
                            }
                            if (selectedTab != ClosingPacketTab.AUDIT_LOG) {
                                Button(
                                    onClick = {
                                        when (selectedTab) {
                                            ClosingPacketTab.BILL_OF_SALE -> onPrintBillOfSale()
                                            ClosingPacketTab.PROMISSORY_NOTE -> onPrintPromissoryNote()
                                            ClosingPacketTab.AUDIT_LOG -> Unit
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("packet_print_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Print", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "packet_tab_content"
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (tab) {
                            ClosingPacketTab.BILL_OF_SALE -> PacketBillOfSaleTab(
                                doc = billOfSaleDoc,
                                nf = nf,
                                odometerMilesInput = odometerMilesInput,
                                odometerBrand = odometerBrand,
                                sellerTypedESig = sellerTypedESig,
                                buyerTypedESig = buyerTypedESig,
                                onOdometerMilesChange = onOdometerMilesChange,
                                onOdometerBrandChange = onOdometerBrandChange,
                                onSellerESigChange = onSellerESigChange,
                                onBuyerESigChange = onBuyerESigChange
                            )

                            ClosingPacketTab.PROMISSORY_NOTE -> PacketPromissoryNoteTab(
                                doc = promissoryDoc,
                                role = role,
                                nf = nf,
                                noteSignatures = noteSignatures,
                                onBuyerSignatureChange = onBuyerNoteSigChange,
                                onBuyerAttestChange = onBuyerNoteAttestChange,
                                onSellerSignatureChange = onSellerNoteSigChange,
                                onSellerAttestChange = onSellerNoteAttestChange,
                                onSendSummaryToChat = onSendNoteSummaryToChat
                            )

                            ClosingPacketTab.AUDIT_LOG -> PacketAuditLogTab(
                                auditDoc = auditTrailDoc,
                                numNf = numNf,
                                buyerSentPaymentIds = buyerSentPaymentIds,
                                sellerConfirmedPaymentIds = sellerConfirmedPaymentIds,
                                paymentReferenceNotes = paymentReferenceNotes,
                                noteSignatures = noteSignatures,
                                payLaterEnabled = payLaterEnabled
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PacketBillOfSaleTab(
    doc: StateBillOfSaleDocument,
    nf: NumberFormat,
    odometerMilesInput: String,
    odometerBrand: OdometerBrandStatus,
    sellerTypedESig: String,
    buyerTypedESig: String,
    onOdometerMilesChange: (String) -> Unit,
    onOdometerBrandChange: (OdometerBrandStatus) -> Unit,
    onSellerESigChange: (String) -> Unit,
    onBuyerESigChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${doc.comparison.destinationRule.stateCode} Bill of Sale & Odometer Statement",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Form ${doc.officialFormRef} · ${doc.dmvAgencyName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Sale price: ${nf.format(doc.comparison.salePriceUsd)} · VIN: ${doc.vin.ifBlank { "Add in Deal & Rules" }}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)
            )
        }
    }

    // Odometer disclosure quick edit
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Odometer Reading", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            OutlinedTextField(
                value = odometerMilesInput,
                onValueChange = { onOdometerMilesChange(it.filter(Char::isDigit).take(7)) },
                label = { Text("Mileage at handoff") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("packet_odometer_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(OdometerBrandStatus.ACTUAL, OdometerBrandStatus.EXEMPT).forEach { brand ->
                    FilterChip(
                        selected = odometerBrand == brand,
                        onClick = { onOdometerBrandChange(brand) },
                        label = { Text(if (brand == OdometerBrandStatus.ACTUAL) "Actual" else "Exempt", maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }
        }
    }

    // Interactive Bill of Sale typed e-signatures
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Bill of Sale E-Signatures",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Typed names appear on your exported PDF next to printable wet-ink lines.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = sellerTypedESig,
                onValueChange = { onSellerESigChange(it.take(40)) },
                label = { Text("Seller signature (${doc.sellerName.ifBlank { "Seller" }})") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                singleLine = true,
                trailingIcon = {
                    TextButton(
                        onClick = { onSellerESigChange("/s/ ${doc.sellerName.ifBlank { "Seller" }.take(34)}") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Sign") }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("packet_bos_seller_sig_input")
            )
            OutlinedTextField(
                value = buyerTypedESig,
                onValueChange = { onBuyerESigChange(it.take(40)) },
                label = { Text("Buyer signature (${doc.buyerName.ifBlank { "Buyer" }})") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                singleLine = true,
                trailingIcon = {
                    TextButton(
                        onClick = { onBuyerESigChange("/s/ ${doc.buyerName.ifBlank { "Buyer" }.take(34)}") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Sign") }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("packet_bos_buyer_sig_input")
            )
        }
    }
}

@Composable
private fun PacketPromissoryNoteTab(
    doc: PromissoryNoteDocument,
    role: ClosingPartyRole,
    nf: NumberFormat,
    noteSignatures: NoteSignatureSnapshot,
    onBuyerSignatureChange: (String) -> Unit,
    onBuyerAttestChange: (Boolean) -> Unit,
    onSellerSignatureChange: (String) -> Unit,
    onSellerAttestChange: (Boolean) -> Unit,
    onSendSummaryToChat: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Installment Payment Agreement",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Code ${doc.agreementCode} · ${doc.stateJurisdictionCode} law",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Amount financed", style = MaterialTheme.typography.bodySmall)
                Text(nf.format(doc.schedule.principalFinancedUsd), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Regular payment", style = MaterialTheme.typography.bodySmall)
                Text("${nf.format(doc.schedule.periodicInstallmentAmountUsd)} / ${doc.schedule.cadence}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total installments", style = MaterialTheme.typography.bodySmall)
                Text("${doc.schedule.totalInstallments} (${doc.schedule.termMonths} months)", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
            Text(
                text = "Seller (${doc.sellerName.ifBlank { "Seller" }}) holds the physical title until full payoff. Buyer gets full use of the car immediately and pays no penalty for early payoff.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }

    DualPartyPromissorySignatureCard(
        agreementCode = doc.agreementCode,
        buyerName = doc.buyerName,
        sellerName = doc.sellerName,
        role = role,
        signatures = noteSignatures,
        onBuyerSignatureChange = onBuyerSignatureChange,
        onBuyerAttestChange = onBuyerAttestChange,
        onSellerSignatureChange = onSellerSignatureChange,
        onSellerAttestChange = onSellerAttestChange,
        onSendSummaryToChat = onSendSummaryToChat
    )

    Text(
        text = "Payment Schedule Preview",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    )
    doc.schedule.milestones.take(8).forEach { m ->
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(m.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    Text("Due ${m.formattedDueDate()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(nf.format(m.amountUsd), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Left ${nf.format(m.remainingBalanceUsd)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (doc.schedule.milestones.size > 8) {
        Text(
            text = "+ ${doc.schedule.milestones.size - 8} more payments included in the saved PDF",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PacketAuditLogTab(
    auditDoc: ClosingAuditTrailDocument,
    numNf: NumberFormat,
    buyerSentPaymentIds: Set<String>,
    sellerConfirmedPaymentIds: Set<String>,
    paymentReferenceNotes: Map<String, String>,
    noteSignatures: NoteSignatureSnapshot,
    payLaterEnabled: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Tamper-Evident Receipt Log", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = "Seal ${auditDoc.integritySealSha256.take(16)} · ${auditDoc.verificationAttachments.size} doc hashes",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (payLaterEnabled) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Promissory Note Signatures", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = "Buyer: ${if (noteSignatures.buyerSigned) "${noteSignatures.buyerTypedSig} (${noteSignatures.buyerSignedAt ?: "Signed"})" else "Pending"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Seller: ${if (noteSignatures.sellerSigned) "${noteSignatures.sellerTypedSig} (${noteSignatures.sellerSignedAt ?: "Signed"})" else "Pending"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    Text(
        text = "Payment Confirmation History",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    )
    auditDoc.paymentMilestones.take(12).forEach { pm ->
        val state = ClosingConfirmationEngine.resolveMilestoneState(
            milestoneId = pm.id,
            buyerSentIds = buyerSentPaymentIds,
            sellerConfirmedIds = sellerConfirmedPaymentIds,
            legacyCompletedIds = auditDoc.completedPaymentIds
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = state.label,
                    tint = when (state) {
                        com.example.data.model.MilestoneConfirmationState.VERIFIED_PAID -> MaterialTheme.colorScheme.primary
                        com.example.data.model.MilestoneConfirmationState.BUYER_SENT -> MaterialTheme.colorScheme.tertiary
                        com.example.data.model.MilestoneConfirmationState.DUE -> MaterialTheme.colorScheme.outlineVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(pm.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    val ref = paymentReferenceNotes[pm.id]
                    val ts = auditDoc.paymentTimestamps[pm.id]
                    Text(
                        text = buildString {
                            append(state.shortBadge)
                            if (!ts.isNullOrBlank()) append(" · $ts")
                            if (!ref.isNullOrBlank()) append(" · $ref")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pm.amountUsd > 0L) {
                    Text(
                        text = "\$${numNf.format(pm.amountUsd)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
