package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AffordabilityBand
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.IncomeCadenceOption
import com.example.data.model.PreAgreementScheduleSummary
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnErrorContainerLight
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive selector allowing customers to choose a responsible first due date
 * (3 to 14 days after pickup) aligned with their expected income cadence and inspect
 * the exact pre-agreement payment schedule.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlexibleFirstDueDateSection(
    schedule: PreAgreementScheduleSummary,
    selectedCadence: IncomeCadenceOption,
    nf: NumberFormat,
    onSelectCadenceAndDelay: (IncomeCadenceOption, Int) -> Unit,
    onChangeDelayDays: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "schedule_timing"
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Flexible First-Payment Timing",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Align your first due date with expected income (responsible 3–14 day limit).",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IncomeCadenceOption.entries.forEach { cadence ->
                    val isSelected = cadence == selectedCadence
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectCadenceAndDelay(cadence, cadence.recommendedDelayDays)
                        },
                        label = {
                            Text("${cadence.label} (${cadence.recommendedDelayDays}d)")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CobaltContainer,
                            selectedLabelColor = CobaltOnContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_cadence_${cadence.key.lowercase(Locale.US)}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "First recurring due date",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${schedule.firstDueDateOffsetDays} days after pickup · ${schedule.firstDueDateFormatted}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CobaltPrimary,
                        modifier = Modifier.testTag("${testTagPrefix}_selected_date_label")
                    )
                }
                Slider(
                    value = schedule.firstDueDateOffsetDays.toFloat(),
                    onValueChange = { value ->
                        onChangeDelayDays(
                            GigLeaseResponsibilityEngine.clampFirstDueDelayDays(value.roundToInt())
                        )
                    },
                    valueRange = GigLeaseResponsibilityEngine.MIN_FIRST_DUE_DELAY_DAYS.toFloat()..
                        GigLeaseResponsibilityEngine.MAX_FIRST_DUE_DELAY_DAYS.toFloat(),
                    steps = GigLeaseResponsibilityEngine.MAX_FIRST_DUE_DELAY_DAYS -
                        GigLeaseResponsibilityEngine.MIN_FIRST_DUE_DELAY_DAYS - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = CobaltPrimary,
                        activeTrackColor = CobaltPrimary
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_delay_slider")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventRepeat,
                    contentDescription = null,
                    tint = EmeraldTertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Exact Pre-Agreement Payment Schedule",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CobaltContainer.copy(alpha = 0.36f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_preview_table")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schedule.previewLines.forEachIndexed { idx, line ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = line.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = nf.format(line.amountUsd),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (line.amountUsd == 0L) EmeraldTertiary else CobaltPrimary
                                )
                            }
                            Text(
                                text = "${line.dateFormatted} · ${line.note}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < schedule.previewLines.lastIndex) {
                            HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.12f))
                        }
                    }

                    HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Full ${schedule.totalInstallmentWeeks}-wk payment total",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CobaltOnContainer
                        )
                        Text(
                            text = nf.format(schedule.totalScheduledPaymentsUsd),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CobaltPrimary,
                            modifier = Modifier.testTag("${testTagPrefix}_full_term_total")
                        )
                    }
                    Text(
                        text = "Total including refundable \$250 deposit & BG check status: ${nf.format(schedule.totalProgramCommitmentUsd)} (${schedule.plan.buyoutLabel}).",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = CobaltOnContainer
                    )
                }
            }
        }
    }
}

/**
 * Local-only manageability check + expandable late-payment & hardship support safeguards.
 * Never encourages customers to take on payments beyond what they can repay.
 */
