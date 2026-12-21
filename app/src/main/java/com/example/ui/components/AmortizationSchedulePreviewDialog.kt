package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AmortizationScheduleDocument
import com.example.data.model.FinancingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AmortizationSchedulePreviewDialog(
    document: AmortizationScheduleDocument,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val pageCount = remember(document.rows.size) {
        LoanLeasePdfExporter.paginateRows(document.rows).size
    }
    val headers = remember(document.estimate.mode) {
        LoanLeasePdfExporter.columnHeaders(document.estimate.mode)
    }
    val formattedApr = remember(document.estimate.interestRatePercent) {
        String.format(Locale.US, "%.2f", document.estimate.interestRatePercent)
            .trimEnd('0')
            .trimEnd('.')
    }
    val formattedMf = remember(document.estimate.moneyFactor) {
        String.format(Locale.US, "%.5f", document.estimate.moneyFactor)
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val result = withContext(Dispatchers.IO) {
                    LoanLeasePdfExporter.savePdfToUri(context, uri, document)
                }
                isExporting = false
                val msg = if (result.isSuccess) {
                    context.getString(R.string.schedule_saved_toast)
                } else {
                    context.getString(R.string.schedule_save_error_toast)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Column {
                            Text(
                                text = stringResource(
                                    if (document.estimate.mode == FinancingMode.LOAN) {
                                        R.string.schedule_preview_loan_title
                                    } else {
                                        R.string.schedule_preview_lease_title
                                    }
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${document.estimate.termMonths} months · $pageCount PDF ${if (pageCount == 1) "page" else "pages"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_schedule_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close schedule preview"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            enabled = !isExporting,
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    withContext(Dispatchers.IO) {
                                        LoanLeasePdfExporter.createPdfFile(context, document)
                                    }
                                    isExporting = false
                                    LoanLeasePdfExporter.sharePdf(context, document)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_schedule_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.schedule_share_pdf))
                        }

                        Button(
                            enabled = !isExporting,
                            onClick = {
                                saveLauncher.launch(LoanLeasePdfExporter.suggestedFileName(document))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_schedule_pdf_button")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.schedule_save_pdf))
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("amortization_schedule_preview_dialog")
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header & Vehicle Overview Card
                    item(key = "header_card") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = document.vehicleTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildString {
                                                append(document.scheduleId)
                                                document.vin?.let { append(" · VIN $it") }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$pageCount ${if (pageCount == 1) "Page" else "Pages"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }

                                // No-credit / No-work-history badge
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = buildString {
                                                append("No Credit Check · No Work History Required")
                                                if (document.instantApprovalActive) append(" · Instant Approval")
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                                val est = document.estimate
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ScheduleSummaryMetric(
                                        label = "Monthly",
                                        value = "${Formatters.price(est.monthlyPayment)}/mo",
                                        highlight = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ScheduleSummaryMetric(
                                        label = "Down Payment",
                                        value = "${est.downPaymentPercent}% (${Formatters.price(est.downPaymentAmount)})",
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    ScheduleSummaryMetric(
                                        label = if (est.mode == FinancingMode.LOAN) "APR / Term" else "APR (MF) / Term",
                                        value = if (est.mode == FinancingMode.LOAN) {
                                            "$formattedApr% · ${est.termMonths}m"
                                        } else {
                                            "$formattedApr% ($formattedMf)"
                                        },
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ScheduleSummaryMetric(
                                        label = if (est.mode == FinancingMode.LOAN) "Financed" else "Cap Cost",
                                        value = Formatters.price(est.financedAmount),
                                        modifier = Modifier.weight(1f)
                                    )
                                    ScheduleSummaryMetric(
                                        label = if (est.mode == FinancingMode.LOAN) "Total Interest" else "Total Rent Fee",
                                        value = Formatters.price(document.totalCostChargesPaid),
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    ScheduleSummaryMetric(
                                        label = if (est.mode == FinancingMode.LOAN) "Total Payments" else "Residual (${est.residualPercent}%)",
                                        value = if (est.mode == FinancingMode.LOAN) {
                                            Formatters.price(document.totalScheduledPayments)
                                        } else {
                                            Formatters.price(est.residualValue)
                                        },
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }
                        }
                    }

                    // Sticky Column Header Row
                    stickyHeader(key = "table_header") {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_table_header")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScheduleHeaderCell(headers[0], weight = 0.65f, alignEnd = false)
                                ScheduleHeaderCell(headers[1], weight = 1.15f, alignEnd = true)
                                ScheduleHeaderCell(headers[2], weight = 0.95f, alignEnd = true)
                                ScheduleHeaderCell(headers[3], weight = 0.95f, alignEnd = true)
                                ScheduleHeaderCell(headers[4], weight = 1.1f, alignEnd = true)
                            }
                        }
                    }

                    // Full Month-by-Month Rows
                    itemsIndexed(
                        items = document.rows,
                        key = { _, row -> row.monthNumber }
                    ) { index, row ->
                        val rowBg = if (index % 2 == 1) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .testTag("schedule_row_${row.monthNumber}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScheduleValueCell("Mo ${row.monthNumber}", weight = 0.65f, alignEnd = false)
                                ScheduleValueCell(Formatters.price(row.primaryComponent), weight = 1.15f, alignEnd = true)
                                ScheduleValueCell(Formatters.price(row.costComponent), weight = 0.95f, alignEnd = true)
                                ScheduleValueCell(
                                    Formatters.price(row.paymentAmount),
                                    weight = 0.95f,
                                    alignEnd = true,
                                    bold = true
                                )
                                ScheduleValueCell(Formatters.price(row.endingBalance), weight = 1.1f, alignEnd = true)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        }
                    }

                    // Totals Footer Row
                    item(key = "totals_row") {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_totals_row")
                        ) {
                            val finalBal = document.rows.lastOrNull()?.endingBalance ?: 0L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScheduleValueCell("Total", weight = 0.65f, alignEnd = false, bold = true)
                                ScheduleValueCell(Formatters.price(document.totalPrimaryPaid), weight = 1.15f, alignEnd = true, bold = true)
                                ScheduleValueCell(Formatters.price(document.totalCostChargesPaid), weight = 0.95f, alignEnd = true, bold = true)
                                ScheduleValueCell(Formatters.price(document.totalScheduledPayments), weight = 0.95f, alignEnd = true, bold = true)
                                ScheduleValueCell(Formatters.price(finalBal), weight = 1.1f, alignEnd = true, bold = true)
                            }
                        }
                    }

                    // Informational footer disclaimer
                    item(key = "disclaimer") {
                        Text(
                            text = stringResource(R.string.loan_lease_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ScheduleHeaderCell(
    text: String,
    weight: Float,
    alignEnd: Boolean
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ScheduleValueCell(
    text: String,
    weight: Float,
    alignEnd: Boolean,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = MaterialTheme.typography.bodySmall.fontFamily,
            fontSize = 11.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(weight)
    )
}
