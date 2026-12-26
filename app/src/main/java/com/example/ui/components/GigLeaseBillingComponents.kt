package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AchExceptionDecision
import com.example.data.model.AchExceptionItem
import com.example.data.model.AchExceptionStatus
import com.example.data.model.BillItemVisualStatus
import com.example.data.model.BillingPaymentChannel
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.PaperMailPreferences
import com.example.data.model.PaperMailScope
import com.example.data.model.PaperMailStatus
import com.example.data.model.StatementPeriodOption
import com.example.data.notification.GigLeaseBillingReminderScheduler
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BillingRemindersCard(
    application: GigLeaseApplication,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var reminderConfig by remember(application.effectiveId()) {
        mutableStateOf(GigLeaseBillingReminderScheduler.loadConfig(context, application.effectiveId()))
    }
    var hasPermission by remember {
        mutableStateOf(GigLeaseBillingReminderScheduler.hasNotificationPermission(context))
    }
    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var feedbackMessage by remember(application.effectiveId()) { mutableStateOf<String?>(null) }

    val timeFormat = remember { SimpleDateFormat("MMM d · h:mm a", Locale.US) }
    val achNextPreview = remember(application, reminderConfig) {
        val nextAt = GigLeaseBillingEngine.nextAchCutoffReminderMillis(
            hourOfDay = reminderConfig.cutoffReminderHour,
            minute = reminderConfig.cutoffReminderMinute
        )
        timeFormat.format(Date(nextAt))
    }
    val dueNextPreview = remember(application, reminderConfig) {
        val nextAt = GigLeaseBillingEngine.nextDueDateReminderMillis(application)
        timeFormat.format(Date(nextAt))
    }
    val achPayloadPreview = remember(application) {
        GigLeaseBillingEngine.buildAchCutoffReminderPayload(application)
    }

    LaunchedEffect(application.effectiveId(), application.achExceptionItems, application.leasePaymentLogs) {
        GigLeaseBillingReminderScheduler.syncAlarmsForApplication(context, application, reminderConfig)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        val pending = pendingActionAfterPermission
        pendingActionAfterPermission = null
        if (granted) {
            pending?.invoke()
        } else {
            feedbackMessage = "Enable Notifications in system settings to receive local cutoff alerts."
        }
    }

    fun runWithPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !GigLeaseBillingReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingActionAfterPermission = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasPermission = true
            action()
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_billing_reminders_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = CobaltPrimary
                    )
                    Column {
                        Text(
                            text = "ACH Cutoff & Due-Date Reminders",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Proactive device alerts before bank return cutoffs & due dates",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (reminderConfig.dailyAchCutoffEnabled || reminderConfig.dueDateReminderEnabled) {
                        EmeraldTertiaryContainer
                    } else {
                        CobaltContainer
                    }
                ) {
                    Text(
                        text = if (reminderConfig.dailyAchCutoffEnabled || reminderConfig.dueDateReminderEnabled) {
                            "Active"
                        } else {
                            "Paused"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (reminderConfig.dailyAchCutoffEnabled || reminderConfig.dueDateReminderEnabled) {
                            EmeraldTertiaryOnContainer
                        } else {
                            CobaltOnContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Daily ACH Cutoff Switch Row (48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily 12:00 PM ACH cutoff alert",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = if (reminderConfig.dailyAchCutoffEnabled) {
                            "Next: $achNextPreview · 2h ahead of 2:00 PM bank cutoff"
                        } else {
                            "Off — tap to schedule daily cutoff safeguard"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderConfig.dailyAchCutoffEnabled,
                    onCheckedChange = { enabled ->
                        val applyToggle = {
                            val updated = reminderConfig.copy(dailyAchCutoffEnabled = enabled)
                            reminderConfig = updated
                            GigLeaseBillingReminderScheduler.saveConfig(context, application, updated)
                            feedbackMessage = if (enabled) {
                                "Daily ACH cutoff reminder scheduled ($achNextPreview)."
                            } else {
                                "Daily ACH cutoff reminder paused."
                            }
                        }
                        if (enabled) runWithPermission(applyToggle) else applyToggle()
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = CobaltPrimary),
                    modifier = Modifier.testTag("gig_reminder_ach_switch")
                )
            }

            // Payment Due Date Switch Row (48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "24-hour payment due-date reminder",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = if (reminderConfig.dueDateReminderEnabled) {
                            "Next: $dueNextPreview"
                        } else {
                            "Off — tap to schedule 24h due-date alert"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderConfig.dueDateReminderEnabled,
                    onCheckedChange = { enabled ->
                        val applyToggle = {
                            val updated = reminderConfig.copy(dueDateReminderEnabled = enabled)
                            reminderConfig = updated
                            GigLeaseBillingReminderScheduler.saveConfig(context, application, updated)
                            feedbackMessage = if (enabled) {
                                "Payment due-date reminder scheduled ($dueNextPreview)."
                            } else {
                                "Payment due-date reminder paused."
                            }
                        }
                        if (enabled) runWithPermission(applyToggle) else applyToggle()
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldTertiary),
                    modifier = Modifier.testTag("gig_reminder_due_switch")
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CobaltContainer.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = achPayloadPreview.first,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CobaltOnContainer
                    )
                    Text(
                        text = achPayloadPreview.second,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (feedbackMessage != null) {
                Text(
                    text = feedbackMessage ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = EmeraldTertiary,
                    modifier = Modifier.testTag("gig_reminder_feedback_text")
                )
            }

            OutlinedButton(
                onClick = {
                    runWithPermission {
                        val sent = GigLeaseBillingReminderScheduler.sendImmediatePreviewNotification(context, application)
                        feedbackMessage = if (sent) {
                            "Test reminder posted to your notification shade."
                        } else {
                            "Reminder preview prepared (grant notification access to display in status bar)."
                        }
                    }
                },
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gig_reminder_send_test_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hasPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        "Send Test Reminder"
                    } else {
                        "Enable Alerts & Send Test"
                    },
                    color = CobaltPrimary
                )
            }
        }
    }
}