@Composable
fun AffordabilitySafeguardCard(
    plan: GigLeasePlanType,
    weeklyIncomeText: String,
    weeklyBillsText: String,
    onWeeklyIncomeChange: (String) -> Unit,
    onWeeklyBillsChange: (String) -> Unit,
    lateFeePolicyNote: String = "No surprise compounding fees; 48-hour courtesy grace communication window.",
    modifier: Modifier = Modifier,
    testTagPrefix: String = "affordability"
) {
    var showHardshipOptions by rememberSaveable(testTagPrefix) { mutableStateOf(false) }

    val assessment = remember(plan, weeklyIncomeText, weeklyBillsText) {
        GigLeaseResponsibilityEngine.evaluateAffordability(
            plan = plan,
            weeklyNetIncomeUsd = weeklyIncomeText.toLongOrNull(),
            weeklyEssentialBillsUsd = weeklyBillsText.toLongOrNull()
        )
    }

    val (bannerBg, bannerFg, bannerBorder, bannerIcon) = when (assessment.band) {
        AffordabilityBand.NOT_ENTERED -> Quad(
            CobaltContainer.copy(alpha = 0.42f),
            CobaltOnContainer,
            CobaltPrimary.copy(alpha = 0.25f),
            Icons.Rounded.Balance
        )
        AffordabilityBand.COMFORTABLE -> Quad(
            EmeraldTertiaryContainer.copy(alpha = 0.7f),
            EmeraldTertiaryOnContainer,
            EmeraldTertiary.copy(alpha = 0.4f),
            Icons.Rounded.CheckCircle
        )
        AffordabilityBand.STRETCHED -> Quad(
            AmberSecondaryContainer.copy(alpha = 0.72f),
            AmberSecondaryOnContainer,
            AmberSecondary.copy(alpha = 0.45f),
            Icons.Rounded.WarningAmber
        )
        AffordabilityBand.HIGH_RISK -> Quad(
            ErrorContainerLight.copy(alpha = 0.85f),
            OnErrorContainerLight,
            ErrorRed.copy(alpha = 0.45f),
            Icons.Rounded.Cancel
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = EmeraldTertiary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Affordability Check & Safeguards",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Optional local-only budget check — never uploaded or used to upsell.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = weeklyIncomeText,
                    onValueChange = { onWeeklyIncomeChange(it.filter(Char::isDigit).take(5)) },
                    label = { Text("Weekly net income ($)") },
                    placeholder = { Text("1100") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_income_input")
                )
                OutlinedTextField(
                    value = weeklyBillsText,
                    onValueChange = { onWeeklyBillsChange(it.filter(Char::isDigit).take(5)) },
                    label = { Text("Essential bills/wk ($)") },
                    placeholder = { Text("350") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_bills_input")
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, bannerBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_result_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = bannerIcon,
                            contentDescription = null,
                            tint = bannerFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = assessment.headline,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = bannerFg,
                            modifier = Modifier.testTag("${testTagPrefix}_band_label")
                        )
                    }
                    Text(
                        text = assessment.guidance,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = bannerFg
                    )
                }
            }

            // Expandable Late-Payment & Hardship Support Options
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showHardshipOptions = !showHardshipOptions }
                            .testTag("${testTagPrefix}_hardship_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = null,
                                tint = CobaltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Late-Payment & Hardship Options",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = CobaltPrimary
                            )
                        }
                        AnimatedExpandChevron(
                            expanded = showHardshipOptions,
                            tint = CobaltPrimary,
                            contentDescription = "Toggle late-payment and hardship options"
                        )
                    }
                    AnimatedVisibility(
                        visible = showHardshipOptions,
                        enter = eligibilityExpandTransition(),
                        exit = eligibilityCollapseTransition()
                    ) {
                        Column(
                            modifier = Modifier.padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = lateFeePolicyNote,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            GigLeaseResponsibilityEngine.HARDSHIP_AND_LATE_OPTIONS.forEach { option ->
                                Text(
                                    text = "• $option",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Prominent disclosure panel clearly explaining Total Cost, APR/Fees, Payment Amounts
 * & Dates, Consequences of Missed Payments, and what "$0 Due Today" does—and doesn't—mean.
 */
@Composable
fun ClearOfferDisclosuresCard(
    isGeneralFinancingOverview: Boolean,
    schedule: PreAgreementScheduleSummary?,
    nf: NumberFormat,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "offer_disclosures"
) {
    var showMissedDetails by rememberSaveable(testTagPrefix) { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = AmberSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Clear Offer Disclosures",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // What "$0 due today" DOES and DOES NOT mean
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberSecondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_zero_due_today_box")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "What \"\$0 due today\" does — and doesn't — mean",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AmberSecondaryOnContainer
                    )
                    Text(
                        text = "What it DOES mean:",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldTertiary
                    )
                    GigLeaseResponsibilityEngine.ZERO_DUE_TODAY_DOES_MEAN.forEach { bullet ->
                        Text(
                            text = "✓ $bullet",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = AmberSecondaryOnContainer
                        )
                    }
                    Text(
                        text = "What it DOES NOT mean:",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ErrorRed
                    )
                    GigLeaseResponsibilityEngine.ZERO_DUE_TODAY_DOES_NOT_MEAN.forEach { bullet ->
                        Text(
                            text = "✕ $bullet",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = AmberSecondaryOnContainer
                        )
                    }
                }
            }

            // Total Cost, APR/Fees, Payment Amounts & Dates
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isGeneralFinancingOverview || schedule == null) {
                    DisclosureFactRow("Total Estimated Cost", "[TOTAL ESTIMATED COST PLACEHOLDER] (includes principal, fees & any applicable charges)")
                    DisclosureFactRow("APR / Rate Terms", "Disclosed before acceptance: [APR PLACEHOLDER]")
                    DisclosureFactRow("Applicable Fees", "[FEES PLACEHOLDER] · Late fee: [LATE FEE & GRACE PERIOD PLACEHOLDER]")
                    DisclosureFactRow("Payment Amounts & Dates", "Exact dates & amounts listed in [REPAYMENT SCHEDULE PLACEHOLDER]")
                    DisclosureFactRow("Offer Expiration", "Valid until [OFFER EXPIRATION DATE PLACEHOLDER]")
                } else {
                    DisclosureFactRow(
                        "Total Scheduled Payments",
                        "${nf.format(schedule.totalScheduledPaymentsUsd)} over ${schedule.totalInstallmentWeeks} wks (+ \$250 refundable deposit)"
                    )
                    DisclosureFactRow(
                        "APR / Program Type",
                        "0% APR — Lease-to-Own program (not a loan)"
                    )
                    DisclosureFactRow(
                        "Applicable Fees",
                        "Conditional \$40 background check (waived with qualifying gig screenshot); \$0 credit check; \$0 buyout"
                    )
                    DisclosureFactRow(
                        "Payment Amounts & Dates",
                        "${schedule.recurringCadenceLabel} starting ${schedule.firstDueDateFormatted} (${schedule.firstDueDateOffsetDays}d after pickup)"
                    )
                }
            }

            // Consequences of Missed Payments (with smooth spring toggle)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextButton(
                onClick = { showMissedDetails = !showMissedDetails },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_missed_toggle")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Consequences of Missed Payments",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ErrorRed
                    )
                    AnimatedExpandChevron(
                        expanded = showMissedDetails,
                        tint = ErrorRed,
                        contentDescription = "Toggle missed payment consequences"
                    )
                }
            }
            AnimatedVisibility(
                visible = showMissedDetails,
                enter = eligibilityExpandTransition(),
                exit = eligibilityCollapseTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    GigLeaseResponsibilityEngine.MISSED_PAYMENT_CONSEQUENCES.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DisclosureFactRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
