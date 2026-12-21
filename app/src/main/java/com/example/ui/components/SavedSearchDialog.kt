package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LocationFilterState
import com.example.data.model.MarketplaceConstants
import com.example.ui.viewmodel.ExploreFilterState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedSearchAlertDialog(
    initialLocation: LocationFilterState,
    initialFilter: ExploreFilterState,
    onDismiss: () -> Unit,
    onSave: (
        label: String,
        locationLabel: String,
        centerLat: Double,
        centerLng: Double,
        radiusMiles: Int,
        make: String,
        model: String,
        keyword: String,
        bodyType: String,
        minPrice: Long,
        maxPrice: Long,
        maxMileage: Long,
        transmission: String,
        fuelType: String,
        drivetrain: String,
        minMpg: Int
    ) -> Unit
) {
    val keywordTokens = remember(initialFilter.keyword) {
        initialFilter.keyword.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    var selectedPresetLabel by remember { mutableStateOf(initialLocation.cityLabel) }
    var selectedLat by remember { mutableStateOf(initialLocation.latitude) }
    var selectedLng by remember { mutableStateOf(initialLocation.longitude) }
    var radiusMiles by remember { mutableIntStateOf(initialLocation.radiusMiles) }
    var makeInput by remember { mutableStateOf(keywordTokens.getOrNull(0).orEmpty()) }
    var modelInput by remember { mutableStateOf(keywordTokens.drop(1).joinToString(" ")) }
    var bodyType by remember { mutableStateOf(initialFilter.bodyType) }
    var minPrice by remember { mutableLongStateOf(initialFilter.minPrice) }
    var maxPrice by remember { mutableLongStateOf(initialFilter.maxPrice) }
    var maxMileage by remember { mutableLongStateOf(initialFilter.maxMileage) }
    var transmission by remember { mutableStateOf(initialFilter.transmission) }
    var fuelType by remember { mutableStateOf(initialFilter.fuelType) }
    var drivetrain by remember { mutableStateOf(initialFilter.drivetrain) }
    var minMpg by remember { mutableIntStateOf(initialFilter.minMpg) }

    var labelEdited by remember { mutableStateOf(false) }
    val suggestedLabel = buildString {
        val mm = listOf(makeInput.trim(), modelInput.trim()).filter { it.isNotBlank() }.joinToString(" ")
        when {
            mm.isNotBlank() -> append(mm)
            bodyType != "All" -> append(bodyType)
            else -> append("Local Cars")
        }
        append(" · ${selectedPresetLabel.substringBefore(",")} ($radiusMiles mi)")
    }
    var alertLabel by remember { mutableStateOf(suggestedLabel) }
    if (!labelEdited && alertLabel != suggestedLabel) {
        alertLabel = suggestedLabel
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Search Alert") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Save your location, make, model, price range, and vehicle specs to get notified when matching cars are listed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = alertLabel,
                    onValueChange = {
                        labelEdited = true
                        alertLabel = it.take(80)
                    },
                    label = { Text("Alert name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_search_label_input")
                )

                Text("Location", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPresetLabel == initialLocation.cityLabel,
                        onClick = {
                            selectedPresetLabel = initialLocation.cityLabel
                            selectedLat = initialLocation.latitude
                            selectedLng = initialLocation.longitude
                        },
                        label = { Text("Current (${initialLocation.cityLabel})") }
                    )
                    MarketplaceConstants.CITY_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = selectedPresetLabel == preset.label,
                            onClick = {
                                selectedPresetLabel = preset.label
                                selectedLat = preset.latitude
                                selectedLng = preset.longitude
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Text("Radius ($radiusMiles mi)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MarketplaceConstants.RADIUS_OPTIONS.forEach { miles ->
                        FilterChip(
                            selected = radiusMiles == miles,
                            onClick = { radiusMiles = miles },
                            label = { Text("$miles mi") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = makeInput,
                        onValueChange = { makeInput = it.take(40) },
                        label = { Text("Make (optional)") },
                        placeholder = { Text("Honda") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("saved_search_make_input")
                    )
                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it.take(40) },
                        label = { Text("Model (optional)") },
                        placeholder = { Text("Civic") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("saved_search_model_input")
                    )
                }

                Text("Min price", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MarketplaceConstants.MIN_PRICE_OPTIONS.forEach { minCap ->
                        FilterChip(
                            selected = minPrice == minCap,
                            onClick = {
                                minPrice = minCap
                                if (maxPrice < minCap) maxPrice = minCap.coerceAtLeast(15000L)
                            },
                            label = { Text(if (minCap == 0L) "No min" else "${Formatters.price(minCap)}+") }
                        )
                    }
                }

                Text("Max price", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MarketplaceConstants.MAX_PRICE_OPTIONS.forEach { cap ->
                        FilterChip(
                            selected = maxPrice == cap,
                            onClick = {
                                maxPrice = cap
                                if (minPrice > cap) minPrice = 0L
                            },
                            label = { Text(if (cap >= 150000L) "Any" else Formatters.price(cap)) }
                        )
                    }
                }

                Text("Body type", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceConstants.BODY_TYPES.forEach { type ->
                        FilterChip(
                            selected = bodyType == type,
                            onClick = { bodyType = type },
                            label = { Text(type) }
                        )
                    }
                }

                Text("Max mileage", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceConstants.MAX_MILEAGE_OPTIONS.forEach { miles ->
                        FilterChip(
                            selected = maxMileage == miles,
                            onClick = { maxMileage = miles },
                            label = { Text(if (miles >= 200000L) "Any" else "≤ ${miles / 1000}k") }
                        )
                    }
                }

                Text("Transmission & Drivetrain", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("All") + MarketplaceConstants.TRANSMISSIONS).forEach { trans ->
                        FilterChip(
                            selected = transmission == trans,
                            onClick = { transmission = trans },
                            label = { Text(trans) }
                        )
                    }
                    MarketplaceConstants.DRIVETRAINS.forEach { drive ->
                        FilterChip(
                            selected = drivetrain == drive,
                            onClick = { drivetrain = if (drivetrain == drive) "All" else drive },
                            label = { Text(drive) }
                        )
                    }
                }

                Text("Min Fuel Efficiency", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceConstants.MIN_MPG_OPTIONS.forEach { mpg ->
                        FilterChip(
                            selected = minMpg == mpg,
                            onClick = { minMpg = mpg },
                            label = { Text(if (mpg == 0) "Any" else "$mpg+ MPG") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combinedKeyword = listOf(makeInput.trim(), modelInput.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { initialFilter.keyword }
                    onSave(
                        alertLabel,
                        selectedPresetLabel,
                        selectedLat,
                        selectedLng,
                        radiusMiles,
                        makeInput.trim(),
                        modelInput.trim(),
                        combinedKeyword,
                        bodyType,
                        minPrice,
                        maxPrice,
                        maxMileage,
                        transmission,
                        fuelType,
                        drivetrain,
                        minMpg
                    )
                },
                modifier = Modifier.testTag("confirm_save_alert_button")
            ) {
                Text("Save Alert")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
