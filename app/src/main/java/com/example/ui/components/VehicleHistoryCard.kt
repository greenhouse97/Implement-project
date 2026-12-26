package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarListing
import com.example.data.remote.LemonCheckStatus
import com.example.data.remote.LemonCheckSummary
import com.example.data.remote.VehicleHistoryService
import com.example.data.remote.VehicleHistoryUiState
import com.example.data.remote.VinValidator
import com.example.data.remote.computeLemonCheckSummary
import com.example.data.remote.formatReportFreshness

@Composable
fun LemonCheckBadge(
    summary: LemonCheckSummary,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor) = when (summary.status) {
        LemonCheckStatus.CLEAN -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        LemonCheckStatus.OPEN_RECALLS -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        LemonCheckStatus.FLAGGED -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.onError
        LemonCheckStatus.NEEDS_VIN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        LemonCheckStatus.PARTIAL -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = containerColor,
        modifier = modifier.testTag("lemon_check_badge_${summary.status.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val icon = when (summary.status) {
                LemonCheckStatus.CLEAN -> Icons.Rounded.VerifiedUser
                LemonCheckStatus.OPEN_RECALLS, LemonCheckStatus.FLAGGED -> Icons.Rounded.WarningAmber
                LemonCheckStatus.NEEDS_VIN -> Icons.Rounded.Shield
                LemonCheckStatus.PARTIAL -> Icons.AutoMirrored.Rounded.FactCheck
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "Lemon Check: ${summary.badgeLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleHistoryReportCard(
    listing: CarListing,
    isOwner: Boolean,
    historyState: VehicleHistoryUiState,
    onViewReport: () -> Unit,
    onAskForVin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanVin = listing.vin
        ?.let { VinValidator.sanitizeInput(it) }
        ?.takeIf { VinValidator.isValid(it) }
    val carfaxUrl = VehicleHistoryService.buildCarfaxUrl(cleanVin)
    val autoCheckUrl = VehicleHistoryService.buildAutoCheckUrl(cleanVin)
    val isLoadingThisListing =
        historyState is VehicleHistoryUiState.Loading && historyState.listingId == listing.id

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("vehicle_history_card")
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.vehicle_history_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (cleanVin != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (cleanVin != null) "VIN Ready" else "VIN Unlisted",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cleanVin != null) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.vehicle_history_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (cleanVin != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "VIN: $cleanVin",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            val matchingReport = (historyState as? VehicleHistoryUiState.Success)?.report?.takeIf {
                it.listingId == listing.id || (cleanVin != null && it.vin == cleanVin)
            }

            if (matchingReport != null) {
                val summary = computeLemonCheckSummary(matchingReport)
                val freshness = formatReportFreshness(matchingReport)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lemon_check_card_summary")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LemonCheckBadge(summary = summary)
                            Text(
                                text = freshness,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = summary.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = onViewReport,
                enabled = !isLoadingThisListing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("view_history_report_button")
            ) {
                if (isLoadingThisListing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.loading_history_report))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.view_history_report))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openExternalUrl(context, carfaxUrl) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("purchase_carfax_button")
                ) {
                    Text(stringResource(R.string.buy_carfax_report))
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open CARFAX in browser",
                        modifier = Modifier.size(15.dp)
                    )
                }
                OutlinedButton(
                    onClick = { openExternalUrl(context, autoCheckUrl) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("purchase_autocheck_button")
                ) {
                    Text(stringResource(R.string.buy_autocheck_report))
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open AutoCheck in browser",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (cleanVin == null && !isOwner && listing.status == "active") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    TextButton(
                        onClick = onAskForVin,
                        modifier = Modifier.testTag("ask_seller_vin_button")
                    ) {
                        Text("Ask ${listing.sellerName} for VIN or Report")
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleHistoryReportDialog(
    historyState: VehicleHistoryUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vehicle History & Safety Report") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (historyState) {
                    is VehicleHistoryUiState.Idle -> Unit
                    is VehicleHistoryUiState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Querying NHTSA & VIN records…")
                        }
                    }

                    is VehicleHistoryUiState.Error -> {
                        Text(
                            text = historyState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = onRetry) {
                            Text("Retry")
                        }
                    }

                    is VehicleHistoryUiState.Success -> {
                        val report = historyState.report
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = report.vehicleLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = report.vin?.let { "VIN: $it" } ?: "VIN not listed by seller",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val summary = computeLemonCheckSummary(report)
                        val freshness = formatReportFreshness(report)

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lemon_check_dialog_summary")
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
                                    LemonCheckBadge(summary = summary)
                                    Text(
                                        text = freshness,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = summary.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (onRefresh != null) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Re-checks CarsXE & NHTSA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = onRefresh,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("refresh_history_report_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Refresh Report")
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // Official NHTSA Safety Recalls Section
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (report.recalls.isEmpty()) {
                                    Icons.Rounded.VerifiedUser
                                } else {
                                    Icons.Rounded.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (report.recalls.isEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "NHTSA Safety Recalls (${report.recalls.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Text(
                            text = report.recallStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        report.recalls.take(10).forEach { recall ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            append(recall.campaignNumber ?: "Recall")
                                            if (!recall.component.isNullOrBlank()) {
                                                append(" · ${recall.component}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!recall.summary.isNullOrBlank()) {
                                        Text(
                                            text = recall.summary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (!recall.consequence.isNullOrBlank()) {
                                        Text(
                                            text = "Risk: ${recall.consequence}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (!recall.remedy.isNullOrBlank()) {
                                        Text(
                                            text = "Remedy: ${recall.remedy}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // CarsXE / NMVTIS Title & History Section
                        Text(
                            text = "NMVTIS Title & History Records",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = report.commercialStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        report.commercialEvents.take(15).forEach { event ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = event.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!event.date.isNullOrBlank()) {
                                        Text(
                                            text = "Recorded: ${event.date}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Purchase Official Provider Report",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { openExternalUrl(context, report.carfaxPurchaseUrl) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("CARFAX")
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(context, report.autoCheckPurchaseUrl) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("AutoCheck")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No browser found to open $url",
            Toast.LENGTH_SHORT
        ).show()
    }
}
