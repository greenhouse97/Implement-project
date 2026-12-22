package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalPostOffice
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AchExceptionDecision
import com.example.data.model.AchExceptionItem
import com.example.data.model.BillItemVisualStatus
import com.example.data.model.BillingPaymentChannel
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeaseEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.PaperMailPreferences
import com.example.data.model.PaperMailScope
import com.example.data.model.PaperMailStatus
import com.example.data.model.StatementPeriodOption
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CurrentBillAndRolloverSummaryCard(
    application: GigLeaseApplication
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val summary = remember(application) {
        GigLeaseBillingEngine.calculateBillSummary(application)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (summary.carriedShortfallUsd > 0L) AmberSecondary.copy(alpha = 0.5f)
            else CobaltPrimary.copy(alpha = 0.28f)
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_bill_summary_card")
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
                Text(
                    text = "Flexible Bill & Next Due Summary",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (summary.carriedShortfallUsd > 0L) AmberSecondaryContainer else EmeraldTertiaryContainer
                ) {
                    Text(
                        text = if (summary.carriedShortfallUsd > 0L) "Shortfall Carried" else "Current",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (summary.carriedShortfallUsd > 0L) AmberSecondaryOnContainer else EmeraldTertiaryOnContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BillMetricChip(
                    label = "Current Bill Due",
                    value = nf.format(summary.currentBillDueUsd),
                    valueTag = "gig_bill_current_due_value",
                    accent = CobaltPrimary,
                    modifier = Modifier.weight(1f)
                )
                BillMetricChip(
                    label = "Carried Shortfall",
                    value = nf.format(summary.carriedShortfallUsd),
                    valueTag = "gig_bill_carried_shortfall_value",
                    accent = if (summary.carriedShortfallUsd > 0L) AmberSecondary else EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                BillMetricChip(
                    label = "Next Due Bill",
                    value = nf.format(summary.nextDueBillUsd),
                    valueTag = "gig_bill_next_due_value",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = buildString {
                    append("${summary.nextDueDateLabel} · Base period ${nf.format(summary.basePeriodDueUsd)}")
                    if (summary.carriedShortfallUsd > 0L) {
                        append(" + ${nf.format(summary.carriedShortfallUsd)} carried balance")
                    }
                    append(" · Pay anytime in any amount below.")
                },
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (application.lastShortfallNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberSecondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = application.lastShortfallNote,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = AmberSecondaryOnContainer,
                        modifier = Modifier
                            .padding(10.dp)
                            .testTag("gig_bill_last_shortfall_note")
                    )
                }
            }
        }
    }
}

@Composable
private fun BillMetricChip(
    label: String,
    value: String,
    valueTag: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                modifier = Modifier.testTag(valueTag)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AchExceptionDecisionCard(
    application: GigLeaseApplication,
    onSaveAchDecision: (List<AchExceptionItem>, Long, String) -> Unit
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val items = application.achExceptionItems
    var selectedItemId by remember(application.effectiveId(), items) {
        mutableStateOf(items.firstOrNull()?.itemId)
    }
    val selectedItem = items.firstOrNull { it.itemId == selectedItemId } ?: items.firstOrNull()

    var pendingDecision by remember(selectedItem?.itemId, selectedItem?.decision) {
        mutableStateOf(AchExceptionDecision.fromKey(selectedItem?.decision))
    }
    var overdraftAccepted by remember(selectedItem?.itemId, selectedItem?.overdraftFeeAccepted) {
        mutableStateOf(selectedItem?.overdraftFeeAccepted ?: false)
    }
    var decisionError by remember { mutableStateOf<String?>(null) }

    var showAddFlagForm by rememberSaveable { mutableStateOf(false) }
    var newBankLabel by remember(application.effectiveId(), application.bankInstitutionLabel) {
        mutableStateOf(application.bankInstitutionLabel.ifBlank { "External Checking" })
    }
    var newLast4 by remember(application.effectiveId(), application.bankAccountLast4) {
        mutableStateOf(application.bankAccountLast4)
    }
    var newAmountText by rememberSaveable {
        mutableStateOf(application.effectivePlan().firstPeriodUsd.toString())
    }
    var addError by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_ach_exception_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = CobaltPrimary)
                    Column {
                        Text(
                            text = "ACH Return vs. Pay Cutoff",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Switch flagged item from Return to Pay before bank daily cutoff",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CobaltContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Cutoff: ${GigLeaseBillingEngine.DEFAULT_ACH_CUTOFF_LABEL}. Uses masked labels (institution + last 4 digits) only — never enter full bank account or routing numbers.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = CobaltOnContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = "No flagged ACH items yet. Log an External ACH payment with insufficient funds or record a flagged bank item below.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items.forEach { item ->
                        val isSelected = selectedItem?.itemId == item.itemId
                        val suffix = if (item.accountLast4.isNotBlank()) " ..${item.accountLast4}" else ""
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedItemId = item.itemId
                                decisionError = null
                            },
                            label = {
                                Text("${item.institutionLabel}$suffix · ${nf.format(item.amountUsd)}")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltContainer,
                                selectedLabelColor = CobaltOnContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_ach_item_${item.itemId}")
                        )
                    }
                }
            }

            if (selectedItem != null) {
                val achVisualStatus = remember(selectedItem) {
                    GigLeaseBillingEngine.resolveAchItemVisualStatus(selectedItem)
                }
                val selectedCardTint by animateColorAsState(
                    targetValue = when (achVisualStatus) {
                        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryContainer.copy(alpha = 0.28f)
                        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer.copy(alpha = 0.28f)
                        BillItemVisualStatus.PENDING_ACH_CUTOFF -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                    },
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "ach_selected_tint"
                )
                val selectedCardBorder by animateColorAsState(
                    targetValue = when (achVisualStatus) {
                        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiary.copy(alpha = 0.42f)
                        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondary.copy(alpha = 0.48f)
                        BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltPrimary.copy(alpha = 0.36f)
                    },
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "ach_selected_border"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = selectedCardTint,
                    border = BorderStroke(1.dp, selectedCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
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
                            Text(
                                text = "${selectedItem.institutionLabel}${if (selectedItem.accountLast4.isNotBlank()) " (..${selectedItem.accountLast4})" else ""} · ${nf.format(selectedItem.amountUsd)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            BillItemStatusChip(
                                status = achVisualStatus,
                                chipTag = "gig_ach_selected_status_chip",
                                textTag = "gig_ach_selected_status"
                            )
                        }
                        Text(
                            text = "${selectedItem.reasonLabel} · Cutoff: ${selectedItem.cutoffWindowLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = pendingDecision == AchExceptionDecision.RETURN,
                                onClick = {
                                    pendingDecision = AchExceptionDecision.RETURN
                                    decisionError = null
                                },
                                label = { Text("Return (Next Bill)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberSecondaryContainer,
                                    selectedLabelColor = AmberSecondaryOnContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_ach_decision_return_chip")
                            )
                            FilterChip(
                                selected = pendingDecision == AchExceptionDecision.PAY,
                                onClick = {
                                    pendingDecision = AchExceptionDecision.PAY
                                    decisionError = null
                                },
                                label = { Text("Pay (Before Cutoff)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldTertiaryContainer,
                                    selectedLabelColor = EmeraldTertiaryOnContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_ach_decision_pay_chip")
                            )
                        }

                        AnimatedVisibility(visible = pendingDecision == AchExceptionDecision.PAY) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        overdraftAccepted = !overdraftAccepted
                                        decisionError = null
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("gig_ach_overdraft_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = overdraftAccepted,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = EmeraldTertiary),
                                    modifier = Modifier.testTag("gig_ach_overdraft_checkbox")
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "I accept any associated bank overdraft fees to pay this flagged item before the bank's daily return cutoff.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (decisionError != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = decisionError ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("gig_ach_error_text")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val res = GigLeaseBillingEngine.applyAchExceptionDecision(
                                    application = application,
                                    itemId = selectedItem.itemId,
                                    newDecision = pendingDecision,
                                    acceptOverdraftFee = overdraftAccepted
                                )
                                res.onSuccess { (updatedList, updatedCarry) ->
                                    val msg = if (pendingDecision == AchExceptionDecision.PAY) {
                                        "Switched ACH item to Pay before daily cutoff (overdraft fee accepted)."
                                    } else {
                                        "ACH item kept as Return · ${nf.format(selectedItem.amountUsd)} added to next due bill."
                                    }
                                    onSaveAchDecision(updatedList, updatedCarry, msg)
                                }.onFailure { err ->
                                    decisionError = err.localizedMessage
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pendingDecision == AchExceptionDecision.PAY) EmeraldTertiary else CobaltPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("gig_ach_save_decision_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (pendingDecision == AchExceptionDecision.PAY) {
                                    "Confirm Pay Before Cutoff"
                                } else {
                                    "Save Return & Roll to Next Bill"
                                },
                                color = Color.White
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showAddFlagForm = !showAddFlagForm },
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gig_ach_toggle_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showAddFlagForm) "Hide Flagged ACH Form" else "Record Flagged Bank ACH Item",
                    color = CobaltPrimary
                )
            }

            AnimatedVisibility(
                visible = showAddFlagForm,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newBankLabel,
                        onValueChange = { newBankLabel = it.take(GigLeaseBillingEngine.MAX_INSTITUTION_CHARS) },
                        label = { Text("Bank nickname (e.g. Chase Checking)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gig_ach_institution_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newLast4,
                            onValueChange = {
                                newLast4 = it.filter(Char::isDigit).take(4)
                                addError = null
                            },
                            label = { Text("Last 4 digits") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gig_ach_last4_input")
                        )
                        OutlinedTextField(
                            value = newAmountText,
                            onValueChange = {
                                newAmountText = it.filter(Char::isDigit).take(5)
                                addError = null
                            },
                            label = { Text("Flagged USD") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gig_ach_amount_input")
                        )
                    }
                    if (addError != null) {
                        Text(
                            text = addError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            val amt = newAmountText.toLongOrNull() ?: 0L
                            val res = GigLeaseBillingEngine.addManualFlaggedAchItem(
                                application = application,
                                institutionLabel = newBankLabel,
                                accountLast4 = newLast4,
                                amountUsd = amt
                            )
                            res.onSuccess { (updatedList, updatedCarry) ->
                                selectedItemId = updatedList.firstOrNull()?.itemId
                                showAddFlagForm = false
                                onSaveAchDecision(
                                    updatedList,
                                    updatedCarry,
                                    "Flagged ACH item recorded (${nf.format(amt)}). Choose Return or Pay before cutoff."
                                )
                            }.onFailure { err ->
                                addError = err.localizedMessage
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("gig_ach_add_submit_button")
                    ) {
                        Text("Add Flagged ACH Item", color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaperMailPreferencesCard(
    application: GigLeaseApplication,
    onSavePaperMail: (PaperMailPreferences, String) -> Unit,
    onOpenPdfPreview: (PaperMailPreferences) -> Unit
) {
    val initial = remember(
        application.effectiveId(),
        application.paperMailEnabled,
        application.paperMailScope,
        application.paperMailStreet,
        application.paperMailStatus,
        application.paperMailTrackingRef
    ) {
        GigLeaseBillingEngine.defaultPaperMailPreferences(application)
    }

    var mailEnabled by remember(initial) { mutableStateOf(initial.paperMailEnabled) }
    var scope by remember(initial) { mutableStateOf(initial.scope) }
    var recipient by remember(initial) { mutableStateOf(initial.recipient) }
    var street by remember(initial) { mutableStateOf(initial.street) }
    var unit by remember(initial) { mutableStateOf(initial.unit) }
    var city by remember(initial) { mutableStateOf(initial.city) }
    var stateCode by remember(initial) { mutableStateOf(initial.stateCode) }
    var zipCode by remember(initial) { mutableStateOf(initial.zipCode) }
    var mailError by remember { mutableStateOf<String?>(null) }

    fun currentPrefs(targetStatus: PaperMailStatus = initial.status): PaperMailPreferences =
        GigLeaseBillingEngine.sanitizePaperMailPreferences(
            PaperMailPreferences(
                paperMailEnabled = mailEnabled,
                scope = scope,
                recipient = recipient,
                street = street,
                unit = unit,
                city = city,
                stateCode = stateCode,
                zipCode = zipCode,
                status = targetStatus,
                trackingRef = initial.trackingRef,
                updatedIso = GigLeasePickupPaymentEngine.todayIsoDate()
            )
        )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_paper_mail_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LocalPostOffice, contentDescription = null, tint = EmeraldTertiary)
                    Column {
                        Text(
                            text = "Paper Bills & Legal Mail",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Mailing address, status tracking & printable legal PDFs",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (initial.status == PaperMailStatus.NOT_REQUESTED) CobaltContainer else EmeraldTertiaryContainer
                ) {
                    Text(
                        text = initial.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (initial.status == PaperMailStatus.NOT_REQUESTED) CobaltOnContainer else EmeraldTertiaryOnContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("gig_paper_status_text")
                    )
                }
            }

            if (initial.trackingRef.isNotBlank()) {
                Text(
                    text = "Dispatch Ref: ${initial.trackingRef} · Updated ${initial.updatedIso.ifBlank { "today" }}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = EmeraldTertiary,
                    modifier = Modifier.testTag("gig_paper_tracking_text")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Receive USPS mailed paper copies",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = mailEnabled,
                    onCheckedChange = { mailEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldTertiary),
                    modifier = Modifier.testTag("gig_paper_mail_switch")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaperMailScope.entries.forEach { option ->
                    FilterChip(
                        selected = scope == option,
                        onClick = { scope = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldTertiaryContainer,
                            selectedLabelColor = EmeraldTertiaryOnContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gig_paper_scope_${option.key}")
                    )
                }
            }

            OutlinedTextField(
                value = recipient,
                onValueChange = {
                    recipient = it.take(80)
                    mailError = null
                },
                label = { Text("Recipient full name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gig_paper_recipient_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = street,
                    onValueChange = {
                        street = it.take(120)
                        mailError = null
                    },
                    label = { Text("Street address") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(2f)
                        .testTag("gig_paper_street_input")
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(40) },
                    label = { Text("Apt / Unit") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gig_paper_unit_input")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = {
                        city = it.take(80)
                        mailError = null
                    },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("gig_paper_city_input")
                )
                OutlinedTextField(
                    value = stateCode,
                    onValueChange = {
                        stateCode = GigLeaseEngine.normalizeStateCode(it)
                        mailError = null
                    },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("gig_paper_state_input")
                )
                OutlinedTextField(
                    value = zipCode,
                    onValueChange = {
                        zipCode = it.filter(Char::isDigit).take(5)
                        mailError = null
                    },
                    label = { Text("ZIP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("gig_paper_zip_input")
                )
            }

            if (mailError != null) {
                Text(
                    text = mailError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("gig_paper_mail_error")
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenPdfPreview(currentPrefs()) },
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_preview_pdf_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF / Print", color = CobaltPrimary)
                }
                Button(
                    onClick = {
                        val nextStatus = when {
                            !mailEnabled -> PaperMailStatus.NOT_REQUESTED
                            initial.status == PaperMailStatus.NOT_REQUESTED -> PaperMailStatus.QUEUED
                            else -> initial.status
                        }
                        val prefs = currentPrefs(nextStatus)
                        if (mailEnabled) {
                            val err = GigLeaseBillingEngine.validatePaperMailForDispatch(prefs)
                            if (err != null) {
                                mailError = err
                                return@Button
                            }
                        }
                        onSavePaperMail(
                            prefs,
                            if (mailEnabled) {
                                "Paper mail queued (${prefs.trackingRef}) for ${prefs.scope.label}."
                            } else {
                                "Paper mailing preferences saved."
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_request_button")
                ) {
                    Icon(Icons.Rounded.LocalPostOffice, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (mailEnabled) "Queue Paper Mail" else "Save Preferences",
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun BillItemStatusChip(
    status: BillItemVisualStatus,
    modifier: Modifier = Modifier,
    chipTag: String? = null,
    textTag: String? = null
) {
    val statusTransition = updateTransition(
        targetState = status,
        label = "bill_status_chip_transition"
    )
    val colorCrossfadeSpec = tween<Color>(
        durationMillis = 420,
        easing = FastOutSlowInEasing
    )

    val containerColor by statusTransition.animateColor(
        transitionSpec = { colorCrossfadeSpec },
        label = "bill_chip_bg"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryContainer
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltContainer
        }
    }
    val contentColor by statusTransition.animateColor(
        transitionSpec = { colorCrossfadeSpec },
        label = "bill_chip_fg"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryOnContainer
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryOnContainer
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltOnContainer
        }
    }
    val borderColor by statusTransition.animateColor(
        transitionSpec = { colorCrossfadeSpec },
        label = "bill_chip_border"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiary.copy(alpha = 0.5f)
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondary.copy(alpha = 0.55f)
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltPrimary.copy(alpha = 0.52f)
        }
    }

    val chipScale = remember { Animatable(1f) }
    var previousStatus by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (previousStatus != status) {
            previousStatus = status
            chipScale.snapTo(0.93f)
            chipScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val taggedModifier = if (chipTag != null) modifier.testTag(chipTag) else modifier

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = taggedModifier
            .graphicsLayer {
                scaleX = chipScale.value
                scaleY = chipScale.value
            }
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        statusTransition.AnimatedContent(
            transitionSpec = {
                val enterSlideDirection = if (targetState == BillItemVisualStatus.PAID_IN_FULL) 1 else -1
                val springMotion = spring<androidx.compose.ui.unit.IntOffset>(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                val springScale = spring<Float>(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                (fadeIn(animationSpec = tween(durationMillis = 280, delayMillis = 40, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.88f, animationSpec = springScale) +
                    slideInVertically(animationSpec = springMotion) { fullHeight ->
                        enterSlideDirection * (fullHeight / 3)
                    }) togetherWith
                    (fadeOut(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(durationMillis = 200))) using
                    SizeTransform(clip = false) { _, _ ->
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    }
            }
        ) { currentStatus ->
            val icon = when (currentStatus) {
                BillItemVisualStatus.PAID_IN_FULL -> Icons.Rounded.CheckCircle
                BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> Icons.Rounded.Schedule
                BillItemVisualStatus.PENDING_ACH_CUTOFF -> Icons.Rounded.AccountBalance
            }
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = currentStatus.label,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = currentStatus.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (textTag != null) Modifier.testTag(textTag) else Modifier
                )
            }
        }
    }
}

@Composable
fun BillHistoryItemCard(
    entry: GigLeasePaymentLog,
    achExceptionItems: List<AchExceptionItem>,
    onRequestRemove: () -> Unit
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val status = remember(entry, achExceptionItems) {
        GigLeaseBillingEngine.resolveBillItemStatus(entry, achExceptionItems)
    }
    val cardTransition = updateTransition(
        targetState = status,
        label = "bill_card_status_transition"
    )
    val cardColorSpec = tween<Color>(
        durationMillis = 420,
        easing = FastOutSlowInEasing
    )

    val cardContainerColor by cardTransition.animateColor(
        transitionSpec = { cardColorSpec },
        label = "bill_card_surface"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> MaterialTheme.colorScheme.surface
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer.copy(alpha = 0.14f)
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltContainer.copy(alpha = 0.16f)
        }
    }
    val cardBorderColor by cardTransition.animateColor(
        transitionSpec = { cardColorSpec },
        label = "bill_card_border"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiary.copy(alpha = 0.34f)
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondary.copy(alpha = 0.48f)
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltPrimary.copy(alpha = 0.48f)
        }
    }
    val headlineColor by cardTransition.animateColor(
        transitionSpec = { cardColorSpec },
        label = "bill_card_headline"
    ) { current ->
        when (current) {
            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiary
            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondary
            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltPrimary
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardContainerColor,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("gig_payment_row_${entry.paymentId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${nf.format(entry.amountUsd)} · ${entry.daysCovered} ${if (entry.daysCovered == 1) "day" else "days"}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = headlineColor
                    )
                    Spacer(Modifier.width(8.dp))
                    BillItemStatusChip(
                        status = status,
                        chipTag = "gig_bill_item_status_chip_${entry.paymentId}",
                        textTag = "gig_bill_item_status_text_${entry.paymentId}"
                    )
                }
                Text(
                    text = buildString {
                        append(entry.paidDateIso.ifBlank { "Recorded" })
                        val channelLabel = BillingPaymentChannel.fromKey(entry.paymentChannel).label
                        append(" · $channelLabel")
                        if (entry.bankRefLast4.isNotBlank()) {
                            append(" ..${entry.bankRefLast4}")
                        }
                        if (entry.shortfallRolledUsd > 0L) {
                            append(" · +${nf.format(entry.shortfallRolledUsd)} rolled")
                        }
                        if (entry.referenceNote.isNotBlank()) {
                            append(" · ${entry.referenceNote}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRequestRemove,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gig_payment_delete_${entry.paymentId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove payment log entry",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyStatementPdfCard(
    application: GigLeaseApplication,
    availablePeriods: List<StatementPeriodOption>,
    selectedPeriodKey: String,
    onSelectPeriod: (String) -> Unit,
    onOpenStatementPreview: (GigLeaseBillingStatementPacket) -> Unit
) {
    val context = LocalContext.current
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val packet = remember(application, selectedPeriodKey) {
        GigLeaseStatementPdfExporter.buildPacket(
            application = application,
            statementPeriodKey = selectedPeriodKey
        )
    }
    var downloadedBanner by remember(packet.statementCode) { mutableStateOf<String?>(null) }
    var downloadError by remember(packet.statementCode) { mutableStateOf<String?>(null) }

    val saveFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            GigLeaseStatementPdfExporter.savePdfToUri(context, uri, packet)
                .onSuccess {
                    downloadError = null
                    downloadedBanner = "Saved ${GigLeaseStatementPdfExporter.suggestedFileName(packet)}"
                    Toast.makeText(context, "Monthly statement PDF saved.", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    downloadError = "Could not save monthly statement PDF."
                }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_monthly_statement_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = CobaltPrimary)
                    Column {
                        Text(
                            text = "Monthly Statement PDF",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "All shortfall rollovers, payment history & mailing records",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CobaltContainer
                ) {
                    Text(
                        text = packet.statementPeriodLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CobaltOnContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("gig_monthly_statement_period_badge")
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availablePeriods.forEach { option ->
                    FilterChip(
                        selected = selectedPeriodKey == option.key,
                        onClick = { onSelectPeriod(option.key) },
                        label = { Text("${option.label} (${option.subtitle})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CobaltContainer,
                            selectedLabelColor = CobaltOnContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gig_monthly_period_chip_${option.key}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BillMetricChip(
                    label = "Payments (${packet.periodPaymentCount})",
                    value = nf.format(packet.periodPaidUsd),
                    valueTag = "gig_monthly_paid_value",
                    accent = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                BillMetricChip(
                    label = "Rollovers",
                    value = nf.format(packet.periodShortfallRolledUsd),
                    valueTag = "gig_monthly_rolled_value",
                    accent = if (packet.periodShortfallRolledUsd > 0L) AmberSecondary else EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                BillMetricChip(
                    label = "Mail Records",
                    value = "${packet.mailingTrackingLines.size}",
                    valueTag = "gig_monthly_mail_count_value",
                    accent = CobaltPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (downloadedBanner != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldTertiaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_monthly_statement_download_status")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(18.dp))
                        Text(
                            text = downloadedBanner ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = EmeraldTertiaryOnContainer
                        )
                    }
                }
            }

            if (downloadError != null) {
                Text(
                    text = downloadError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenStatementPreview(packet) },
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_monthly_statement_preview_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview PDF", color = CobaltPrimary)
                }
                Button(
                    onClick = {
                        val res = GigLeaseStatementPdfExporter.downloadPdfToDownloads(context, packet)
                        res.onSuccess { fileName ->
                            downloadError = null
                            downloadedBanner = "Downloaded to Downloads/LocalLemonCar/$fileName"
                            Toast.makeText(context, "Downloaded $fileName", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            if (err is UnsupportedOperationException) {
                                saveFallbackLauncher.launch(GigLeaseStatementPdfExporter.suggestedFileName(packet))
                            } else {
                                downloadError = err.localizedMessage ?: "Download failed."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_monthly_statement_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF", color = Color.White)
                }
            }
        }
    }
}

