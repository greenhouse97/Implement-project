package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.AmortizationRow
import com.example.data.model.AmortizationScheduleDocument
import com.example.data.model.FinancingMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

object LoanLeasePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val FIRST_PAGE_MAX_ROWS = 26
    private const val CONTINUATION_PAGE_MAX_ROWS = 34

    fun suggestedFileName(doc: AmortizationScheduleDocument): String {
        val cleanTitle = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifEmpty { "Vehicle" }
        val modeWord = if (doc.estimate.mode == FinancingMode.LOAN) "Loan" else "Lease"
        return "${cleanTitle}_${modeWord}_${doc.estimate.termMonths}mo_Schedule.pdf"
    }

    fun columnHeaders(mode: FinancingMode): List<String> = when (mode) {
        FinancingMode.LOAN -> listOf("Month", "Principal", "Interest", "Payment", "Balance")
        FinancingMode.LEASE -> listOf("Month", "Depreciation", "Rent Fee", "Payment", "Book Balance")
    }

    fun paginateRows(rows: List<AmortizationRow>): List<List<AmortizationRow>> {
        if (rows.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<List<AmortizationRow>>()
        val firstSlice = rows.take(FIRST_PAGE_MAX_ROWS)
        pages.add(firstSlice)
        var index = firstSlice.size
        while (index < rows.size) {
            val end = (index + CONTINUATION_PAGE_MAX_ROWS).coerceAtMost(rows.size)
            pages.add(rows.subList(index, end))
            index = end
        }
        return pages
    }

    fun createPdfFile(context: Context, doc: AmortizationScheduleDocument): File {
        val dir = File(context.cacheDir, "schedules").apply { mkdirs() }
        val safeId = doc.scheduleId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeId.pdf")
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(doc, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: AmortizationScheduleDocument): Result<Unit> {
        return runCatching {
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            outputStream.use { stream ->
                writePdfToStream(doc, stream, context)
            }
        }
    }

    fun sharePdf(context: Context, doc: AmortizationScheduleDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val modeLabel = if (doc.estimate.mode == FinancingMode.LOAN) "Loan Amortization" else "Lease Payment"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${doc.vehicleTitle} — $modeLabel Schedule (${doc.estimate.termMonths} mo)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Amortization Schedule PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share PDF schedule on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun writePdfToStream(
        doc: AmortizationScheduleDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val pages = paginateRows(doc.rows)
        val nativeResult = runCatching {
            val buffer = ByteArrayOutputStream()
            renderWithAndroidPdfDocument(doc, pages, buffer, context)
            val bytes = buffer.toByteArray()
            if (bytes.size < 100) error("Empty PDF output from PdfDocument")
            outputStream.write(bytes)
            outputStream.flush()
        }
        if (nativeResult.isFailure) {
            writeFallbackMultiPagePdf14(doc, pages, outputStream)
        }
    }

    private fun renderWithAndroidPdfDocument(
        doc: AmortizationScheduleDocument,
        pages: List<List<AmortizationRow>>,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val pdf = PdfDocument()
        try {
            val emeraldBgPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_BG
                style = Paint.Style.FILL
            }
            val emeraldTextPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_INK
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 14.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headerSubPaint = Paint().apply {
                color = BrandPdfPalette.HEADER_SUB_MINT
                textSize = 10.5f
                isAntiAlias = true
            }
            val summaryBoxPaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_VARIANT
                style = Paint.Style.FILL
            }
            val summaryLabelPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 9f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val summaryValuePaint = Paint().apply {
                color = BrandPdfPalette.INK_PRIMARY
                textSize = 12f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val tableHeaderBgPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                style = Paint.Style.FILL
            }
            val tableHeaderTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val zebraPaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_LIGHT
                style = Paint.Style.FILL
            }
            val rowTextPaint = Paint().apply {
                color = BrandPdfPalette.INK_PRIMARY
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }
            val rowBoldPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
                isFakeBoldText = true
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = BrandPdfPalette.STROKE_SLATE
                strokeWidth = 0.8f
            }
            val totalsBgPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_BG
                style = Paint.Style.FILL
            }
            val footerPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 8.5f
                isAntiAlias = true
            }

            val totalPages = pages.size
            val colX = floatArrayOf(42f, 120f, 232f, 344f, 456f)
            val headers = columnHeaders(doc.estimate.mode)
            val est = doc.estimate
            val aprStr = formatApr(est.interestRatePercent)
            val mfStr = String.format(Locale.US, "%.5f", est.moneyFactor)

            pages.forEachIndexed { pageIndex, pageRows ->
                val pageNumber = pageIndex + 1
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                val isFirstPage = pageIndex == 0
                val isLastPage = pageIndex == pages.lastIndex

                var tableStartY: Float
                if (isFirstPage) {
                    BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 96f)
                    BrandPdfPalette.drawBrandCrestBadge(canvas, context, 563f, 18f, size = 58f)
                    val modeHeadline = if (est.mode == FinancingMode.LOAN) {
                        "LOCAL LEMON CAR · LOAN AMORTIZATION SCHEDULE"
                    } else {
                        "LOCAL LEMON CAR · LEASE PAYMENT SCHEDULE"
                    }
                    canvas.drawText(modeHeadline, 32f, 32f, headerTitlePaint)
                    canvas.drawText(
                        "${doc.vehicleTitle}${doc.vin?.let { "  |  VIN: $it" } ?: ""}",
                        32f,
                        54f,
                        headerSubPaint
                    )
                    canvas.drawText(
                        "Schedule ID: ${doc.scheduleId}   |   Generated: ${doc.generatedLabel}",
                        32f,
                        74f,
                        headerSubPaint
                    )

                    // Trust badge bar
                    canvas.drawRoundRect(32f, 106f, 563f, 128f, 6f, 6f, emeraldBgPaint)
                    val approvalSuffix = if (doc.instantApprovalActive) "  ·  Instant Approval Active" else ""
                    canvas.drawText(
                        "NO CREDIT CHECK · NO WORK HISTORY REQUIRED$approvalSuffix",
                        44f,
                        120.5f,
                        emeraldTextPaint
                    )

                    // 2x3 summary cards
                    canvas.drawRoundRect(32f, 136f, 563f, 214f, 8f, 8f, summaryBoxPaint)
                    canvas.drawText("MONTHLY PAYMENT", 44f, 154f, summaryLabelPaint)
                    canvas.drawText("${usd(est.monthlyPayment)} / mo", 44f, 170f, summaryValuePaint)

                    canvas.drawText("VEHICLE PRICE / DOWN", 215f, 154f, summaryLabelPaint)
                    canvas.drawText(
                        "${usd(est.vehiclePrice)} / ${usd(est.downPaymentAmount)} (${est.downPaymentPercent}%)",
                        215f,
                        170f,
                        summaryValuePaint
                    )

                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) "FINANCED / APR" else "CAP COST / RESIDUAL",
                        400f,
                        154f,
                        summaryLabelPaint
                    )
                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) {
                            "${usd(est.financedAmount)} @ $aprStr%"
                        } else {
                            "${usd(est.financedAmount)} / ${usd(est.residualValue)}"
                        },
                        400f,
                        170f,
                        summaryValuePaint
                    )

                    canvas.drawText("TERM LENGTH", 44f, 190f, summaryLabelPaint)
                    canvas.drawText("${est.termMonths} Months", 44f, 206f, summaryValuePaint)

                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) "RATE (APR)" else "APR / MONEY FACTOR",
                        215f,
                        190f,
                        summaryLabelPaint
                    )
                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) "$aprStr% APR" else "$aprStr% (MF $mfStr)",
                        215f,
                        206f,
                        summaryValuePaint
                    )

                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) "TOTAL EST. INTEREST" else "TOTAL RENT / BUYOUT",
                        400f,
                        190f,
                        summaryLabelPaint
                    )
                    canvas.drawText(
                        if (est.mode == FinancingMode.LOAN) {
                            usd(doc.totalCostChargesPaid)
                        } else {
                            "${usd(doc.totalCostChargesPaid)} / ${est.residualPercent}%"
                        },
                        400f,
                        206f,
                        summaryValuePaint
                    )

                    tableStartY = 226f
                } else {
                    BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 54f)
                    canvas.drawText(
                        "LOCAL LEMON CAR · ${doc.vehicleTitle}",
                        32f,
                        24f,
                        headerTitlePaint
                    )
                    canvas.drawText(
                        "${est.mode.label} Schedule (${est.termMonths} Months @ $aprStr% APR) — Continued",
                        32f,
                        42f,
                        headerSubPaint
                    )
                    tableStartY = 68f
                }

                // Table column header
                canvas.drawRect(32f, tableStartY, 563f, tableStartY + 22f, tableHeaderBgPaint)
                headers.forEachIndexed { idx, label ->
                    canvas.drawText(label, colX[idx], tableStartY + 14.5f, tableHeaderTextPaint)
                }

                var y = tableStartY + 22f
                val rowHeight = 19f
                pageRows.forEachIndexed { idx, row ->
                    if (idx % 2 == 1) {
                        canvas.drawRect(32f, y, 563f, y + rowHeight, zebraPaint)
                    }
                    val baseline = y + 13.5f
                    canvas.drawText("Mo ${row.monthNumber}", colX[0], baseline, rowTextPaint)
                    canvas.drawText(usd(row.primaryComponent), colX[1], baseline, rowTextPaint)
                    canvas.drawText(usd(row.costComponent), colX[2], baseline, rowTextPaint)
                    canvas.drawText(usd(row.paymentAmount), colX[3], baseline, rowBoldPaint)
                    canvas.drawText(usd(row.endingBalance), colX[4], baseline, rowTextPaint)
                    y += rowHeight
                    canvas.drawLine(32f, y, 563f, y, dividerPaint)
                }

                if (isLastPage) {
                    val totalsY = y + 6f
                    canvas.drawRoundRect(32f, totalsY, 563f, totalsY + 24f, 4f, 4f, totalsBgPaint)
                    val tBase = totalsY + 15.5f
                    canvas.drawText("TOTAL", colX[0], tBase, rowBoldPaint)
                    canvas.drawText(usd(doc.totalPrimaryPaid), colX[1], tBase, rowBoldPaint)
                    canvas.drawText(usd(doc.totalCostChargesPaid), colX[2], tBase, rowBoldPaint)
                    canvas.drawText(usd(doc.totalScheduledPayments), colX[3], tBase, rowBoldPaint)
                    val finalBal = doc.rows.lastOrNull()?.endingBalance ?: 0L
                    canvas.drawText(usd(finalBal), colX[4], tBase, rowBoldPaint)
                }

                // Page Footer
                canvas.drawLine(32f, 792f, 563f, 792f, dividerPaint)
                canvas.drawText(
                    "Informational schedule only · No credit check or work history required · Not a credit/loan offer.",
                    32f,
                    808f,
                    footerPaint
                )
                canvas.drawText(
                    "Page $pageNumber of $totalPages",
                    502f,
                    808f,
                    footerPaint
                )

                pdf.finishPage(page)
            }

            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
    }

    /**
     * Pure-ASCII multi-page PDF 1.4 writer used as a fallback if Android PdfDocument
     * cannot allocate native graphics surfaces (e.g., headless JVM/unit-test environments).
     */
    internal fun writeFallbackMultiPagePdf14(
        doc: AmortizationScheduleDocument,
        pages: List<List<AmortizationRow>>,
        outputStream: OutputStream
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val headers = columnHeaders(doc.estimate.mode)
        val headerLine = String.format(
            Locale.US,
            "%-8s %12s %12s %12s %14s",
            headers[0],
            headers[1],
            headers[2],
            headers[3],
            headers[4]
        )
        val totalPages = pages.size
        val aprStr = formatApr(doc.estimate.interestRatePercent)

        val pageStreams = pages.mapIndexed { pageIdx, pageRows ->
            val lines = mutableListOf<String>()
            if (pageIdx == 0) {
                val modeTitle = if (doc.estimate.mode == FinancingMode.LOAN) {
                    "LOCAL LEMON CAR - LOAN AMORTIZATION SCHEDULE"
                } else {
                    "LOCAL LEMON CAR - LEASE PAYMENT SCHEDULE"
                }
                lines.add(modeTitle)
                lines.add("Vehicle: ${doc.vehicleTitle}${doc.vin?.let { " | VIN: $it" } ?: ""}")
                lines.add("Schedule ID: ${doc.scheduleId} | Generated: ${doc.generatedLabel}")
                lines.add("No Credit Check Required | No Work History Required${if (doc.instantApprovalActive) " | Instant Approval Active" else ""}")
                lines.add(
                    "Monthly: ${usd(doc.estimate.monthlyPayment)}/mo | Price: ${usd(doc.estimate.vehiclePrice)} | Down: ${usd(doc.estimate.downPaymentAmount)} (${doc.estimate.downPaymentPercent}%) | Rate: $aprStr% | Term: ${doc.estimate.termMonths} mo"
                )
                if (doc.estimate.mode == FinancingMode.LEASE) {
                    lines.add("Cap Cost: ${usd(doc.estimate.financedAmount)} | Residual (${doc.estimate.residualPercent}%): ${usd(doc.estimate.residualValue)} | MF: ${String.format(Locale.US, "%.5f", doc.estimate.moneyFactor)}")
                } else {
                    lines.add("Financed: ${usd(doc.estimate.financedAmount)} | Est. Total Interest: ${usd(doc.totalCostChargesPaid)}")
                }
                lines.add("")
            } else {
                lines.add("LOCAL LEMON CAR - ${doc.vehicleTitle} (${doc.estimate.mode.label} Schedule - Continued)")
                lines.add("")
            }

            lines.add(headerLine)
            lines.add("-".repeat(64))
            pageRows.forEach { row ->
                lines.add(
                    String.format(
                        Locale.US,
                        "%-8s %12s %12s %12s %14s",
                        "Mo ${row.monthNumber}",
                        usd(row.primaryComponent),
                        usd(row.costComponent),
                        usd(row.paymentAmount),
                        usd(row.endingBalance)
                    )
                )
            }
            if (pageIdx == pages.lastIndex) {
                lines.add("-".repeat(64))
                val finalBal = doc.rows.lastOrNull()?.endingBalance ?: 0L
                lines.add(
                    String.format(
                        Locale.US,
                        "%-8s %12s %12s %12s %14s",
                        "TOTAL",
                        usd(doc.totalPrimaryPaid),
                        usd(doc.totalCostChargesPaid),
                        usd(doc.totalScheduledPayments),
                        usd(finalBal)
                    )
                )
            }
            lines.add("")
            lines.add("Informational schedule only (No credit/work check) | Page ${pageIdx + 1} of $totalPages")

            buildString {
                append("BT\n/F1 10 Tf\n36 800 Td\n14 TL\n")
                lines.forEachIndexed { idx, line ->
                    if (idx == 0) {
                        append("(${esc(line)}) Tj\n")
                    } else {
                        append("T* (${esc(line)}) Tj\n")
                    }
                }
                append("ET\n")
            }
        }

        // Object layout:
        // 1: Catalog
        // 2: Pages
        // 3: Font (/F1 Courier for tabular columns)
        // 4..(4 + 2*N - 1): alternating Page object & Content Stream object
        val objects = mutableListOf<String>()
        val pageObjIds = (0 until pageStreams.size).map { 4 + it * 2 }
        val kidsRef = pageObjIds.joinToString(" ") { "$it 0 R" }

        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kidsRef] /Count ${pageStreams.size} >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n")

        pageStreams.forEachIndexed { idx, streamText ->
            val pageObjId = 4 + idx * 2
            val contentObjId = pageObjId + 1
            val contentBytes = streamText.toByteArray(Charsets.US_ASCII)
            objects.add(
                "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Contents $contentObjId 0 R /Resources << /Font << /F1 3 0 R >> >> >>\nendobj\n"
            )
            objects.add(
                "$contentObjId 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n${streamText}endstream\nendobj\n"
            )
        }

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefStart = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        offsets.drop(1).forEach { off ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        sb.append("startxref\n$xrefStart\n%%EOF\n")

        outputStream.write(sb.toString().toByteArray(Charsets.US_ASCII))
        outputStream.flush()
    }

    private fun usd(amount: Long): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amount)

    private fun formatApr(rate: Double): String =
        String.format(Locale.US, "%.2f", rate).trimEnd('0').trimEnd('.')
}
