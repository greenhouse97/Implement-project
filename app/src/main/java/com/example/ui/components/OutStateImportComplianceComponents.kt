package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*

@Composable
fun TransferReadinessStatusPill(status: TitleReadinessStatus, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, "Verified Ready")
        TitleReadinessStatus.IN_PROGRESS -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, "In Progress")
        TitleReadinessStatus.DRAFT -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "Draft")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when (status) {
                    TitleReadinessStatus.VERIFIED_READY -> Icons.Default.CheckCircle
                    TitleReadinessStatus.IN_PROGRESS -> Icons.Default.HourglassEmpty
                    TitleReadinessStatus.DRAFT -> Icons.Default.EditNote
                },
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutStateImportChecklistSheet(
    initialPrep: OutStateImportPrep? = null,
    defaultCityLabel: String = "San Francisco, San Francisco County, CA",
    onDismiss: () -> Unit,
    onSave: (OutStateImportPrep) -> Unit
) {
    var vehicleTitle by remember { mutableStateOf(initialPrep?.vehicleTitle ?: "") }
    var vin by remember { mutableStateOf(initialPrep?.vin ?: "") }
    var transferType by remember { mutableStateOf(initialPrep?.transferTypeEnum() ?: TransferType.OUT_OF_STATE) }
    var sourceStateOrCountry by remember { mutableStateOf(initialPrep?.sourceStateOrCountry ?: "TX") }
    var cityLabel by remember { mutableStateOf(if (initialPrep != null) "${initialPrep.cityName}, ${initialPrep.countyName}, ${initialPrep.stateCode}" else defaultCityLabel) }
    var verificationNote by remember { mutableStateOf(initialPrep?.verificationNote ?: "") }
    var vinInspected by remember { mutableStateOf(initialPrep?.vinInspected == true) }
    var emissionsOrEpaCleared by remember { mutableStateOf(initialPrep?.emissionsOrEpaCleared == true) }
    var completedIds by remember { mutableStateOf(initialPrep?.completedItemIds?.toSet() ?: emptySet()) }
    var showPdfPacketDialog by remember { mutableStateOf(false) }

    val parsedLoc = remember(cityLabel) { OutStateImportComplianceEngine.parseCityLabel(cityLabel) }
    val requirements = remember(transferType, parsedLoc) {
        OutStateImportComplianceEngine.buildRequirements(
            transferType = transferType,
            stateCode = parsedLoc.stateCode,
            countyName = parsedLoc.countyName,
            cityName = parsedLoc.cityName
        )
    }

    val evaluatedPrep = remember(vehicleTitle, vin, transferType, sourceStateOrCountry, cityLabel, verificationNote, vinInspected, emissionsOrEpaCleared, completedIds) {
        OutStateImportComplianceEngine.normalizePrep(
            OutStateImportPrep(
                id = initialPrep?.id ?: "",
                userId = initialPrep?.userId ?: "",
                listingId = initialPrep?.listingId,
                vehicleTitle = vehicleTitle.ifBlank { "Out-of-State / Imported Vehicle" },
                vin = vin.ifBlank { null },
                transferType = transferType.key,
                sourceStateOrCountry = sourceStateOrCountry.ifBlank { "TX" },
                stateCode = parsedLoc.stateCode,
                countyName = parsedLoc.countyName,
                cityName = parsedLoc.cityName,
                completedItemIds = completedIds.toList(),
                verificationNote = verificationNote.ifBlank { null },
                vinInspected = vinInspected,
                emissionsOrEpaCleared = emissionsOrEpaCleared
            )
        )
    }

    val stateRule = remember(parsedLoc.stateCode) { JurisdictionRegistrationEngine.stateRule(parsedLoc.stateCode) }
    val countyRule = remember(stateRule, parsedLoc.countyName) { JurisdictionRegistrationEngine.resolveCounty(stateRule, parsedLoc.countyName) }
    val cityRule = remember(countyRule, parsedLoc.cityName) { JurisdictionRegistrationEngine.resolveCity(countyRule, parsedLoc.cityName) }
    val estimatedTotalFees = requirements.sumOf { it.estimatedFeeUsd } + stateRule.baseRegistrationFeeUsd + countyRule.countyFeeUsd + cityRule.cityFeeUsd

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Out-of-State & Import Compliance",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "State, county, and city transfer guidelines",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TransferReadinessStatusPill(status = evaluatedPrep.statusEnum())
                }
            }

            // Transfer Type Selection
            item {
                Text(text = "Transfer Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransferType.entries.forEach { type ->
                        val selected = transferType == type
                        OutlinedButton(
                            onClick = { transferType = type },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = if (type == TransferType.OUT_OF_STATE) "Out-of-State" else "Import (EPA/DOT)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Vehicle details
            item {
                OutlinedTextField(
                    value = vehicleTitle,
                    onValueChange = { vehicleTitle = it },
                    label = { Text("Vehicle Title / Make & Model") },
                    modifier = Modifier.fillMaxWidth().testTag("outstate_vehicle_title_input"),
                    singleLine = true
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = vin,
                        onValueChange = { vin = it },
                        label = { Text("17-Char VIN") },
                        modifier = Modifier.weight(1.2f).testTag("outstate_vin_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sourceStateOrCountry,
                        onValueChange = { sourceStateOrCountry = it },
                        label = { Text(if (transferType == TransferType.OUT_OF_STATE) "Source State" else "Source Country") },
                        modifier = Modifier.weight(0.8f).testTag("outstate_source_input"),
                        singleLine = true
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = cityLabel,
                    onValueChange = { cityLabel = it },
                    label = { Text("Destination City, County, State") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = { Text("Example: San Francisco, San Francisco County, CA") }
                )
            }

            item {
                val destState = com.example.data.model.JurisdictionRegistrationEngine.stateRule(parsedLoc.stateCode)
                val destCounty = com.example.data.model.JurisdictionRegistrationEngine.resolveCounty(destState, parsedLoc.countyName)
                StatutoryComplianceProfileCard(
                    stateRule = destState,
                    countyRule = destCounty,
                    initialModelYear = com.example.data.model.StatutoryTitlingCatalog.extractModelYear(vehicleTitle)
                )
            }

            // Core Inspections Switches
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Mandatory Physical Inspections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Physical VIN & Dashboard Inspection Verified", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = vinInspected,
                                onCheckedChange = { vinInspected = it },
                                modifier = Modifier.testTag("vin_inspected_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (transferType == TransferType.OUT_OF_STATE) "Emissions / Smog Certificate Passed" else "EPA & DOT Customs Clearance Cleared", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = emissionsOrEpaCleared,
                                onCheckedChange = { emissionsOrEpaCleared = it },
                                modifier = Modifier.testTag("emissions_epa_switch")
                            )
                        }
                    }
                }
            }

            // Checklist Requirements Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jurisdictional Compliance Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${evaluatedPrep.verifiedCount}/${evaluatedPrep.totalCount} Completed",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            items(requirements) { req ->
                val isChecked = req.id in completedIds
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                completedIds = if (isChecked) completedIds - req.id else completedIds + req.id
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                completedIds = if (checked) completedIds + req.id else completedIds - req.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = req.tier.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = req.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = req.formOrCodeRef,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = req.guidance,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$${req.estimatedFeeUsd}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Fee & Tax Summary Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = "Estimated Transfer & Registration Fees", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Base State Registration (${parsedLoc.stateCode})")
                            Text("$${stateRule.baseRegistrationFeeUsd}")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("County Filing & Local Tax (${parsedLoc.countyName})")
                            Text("$${countyRule.countyFeeUsd}")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("City Municipal Fee (${parsedLoc.cityName})")
                            Text("$${cityRule.cityFeeUsd}")
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Estimated Statutory Fees", fontWeight = FontWeight.Bold)
                            Text("~$${estimatedTotalFees}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = verificationNote,
                    onValueChange = { verificationNote = it },
                    label = { Text("Inspection & Customs Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }

            // Non-Government Disclaimer
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "Local Lemon Car is an independent informational platform providing legal readiness guidance for out-of-state transfers and import compliance. We are not affiliated with any state DMV, EPA, NHTSA, or US Customs & Border Protection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Export PDF & Save Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPdfPacketDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("outstate_pdf_packet_button")
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "PDF Packet", maxLines = 1)
                    }

                    Button(
                        onClick = {
                            onSave(evaluatedPrep)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("save_outstate_prep_button")
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Save Checklist", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPdfPacketDialog) {
        DmvPacketExportDialog(
            prep = evaluatedPrep,
            onDismiss = { showPdfPacketDialog = false }
        )
    }
}

@Composable
fun OutStateImportPrepHubCard(
    prep: OutStateImportPrep,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (prep.transferTypeEnum() == TransferType.OUT_OF_STATE) Icons.Outlined.SwapHoriz else Icons.Outlined.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = prep.vehicleTitle.ifBlank { "Vehicle Transfer" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${prep.transferTypeEnum().label} • From ${prep.sourceStateOrCountry}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TransferReadinessStatusPill(status = prep.statusEnum())
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Jurisdiction: ${prep.jurisdictionLabel()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${prep.verifiedCount}/${prep.totalCount} Verified",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            var showCardPdfDialog by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete")
                }
                TextButton(
                    onClick = { showCardPdfDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("outstate_card_pdf_packet_${prep.id}")
                ) {
                    Icon(imageVector = Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Packet")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = onEditClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Checklist")
                }
            }

            if (showCardPdfDialog) {
                DmvPacketExportDialog(
                    prep = prep,
                    onDismiss = { showCardPdfDialog = false }
                )
            }
        }
    }
}

@Composable
fun OutStateImportPrepHubCardSection(
    preps: List<OutStateImportPrep>,
    onStartNewPrep: () -> Unit,
    onOpenPrep: (OutStateImportPrep) -> Unit,
    onDeletePrep: (OutStateImportPrep) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Out-of-State & Import Compliance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = onStartNewPrep,
                    modifier = Modifier.testTag("start_outstate_prep_button")
                ) {
                    Text("+ New Transfer")
                }
            }

            Text(
                text = "Manage out-of-state title transfers, smog inspections, EPA Form 3520-1, and DOT HS-7 customs compliance checklists.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (preps.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No out-of-state or import checklists created yet. Click '+ New Transfer' to start tracking transfer laws.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                preps.forEach { prep ->
                    OutStateImportPrepHubCard(
                        prep = prep,
                        onEditClick = { onOpenPrep(prep) },
                        onDeleteClick = { onDeletePrep(prep) }
                    )
                }
            }
        }
    }
}
