package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalPostOffice
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.AchExceptionDecision
import com.example.data.model.AchExceptionStatus
import com.example.data.model.BillItemVisualStatus
import com.example.data.model.BillingPaymentChannel
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.PaperMailPreferences
import com.example.data.model.PaperMailScope
import com.example.data.model.StatementPeriodOption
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

data class GigLeaseBillingStatementPacket(
    val statementCode: String,
    val issuedIso: String,
    val vehicleTitle: String,
    val planTitle: String,
    val basePeriodDueUsd: Long,
    val carriedShortfallUsd: Long,
    val currentBillDueUsd: Long,
    val nextDueBillUsd: Long,
    val nextDueDateLabel: String,
    val totalLoggedPaidUsd: Long,
    val mailScope: PaperMailScope,
    val mailAddressBlock: String,
    val mailStatusLabel: String,
    val mailTrackingRef: String,
    val recentPaymentLines: List<String>,
    val achDecisionLines: List<String>,
    val legalNoticeLines: List<String>,
    val statementPeriodKey: String = "ALL",
    val statementPeriodLabel: String = "Full Statement History",
    val periodPaidUsd: Long = 0L,
    val periodShortfallRolledUsd: Long = 0L,
    val periodPaymentCount: Int = 0,
    val paymentStatusSummaryLine: String = "",
    val shortfallRolloverLines: List<String> = emptyList(),
    val mailingTrackingLines: List<String> = emptyList()
)

object GigLeaseStatementPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val CONTENT_BOTTOM_Y = 785f

    fun buildPacket(
        application: GigLeaseApplication,
        mailPrefs: PaperMailPreferences = GigLeaseBillingEngine.defaultPaperMailPreferences(application),
        issuedIso: String = GigLeasePickupPaymentEngine.todayIsoDate(),
        statementPeriodKey: String = "ALL"
    ): GigLeaseBillingStatementPacket {
        val summary = GigLeaseBillingEngine.calculateBillSummary(application)
        val schedule = GigLeasePickupPaymentEngine.calculateScheduleProgress(application)
        val plan = application.effectivePlan()
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val appIdSuffix = application.effectiveId().takeLast(6).uppercase(Locale.US).ifBlank { "LEASE1" }
        val normalizedPeriodKey = statementPeriodKey.trim().ifBlank { "ALL" }
        val periodLabel = GigLeaseBillingEngine.formatStatementMonthLabel(normalizedPeriodKey)
        val periodTag = if (normalizedPeriodKey.equals("ALL", ignoreCase = true)) {
            "ALL"
        } else {
            normalizedPeriodKey.replace("-", "")
        }

        val addressLine1 = listOf(mailPrefs.street.trim(), mailPrefs.unit.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val addressLine2 = listOfNotNull(
            mailPrefs.city.trim().takeIf { it.isNotBlank() },
            listOf(mailPrefs.stateCode.trim(), mailPrefs.zipCode.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
        ).joinToString(", ")
        val fullAddress = listOf(mailPrefs.recipient.trim(), addressLine1, addressLine2)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { "Mailing address not entered" }

        val periodLogs = GigLeaseBillingEngine.filterLogsForStatementPeriod(
            logs = application.leasePaymentLogs,
            periodKey = normalizedPeriodKey
        )
        val periodPaidUsd = periodLogs.sumOf { it.amountUsd }
        val periodShortfallUsd = periodLogs.sumOf { it.shortfallRolledUsd }

        val paidFullCount = periodLogs.count {
            GigLeaseBillingEngine.resolveBillItemStatus(it, application.achExceptionItems) == BillItemVisualStatus.PAID_IN_FULL
        }
        val rolledCount = periodLogs.count {
            GigLeaseBillingEngine.resolveBillItemStatus(it, application.achExceptionItems) == BillItemVisualStatus.SHORTFALL_ROLLED_OVER
        }
        val pendingAchCount = periodLogs.count {
            GigLeaseBillingEngine.resolveBillItemStatus(it, application.achExceptionItems) == BillItemVisualStatus.PENDING_ACH_CUTOFF
        }
        val statusSummary = "$paidFullCount Paid in Full · $rolledCount Shortfall Rolled Over · $pendingAchCount Pending ACH Cutoff"

        val paymentLines = periodLogs.map { log ->
            val ch = BillingPaymentChannel.fromKey(log.paymentChannel).label
            val last4Suffix = if (log.bankRefLast4.isNotBlank()) " (..${log.bankRefLast4})" else ""
            val visualStatus = GigLeaseBillingEngine.resolveBillItemStatus(log, application.achExceptionItems)
            val rollInfo = if (log.shortfallRolledUsd > 0L) {
                " · +${nf.format(log.shortfallRolledUsd)} rolled to next bill"
            } else {
                ""
            }
            val notePart = if (log.referenceNote.isNotBlank()) " · Note: ${log.referenceNote}" else ""
            "${log.paidDateIso.ifBlank { "Recorded" }}: ${nf.format(log.amountUsd)} (${log.daysCovered}d) via $ch$last4Suffix [${visualStatus.label}]$rollInfo$notePart"
        }.ifEmpty {
            listOf("No payment history entries recorded for $periodLabel.")
        }

        val rolloverLogs = periodLogs.filter { it.shortfallRolledUsd > 0L || it.insufficientFundsDeclared }
        val shortfallRolloverLines = buildList {
            rolloverLogs.forEach { log ->
                val ch = BillingPaymentChannel.fromKey(log.paymentChannel).label
                val last4Suffix = if (log.bankRefLast4.isNotBlank()) " ..${log.bankRefLast4}" else ""
                val visualStatus = GigLeaseBillingEngine.resolveBillItemStatus(log, application.achExceptionItems)
                add("${log.paidDateIso.ifBlank { "Recorded" }} · Paid ${nf.format(log.amountUsd)} via $ch$last4Suffix · Rolled ${nf.format(log.shortfallRolledUsd)} to next bill [${visualStatus.label}]")
            }
            if (application.carriedForwardShortfallUsd > 0L && rolloverLogs.isEmpty()) {
                add("Active carried shortfall balance: ${nf.format(application.carriedForwardShortfallUsd)} due on next cycle (${summary.nextDueDateLabel}).")
            }
            if (application.lastShortfallNote.isNotBlank()) {
                add("Latest rollover summary: ${application.lastShortfallNote}")
            }
            if (isEmpty()) {
                add("No shortfall rollovers recorded for $periodLabel. Account carried balance is ${nf.format(summary.carriedShortfallUsd)}.")
            }
        }

        val achLines = application.achExceptionItems.map { item ->
            val dec = AchExceptionDecision.fromKey(item.decision)
            val itemStatus = AchExceptionStatus.fromKey(item.status)
            val visual = GigLeaseBillingEngine.resolveAchItemVisualStatus(item)
            val suffix = if (item.accountLast4.isNotBlank()) " ..${item.accountLast4}" else ""
            val overdraft = if (item.overdraftFeeAccepted) " [Overdraft fee accepted]" else ""
            val rolledPart = if (item.rolledToNextBillUsd > 0L) " · Rolled ${nf.format(item.rolledToNextBillUsd)}" else " · Cleared ($0 rolled)"
            "${item.institutionLabel}$suffix · ${nf.format(item.amountUsd)} · ${dec.label} (${itemStatus.label} / ${visual.label})$rolledPart$overdraft · Cutoff: ${item.cutoffWindowLabel}"
        }.ifEmpty {
            listOf("No flagged external ACH return/pay exceptions recorded.")
        }

        val mailRecords = GigLeaseBillingEngine.buildMailingTrackingRecords(application, mailPrefs)
        val mailingTrackingLines = mailRecords.map { rec ->
            "${rec.trackingRef} · ${rec.statusLabel} (${rec.scopeLabel}) · Updated ${rec.updatedIso} · ${rec.recipientAddress} · ${rec.channelNote}"
        }

        val legalLines = buildList {
            add("1. Flexible Billing & Shortfall Rollover: Payments of any amount (including \$0 with an insufficient-funds notice) carry unpaid balances onto the next scheduled cycle.")
            add("2. ACH Return vs. Pay Notice: If your bank flags an external ACH item, switch Return to Pay before your bank's daily return cutoff (${GigLeaseBillingEngine.DEFAULT_ACH_CUTOFF_LABEL}) and review any bank overdraft fees.")
            add("3. Missed-Payment Safe Harbor: ${GigLeaseResponsibilityEngine.HARDSHIP_AND_LATE_OPTIONS.first()}")
            add("4. Paper & Legal Delivery: ${GigLeaseResponsibilityEngine.MISSED_PAYMENT_CONSEQUENCES.last()}")
        }

        return GigLeaseBillingStatementPacket(
            statementCode = "STMT-$periodTag-$appIdSuffix",
            issuedIso = issuedIso,
            vehicleTitle = application.vehicleTitle.ifBlank { "Approved Rent-to-Own Vehicle" },
            planTitle = plan.title,
            basePeriodDueUsd = summary.basePeriodDueUsd,
            carriedShortfallUsd = summary.carriedShortfallUsd,
            currentBillDueUsd = summary.currentBillDueUsd,
            nextDueBillUsd = summary.nextDueBillUsd,
            nextDueDateLabel = summary.nextDueDateLabel,
            totalLoggedPaidUsd = schedule.totalLoggedPaymentsUsd,
            mailScope = mailPrefs.scope,
            mailAddressBlock = fullAddress,
            mailStatusLabel = mailPrefs.status.label,
            mailTrackingRef = mailPrefs.trackingRef.ifBlank { "Local PDF / Not Dispatched" },
            recentPaymentLines = paymentLines,
            achDecisionLines = achLines,
            legalNoticeLines = legalLines,
            statementPeriodKey = normalizedPeriodKey,
            statementPeriodLabel = periodLabel,
            periodPaidUsd = periodPaidUsd,
            periodShortfallRolledUsd = periodShortfallUsd,
            periodPaymentCount = periodLogs.size,
            paymentStatusSummaryLine = statusSummary,
            shortfallRolloverLines = shortfallRolloverLines,
            mailingTrackingLines = mailingTrackingLines
        )
    }

    fun suggestedFileName(packet: GigLeaseBillingStatementPacket): String {
        val clean = packet.vehicleTitle.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_').take(24).ifEmpty { "Lease" }
        val periodPart = packet.statementPeriodKey.replace(Regex("[^a-zA-Z0-9_-]+"), "_")
        return "${clean}_Monthly_Statement_${periodPart}.pdf"
    }

    fun createPdfFile(context: Context, packet: GigLeaseBillingStatementPacket): File {
        val dir = File(context.cacheDir, "schedules").apply { mkdirs() }
        val outFile = File(dir, suggestedFileName(packet))
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(packet, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, packet: GigLeaseBillingStatementPacket): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file.")
            stream.use { writePdfToStream(packet, it, context) }
        }

    /**
     * Zero-permission download into Android Downloads/LocalLemonCar via MediaStore on API 29+.
     * On API 24-28 callers fall back to SAF CreateDocument ("application/pdf").
     */
    fun downloadPdfToDownloads(
        context: Context,
        packet: GigLeaseBillingStatementPacket
    ): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(UnsupportedOperationException("Use Save As file picker on Android 9 and below."))
        }
        return runCatching {
            val fileName = suggestedFileName(packet)
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LocalLemonCar")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create PDF entry in Downloads.")
            try {
                resolver.openOutputStream(itemUri)?.use { stream ->
                    writePdfToStream(packet, stream, context)
                } ?: error("Unable to write PDF to Downloads.")
                val completed = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(itemUri, completed, null, null)
                fileName
            } catch (err: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                throw err
            }
        }
    }

    fun sharePdf(context: Context, packet: GigLeaseBillingStatementPacket) {
        runCatching {
            val file = createPdfFile(context, packet)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${packet.vehicleTitle} — Monthly Statement (${packet.statementPeriodLabel})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Monthly Statement PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            Toast.makeText(context, "Could not share statement PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, packet: GigLeaseBillingStatementPacket) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is unavailable on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(suggestedFileName(packet))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                if (destination == null) {
                    callback.onWriteFailed("Missing print destination.")
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writePdfToStream(packet, out, context)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.localizedMessage ?: "Print write failed.")
                }
            }
        }
        runCatching {
            printManager.print("${packet.vehicleTitle} (${packet.statementPeriodLabel})", adapter, PrintAttributes.Builder().build())
        }.onFailure {
            Toast.makeText(context, "Could not launch system print dialog.", Toast.LENGTH_SHORT).show()
        }
    }

    fun writePdfToStream(
        packet: GigLeaseBillingStatementPacket,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val nativeResult = runCatching {
            val buffer = ByteArrayOutputStream()
            renderWithAndroidPdfDocument(packet, buffer, context)
            val bytes = buffer.toByteArray()
            if (bytes.size < 100) error("Empty PDF bytes")
            outputStream.write(bytes)
            outputStream.flush()
        }
        if (nativeResult.isFailure) {
            writeFallbackPdf14(packet, outputStream)
        }
    }

    private fun renderWithAndroidPdfDocument(
        packet: GigLeaseBillingStatementPacket,
        outputStream: OutputStream,
        context: Context?
    ) {
        val pdf = PdfDocument()
        try {
            val headerPaint = Paint().apply { color = Color.WHITE; textSize = 13.5f; isFakeBoldText = true; isAntiAlias = true }
            val subPaint = Paint().apply { color = BrandPdfPalette.HEADER_SUB_MINT; textSize = 9.2f; isAntiAlias = true }
            val sectionPaint = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 11f; isFakeBoldText = true; isAntiAlias = true }
            val labelPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 8.2f; isFakeBoldText = true; isAntiAlias = true }
            val valuePaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 10.5f; isFakeBoldText = true; isAntiAlias = true }
            val bodyPaint = Paint().apply { color = BrandPdfPalette.INK_SECONDARY; textSize = 9.0f; isAntiAlias = true }
            val cardBg = Paint().apply { color = BrandPdfPalette.SURFACE_LIGHT; style = Paint.Style.FILL }
            val cardBorder = Paint().apply { color = BrandPdfPalette.EMERALD_PRIMARY; style = Paint.Style.STROKE; strokeWidth = 1.2f }
            val footerPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 7.8f; isAntiAlias = true }

            var pageNumber = 1
            var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = currentPage.canvas

            fun drawPageFooter(pageIdx: Int) {
                canvas.drawText(
                    "Local Lemon Car · Page $pageIdx · Statement ${packet.statementCode} · No raw bank account or routing numbers stored.",
                    28f,
                    812f,
                    footerPaint
                )
            }

            fun startContinuationPage(sectionHint: String): Float {
                drawPageFooter(pageNumber)
                pdf.finishPage(currentPage)
                pageNumber += 1
                currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = currentPage.canvas
                BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 52f)
                canvas.drawText("MONTHLY STATEMENT (${packet.statementPeriodLabel.uppercase(Locale.US)}) · CONT.", 28f, 24f, headerPaint)
                canvas.drawText("Statement ID: ${packet.statementCode}  |  $sectionHint", 28f, 41f, subPaint)
                return 74f
            }

            // Page 1 Header
            BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 92f)
            BrandPdfPalette.drawBrandCrestBadge(canvas, context, 567f, 16f, size = 54f)
            canvas.drawText("LOCAL LEMON CAR · COMPREHENSIVE MONTHLY STATEMENT", 28f, 28f, headerPaint)
            canvas.drawText("Period: ${packet.statementPeriodLabel}  |  Statement ID: ${packet.statementCode}  |  Issued: ${packet.issuedIso}", 28f, 48f, subPaint)
            canvas.drawText("${packet.vehicleTitle.take(46)} · ${packet.planTitle}", 28f, 66f, subPaint)
            canvas.drawText("Scope: ${packet.mailScope.label} · Mail Status: ${packet.mailStatusLabel} (${packet.mailTrackingRef})", 28f, 82f, subPaint)

            // Summary Card
            canvas.drawRoundRect(28f, 106f, 567f, 232f, 8f, 8f, cardBg)
            canvas.drawRoundRect(28f, 106f, 567f, 232f, 8f, 8f, cardBorder)
            canvas.drawText("MONTHLY LEDGER, PAYMENTS & SHORTFALL SUMMARY", 42f, 125f, sectionPaint)
            canvas.drawText("BASE PERIOD", 42f, 144f, labelPaint)
            canvas.drawText(usd(packet.basePeriodDueUsd), 42f, 159f, valuePaint)
            canvas.drawText("PERIOD PAID (${packet.periodPaymentCount})", 152f, 144f, labelPaint)
            canvas.drawText(usd(packet.periodPaidUsd), 152f, 159f, valuePaint)
            canvas.drawText("PERIOD ROLLOVER", 268f, 144f, labelPaint)
            canvas.drawText(usd(packet.periodShortfallRolledUsd), 268f, 159f, valuePaint)
            canvas.drawText("CARRIED BALANCE", 378f, 144f, labelPaint)
            canvas.drawText(usd(packet.carriedShortfallUsd), 378f, 159f, valuePaint)
            canvas.drawText("NEXT DUE BILL", 482f, 144f, labelPaint)
            canvas.drawText(usd(packet.nextDueBillUsd), 482f, 159f, valuePaint)

            canvas.drawText("STATUS BREAKDOWN: ${packet.paymentStatusSummaryLine}", 42f, 181f, labelPaint)
            canvas.drawText("MAILING ADDRESS (${packet.mailStatusLabel.uppercase(Locale.US)} · ${packet.mailTrackingRef})", 42f, 198f, labelPaint)
            drawWrappedText(canvas, packet.mailAddressBlock, 42f, 212f, 510f, 11.5f, bodyPaint)

            var y = 252f

            fun drawSection(title: String, lines: List<String>, bulletPrefix: String = "• ") {
                if (y + 38f > CONTENT_BOTTOM_Y) {
                    y = startContinuationPage(title)
                }
                canvas.drawText(title, 28f, y, sectionPaint)
                y += 16f
                lines.forEach { rawLine ->
                    val text = "$bulletPrefix$rawLine"
                    val estLines = ((text.length / 82) + 1).coerceAtLeast(1)
                    val estHeight = estLines * 12.2f + 4f
                    if (y + estHeight > CONTENT_BOTTOM_Y) {
                        y = startContinuationPage(title)
                        canvas.drawText("$title (Cont.)", 28f, y, sectionPaint)
                        y += 16f
                    }
                    y = drawWrappedText(canvas, text, 28f, y, 536f, 12.2f, bodyPaint) + 3f
                }
                y += 8f
            }

            drawSection(
                title = "1. ALL SHORTFALL ROLLOVERS (${packet.shortfallRolloverLines.size})",
                lines = packet.shortfallRolloverLines.ifEmpty { listOf("No shortfall rollovers in this period.") }
            )
            drawSection(
                title = "2. EXTERNAL ACH RETURN VS. PAY CUTOFF DECISIONS (${packet.achDecisionLines.size})",
                lines = packet.achDecisionLines
            )
            drawSection(
                title = "3. COMPLETE PAYMENT HISTORY (${packet.recentPaymentLines.size})",
                lines = packet.recentPaymentLines
            )
            drawSection(
                title = "4. MAILING TRACKING RECORDS (${packet.mailingTrackingLines.size})",
                lines = packet.mailingTrackingLines.ifEmpty {
                    listOf("${packet.mailTrackingRef} · ${packet.mailStatusLabel} · ${packet.mailAddressBlock}")
                }
            )
            drawSection(
                title = "5. LEGAL NOTICES & HARDSHIP DISCLOSURES",
                lines = packet.legalNoticeLines,
                bulletPrefix = ""
            )

            drawPageFooter(pageNumber)
            pdf.finishPage(currentPage)
            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
    }

    internal fun writeFallbackPdf14(
        packet: GigLeaseBillingStatementPacket,
        outputStream: OutputStream
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val rawLines = buildList {
            add("LOCAL LEMON CAR - COMPREHENSIVE MONTHLY STATEMENT (${packet.statementCode})")
            add("Period: ${packet.statementPeriodLabel} | Issued: ${packet.issuedIso} | Scope: ${packet.mailScope.label}")
            add("Vehicle: ${packet.vehicleTitle} | Plan: ${packet.planTitle}")
            add("Base Period: ${usd(packet.basePeriodDueUsd)} | Period Paid: ${usd(packet.periodPaidUsd)} | Period Rolled: ${usd(packet.periodShortfallRolledUsd)}")
            add("Carried Balance: ${usd(packet.carriedShortfallUsd)} | Next Due Bill: ${usd(packet.nextDueBillUsd)} | Total Logged: ${usd(packet.totalLoggedPaidUsd)}")
            add("Statuses: ${packet.paymentStatusSummaryLine}")
            add("Mailing Address: ${packet.mailAddressBlock} (${packet.mailStatusLabel} · ${packet.mailTrackingRef})")
            add("")
            add("--- ALL SHORTFALL ROLLOVERS ---")
            (packet.shortfallRolloverLines.ifEmpty { listOf("None") }).forEach { add(it) }
            add("")
            add("--- ACH RETURN VS. PAY EXCEPTIONS ---")
            packet.achDecisionLines.forEach { add(it) }
            add("")
            add("--- COMPLETE PAYMENT HISTORY (${packet.recentPaymentLines.size}) ---")
            packet.recentPaymentLines.forEach { add(it) }
            add("")
            add("--- MAILING TRACKING RECORDS (${packet.mailingTrackingLines.size}) ---")
            (packet.mailingTrackingLines.ifEmpty {
                listOf("${packet.mailTrackingRef} | ${packet.mailStatusLabel} | ${packet.mailAddressBlock}")
            }).forEach { add(it) }
            add("")
            add("--- LEGAL NOTICES & HARDSHIP DISCLOSURES ---")
            packet.legalNoticeLines.forEach { add(it) }
        }

        val wrappedLines = rawLines.flatMap { line ->
            if (line.isEmpty()) listOf("") else line.chunked(90)
        }
        val linesPerPage = 48
        val pageChunks = wrappedLines.chunked(linesPerPage).ifEmpty { listOf(listOf("")) }

        val objects = mutableListOf<String>()
        // Obj 1: Catalog, Obj 2: Pages, Obj 3: Font
        val pageObjIds = mutableListOf<Int>()
        var nextObjId = 4
        val pageStreams = pageChunks.mapIndexed { pageIdx, lines ->
            val pageObjId = nextObjId++
            val contentObjId = nextObjId++
            pageObjIds.add(pageObjId)
            val streamText = buildString {
                append("BT\n/F1 9.5 Tf\n34 800 Td\n14 TL\n")
                lines.forEachIndexed { idx, part ->
                    if (idx == 0) {
                        append("(${esc(part)}) Tj\n")
                    } else {
                        append("T* (${esc(part)}) Tj\n")
                    }
                }
                append("T* (Page ${pageIdx + 1} of ${pageChunks.size} - ${esc(packet.statementCode)}) Tj\n")
                append("ET\n")
            }
            Triple(pageObjId, contentObjId, streamText)
        }

        val kidsList = pageObjIds.joinToString(" ") { "$it 0 R" }
        objects += "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"
        objects += "2 0 obj\n<< /Type /Pages /Kids [$kidsList] /Count ${pageObjIds.size} >>\nendobj\n"
        objects += "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        pageStreams.forEach { (pageId, contentId, streamText) ->
            val byteLen = streamText.toByteArray(Charsets.US_ASCII).size
            objects += "$pageId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Contents $contentId 0 R /Resources << /Font << /F1 3 0 R >> >> >>\nendobj\n"
            objects += "$contentId 0 obj\n<< /Length $byteLen >>\nstream\n${streamText}endstream\nendobj\n"
        }

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefStart = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.drop(1).forEach { off ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        outputStream.write(sb.toString().toByteArray(Charsets.US_ASCII))
        outputStream.flush()
    }

    private fun drawWrappedText(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ): Float {
        val words = text.split(" ")
        var line = StringBuilder()
        var y = startY
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line.toString(), x, y, paint)
                line = StringBuilder(word)
                y += lineHeight
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun usd(amount: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GigLeaseStatementPdfDialog(
    packet: GigLeaseBillingStatementPacket,
    onDismiss: () -> Unit,
    availablePeriods: List<StatementPeriodOption> = emptyList(),
    selectedPeriodKey: String = packet.statementPeriodKey,
    onSelectPeriod: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    var downloadStatusMessage by remember(packet.statementCode) { mutableStateOf<String?>(null) }
    var downloadErrorMessage by remember(packet.statementCode) { mutableStateOf<String?>(null) }

    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            GigLeaseStatementPdfExporter.savePdfToUri(context, uri, packet)
                .onSuccess {
                    downloadErrorMessage = null
                    downloadStatusMessage = "Saved ${GigLeaseStatementPdfExporter.suggestedFileName(packet)}"
                    Toast.makeText(context, "Saved monthly statement PDF.", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    downloadErrorMessage = "Could not save PDF to selected destination."
                    Toast.makeText(context, "Could not save PDF.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("gig_statement_pdf_dialog"),
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = CobaltPrimary)
                Column {
                    Text(
                        text = "Printable Bill & Legal PDF",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Monthly Statement · ${packet.statementPeriodLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = CobaltPrimary,
                        modifier = Modifier.testTag("gig_statement_pdf_period_label")
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (availablePeriods.isNotEmpty() && onSelectPeriod != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availablePeriods.forEach { period ->
                            FilterChip(
                                selected = selectedPeriodKey == period.key,
                                onClick = { onSelectPeriod(period.key) },
                                label = { Text(period.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltContainer,
                                    selectedLabelColor = CobaltOnContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_statement_dialog_period_${period.key}")
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${packet.statementCode} · ${packet.mailScope.label}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CobaltOnContainer
                        )
                        Text(
                            text = "Paid in period: ${nf.format(packet.periodPaidUsd)} (${packet.periodPaymentCount} entries) · Shortfalls rolled: ${nf.format(packet.periodShortfallRolledUsd)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Base period: ${nf.format(packet.basePeriodDueUsd)} · Shortfall carried: ${nf.format(packet.carriedShortfallUsd)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Next due bill total: ${nf.format(packet.nextDueBillUsd)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CobaltPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberSecondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_statement_pdf_rollovers_section")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Shortfall Rollovers & ACH Decisions (${packet.shortfallRolloverLines.size + packet.achDecisionLines.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AmberSecondaryOnContainer
                        )
                        packet.shortfallRolloverLines.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        packet.achDecisionLines.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_statement_pdf_payments_section")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Complete Payment History (${packet.periodPaymentCount})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (packet.paymentStatusSummaryLine.isNotBlank()) {
                            Text(
                                text = packet.paymentStatusSummaryLine,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = CobaltPrimary
                            )
                        }
                        packet.recentPaymentLines.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldTertiaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_statement_pdf_mailing_section")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalPostOffice,
                            contentDescription = null,
                            tint = EmeraldTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Mailing Tracking Records (${packet.mailingTrackingLines.size.coerceAtLeast(1)})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldTertiaryOnContainer
                            )
                            Text(
                                text = "Mail Status: ${packet.mailStatusLabel} (${packet.mailTrackingRef})",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldTertiaryOnContainer
                            )
                            packet.mailingTrackingLines.forEach { record ->
                                Text(
                                    text = "• $record",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = "Included Legal Notices",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                packet.legalNoticeLines.forEach { notice ->
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (downloadStatusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldTertiaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gig_statement_pdf_download_status")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = downloadStatusMessage ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldTertiaryOnContainer
                            )
                        }
                    }
                }

                if (downloadErrorMessage != null) {
                    Text(
                        text = downloadErrorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val res = GigLeaseStatementPdfExporter.downloadPdfToDownloads(context, packet)
                        res.onSuccess { fileName ->
                            downloadErrorMessage = null
                            downloadStatusMessage = "Downloaded to Downloads/LocalLemonCar/$fileName"
                            Toast.makeText(context, "Downloaded $fileName", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            if (err is UnsupportedOperationException) {
                                saveDocLauncher.launch(GigLeaseStatementPdfExporter.suggestedFileName(packet))
                            } else {
                                downloadErrorMessage = err.localizedMessage ?: "Download failed."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("gig_statement_pdf_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download Monthly PDF", color = ComposeColor.White)
                }

                Button(
                    onClick = {
                        saveDocLauncher.launch(GigLeaseStatementPdfExporter.suggestedFileName(packet))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("gig_statement_pdf_save_button")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF Packet As...", color = ComposeColor.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { GigLeaseStatementPdfExporter.printPdf(context, packet) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("gig_statement_pdf_print_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print")
                    }
                    OutlinedButton(
                        onClick = { GigLeaseStatementPdfExporter.sharePdf(context, packet) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("gig_statement_pdf_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("gig_statement_pdf_close_button")
            ) {
                Text("Close")
            }
        }
    )
}
