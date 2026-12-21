package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.SellerLegalRequirement
import com.example.data.model.SellerTitlePrep
import com.example.data.model.TitleComplianceTier
import com.example.data.model.TitleDeadlineEngine
import com.example.data.model.TitleDeadlineItem
import com.example.data.model.TitleReadinessStatus
import com.example.data.notification.TitleReminderScheduler
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

private val HubProgressSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMedium
)

private val HubOffsetSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMedium
)

private val HubExpandSpring = spring<IntSize>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMedium
)

private val HubColorSpring = spring<Color>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

@Composable
private fun animatedReadinessColor(status: TitleReadinessStatus, label: String): Color {
    val target = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.tertiary
        TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
        TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.secondary
    }
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = HubColorSpring,
        label = label
    )
    return color
}

@Composable
private fun animatedReadinessTrackColor(status: TitleReadinessStatus, label: String): Color {
    val target = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    }
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = HubColorSpring,
        label = label
    )
    return color
}

@Composable
fun AnimatedRollingReadinessCounter(
    verifiedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    delimiter: String = " of ",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleSmall,
    countColor: Color = MaterialTheme.colorScheme.onSurface,
    suffixColor: Color = countColor
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = verifiedCount,
            transitionSpec = {
                if (targetState >= initialState) {
                    (slideInVertically(animationSpec = HubOffsetSpring) { height -> height } + fadeIn())
                        .togetherWith(
                            slideOutVertically(animationSpec = HubOffsetSpring) { height -> -height } + fadeOut()
                        )
                } else {
                    (slideInVertically(animationSpec = HubOffsetSpring) { height -> -height } + fadeIn())
                        .togetherWith(
                            slideOutVertically(animationSpec = HubOffsetSpring) { height -> height } + fadeOut()
                        )
                }.using(SizeTransform(clip = true))
            },
            label = "rolling_readiness_digit"
        ) { targetCount ->
            Text(
                text = targetCount.toString(),
                style = style.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = countColor,
                maxLines = 1
            )
        }
        Text(
            text = "$delimiter$totalCount$suffix",
            style = style.copy(fontFeatureSettings = "tnum"),
            color = suffixColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LegalComplianceDisclaimerBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("first_time_title_legal_disclaimer_banner")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.seller_mso_legal_disclaimer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun TitleTierBadgePill(
    tier: TitleComplianceTier,
    verified: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = when (verified) {
        true -> MaterialTheme.colorScheme.tertiaryContainer
        false -> MaterialTheme.colorScheme.secondaryContainer
        null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    }
    val fgColor = when (verified) {
        true -> MaterialTheme.colorScheme.onTertiaryContainer
        false -> MaterialTheme.colorScheme.onSecondaryContainer
        null -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (verified != null) {
                Icon(
                    imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = tier.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TitleReadinessStatusPill(
    status: TitleReadinessStatus,
    verifiedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val targetBgColor = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.tertiaryContainer
        TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer
        TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.secondaryContainer
    }
    val targetFgColor = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.onTertiaryContainer
        TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.onPrimaryContainer
        TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val bgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = HubColorSpring,
        label = "status_pill_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = targetFgColor,
        animationSpec = HubColorSpring,
        label = "status_pill_fg"
    )
    val statusPrefix = when (status) {
        TitleReadinessStatus.VERIFIED_READY -> "Verified Ready ("
        TitleReadinessStatus.IN_PROGRESS -> "In Progress ("
        TitleReadinessStatus.DRAFT -> "Action Needed ("
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when (status) {
                    TitleReadinessStatus.VERIFIED_READY -> Icons.Rounded.VerifiedUser
                    TitleReadinessStatus.IN_PROGRESS -> Icons.Rounded.AssignmentTurnedIn
                    TitleReadinessStatus.DRAFT -> Icons.Rounded.WarningAmber
                },
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = statusPrefix,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedRollingReadinessCounter(
                    verifiedCount = verifiedCount,
                    totalCount = totalCount,
                    delimiter = "/",
                    suffix = ")",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    countColor = fgColor,
                    suffixColor = fgColor
                )
            }
        }
    }
}

@Composable
fun CreateListingFirstTimeMsoCard(
    enabled: Boolean,
    prep: SellerTitlePrep,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdatePrep: (SellerTitlePrep) -> Unit,
    onOpenChecklist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(prep) { FirstTimeTitleComplianceEngine.evaluate(prep) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (summary.totalCount > 0) {
            summary.verifiedCount.toFloat() / summary.totalCount.toFloat()
        } else 0f,
        animationSpec = HubProgressSpring,
        label = "create_mso_progress"
    )
    val createIndicatorColor = animatedReadinessColor(summary.status, "create_mso_indicator")
    val createTrackColor = animatedReadinessTrackColor(summary.status, "create_mso_track")
    var showDmvPacketDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("create_listing_mso_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.seller_mso_create_toggle_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.seller_mso_create_toggle_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("create_listing_mso_switch")
                )
            }

            AnimatedVisibility(
                visible = enabled,
                enter = expandVertically(spring()) + fadeIn(),
                exit = shrinkVertically(spring()) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider()

                    // Compact State -> County -> City Jurisdiction Picker
                    Text(
                        text = "Jurisdiction (State → County → City)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SearchableJurisdictionStateRow(
                        selectedStateCode = summary.stateRule.stateCode,
                        onStateSelected = { code ->
                            onUpdatePrep(
                                FirstTimeTitleComplianceEngine.changeState(prep, code)
                            )
                        },
                        testTagPrefix = "create_mso_state_chip"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summary.stateRule.counties.forEach { county ->
                            FilterChip(
                                selected = summary.countyRule.countyName == county.countyName,
                                onClick = {
                                    onUpdatePrep(
                                        FirstTimeTitleComplianceEngine.changeCounty(prep, county.countyName)
                                    )
                                },
                                label = { Text(county.countyName) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_mso_county_chip_${county.countyName}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summary.countyRule.cities.forEach { city ->
                            FilterChip(
                                selected = summary.cityRule.cityName == city.cityName,
                                onClick = {
                                    onUpdatePrep(
                                        FirstTimeTitleComplianceEngine.changeCity(prep, city.cityName)
                                    )
                                },
                                label = { Text(city.cityName) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_mso_city_chip_${city.cityName}")
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedRollingReadinessCounter(
                                    verifiedCount = summary.verifiedCount,
                                    totalCount = summary.totalCount,
                                    delimiter = " of ",
                                    suffix = " legal checks verified",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    countColor = createIndicatorColor,
                                    suffixColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                TitleReadinessStatusPill(
                                    status = summary.status,
                                    verifiedCount = summary.verifiedCount,
                                    totalCount = summary.totalCount
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = createIndicatorColor,
                                trackColor = createTrackColor
                            )
                            Text(
                                text = "${summary.cityRule.cityName} · ${summary.countyRule.countyName} · ${summary.stateRule.stateCode} — Est. initial fees: ${Formatters.price(summary.estimatedFirstTimeFeesUsd)} + ${formatTaxPct(summary.combinedTaxPercent)} tax",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenChecklist,
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("create_listing_open_mso_checklist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AssignmentTurnedIn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.seller_mso_open_checklist_cta),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { showDmvPacketDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("create_listing_mso_pdf_packet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Print,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("PDF Packet", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showDmvPacketDialog) {
        DmvPacketExportDialog(
            prep = prep,
            onDismiss = { showDmvPacketDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellerFirstTimeTitleChecklistSheet(
    initialPrep: SellerTitlePrep,
    allowEditingVehicleTitle: Boolean,
    isSaving: Boolean,
    saveButtonLabel: String,
    onToggleItem: ((SellerTitlePrep, String, String?) -> Unit)? = null,
    onSave: (SellerTitlePrep) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var workingPrep by remember(initialPrep) {
        mutableStateOf(FirstTimeTitleComplianceEngine.normalizePrep(initialPrep))
    }
    var vehicleTitleInput by remember(initialPrep) { mutableStateOf(initialPrep.vehicleTitle) }
    var vinInput by remember(initialPrep) { mutableStateOf(initialPrep.vin.orEmpty()) }
    var msoHintInput by remember(initialPrep) { mutableStateOf(initialPrep.msoNumberHint.orEmpty()) }
    var itemNotesInput by remember(initialPrep) { mutableStateOf(initialPrep.itemNotes) }
    var expandedReqId by remember { mutableStateOf<String?>(null) }
    var showDmvPacketDialog by remember { mutableStateOf(false) }
    var showScheduleDeadlineSheet by remember { mutableStateOf(false) }
    val prepDeadlines = remember(workingPrep) { TitleDeadlineEngine.parseDeadlines(workingPrep) }

    val evaluated = remember(workingPrep) { FirstTimeTitleComplianceEngine.evaluate(workingPrep) }
    val progressRatio by animateFloatAsState(
        targetValue = if (evaluated.totalCount > 0) {
            evaluated.verifiedCount.toFloat() / evaluated.totalCount.toFloat()
        } else 0f,
        animationSpec = HubProgressSpring,
        label = "sheet_mso_progress"
    )
    val sheetIndicatorColor = animatedReadinessColor(evaluated.status, "sheet_mso_indicator")
    val sheetTrackColor = animatedReadinessTrackColor(evaluated.status, "sheet_mso_track")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("seller_mso_checklist_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Permanent non-dismissible legal disclaimer banner at top of checklist
            LegalComplianceDisclaimerBanner()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.seller_mso_sheet_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "New MSO / MCO & never-before-titled vehicles (excludes used transfers & duplicate titles)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TitleReadinessStatusPill(
                    status = evaluated.status,
                    verifiedCount = evaluated.verifiedCount,
                    totalCount = evaluated.totalCount
                )
            }

            if (allowEditingVehicleTitle) {
                OutlinedTextField(
                    value = vehicleTitleInput,
                    onValueChange = { vehicleTitleInput = it.take(120) },
                    label = { Text("Vehicle Title (Year Make Model)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mso_vehicle_title_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = msoHintInput,
                    onValueChange = { msoHintInput = it.take(20) },
                    label = { Text("MSO Hint (Last 6 chars)") },
                    placeholder = { Text("e.g. 992140") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mso_reference_input")
                )
                OutlinedTextField(
                    value = vinInput,
                    onValueChange = { vinInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(17) },
                    label = { Text("17-Char VIN (Optional)") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mso_vin_input")
                )
            }

            // State -> County -> City Jurisdiction Picker
            Text(
                text = "Filing Jurisdiction (State → County → City)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            SearchableJurisdictionStateRow(
                selectedStateCode = evaluated.stateRule.stateCode,
                onStateSelected = { code ->
                    workingPrep = FirstTimeTitleComplianceEngine.changeState(workingPrep, code)
                },
                testTagPrefix = "mso_state_chip"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                evaluated.stateRule.counties.forEach { county ->
                    val selected = evaluated.countyRule.countyName == county.countyName
                    FilterChip(
                        selected = selected,
                        onClick = {
                            workingPrep = FirstTimeTitleComplianceEngine.changeCounty(workingPrep, county.countyName)
                        },
                        label = { Text(county.countyName) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mso_county_chip_${county.countyName}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                evaluated.countyRule.cities.forEach { city ->
                    val selected = evaluated.cityRule.cityName == city.cityName
                    FilterChip(
                        selected = selected,
                        onClick = {
                            workingPrep = FirstTimeTitleComplianceEngine.changeCity(workingPrep, city.cityName)
                        },
                        label = { Text(city.cityName) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mso_city_chip_${city.cityName}")
                    )
                }
            }

            // Verified Statutory Profile, Deep Tier Flags, Odometer Rule & Official DMV Portal
            StatutoryComplianceProfileCard(
                stateRule = evaluated.stateRule,
                countyRule = evaluated.countyRule,
                initialModelYear = com.example.data.model.StatutoryTitlingCatalog.extractModelYear(workingPrep.vehicleTitle)
            )

            // Readiness Count & Fee Summary Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedRollingReadinessCounter(
                            verifiedCount = evaluated.verifiedCount,
                            totalCount = evaluated.totalCount,
                            delimiter = " of ",
                            suffix = " checks verified",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = SpaceGroteskFontFamily
                            ),
                            countColor = sheetIndicatorColor,
                            suffixColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "Est. Fees: ${Formatters.price(evaluated.estimatedFirstTimeFeesUsd)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = sheetIndicatorColor,
                        trackColor = sheetTrackColor
                    )
                    Text(
                        text = "${evaluated.stateRule.dmvAgencyName} · ${evaluated.countyRule.countyName} · ${evaluated.cityRule.cityName} (${formatTaxPct(evaluated.combinedTaxPercent)} combined tax)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TitleComplianceTier.entries.forEach { tier ->
                            TitleTierBadgePill(
                                tier = tier,
                                verified = evaluated.tierVerified(tier)
                            )
                        }
                    }
                }
            }

            // Quick Actions: Printable DMV Packet & Schedule Appointment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { showDmvPacketDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mso_sheet_print_packet_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print DMV Packet")
                }

                FilledTonalButton(
                    onClick = { showScheduleDeadlineSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mso_sheet_schedule_deadline_button")
                ) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Schedule Deadline")
                }
            }

            // Scheduled Deadlines for this Vehicle (if any)
            if (prepDeadlines.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Scheduled Deadlines & Alerts (24h & 2h before)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        prepDeadlines.forEach { dl ->
                            val (urgency, isWarn) = TitleDeadlineEngine.urgencyLabel(dl.targetEpochMs, dl.completed)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = dl.completed,
                                        onCheckedChange = {
                                            val updated = TitleDeadlineEngine.toggleDeadline(workingPrep, dl.id)
                                            workingPrep = updated
                                            itemNotesInput = updated.itemNotes
                                            if (updated.effectivePrepId().isNotBlank() && onToggleItem != null) {
                                                onToggleItem(updated, dl.id, null)
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                    Column {
                                        Text(
                                            text = dl.title,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (dl.completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${TitleDeadlineEngine.formatDate(dl.targetEpochMs)} at ${TitleDeadlineEngine.formatTime(dl.targetEpochMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isWarn) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = urgency,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isWarn) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Requirements grouped by MSO / VIN Verification, State Law, County Rules, City Guidelines
            TitleComplianceTier.entries.forEach { tier ->
                val tierItems = evaluated.requirements.filter { it.tier == tier }
                if (tierItems.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tier.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TitleTierBadgePill(
                            tier = tier,
                            verified = evaluated.tierVerified(tier)
                        )
                    }
                    tierItems.forEach { req ->
                        val isChecked = evaluated.validCompletedIds.contains(req.id)
                        val isExpanded = expandedReqId == req.id
                        RequirementChecklistRow(
                            requirement = req,
                            checked = isChecked,
                            expanded = isExpanded,
                            itemNote = itemNotesInput[req.id].orEmpty(),
                            onItemNoteChange = { updatedNote ->
                                val nextMap = if (updatedNote.isBlank()) {
                                    itemNotesInput - req.id
                                } else {
                                    itemNotesInput + (req.id to updatedNote.take(250))
                                }
                                itemNotesInput = nextMap
                                workingPrep = workingPrep.copy(itemNotes = nextMap)
                            },
                            onToggleChecked = {
                                val nextIds = if (isChecked) {
                                    workingPrep.completedItemIds - req.id
                                } else {
                                    workingPrep.completedItemIds + req.id
                                }
                                val nextWorking = FirstTimeTitleComplianceEngine.normalizePrep(
                                    workingPrep.copy(
                                        vehicleTitle = vehicleTitleInput.trim().ifBlank { workingPrep.vehicleTitle },
                                        vin = vinInput.trim().takeIf { it.isNotEmpty() },
                                        msoNumberHint = msoHintInput.trim().takeIf { it.isNotEmpty() },
                                        completedItemIds = nextIds,
                                        itemNotes = itemNotesInput
                                    )
                                )
                                workingPrep = nextWorking
                                if (nextWorking.effectivePrepId().isNotBlank() && onToggleItem != null) {
                                    onToggleItem(nextWorking, req.id, itemNotesInput[req.id])
                                }
                            },
                            onToggleExpand = {
                                expandedReqId = if (isExpanded) null else req.id
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        val finalPrep = FirstTimeTitleComplianceEngine.normalizePrep(
                            workingPrep.copy(
                                vehicleTitle = vehicleTitleInput.trim().ifBlank { "First-Time MSO Vehicle" },
                                vin = vinInput.trim().takeIf { it.isNotEmpty() },
                                msoNumberHint = msoHintInput.trim().takeIf { it.isNotEmpty() },
                                itemNotes = itemNotesInput
                            )
                        )
                        onSave(finalPrep)
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.6f)
                        .minimumInteractiveComponentSize()
                        .testTag("mso_save_checklist_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(saveButtonLabel)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        if (showDmvPacketDialog) {
            val livePacketPrep = FirstTimeTitleComplianceEngine.normalizePrep(
                workingPrep.copy(
                    vehicleTitle = vehicleTitleInput.trim().ifBlank { workingPrep.vehicleTitle },
                    vin = vinInput.trim().takeIf { it.isNotEmpty() },
                    msoNumberHint = msoHintInput.trim().takeIf { it.isNotEmpty() },
                    itemNotes = itemNotesInput
                )
            )
            DmvPacketExportDialog(
                prep = livePacketPrep,
                onDismiss = { showDmvPacketDialog = false }
            )
        }

        if (showScheduleDeadlineSheet) {
            ScheduleDeadlineBottomSheet(
                preps = listOf(workingPrep),
                initialPrepId = workingPrep.effectivePrepId(),
                defaultEpochMs = System.currentTimeMillis() + 86400000L * 3,
                onSave = { _, deadline ->
                    val updated = TitleDeadlineEngine.saveDeadline(workingPrep, deadline)
                    workingPrep = updated
                    itemNotesInput = updated.itemNotes
                    TitleReminderScheduler.scheduleReminders(
                        context = context,
                        reminderId = deadline.reminderRequestCode(),
                        targetMillis = deadline.targetEpochMs,
                        title = deadline.title,
                        vehicleTitle = workingPrep.vehicleTitle
                    )
                    Toast.makeText(context, "Reminder set: 24h & 2h alerts scheduled", Toast.LENGTH_SHORT).show()
                    showScheduleDeadlineSheet = false
                },
                onDismiss = { showScheduleDeadlineSheet = false }
            )
        }
    }
}

@Composable
private fun RequirementChecklistRow(
    requirement: SellerLegalRequirement,
    checked: Boolean,
    expanded: Boolean,
    itemNote: String,
    onItemNoteChange: (String) -> Unit,
    onToggleChecked: () -> Unit,
    onToggleExpand: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (checked) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggleChecked)
            .testTag("mso_req_row_${requirement.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleChecked() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mso_req_checkbox_${requirement.id}")
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TitleTierBadgePill(
                        tier = requirement.tier,
                        verified = checked
                    )
                    Text(
                        text = requirement.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = requirement.formOrCodeRef,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Hide guideline" else "Show guideline"
                    )
                }
            }

            if (!checked && !requirement.cautionNote.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp, end = 8.dp, top = 4.dp, bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = requirement.cautionNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring()) + fadeIn(),
                exit = shrinkVertically(spring()) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = requirement.guidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = itemNote,
                        onValueChange = onItemNoteChange,
                        label = { Text("Verification note (optional)") },
                        placeholder = { Text("Date, verifier office, or receipt reference") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mso_req_note_${requirement.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun SellerTitlePrepHubCard(
    preps: List<SellerTitlePrep>,
    onStartNewPrep: () -> Unit,
    onOpenPrep: (SellerTitlePrep) -> Unit,
    onDeletePrep: (SellerTitlePrep) -> Unit,
    onToggleItem: ((SellerTitlePrep, String) -> Unit)? = null,
    onSaveDeadline: ((SellerTitlePrep, TitleDeadlineItem) -> Unit)? = null,
    onDeleteDeadline: ((SellerTitlePrep, String) -> Unit)? = null,
    onToggleDeadlineDone: ((SellerTitlePrep, String) -> Unit)? = null,
    defaultStateCode: String = "CA",
    closingRooms: List<com.example.data.model.ClosingRoom> = emptyList(),
    activeConversations: List<com.example.data.model.Conversation> = emptyList(),
    currentUserId: String = "",
    onSaveClosingRoom: ((com.example.data.model.ClosingRoom, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expandedInlinePrepId by remember { mutableStateOf<String?>(null) }
    var showCalendarView by remember { mutableStateOf(false) }
    var prepForDmvPacket by remember { mutableStateOf<SellerTitlePrep?>(null) }
    var showComparisonSheet by remember { mutableStateOf(false) }
    var showClosingWizardSheet by remember { mutableStateOf(false) }
    var wizardOriginPreset by remember { mutableStateOf("CA") }
    var wizardDestPreset by remember { mutableStateOf("KY") }
    var wizardPricePreset by remember { mutableStateOf(18_000L) }
    var activeQuickFilter by rememberSaveable { mutableStateOf(ComplianceQuickFilter.ALL) }
    val initialLookupState = preps.firstOrNull()?.stateCode?.uppercase(Locale.US)
        ?: defaultStateCode.uppercase(Locale.US).ifBlank { "CA" }
    var quickLookupStateCode by rememberSaveable(initialLookupState) { mutableStateOf(initialLookupState) }
    val allHubDeadlines = remember(preps) { TitleDeadlineEngine.parseAllDeadlines(preps) }
    val pendingDeadlinesCount = remember(allHubDeadlines) { allHubDeadlines.count { !it.completed } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_seller_mso_hub_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.seller_mso_title_hub_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.seller_mso_title_hub_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (preps.isNotEmpty()) {
                        TextButton(
                            onClick = { showCalendarView = !showCalendarView },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_toggle_calendar_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showCalendarView) "Cards" else "Calendar ($pendingDeadlinesCount)")
                        }
                    }
                    TextButton(
                        onClick = onStartNewPrep,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_add_mso_prep_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            // Permanent non-dismissible disclaimer banner at top of Seller Hub
            LegalComplianceDisclaimerBanner()

            // Quick-filter toggle to inspect state-specific notary, inspection & odometer rules instantly
            ComplianceQuickFilterToggleBar(
                selectedFilter = activeQuickFilter,
                onSelectFilter = { selected ->
                    activeQuickFilter = if (selected == activeQuickFilter && selected != ComplianceQuickFilter.ALL) {
                        ComplianceQuickFilter.ALL
                    } else {
                        selected
                    }
                }
            )

            AnimatedVisibility(
                visible = activeQuickFilter != ComplianceQuickFilter.ALL,
                enter = expandVertically(HubExpandSpring) + fadeIn(),
                exit = shrinkVertically(HubExpandSpring) + fadeOut()
            ) {
                ComplianceQuickFilterDetailCard(
                    filter = activeQuickFilter,
                    selectedStateCode = quickLookupStateCode,
                    preps = preps,
                    onSelectState = { code -> quickLookupStateCode = code }
                )
            }

            // Guided Tools Strip: Origin vs Destination Comparison & Closing Wizard (Unified Binder PDF)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showComparisonSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hub_compare_states_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Compare States", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = {
                        wizardOriginPreset = quickLookupStateCode
                        wizardDestPreset = if (quickLookupStateCode == "KY") "CA" else "KY"
                        wizardPricePreset = 18_000L
                        showClosingWizardSheet = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hub_closing_wizard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AssignmentTurnedIn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Closing Wizard", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (showCalendarView && preps.isNotEmpty() && onSaveDeadline != null && onDeleteDeadline != null && onToggleDeadlineDone != null) {
                TitleDeadlineCalendarView(
                    preps = preps,
                    onSaveDeadline = onSaveDeadline,
                    onDeleteDeadline = onDeleteDeadline,
                    onToggleDeadlineDone = onToggleDeadlineDone
                )
            }

            if (preps.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Selling a new MSO/MCO or never-before-titled vehicle?",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Track initial Certificate of Title, VIN verification, and first-time plate readiness across state, county, and city laws.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onStartNewPrep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("profile_start_mso_prep_cta")
                        ) {
                            Text(stringResource(R.string.seller_mso_start_checklist_cta))
                        }
                    }
                }
            } else {
                val evaluatedPairs = remember(preps) {
                    preps.map { prep -> prep to FirstTimeTitleComplianceEngine.evaluate(prep) }
                }
                val totalVerified = evaluatedPairs.sumOf { it.second.verifiedCount }
                val totalChecks = evaluatedPairs.sumOf { it.second.totalCount }
                val readyVehicles = evaluatedPairs.count { it.second.status == TitleReadinessStatus.VERIFIED_READY }
                val aggregateStatus = when {
                    readyVehicles == preps.size -> TitleReadinessStatus.VERIFIED_READY
                    totalVerified > 0 -> TitleReadinessStatus.IN_PROGRESS
                    else -> TitleReadinessStatus.DRAFT
                }
                val aggregateProgress by animateFloatAsState(
                    targetValue = if (totalChecks > 0) {
                        totalVerified.toFloat() / totalChecks.toFloat()
                    } else 0f,
                    animationSpec = HubProgressSpring,
                    label = "hub_aggregate_progress"
                )
                val aggregateColor = animatedReadinessColor(aggregateStatus, "hub_aggregate_color")
                val aggregateTrackColor = animatedReadinessTrackColor(aggregateStatus, "hub_aggregate_track")
                val aggregateContainerTarget = when (aggregateStatus) {
                    TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
                    TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                    TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
                }
                val aggregateContainerColor by animateColorAsState(
                    targetValue = aggregateContainerTarget,
                    animationSpec = HubColorSpring,
                    label = "hub_aggregate_container"
                )

                // Aggregate Hub Readiness Meter with rolling counter and low-bounce spring progress
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = aggregateContainerColor,
                    border = BorderStroke(1.dp, aggregateColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_aggregate_readiness_meter")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "OVERALL HUB READINESS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = aggregateColor
                                )
                                AnimatedRollingReadinessCounter(
                                    verifiedCount = totalVerified,
                                    totalCount = totalChecks,
                                    delimiter = " of ",
                                    suffix = " checks verified",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    countColor = aggregateColor,
                                    suffixColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                color = aggregateColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$readyVehicles/${preps.size} Ready",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = aggregateColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { aggregateProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = aggregateColor,
                            trackColor = aggregateTrackColor
                        )
                    }
                }

                evaluatedPairs.forEach { (prep, summary) ->
                    val prepId = prep.effectivePrepId()
                    val isInlineExpanded = expandedInlinePrepId == prepId
                    val animatedProgress by animateFloatAsState(
                        targetValue = if (summary.totalCount > 0) {
                            summary.verifiedCount.toFloat() / summary.totalCount.toFloat()
                        } else 0f,
                        animationSpec = HubProgressSpring,
                        label = "hub_prep_progress_$prepId"
                    )
                    val itemColor = animatedReadinessColor(summary.status, "hub_item_color_$prepId")
                    val itemTrackColor = animatedReadinessTrackColor(summary.status, "hub_item_track_$prepId")
                    val itemBorderColor by animateColorAsState(
                        targetValue = when (summary.status) {
                            TitleReadinessStatus.VERIFIED_READY -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                            TitleReadinessStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            TitleReadinessStatus.DRAFT -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        },
                        animationSpec = HubColorSpring,
                        label = "hub_item_border_$prepId"
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, itemBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenPrep(prep) }
                            .testTag("profile_mso_prep_item_$prepId")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prep.vehicleTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = prep.jurisdictionLabel(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AnimatedRollingReadinessCounter(
                                        verifiedCount = summary.verifiedCount,
                                        totalCount = summary.totalCount,
                                        delimiter = "/",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = SpaceGroteskFontFamily
                                        ),
                                        countColor = itemColor,
                                        suffixColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { onDeletePrep(prep) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete title checklist"
                                        )
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = itemColor,
                                trackColor = itemTrackColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TitleReadinessStatusPill(
                                    status = summary.status,
                                    verifiedCount = summary.verifiedCount,
                                    totalCount = summary.totalCount
                                )
                                Text(
                                    text = if (!prep.listingId.isNullOrBlank()) {
                                        "Synced · Est. ${Formatters.price(summary.estimatedFirstTimeFeesUsd)}"
                                    } else {
                                        "Est. ${Formatters.price(summary.estimatedFirstTimeFeesUsd)} fees"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (onToggleItem != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            expandedInlinePrepId = if (isInlineExpanded) null else prepId
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("profile_mso_inline_expand_$prepId")
                                    ) {
                                        Icon(
                                            imageVector = if (isInlineExpanded) {
                                                Icons.Rounded.ExpandLess
                                            } else {
                                                Icons.Rounded.ExpandMore
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isInlineExpanded) "Hide Checks" else "Quick Checks")
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = { prepForDmvPacket = prep },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("profile_mso_print_packet_${prepId}")
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF Packet")
                                        }
                                        TextButton(
                                            onClick = { onOpenPrep(prep) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Full Checklist")
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isInlineExpanded,
                                    enter = expandVertically(HubExpandSpring) + fadeIn(),
                                    exit = shrinkVertically(HubExpandSpring) + fadeOut()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        HorizontalDivider()
                                        summary.requirements.forEach { req ->
                                            val checked = summary.validCompletedIds.contains(req.id)
                                            val rowBgColor by animateColorAsState(
                                                targetValue = if (checked) {
                                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                animationSpec = HubColorSpring,
                                                label = "inline_row_bg_${prepId}_${req.id}"
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = rowBgColor,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (checked) {
                                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { onToggleItem(prep, req.id) }
                                                    .testTag("profile_mso_inline_row_${prepId}_${req.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { onToggleItem(prep, req.id) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("profile_mso_inline_checkbox_${prepId}_${req.id}")
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            TitleTierBadgePill(
                                                                tier = req.tier,
                                                                verified = checked
                                                            )
                                                            Text(
                                                                text = req.formOrCodeRef,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Text(
                                                            text = req.title,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = FontWeight.Medium
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (prepForDmvPacket != null) {
        DmvPacketExportDialog(
            prep = prepForDmvPacket!!,
            onDismiss = { prepForDmvPacket = null }
        )
    }

    if (showComparisonSheet) {
        StateComparisonSheet(
            initialOriginState = quickLookupStateCode,
            initialDestinationState = if (quickLookupStateCode == "KY") "CA" else "KY",
            initialModelYear = preps.firstOrNull()?.let {
                com.example.data.model.StatutoryTitlingCatalog.extractModelYear(it.vehicleTitle)
            },
            onLaunchWizard = { origin, dest, _, price ->
                wizardOriginPreset = origin
                wizardDestPreset = dest
                wizardPricePreset = price
                showComparisonSheet = false
                showClosingWizardSheet = true
            },
            onDismiss = { showComparisonSheet = false }
        )
    }

    if (showClosingWizardSheet) {
        val activePrep = preps.firstOrNull()
        val matchingRoom = closingRooms.firstOrNull {
            it.originStateCode.equals(wizardOriginPreset, ignoreCase = true) &&
                it.destinationStateCode.equals(wizardDestPreset, ignoreCase = true)
        }
        TitleClosingWizardSheet(
            initialOriginState = wizardOriginPreset,
            initialDestinationState = wizardDestPreset,
            initialVehicleTitle = activePrep?.vehicleTitle.orEmpty(),
            initialVin = activePrep?.vin.orEmpty(),
            initialSalePriceUsd = wizardPricePreset,
            existingRoom = matchingRoom,
            activeConversations = activeConversations,
            currentUserId = currentUserId,
            onSaveClosingRoom = onSaveClosingRoom,
            onDismiss = { showClosingWizardSheet = false }
        )
    }
}

@Composable
fun FirstTimeTitleListingBadge(
    listing: CarListing,
    modifier: Modifier = Modifier
) {
    val label = listing.titlePrepBadgeLabel() ?: return
    val isReady = listing.isFirstTimeTitleVerifiedReady()
    Surface(
        color = if (isReady) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("car_card_mso_badge_${listing.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                contentDescription = null,
                tint = if (isReady) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isReady) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            val jurisdiction = listing.titlePrepJurisdiction
            if (!jurisdiction.isNullOrBlank()) {
                Text(
                    text = "• $jurisdiction",
                    style = MaterialTheme.typography.labelSmall,
                    color = (if (isReady) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }).copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarDetailFirstTimeTitleCard(
    listing: CarListing,
    isOwner: Boolean,
    ownerPrep: SellerTitlePrep?,
    onOpenChecklist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inferredDraft = remember(listing) {
        JurisdictionRegistrationEngine.defaultDraftForListing(listing)
    }
    val evaluationPrep = remember(ownerPrep, listing, inferredDraft) {
        ownerPrep ?: SellerTitlePrep(
            vehicleTitle = listing.title,
            stateCode = inferredDraft.stateCode,
            countyName = inferredDraft.countyName,
            cityName = inferredDraft.cityName,
            completedItemIds = if (listing.isFirstTimeTitleVerifiedReady()) {
                FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction(
                    inferredDraft.stateCode,
                    inferredDraft.countyName,
                    inferredDraft.cityName
                ).map { it.id }
            } else {
                emptyList()
            },
            readinessStatus = listing.titlePrepStatus ?: TitleReadinessStatus.DRAFT.key,
            verifiedCount = listing.titlePrepVerifiedCount ?: 0,
            totalCount = listing.titlePrepTotalCount ?: 7
        )
    }
    val summary = remember(evaluationPrep) {
        FirstTimeTitleComplianceEngine.evaluate(evaluationPrep)
    }
    val isReady = listing.isFirstTimeTitleVerifiedReady() ||
        summary.status == TitleReadinessStatus.VERIFIED_READY
    val verified = ownerPrep?.verifiedCount ?: listing.titlePrepVerifiedCount ?: summary.verifiedCount
    val total = ownerPrep?.totalCount ?: listing.titlePrepTotalCount ?: summary.totalCount
    val status = TitleReadinessStatus.fromKey(ownerPrep?.readinessStatus ?: listing.titlePrepStatus)
    val jurisdiction = ownerPrep?.jurisdictionLabel()
        ?: listing.titlePrepJurisdiction
        ?: "${inferredDraft.cityName} · ${inferredDraft.countyName} · ${inferredDraft.stateCode}"

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isReady) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = 2.dp,
        border = BorderStroke(
            1.dp,
            if (isReady) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("car_detail_mso_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        imageVector = if (isReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = if (isReady) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isReady) {
                            stringResource(R.string.seller_mso_badge_verified)
                        } else {
                            stringResource(R.string.seller_mso_badge_in_progress)
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                TitleReadinessStatusPill(
                    status = status,
                    verifiedCount = verified,
                    totalCount = total
                )
            }

            Text(
                text = "Jurisdiction: $jurisdiction",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Jurisdictional layers verified pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TitleComplianceTier.entries.forEachIndexed { idx, tier ->
                    val tierVerified = if (ownerPrep != null) {
                        summary.tierVerified(tier)
                    } else {
                        isReady || verified >= ((idx + 1) * 2).coerceAtMost(total)
                    }
                    TitleTierBadgePill(
                        tier = tier,
                        verified = tierVerified
                    )
                }
            }

            // Estimated Initial Fees breakdown
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Estimated Initial Title & Reg Fees",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${Formatters.price(summary.estimatedFirstTimeFeesUsd)} + ${formatTaxPct(summary.combinedTaxPercent)} tax",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    summary.feeBreakdown.forEach { (label, fee) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.price(fee),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (isOwner) {
                FilledTonalButton(
                    onClick = onOpenChecklist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("car_detail_open_mso_checklist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (listing.firstTimeMsoTitle || ownerPrep != null) {
                            "Update First-Time MSO Legal Checklist"
                        } else {
                            "Track First-Time Title Readiness"
                        }
                    )
                }
            }

            Text(
                text = stringResource(R.string.seller_mso_legal_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatTaxPct(value: Double): String =
    String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.') + "%"
