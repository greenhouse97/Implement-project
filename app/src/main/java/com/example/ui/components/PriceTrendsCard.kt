package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.LocationFilterState
import com.example.location.GeoUtils
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class YearPricePoint(
    val year: Int,
    val averagePrice: Long,
    val minPrice: Long,
    val maxPrice: Long,
    val listingCount: Int
)

data class ModelPriceTrendSummary(
    val modelKey: String,
    val displayLabel: String,
    val points: List<YearPricePoint>,
    val overallAveragePrice: Long,
    val totalListings: Int,
    val changePercent: Int?
)

object PriceTrendsCalculator {

    fun areaListings(
        listings: List<CarListing>,
        location: LocationFilterState
    ): List<CarListing> {
        if (!location.limitByRadius) return listings
        return listings.filter { car ->
            GeoUtils.distanceMiles(
                location.latitude,
                location.longitude,
                car.latitude,
                car.longitude
            ) <= location.radiusMiles.toDouble()
        }
    }

    fun availableModels(listings: List<CarListing>): List<String> {
        return listings
            .filter { it.make.isNotBlank() && it.model.isNotBlank() }
            .groupBy { "${it.make.trim()} ${it.model.trim()}" }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<CarListing>>> { it.value.size }
                    .thenBy { it.key.lowercase(Locale.US) }
            )
            .map { it.key }
    }

    fun computeTrendForModel(
        listings: List<CarListing>,
        selectedModel: String
    ): ModelPriceTrendSummary? {
        val matching = listings.filter {
            "${it.make.trim()} ${it.model.trim()}".equals(selectedModel.trim(), ignoreCase = true)
        }
        if (matching.isEmpty()) return null

        val byYear = matching
            .groupBy { it.year.toInt() }
            .toSortedMap()
            .map { (year, cars) ->
                val prices = cars.map { it.price }
                YearPricePoint(
                    year = year,
                    averagePrice = prices.average().roundToLong(),
                    minPrice = prices.min(),
                    maxPrice = prices.max(),
                    listingCount = cars.size
                )
            }

        val overallAvg = matching.map { it.price }.average().roundToLong()
        val changePct = if (byYear.size >= 2 && byYear.first().averagePrice > 0L) {
            val first = byYear.first().averagePrice.toDouble()
            val last = byYear.last().averagePrice.toDouble()
            (((last - first) / first) * 100.0).roundToInt()
        } else {
            null
        }

        val canonicalLabel = "${matching.first().make.trim()} ${matching.first().model.trim()}"
        return ModelPriceTrendSummary(
            modelKey = selectedModel,
            displayLabel = canonicalLabel,
            points = byYear,
            overallAveragePrice = overallAvg,
            totalListings = matching.size,
            changePercent = changePct
        )
    }
}

