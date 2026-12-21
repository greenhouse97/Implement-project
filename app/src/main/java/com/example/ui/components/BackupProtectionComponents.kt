package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.ProtectionGrade
import com.example.data.model.ScamRiskAssessment
import com.example.data.model.TitleSecurityMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupProtectionBannerCard(
    listing: CarListing?,
    draft: BackupProtectionDraft,
    assessment: ScamRiskAssessment,
    compact: Boolean,
    isOwner: Boolean,
    onConfigure: () -> Unit,
    onOpenPdf: () -> Unit,
    onShareToChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val gradeContainerColor = when (assessment.grade) {
        ProtectionGrade.FULL_SHIELD -> MaterialTheme.colorScheme.tertiaryContainer
        ProtectionGrade.STANDARD -> MaterialTheme.colorScheme.secondaryContainer
        ProtectionGrade.NEEDS_SAFEGUARDS -> MaterialTheme.colorScheme.errorContainer
    }
    val gradeContentColor = when (assessment.grade) {
        ProtectionGrade.FULL_SHIELD -> MaterialTheme.colorScheme.onTertiaryContainer
        ProtectionGrade.STANDARD -> MaterialTheme.colorScheme.onSecondaryContainer
        ProtectionGrade.NEEDS_SAFEGUARDS -> MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (compact) 0.45f else 0.52f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when (assessment.grade) {
                ProtectionGrade.FULL_SHIELD -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                ProtectionGrade.STANDARD -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                ProtectionGrade.NEEDS_SAFEGUARDS -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_protection_banner_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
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
                        imageVector = if (assessment.grade == ProtectionGrade.FULL_SHIELD) {
                            Icons.Rounded.GppGood
                        } else {
                            Icons.Rounded.Shield
                        },
                        contentDescription = null,
                        tint = if (assessment.grade == ProtectionGrade.NEEDS_SAFEGUARDS) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                        modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.backup_protection_title),
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact) {
                            Text(
                                text = stringResource(R.string.backup_protection_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = gradeContainerColor
                ) {
                    Text(
                        text = "${assessment.protectionScore}/100",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = gradeContentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProtectionChip(
                    label = assessment.grade.label,
                    container = gradeContainerColor,
                    content = gradeContentColor
                )
                ProtectionChip(
                    label = draft.titleSecurityMode.shortLabel,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                ProtectionChip(
                    label = "${draft.cureGraceDays}d Cure · ${draft.voluntaryReturnWindowDays}d Return",
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (draft.downPaymentUsd == 0L) {
                    ProtectionChip(
                        label = "$0 Down Guard",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            if (assessment.redFlags.isNotEmpty() && !compact) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = assessment.redFlags.first(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onConfigure,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("backup_protection_configure_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_protection_configure_cta))
                }

                OutlinedButton(
                    onClick = onOpenPdf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("backup_protection_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_protection_pdf_cta))
                }

                if (onShareToChat != null && !isOwner && (listing == null || listing.status == "active")) {
                    TextButton(
                        onClick = onShareToChat,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("backup_protection_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.backup_protection_share_cta))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtectionChip(
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupProtectionConfiguratorSheet(
    vehicleTitle: String,
    vehiclePriceUsd: Long,
    hasVin: Boolean,
    isSellerVerified: Boolean,
    draft: BackupProtectionDraft,
    assessment: ScamRiskAssessment,
    onDraftChange: (BackupProtectionDraft) -> Unit,
    onOpenPdf: () -> Unit,
    onShareToChat: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scoreColor = when (assessment.grade) {
        ProtectionGrade.FULL_SHIELD -> MaterialTheme.colorScheme.tertiary
        ProtectionGrade.STANDARD -> MaterialTheme.colorScheme.secondary
        ProtectionGrade.NEEDS_SAFEGUARDS -> MaterialTheme.colorScheme.error
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.backup_protection_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$vehicleTitle · ${Formatters.price(vehiclePriceUsd)} (${if (draft.downPaymentUsd == 0L) "$0 down" else "${Formatters.price(draft.downPaymentUsd)} down"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Live Anti-Scam Risk Meter
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("protection_score_card")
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
                            text = "Anti-Scam Protection Score",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${assessment.protectionScore}/100 · ${assessment.grade.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (assessment.protectionScore / 100f).coerceIn(0f, 1f) },
                        color = scoreColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = buildString {
                            append("Seller Badge: ${if (isSellerVerified) "Verified" else "Unverified"}")
                            append(" · VIN: ${if (hasVin) "17-char Verified" else "Inspect on Windshield"}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    assessment.redFlags.forEach { flag ->
                        Text(
                            text = "⚠ $flag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 2. Mutual Identity & Meetup Gates
            Text(
                text = "1. Mutual Anti-Scam Verification Gates",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            ProtectionToggleRow(
                title = "Seller Title-in-Hand & VIN Inspection",
                subtitle = "Seller presents clean physical title matching ID and dashboard VIN before signing.",
                checked = draft.requireSellerTitleAndVinCheck,
                onCheckedChange = { onDraftChange(draft.copy(requireSellerTitleAndVinCheck = it)) },
                testTag = "protection_seller_title_switch"
            )
            ProtectionToggleRow(
                title = "Buyer ID & Active Auto Insurance Check",
                subtitle = "Buyer presents valid driver's license & active liability policy at key handoff.",
                checked = draft.requireBuyerIdAndInsuranceCheck,
                onCheckedChange = { onDraftChange(draft.copy(requireBuyerIdAndInsuranceCheck = it)) },
                testTag = "protection_buyer_id_switch"
            )
            ProtectionToggleRow(
                title = "Safe Bank / Police Exchange Zone Lock",
                subtitle = "No advance wires, gift cards, or off-app P2P deposits before face-to-face verification.",
                checked = draft.requireSafeBankOrPoliceMeetup,
                onCheckedChange = { onDraftChange(draft.copy(requireSafeBankOrPoliceMeetup = it)) },
                testTag = "protection_safe_meetup_switch"
            )

            // 3. Title Security Mode
            Text(
                text = "2. Title Security & Collateral Backup",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TitleSecurityMode.entries.forEach { mode ->
                    val selected = draft.titleSecurityMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onDraftChange(draft.copy(titleSecurityMode = mode)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("protection_title_mode_${mode.key}")
                    )
                }
            }

            AnimatedVisibility(visible = draft.titleSecurityMode == TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Backup Guarantor & Neutral Reserve Buffer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = draft.guarantorName,
                            onValueChange = { onDraftChange(draft.copy(guarantorName = it.take(60))) },
                            label = { Text("Backup Guarantor / Co-Signer Name") },
                            placeholder = { Text("e.g., Jordan Lee") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("protection_guarantor_name_input")
                        )
                        OutlinedTextField(
                            value = draft.guarantorRelationship,
                            onValueChange = { onDraftChange(draft.copy(guarantorRelationship = it.take(40))) },
                            label = { Text("Relationship / Verification Note") },
                            placeholder = { Text("e.g., Family Co-Signer at Bank Meetup") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("protection_guarantor_rel_input")
                        )
                        Text(
                            text = "Mutually Held Neutral Reserve Buffer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackupProtectionEngine.RESERVE_BUFFER_OPTIONS.forEach { amount ->
                                FilterChip(
                                    selected = draft.reserveBufferUsd == amount,
                                    onClick = { onDraftChange(draft.copy(reserveBufferUsd = amount)) },
                                    label = { Text(if (amount == 0L) "$0 Buffer" else Formatters.price(amount)) },
                                    modifier = Modifier.testTag("protection_reserve_$amount")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Missed-Payment Cure Grace & Voluntary Return Window
            Text(
                text = "3. Missed-Payment Cure & Voluntary Return Window",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Missed-Payment Cure Grace Period",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackupProtectionEngine.CURE_GRACE_DAY_OPTIONS.forEach { days ->
                    FilterChip(
                        selected = draft.cureGraceDays == days,
                        onClick = { onDraftChange(draft.copy(cureGraceDays = days)) },
                        label = { Text("$days days") },
                        modifier = Modifier.testTag("protection_cure_days_$days")
                    )
                }
            }

            Text(
                text = "Voluntary Return / Early Unwind Window",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackupProtectionEngine.RETURN_WINDOW_DAY_OPTIONS.forEach { days ->
                    FilterChip(
                        selected = draft.voluntaryReturnWindowDays == days,
                        onClick = { onDraftChange(draft.copy(voluntaryReturnWindowDays = days)) },
                        label = { Text("$days days") },
                        modifier = Modifier.testTag("protection_return_days_$days")
                    )
                }
            }

            Text(
                text = "Installment Payment Cadence",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackupProtectionEngine.PAYMENT_CADENCE_OPTIONS.forEach { cadence ->
                    FilterChip(
                        selected = draft.paymentCadence == cadence,
                        onClick = { onDraftChange(draft.copy(paymentCadence = cadence)) },
                        label = { Text(cadence) },
                        modifier = Modifier.testTag("protection_cadence_$cadence")
                    )
                }
            }

            OutlinedTextField(
                value = draft.customNote,
                onValueChange = { onDraftChange(draft.copy(customNote = it.take(160))) },
                label = { Text("Custom Meetup or Return Clause Note (Optional)") },
                placeholder = { Text("e.g., Pay-later schedule signed at Chase branch") },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("protection_custom_note_input")
            )

            Text(
                text = stringResource(R.string.backup_protection_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onOpenPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("protection_sheet_preview_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Preview, Print & Save Agreement PDF")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onShareToChat != null) {
                    FilledTonalButton(
                        onClick = onShareToChat,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("protection_sheet_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_protection_share_cta))
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("protection_sheet_done_button")
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun ProtectionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
