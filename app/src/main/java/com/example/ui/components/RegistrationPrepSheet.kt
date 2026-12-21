package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.RegistrationFeeBreakdown
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.SecondaryTitleHolder
import com.example.data.model.SecondaryTitleVestingMode
import com.example.data.model.TitleServiceType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistrationPrepBannerCard(
    listing: CarListing?,
    draft: RegistrationPrepDraft,
    breakdown: RegistrationFeeBreakdown,
    compact: Boolean,
    isOwner: Boolean,
    onConfigurePrep: () -> Unit,
    onOpenPrintablePass: () -> Unit,
    onShareToChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (compact) 0.48f else 0.55f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("registration_prep_banner_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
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
                        imageVector = Icons.Rounded.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.reg_prep_title),
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact) {
                            Text(
                                text = stringResource(R.string.reg_prep_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = Formatters.price(breakdown.totalEstimatedClosingFeesUsd),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                JurisdictionPill(
                    label = "${breakdown.cityRule.cityName}, ${breakdown.countyRule.countyName}, ${breakdown.stateRule.stateCode}",
                    isHighlight = true
                )
                JurisdictionPill(
                    label = breakdown.titleServiceType.shortLabel,
                    isHighlight = false
                )
                if (draft.includeOnlineNotary) {
                    JurisdictionPill(
                        label = "Online Notary (RON)",
                        isHighlight = true
                    )
                }
                if (draft.includePrintableTransitPass) {
                    JurisdictionPill(
                        label = "${breakdown.validPermitDays}d Pass & Ins. Card",
                        isHighlight = false
                    )
                }
                if (draft.secondaryHolder.isValid) {
                    JurisdictionPill(
                        label = "Co-Owner: ${draft.secondaryHolder.fullName.take(16)} (${draft.secondaryHolder.vestingMode.shortLabel})",
                        isHighlight = true
                    )
                }
            }

            if (!compact) {
                Text(
                    text = breakdown.countyRule.inspectionRuleNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onConfigurePrep,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reg_prep_configure_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reg_prep_configure_cta))
                }

                if (draft.includePrintableTransitPass) {
                    OutlinedButton(
                        onClick = onOpenPrintablePass,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reg_prep_open_pass_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reg_prep_print_pass_cta))
                    }
                }

                if (onShareToChat != null && !isOwner && listing?.status == "active") {
                    TextButton(
                        onClick = onShareToChat,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reg_prep_share_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.reg_prep_share_chat_cta))
                    }
                }
            }
        }
    }
}

