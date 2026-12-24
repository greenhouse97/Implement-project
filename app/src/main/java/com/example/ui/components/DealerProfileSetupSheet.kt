package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DealershipProfile
import com.example.data.model.TradeInEstimatorEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealerProfileSetupSheet(
    existingProfile: DealershipProfile?,
    defaultCity: String,
    isSaving: Boolean,
    onSave: (
        name: String,
        city: String,
        streetAddress: String,
        phone: String?,
        hoursLabel: String,
        warrantySummary: String,
        warrantyMonths: Int,
        specialtyMakes: List<String>,
        description: String,
        active: Boolean
    ) -> Unit,
    onDeactivate: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        DealerProfileSetupContent(
            existingProfile = existingProfile,
            defaultCity = defaultCity,
            isSaving = isSaving,
            onSave = onSave,
            onDeactivate = onDeactivate,
            onCancel = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DealerProfileSetupContent(
    existingProfile: DealershipProfile?,
    defaultCity: String,
    isSaving: Boolean,
    onSave: (
        name: String,
        city: String,
        streetAddress: String,
        phone: String?,
        hoursLabel: String,
        warrantySummary: String,
        warrantyMonths: Int,
        specialtyMakes: List<String>,
        description: String,
        active: Boolean
    ) -> Unit,
    onDeactivate: (() -> Unit)? = null,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.name.orEmpty())
    }
    var city by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.city?.ifBlank { defaultCity } ?: defaultCity)
    }
    var streetAddress by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.streetAddress.orEmpty())
    }
    var phone by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.phone.orEmpty())
    }
    var hoursLabel by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.hoursLabel ?: "Mon–Sat 9:00 AM – 7:00 PM")
    }
    var warrantySummary by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.warrantySummary ?: "90-Day / 3,000-mi Powertrain Warranty")
    }
    var warrantyMonths by rememberSaveable(existingProfile?.dealerId) {
        mutableIntStateOf(existingProfile?.warrantyMonths ?: 3)
    }
    var specialtyMakesText by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.specialtyMakes?.joinToString(", ").orEmpty())
    }
    var description by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.description.orEmpty())
    }
    var active by rememberSaveable(existingProfile?.dealerId) {
        mutableStateOf(existingProfile?.active ?: true)
    }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.dealer_setup_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.dealer_setup_hub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it.take(80)
                validationError = null
            },
            label = { Text("Dealership Name") },
            placeholder = { Text("e.g., Bayou Auto Group") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = city,
                onValueChange = {
                    city = it.take(80)
                    validationError = null
                },
                label = { Text("City") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dealer_setup_city_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text("Phone (Optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dealer_setup_phone_input")
            )
        }

        OutlinedTextField(
            value = streetAddress,
            onValueChange = { streetAddress = it.take(140) },
            label = { Text("Lot Street Address") },
            placeholder = { Text("1240 Main St") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_address_input")
        )

        OutlinedTextField(
            value = hoursLabel,
            onValueChange = {
                hoursLabel = it.take(80)
                validationError = null
            },
            label = { Text("Business Hours") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_hours_input")
        )

        Text(
            text = "Warranty Coverage Badge",
            style = MaterialTheme.typography.titleSmall
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TradeInEstimatorEngine.WARRANTY_PRESETS.forEach { (presetLabel, months) ->
                FilterChip(
                    selected = warrantySummary == presetLabel && warrantyMonths == months,
                    onClick = {
                        warrantySummary = presetLabel
                        warrantyMonths = months
                        validationError = null
                    },
                    label = { Text(presetLabel) },
                    modifier = Modifier.testTag("dealer_warranty_preset_$months")
                )
            }
        }

        OutlinedTextField(
            value = warrantySummary,
            onValueChange = {
                warrantySummary = it.take(120)
                validationError = null
            },
            label = { Text("Custom Warranty Badge Text") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_warranty_input")
        )

        OutlinedTextField(
            value = specialtyMakesText,
            onValueChange = { specialtyMakesText = it.take(200) },
            label = { Text("Specialty Makes (Comma-Separated)") },
            placeholder = { Text("Toyota, Honda, Ford") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_makes_input")
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(500) },
            label = { Text("About Your Dealership (Optional)") },
            placeholder = { Text("Transparent pricing, trade-ins welcome, pre-inspected titles.") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dealer_setup_description_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Visible in Public Dealer Directory",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Allow local buyers to browse your storefront and inventory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = active,
                onCheckedChange = { active = it },
                modifier = Modifier.testTag("dealer_setup_active_switch")
            )
        }

        if (validationError != null) {
            Text(
                text = validationError!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("dealer_setup_error_text")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanCity = city.trim()
                    val cleanHours = hoursLabel.trim()
                    val cleanWarranty = warrantySummary.trim()
                    when {
                        cleanName.length < 3 ->
                            validationError = "Dealership name must be at least 3 characters."
                        cleanCity.isEmpty() ->
                            validationError = "Dealership city is required."
                        cleanHours.isEmpty() ->
                            validationError = "Business hours are required."
                        cleanWarranty.length < 3 ->
                            validationError = "Warranty summary must be at least 3 characters."
                        else -> {
                            validationError = null
                            val makes = specialtyMakesText
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .distinct()
                                .take(10)
                            onSave(
                                cleanName,
                                cleanCity,
                                streetAddress.trim(),
                                phone.trim().takeIf { it.isNotEmpty() },
                                cleanHours,
                                cleanWarranty,
                                warrantyMonths.coerceIn(0, 120),
                                makes,
                                description.trim(),
                                active
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1.5f)
                    .heightIn(min = 48.dp)
                    .testTag("dealer_setup_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.dealer_setup_save_cta))
            }
        }

        if (existingProfile != null && existingProfile.active && onDeactivate != null) {
            TextButton(
                onClick = onDeactivate,
                enabled = !isSaving,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
                    .testTag("dealer_setup_pause_button")
            ) {
                Text(
                    text = stringResource(R.string.dealer_setup_pause_cta),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
