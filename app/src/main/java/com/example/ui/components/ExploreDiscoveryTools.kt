package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LoanLeaseCalculator
import com.example.data.model.LocationFilterState
import com.example.data.model.SellerRatingSummary
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.TrueCostCalculator
import com.example.ui.theme.BrandDeepSlate
import com.example.ui.theme.BrandEmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.ListingWithDistance
import kotlin.math.roundToInt

@Composable
fun MonthlyBudgetFilterCard(
    activeBudgetUsd: Long?,
    onApplyBudget: (monthlyBudgetUsd: Long, derivedMaxPrice: Long) -> Unit,
    onClearBudget: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var monthlyTarget by remember(activeBudgetUsd) {
        mutableFloatStateOf((activeBudgetUsd ?: 450L).coerceIn(150L, 1200L).toFloat())
    }
    var termMonths by remember { mutableIntStateOf(60) }
    var downPaymentUsd by remember { mutableLongStateOf(1500L) }

    val targetRounded = monthlyTarget.roundToInt().toLong().coerceIn(150L, 1200L)
    val derivedMaxPrice = remember(targetRounded, termMonths, downPaymentUsd) {
        LoanLeaseCalculator.maxVehiclePriceForMonthlyBudget(
            targetMonthlyUsd = targetRounded,
            downPaymentUsd = downPaymentUsd,
            interestRatePercent = 6.9,
            termMonths = termMonths
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_budget_calculator_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Monthly Budget Filter",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Est. 6.9% APR · Filters max price automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_budget_calculator_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close budget calculator"
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Target Payment",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnContainer
                        )
                        Text(
                            text = "${Formatters.price(targetRounded)}/mo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = EmeraldOnContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Derived Max Price",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnContainer
                        )
                        Text(
                            text = "Up to ${Formatters.price(derivedMaxPrice)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            Slider(
                value = monthlyTarget,
                onValueChange = { monthlyTarget = it },
                valueRange = 150f..1200f,
                modifier = Modifier.testTag("monthly_budget_slider")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Term:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(48, 60, 72).forEach { term ->
                    FilterChip(
                        selected = termMonths == term,
                        onClick = { termMonths = term },
                        label = { Text("$term mo") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("budget_term_$term")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Down:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(0L, 1500L, 3000L).forEach { down ->
                    FilterChip(
                        selected = downPaymentUsd == down,
                        onClick = { downPaymentUsd = down },
                        label = { Text(if (down == 0L) "$0 down" else Formatters.price(down)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("budget_down_$down")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeBudgetUsd != null) {
                    OutlinedButton(
                        onClick = onClearBudget,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("clear_monthly_budget_button")
                    ) {
                        Text("Clear")
                    }
                }
                Button(
                    onClick = { onApplyBudget(targetRounded, derivedMaxPrice) },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("apply_monthly_budget_button")
                ) {
                    Text("Filter ≤ ${Formatters.price(derivedMaxPrice)}")
                }
            }
        }
    }
}

@Composable
fun QuickCompareFloatingTray(
    selectedListings: List<ListingWithDistance>,
    onOpenCompare: () -> Unit,
    onClearCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedListings.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BrandDeepSlate,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_compare_floating_tray")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandEmeraldBright.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "${selectedListings.size}/3",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BrandEmeraldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedListings.joinToString(" · ") { "${it.listing.year} ${it.listing.model}" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedListings.size < 2) {
                            "Tap Compare on 1 more car"
                        } else {
                            "Ready to compare side-by-side"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenCompare,
                    enabled = selectedListings.size >= 2,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = Color.White.copy(alpha = 0.16f),
                        disabledContentColor = Color.White.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_quick_compare_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Compare")
                }

                IconButton(
                    onClick = onClearCompare,
                    modifier = Modifier.testTag("clear_compare_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear compare list",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCompareModalSheet(
    selectedListings: List<ListingWithDistance>,
    sellerRatingsMap: Map<String, SellerRatingSummary>,
    verifiedSellerIds: Set<String>,
    onRemoveListing: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var assumptions by remember { mutableStateOf(TrueCostAssumptions()) }
    val lowestPrice = remember(selectedListings) { selectedListings.minOfOrNull { it.listing.price } }
    val lowestMileage = remember(selectedListings) { selectedListings.minOfOrNull { it.listing.mileage } }
    val closestDistance = remember(selectedListings) { selectedListings.minOfOrNull { it.distanceMiles } }
    val highestMpg = remember(selectedListings) {
        selectedListings.mapNotNull { it.listing.mpgCombined }.maxOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("quick_compare_modal_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Side-by-Side Compare (${selectedListings.size}/3)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Highlighted badges mark lowest price, mileage, distance & highest MPG",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("modal_clear_compare_button")
                ) {
                    Text("Clear")
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_quick_compare_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close comparison"
                    )
                }
            }

            TrueCostAssumptionsCard(
                assumptions = assumptions,
                onAssumptionsChanged = { assumptions = it }
            )

            if (selectedListings.size < 2) {
                EmptyStateCard(
                    icon = Icons.Rounded.CompareArrows,
                    title = "Select at least 2 cars to compare",
                    subtitle = "Tap Compare on another listing card to see specs side by side.",
                    action = {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Back to Listings")
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    selectedListings.forEach { item ->
                        val car = item.listing
                        val trueCost = remember(car, assumptions) {
                            TrueCostCalculator.estimate(car, assumptions)
                        }
                        val isBestPrice = lowestPrice != null && car.price == lowestPrice
                        val isLowestMileage = lowestMileage != null && car.mileage == lowestMileage
                        val isClosest = closestDistance != null && item.distanceMiles == closestDistance
                        val isBestMpg = highestMpg != null && car.mpgCombined == highestMpg
                        val isVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId)
                        val sellerRating = sellerRatingsMap[car.sellerId]

                        Card(
                            modifier = Modifier
                                .width(228.dp)
                                .testTag("compare_column_${car.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isBestPrice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CarPhoto(
                                    imageKey = car.imageKey,
                                    photoBase64 = car.photoBase64,
                                    contentDescription = "${car.title} thumbnail",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )

                                Text(
                                    text = car.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    minLines = 2
                                )

                                CompareMetricRow(
                                    label = "Price",
                                    value = Formatters.price(car.price),
                                    highlightBadge = if (isBestPrice) "Best Price" else null
                                )
                                CompareMetricRow(
                                    label = "Est. Loan / mo",
                                    value = "~${Formatters.price(trueCost.monthlyLoanPaymentUsd)}/mo"
                                )
                                CompareMetricRow(
                                    label = "Ownership / mo",
                                    value = trueCost.monthlyOwnershipCostUsd?.let {
                                        "~${Formatters.price(it)}/mo"
                                    } ?: "Efficiency not provided"
                                )
                                CompareMetricRow(
                                    label = "Fuel / energy",
                                    value = trueCost.monthlyFuelOrEnergyUsd?.let {
                                        "~${Formatters.price(it)}/mo"
                                    } ?: "Not available"
                                )
                                CompareMetricRow(
                                    label = "Insurance / mo",
                                    value = Formatters.price(trueCost.monthlyInsuranceUsd)
                                )
                                CompareMetricRow(
                                    label = "Maintenance / mo",
                                    value = Formatters.price(trueCost.monthlyMaintenanceUsd)
                                )
                                CompareMetricRow(
                                    label = "Local title & registration",
                                    value = trueCost.localTitleAndRegistrationFeesUsd?.let {
                                        "~${Formatters.price(it)} one-time"
                                    } ?: "Location not verified"
                                )
                                CompareMetricRow(
                                    label = "First-year estimate",
                                    value = trueCost.firstYearCostUsd?.let { Formatters.price(it) }
                                        ?: "Incomplete estimate"
                                )
                                CompareMetricRow(
                                    label = "Mileage",
                                    value = Formatters.mileage(car.mileage),
                                    highlightBadge = if (isLowestMileage) "Lowest Mi" else null
                                )
                                CompareMetricRow(
                                    label = "Efficiency",
                                    value = if (car.mpgCombined != null) {
                                        val unit = if (car.fuelType.equals("Electric", true)) "MPGe" else "MPG"
                                        "${car.mpgCombined} $unit · ${car.fuelType}"
                                    } else {
                                        car.fuelType
                                    },
                                    highlightBadge = if (isBestMpg) "Best MPG" else null
                                )
                                CompareMetricRow(
                                    label = "Drivetrain",
                                    value = listOfNotNull(car.drivetrain, car.transmission).joinToString(" · ")
                                )
                                CompareMetricRow(
                                    label = "Distance",
                                    value = "${Formatters.distance(item.distanceMiles)} (${car.city})",
                                    highlightBadge = if (isClosest) "Closest" else null
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isVerified) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = "Verified seller",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = if (sellerRating != null && sellerRating.reviewCount > 0) {
                                            "${car.sellerName} · ${"%.1f".format(sellerRating.averageRating)}★"
                                        } else {
                                            car.sellerName
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { onOpenListing(car.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("compare_open_${car.id}")
                                ) {
                                    Text("Inspect")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onRemoveListing(car.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("compare_remove_${car.id}")
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TrueCostAssumptionsCard(
    assumptions: TrueCostAssumptions,
    onAssumptionsChanged: (TrueCostAssumptions) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("true_cost_assumptions_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "True-Cost Estimate",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Adjust these shared planning assumptions. Estimates are not quotes; local fees assume registration in the listing city and are included only when that city matches a supported jurisdiction.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TrueCostSlider(
                label = "Down payment",
                valueLabel = "${assumptions.downPaymentPercent}%",
                value = assumptions.downPaymentPercent.toFloat(),
                valueRange = 0f..50f,
                steps = 49,
                testTag = "true_cost_down_payment_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(downPaymentPercent = it.roundToInt()))
                }
            )
            TrueCostSlider(
                label = "Loan APR",
                valueLabel = "%.2f%%".format(assumptions.interestRatePercent),
                value = assumptions.interestRatePercent.toFloat(),
                valueRange = 0f..25f,
                steps = 99,
                testTag = "true_cost_apr_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(interestRatePercent = it.toDouble()))
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Term:", style = MaterialTheme.typography.labelMedium)
                listOf(36, 48, 60, 72, 84).forEach { months ->
                    FilterChip(
                        selected = assumptions.loanTermMonths == months,
                        onClick = {
                            onAssumptionsChanged(assumptions.copy(loanTermMonths = months))
                        },
                        label = { Text("$months mo") },
                        modifier = Modifier.testTag("true_cost_term_$months")
                    )
                }
            }
            TrueCostSlider(
                label = "Annual driving",
                valueLabel = "${assumptions.annualMiles} mi",
                value = assumptions.annualMiles.toFloat(),
                valueRange = 3_000f..40_000f,
                steps = 36,
                testTag = "true_cost_annual_miles_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(annualMiles = it.roundToInt().toLong()))
                }
            )
            TrueCostSlider(
                label = "Gas",
                valueLabel = "$%.2f/gal".format(assumptions.gasPricePerGallonUsd),
                value = assumptions.gasPricePerGallonUsd.toFloat(),
                valueRange = 1f..10f,
                steps = 35,
                testTag = "true_cost_gas_price_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(gasPricePerGallonUsd = it.toDouble()))
                }
            )
            TrueCostSlider(
                label = "Electricity",
                valueLabel = "$%.2f/kWh".format(assumptions.electricityPricePerKwhUsd),
                value = assumptions.electricityPricePerKwhUsd.toFloat(),
                valueRange = 0.05f..1f,
                steps = 18,
                testTag = "true_cost_electricity_price_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(electricityPricePerKwhUsd = it.toDouble()))
                }
            )
            TrueCostSlider(
                label = "Insurance / month",
                valueLabel = Formatters.price(assumptions.monthlyInsuranceUsd),
                value = assumptions.monthlyInsuranceUsd.toFloat(),
                valueRange = 0f..600f,
                steps = 59,
                testTag = "true_cost_insurance_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(monthlyInsuranceUsd = it.roundToInt().toLong()))
                }
            )
            TrueCostSlider(
                label = "Maintenance / month",
                valueLabel = Formatters.price(assumptions.monthlyMaintenanceUsd),
                value = assumptions.monthlyMaintenanceUsd.toFloat(),
                valueRange = 0f..600f,
                steps = 59,
                testTag = "true_cost_maintenance_slider",
                onValueChange = {
                    onAssumptionsChanged(assumptions.copy(monthlyMaintenanceUsd = it.roundToInt().toLong()))
                }
            )
        }
    }
}

@Composable
private fun TrueCostSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
        Slider(
            value = value.coerceIn(valueRange),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CompareMetricRow(
    label: String,
    value: String,
    highlightBadge: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            if (highlightBadge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EmeraldContainer
                ) {
                    Text(
                        text = highlightBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldOnContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyFilterRecoveryActions(
    exploreFilter: ExploreFilterState,
    locationFilter: LocationFilterState,
    onClearKeyword: () -> Unit,
    onResetBodyType: () -> Unit,
    onResetMaxPrice: () -> Unit,
    onResetMileage: () -> Unit,
    onToggleVerified: () -> Unit,
    onExpandRadius: () -> Unit,
    onResetAll: () -> Unit,
    onCreateListing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (exploreFilter.keyword.isNotBlank()) {
                RemovableConstraintChip(
                    label = "Clear \"${exploreFilter.keyword.trim()}\"",
                    onClick = onClearKeyword,
                    testTag = "empty_clear_keyword_chip"
                )
            }
            if (exploreFilter.bodyType != "All") {
                RemovableConstraintChip(
                    label = "Clear ${exploreFilter.bodyType}",
                    onClick = onResetBodyType,
                    testTag = "empty_clear_body_chip"
                )
            }
            if (exploreFilter.maxPrice < 150000L || exploreFilter.targetMonthlyBudgetUsd != null) {
                val label = if (exploreFilter.targetMonthlyBudgetUsd != null) {
                    "Remove ${Formatters.price(exploreFilter.targetMonthlyBudgetUsd)}/mo cap"
                } else {
                    "Remove ${Formatters.price(exploreFilter.maxPrice)} cap"
                }
                RemovableConstraintChip(
                    label = label,
                    onClick = onResetMaxPrice,
                    testTag = "empty_clear_price_chip"
                )
            }
            if (exploreFilter.maxMileage < 200000L) {
                RemovableConstraintChip(
                    label = "Remove ${exploreFilter.maxMileage / 1000}k mi limit",
                    onClick = onResetMileage,
                    testTag = "empty_clear_mileage_chip"
                )
            }
            if (exploreFilter.onlyVerifiedSellers) {
                RemovableConstraintChip(
                    label = "Include unverified sellers",
                    onClick = onToggleVerified,
                    testTag = "empty_clear_verified_chip"
                )
            }
            if (locationFilter.limitByRadius) {
                RemovableConstraintChip(
                    label = "Expand beyond ${locationFilter.radiusMiles} mi",
                    onClick = onExpandRadius,
                    testTag = "empty_expand_radius_chip"
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onResetAll,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_show_all_button")
            ) {
                Text("Show All")
            }
            Button(
                onClick = onCreateListing,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Sell a Car")
            }
        }
    }
}

@Composable
private fun RemovableConstraintChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = true,
        onClick = onClick,
        label = { Text(label) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = label,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    )
}