@Composable
fun PriceTrendsCard(
    allListings: List<CarListing>,
    locationFilter: LocationFilterState,
    initialKeyword: String,
    modifier: Modifier = Modifier
) {
    val areaCars = remember(allListings, locationFilter) {
        PriceTrendsCalculator.areaListings(allListings, locationFilter)
    }
    val models = remember(areaCars) {
        PriceTrendsCalculator.availableModels(areaCars)
    }

    var expanded by remember { mutableStateOf(true) }
    var selectedModel by remember { mutableStateOf(models.firstOrNull().orEmpty()) }
    var selectedPointIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(models, initialKeyword) {
        if (models.isEmpty()) {
            selectedModel = ""
        } else {
            val kw = initialKeyword.trim()
            val keywordMatch = if (kw.length >= 2) {
                models.firstOrNull { it.contains(kw, ignoreCase = true) }
            } else null
            if (keywordMatch != null) {
                selectedModel = keywordMatch
            } else if (selectedModel !in models) {
                selectedModel = models.first()
            }
        }
    }

    val trend = remember(areaCars, selectedModel) {
        if (selectedModel.isBlank()) null
        else PriceTrendsCalculator.computeTrendForModel(areaCars, selectedModel)
    }

    LaunchedEffect(trend) {
        selectedPointIndex = (trend?.points?.lastIndex ?: 0).coerceAtLeast(0)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("price_trends_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("price_trends_toggle_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.price_trends_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (locationFilter.limitByRadius) {
                                "${locationFilter.cityLabel} (${locationFilter.radiusMiles} mi radius)"
                            } else {
                                "${stringResource(R.string.price_trends_subtitle)} · All areas"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse price trends" else "Expand price trends",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (models.isEmpty() || trend == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No active listings found in ${locationFilter.cityLabel} within ${locationFilter.radiusMiles} miles yet. Expand your search radius or switch cities to analyze model price trends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        // Model Selector Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            models.forEach { modelLabel ->
                                FilterChip(
                                    selected = selectedModel == modelLabel,
                                    onClick = { selectedModel = modelLabel },
                                    label = { Text(modelLabel) },
                                    modifier = Modifier.testTag("trend_model_chip_$modelLabel")
                                )
                            }
                        }

                        // Summary KPI Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${trend.displayLabel} Avg Price",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.price(trend.overallAveragePrice),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${trend.totalListings} local ${if (trend.totalListings == 1) "car" else "cars"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                val changePct = trend.changePercent
                                if (changePct != null) {
                                    val prefix = if (changePct > 0) "+" else ""
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "$prefix$changePct% (${trend.points.first().year}–${trend.points.last().year})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Native Compose Canvas Line & Area Chart
                        val safeIdx = selectedPointIndex.coerceIn(0, trend.points.lastIndex)
                        ModelPriceTrendChart(
                            points = trend.points,
                            selectedIndex = safeIdx,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )

                        // Interactive Year Selector Chips + Inspected Year Detail
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            trend.points.forEachIndexed { idx, pt ->
                                FilterChip(
                                    selected = idx == safeIdx,
                                    onClick = { selectedPointIndex = idx },
                                    label = { Text("${pt.year}: ${Formatters.price(pt.averagePrice)}") },
                                    modifier = Modifier.testTag("trend_year_chip_${pt.year}")
                                )
                            }
                        }

                        val inspected = trend.points[safeIdx]
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val rangeText = if (inspected.minPrice == inspected.maxPrice) {
                                Formatters.price(inspected.averagePrice)
                            } else {
                                "${Formatters.price(inspected.minPrice)} – ${Formatters.price(inspected.maxPrice)}"
                            }
                            Text(
                                text = "${inspected.year} ${trend.displayLabel}: Avg ${Formatters.price(inspected.averagePrice)} · Range $rangeText (${inspected.listingCount} ${if (inspected.listingCount == 1) "listing" else "listings"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelPriceTrendChart(
    points: List<YearPricePoint>,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val nodeSelectedColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.labelSmall

    val rawMin = points.minOf { it.averagePrice }
    val rawMax = points.maxOf { it.averagePrice }
    val minPrice = (rawMin * 0.90).roundToLong()
    val maxPrice = (rawMax * 1.10).roundToLong().coerceAtLeast(minPrice + 2000L)
    val midPrice = (minPrice + maxPrice) / 2L

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.18f)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(compactUsd(maxPrice), style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(compactUsd(midPrice), style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(compactUsd(minPrice), style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(0.82f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padH = 14.dp.toPx()
                    val padV = 12.dp.toPx()
                    val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val chartH = (size.height - padV * 2f).coerceAtLeast(1f)

                    // Horizontal dashed reference lines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = padV + chartH * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(padH, y),
                            end = Offset(padH + chartW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val priceSpan = (maxPrice - minPrice).coerceAtLeast(1L).toFloat()
                    val coords = points.mapIndexed { index, pt ->
                        val x = if (points.size == 1) {
                            padH + chartW / 2f
                        } else {
                            padH + (index.toFloat() / (points.size - 1).toFloat()) * chartW
                        }
                        val yNorm = ((pt.averagePrice - minPrice).toFloat() / priceSpan).coerceIn(0f, 1f)
                        val y = padV + chartH * (1f - yNorm)
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val curr = coords[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, padV + chartH)
                            lineTo(coords.first().x, padV + chartH)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                startY = padV,
                                endY = padV + chartH
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    coords.forEachIndexed { idx, offset ->
                        val isSelected = idx == selectedIndex
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = if (isSelected) nodeSelectedColor else lineColor,
                            radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
                            center = offset
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // X-axis year labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 8.dp),
            horizontalArrangement = if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.year.toString(),
                    style = labelStyle,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == selectedIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun compactUsd(amount: Long): String {
    return if (amount >= 1000L) {
        val k = amount / 1000.0
        if (k % 1.0 == 0.0) "$${k.toInt()}k" else "$${String.format(Locale.US, "%.1f", k)}k"
    } else {
        "$$amount"
    }
}
