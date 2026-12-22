package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BuyerRegistrationLocation
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.TrueCostCompareEngine
import com.example.data.model.TrueCostLineItem
import com.example.data.model.TrueCostValueSource
import com.example.data.model.TrueCostVehicleBreakdown
import com.example.data.model.UiState
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.SlateOnContainer
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.TrueCostSaveState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrueCostCompareSection(
    selectedListings: List<ListingWithDistance>,
    assumptions: TrueCostAssumptions,
    onAssumptionsChange: (TrueCostAssumptions) -> Unit,
    onResetAssumptions: () -> Unit,
    onRemoveListing: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onAddCarClick: (() -> Unit)? = null,
    savedPrefsState: UiState<TrueCostAssumptions?>? = null,
    saveState: TrueCostSaveState = TrueCostSaveState.Idle,
    hydratedRevision: Int = 0,
    onSaveAssumptions: ((TrueCostAssumptions) -> Unit)? = null,
    onRetryLoadPrefs: (() -> Unit)? = null,
    onClearSaveState: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val summary = remember(selectedListings, assumptions) {
        TrueCostCompareEngine.compare(
            listings = selectedListings.map { it.listing },
            assumptions = assumptions
        )
    }
    val hasElectric = remember(summary) { summary.breakdowns.any { it.isElectric } }
    val hasNonElectric = remember(summary) { summary.breakdowns.any { !it.isElectric } }
    val anyMissing = remember(summary) {
        summary.breakdowns.any { it.isPartialEstimate || !it.isFirstYearTotalAvailable }
    }

    val selectedStateRule = remember(assumptions.registrationLocation.stateCode) {
        val code = assumptions.registrationLocation.stateCode.trim()
        if (code.isEmpty()) {
            null
        } else {
            JurisdictionRegistrationEngine.SUPPORTED_STATES.firstOrNull {
                it.stateCode.equals(code, ignoreCase = true)
            }
        }
    }
    val selectedCountyRule = remember(selectedStateRule, assumptions.registrationLocation.countyName) {
        val name = assumptions.registrationLocation.countyName.trim()
        if (selectedStateRule == null || name.isEmpty()) {
            null
        } else {
            selectedStateRule.counties.firstOrNull {
                it.countyName.equals(name, ignoreCase = true)
            }
        }
    }
    val selectedCityRule = remember(selectedCountyRule, assumptions.registrationLocation.cityName) {
        val name = assumptions.registrationLocation.cityName.trim()
        if (selectedCountyRule == null || name.isEmpty()) {
            null
        } else {
            selectedCountyRule.cities.firstOrNull {
                it.cityName.equals(name, ignoreCase = true)
            }
        }
    }

    var assumptionsExpanded by remember { mutableStateOf(true) }
    var showStatePicker by remember { mutableStateOf(false) }
    var showCountyPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }

    // Raw text buffers so typing decimals or clearing fields never fights the cursor.
    var downPaymentText by remember { mutableStateOf(assumptions.downPaymentUsd.toString()) }
    var aprText by remember { mutableStateOf(formatInputNumber(assumptions.aprPercent)) }
    var annualMilesText by remember { mutableStateOf(assumptions.annualMiles.toString()) }
    var fuelPriceText by remember {
        mutableStateOf(assumptions.fuelPricePerGallon?.let { String.format(Locale.US, "%.2f", it) }.orEmpty())
    }
    var kwhPriceText by remember {
        mutableStateOf(assumptions.electricityPricePerKwh?.let { String.format(Locale.US, "%.2f", it) }.orEmpty())
    }
    var insuranceText by remember {
        mutableStateOf(assumptions.monthlyInsuranceUsd?.let { formatInputNumber(it) }.orEmpty())
    }
    var maintenanceText by remember {
        mutableStateOf(assumptions.monthlyMaintenanceUsd?.let { formatInputNumber(it) }.orEmpty())
    }
    var efficiencyTexts by remember {
        mutableStateOf(
            assumptions.efficiencyOverrides.mapValues { formatInputNumber(it.value) }
        )
    }

    // Re-sync text buffers only when saved preferences hydrate or an explicit reset occurs.
    LaunchedEffect(hydratedRevision) {
        if (hydratedRevision > 0) {
            downPaymentText = assumptions.downPaymentUsd.toString()
            aprText = formatInputNumber(assumptions.aprPercent)
            annualMilesText = assumptions.annualMiles.toString()
            fuelPriceText = assumptions.fuelPricePerGallon?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
            kwhPriceText = assumptions.electricityPricePerKwh?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
            insuranceText = assumptions.monthlyInsuranceUsd?.let { formatInputNumber(it) }.orEmpty()
            maintenanceText = assumptions.monthlyMaintenanceUsd?.let { formatInputNumber(it) }.orEmpty()
            efficiencyTexts = assumptions.efficiencyOverrides.mapValues { formatInputNumber(it.value) }
        }
    }

    val savedPrefs = (savedPrefsState as? UiState.Success)?.data
    val hasUnsavedChanges = remember(assumptions, savedPrefs) {
        savedPrefs != null && !assumptions.isSamePersistedValues(savedPrefs)
    }

    fun updateAssumptions(updated: TrueCostAssumptions) {
        if (saveState is TrueCostSaveState.Saved || saveState is TrueCostSaveState.Error) {
            onClearSaveState?.invoke()
        }
        onAssumptionsChange(updated)
    }

    fun resetAllInputs() {
        val defaults = TrueCostAssumptions.defaults()
        downPaymentText = defaults.downPaymentUsd.toString()
        aprText = formatInputNumber(defaults.aprPercent)
        annualMilesText = defaults.annualMiles.toString()
        fuelPriceText = defaults.fuelPricePerGallon?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
        kwhPriceText = defaults.electricityPricePerKwh?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
        insuranceText = ""
        maintenanceText = ""
        efficiencyTexts = emptyMap()
        onResetAssumptions()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("true_cost_compare_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Estimates disclaimer banner
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = AmberSecondaryContainer,
            border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("true_cost_disclaimer_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = AmberSecondaryOnContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Text(
                    text = stringResource(R.string.true_cost_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberSecondaryOnContainer
                )
            }
        }

        // Editable Personal Assumptions + Buyer Registration Destination Card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("true_cost_assumptions_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.true_cost_assumptions_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (anyMissing) {
                                    "Complete inputs & destination for full totals"
                                } else {
                                    "All 5 categories populated"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(
                        onClick = { resetAllInputs() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("true_cost_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.true_cost_reset_assumptions))
                    }

                    TextButton(
                        onClick = { assumptionsExpanded = !assumptionsExpanded },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("true_cost_toggle_assumptions_button")
                    ) {
                        Icon(
                            imageVector = if (assumptionsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (assumptionsExpanded) {
                                stringResource(R.string.true_cost_hide_assumptions)
                            } else {
                                stringResource(R.string.true_cost_edit_assumptions)
                            }
                        )
                    }
                }

                // Active assumptions summary strip (always visible even when collapsed)
                val destSummary = assumptions.registrationLocation.formattedLabel()
                    .ifBlank { stringResource(R.string.true_cost_location_not_set) }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("true_cost_active_assumptions_summary")
                ) {
                    Text(
                        text = buildString {
                            append("Down: ${Formatters.price(assumptions.downPaymentUsd)}")
                            append(" · ${assumptions.loanTermMonths} mo @ ${formatInputNumber(assumptions.aprPercent)}%")
                            append(" · ${Formatters.mileage(assumptions.annualMiles)}/yr")
                            assumptions.fuelPricePerGallon?.let {
                                append(" · ${String.format(Locale.US, "$%.2f/gal", it)}")
                            }
                            if (hasElectric) {
                                assumptions.electricityPricePerKwh?.let {
                                    append(" · ${String.format(Locale.US, "$%.2f/kWh", it)}")
                                }
                            }
                            append(" · Dest: $destSummary")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Saved preferences load status banner (never hides loading or errors)
                SavedPreferencesStatusBanner(
                    savedPrefsState = savedPrefsState,
                    hasUnsavedChanges = hasUnsavedChanges,
                    onRetryLoadPrefs = onRetryLoadPrefs
                )

                // Save state feedback (Saving / Saved / Error)
                SaveAssumptionsFeedbackBanner(saveState = saveState)

                if (assumptionsExpanded) {
                    // Buyer Registration Destination section
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (summary.locationResolved) {
                            CobaltContainer.copy(alpha = 0.45f)
                        } else {
                            AmberSecondaryContainer.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (summary.locationResolved) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            } else {
                                AmberSecondary.copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("true_cost_location_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.true_cost_location_title),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (summary.locationResolved) {
                                            CobaltOnContainer
                                        } else {
                                            AmberSecondaryOnContainer
                                        }
                                    )
                                    Text(
                                        text = stringResource(R.string.true_cost_location_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (summary.locationResolved) {
                                            CobaltOnContainer.copy(alpha = 0.85f)
                                        } else {
                                            AmberSecondaryOnContainer.copy(alpha = 0.9f)
                                        }
                                    )
                                }
                                if (!assumptions.registrationLocation.isBlank) {
                                    TextButton(
                                        onClick = {
                                            updateAssumptions(
                                                assumptions.copy(
                                                    registrationLocation = BuyerRegistrationLocation()
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("true_cost_clear_location_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear")
                                    }
                                }
                            }

                            // State picker trigger
                            OutlinedButton(
                                onClick = { showStatePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("true_cost_state_picker_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = selectedStateRule?.let {
                                        "State: ${it.stateCode} · ${it.stateName}"
                                    } ?: assumptions.registrationLocation.stateCode.takeIf { it.isNotBlank() }?.let {
                                        "State: $it (unsupported)"
                                    } ?: stringResource(R.string.true_cost_select_state),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // County & City picker triggers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showCountyPicker = true },
                                    enabled = selectedStateRule != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("true_cost_county_picker_button"),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = selectedCountyRule?.countyName
                                            ?: assumptions.registrationLocation.countyName.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.true_cost_select_county),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showCityPicker = true },
                                    enabled = selectedCountyRule != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("true_cost_city_picker_button"),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationCity,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = selectedCityRule?.cityName
                                            ?: assumptions.registrationLocation.cityName.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.true_cost_select_city),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            summary.locationStatusMessage?.let { statusMsg ->
                                Text(
                                    text = "$statusMsg Title/reg fees and first-year totals are marked Unavailable until complete.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = AmberSecondaryOnContainer,
                                    modifier = Modifier.testTag("true_cost_location_status_message")
                                )
                            }
                        }
                    }

                    // Financing & Driving Inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = downPaymentText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() }.take(7)
                                downPaymentText = cleaned
                                updateAssumptions(
                                    assumptions.copy(downPaymentUsd = cleaned.toLongOrNull() ?: 0L)
                                )
                            },
                            label = { Text("Down payment ($)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("true_cost_down_payment_input")
                        )
                        OutlinedTextField(
                            value = aprText,
                            onValueChange = { raw ->
                                val cleaned = filterDecimal(raw, 5)
                                aprText = cleaned
                                val parsed = cleaned.toDoubleOrNull()
                                if (parsed != null) {
                                    updateAssumptions(
                                        assumptions.copy(aprPercent = parsed.coerceIn(0.0, 25.0))
                                    )
                                } else if (cleaned.isEmpty()) {
                                    updateAssumptions(assumptions.copy(aprPercent = 0.0))
                                }
                            },
                            label = { Text("APR (%)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("true_cost_apr_input")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Loan term (months)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrueCostAssumptions.LOAN_TERM_OPTIONS.forEach { term ->
                                FilterChip(
                                    selected = assumptions.loanTermMonths == term,
                                    onClick = {
                                        updateAssumptions(assumptions.copy(loanTermMonths = term))
                                    },
                                    label = { Text("$term mo") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("true_cost_term_$term")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = annualMilesText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() }.take(6)
                                annualMilesText = cleaned
                                updateAssumptions(
                                    assumptions.copy(annualMiles = cleaned.toLongOrNull() ?: 0L)
                                )
                            },
                            label = { Text("Annual miles") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("true_cost_annual_miles_input")
                        )
                        if (hasNonElectric || !hasElectric) {
                            OutlinedTextField(
                                value = fuelPriceText,
                                onValueChange = { raw ->
                                    val cleaned = filterDecimal(raw, 5)
                                    fuelPriceText = cleaned
                                    updateAssumptions(
                                        assumptions.copy(fuelPricePerGallon = cleaned.toDoubleOrNull())
                                    )
                                },
                                label = { Text("Fuel ($/gal)") },
                                placeholder = { Text(TrueCostCompareEngine.NOT_PROVIDED_LABEL) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("true_cost_fuel_price_input")
                            )
                        }
                    }

                    if (hasElectric) {
                        OutlinedTextField(
                            value = kwhPriceText,
                            onValueChange = { raw ->
                                val cleaned = filterDecimal(raw, 5)
                                kwhPriceText = cleaned
                                updateAssumptions(
                                    assumptions.copy(electricityPricePerKwh = cleaned.toDoubleOrNull())
                                )
                            },
                            label = { Text("Electricity ($/kWh)") },
                            placeholder = { Text(TrueCostCompareEngine.NOT_PROVIDED_LABEL) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("true_cost_kwh_price_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = insuranceText,
                            onValueChange = { raw ->
                                val cleaned = filterDecimal(raw, 6)
                                insuranceText = cleaned
                                updateAssumptions(
                                    assumptions.copy(monthlyInsuranceUsd = cleaned.toDoubleOrNull())
                                )
                            },
                            label = { Text("Insurance ($/mo)") },
                            placeholder = { Text(TrueCostCompareEngine.NOT_PROVIDED_LABEL) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("true_cost_insurance_input")
                        )
                        OutlinedTextField(
                            value = maintenanceText,
                            onValueChange = { raw ->
                                val cleaned = filterDecimal(raw, 6)
                                maintenanceText = cleaned
                                updateAssumptions(
                                    assumptions.copy(monthlyMaintenanceUsd = cleaned.toDoubleOrNull())
                                )
                            },
                            label = { Text("Maintenance ($/mo)") },
                            placeholder = { Text(TrueCostCompareEngine.NOT_PROVIDED_LABEL) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("true_cost_maintenance_input")
                        )
                    }

                    if (onSaveAssumptions != null) {
                        val isSaving = saveState is TrueCostSaveState.Saving
                        Button(
                            onClick = { onSaveAssumptions(assumptions) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("true_cost_save_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.true_cost_saving_assumptions))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.true_cost_save_assumptions))
                            }
                        }
                    }
                }
            }
        }

        // Source Legend row clarifying user-entered vs jurisdiction-derived values
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("true_cost_source_legend"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SourceBadgeChip(source = TrueCostValueSource.USER_ENTERED)
            SourceBadgeChip(source = TrueCostValueSource.LISTING_AND_USER)
            SourceBadgeChip(source = TrueCostValueSource.JURISDICTION_DERIVED)
        }

        if (anyMissing) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = SlateContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("true_cost_missing_notice_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = SlateOnContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.true_cost_missing_notice),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateOnContainer
                    )
                }
            }
        }

        // Horizontally scrollable vehicle cost comparison columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            summary.breakdowns.forEach { breakdown ->
                val listingWithDist = selectedListings.firstOrNull { it.listing.id == breakdown.listingId }
                if (listingWithDist != null) {
                    val car = listingWithDist.listing
                    val isLowestMonthly = summary.lowestMonthlyListingId == car.id
                    val isLowestYear1 = summary.lowestFirstYearListingId == car.id
                    val effText = efficiencyTexts[car.id] ?: (
                        assumptions.efficiencyOverrides[car.id]?.let { formatInputNumber(it) }.orEmpty()
                    )

                    TrueCostVehicleColumn(
                        item = listingWithDist,
                        breakdown = breakdown,
                        isLowestMonthly = isLowestMonthly,
                        isLowestYear1 = isLowestYear1,
                        efficiencyOverrideText = effText,
                        onEfficiencyOverrideChange = { raw ->
                            val cleaned = filterDecimal(raw, 5)
                            efficiencyTexts = if (cleaned.isEmpty()) {
                                efficiencyTexts - car.id
                            } else {
                                efficiencyTexts + (car.id to cleaned)
                            }
                            val parsed = cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val updatedOverrides = if (parsed == null) {
                                assumptions.efficiencyOverrides - car.id
                            } else {
                                assumptions.efficiencyOverrides + (car.id to parsed)
                            }
                            updateAssumptions(assumptions.copy(efficiencyOverrides = updatedOverrides))
                        },
                        onOpenListing = { onOpenListing(car.id) },
                        onRemoveListing = { onRemoveListing(car.id) }
                    )
                }
            }

            if (selectedListings.size < TrueCostCompareEngine.MAX_COMPARE_LISTINGS && onAddCarClick != null) {
                AddCarPlaceholderColumn(
                    remainingSlots = TrueCostCompareEngine.MAX_COMPARE_LISTINGS - selectedListings.size,
                    onClick = onAddCarClick
                )
            }
        }
    }

    if (showStatePicker) {
        SearchableStatePickerDialog(
            selectedStateCode = assumptions.registrationLocation.stateCode,
            onSelectState = { stateRule ->
                val stateChanged = !stateRule.stateCode.equals(
                    assumptions.registrationLocation.stateCode,
                    ignoreCase = true
                )
                updateAssumptions(
                    assumptions.copy(
                        registrationLocation = if (stateChanged) {
                            BuyerRegistrationLocation(stateCode = stateRule.stateCode)
                        } else {
                            assumptions.registrationLocation.copy(stateCode = stateRule.stateCode)
                        }
                    )
                )
            },
            onDismissRequest = { showStatePicker = false }
        )
    }

    if (showCountyPicker && selectedStateRule != null) {
        SearchableCountyPickerDialog(
            stateRule = selectedStateRule,
            selectedCountyName = assumptions.registrationLocation.countyName,
            onSelectCounty = { countyRule ->
                val countyChanged = !countyRule.countyName.equals(
                    assumptions.registrationLocation.countyName,
                    ignoreCase = true
                )
                updateAssumptions(
                    assumptions.copy(
                        registrationLocation = if (countyChanged) {
                            BuyerRegistrationLocation(
                                stateCode = selectedStateRule.stateCode,
                                countyName = countyRule.countyName
                            )
                        } else {
                            assumptions.registrationLocation.copy(countyName = countyRule.countyName)
                        }
                    )
                )
            },
            onDismissRequest = { showCountyPicker = false }
        )
    }

    if (showCityPicker && selectedStateRule != null && selectedCountyRule != null) {
        SearchableCityPickerDialog(
            stateRule = selectedStateRule,
            countyRule = selectedCountyRule,
            selectedCityName = assumptions.registrationLocation.cityName,
            onSelectCity = { cityRule ->
                updateAssumptions(
                    assumptions.copy(
                        registrationLocation = BuyerRegistrationLocation(
                            stateCode = selectedStateRule.stateCode,
                            countyName = selectedCountyRule.countyName,
                            cityName = cityRule.cityName
                        )
                    )
                )
            },
            onDismissRequest = { showCityPicker = false }
        )
    }
}

@Composable
private fun SavedPreferencesStatusBanner(
    savedPrefsState: UiState<TrueCostAssumptions?>?,
    hasUnsavedChanges: Boolean,
    onRetryLoadPrefs: (() -> Unit)?
) {
    when (savedPrefsState) {
        null -> Unit
        is UiState.Loading -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SlateContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("true_cost_prefs_loading_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = SlateOnContainer
                    )
                    Text(
                        text = stringResource(R.string.true_cost_prefs_loading),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateOnContainer
                    )
                }
            }
        }

        is UiState.Error -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("true_cost_prefs_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = savedPrefsState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRetryLoadPrefs != null) {
                        TextButton(
                            onClick = onRetryLoadPrefs,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("true_cost_retry_load_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.true_cost_retry_load))
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val saved = savedPrefsState.data
            val (bg, fg, icon, text) = when {
                saved == null -> TrueCostStatusStyle(
                    SlateContainer,
                    SlateOnContainer,
                    Icons.Rounded.Info,
                    stringResource(R.string.true_cost_prefs_none)
                )
                hasUnsavedChanges -> TrueCostStatusStyle(
                    AmberSecondaryContainer,
                    AmberSecondaryOnContainer,
                    Icons.Rounded.BookmarkAdded,
                    stringResource(R.string.true_cost_prefs_unsaved)
                )
                else -> TrueCostStatusStyle(
                    EmeraldContainer,
                    EmeraldOnContainer,
                    Icons.Rounded.CloudDone,
                    stringResource(R.string.true_cost_prefs_using_saved)
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bg,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("true_cost_prefs_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveAssumptionsFeedbackBanner(saveState: TrueCostSaveState) {
    when (saveState) {
        TrueCostSaveState.Idle, TrueCostSaveState.Saving -> Unit
        is TrueCostSaveState.Saved -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("true_cost_save_success_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = EmeraldOnContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = saveState.message,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldOnContainer
                    )
                }
            }
        }

        is TrueCostSaveState.Error -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("true_cost_save_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = saveState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceBadgeChip(source: TrueCostValueSource) {
    val (container, content, labelRes) = when (source) {
        TrueCostValueSource.USER_ENTERED -> Triple(
            SlateContainer,
            SlateOnContainer,
            R.string.true_cost_source_user
        )
        TrueCostValueSource.LISTING_AND_USER -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            R.string.true_cost_source_listing_user
        )
        TrueCostValueSource.JURISDICTION_DERIVED -> Triple(
            CobaltContainer,
            CobaltOnContainer,
            R.string.true_cost_source_jurisdiction
        )
        TrueCostValueSource.UNAVAILABLE -> Triple(
            AmberSecondaryContainer,
            AmberSecondaryOnContainer,
            R.string.true_cost_source_unavailable
        )
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TrueCostVehicleColumn(
    item: ListingWithDistance,
    breakdown: TrueCostVehicleBreakdown,
    isLowestMonthly: Boolean,
    isLowestYear1: Boolean,
    efficiencyOverrideText: String,
    onEfficiencyOverrideChange: (String) -> Unit,
    onOpenListing: () -> Unit,
    onRemoveListing: () -> Unit
) {
    val car = item.listing
    Card(
        modifier = Modifier
            .width(264.dp)
            .testTag("true_cost_column_${car.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isLowestYear1) 1.5.dp else 1.dp,
            color = if (isLowestYear1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
                    .height(96.dp)
                    .clip(RoundedCornerShape(10.dp))
            )

            Text(
                text = car.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.true_cost_vehicle_price),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.price(breakdown.vehiclePriceUsd),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            // Summary KPI Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.true_cost_monthly_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${Formatters.price(breakdown.estimatedMonthlyTotalUsd)}/mo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("true_cost_monthly_total_${car.id}")
                        )
                        if (!breakdown.isTitleRegAvailable) {
                            Text(
                                text = stringResource(R.string.true_cost_excl_title_reg),
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberSecondaryOnContainer
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.true_cost_year1_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val year1Total = breakdown.estimatedFirstYearTotalUsd
                        Text(
                            text = if (year1Total != null) {
                                Formatters.price(year1Total)
                            } else {
                                stringResource(R.string.true_cost_unavailable)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (year1Total != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                AmberSecondaryOnContainer
                            },
                            modifier = Modifier.testTag("true_cost_year1_total_${car.id}")
                        )
                    }
                }

                // Badges row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (breakdown.isPartialEstimate || !breakdown.isFirstYearTotalAvailable) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AmberSecondaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.true_cost_partial_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AmberSecondaryOnContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isLowestYear1) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = stringResource(R.string.true_cost_lowest_year1),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldOnContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isLowestMonthly) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = stringResource(R.string.true_cost_lowest_monthly),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldOnContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(
                        R.string.true_cost_down_payment_note,
                        Formatters.price(breakdown.downPaymentAppliedUsd)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 5 Clearly separated categories with value-source badges
            breakdown.allCategories.forEach { lineItem ->
                TrueCostCategoryRow(
                    lineItem = lineItem,
                    listingId = car.id
                )
            }

            // Inline efficiency override field
            OutlinedTextField(
                value = efficiencyOverrideText,
                onValueChange = onEfficiencyOverrideChange,
                label = {
                    val listedHint = car.mpgCombined?.takeIf { it > 0L }?.let { "$it listed" } ?: "missing"
                    Text("Custom ${breakdown.efficiencyUnit} ($listedHint)")
                },
                placeholder = { Text(breakdown.efficiencyUnit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("true_cost_efficiency_input_${car.id}")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Button(
                onClick = onOpenListing,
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
                onClick = onRemoveListing,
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

@Composable
private fun TrueCostCategoryRow(
    lineItem: TrueCostLineItem,
    listingId: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .testTag("true_cost_cat_${lineItem.category.name.lowercase(Locale.US)}_$listingId"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lineItem.category.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (lineItem.isProvided) {
                Text(
                    text = "${Formatters.price(lineItem.monthlyUsd!!)}/mo",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = if (lineItem.detailNote == TrueCostCompareEngine.UNAVAILABLE_LABEL) {
                        stringResource(R.string.true_cost_unavailable)
                    } else {
                        stringResource(R.string.true_cost_not_provided)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AmberSecondaryOnContainer
                )
            }
        }
        SourceBadgeChip(source = lineItem.sourceType)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = lineItem.missingReason ?: lineItem.detailNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (lineItem.isProvided) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Yr 1: ${Formatters.price(lineItem.firstYearUsd!!)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddCarPlaceholderColumn(
    remainingSlots: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(180.dp)
            .testTag("true_cost_add_car_slot")
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .heightIn(min = 240.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.compare_add_car),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$remainingSlots slot${if (remainingSlots == 1) "" else "s"} left (max 3)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("true_cost_add_car_button")
            ) {
                Text("Browse Cars")
            }
        }
    }
}

private data class TrueCostStatusStyle<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private fun filterDecimal(raw: String, maxLen: Int): String {
    var seenDot = false
    val sb = StringBuilder()
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
        if (sb.length >= maxLen) break
    }
    return sb.toString()
}

private fun formatInputNumber(value: Double): String =
    if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
