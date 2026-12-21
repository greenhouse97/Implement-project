package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarSortOption
import com.example.data.model.MarketplaceConstants
import com.example.ui.viewmodel.ExploreFilterState
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreFilterSidebar(
    filter: ExploreFilterState,
    matchingCount: Int,
    onUpdateSort: (CarSortOption) -> Unit,
    onUpdateMinPrice: (Long) -> Unit,
    onUpdateMaxPrice: (Long) -> Unit,
    onUpdateMaxMileage: (Long) -> Unit,
    onUpdateTransmission: (String) -> Unit,
    onUpdateMinMpg: (Int) -> Unit,
    onUpdateDrivetrain: (String) -> Unit,
    onUpdateFuelType: (String) -> Unit,
    onUpdateColor: (String) -> Unit,
    onUpdatePaymentMethod: (String) -> Unit,
    onToggleVerifiedSellers: (() -> Unit)? = null,
    onResetAll: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxHeight()
            .testTag("filter_sidebar")
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Sidebar Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.filter_sidebar_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$matchingCount matching",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onResetAll,
                        modifier = Modifier.testTag("reset_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                    if (onClose != null) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_filter_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close filter sidebar"
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Mileage Filter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.filter_mileage),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (filter.maxMileage >= 200000L) "Any" else "≤ ${Formatters.mileage(filter.maxMileage)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = filter.maxMileage.coerceIn(10000L, 200000L).toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5000f).roundToLong() * 5000L).coerceIn(10000L, 200000L)
                            onUpdateMaxMileage(snapped)
                        },
                        valueRange = 10000f..200000f,
                        modifier = Modifier.testTag("sidebar_mileage_slider")
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.MAX_MILEAGE_OPTIONS.forEach { miles ->
                            FilterChip(
                                selected = filter.maxMileage == miles,
                                onClick = { onUpdateMaxMileage(miles) },
                                label = {
                                    Text(if (miles >= 200000L) "Any" else "≤ ${miles / 1000}k mi")
                                },
                                modifier = Modifier.testTag("filter_mileage_chip_$miles")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 2. Transmission Type
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_transmission),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("All") + MarketplaceConstants.TRANSMISSIONS).forEach { trans ->
                            FilterChip(
                                selected = filter.transmission == trans,
                                onClick = { onUpdateTransmission(trans) },
                                label = { Text(trans) },
                                modifier = Modifier.testTag("filter_transmission_chip_$trans")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 3. Fuel Efficiency (MPG / MPGe)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_fuel_efficiency),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.MIN_MPG_OPTIONS.forEach { minMpg ->
                            val label = when (minMpg) {
                                0 -> "Any"
                                90 -> "90+ MPGe (EV)"
                                else -> "$minMpg+ MPG"
                            }
                            FilterChip(
                                selected = filter.minMpg == minMpg,
                                onClick = { onUpdateMinMpg(minMpg) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("filter_mpg_chip_$minMpg")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 4. Drivetrain
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_drivetrain),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("All") + MarketplaceConstants.DRIVETRAINS).forEach { drive ->
                            FilterChip(
                                selected = filter.drivetrain == drive,
                                onClick = { onUpdateDrivetrain(drive) },
                                label = { Text(drive) },
                                modifier = Modifier.testTag("filter_drivetrain_chip_$drive")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 5. Fuel Type
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_fuel_type),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("All") + MarketplaceConstants.FUEL_TYPES).forEach { fuel ->
                            FilterChip(
                                selected = filter.fuelType == fuel,
                                onClick = { onUpdateFuelType(fuel) },
                                label = { Text(fuel) },
                                modifier = Modifier.testTag("filter_fuel_chip_$fuel")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 6. Price Range
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_price_range),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Minimum price",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.MIN_PRICE_OPTIONS.forEach { minCap ->
                            FilterChip(
                                selected = filter.minPrice == minCap,
                                onClick = { onUpdateMinPrice(minCap) },
                                label = {
                                    Text(if (minCap == 0L) "No min" else "${Formatters.price(minCap)}+")
                                },
                                modifier = Modifier.testTag("filter_min_price_chip_$minCap")
                            )
                        }
                    }
                    Text(
                        text = "Maximum price",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MarketplaceConstants.MAX_PRICE_OPTIONS.forEach { maxCap ->
                            FilterChip(
                                selected = filter.maxPrice == maxCap,
                                onClick = { onUpdateMaxPrice(maxCap) },
                                label = {
                                    Text(if (maxCap >= 150000L) "Any" else Formatters.price(maxCap))
                                },
                                modifier = Modifier.testTag("filter_max_price_chip_$maxCap")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 7. Sort Order
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Sort results", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CarSortOption.entries.forEach { option ->
                            FilterChip(
                                selected = filter.sortOption == option,
                                onClick = { onUpdateSort(option) },
                                label = { Text(option.label) }
                            )
                        }
                    }
                    if (onToggleVerifiedSellers != null) {
                        Spacer(Modifier.height(4.dp))
                        FilterChip(
                            selected = filter.onlyVerifiedSellers,
                            onClick = onToggleVerifiedSellers,
                            label = { Text("Verified Sellers Only") },
                            modifier = Modifier.testTag("filter_verified_sellers_chip")
                        )
                    }
                }

                HorizontalDivider()

                // 8. Exterior Color
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.filter_color),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("All") + MarketplaceConstants.EXTERIOR_COLORS).forEach { colorOption ->
                            FilterChip(
                                selected = filter.color == colorOption,
                                onClick = { onUpdateColor(colorOption) },
                                leadingIcon = if (colorOption != "All") {
                                    { SidebarColorSwatchDot(colorOption) }
                                } else null,
                                label = { Text(colorOption) },
                                modifier = Modifier.testTag("filter_color_chip_$colorOption")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 9. Payment Method
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Accepted payment method", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("All") + MarketplaceConstants.PAYMENT_METHODS).forEach { method ->
                            FilterChip(
                                selected = filter.paymentMethod == method,
                                onClick = { onUpdatePaymentMethod(method) },
                                label = { Text(method) },
                                modifier = Modifier.testTag("filter_payment_chip_$method")
                            )
                        }
                    }
                }
            }

            if (onClose != null) {
                HorizontalDivider()
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(48.dp)
                        .testTag("apply_sidebar_filters_button")
                ) {
                    Text("Show $matchingCount Matching Cars")
                }
            }
        }
    }
}

@Composable
fun SidebarColorSwatchDot(colorName: String) {
    val swatch = when (colorName) {
        "Black" -> Color.Black
        "White" -> Color.White
        "Silver" -> Color.LightGray
        "Gray" -> Color.Gray
        "Blue" -> Color.Blue
        "Red" -> Color.Red
        "Green" -> Color.hsl(130f, 0.55f, 0.35f)
        else -> MaterialTheme.colorScheme.tertiary
    }
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(swatch)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
    )
}
