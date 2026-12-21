package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.OdometerBrandStatus
import com.example.ui.theme.BrandDeepSlate
import com.example.ui.theme.BrandEmeraldBright
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillOfSalePreviewModal(
    doc: StateBillOfSaleDocument,
    odometerMilesInput: String,
    odometerBrand: OdometerBrandStatus,
    sellerTypedESig: String,
    buyerTypedESig: String,
    onOdometerMilesChange: (String) -> Unit,
    onOdometerBrandChange: (OdometerBrandStatus) -> Unit,
    onSellerESigChange: (String) -> Unit,
    onBuyerESigChange: (String) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }
    val nf = NumberFormat.getNumberInstance(Locale.US)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Modal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${doc.comparison.destinationRule.stateCode} Bill of Sale & Odometer Preview",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${doc.officialFormRef} · ${doc.dmvAgencyName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("bill_of_sale_preview_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Bill of Sale preview",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Page 1 / Page 2 Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedPage == 0,
                    onClick = { selectedPage = 0 },
                    label = { Text("Page 1 · Bill & Odometer", maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bill_of_sale_preview_page1_tab")
                )
                FilterChip(
                    selected = selectedPage == 1,
                    onClick = { selectedPage = 1 },
                    label = { Text("Page 2 · Terms & Notary", maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bill_of_sale_preview_page2_tab")
                )
            }

            // Scrollable Legal Paper Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = selectedPage,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "bill_of_sale_preview_page"
                ) { page ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (page == 0) {
                            Page1PaperPreview(
                                doc = doc,
                                nf = nf,
                                odometerMilesInput = odometerMilesInput,
                                odometerBrand = odometerBrand,
                                onOdometerMilesChange = onOdometerMilesChange,
                                onOdometerBrandChange = onOdometerBrandChange
                            )
                        } else {
                            Page2PaperPreview(
                                doc = doc,
                                nf = nf,
                                sellerTypedESig = sellerTypedESig,
                                buyerTypedESig = buyerTypedESig,
                                onSellerESigChange = onSellerESigChange,
                                onBuyerESigChange = onBuyerESigChange
                            )
                        }
                    }
                }
            }

            // Sticky Export Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSavePdf,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bill_of_sale_preview_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save PDF", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bill_of_sale_preview_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1)
                }
                Button(
                    onClick = onPrintPdf,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bill_of_sale_preview_print_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Page1PaperPreview(
    doc: StateBillOfSaleDocument,
    nf: NumberFormat,
    odometerMilesInput: String,
    odometerBrand: OdometerBrandStatus,
    onOdometerMilesChange: (String) -> Unit,
    onOdometerBrandChange: (OdometerBrandStatus) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Branded Deep Slate + Emerald Accent Paper Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandDeepSlate)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${doc.comparison.destinationRule.stateCode} MOTOR VEHICLE BILL OF SALE",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "FEDERAL ODOMETER DISCLOSURE (${doc.odometerEvaluation.citation}) · ${doc.officialFormRef}",
                style = MaterialTheme.typography.labelSmall,
                color = BrandEmeraldBright
            )
            Text(
                text = "Room ${doc.roomCode} · ${doc.generatedAtFormatted}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(MaterialTheme.colorScheme.primary)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Focused Vehicle, VIN & Price Summary
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "1. PARTIES, VEHICLE & CONSIDERATION",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    PreviewMetaLine("Seller (Transferor)", doc.sellerName)
                    PreviewMetaLine("Buyer (Transferee)", doc.buyerName)
                    PreviewMetaLine("Vehicle", doc.vehicleTitle)
                    PreviewMetaLine("17-Char VIN", doc.vin)
                    PreviewMetaLine(
                        "Sale Price & Rail",
                        "$${nf.format(doc.salePriceUsd)} USD · ${doc.paymentMethod.label}"
                    )
                    PreviewMetaLine(
                        "Title / Lien Warranty",
                        if (doc.hasLienholder) "Lien Payoff $${nf.format(doc.lienPayoffUsd)}" else "Free & Clear Title"
                    )
                }
            }

            // Section 2: Odometer Reading + Auto-Checked 20-Year Exemption + 4 Brand Checkboxes
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (odometerBrand == OdometerBrandStatus.NOT_ACTUAL) {
                    Color(0xFFFEF3C7).copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (doc.odometerEvaluation.disclosureRequired) {
                                Icons.Rounded.Speed
                            } else {
                                Icons.Rounded.VerifiedUser
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "2. FEDERAL ODOMETER DISCLOSURE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (doc.odometerEvaluation.disclosureRequired) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = if (doc.odometerEvaluation.disclosureRequired) "Disclosure Req." else "20-Yr Exempt",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = odometerMilesInput,
                        onValueChange = { raw -> onOdometerMilesChange(raw.filter { it.isDigit() }.take(7)) },
                        label = { Text("Odometer Reading (whole miles)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_of_sale_preview_odometer_input")
                    )

                    Text(
                        text = doc.odometerEvaluation.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Select Odometer Certification Checkbox (Embedded in PDF):",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    OdometerBrandStatus.entries.forEach { brand ->
                        val checked = odometerBrand == brand
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (checked) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                Color.Transparent
                            },
                            border = if (checked) {
                                BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onOdometerBrandChange(brand) }
                                .testTag("bill_of_sale_preview_brand_${brand.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onOdometerBrandChange(brand) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = brand.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (brand == OdometerBrandStatus.NOT_ACTUAL && checked) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = when (brand) {
                                            OdometerBrandStatus.ACTUAL -> "True mileage known to transferor"
                                            OdometerBrandStatus.EXCEEDS_LIMITS -> "Rolled over mechanical odometer limit"
                                            OdometerBrandStatus.NOT_ACTUAL -> "Discrepancy warning notice on title"
                                            OdometerBrandStatus.EXEMPT -> "Auto-checked for MY 2010 or older"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Signature Summary on Page 1
            Text(
                text = "3. EMBEDDED E-SIGNATURES & WET-INK FALLBACK",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            DualSignaturePreviewCard(stamp = doc.sellerSignature)
            DualSignaturePreviewCard(stamp = doc.buyerSignature)
        }
    }
}

@Composable
private fun Page2PaperPreview(
    doc: StateBillOfSaleDocument,
    nf: NumberFormat,
    sellerTypedESig: String,
    buyerTypedESig: String,
    onSellerESigChange: (String) -> Unit,
    onBuyerESigChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "4. STATUTORY TRANSFER TERMS (${doc.comparison.destinationRule.stateCode})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Private-party sale AS-IS, WHERE-IS for $${nf.format(doc.salePriceUsd)} via ${doc.paymentMethod.label}. Buyer must submit ${doc.comparison.destinationProfile.titleApplicationFormId} within ${doc.buyerTransferDeadlineDays} days.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Estimated Destination Taxes & Base Fees: $${nf.format(doc.comparison.estimatedDestClosingFeesUsd)} (${doc.statutoryCitation})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Interactive Buyer & Seller E-Signature Capture (syncs directly to room)
        Text(
            text = "5. CAPTURE ELECTRONIC SIGNATURES (PAIRS WITH WET-INK LINES)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = sellerTypedESig,
            onValueChange = { onSellerESigChange(it.take(40)) },
            label = { Text("Seller E-Signature (e.g., /s/ ${doc.sellerName})") },
            singleLine = true,
            trailingIcon = {
                TextButton(
                    onClick = { onSellerESigChange("/s/ ${doc.sellerName.take(34)}") },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Use Name")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bill_of_sale_preview_seller_esig_input")
        )
        OutlinedTextField(
            value = buyerTypedESig,
            onValueChange = { onBuyerESigChange(it.take(40)) },
            label = { Text("Buyer E-Signature (e.g., /s/ ${doc.buyerName})") },
            singleLine = true,
            trailingIcon = {
                TextButton(
                    onClick = { onBuyerESigChange("/s/ ${doc.buyerName.take(34)}") },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Use Name")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bill_of_sale_preview_buyer_esig_input")
        )

        if (doc.coSignerApproval.required) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (doc.coSignerApproval.status == ElectronicApprovalStatus.APPROVED) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Co-Signer / Guarantor ESIGN",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = doc.coSignerApproval.summaryLabel(),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Typed ESIGN: ${doc.coSignerApproval.typedSignature.ifBlank { "Pending" }} + Wet-Ink Backup Included",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section 6: Notary Jurat Preview
        val needsNotary = doc.comparison.requiresNotaryBlockInBinder ||
            doc.notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (needsNotary) Color(0xFFFEF3C7).copy(alpha = 0.55f) else MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (needsNotary) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (needsNotary) Color(0xFFB45309) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "6. NOTARY PUBLIC JURAT (${doc.notaryWitnessRecord.mode.label})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = if (needsNotary) {
                        "Mandatory jurat block and official seal box included on Page 2 for ${doc.comparison.originRule.stateCode} -> ${doc.comparison.destinationRule.stateCode}."
                    } else {
                        "No mandatory notarization required for standard ${doc.comparison.originRule.stateCode} -> ${doc.comparison.destinationRule.stateCode} private transfers."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PreviewMetaLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DualSignaturePreviewCard(stamp: PartySignatureStamp) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (stamp.hasESignature || stamp.isVerified) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            1.dp,
            if (stamp.hasESignature || stamp.isVerified) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (stamp.hasESignature || stamp.isVerified) Icons.Rounded.CheckCircle else Icons.Rounded.Draw,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${stamp.partyRole} · ${stamp.legalName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            if (stamp.hasESignature) {
                Text(
                    text = stamp.typedESignature.orEmpty(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "ESIGN Verified (${stamp.signedAt ?: "Synced"}) · Plus printable wet-ink fallback line",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = if (stamp.isVerified) {
                        "Session confirmed (${stamp.signedAt ?: "Verified"}) · Wet-ink line included"
                    } else {
                        "Pending E-Sign — printable wet-ink signature line ready on PDF"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
