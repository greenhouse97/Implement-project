package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.FinancingMode
import com.example.data.model.LoanLeaseCalculator
import com.example.data.model.MarketplaceConstants
import com.example.data.model.ProtectionGrade
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanLeaseCalculatorCard(
    listing: CarListing,
    selectedPaymentMethod: String,
    isOwner: Boolean,
    onAskSeller: (String) -> Unit,
    isSellerVerified: Boolean = false,
    protectionDraft: BackupProtectionDraft? = null,
    onUpdateProtectionDraft: ((BackupProtectionDraft) -> Unit)? = null,
    onOpenProtectionSheet: ((downPaymentUsd: Long, monthlyPaymentUsd: Long, termMonths: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var mode by remember(listing.id) { mutableStateOf(FinancingMode.LOAN) }
    var downPaymentPercent by remember(listing.id) {
        mutableIntStateOf(if (listing.allowZeroDepositPlan) 0 else 10)
    }
    var interestRatePercent by remember(listing.id) {
        mutableDoubleStateOf(if (listing.allowZeroDepositPlan) 0.0 else 6.5)
    }
    var termMonths by remember(listing.id) { mutableIntStateOf(36) }
    var residualPercent by remember(listing.id) { mutableIntStateOf(55) }
    var instantApprovalUnlocked by remember(listing.id) { mutableStateOf(false) }
    var showSchedulePreview by remember(listing.id) { mutableStateOf(false) }
    var showLoanComparison by remember(listing.id) { mutableStateOf(false) }
    var showLocalProtectionSheet by remember(listing.id) { mutableStateOf(false) }
    var showLocalProtectionPdf by remember(listing.id) { mutableStateOf(false) }
    var localProtectionDraft by remember(listing.id) {
        mutableStateOf(
            protectionDraft ?: BackupProtectionEngine.defaultDraftForListing(listing)
        )
    }

    val activeTermOptions = if (mode == FinancingMode.LOAN) {
        MarketplaceConstants.LOAN_TERM_MONTHS
    } else {
        MarketplaceConstants.LEASE_TERM_MONTHS
    }
    val safeTermMonths = if (termMonths in activeTermOptions) termMonths else 36

    val maxRate = if (mode == FinancingMode.LOAN) 18f else 15f
    val clampedRate = interestRatePercent.coerceIn(0.0, maxRate.toDouble())

    val estimate = remember(
        listing.price,
        mode,
        downPaymentPercent,
        clampedRate,
        safeTermMonths,
        residualPercent
    ) {
        LoanLeaseCalculator.calculate(
            vehiclePrice = listing.price,
            mode = mode,
            downPaymentPercent = downPaymentPercent,
            interestRatePercent = clampedRate,
            termMonths = safeTermMonths,
            residualPercent = residualPercent
        )
    }

    val formattedApr = remember(estimate.interestRatePercent) {
        String.format(Locale.US, "%.2f", estimate.interestRatePercent).trimEnd('0').trimEnd('.')
    }
    val formattedMf = remember(estimate.moneyFactor) {
        String.format(Locale.US, "%.5f", estimate.moneyFactor)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("payment_schedule_estimator_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.loan_lease_calculator_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Prominent Emerald Trust Pill: No Credit Check & No Work History Required
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("no_credit_no_work_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_credit_no_work_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // Seller direct private terms badge (if seller opted in)
            if (listing.allowZeroDepositPlan || listing.installmentCadences.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sellerScheduleSummary = buildString {
                        append("Seller open to direct private terms")
                        if (listing.allowZeroDepositPlan) append(" · $0 Deposit")
                        if (listing.installmentCadences.isNotEmpty()) {
                            append(" · ${listing.installmentCadences.joinToString(", ")}")
                        }
                    }
                    Text(
                        text = sellerScheduleSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Loan / Lease Segmented Switcher
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FinancingMode.entries.forEach { option ->
                        val selected = mode == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable(role = Role.Tab) {
                                    mode = option
                                    if (option == FinancingMode.LEASE) {
                                        if (termMonths !in MarketplaceConstants.LEASE_TERM_MONTHS) {
                                            termMonths = 36
                                        }
                                        if (interestRatePercent > 15.0) {
                                            interestRatePercent = 5.9
                                        }
                                    }
                                }
                                .testTag("calculator_mode_${option.name.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (option == FinancingMode.LOAN) {
                                        Icons.Rounded.DirectionsCar
                                    } else {
                                        Icons.Rounded.Schedule
                                    },
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (option == FinancingMode.LOAN) "Monthly Loan" else "Monthly Lease",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 1. Adjustable Down Payment
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Down Payment",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (downPaymentPercent == 0) {
                            "$0 (No Deposit)"
                        } else {
                            "$downPaymentPercent% · ${Formatters.price(estimate.downPaymentAmount)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("down_payment_readout")
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0 to "$0 Down", 10 to "10%", 20 to "20%", 30 to "30%").forEach { (pct, label) ->
                        FilterChip(
                            selected = downPaymentPercent == pct,
                            onClick = { downPaymentPercent = pct },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deposit_chip_$pct")
                        )
                    }
                }
                Slider(
                    value = downPaymentPercent.toFloat(),
                    onValueChange = { downPaymentPercent = it.roundToInt().coerceIn(0, 50) },
                    valueRange = 0f..50f,
                    modifier = Modifier.testTag("down_payment_slider")
                )
            }

            // 2. Adjustable Interest Rate (APR / Money Factor)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Percent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (mode == FinancingMode.LOAN) "Interest Rate (APR)" else "Lease Rate (APR / MF)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (mode == FinancingMode.LOAN) {
                            "$formattedApr% APR"
                        } else {
                            "$formattedApr% · MF $formattedMf"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("interest_rate_readout")
                    )
                }
                val ratePresets = if (mode == FinancingMode.LOAN) {
                    listOf(0.0 to "0% Split", 4.9 to "4.9%", 6.5 to "6.5%", 9.9 to "9.9%")
                } else {
                    listOf(0.0 to "0%", 3.6 to "3.6%", 5.9 to "5.9%", 7.9 to "7.9%")
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ratePresets.forEach { (presetRate, label) ->
                        FilterChip(
                            selected = abs(clampedRate - presetRate) < 0.05,
                            onClick = { interestRatePercent = presetRate },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("rate_chip_${presetRate.toString().replace('.', '_')}")
                        )
                    }
                }
                Slider(
                    value = clampedRate.toFloat(),
                    onValueChange = { raw ->
                        val quarterStep = (raw * 4f).roundToInt() / 4.0
                        interestRatePercent = quarterStep.coerceIn(0.0, maxRate.toDouble())
                    },
                    valueRange = 0f..maxRate,
                    modifier = Modifier.testTag("interest_rate_slider")
                )
            }

            // 3. Adjustable Term Length
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Term Length",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    activeTermOptions.forEach { months ->
                        FilterChip(
                            selected = safeTermMonths == months,
                            onClick = { termMonths = months },
                            label = { Text("$months mo") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("schedule_term_$months")
                        )
                    }
                }
            }

            // 4. Adjustable Residual Value % (Lease Mode Only)
            AnimatedVisibility(
                visible = mode == FinancingMode.LEASE,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lease-End Residual Value",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$residualPercent% · ${Formatters.price(estimate.residualValue)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("residual_value_readout")
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.LEASE_RESIDUAL_PRESETS.forEach { pct ->
                            FilterChip(
                                selected = residualPercent == pct,
                                onClick = { residualPercent = pct },
                                label = { Text("$pct% Residual") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("residual_chip_$pct")
                            )
                        }
                    }
                    Slider(
                        value = residualPercent.toFloat(),
                        onValueChange = { residualPercent = it.roundToInt().coerceIn(35, 75) },
                        valueRange = 35f..75f,
                        modifier = Modifier.testTag("residual_value_slider")
                    )
                }
            }

            // Hero Monthly Payment & Itemized Breakdown Panel
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (mode == FinancingMode.LOAN) "Estimated Monthly Loan" else "Estimated Monthly Lease",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${Formatters.price(estimate.monthlyPayment)} / mo",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("schedule_estimate_readout")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$safeTermMonths mo · $formattedApr% APR",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    if (mode == FinancingMode.LOAN) {
                        CalculatorBreakdownRow(
                            label = "Amount Financed",
                            value = Formatters.price(estimate.financedAmount)
                        )
                        CalculatorBreakdownRow(
                            label = "Down Payment",
                            value = if (downPaymentPercent == 0) "$0" else Formatters.price(estimate.downPaymentAmount)
                        )
                        CalculatorBreakdownRow(
                            label = "Est. Total Interest",
                            value = Formatters.price(estimate.totalInterestOrCharge)
                        )
                        CalculatorBreakdownRow(
                            label = "Est. Total Vehicle Cost",
                            value = Formatters.price(estimate.totalCost),
                            highlight = true
                        )
                    } else {
                        CalculatorBreakdownRow(
                            label = "Monthly Depreciation",
                            value = "${Formatters.price(estimate.monthlyDepreciation)} / mo"
                        )
                        CalculatorBreakdownRow(
                            label = "Monthly Rent / Finance Fee",
                            value = "${Formatters.price(estimate.monthlyFinanceCharge)} / mo"
                        )
                        CalculatorBreakdownRow(
                            label = "Lease-End Residual Buyout ($residualPercent%)",
                            value = Formatters.price(estimate.residualValue)
                        )
                        CalculatorBreakdownRow(
                            label = "Est. Total Lease Payments + Down",
                            value = Formatters.price(estimate.totalCost),
                            highlight = true
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Explicit zero-requirement confirmation rows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.loan_lease_credit_requirement),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.loan_lease_work_requirement),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // Instant Approval Trigger or Active Pre-Approval Badge
            if (!instantApprovalUnlocked) {
                FilledTonalButton(
                    onClick = { instantApprovalUnlocked = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("unlock_instant_approval_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.loan_lease_unlock_approval))
                }
            }

            AnimatedVisibility(
                visible = instantApprovalUnlocked,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("instant_approval_badge_card")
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.loan_lease_approval_active),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            ) {
                                Text(
                                    text = "INSTANT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Pre-Approved ${mode.label} Plan: ${Formatters.price(estimate.monthlyPayment)}/mo for $safeTermMonths mo (${if (downPaymentPercent == 0) "$0 down" else "${Formatters.price(estimate.downPaymentAmount)} down"} · $formattedApr% APR${if (mode == FinancingMode.LEASE) " · $residualPercent% residual" else ""})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )

                        Text(
                            text = "• Credit Check: Not Required (0 hard or soft inquiries)\n• Work History & Income Verification: Not Required",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = { showLoanComparison = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_loan_comparison_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.compare_loans_cta))
            }

            OutlinedButton(
                onClick = { showSchedulePreview = true },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("export_amortization_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.export_amortization_pdf_cta))
            }

            val activeProtectionDraft = (protectionDraft ?: localProtectionDraft).copy(
                downPaymentUsd = estimate.downPaymentAmount,
                monthlyPaymentUsd = estimate.monthlyPayment,
                termMonths = safeTermMonths
            )
            val protectionAssessment = remember(listing, isSellerVerified, activeProtectionDraft) {
                BackupProtectionEngine.assessProtection(
                    listing = listing,
                    isSellerVerified = isSellerVerified,
                    draft = activeProtectionDraft
                )
            }
            FilledTonalButton(
                onClick = {
                    if (onOpenProtectionSheet != null) {
                        onOpenProtectionSheet(
                            estimate.downPaymentAmount,
                            estimate.monthlyPayment,
                            safeTermMonths
                        )
                    } else {
                        localProtectionDraft = activeProtectionDraft
                        showLocalProtectionSheet = true
                    }
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (downPaymentPercent == 0 || protectionAssessment.grade == ProtectionGrade.FULL_SHIELD) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("calculator_backup_protection_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.backup_protection_calc_cta)} (${protectionAssessment.protectionScore}/100)",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isOwner && listing.status == "active") {
                val depositText = if (downPaymentPercent == 0) "$0 down" else "${Formatters.price(estimate.downPaymentAmount)} down"
                val leaseExtra = if (mode == FinancingMode.LEASE) " with $residualPercent% residual" else ""
                val approvalTag = if (instantApprovalUnlocked) " (Instant In-App Pre-Approval Badge active — no credit check or work history required)" else " (no credit check or work history required)"
                val prefillMessage = "Hi ${listing.sellerName}, I'd like to discuss a ${mode.label.lowercase(Locale.US)} plan for ${listing.title}: ~${Formatters.price(estimate.monthlyPayment)}/mo over $safeTermMonths mo with $depositText at $formattedApr% APR$leaseExtra via $selectedPaymentMethod$approvalTag."

                if (instantApprovalUnlocked) {
                    Button(
                        onClick = { onAskSeller(prefillMessage) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ask_payment_terms_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Send Approved ${mode.label} Plan to Seller")
                    }
                } else {
                    OutlinedButton(
                        onClick = { onAskSeller(prefillMessage) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ask_payment_terms_button")
                    ) {
                        Text("Ask Seller About ${mode.label} Plan")
                    }
                }
            }

            Text(
                text = stringResource(R.string.loan_lease_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showSchedulePreview) {
        val scheduleDocument = remember(
            listing.id,
            listing.title,
            listing.year,
            listing.vin,
            estimate,
            instantApprovalUnlocked
        ) {
            LoanLeaseCalculator.buildScheduleDocument(
                listing = listing,
                estimate = estimate,
                instantApprovalActive = instantApprovalUnlocked
            )
        }
        AmortizationSchedulePreviewDialog(
            document = scheduleDocument,
            onDismiss = { showSchedulePreview = false }
        )
    }

    if (showLoanComparison) {
        val displayTitle = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title.ifBlank { "Vehicle Listing" }
        }
        LoanComparisonDialog(
            vehicleTitle = displayTitle,
            vehiclePrice = listing.price,
            initialDownPaymentPercent = downPaymentPercent,
            initialRatePercent = clampedRate,
            initialTermMonths = safeTermMonths,
            onApplyOffer = { selectedOffer ->
                mode = FinancingMode.LOAN
                downPaymentPercent = selectedOffer.downPaymentPercent.coerceIn(0, 50)
                interestRatePercent = selectedOffer.interestRatePercent.coerceIn(0.0, 18.0)
                termMonths = selectedOffer.termMonths.coerceIn(12, 84)
                showLoanComparison = false
            },
            onDismiss = { showLoanComparison = false }
        )
    }

    if (showLocalProtectionSheet) {
        val currentDraft = (protectionDraft ?: localProtectionDraft).copy(
            downPaymentUsd = estimate.downPaymentAmount,
            monthlyPaymentUsd = estimate.monthlyPayment,
            termMonths = safeTermMonths
        )
        val assessment = remember(listing, isSellerVerified, currentDraft) {
            BackupProtectionEngine.assessProtection(listing, isSellerVerified, currentDraft)
        }
        val displayTitle = if (listing.year > 0L && !listing.title.startsWith(listing.year.toString())) {
            "${listing.year} ${listing.title}".trim()
        } else {
            listing.title.ifBlank { "Vehicle Listing" }
        }
        BackupProtectionConfiguratorSheet(
            vehicleTitle = displayTitle,
            vehiclePriceUsd = listing.price,
            hasVin = !listing.vin.isNullOrBlank(),
            isSellerVerified = isSellerVerified || listing.sellerVerified,
            draft = currentDraft,
            assessment = assessment,
            onDraftChange = { updated ->
                localProtectionDraft = updated
                onUpdateProtectionDraft?.invoke(updated)
            },
            onOpenPdf = {
                showLocalProtectionSheet = false
                showLocalProtectionPdf = true
            },
            onShareToChat = if (!isOwner && listing.status == "active") {
                {
                    showLocalProtectionSheet = false
                    onAskSeller(
                        BackupProtectionEngine.formatChatSummary(
                            vehicleTitle = displayTitle,
                            draft = currentDraft,
                            assessment = assessment
                        )
                    )
                }
            } else null,
            onDismiss = { showLocalProtectionSheet = false }
        )
    }

    if (showLocalProtectionPdf) {
        val currentDraft = (protectionDraft ?: localProtectionDraft).copy(
            downPaymentUsd = estimate.downPaymentAmount,
            monthlyPaymentUsd = estimate.monthlyPayment,
            termMonths = safeTermMonths
        )
        val assessment = remember(listing, isSellerVerified, currentDraft) {
            BackupProtectionEngine.assessProtection(listing, isSellerVerified, currentDraft)
        }
        val doc = remember(listing, isSellerVerified, currentDraft, assessment) {
            BackupProtectionEngine.buildDocument(
                listing = listing,
                isSellerVerified = isSellerVerified,
                buyerName = "Buyer",
                sellerName = listing.sellerName,
                draft = currentDraft,
                assessment = assessment
            )
        }
        BackupProtectionPdfDialog(
            document = doc,
            onDismiss = { showLocalProtectionPdf = false }
        )
    }
}

@Composable
private fun CalculatorBreakdownRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
            color = if (highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
