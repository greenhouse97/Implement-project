package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.EvaluatedLoanOffer
import com.example.data.model.LoanComparisonCalculator
import com.example.data.model.LoanComparisonOffer
import com.example.data.model.MarketplaceConstants
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanComparisonDialog(
    vehicleTitle: String,
    vehiclePrice: Long,
    initialDownPaymentPercent: Int,
    initialRatePercent: Double,
    initialTermMonths: Int,
    onApplyOffer: (LoanComparisonOffer) -> Unit,
    onDismiss: () -> Unit
) {
    var offers by remember(vehicleTitle, vehiclePrice) {
        mutableStateOf(
            LoanComparisonCalculator.defaultOffers(
                initialDownPaymentPercent = initialDownPaymentPercent,
                initialRatePercent = initialRatePercent,
                initialTermMonths = initialTermMonths
            )
        )
    }

    val summary = remember(vehiclePrice, offers) {
        LoanComparisonCalculator.evaluate(
            vehiclePrice = vehiclePrice,
            offers = offers
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_loan_comparison_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close loan comparison"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.compare_loans_modal_title),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$vehicleTitle · ${Formatters.price(vehiclePrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (offers.size < LoanComparisonCalculator.MAX_OFFERS) {
                            TextButton(
                                onClick = {
                                    val baseDown = offers.firstOrNull()?.downPaymentPercent ?: initialDownPaymentPercent
                                    val newOffer = LoanComparisonCalculator.createAdditionalOffer(
                                        existingOffers = offers,
                                        fallbackDownPaymentPercent = baseDown
                                    )
                                    offers = offers + newOffer
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_comparison_offer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("${stringResource(R.string.compare_loans_add_offer)} (${offers.size}/3)")
                            }
                        }
                    }
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("loan_comparison_dialog")
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Emerald Trust Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

                // Savings Comparison Summary Banner
                val lowestInterestEval = summary.evaluatedOffers.firstOrNull { it.isLowestInterest }
                val lowestMonthlyEval = summary.evaluatedOffers.firstOrNull { it.isLowestMonthly }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comparison_savings_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val headline = when {
                                summary.maxInterestSavingsUsd > 0L && lowestInterestEval != null -> {
                                    "${lowestInterestEval.offer.lenderName.ifBlank { "Lowest-rate plan" }} saves ${Formatters.price(summary.maxInterestSavingsUsd)} in total interest"
                                }
                                else -> "Adjust lender APRs, terms, or down payments to compare savings"
                            }
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subline = buildString {
                                if (lowestMonthlyEval != null) {
                                    append("Lowest monthly: ${lowestMonthlyEval.offer.lenderName.ifBlank { "Offer" }} at ${Formatters.price(lowestMonthlyEval.estimate.monthlyPayment)}/mo")
                                }
                                if (summary.maxMonthlySavingsUsd > 0L) {
                                    append(" (up to ${Formatters.price(summary.maxMonthlySavingsUsd)}/mo lower)")
                                }
                            }
                            if (subline.isNotBlank()) {
                                Text(
                                    text = subline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Side-by-side Columns (equal width on wide screens, smooth horizontal strip on phones)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val offerCount = summary.evaluatedOffers.size.coerceAtLeast(2)
                    val useEqualColumns = maxWidth >= if (offerCount >= 3) 760.dp else 540.dp
                    val canRemove = offers.size > LoanComparisonCalculator.MIN_OFFERS

                    if (useEqualColumns) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            summary.evaluatedOffers.forEachIndexed { idx, evaluated ->
                                LoanComparisonColumnCard(
                                    index = idx,
                                    evaluated = evaluated,
                                    canRemove = canRemove,
                                    onUpdate = { updated ->
                                        offers = offers.map { if (it.id == updated.id) updated else it }
                                    },
                                    onRemove = {
                                        if (offers.size > LoanComparisonCalculator.MIN_OFFERS) {
                                            offers = offers.filterNot { it.id == evaluated.offer.id }
                                        }
                                    },
                                    onApply = { onApplyOffer(evaluated.offer) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            summary.evaluatedOffers.forEachIndexed { idx, evaluated ->
                                LoanComparisonColumnCard(
                                    index = idx,
                                    evaluated = evaluated,
                                    canRemove = canRemove,
                                    onUpdate = { updated ->
                                        offers = offers.map { if (it.id == updated.id) updated else it }
                                    },
                                    onRemove = {
                                        if (offers.size > LoanComparisonCalculator.MIN_OFFERS) {
                                            offers = offers.filterNot { it.id == evaluated.offer.id }
                                        }
                                    },
                                    onApply = { onApplyOffer(evaluated.offer) },
                                    modifier = Modifier.width(268.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.loan_lease_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanComparisonColumnCard(
    index: Int,
    evaluated: EvaluatedLoanOffer,
    canRemove: Boolean,
    onUpdate: (LoanComparisonOffer) -> Unit,
    onRemove: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offer = evaluated.offer
    val est = evaluated.estimate
    val isWinner = evaluated.isLowestInterest || evaluated.isLowestMonthly
    val formattedApr = remember(offer.interestRatePercent) {
        String.format(Locale.US, "%.2f", offer.interestRatePercent).trimEnd('0').trimEnd('.')
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isWinner) 2.dp else 1.dp,
        border = BorderStroke(
            width = if (isWinner) 1.5.dp else 1.dp,
            color = when {
                evaluated.isLowestInterest -> MaterialTheme.colorScheme.primary
                evaluated.isLowestMonthly -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            }
        ),
        modifier = modifier.testTag("comparison_column_${offer.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Column Title & Remove Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Option ${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remove_offer_${offer.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${offer.lenderName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }

            // Winner Badges Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (evaluated.isLowestMonthly) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Best Monthly",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (evaluated.isLowestInterest) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Lowest Interest",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!evaluated.isLowestMonthly && !evaluated.isLowestInterest) {
                    Text(
                        text = "+${Formatters.price(evaluated.interestDeltaVsBest)} interest vs best",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Hero Payment & Side-by-Side Ledger Rows
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${Formatters.price(est.monthlyPayment)} / mo",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("comparison_monthly_${offer.id}")
                    )
                    Text(
                        text = if (evaluated.monthlyDeltaVsBest == 0L) {
                            "Lowest monthly outlay"
                        } else {
                            "+${Formatters.price(evaluated.monthlyDeltaVsBest)}/mo vs lowest"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (evaluated.monthlyDeltaVsBest == 0L) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    ComparisonMetricRow("Total Interest", Formatters.price(est.totalInterestOrCharge))
                    ComparisonMetricRow("Total Cost", Formatters.price(est.totalCost))
                    ComparisonMetricRow("Financed", Formatters.price(est.financedAmount))
                    ComparisonMetricRow("APR · Term", "$formattedApr% · ${offer.termMonths} mo")
                }
            }

            // Editable Lender Name
            OutlinedTextField(
                value = offer.lenderName,
                onValueChange = { onUpdate(offer.copy(lenderName = it.take(32))) },
                label = { Text("Lender / Plan Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_name_input_${offer.id}")
            )

            // Quick Lender Rate & Term Presets
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Lender Presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LoanComparisonCalculator.LENDER_PRESETS.forEach { preset ->
                        val selected = abs(offer.interestRatePercent - preset.interestRatePercent) < 0.05 &&
                            offer.termMonths == preset.termMonths
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdate(
                                    offer.copy(
                                        lenderName = preset.lenderName,
                                        interestRatePercent = preset.interestRatePercent,
                                        termMonths = preset.termMonths
                                    )
                                )
                            },
                            label = { Text(preset.label, maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("offer_preset_${offer.id}_${preset.id}")
                        )
                    }
                }
            }

            // APR Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Interest Rate (APR)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$formattedApr%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = offer.interestRatePercent.toFloat().coerceIn(0f, 18f),
                    onValueChange = { raw ->
                        val step = ((raw * 4f).roundToInt() / 4.0).coerceIn(0.0, 18.0)
                        onUpdate(offer.copy(interestRatePercent = step))
                    },
                    valueRange = 0f..18f,
                    modifier = Modifier.testTag("offer_apr_slider_${offer.id}")
                )
            }

            // Term Length Chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Term Length",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MarketplaceConstants.LOAN_TERM_MONTHS.forEach { months ->
                        FilterChip(
                            selected = offer.termMonths == months,
                            onClick = { onUpdate(offer.copy(termMonths = months)) },
                            label = { Text("${months}m") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("offer_term_${offer.id}_$months")
                        )
                    }
                }
            }

            // Down Payment % Chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Down Payment",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${offer.downPaymentPercent}% (${Formatters.price(est.downPaymentAmount)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0, 10, 20, 30).forEach { pct ->
                        FilterChip(
                            selected = offer.downPaymentPercent == pct,
                            onClick = { onUpdate(offer.copy(downPaymentPercent = pct)) },
                            label = { Text(if (pct == 0) "$0" else "$pct%") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("offer_down_${offer.id}_$pct")
                        )
                    }
                }
            }

            // Apply Back to Calculator CTA
            if (isWinner) {
                Button(
                    onClick = onApply,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("apply_offer_${offer.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.compare_loans_use_plan))
                }
            } else {
                FilledTonalButton(
                    onClick = onApply,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("apply_offer_${offer.id}")
                ) {
                    Text(stringResource(R.string.compare_loans_use_plan))
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
