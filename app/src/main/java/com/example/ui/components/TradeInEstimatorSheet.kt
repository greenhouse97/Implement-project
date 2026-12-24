package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.TradeInCondition
import com.example.data.model.TradeInEstimatorEngine
import com.example.data.model.TradeInInput
import com.example.data.model.TradeInSegment
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeInEstimatorSheet(
    dealerName: String,
    targetListing: CarListing?,
    onSendTradeInMessage: (CarListing?, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        TradeInEstimatorContent(
            dealerName = dealerName,
            targetListing = targetListing,
            onSendTradeInMessage = { message ->
                onSendTradeInMessage(targetListing, message)
                onDismiss()
            },
            onCancel = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeInEstimatorContent(
    dealerName: String,
    targetListing: CarListing?,
    onSendTradeInMessage: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var vehicleLabel by rememberSaveable { mutableStateOf("") }
    var yearText by rememberSaveable { mutableStateOf("2019") }
    var mileageText by rememberSaveable { mutableStateOf("62000") }
    var segment by rememberSaveable { mutableStateOf(TradeInSegment.SEDAN) }
    var condition by rememberSaveable { mutableStateOf(TradeInCondition.GOOD) }
    var hasCleanTitle by rememberSaveable { mutableStateOf(true) }

    val parsedYear = yearText.toIntOrNull()?.coerceIn(1995, TradeInEstimatorEngine.CURRENT_MODEL_YEAR + 1) ?: 2019
    val parsedMileage = mileageText.toLongOrNull()?.coerceIn(0L, 350_000L) ?: 62_000L
    val yearError = yearText.toIntOrNull()?.let { it !in 1995..(TradeInEstimatorEngine.CURRENT_MODEL_YEAR + 1) } ?: true
    val mileageError = mileageText.toLongOrNull()?.let { it !in 0L..350_000L } ?: true

    val input = remember(vehicleLabel, parsedYear, parsedMileage, segment, condition, hasCleanTitle) {
        TradeInInput(
            year = parsedYear,
            segment = segment,
            mileage = parsedMileage,
            condition = condition,
            hasCleanTitle = hasCleanTitle,
            vehicleLabel = vehicleLabel
        )
    }
    val estimate = remember(input, targetListing?.price) {
        TradeInEstimatorEngine.estimate(
            input = input,
            targetDealerCarPriceUsd = targetListing?.price
        )
    }
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.trade_in_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = targetListing?.let {
                        "Toward ${it.title} (${Formatters.price(it.price)})"
                    } ?: stringResource(R.string.trade_in_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live Estimate Summary Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trade_in_estimate_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Estimated Trade-In Range",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "\$${nf.format(estimate.lowUsd)} – \$${nf.format(estimate.highUsd)}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("trade_in_range_value")
                )
                Text(
                    text = "Midpoint credit estimate: \$${nf.format(estimate.midUsd)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (targetListing != null && estimate.netEstimatedPriceUsd != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Est. Net Difference After Trade",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "\$${nf.format(estimate.netEstimatedPriceUsd)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("trade_in_net_difference")
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = vehicleLabel,
            onValueChange = { vehicleLabel = it.take(60) },
            label = { Text("Your Vehicle Make & Model (Optional)") },
            placeholder = { Text("e.g., Honda Civic EX") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trade_in_vehicle_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = yearText,
                onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                label = { Text("Year") },
                isError = yearError,
                supportingText = if (yearError) {
                    { Text("1995–${TradeInEstimatorEngine.CURRENT_MODEL_YEAR + 1}") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("trade_in_year_input")
            )
            OutlinedTextField(
                value = mileageText,
                onValueChange = { mileageText = it.filter(Char::isDigit).take(6) },
                label = { Text("Mileage") },
                isError = mileageError,
                supportingText = if (mileageError) {
                    { Text("0–350,000 mi") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("trade_in_mileage_input")
            )
        }

        Text(
            text = "Vehicle Class",
            style = MaterialTheme.typography.titleSmall
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TradeInSegment.entries.forEach { option ->
                FilterChip(
                    selected = segment == option,
                    onClick = { segment = option },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("trade_in_segment_${option.name}")
                )
            }
        }

        Text(
            text = "Overall Condition",
            style = MaterialTheme.typography.titleSmall
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TradeInCondition.entries.forEach { cond ->
                FilterChip(
                    selected = condition == cond,
                    onClick = { condition = cond },
                    label = { Text(cond.label) },
                    modifier = Modifier.testTag("trade_in_condition_${cond.name}")
                )
            }
        }
        Text(
            text = condition.note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.trade_in_clean_title_label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )
            Switch(
                checked = hasCleanTitle,
                onCheckedChange = { hasCleanTitle = it },
                modifier = Modifier.testTag("trade_in_clean_title_switch")
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.trade_in_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
                Text("Close")
            }
            Button(
                onClick = {
                    val inquiry = TradeInEstimatorEngine.formatChatInquiryMessage(
                        dealerName = dealerName,
                        targetListingTitle = targetListing?.title,
                        input = input,
                        estimate = estimate
                    )
                    onSendTradeInMessage(inquiry)
                },
                enabled = !yearError && !mileageError,
                modifier = Modifier
                    .weight(1.7f)
                    .heightIn(min = 48.dp)
                    .testTag("trade_in_send_message_button")
            ) {
                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.trade_in_send_cta))
            }
        }
    }
}
