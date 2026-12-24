package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BulkInventoryEngine
import com.example.data.model.BulkVehicleDraftRow
import com.example.data.model.DealershipProfile
import com.example.data.model.MarketplaceConstants
import com.example.ui.components.Formatters

@Composable
fun DealerPortalBulkImportTab(
    dealerProfile: DealershipProfile?,
    defaultCity: String,
    isBusy: Boolean,
    onBulkPublish: (List<BulkVehicleDraftRow>, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var csvText by remember { mutableStateOf("") }
    var quickYear by remember { mutableStateOf("2022") }
    var quickMake by remember { mutableStateOf("") }
    var quickModel by remember { mutableStateOf("") }
    var quickPrice by remember { mutableStateOf("") }
    var quickMileage by remember { mutableStateOf("") }
    var quickBodyType by remember { mutableStateOf("Sedan") }
    var quickCondition by remember { mutableStateOf("Excellent") }

    val activeCity = dealerProfile?.city?.ifBlank { null } ?: defaultCity
    val parseResult = remember(csvText, activeCity, dealerProfile?.name) {
        BulkInventoryEngine.parseBulkCsv(
            rawText = csvText,
            defaultCity = activeCity,
            defaultDealerName = dealerProfile?.name
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Quick Add Row to Batch Queue",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickYear,
                            onValueChange = { quickYear = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = quickMake,
                            onValueChange = { quickMake = it.take(30) },
                            label = { Text("Make") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("dealer_bulk_quick_make")
                        )
                        OutlinedTextField(
                            value = quickModel,
                            onValueChange = { quickModel = it.take(30) },
                            label = { Text("Model") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("dealer_bulk_quick_model")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickPrice,
                            onValueChange = { quickPrice = it.filter(Char::isDigit).take(8) },
                            label = { Text("Price ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dealer_bulk_quick_price")
                        )
                        OutlinedTextField(
                            value = quickMileage,
                            onValueChange = { quickMileage = it.filter(Char::isDigit).take(7) },
                            label = { Text("Mileage") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dealer_bulk_quick_mileage")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarketplaceConstants.BODY_TYPES.forEach { body ->
                            FilterChip(
                                selected = quickBodyType == body,
                                onClick = { quickBodyType = body },
                                label = { Text(body) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MarketplaceConstants.CONDITIONS.forEach { cond ->
                            FilterChip(
                                selected = quickCondition == cond,
                                onClick = { quickCondition = cond },
                                label = { Text(cond) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val fuel = if (quickBodyType == "EV") "Electric" else "Gasoline"
                            val line = "${quickYear.trim()},${quickMake.trim()},${quickModel.trim()}," +
                                "${quickPrice.trim()},${quickMileage.trim()},$quickCondition,$quickBodyType,$fuel,Automatic,FWD,,"
                            csvText = if (csvText.isBlank()) {
                                "Year,Make,Model,Price,Mileage,Condition,BodyType,FuelType,Transmission,Drivetrain,MPG,VIN\n$line"
                            } else {
                                "${csvText.trimEnd()}\n$line"
                            }
                            quickMake = ""
                            quickModel = ""
                            quickPrice = ""
                            quickMileage = ""
                        },
                        enabled = quickMake.isNotBlank() && quickModel.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dealer_bulk_add_row_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Append Vehicle to Import Queue")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Bulk CSV / Spreadsheet Paste (Up to 25)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Columns: Year, Make, Model, Price, Mileage, Condition, BodyType, FuelType, Transmission, Drivetrain, MPG, VIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        label = { Text("Paste CSV or Tab-Separated Inventory") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dealer_bulk_csv_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { csvText = BulkInventoryEngine.SAMPLE_CSV_TEMPLATE },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dealer_load_sample_csv_button")
                        ) {
                            Text(stringResource(R.string.dealer_portal_load_sample_csv))
                        }
                        if (csvText.isNotBlank()) {
                            TextButton(
                                onClick = { csvText = "" },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.dealer_portal_clear_selection))
                            }
                        }
                    }

                    if (parseResult.rows.isNotEmpty()) {
                        Button(
                            onClick = {
                                val valid = parseResult.rows.filter { it.isValid }
                                onBulkPublish(valid) {
                                    csvText = ""
                                }
                            },
                            enabled = !isBusy && parseResult.validCount > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dealer_publish_bulk_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(stringResource(R.string.dealer_portal_bulk_publish_cta, parseResult.validCount))
                            }
                        }
                    }
                }
            }
        }

        if (parseResult.rows.isNotEmpty()) {
            item {
                Text(
                    text = "Staged Preview: ${parseResult.validCount} ready · ${parseResult.errorCount} need review",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(parseResult.rows, key = { "bulk_row_${it.rowNumber}_${it.make}_${it.model}" }) { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (row.isValid) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (row.isValid) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dealer_bulk_preview_row_${row.rowNumber}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (row.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (row.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Row ${row.rowNumber}: ${row.builtTitle()}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${Formatters.price(row.price)} · ${Formatters.mileage(row.mileage)} · ${row.condition} · ${row.bodyType}/${row.fuelType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (row.validationError != null) {
                                Text(
                                    text = row.validationError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
