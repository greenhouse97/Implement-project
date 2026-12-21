package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.GigAgreementBreakdown
import com.example.data.model.GigAgreementDraft
import com.example.data.model.GigAgreementMode
import com.example.data.model.GigPaymentCadence
import com.example.data.model.GigPlatformType
import com.example.data.model.GigWorkEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GigWorkBannerCard(
    listing: CarListing,
    draft: GigAgreementDraft,
    breakdown: GigAgreementBreakdown,
    isOwner: Boolean,
    onBuildPlan: () -> Unit,
    onOpenProposalPdf: () -> Unit,
    onSendToChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val readyCount = breakdown.platformQualifications.count { it.vehicleQualified }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_work_banner_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiary
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.gig_detail_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (listing.isGigZeroDownReady()) {
                                "Owner open to $0-down gig plan · $readyCount/3 platform checks"
                            } else {
                                "Propose $0-down gig terms · $readyCount/3 platform checks"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "$0 Down",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.gig_detail_banner_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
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
                        Text(
                            text = breakdown.mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${breakdown.termWeeks} weeks · ${GigWorkEngine.formatMileageCapLabel(draft.weeklyMileageCap)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${Formatters.price(breakdown.perPeriodPaymentUsd)}/${breakdown.cadence.shortUnit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (breakdown.mode == GigAgreementMode.RENT_TO_OWN) {
                                "${breakdown.buyoutEquityCreditPercent}% buyout equity"
                            } else {
                                "100% principal split"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                breakdown.platformQualifications.forEach { qual ->
                    val chipColor = if (qual.vehicleQualified) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val contentColor = if (qual.vehicleQualified) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = chipColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = platformIcon(qual.platform),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${qual.platform.shortLabel}: ${if (qual.vehicleQualified) "Ready" else "Restricted"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onBuildPlan,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_gig_plan_builder_button")
                ) {
                    Text(
                        text = stringResource(R.string.gig_detail_build_cta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenProposalPdf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_gig_proposal_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
            }

            if (!isOwner && onSendToChat != null && listing.status == "active") {
                FilledTonalButton(
                    onClick = onSendToChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("gig_banner_send_to_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Send $0-Down Gig Proposal in Seller Chat")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GigWorkAgreementSheet(
    vehicleTitle: String,
    vehiclePriceUsd: Long,
    draft: GigAgreementDraft,
    breakdown: GigAgreementBreakdown,
    isOwner: Boolean,
    onDraftChange: (GigAgreementDraft) -> Unit,
    onOpenPdf: () -> Unit,
    onSendToSeller: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("gig_work_agreement_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gig_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$vehicleTitle · ${Formatters.price(vehiclePriceUsd)} · $0 Down",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("gig_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close gig plan builder"
                    )
                }
            }

            // Live Summary Highlight
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${breakdown.mode.shortLabel} · $0 Due at Pickup",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${breakdown.totalPeriods} payments over ${breakdown.termWeeks} weeks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${Formatters.price(breakdown.perPeriodPaymentUsd)}/${breakdown.cadence.shortUnit}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("gig_sheet_payment_amount")
                        )
                        Text(
                            text = "≈ ${Formatters.price(breakdown.weeklyEquivalentUsd)}/wk",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // 1. Third-Party Gig Platforms
            Text(
                text = "1. Target Third-Party Platforms",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GigPlatformType.entries.forEach { platform ->
                    val isSelected = draft.selectedPlatforms.contains(platform)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val updated = if (isSelected && draft.selectedPlatforms.size > 1) {
                                draft.selectedPlatforms - platform
                            } else {
                                draft.selectedPlatforms + platform
                            }
                            onDraftChange(draft.copy(selectedPlatforms = updated))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else platformIcon(platform),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(platform.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier.testTag("gig_sheet_platform_${platform.key}")
                    )
                }
            }

            breakdown.platformQualifications
                .filter { draft.selectedPlatforms.contains(it.platform) }
                .forEach { qual ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (qual.vehicleQualified) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (qual.vehicleQualified) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (qual.vehicleQualified) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "${qual.platform.label} (${qual.platform.examplesLabel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = qual.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

            HorizontalDivider()

            // 2. Agreement Mode ($0 Down)
            Text(
                text = "2. $0-Down Plan Structure",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GigAgreementMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = draft.mode == mode,
                        onClick = { onDraftChange(draft.copy(mode = mode)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = GigAgreementMode.entries.size
                        ),
                        modifier = Modifier.testTag("gig_mode_${mode.key}")
                    ) {
                        Text(
                            text = mode.shortLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = draft.mode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 3. Payment Cadence & Term Weeks
            Text(
                text = "3. Payment Cadence & Term",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GigPaymentCadence.entries.forEachIndexed { index, cadence ->
                    SegmentedButton(
                        selected = draft.cadence == cadence,
                        onClick = { onDraftChange(draft.copy(cadence = cadence)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = GigPaymentCadence.entries.size
                        ),
                        modifier = Modifier.testTag("gig_cadence_${cadence.key}")
                    ) {
                        Text(cadence.label)
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GigWorkEngine.TERM_WEEK_OPTIONS.forEach { weeks ->
                    FilterChip(
                        selected = draft.termWeeks == weeks,
                        onClick = { onDraftChange(draft.copy(termWeeks = weeks)) },
                        label = { Text("$weeks wks") },
                        modifier = Modifier.testTag("gig_term_weeks_$weeks")
                    )
                }
            }

            // 4. Weekly Gig Mileage Cap & Buyout Equity Credit
            Text(
                text = "4. Weekly Gig Mileage Cap",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GigWorkEngine.WEEKLY_MILEAGE_CAPS.forEach { cap ->
                    FilterChip(
                        selected = draft.weeklyMileageCap == cap,
                        onClick = { onDraftChange(draft.copy(weeklyMileageCap = cap)) },
                        label = {
                            Text(if (cap <= 0) "Unlimited" else "$cap mi/wk")
                        },
                        modifier = Modifier.testTag("gig_mileage_cap_$cap")
                    )
                }
            }

            if (draft.mode == GigAgreementMode.RENT_TO_OWN) {
                Text(
                    text = "Buyout Equity Credit (% of rent applied toward ownership)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GigWorkEngine.EQUITY_CREDIT_OPTIONS.forEach { pct ->
                        FilterChip(
                            selected = draft.buyoutEquityCreditPercent == pct,
                            onClick = { onDraftChange(draft.copy(buyoutEquityCreditPercent = pct)) },
                            label = { Text("$pct% credit") },
                            modifier = Modifier.testTag("gig_equity_credit_$pct")
                        )
                    }
                }
            }

            // Buyout / Payoff Milestones Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (draft.mode == GigAgreementMode.RENT_TO_OWN) {
                            "Buyout Equity Milestones ($0 Down)"
                        } else {
                            "Ownership Payoff Milestones ($0 Down)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    breakdown.milestones.forEach { milestone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = milestone.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Equity ${Formatters.price(milestone.equityCreditedUsd)} · Buyout ${Formatters.price(milestone.remainingBuyoutUsd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 5. Insurance Endorsement & Driver Note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rideshare / Delivery Insurance Endorsement",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = breakdown.insuranceAdvisory,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draft.acknowledgeRideshareInsurance,
                        onCheckedChange = {
                            onDraftChange(draft.copy(acknowledgeRideshareInsurance = it))
                        },
                        modifier = Modifier.testTag("gig_insurance_ack_switch")
                    )
                }
            }

            OutlinedTextField(
                value = draft.customDriverNote,
                onValueChange = { onDraftChange(draft.copy(customDriverNote = it.take(240))) },
                label = { Text("Optional driver intro / shift schedule note for owner") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gig_driver_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPdf,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_sheet_open_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Proposal PDF")
                }

                if (!isOwner && onSendToSeller != null) {
                    Button(
                        onClick = onSendToSeller,
                        enabled = draft.acknowledgeRideshareInsurance && draft.selectedPlatforms.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("gig_sheet_send_plan_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Send Plan to Seller")
                    }
                }
            }

            Text(
                text = stringResource(R.string.gig_compliance_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun platformIcon(platform: GigPlatformType) = when (platform) {
    GigPlatformType.RIDESHARE -> Icons.Rounded.DirectionsCar
    GigPlatformType.FOOD_DELIVERY -> Icons.Rounded.Restaurant
    GigPlatformType.PACKAGE_COURIER -> Icons.Rounded.LocalShipping
}
