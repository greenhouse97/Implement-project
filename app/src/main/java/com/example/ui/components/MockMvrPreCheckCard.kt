package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GigLeaseEngine
import com.example.data.model.MockMvrCheckInput
import com.example.data.model.MockMvrCheckOutcome
import com.example.data.model.MockMvrCheckResult
import com.example.data.model.MockMvrRuleEvaluation
import com.example.data.model.MockMvrRuleState
import com.example.data.model.MockMvrStatusChecker
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnErrorContainerLight
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Interactive Simulated MVR & Age 21+ Pre-Check card used inside Rent-to-Own Step A
 * (bound to live application draft fields) and inside the Financing Landing Page
 * (with standalone local pre-check inputs).
 */
@Composable
fun SimulatedMvrPreCheckCard(
    input: MockMvrCheckInput,
    editableFields: Boolean,
    initiallyExpanded: Boolean = true,
    onInputChanged: ((MockMvrCheckInput) -> Unit)? = null,
    onUseInApplication: ((MockMvrCheckInput) -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "mvr_precheck"
) {
    var expanded by rememberSaveable(testTagPrefix) { mutableStateOf(initiallyExpanded) }
    var hasRunCheck by rememberSaveable(testTagPrefix) { mutableStateOf(false) }
    var showRuleBreakdown by rememberSaveable(testTagPrefix) { mutableStateOf(true) }

    val result = remember(input, hasRunCheck) {
        if (hasRunCheck) MockMvrStatusChecker.evaluate(input) else null
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .testTag("${testTagPrefix}_header_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CobaltContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = null,
                        tint = CobaltPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Instant Eligibility & MVR Pre-Check",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CobaltContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = MockMvrStatusChecker.SIMULATION_BADGE,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CobaltOnContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                AnimatedExpandChevron(
                    expanded = expanded,
                    tint = CobaltPrimary,
                    contentDescription = if (expanded) "Collapse pre-check" else "Expand pre-check"
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = eligibilityExpandTransition(),
                exit = eligibilityCollapseTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = MockMvrStatusChecker.SIMULATION_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PlusJakartaSansFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (editableFields && onInputChanged != null) {
                        OutlinedTextField(
                            value = input.dateOfBirth,
                            onValueChange = { onInputChanged(input.copy(dateOfBirth = it.take(10))) },
                            label = { Text("Date of Birth (MM/DD/YYYY)") },
                            placeholder = { Text("05/12/1995") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagPrefix}_dob_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = input.stateCode,
                                onValueChange = {
                                    onInputChanged(
                                        input.copy(stateCode = GigLeaseEngine.normalizeStateCode(it))
                                    )
                                },
                                label = { Text("State") },
                                placeholder = { Text("CA") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .testTag("${testTagPrefix}_state_input")
                            )
                            OutlinedTextField(
                                value = input.driverLicenseNumber,
                                onValueChange = {
                                    onInputChanged(input.copy(driverLicenseNumber = it.take(40)))
                                },
                                label = { Text("Driver's License #") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("${testTagPrefix}_license_input")
                            )
                        }
                        OutlinedTextField(
                            value = input.licenseExpiration,
                            onValueChange = { onInputChanged(input.copy(licenseExpiration = it.take(10))) },
                            label = { Text("License Expiration (MM/YYYY)") },
                            placeholder = { Text("08/2028") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagPrefix}_exp_input")
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        PreCheckCheckboxRow(
                            checked = input.licenseValidNonSuspended,
                            label = "License is valid and not suspended",
                            tag = "${testTagPrefix}_valid_license_checkbox",
                            onCheckedChange = {
                                onInputChanged(input.copy(licenseValidNonSuspended = it))
                            }
                        )
                        PreCheckCheckboxRow(
                            checked = input.noDuiPast5Years,
                            label = "No DUI / DWI convictions in the past 5 years",
                            tag = "${testTagPrefix}_no_dui_checkbox",
                            onCheckedChange = { onInputChanged(input.copy(noDuiPast5Years = it)) }
                        )
                        PreCheckCheckboxRow(
                            checked = input.noMajorAccidentsPast3Years,
                            label = "No major at-fault accidents in the past 3 years",
                            tag = "${testTagPrefix}_no_accidents_checkbox",
                            onCheckedChange = {
                                onInputChanged(input.copy(noMajorAccidentsPast3Years = it))
                            }
                        )
                    }

                    Button(
                        onClick = {
                            hasRunCheck = true
                            showRuleBreakdown = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_run_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasRunCheck) "Refresh Simulated Pre-Check" else "Run Simulated Pre-Check",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    if (result != null) {
                        PreCheckResultPanel(
                            result = result,
                            showBreakdown = showRuleBreakdown,
                            onToggleBreakdown = { showRuleBreakdown = !showRuleBreakdown },
                            testTagPrefix = testTagPrefix
                        )

                        if (onUseInApplication != null && result.outcome == MockMvrCheckOutcome.ELIGIBLE) {
                            OutlinedButton(
                                onClick = { onUseInApplication(input) },
                                border = BorderStroke(1.dp, EmeraldTertiary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("${testTagPrefix}_continue_button")
                            ) {
                                Text(
                                    text = "Check your options with these details",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = EmeraldTertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreCheckResultPanel(
    result: MockMvrCheckResult,
    showBreakdown: Boolean,
    onToggleBreakdown: () -> Unit,
    testTagPrefix: String
) {
    val (bgColor, fgColor, borderColor, badgeColor) = when (result.outcome) {
        MockMvrCheckOutcome.ELIGIBLE -> Tuple4(
            EmeraldTertiaryContainer.copy(alpha = 0.72f),
            EmeraldTertiaryOnContainer,
            EmeraldTertiary.copy(alpha = 0.45f),
            EmeraldTertiary
        )
        MockMvrCheckOutcome.ACTION_NEEDED -> Tuple4(
            AmberSecondaryContainer.copy(alpha = 0.72f),
            AmberSecondaryOnContainer,
            AmberSecondary.copy(alpha = 0.45f),
            AmberSecondary
        )
        MockMvrCheckOutcome.DECLINED -> Tuple4(
            ErrorContainerLight.copy(alpha = 0.85f),
            OnErrorContainerLight,
            ErrorRed.copy(alpha = 0.45f),
            ErrorRed
        )
    }

    val outcomeIcon = when (result.outcome) {
        MockMvrCheckOutcome.ELIGIBLE -> Icons.Rounded.CheckCircle
        MockMvrCheckOutcome.ACTION_NEEDED -> Icons.Rounded.WarningAmber
        MockMvrCheckOutcome.DECLINED -> Icons.Rounded.Cancel
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_result_banner")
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = outcomeIcon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = result.headline,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = fgColor
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor
                ) {
                    Text(
                        text = result.outcome.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("${testTagPrefix}_outcome_badge")
                    )
                }
            }

            Text(
                text = result.summary,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = fgColor
            )

            TextButton(
                onClick = onToggleBreakdown,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_breakdown_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showBreakdown) "Hide rule breakdown" else "Show rule breakdown",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = fgColor
                )
                Spacer(Modifier.width(4.dp))
                AnimatedExpandChevron(
                    expanded = showBreakdown,
                    tint = fgColor,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = showBreakdown,
                enter = eligibilityExpandTransition(),
                exit = eligibilityCollapseTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.rules.forEach { rule ->
                        RuleBreakdownRow(rule = rule)
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleBreakdownRow(rule: MockMvrRuleEvaluation) {
    val (icon, tint) = when (rule.state) {
        MockMvrRuleState.PASS -> Icons.Rounded.CheckCircle to EmeraldTertiary
        MockMvrRuleState.ACTION_NEEDED -> Icons.Rounded.WarningAmber to AmberSecondary
        MockMvrRuleState.DECLINED -> Icons.Rounded.Cancel to ErrorRed
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = rule.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rule.detail,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PreCheckCheckboxRow(
    checked: Boolean,
    label: String,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = CobaltPrimary)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = PlusJakartaSansFontFamily
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

private data class Tuple4<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
