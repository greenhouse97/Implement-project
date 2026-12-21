package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EmissionsScope
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.NotarizationMandate
import com.example.data.model.SafetyInspectionCadence
import com.example.data.model.SellerTitlePrep
import com.example.data.model.StatutoryTitlingCatalog

enum class ComplianceQuickFilter(
    val label: String,
    val tagKey: String,
    val icon: ImageVector
) {
    ALL("All", "all", Icons.Rounded.Gavel),
    NOTARY("Notary", "notary", Icons.Rounded.Draw),
    INSPECTION("Inspection", "inspection", Icons.Rounded.FactCheck),
    ODOMETER("Odometer", "odometer", Icons.Rounded.Speed)
}

@Composable
fun ComplianceQuickFilterToggleBar(
    selectedFilter: ComplianceQuickFilter,
    onSelectFilter: (ComplianceQuickFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("compliance_quick_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ComplianceQuickFilter.entries.forEach { filter ->
            val isSelected = selectedFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = filter.icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("compliance_filter_${filter.tagKey}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComplianceQuickFilterDetailCard(
    filter: ComplianceQuickFilter,
    selectedStateCode: String,
    preps: List<SellerTitlePrep>,
    onSelectState: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (filter == ComplianceQuickFilter.ALL) return

    val context = LocalContext.current
    val stateRule = remember(selectedStateCode) {
        JurisdictionRegistrationEngine.stateRule(selectedStateCode)
    }
    val profile = remember(stateRule.stateCode) {
        StatutoryTitlingCatalog.profileFor(stateRule.stateCode)
    }
    val matchingPrepCountyNote = remember(preps, stateRule.stateCode) {
        preps.firstOrNull { it.stateCode.equals(stateRule.stateCode, ignoreCase = true) }?.let { prep ->
            JurisdictionRegistrationEngine.resolveCounty(stateRule, prep.countyName).inspectionRuleNote
        }
    }
    val prepStateCodes = remember(preps) {
        preps.map { it.stateCode.uppercase() }.distinct()
    }
    var stateDropdownExpanded by remember { mutableStateOf(false) }

    val initialYearFromPrep = remember(preps, stateRule.stateCode) {
        preps.firstOrNull { it.stateCode.equals(stateRule.stateCode, ignoreCase = true) }
            ?.let { StatutoryTitlingCatalog.extractModelYear(it.vehicleTitle) }
            ?: preps.firstOrNull()?.let { StatutoryTitlingCatalog.extractModelYear(it.vehicleTitle) }
    }
    var modelYearInput by rememberSaveable(initialYearFromPrep) {
        mutableStateOf(initialYearFromPrep?.toString().orEmpty())
    }

    val allStateRules = remember {
        JurisdictionRegistrationEngine.SUPPORTED_STATES.sortedBy { it.stateName }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("compliance_quick_filter_panel_${filter.tagKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Jurisdiction Switcher Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${filter.label.uppercase()} REQUIREMENTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${stateRule.stateName} (${stateRule.stateCode})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    OutlinedButton(
                        onClick = { stateDropdownExpanded = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("compliance_state_selector_button")
                    ) {
                        Text(stateRule.stateCode, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Choose state",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = stateDropdownExpanded,
                        onDismissRequest = { stateDropdownExpanded = false }
                    ) {
                        allStateRules.forEach { rule ->
                            DropdownMenuItem(
                                text = {
                                    val stProfile = StatutoryTitlingCatalog.profileFor(rule.stateCode)
                                    val marker = when (filter) {
                                        ComplianceQuickFilter.NOTARY ->
                                            if (stProfile.requiresMandatoryNotary) " · Notary Req." else ""
                                        ComplianceQuickFilter.INSPECTION ->
                                            when (stProfile.safetyInspectionCadence) {
                                                SafetyInspectionCadence.ANNUAL -> " · Annual"
                                                SafetyInspectionCadence.BIENNIAL -> " · Biennial"
                                                else -> if (stProfile.emissionsScope == EmissionsScope.STATEWIDE) " · Emissions" else ""
                                            }
                                        else -> ""
                                    }
                                    Text("${rule.stateCode} — ${rule.stateName}$marker")
                                },
                                onClick = {
                                    onSelectState(rule.stateCode)
                                    stateDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Quick chips for states in user's active checklists (when multiple)
            if (prepStateCodes.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prepStateCodes.forEach { code ->
                        val active = code == stateRule.stateCode
                        FilterChip(
                            selected = active,
                            onClick = { onSelectState(code) },
                            label = { Text(code, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("compliance_state_chip_$code")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))

            AnimatedContent(
                targetState = Triple(filter, stateRule.stateCode, modelYearInput),
                transitionSpec = {
                    (fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                        slideInVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 8 })
                        .togetherWith(
                            fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { -it / 8 }
                        )
                },
                label = "compliance_quick_filter_content"
            ) { (activeFilter, _, yearText) ->
                when (activeFilter) {
                    ComplianceQuickFilter.NOTARY -> {
                        NotaryQuickView(
                            profile = profile,
                            onlineNotarySupported = stateRule.onlineNotarySupported,
                            onlineNotarySummary = stateRule.onlineNotaryRuleSummary
                        )
                    }

                    ComplianceQuickFilter.INSPECTION -> {
                        InspectionQuickView(
                            profile = profile,
                            countyInspectionNote = matchingPrepCountyNote
                        )
                    }

                    ComplianceQuickFilter.ODOMETER -> {
                        OdometerQuickView(
                            preps = preps,
                            modelYearInput = yearText,
                            onModelYearChange = { raw ->
                                modelYearInput = raw.filter { it.isDigit() }.take(4)
                            },
                            stateOdometerNote = profile.odometerRuleNote
                        )
                    }

                    ComplianceQuickFilter.ALL -> Unit
                }
            }

            // Safe Official Agency Portal Button
            if (profile.isSafeOfficialUrl() && filter != ComplianceQuickFilter.ODOMETER) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(profile.officialDmvUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "No browser available to open ${profile.officialDmvUrl}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compliance_quick_filter_dmv_link")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Verify at ${stateRule.dmvAgencyName}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotaryQuickView(
    profile: com.example.data.model.StateStatutoryProfile,
    onlineNotarySupported: Boolean,
    onlineNotarySummary: String
) {
    val isMandatory = profile.requiresMandatoryNotary
    val bannerBg = if (isMandatory) {
        Color(0xFFFEF3C7)
    } else if (profile.notarizationMandate == NotarizationMandate.CONDITIONAL_ONLY) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }
    val bannerBorder = if (isMandatory) {
        Color(0xFFF59E0B).copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    }
    val bannerInk = if (isMandatory) {
        Color(0xFF78350F)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ComplianceStatusPill(
                label = profile.notarizationMandate.badgeLabel,
                isWarning = isMandatory,
                isPositive = profile.notarizationMandate == NotarizationMandate.NONE
            )
            ComplianceStatusPill(
                label = if (onlineNotarySupported) "RON Eligible" else "In-Person Signing",
                isWarning = false,
                isPositive = onlineNotarySupported
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = if (isMandatory) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (isMandatory) Color(0xFFB45309) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = profile.notarizationMandate.detailSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = bannerInk
                )
            }
        }

        QuickMetaLine("Statutory Authority", profile.statutoryCodeCitation)
        QuickMetaLine("Transfer / Release Form", profile.billOfSaleOrReleaseFormId)
        QuickMetaLine("Filing Window", profile.deadlineWindowSummary())
        if (onlineNotarySummary.isNotBlank()) {
            QuickMetaLine("Online Notary (RON)", onlineNotarySummary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectionQuickView(
    profile: com.example.data.model.StateStatutoryProfile,
    countyInspectionNote: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ComplianceStatusPill(
                label = profile.safetyInspectionCadence.badgeLabel,
                isWarning = profile.safetyInspectionCadence == SafetyInspectionCadence.ANNUAL ||
                    profile.safetyInspectionCadence == SafetyInspectionCadence.BIENNIAL,
                isPositive = profile.safetyInspectionCadence == SafetyInspectionCadence.NONE
            )
            ComplianceStatusPill(
                label = profile.emissionsScope.badgeLabel,
                isWarning = profile.emissionsScope == EmissionsScope.STATEWIDE,
                isPositive = profile.emissionsScope == EmissionsScope.NONE
            )
            ComplianceStatusPill(
                label = if (profile.vinInspectionRequiredOutOfState) "Out-of-State VIN Check Req." else "No Standard VIN Check",
                isWarning = profile.vinInspectionRequiredOutOfState,
                isPositive = !profile.vinInspectionRequiredOutOfState
            )
        }

        QuickMetaLine("VIN Inspection Form", profile.vinInspectionFormId)
        QuickMetaLine("State Rule Summary", profile.inspectionSummaryNote)
        if (!countyInspectionNote.isNullOrBlank()) {
            QuickMetaLine("Active County Note", countyInspectionNote)
        }
        QuickMetaLine("Title Application Form", profile.titleApplicationFormId)
    }
}

@Composable
private fun OdometerQuickView(
    preps: List<SellerTitlePrep>,
    modelYearInput: String,
    onModelYearChange: (String) -> Unit,
    stateOdometerNote: String
) {
    val eval = remember(modelYearInput) {
        StatutoryTitlingCatalog.evaluateFederalOdometer(modelYearInput.toIntOrNull())
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Federal 20-Year Rule · 49 CFR § 580.17",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stateOdometerNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (preps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Your Active Vehicles",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                preps.take(4).forEach { prep ->
                    val year = StatutoryTitlingCatalog.extractModelYear(prep.vehicleTitle)
                    val prepEval = StatutoryTitlingCatalog.evaluateFederalOdometer(year)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prep.vehicleTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (year != null) {
                                        if (prepEval.disclosureRequired) "Required until Jan 1, ${prepEval.exemptionYear}" else "Exempt (MY 2010 & older)"
                                    } else {
                                        "No model year detected"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ComplianceStatusPill(
                                label = if (!prepEval.disclosureRequired) "Exempt" else "Required",
                                isWarning = prepEval.disclosureRequired && year != null,
                                isPositive = !prepEval.disclosureRequired
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = modelYearInput,
            onValueChange = onModelYearChange,
            label = { Text("Check Any Model Year (e.g., 2010 or 2022)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hub_odometer_year_input")
        )

        Text(
            text = eval.summary,
            style = MaterialTheme.typography.bodySmall,
            color = if (eval.disclosureRequired) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("hub_odometer_rule_result")
        )
    }
}

@Composable
private fun ComplianceStatusPill(
    label: String,
    isWarning: Boolean,
    isPositive: Boolean
) {
    val (bg, fg) = when {
        isWarning -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        isPositive -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (!isWarning && !isPositive) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        } else null
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickMetaLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
