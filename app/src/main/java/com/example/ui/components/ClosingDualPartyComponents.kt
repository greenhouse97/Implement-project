package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClosingCoachPrompt
import com.example.data.model.ClosingPartyRole
import com.example.data.model.MilestoneConfirmationState
import com.example.data.model.NoteSignatureSnapshot
import com.example.data.model.PaymentMilestoneItem
import java.text.NumberFormat
import java.util.Locale

/**
 * Calm, role-aware next-step banner shown at the top of the Closing Room so
 * first-time private-party buyers and sellers always know whose turn it is.
 */
@Composable
fun ClosingCoachBanner(
    prompt: ClosingCoachPrompt,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (prompt.isYourTurn) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val borderColor = if (prompt.isYourTurn) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val accentColor = if (prompt.isYourTurn) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("closing_coach_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (prompt.isYourTurn) Icons.Rounded.TaskAlt else Icons.Rounded.HourglassTop,
                contentDescription = if (prompt.isYourTurn) "Your turn" else "Waiting on partner",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = prompt.headline,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = prompt.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onActionClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("closing_coach_cta_button")
            ) {
                Text(prompt.ctaLabel, maxLines = 1)
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Two-sided payment confirmation card:
 * Due -> Buyer taps "Mark Sent" (optional ref note) -> Seller taps "Confirm Received" -> Verified Paid.
 */
@Composable
fun DualPartyPaymentMilestoneCard(
    milestone: PaymentMilestoneItem,
    state: MilestoneConfirmationState,
    role: ClosingPartyRole,
    timestampLabel: String?,
    referenceNote: String?,
    onMarkSent: (refNote: String) -> Unit,
    onConfirmReceived: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    var showRefInput by rememberSaveable(milestone.id) { mutableStateOf(false) }
    var refDraft by rememberSaveable(milestone.id) { mutableStateOf(referenceNote.orEmpty()) }

    val cardBg = when (state) {
        MilestoneConfirmationState.VERIFIED_PAID -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        MilestoneConfirmationState.BUYER_SENT -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        MilestoneConfirmationState.DUE -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when (state) {
        MilestoneConfirmationState.VERIFIED_PAID -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        MilestoneConfirmationState.BUYER_SENT -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        MilestoneConfirmationState.DUE -> MaterialTheme.colorScheme.outlineVariant
    }
    val badgeColor = when (state) {
        MilestoneConfirmationState.VERIFIED_PAID -> MaterialTheme.colorScheme.primary
        MilestoneConfirmationState.BUYER_SENT -> MaterialTheme.colorScheme.tertiary
        MilestoneConfirmationState.DUE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (state) {
        MilestoneConfirmationState.VERIFIED_PAID -> Icons.Rounded.CheckCircle
        MilestoneConfirmationState.BUYER_SENT -> Icons.Rounded.Schedule
        MilestoneConfirmationState.DUE -> Icons.Rounded.TaskAlt
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_payment_item_${milestone.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = state.label,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = milestone.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (milestone.amountUsd > 0L) {
                            Text(
                                text = "\$${nf.format(milestone.amountUsd)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = milestone.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = state.shortBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (!timestampLabel.isNullOrBlank()) {
                            Text(
                                text = timestampLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!referenceNote.isNullOrBlank()) {
                        Text(
                            text = "Ref: $referenceNote",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showRefInput && state == MilestoneConfirmationState.DUE) {
                OutlinedTextField(
                    value = refDraft,
                    onValueChange = { refDraft = it.take(60) },
                    label = { Text("Optional receipt note (e.g. Check #402)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_ref_input_${milestone.id}")
                )
            }

            // Role-aware confirmation action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state) {
                    MilestoneConfirmationState.DUE -> {
                        if (role == ClosingPartyRole.BUYER || role == ClosingPartyRole.SOLO_ORGANIZER) {
                            TextButton(
                                onClick = { showRefInput = !showRefInput },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("payment_add_note_${milestone.id}")
                            ) {
                                Text(if (showRefInput) "Hide note" else "Add note")
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onMarkSent(refDraft)
                                    showRefInput = false
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("payment_mark_sent_${milestone.id}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mark Sent", maxLines = 1)
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                            FilledTonalButton(
                                onClick = onConfirmReceived,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("payment_confirm_received_${milestone.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Confirm Received", maxLines = 1)
                            }
                        }
                    }

                    MilestoneConfirmationState.BUYER_SENT -> {
                        TextButton(
                            onClick = onUndo,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("payment_undo_${milestone.id}")
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Undo", maxLines = 1)
                        }
                        Spacer(Modifier.weight(1f))
                        if (role == ClosingPartyRole.SELLER || role == ClosingPartyRole.SOLO_ORGANIZER) {
                            Button(
                                onClick = onConfirmReceived,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("payment_confirm_received_${milestone.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Confirm Received", maxLines = 1)
                            }
                        } else {
                            Text(
                                text = "Waiting on seller",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    MilestoneConfirmationState.VERIFIED_PAID -> {
                        Text(
                            text = "Locked as verified by both sides",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onUndo,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("payment_undo_${milestone.id}")
                        ) {
                            Text("Reopen", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive dual-party typed e-signature block for the Promissory Note &
 * Security Agreement. Highlights the signed-in party's own box and enforces
 * explicit ESIGN/UETA intent attestation for both Buyer (Maker) and Seller (Payee).
 */
@Composable
fun DualPartyPromissorySignatureCard(
    agreementCode: String,
    buyerName: String,
    sellerName: String,
    role: ClosingPartyRole,
    signatures: NoteSignatureSnapshot,
    onBuyerSignatureChange: (String) -> Unit,
    onBuyerAttestChange: (Boolean) -> Unit,
    onSellerSignatureChange: (String) -> Unit,
    onSellerAttestChange: (Boolean) -> Unit,
    onSendSummaryToChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (signatures.bothSigned) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("promissory_dual_signature_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(
                        imageVector = if (signatures.bothSigned) Icons.Rounded.CheckCircle else Icons.Rounded.Draw,
                        contentDescription = null,
                        tint = if (signatures.bothSigned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Promissory Note Signatures",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Note $agreementCode · ${signatures.signedCount}/2 parties signed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (signatures.bothSigned) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (signatures.bothSigned) "2/2 Signed" else "${signatures.signedCount}/2 Signed",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (signatures.bothSigned) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            PartyNoteSignatureBox(
                partyLabel = "Buyer (Maker)",
                legalName = buyerName.ifBlank { "Buyer" },
                typedSignature = signatures.buyerTypedSig,
                intentAttested = signatures.buyerIntentAttested,
                signedAt = signatures.buyerSignedAt,
                isHighlightedTurn = role == ClosingPartyRole.BUYER && !signatures.buyerSigned,
                inputTag = "note_buyer_sig_input",
                quickSignTag = "note_buyer_quick_sign",
                attestTag = "note_buyer_attest_checkbox",
                onSignatureChange = onBuyerSignatureChange,
                onAttestChange = onBuyerAttestChange
            )

            PartyNoteSignatureBox(
                partyLabel = "Seller (Payee & Title Holder)",
                legalName = sellerName.ifBlank { "Seller" },
                typedSignature = signatures.sellerTypedSig,
                intentAttested = signatures.sellerIntentAttested,
                signedAt = signatures.sellerSignedAt,
                isHighlightedTurn = role == ClosingPartyRole.SELLER && !signatures.sellerSigned,
                inputTag = "note_seller_sig_input",
                quickSignTag = "note_seller_quick_sign",
                attestTag = "note_seller_attest_checkbox",
                onSignatureChange = onSellerSignatureChange,
                onAttestChange = onSellerAttestChange
            )

            if (onSendSummaryToChat != null) {
                OutlinedButton(
                    onClick = onSendSummaryToChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("note_send_summary_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Note Summary to Chat", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PartyNoteSignatureBox(
    partyLabel: String,
    legalName: String,
    typedSignature: String,
    intentAttested: Boolean,
    signedAt: String?,
    isHighlightedTurn: Boolean,
    inputTag: String,
    quickSignTag: String,
    attestTag: String,
    onSignatureChange: (String) -> Unit,
    onAttestChange: (Boolean) -> Unit
) {
    val isComplete = typedSignature.isNotBlank() && intentAttested
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isComplete -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            isHighlightedTurn -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = if (isHighlightedTurn) 1.5.dp else 1.dp,
            color = when {
                isComplete -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                isHighlightedTurn -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = partyLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isComplete -> "Signed"
                        isHighlightedTurn -> "Your turn"
                        else -> "Pending"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isComplete || isHighlightedTurn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            OutlinedTextField(
                value = typedSignature,
                onValueChange = { onSignatureChange(it.take(80)) },
                label = { Text("Type full name to sign") },
                placeholder = { Text("/s/ $legalName") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                trailingIcon = {
                    TextButton(
                        onClick = {
                            onSignatureChange("/s/ ${legalName.take(70)}")
                            onAttestChange(true)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(quickSignTag)
                    ) {
                        Text("Sign")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(inputTag)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onAttestChange(!intentAttested) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Checkbox(
                    checked = intentAttested,
                    onCheckedChange = onAttestChange,
                    modifier = Modifier.testTag(attestTag)
                )
                Text(
                    text = "I agree this typed name is my legal e-signature for this payment agreement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isComplete && !signedAt.isNullOrBlank()) {
                Text(
                    text = "Recorded $signedAt",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Progressive-disclosure container used in Stage 4 ("Extras") to keep
 * optional checks (Co-Signer, ID Vault, Notary, Quiz) neatly tucked away
 * unless required by state rules or opened by the user.
 */
@Composable
fun ExtrasProgressiveCard(
    title: String,
    subtitle: String,
    statusLabel: String,
    isRequired: Boolean,
    isDone: Boolean,
    icon: ImageVector,
    initiallyExpanded: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(testTag) { mutableStateOf(initiallyExpanded) }
    val borderColor = when {
        isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        isRequired -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = when {
                        isDone -> MaterialTheme.colorScheme.primary
                        isRequired -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                isDone -> MaterialTheme.colorScheme.primaryContainer
                                isRequired -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = when {
                                    isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                                    isRequired -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    content()
                }
            }
        }
    }
}
