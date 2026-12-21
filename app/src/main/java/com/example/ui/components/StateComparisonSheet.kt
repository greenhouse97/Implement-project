package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ComparisonAlertSeverity
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.StateRuleComparisonEngine
import com.example.data.model.StateRuleComparisonResult
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StateComparisonSheet(
    initialOriginState: String = "CA",
    initialDestinationState: String = "KY",
    initialModelYear: Int? = null,
    onLaunchWizard: ((origin: String, dest: String, modelYear: Int?, salePrice: Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var originState by rememberSaveable { mutableStateOf(initialOriginState.uppercase(Locale.US)) }
    var destState by rememberSaveable { mutableStateOf(initialDestinationState.uppercase(Locale.US)) }
    var yearInput by rememberSaveable { mutableStateOf(initialModelYear?.toString().orEmpty()) }
    var priceInput by rememberSaveable { mutableStateOf("18000") }

    val salePrice = priceInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val modelYear = yearInput.toIntOrNull()
    val comparison = remember(originState, destState, modelYear, salePrice) {
        StateRuleComparisonEngine.compare(
            originStateCode = originState,
            destinationStateCode = destState,
            explicitModelYear = modelYear,
            salePriceUsd = salePrice
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("state_comparison_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BrandLogoBadge(size = 30.dp, cornerRadius = 8.dp)
                    Column {
                        Text(
                            text = "Origin vs. Destination Rules",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Compare all 50 states + D.C. side by side",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("state_comparison_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close state comparison")
                }
            }

            // Origin / Swap / Destination Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatePickerButton(
                    label = "Origin State",
                    selectedCode = originState,
                    onSelect = { originState = it },
                    testTag = "comparison_origin_picker",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val tmp = originState
                        originState = destState
                        destState = tmp
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("comparison_swap_states_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Swap origin and destination states",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                StatePickerButton(
                    label = "Destination State",
                    selectedCode = destState,
                    onSelect = { destState = it },
                    testTag = "comparison_dest_picker",
                    modifier = Modifier.weight(1f)
                )
            }

            // Model Year & Price Inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = yearInput,
                    onValueChange = { yearInput = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Model Year") },
                    placeholder = { Text("e.g. 2022") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comparison_model_year_input")
                )
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Sale Price ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("comparison_price_input")
                )
            }

            StateComparisonMatrixContent(comparison = comparison)

            if (onLaunchWizard != null) {
                Button(
                    onClick = {
                        onLaunchWizard(originState, destState, modelYear, salePrice)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("comparison_open_wizard_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Guided Closing Wizard ($originState → $destState)")
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun StateComparisonMatrixContent(
    comparison: StateRuleComparisonResult,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Key Action Alerts
        comparison.alerts.forEach { alert ->
            val (bg, border, ink, icon) = when (alert.severity) {
                ComparisonAlertSeverity.WARNING -> QuadColor(
                    Color(0xFFFEF3C7),
                    Color(0xFFF59E0B).copy(alpha = 0.55f),
                    Color(0xFF92400E),
                    Icons.Rounded.WarningAmber
                )
                ComparisonAlertSeverity.POSITIVE -> QuadColor(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    Icons.Rounded.CheckCircle
                )
                ComparisonAlertSeverity.INFO -> QuadColor(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    MaterialTheme.colorScheme.onSurface,
                    Icons.Rounded.Info
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comparison_alert_${alert.id}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ink
                        )
                        Text(
                            text = alert.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = ink.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Side-by-Side Table
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("comparison_rules_table")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rule",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1.05f)
                    )
                    Text(
                        text = "Origin (${comparison.originRule.stateCode})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Dest (${comparison.destinationRule.stateCode})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                comparison.rows.forEachIndexed { idx, row ->
                    val rowBg = when {
                        row.highlightDifference -> Color(0xFFFFFBEB)
                        idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1.05f)
                                .padding(end = 4.dp)
                        )
                        Text(
                            text = row.originValue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        )
                        Text(
                            text = row.destinationValue,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (row.highlightDifference) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (row.highlightDifference) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (idx < comparison.rows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                    }
                }
            }
        }

        // Odometer + Destination Outlay Summary
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ODOMETER & ESTIMATED CLOSING COST",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = comparison.odometerEvaluation.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Est. ${comparison.destinationRule.stateCode} Total (${comparison.destinationCounty.countyName} taxes + base title/reg): \$${nf.format(comparison.estimatedDestClosingFeesUsd)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Quick official DMV portal links
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(comparison.originRule to comparison.originProfile, comparison.destinationRule to comparison.destinationProfile)
                .distinctBy { it.first.stateCode }
                .forEach { (rule, profile) ->
                    if (profile.isSafeOfficialUrl()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(profile.officialDmvUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "No browser available.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${rule.stateCode} Portal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
        }
    }
}

@Composable
internal fun StatePickerButton(
    label: String,
    selectedCode: String,
    onSelect: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val allStates = remember { JurisdictionRegistrationEngine.SUPPORTED_STATES.sortedBy { it.stateName } }
    val selectedRule = remember(selectedCode) { JurisdictionRegistrationEngine.stateRule(selectedCode) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(testTag)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "${selectedRule.stateCode} · ${selectedRule.stateName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select $label", modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            allStates.forEach { st ->
                DropdownMenuItem(
                    text = { Text("${st.stateCode} — ${st.stateName}") },
                    onClick = {
                        onSelect(st.stateCode)
                        expanded = false
                    }
                )
            }
        }
    }
}

private data class QuadColor(
    val bg: Color,
    val border: Color,
    val ink: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