@Composable
private fun JurisdictionPill(
    label: String,
    isHighlight: Boolean
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isHighlight) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isHighlight) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegistrationPrepModalSheet(
    vehicleTitle: String,
    vehiclePrice: Long,
    draft: RegistrationPrepDraft,
    onDraftChange: (RegistrationPrepDraft) -> Unit,
    onOpenPrintablePass: () -> Unit,
    onShareToChat: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val stateRule = remember(draft.stateCode) {
        JurisdictionRegistrationEngine.stateRule(draft.stateCode)
    }
    val countyRule = remember(stateRule, draft.countyName) {
        JurisdictionRegistrationEngine.resolveCounty(stateRule, draft.countyName)
    }
    val breakdown = remember(vehiclePrice, draft) {
        JurisdictionRegistrationEngine.calculateBreakdown(vehiclePrice, draft)
    }
    val dayPresets = remember(stateRule.tempPermitMaxDays) {
        listOf(1, 3, 7, 15, 30, 60)
            .filter { it <= stateRule.tempPermitMaxDays }
            .ifEmpty { listOf(stateRule.tempPermitMaxDays.coerceAtLeast(1)) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationCity,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.reg_prep_modal_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$vehicleTitle · ${Formatters.price(vehiclePrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. State Selector
            Text(
                text = "1. Buyer Registration State",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            SearchableJurisdictionStateRow(
                selectedStateCode = stateRule.stateCode,
                onStateSelected = { code ->
                    val st = JurisdictionRegistrationEngine.stateRule(code)
                    val firstCounty = st.counties.first()
                    val firstCity = firstCounty.cities.first()
                    onDraftChange(
                        draft.copy(
                            stateCode = st.stateCode,
                            countyName = firstCounty.countyName,
                            cityName = firstCity.cityName,
                            transitDurationDays = draft.transitDurationDays.coerceIn(1, st.tempPermitMaxDays)
                        )
                    )
                },
                testTagPrefix = "reg_state_chip"
            )

            // 2. County & City Selectors (automatic local fees & rules)
            Text(
                text = "2. County / Parish & City Fees",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stateRule.counties.forEach { county ->
                    FilterChip(
                        selected = county.countyName == countyRule.countyName,
                        onClick = {
                            onDraftChange(
                                draft.copy(
                                    countyName = county.countyName,
                                    cityName = county.cities.first().cityName
                                )
                            )
                        },
                        label = { Text(county.countyName) },
                        modifier = Modifier.testTag("reg_county_chip_${county.countyName}")
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                countyRule.cities.forEach { city ->
                    FilterChip(
                        selected = city.cityName == breakdown.cityRule.cityName,
                        onClick = {
                            onDraftChange(draft.copy(cityName = city.cityName))
                        },
                        label = { Text("${city.cityName} (+${Formatters.price(city.cityFeeUsd)})") },
                        modifier = Modifier.testTag("reg_city_chip_${city.cityName}")
                    )
                }
            }

            // Verified Statutory Profile, Deep Tier Flags, Odometer Rule & Official DMV Portal
            StatutoryComplianceProfileCard(
                stateRule = stateRule,
                countyRule = countyRule,
                initialModelYear = com.example.data.model.StatutoryTitlingCatalog.extractModelYear(vehicleTitle)
            )

            // 3. First-Time vs Replacement Title & Registration
            Text(
                text = stringResource(R.string.reg_prep_title_service_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TitleServiceType.entries.forEach { service ->
                    FilterChip(
                        selected = draft.titleServiceType == service,
                        onClick = { onDraftChange(draft.copy(titleServiceType = service)) },
                        leadingIcon = if (draft.titleServiceType == service) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(service.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reg_title_service_${service.key}")
                    )
                }
            }

            // 4. Verified Online Notary (RON)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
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
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "${stringResource(R.string.reg_prep_notary_title)} (+${Formatters.price(stateRule.onlineNotaryFeeUsd)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.reg_prep_notary_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.includeOnlineNotary,
                            onCheckedChange = { enabled ->
                                onDraftChange(draft.copy(includeOnlineNotary = enabled))
                            },
                            modifier = Modifier.testTag("reg_online_notary_switch")
                        )
                    }
                    Text(
                        text = stateRule.onlineNotaryRuleSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (draft.includeOnlineNotary) {
                        OutlinedTextField(
                            value = draft.onlineNotaryNote,
                            onValueChange = { note ->
                                onDraftChange(draft.copy(onlineNotaryNote = note.take(120)))
                            },
                            label = { Text("Online Notary window / note (optional)") },
                            placeholder = { Text("e.g., Ready for 5 PM video notary session") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_notary_note_input")
                        )
                    }
                }
            }

            // 5. Printable Private Transit Pass & Insurance Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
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
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.reg_prep_transit_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${stateRule.tempPermitRuleName} (max ${stateRule.tempPermitMaxDays} days)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.includePrintableTransitPass,
                            onCheckedChange = { enabled ->
                                onDraftChange(draft.copy(includePrintableTransitPass = enabled))
                            },
                            modifier = Modifier.testTag("reg_transit_pass_switch")
                        )
                    }

                    if (draft.includePrintableTransitPass) {
                        Text(
                            text = "Pass Window (Validated for ${stateRule.stateCode}, max ${stateRule.tempPermitMaxDays}d)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dayPresets.forEach { days ->
                                FilterChip(
                                    selected = breakdown.validPermitDays == days,
                                    onClick = { onDraftChange(draft.copy(transitDurationDays = days)) },
                                    label = { Text("$days ${if (days == 1) "day" else "days"}") },
                                    modifier = Modifier.testTag("reg_permit_days_$days")
                                )
                            }
                        }
                        Text(
                            text = stateRule.tempPermitRequirements,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // 6. Secondary Title Holder & Family / Child Co-Owner (Free Local Feature)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_secondary_holder_section")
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FamilyRestroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.secondary_holder_section_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.tertiary
                                    ) {
                                        Text(
                                            text = "FREE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.secondary_holder_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.secondaryHolder.enabled,
                            onCheckedChange = { enabled ->
                                onDraftChange(
                                    draft.copy(
                                        secondaryHolder = draft.secondaryHolder.copy(enabled = enabled)
                                    )
                                )
                            },
                            modifier = Modifier.testTag("reg_secondary_holder_switch")
                        )
                    }

                    AnimatedVisibility(visible = draft.secondaryHolder.enabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.secondaryHolder.fullName,
                                onValueChange = { name ->
                                    onDraftChange(
                                        draft.copy(
                                            secondaryHolder = draft.secondaryHolder.copy(fullName = name.take(80))
                                        )
                                    )
                                },
                                label = { Text(stringResource(R.string.secondary_holder_name_label)) },
                                placeholder = { Text(stringResource(R.string.secondary_holder_name_placeholder)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_secondary_holder_name_input")
                            )

                            // Quick Relationship Presets
                            Text(
                                text = stringResource(R.string.secondary_holder_relationship_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            val relPresets = listOf("Child / Minor", "Spouse / Partner", "Parent / Relative", "Co-Buyer")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                relPresets.forEach { rel ->
                                    FilterChip(
                                        selected = draft.secondaryHolder.relationship == rel,
                                        onClick = {
                                            val isMinor = rel == "Child / Minor"
                                            onDraftChange(
                                                draft.copy(
                                                    secondaryHolder = draft.secondaryHolder.copy(
                                                        relationship = rel,
                                                        isMinorOrChild = isMinor || draft.secondaryHolder.isMinorOrChild
                                                    )
                                                )
                                            )
                                        },
                                        label = { Text(rel) },
                                        modifier = Modifier.testTag("reg_secondary_rel_$rel")
                                    )
                                }
                            }

                            // Minor / Child Under 18 Switch
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChildCare,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = stringResource(R.string.secondary_holder_minor_switch),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Adult guardian or co-signature may be required by state DMV",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = draft.secondaryHolder.isMinorOrChild,
                                        onCheckedChange = { isMinor ->
                                            onDraftChange(
                                                draft.copy(
                                                    secondaryHolder = draft.secondaryHolder.copy(isMinorOrChild = isMinor)
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("reg_secondary_minor_switch")
                                    )
                                }
                            }

                            // Title Vesting Mode Selection
                            Text(
                                text = stringResource(R.string.secondary_holder_vesting_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SecondaryTitleVestingMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = draft.secondaryHolder.vestingMode == mode,
                                        onClick = {
                                            onDraftChange(
                                                draft.copy(
                                                    secondaryHolder = draft.secondaryHolder.copy(vestingMode = mode)
                                                )
                                            )
                                        },
                                        label = { Text(mode.shortLabel) },
                                        modifier = Modifier.testTag("reg_vesting_chip_${mode.key}")
                                    )
                                }
                            }

                            if (draft.secondaryHolder.vestingMode == SecondaryTitleVestingMode.JOINT_CO_OWNER) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = draft.secondaryHolder.jointJoiner == "OR",
                                        onClick = {
                                            onDraftChange(
                                                draft.copy(
                                                    secondaryHolder = draft.secondaryHolder.copy(jointJoiner = "OR")
                                                )
                                            )
                                        },
                                        label = { Text("OR (Survivorship)") },
                                        modifier = Modifier.weight(1f).testTag("reg_joiner_or")
                                    )
                                    FilterChip(
                                        selected = draft.secondaryHolder.jointJoiner == "AND",
                                        onClick = {
                                            onDraftChange(
                                                draft.copy(
                                                    secondaryHolder = draft.secondaryHolder.copy(jointJoiner = "AND")
                                                )
                                            )
                                        },
                                        label = { Text("AND (Dual Sign)") },
                                        modifier = Modifier.weight(1f).testTag("reg_joiner_and")
                                    )
                                }
                            }

                            Text(
                                text = draft.secondaryHolder.vestingMode.legalSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Adult Custodian / Parent Co-Signer input if Minor or Guardian Hold
                            if (draft.secondaryHolder.isMinorOrChild || draft.secondaryHolder.vestingMode == SecondaryTitleVestingMode.GUARDIAN_HOLD) {
                                OutlinedTextField(
                                    value = draft.secondaryHolder.custodianName,
                                    onValueChange = { custodian ->
                                        onDraftChange(
                                            draft.copy(
                                                secondaryHolder = draft.secondaryHolder.copy(custodianName = custodian.take(80))
                                            )
                                        )
                                    },
                                    label = { Text(stringResource(R.string.secondary_holder_custodian_label)) },
                                    placeholder = { Text(stringResource(R.string.secondary_holder_custodian_placeholder)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reg_secondary_custodian_input")
                                )
                            }

                            // State Minor Title Legal Advisory Box
                            val advisory = breakdown.secondaryHolderAdvisory
                            if (advisory != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${stateRule.stateName} (${stateRule.stateCode}) Title Guidance",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = advisory,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = draft.secondaryHolder.purposeNote,
                                onValueChange = { note ->
                                    onDraftChange(
                                        draft.copy(
                                            secondaryHolder = draft.secondaryHolder.copy(purposeNote = note.take(120))
                                        )
                                    )
                                },
                                label = { Text(stringResource(R.string.secondary_holder_purpose_label)) },
                                placeholder = { Text(stringResource(R.string.secondary_holder_purpose_placeholder)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_secondary_purpose_input")
                            )

                            Text(
                                text = stringResource(R.string.secondary_holder_disclaimer),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 7. Itemized Closing & Registration Fee Ledger
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${stateRule.dmvAgencyName} · Fee & Rule Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FeeLineItem(
                        label = "${draft.titleServiceType.shortLabel} Title Fee",
                        value = Formatters.price(breakdown.titleOrReplacementFeeUsd)
                    )
                    FeeLineItem(
                        label = if (draft.titleServiceType == TitleServiceType.FIRST_TIME) {
                            "${stateRule.stateCode} Base Registration"
                        } else {
                            "${stateRule.stateCode} Replacement Sticker"
                        },
                        value = Formatters.price(breakdown.stateRegistrationFeeUsd)
                    )
                    FeeLineItem(
                        label = "${countyRule.countyName} & ${breakdown.cityRule.cityName} Fees",
                        value = Formatters.price(breakdown.countyAndCityLocalFeeUsd)
                    )
                    FeeLineItem(
                        label = if (draft.titleServiceType == TitleServiceType.FIRST_TIME) {
                            "Est. State + Local Tax (${String.format("%.2f", breakdown.combinedTaxPercent).trimEnd('0').trimEnd('.')}%)"
                        } else {
                            "Sales Tax (Waived on Replacement)"
                        },
                        value = Formatters.price(breakdown.estimatedSalesTaxUsd)
                    )
                    if (draft.includeOnlineNotary) {
                        FeeLineItem(
                            label = "Verified Online Notary (RON)",
                            value = Formatters.price(breakdown.onlineNotaryFeeUsd)
                        )
                    }
                    if (draft.includePrintableTransitPass) {
                        FeeLineItem(
                            label = "${breakdown.validPermitDays}-Day Permit Est. Fee",
                            value = Formatters.price(breakdown.transitPermitFeeUsd)
                        )
                    }
                    if (draft.secondaryHolder.isValid) {
                        FeeLineItem(
                            label = "Secondary Title Holder (${draft.secondaryHolder.vestingMode.shortLabel})",
                            value = "$0.00 (Free)"
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Est. Reg, Tax & Transfer Fees",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.price(breakdown.totalEstimatedClosingFeesUsd),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    breakdown.checklistItems.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.reg_prep_compliance_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Action Buttons
            if (draft.includePrintableTransitPass) {
                Button(
                    onClick = onOpenPrintablePass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reg_sheet_preview_print_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Preview, Print & Save Transit Pass PDF")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onShareToChat != null) {
                    FilledTonalButton(
                        onClick = onShareToChat,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reg_sheet_share_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reg_prep_share_chat_cta))
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("reg_sheet_done_button")
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun FeeLineItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