@Composable
fun CurrentBillAndRolloverSummaryCard(
    application: GigLeaseApplication,
    modifier: Modifier = Modifier
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val summary = remember(application) { GigLeaseBillingEngine.calculateBillSummary(application) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_bill_summary_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = CobaltPrimary
                    )
                    Text(
                        text = "Current Bill & Rollover Summary",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CobaltContainer
                ) {
                    Text(
                        text = summary.nextDueDateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CobaltOnContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Due This Cycle",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = nf.format(summary.currentBillDueUsd),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CobaltPrimary,
                        modifier = Modifier.testTag("gig_bill_current_due_value")
                    )
                }
                if (summary.carriedShortfallUsd > 0L) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberSecondaryContainer
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Carried Shortfall",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AmberSecondaryOnContainer
                            )
                            Text(
                                text = nf.format(summary.carriedShortfallUsd),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AmberSecondary
                            )
                            if (GigLeaseBillingEngine.isDueAtPickupDeferred(application)) {
                                Text(
                                    text = "Pickup balance included",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = AmberSecondaryOnContainer,
                                    modifier = Modifier.testTag("gig_bill_pickup_included_caption")
                                )
                            }
                        }
                    }
                }
            }

            if (application.lastShortfallNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = application.lastShortfallNote,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AchExceptionDecisionCard(
    application: GigLeaseApplication,
    onSaveAchDecision: (List<AchExceptionItem>, Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val flaggedItems = remember(application.achExceptionItems) {
        application.achExceptionItems.filter {
            AchExceptionStatus.fromKey(it.status) == AchExceptionStatus.FLAGGED
        }
    }
    var selectedItemId by remember(flaggedItems) {
        mutableStateOf(flaggedItems.firstOrNull()?.itemId ?: "")
    }
    val currentItem = remember(flaggedItems, selectedItemId) {
        flaggedItems.firstOrNull { it.itemId == selectedItemId } ?: flaggedItems.firstOrNull()
    }
    var chosenDecision by remember(currentItem) {
        mutableStateOf(AchExceptionDecision.fromKey(currentItem?.decision))
    }
    var acceptOverdraft by remember(currentItem) {
        mutableStateOf(currentItem?.overdraftFeeAccepted == true)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (flaggedItems.isNotEmpty()) AmberSecondary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_ach_exception_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (flaggedItems.isNotEmpty()) AmberSecondary else CobaltPrimary
                    )
                    Text(
                        text = "ACH Cutoff Return vs. Pay Decisions",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (flaggedItems.isNotEmpty()) AmberSecondaryContainer else CobaltContainer
                ) {
                    Text(
                        text = "${flaggedItems.size} Flagged",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (flaggedItems.isNotEmpty()) AmberSecondaryOnContainer else CobaltOnContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Manage insufficient-funds items before the bank's daily return cutoff time. Choose Return to roll the balance to your next bill, or Pay to approve same-day settlement (accepting bank overdraft fees).",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (flaggedItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "No flagged ACH items pending cutoff review. All external payments settled or rolled over.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                flaggedItems.forEach { item ->
                    val isSelected = item.itemId == (currentItem?.itemId ?: "")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) CobaltContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, if (isSelected) CobaltPrimary else Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gig_ach_item_${item.itemId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedItemId = item.itemId
                                    errorMessage = null
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.institutionLabel} ..${item.accountLast4.ifBlank { "0000" }}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Cutoff: ${item.cutoffWindowLabel}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = nf.format(item.amountUsd),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AmberSecondary
                            )
                        }
                    }
                }

                if (currentItem != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                chosenDecision = AchExceptionDecision.RETURN
                                errorMessage = null
                            },
                            border = BorderStroke(
                                1.dp,
                                if (chosenDecision == AchExceptionDecision.RETURN) CobaltPrimary else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (chosenDecision == AchExceptionDecision.RETURN) CobaltContainer.copy(alpha = 0.5f) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_ach_decision_return_btn")
                        ) {
                            Text(
                                text = "Return (Roll Over)",
                                color = if (chosenDecision == AchExceptionDecision.RETURN) CobaltPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                chosenDecision = AchExceptionDecision.PAY
                                errorMessage = null
                            },
                            border = BorderStroke(
                                1.dp,
                                if (chosenDecision == AchExceptionDecision.PAY) EmeraldTertiary else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (chosenDecision == AchExceptionDecision.PAY) EmeraldTertiaryContainer.copy(alpha = 0.5f) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_ach_decision_pay_chip")
                        ) {
                            Text(
                                text = "Pay (Same Day)",
                                color = if (chosenDecision == AchExceptionDecision.PAY) EmeraldTertiaryOnContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (chosenDecision == AchExceptionDecision.PAY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("gig_ach_overdraft_row")
                                .clickable { acceptOverdraft = !acceptOverdraft },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = acceptOverdraft,
                                onCheckedChange = { acceptOverdraft = it },
                                modifier = Modifier.testTag("gig_ach_overdraft_checkbox")
                            )
                            Text(
                                text = "Accept potential bank overdraft fees for same-day ACH approval",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("gig_ach_error_text")
                        )
                    }

                    Button(
                        onClick = {
                            if (chosenDecision == AchExceptionDecision.PAY && !acceptOverdraft) {
                                errorMessage = "Accept associated bank overdraft fees to switch decision from Return to Pay before cutoff."
                                return@Button
                            }
                            errorMessage = null
                            val res = GigLeaseBillingEngine.applyAchExceptionDecision(
                                application = application,
                                itemId = currentItem.itemId,
                                newDecision = chosenDecision,
                                acceptOverdraftFee = acceptOverdraft
                            )
                            res.onSuccess { (updatedItems, updatedCarry) ->
                                val msg = if (chosenDecision == AchExceptionDecision.PAY) {
                                    "ACH payment approved same-day for ${currentItem.institutionLabel}."
                                } else {
                                    "ACH payment returned; shortfall rolled to next bill."
                                }
                                onSaveAchDecision(updatedItems, updatedCarry, msg)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("gig_ach_save_decision_button")
                    ) {
                        Text(
                            text = if (chosenDecision == AchExceptionDecision.PAY) "Confirm Same-Day ACH Payment" else "Confirm Return & Roll to Next Bill",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BillHistoryItemCard(
    entry: GigLeasePaymentLog,
    achExceptionItems: List<AchExceptionItem>,
    onRequestRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val status = remember(entry, achExceptionItems) {
        GigLeaseBillingEngine.resolveBillItemStatus(entry, achExceptionItems)
    }
    val badgeBg = when (status) {
        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryContainer
        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer
        BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltContainer
    }
    val badgeFg = when (status) {
        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryOnContainer
        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryOnContainer
        BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltOnContainer
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_payment_row_${entry.paymentId}")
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Paid ${nf.format(entry.amountUsd)} · ${entry.paidDateIso}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Channel: ${BillingPaymentChannel.fromKey(entry.paymentChannel).label}${if (entry.bankRefLast4.isNotBlank()) " (..${entry.bankRefLast4})" else ""}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BillItemStatusChip(
                    status = status,
                    chipTag = "gig_bill_item_status_chip_${entry.paymentId}",
                    textTag = "gig_bill_item_status_text_${entry.paymentId}"
                )
            }

            if (entry.referenceNote.isNotBlank()) {
                Text(
                    text = entry.referenceNote,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onRequestRemove,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_payment_delete_${entry.paymentId}")
                ) {
                    Text("Remove entry", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun MonthlyStatementPdfCard(
    application: GigLeaseApplication,
    availablePeriods: List<StatementPeriodOption>,
    selectedPeriodKey: String,
    onSelectPeriod: (String) -> Unit,
    onOpenStatementPreview: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_monthly_statement_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = CobaltPrimary
                )
                Text(
                    text = "Monthly Statements & PDF Export",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Text(
                text = "Generate and download a comprehensive monthly statement PDF including all shortfall rollovers, payment history, and mailing tracking records.",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = GigLeaseBillingEngine.formatStatementMonthLabel(selectedPeriodKey),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.testTag("gig_monthly_statement_period_badge")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(availablePeriods, key = { it.key }) { opt ->
                    FilterChip(
                        selected = selectedPeriodKey == opt.key,
                        onClick = { onSelectPeriod(opt.key) },
                        label = { Text(opt.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CobaltContainer,
                            selectedLabelColor = CobaltOnContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gig_monthly_period_chip_${opt.key}")
                    )
                }
            }

            Button(
                onClick = { onOpenStatementPreview(selectedPeriodKey) },
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gig_monthly_statement_preview_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "View & Download Monthly Statement PDF",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaperMailPreferencesCard(
    application: GigLeaseApplication,
    onSavePaperMail: (PaperMailPreferences, String) -> Unit,
    onOpenPdfPreview: (PaperMailPreferences) -> Unit,
    modifier: Modifier = Modifier,
    externalPrefs: PaperMailPreferences? = null,
    onPrefsChange: ((PaperMailPreferences) -> Unit)? = null,
    showEmbeddedTimeline: Boolean = true
) {
    var localPrefs by remember(application.effectiveId()) {
        mutableStateOf(GigLeaseBillingEngine.defaultPaperMailPreferences(application))
    }
    val prefs = externalPrefs ?: localPrefs
    val updatePrefs: (PaperMailPreferences) -> Unit = { updated ->
        localPrefs = updated
        onPrefsChange?.invoke(updated)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_paper_mail_preferences_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = CobaltPrimary
                    )
                    Column {
                        Text(
                            text = "USPS Paper Bill & Legal Mail",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Physical mailing preferences and printable document delivery tracking",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = prefs.paperMailEnabled,
                    onCheckedChange = { updatePrefs(prefs.copy(paperMailEnabled = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = CobaltPrimary),
                    modifier = Modifier.testTag("gig_paper_mail_switch")
                )
            }

            if (prefs.paperMailEnabled) {
                OutlinedTextField(
                    value = prefs.recipient,
                    onValueChange = { updatePrefs(prefs.copy(recipient = it)) },
                    label = { Text("Recipient Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_paper_recipient_input")
                )
                OutlinedTextField(
                    value = prefs.street,
                    onValueChange = { updatePrefs(prefs.copy(street = it)) },
                    label = { Text("Street Address") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_paper_street_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = prefs.city,
                        onValueChange = { updatePrefs(prefs.copy(city = it)) },
                        label = { Text("City") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gig_paper_city_input")
                    )
                    OutlinedTextField(
                        value = prefs.stateCode,
                        onValueChange = { updatePrefs(prefs.copy(stateCode = it)) },
                        label = { Text("State") },
                        modifier = Modifier
                            .width(80.dp)
                            .testTag("gig_paper_state_input")
                    )
                    OutlinedTextField(
                        value = prefs.zipCode,
                        onValueChange = { updatePrefs(prefs.copy(zipCode = it)) },
                        label = { Text("ZIP") },
                        modifier = Modifier
                            .width(100.dp)
                            .testTag("gig_paper_zip_input")
                    )
                }
            }

            // Document scope selector (Paper Bills / Legal Notices / Both)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Mail & Notice Scope",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaperMailScope.entries.forEach { scopeOption ->
                        FilterChip(
                            selected = prefs.scope == scopeOption,
                            onClick = { updatePrefs(prefs.copy(scope = scopeOption)) },
                            label = { Text(scopeOption.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CobaltContainer,
                                selectedLabelColor = CobaltOnContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_paper_scope_chip_${scopeOption.key}")
                        )
                    }
                }
            }

            if (showEmbeddedTimeline) {
                // Interactive USPS Mail Timeline Tracker Simulation
                UspsMailTimelineTracker(
                    prefs = prefs,
                    onSelectStatus = { targetStatus ->
                        val updated = GigLeaseBillingEngine.sanitizePaperMailPreferences(
                            prefs.copy(
                                status = targetStatus,
                                trackingRef = if (targetStatus != PaperMailStatus.NOT_REQUESTED) {
                                    prefs.trackingRef.ifBlank {
                                        "USPS-${application.effectiveId().takeLast(4).uppercase(Locale.US)}SIM1"
                                    }
                                } else {
                                    prefs.trackingRef
                                }
                            )
                        )
                        updatePrefs(updated)
                        onSavePaperMail(updated, "Simulated USPS status: ${targetStatus.label}.")
                    },
                    onSimulateNext = {
                        val nextStatus = prefs.status.nextSimulatedStatus()
                        val updated = GigLeaseBillingEngine.sanitizePaperMailPreferences(
                            prefs.copy(
                                status = nextStatus,
                                trackingRef = prefs.trackingRef.ifBlank {
                                    "USPS-${application.effectiveId().takeLast(4).uppercase(Locale.US)}SIM1"
                                }
                            )
                        )
                        updatePrefs(updated)
                        onSavePaperMail(updated, "Simulated USPS status: ${nextStatus.label}.")
                    },
                    onReset = {
                        val reset = prefs.copy(status = PaperMailStatus.NOT_REQUESTED)
                        updatePrefs(reset)
                        onSavePaperMail(reset, "USPS mail timeline reset to Not Requested.")
                    }
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("paper_mail_error_text")
                )
            }
            if (successMessage != null) {
                Text(
                    text = successMessage ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = EmeraldTertiary,
                    modifier = Modifier.testTag("paper_mail_success_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val err = if (prefs.paperMailEnabled) GigLeaseBillingEngine.validatePaperMailForDispatch(prefs) else null
                        if (err != null) {
                            validationError = err
                            successMessage = null
                        } else {
                            validationError = null
                            val finalized = GigLeaseBillingEngine.sanitizePaperMailPreferences(
                                prefs.copy(
                                    status = if (prefs.paperMailEnabled && prefs.status == PaperMailStatus.NOT_REQUESTED) PaperMailStatus.QUEUED else prefs.status
                                )
                            )
                            updatePrefs(finalized)
                            onSavePaperMail(finalized, "Paper mail preferences saved successfully.")
                            successMessage = "Paper mail preferences saved successfully."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_request_button")
                ) {
                    Text("Save Mailing Preferences")
                }
                OutlinedButton(
                    onClick = { onOpenPdfPreview(prefs) },
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_preview_pdf_button")
                ) {
                    Text("Preview Packet", color = CobaltPrimary)
                }
            }
        }
    }
}

@Composable
fun BillItemStatusChip(
    status: BillItemVisualStatus,
    modifier: Modifier = Modifier,
    chipTag: String = "",
    textTag: String = ""
) {
    val targetBg = when (status) {
        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryContainer
        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer
        BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltContainer
    }
    val targetFg = when (status) {
        BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryOnContainer
        BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryOnContainer
        BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltOnContainer
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bill_status_chip_bg"
    )
    val animatedFg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bill_status_chip_fg"
    )
    val chipModifier = if (chipTag.isNotBlank()) modifier.testTag(chipTag) else modifier
    val textModifier = if (textTag.isNotBlank()) Modifier.testTag(textTag) else Modifier

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = animatedBg,
        modifier = chipModifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 160))
            },
            label = "bill_status_chip_label"
        ) { current ->
            Text(
                text = current.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = animatedFg,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .then(textModifier)
            )
        }
    }
}
