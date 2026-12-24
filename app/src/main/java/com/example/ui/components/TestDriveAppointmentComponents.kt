package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.TestDriveAppointment
import com.example.data.model.TestDriveEngine
import com.example.data.model.TestDriveStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestDriveAppointmentBannerCard(
    appointment: TestDriveAppointment,
    currentUserId: String,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onOpenReschedule: () -> Unit,
    onDecline: () -> Unit,
    onCancel: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDirectionsFallback: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val status = appointment.effectiveStatus()
    val isSeller = currentUserId == appointment.sellerId
    val statusContainerColor = when (status) {
        TestDriveStatus.CONFIRMED, TestDriveStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
        TestDriveStatus.DECLINED, TestDriveStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        TestDriveStatus.REQUESTED, TestDriveStatus.RESCHEDULED -> MaterialTheme.colorScheme.secondaryContainer
    }
    val statusContentColor = when (status) {
        TestDriveStatus.CONFIRMED, TestDriveStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimaryContainer
        TestDriveStatus.DECLINED, TestDriveStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
        TestDriveStatus.REQUESTED, TestDriveStatus.RESCHEDULED -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    val canConfirm = TestDriveEngine.canConfirm(appointment, currentUserId)
    val canReschedule = TestDriveEngine.canReschedule(appointment, currentUserId)
    val canDecline = TestDriveEngine.canDecline(appointment, currentUserId)
    val canCancel = TestDriveEngine.canCancel(appointment, currentUserId)
    val canComplete = TestDriveEngine.canComplete(appointment, currentUserId)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("test_drive_card_${appointment.effectiveId()}")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSeller) {
                            "Test Drive · ${appointment.buyerName}"
                        } else {
                            "Test Drive · ${appointment.dealerName ?: appointment.sellerName}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusContainerColor
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = appointment.vehicleTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${appointment.scheduledDateLabel} · ${appointment.timeWindowLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = appointment.meetupLocation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (appointment.hasTradeIn && !appointment.tradeInSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Trade-in: ${appointment.tradeInSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            if (appointment.buyerNote.isNotBlank()) {
                Text(
                    text = "Buyer note: ${appointment.buyerNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (appointment.responseNote.isNotBlank()) {
                Text(
                    text = "Update: ${appointment.responseNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if ((status == TestDriveStatus.REQUESTED || status == TestDriveStatus.RESCHEDULED) &&
                currentUserId == appointment.lastProposedByUid
            ) {
                Text(
                    text = "Waiting for counterparty confirmation on this proposed time.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canConfirm) {
                    Button(
                        onClick = onConfirm,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_confirm_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.test_drive_confirm_cta))
                    }
                }

                if (status == TestDriveStatus.CONFIRMED) {
                    Button(
                        onClick = {
                            val (title, notes) = TestDriveEngine.buildCalendarEventTitleAndNotes(appointment)
                            val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                data = CalendarContract.Events.CONTENT_URI
                                putExtra(CalendarContract.Events.TITLE, title)
                                putExtra(CalendarContract.Events.EVENT_LOCATION, appointment.meetupLocation)
                                putExtra(CalendarContract.Events.DESCRIPTION, notes)
                            }
                            runCatching { context.startActivity(calIntent) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.test_drive_no_calendar_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_calendar_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.test_drive_add_calendar_cta))
                    }

                    OutlinedButton(
                        onClick = {
                            if (onOpenDirectionsFallback != null) {
                                onOpenDirectionsFallback()
                            } else {
                                val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(appointment.meetupLocation)}")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.dealership_no_maps_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_directions_button")
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.dealership_directions_cta))
                    }
                }

                if (canReschedule) {
                    OutlinedButton(
                        onClick = onOpenReschedule,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_reschedule_button")
                    ) {
                        Text(stringResource(R.string.test_drive_reschedule_cta))
                    }
                }

                if (canComplete) {
                    OutlinedButton(
                        onClick = onComplete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_complete_button")
                    ) {
                        Text(stringResource(R.string.test_drive_complete_cta))
                    }
                }

                if (canDecline) {
                    TextButton(
                        onClick = onDecline,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_decline_button")
                    ) {
                        Text(
                            text = stringResource(R.string.test_drive_decline_cta),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (canCancel) {
                    TextButton(
                        onClick = onCancel,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.test_drive_cancel_cta),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TestDriveScheduleSheet(
    listingTitle: String,
    defaultLocation: String,
    isRescheduleMode: Boolean,
    isBusy: Boolean,
    initialDateLabel: String = "",
    initialTimeWindowLabel: String = TestDriveEngine.TIME_WINDOW_PRESETS.first(),
    initialHasTradeIn: Boolean = false,
    initialTradeInSummary: String = "",
    onSubmit: (
        dateLabel: String,
        timeWindowLabel: String,
        location: String,
        note: String,
        hasTradeIn: Boolean,
        tradeInSummary: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val datePresets = remember { TestDriveEngine.buildUpcomingDatePresets() }
    var dateInput by remember(initialDateLabel) {
        mutableStateOf(initialDateLabel.ifBlank { datePresets.first() })
    }
    var timeWindowInput by remember(initialTimeWindowLabel) {
        mutableStateOf(initialTimeWindowLabel.ifBlank { TestDriveEngine.TIME_WINDOW_PRESETS.first() })
    }
    var locationInput by remember(defaultLocation) {
        mutableStateOf(defaultLocation.ifBlank { "Dealer Showroom / Safe Public Meetup" })
    }
    var noteInput by remember { mutableStateOf("") }
    var hasTradeIn by remember(initialHasTradeIn) { mutableStateOf(initialHasTradeIn) }
    var tradeInInput by remember(initialTradeInSummary) { mutableStateOf(initialTradeInSummary) }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRescheduleMode) {
                        stringResource(R.string.test_drive_reschedule_sheet_title)
                    } else {
                        stringResource(R.string.test_drive_sheet_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = listingTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Select Preferred Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        datePresets.forEach { preset ->
                            FilterChip(
                                selected = dateInput == preset,
                                onClick = { dateInput = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it.take(60) },
                        label = { Text("Date Label") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_drive_date_input")
                    )

                    Text(
                        text = "Select Time Window",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TestDriveEngine.TIME_WINDOW_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = timeWindowInput == preset,
                                onClick = { timeWindowInput = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = locationInput,
                        onValueChange = { locationInput = it.take(160) },
                        label = { Text("Showroom / Meetup Location") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_drive_location_input")
                    )

                    if (!isRescheduleMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Include Trade-In Appraisal",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Let the dealer inspect your trade-in during this visit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = hasTradeIn,
                                onCheckedChange = { hasTradeIn = it },
                                modifier = Modifier.testTag("test_drive_trade_in_switch")
                            )
                        }

                        if (hasTradeIn) {
                            OutlinedTextField(
                                value = tradeInInput,
                                onValueChange = { tradeInInput = it.take(240) },
                                label = { Text("Trade-In Vehicle (Year/Make/Model/Miles)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_drive_trade_in_input")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(300) },
                        label = {
                            Text(if (isRescheduleMode) "Reason / Note for New Time" else "Questions for Seller / Dealer")
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_drive_note_input")
                    )

                    if (localError != null) {
                        Text(
                            text = localError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (dateInput.trim().length < 3) {
                                localError = "Please select or enter a preferred date."
                                return@Button
                            }
                            if (locationInput.trim().length < 3) {
                                localError = "Please enter a meetup or showroom location."
                                return@Button
                            }
                            localError = null
                            onSubmit(
                                dateInput.trim(),
                                timeWindowInput.trim(),
                                locationInput.trim(),
                                noteInput.trim(),
                                hasTradeIn,
                                tradeInInput.trim()
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("test_drive_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                if (isRescheduleMode) "Propose New Time" else "Send Request"
                            )
                        }
                    }
                }
            }
        }
    }
}
