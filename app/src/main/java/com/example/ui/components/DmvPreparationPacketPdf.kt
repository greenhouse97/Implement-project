package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.OutStateImportComplianceEngine
import com.example.data.model.OutStateImportPrep
import com.example.data.model.SellerTitlePrep
import com.example.data.model.StatutoryTitlingCatalog
import com.example.data.model.TitleDeadlineEngine
import com.example.data.model.TitleDeadlineItem
import com.example.data.model.TitleReadinessStatus
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DmvPreparationPacketDocument(
    val packetId: String,
    val vehicleTitle: String,
    val vin: String?,
    val msoHint: String?,
    val stateCode: String,
    val countyName: String,
    val cityName: String,
    val dmvAgencyName: String,
    val readinessStatus: TitleReadinessStatus,
    val verifiedCount: Int,
    val totalCount: Int,
    val estimatedFirstTimeFeesUsd: Long,
    val combinedTaxPercent: Double,
    val feeBreakdown: List<Pair<String, Long>>,
    val requirements: List<DmvPacketReqRow>,
    val scheduledDeadlines: List<TitleDeadlineItem>,
    val generatedDateFormatted: String,
    val packetHeaderTitle: String = "FIRST-TIME / MSO TITLE & REGISTRATION PREPARATION PACKET",
    val sourceOrMsoLabel: String = "MSO / MCO Reference",
    val sourceOrMsoValue: String = msoHint ?: "Original MSO Packet",
    val stateName: String = stateCode,
    val stateTaxPercent: Double = 0.0,
    val countyTaxPercent: Double = 0.0,
    val cityTaxPercent: Double = 0.0,
    val notaryRuleSummary: String = "",
    val countyInspectionNote: String = "",
    val statutoryCodeCitation: String = "",
    val officialFormsSummary: String = "",
    val deadlineWindowSummary: String = "",
    val latePenaltySummary: String = "",
    val notarizationMandateDetail: String = "",
    val odometerRuleSummary: String = "",
    val officialDmvUrl: String = ""
)

data class DmvPacketReqRow(
    val tierLabel: String,
    val title: String,
    val formOrCodeRef: String,
    val verified: Boolean,
    val note: String?,
    val guidance: String = "",
    val estimatedFeeUsd: Long = 0L
)

object DmvPreparationPacketPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 28f
    private const val MARGIN_RIGHT = 567f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

    fun buildDocument(prep: SellerTitlePrep): DmvPreparationPacketDocument {
        val summary = FirstTimeTitleComplianceEngine.evaluate(prep)
        val deadlines = TitleDeadlineEngine.parseDeadlines(prep)
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US)
        val nowFormatted = sdf.format(Date())

        val rows = summary.requirements.map { req ->
            val isVerified = summary.validCompletedIds.contains(req.id)
            val note = prep.itemNotes[req.id]
            DmvPacketReqRow(
                tierLabel = req.tier.shortLabel,
                title = req.title,
                formOrCodeRef = req.formOrCodeRef,
                verified = isVerified,
                note = note,
                guidance = req.guidance,
                estimatedFeeUsd = req.estimatedFeeUsd
            )
        }

        val cleanId = prep.effectivePrepId().ifBlank { "prep_${System.currentTimeMillis() % 100000}" }
        val profile = summary.statutoryProfile
        val odometerEval = StatutoryTitlingCatalog.evaluateFederalOdometer(
            StatutoryTitlingCatalog.extractModelYear(prep.vehicleTitle)
        )

        return DmvPreparationPacketDocument(
            packetId = cleanId,
            vehicleTitle = prep.vehicleTitle.ifBlank { "First-Time MSO Vehicle" },
            vin = prep.vin,
            msoHint = prep.msoNumberHint,
            stateCode = summary.stateRule.stateCode,
            stateName = summary.stateRule.stateName,
            countyName = summary.countyRule.countyName,
            cityName = summary.cityRule.cityName,
            dmvAgencyName = summary.stateRule.dmvAgencyName,
            readinessStatus = summary.status,
            verifiedCount = summary.verifiedCount,
            totalCount = summary.totalCount,
            estimatedFirstTimeFeesUsd = summary.estimatedFirstTimeFeesUsd,
            combinedTaxPercent = summary.combinedTaxPercent,
            stateTaxPercent = summary.stateRule.stateTaxPercent,
            countyTaxPercent = summary.countyRule.countyTaxPercent,
            cityTaxPercent = summary.cityRule.cityTaxPercent,
            notaryRuleSummary = summary.stateRule.onlineNotaryRuleSummary,
            countyInspectionNote = summary.countyRule.inspectionRuleNote,
            statutoryCodeCitation = profile.statutoryCodeCitation,
            officialFormsSummary = "Title: ${profile.titleApplicationFormId} | VIN Insp: ${profile.vinInspectionFormId} | Transfer/Release: ${profile.billOfSaleOrReleaseFormId}",
            deadlineWindowSummary = profile.deadlineWindowSummary(),
            latePenaltySummary = profile.latePenaltySummary,
            notarizationMandateDetail = "${profile.notarizationMandate.badgeLabel} — ${profile.notarizationMandate.detailSummary}",
            odometerRuleSummary = odometerEval.summary,
            officialDmvUrl = profile.officialDmvUrl,
            feeBreakdown = summary.feeBreakdown,
            requirements = rows,
            scheduledDeadlines = deadlines,
            generatedDateFormatted = nowFormatted,
            packetHeaderTitle = "FIRST-TIME / MSO TITLE & REGISTRATION PREPARATION PACKET",
            sourceOrMsoLabel = "MSO / MCO Hint",
            sourceOrMsoValue = prep.msoNumberHint?.takeIf { it.isNotBlank() } ?: "Original Manufacturer's Statement"
        )
    }

    fun buildDocument(prep: OutStateImportPrep): DmvPreparationPacketDocument {
        val normalized = OutStateImportComplianceEngine.normalizePrep(prep)
        val transferType = normalized.transferTypeEnum()
        val stateRule = JurisdictionRegistrationEngine.stateRule(normalized.stateCode)
        val countyRule = JurisdictionRegistrationEngine.resolveCounty(stateRule, normalized.countyName)
        val cityRule = JurisdictionRegistrationEngine.resolveCity(countyRule, normalized.cityName)
        val reqs = OutStateImportComplianceEngine.buildRequirements(
            transferType = transferType,
            stateCode = stateRule.stateCode,
            countyName = countyRule.countyName,
            cityName = cityRule.cityName
        )

        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US)
        val nowFormatted = sdf.format(Date())

        val rows = reqs.map { req ->
            val isVerified = normalized.completedItemIds.contains(req.id)
            DmvPacketReqRow(
                tierLabel = req.tier.shortLabel,
                title = req.title,
                formOrCodeRef = req.formOrCodeRef,
                verified = isVerified,
                note = normalized.verificationNote?.takeIf { it.isNotBlank() && isVerified },
                guidance = req.guidance,
                estimatedFeeUsd = req.estimatedFeeUsd
            )
        }

        val feeLines = buildList {
            add("Initial Title Fee (${stateRule.stateCode})" to stateRule.firstTimeTitleFeeUsd)
            add("Base Registration (${stateRule.stateCode})" to stateRule.baseRegistrationFeeUsd)
            if (countyRule.countyFeeUsd > 0L) add(countyRule.countyName to countyRule.countyFeeUsd)
            if (cityRule.cityFeeUsd > 0L) add(cityRule.cityName to cityRule.cityFeeUsd)
            reqs.filter { it.estimatedFeeUsd > 0L && it.id != "outstate_title_surrender" && it.id != "outstate_county_use_tax" && it.id != "outstate_city_clearance" && it.id != "import_city_registration" }
                .forEach { add(it.title.take(30) to it.estimatedFeeUsd) }
        }.filter { it.second > 0L }

        val totalFees = feeLines.sumOf { it.second }
        val combinedTax = stateRule.stateTaxPercent + countyRule.countyTaxPercent + cityRule.cityTaxPercent
        val cleanId = normalized.id.ifBlank { "transfer_${System.currentTimeMillis() % 100000}" }
        val profile = StatutoryTitlingCatalog.profileFor(stateRule.stateCode)
        val odometerEval = StatutoryTitlingCatalog.evaluateFederalOdometer(
            StatutoryTitlingCatalog.extractModelYear(normalized.vehicleTitle)
        )

        return DmvPreparationPacketDocument(
            packetId = cleanId,
            vehicleTitle = normalized.vehicleTitle.ifBlank { "Transfer / Import Vehicle" },
            vin = normalized.vin,
            msoHint = normalized.sourceStateOrCountry,
            stateCode = stateRule.stateCode,
            stateName = stateRule.stateName,
            countyName = countyRule.countyName,
            cityName = cityRule.cityName,
            dmvAgencyName = stateRule.dmvAgencyName,
            readinessStatus = normalized.statusEnum(),
            verifiedCount = normalized.verifiedCount,
            totalCount = normalized.totalCount,
            estimatedFirstTimeFeesUsd = totalFees,
            combinedTaxPercent = combinedTax,
            stateTaxPercent = stateRule.stateTaxPercent,
            countyTaxPercent = countyRule.countyTaxPercent,
            cityTaxPercent = cityRule.cityTaxPercent,
            notaryRuleSummary = stateRule.onlineNotaryRuleSummary,
            countyInspectionNote = countyRule.inspectionRuleNote,
            statutoryCodeCitation = profile.statutoryCodeCitation,
            officialFormsSummary = "Title: ${profile.titleApplicationFormId} | VIN Insp: ${profile.vinInspectionFormId} | Transfer/Release: ${profile.billOfSaleOrReleaseFormId}",
            deadlineWindowSummary = profile.deadlineWindowSummary(),
            latePenaltySummary = profile.latePenaltySummary,
            notarizationMandateDetail = "${profile.notarizationMandate.badgeLabel} — ${profile.notarizationMandate.detailSummary}",
            odometerRuleSummary = odometerEval.summary,
            officialDmvUrl = profile.officialDmvUrl,
            feeBreakdown = feeLines,
            requirements = rows,
            scheduledDeadlines = emptyList(),
            generatedDateFormatted = nowFormatted,
            packetHeaderTitle = "${transferType.label.uppercase(Locale.US)} PREPARATION PACKET",
            sourceOrMsoLabel = "Origin Jurisdiction",
            sourceOrMsoValue = "${transferType.label} · From ${normalized.sourceStateOrCountry}"
        )
    }

    fun suggestedFileName(doc: DmvPreparationPacketDocument): String {
        val cleanTitle = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifEmpty { "Vehicle" }
        return "${cleanTitle}_${doc.stateCode}_DMV_Preparation_Packet.pdf"
    }

    fun createPdfFile(context: Context, doc: DmvPreparationPacketDocument): File {
        val dir = File(context.cacheDir, "dmv_packets").apply { mkdirs() }
        val safeCode = doc.packetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeCode.pdf")
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(doc, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: DmvPreparationPacketDocument): Result<Unit> {
        return runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out ->
                writePdfToStream(doc, out, context)
            }
        }
    }

    fun sharePdf(context: Context, doc: DmvPreparationPacketDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${doc.vehicleTitle} — ${doc.stateCode} DMV Title Preparation Packet"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is the ${doc.stateCode} (${doc.countyName}) DMV title & registration preparation packet for ${doc.vehicleTitle}."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share DMV Preparation Packet PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share DMV packet PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: DmvPreparationPacketDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val jobName = "${doc.vehicleTitle} (${doc.stateCode} DMV Packet)"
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
                val info = PrintDocumentInfo.Builder(suggestedFileName(doc))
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
                        writePdfToStream(doc, out, context)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.localizedMessage ?: "Print write failed.")
                }
            }
        }
        runCatching {
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        }.onFailure {
            Toast.makeText(context, "Could not launch system print dialog.", Toast.LENGTH_SHORT).show()
        }
    }

    fun writePdfToStream(
        doc: DmvPreparationPacketDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val nativeResult = runCatching {
            val buffer = ByteArrayOutputStream()
            renderWithAndroidPdfDocument(doc, buffer, context)
            val bytes = buffer.toByteArray()
            if (bytes.size < 100) error("Empty PDF output from PdfDocument")
            outputStream.write(bytes)
            outputStream.flush()
        }
        if (nativeResult.isFailure) {
            writeFallbackPdf14(doc, outputStream)
        }
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                }
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }

    private fun renderWithAndroidPdfDocument(
        doc: DmvPreparationPacketDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val pdf = PdfDocument()
        try {
            val cardSurfacePaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_LIGHT
                style = Paint.Style.FILL
            }
            val cardStrokePaint = Paint().apply {
                color = BrandPdfPalette.STROKE_SLATE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 14f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headerSubPaint = Paint().apply {
                color = BrandPdfPalette.HEADER_SUB_MINT
                textSize = 9.5f
                isAntiAlias = true
            }
            val sectionTitlePaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                textSize = 10.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val textBoldPaint = Paint().apply {
                color = BrandPdfPalette.INK_PRIMARY
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val textRegularPaint = Paint().apply {
                color = BrandPdfPalette.INK_SECONDARY
                textSize = 8.5f
                isAntiAlias = true
            }
            val emeraldPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                textSize = 8.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val amberPaint = Paint().apply {
                color = BrandPdfPalette.AMBER_INK
                textSize = 8.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val disclaimerPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 7.5f
                isAntiAlias = true
            }

            var pageNumber = 1
            var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas: Canvas = currentPage.canvas

            fun drawFooter(c: Canvas, pNum: Int) {
                c.drawText(
                    "Local Lemon Car  |  Document ID: ${doc.packetId}  |  Page $pNum  |  Verify figures with local DMV/Tax Assessor.",
                    MARGIN_LEFT,
                    PAGE_HEIGHT - 20f,
                    disclaimerPaint
                )
            }

            fun startNewPage(): Float {
                drawFooter(canvas, pageNumber)
                pdf.finishPage(currentPage)
                pageNumber += 1
                currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = currentPage.canvas
                BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 36f)
                canvas.drawText(
                    "${doc.vehicleTitle} · ${doc.stateCode} (${doc.countyName}) — Continued",
                    MARGIN_LEFT,
                    22f,
                    headerSubPaint
                )
                return 52f
            }

            // Page 1 Branded Emerald & Slate Header Banner
            BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 84f)
            BrandPdfPalette.drawBrandCrestBadge(canvas, context, MARGIN_RIGHT, 14f, size = 54f)
            canvas.drawText(doc.packetHeaderTitle.take(56), MARGIN_LEFT, 29f, headerTitlePaint)
            canvas.drawText(
                "Jurisdiction: ${doc.cityName} · ${doc.countyName} · ${doc.stateName} (${doc.stateCode}) — ${doc.dmvAgencyName}",
                MARGIN_LEFT,
                47f,
                headerSubPaint
            )
            canvas.drawText(
                "Generated: ${doc.generatedDateFormatted}  |  Readiness: ${doc.verifiedCount}/${doc.totalCount} Verified (${doc.readinessStatus.label})",
                MARGIN_LEFT,
                64f,
                headerSubPaint
            )

            var y = 94f

            // Disclaimer Banner
            val discPaint = Paint().apply {
                color = Color.rgb(254, 243, 199)
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 26f, 6f, 6f, discPaint)
            canvas.drawText(
                "LEGAL NOTICE: Informational preparation checklist—not an official DMV/government filing or legal counsel.",
                MARGIN_LEFT + 10f,
                y + 17f,
                amberPaint
            )
            y += 34f

            // Vehicle & Filing Identification Card
            canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 72f, 8f, 8f, cardSurfacePaint)
            canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 72f, 8f, 8f, cardStrokePaint)

            canvas.drawText("VEHICLE & FILING IDENTIFICATION", MARGIN_LEFT + 10f, y + 17f, sectionTitlePaint)
            canvas.drawText("Vehicle: ${doc.vehicleTitle.take(40)}", MARGIN_LEFT + 10f, y + 34f, textBoldPaint)
            canvas.drawText(
                "17-Char VIN: ${doc.vin?.takeIf { it.isNotBlank() } ?: "Unassigned / To Be Verified"}",
                MARGIN_LEFT + 10f,
                y + 50f,
                textRegularPaint
            )
            canvas.drawText(
                "${doc.sourceOrMsoLabel}: ${doc.sourceOrMsoValue.take(36)}",
                300f,
                y + 34f,
                textRegularPaint
            )
            canvas.drawText(
                "Target Office: ${doc.countyName} / ${doc.dmvAgencyName}",
                300f,
                y + 50f,
                textRegularPaint
            )
            y += 82f

            // Statutory Requirements Ledger
            canvas.drawText("STATE & COUNTY COMPLIANCE CHECKLIST ITEMS", MARGIN_LEFT, y + 12f, sectionTitlePaint)
            y += 20f

            doc.requirements.forEach { req ->
                val authLine = "Authority: ${req.formOrCodeRef}" + (if (!req.note.isNullOrBlank()) "  |  Note: ${req.note}" else "")
                val wrappedAuth = wrapLines(authLine, textRegularPaint, CONTENT_WIDTH - 20f).take(2)
                val cardHeight = 28f + (wrappedAuth.size * 11f)
                if (y + cardHeight > PAGE_HEIGHT - 44f) {
                    y = startNewPage()
                }

                canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 6f, 6f, cardSurfacePaint)
                canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + cardHeight, 6f, 6f, cardStrokePaint)

                val checkMark = if (req.verified) "[X] VERIFIED" else "[  ] PENDING"
                val markPaint = if (req.verified) emeraldPaint else amberPaint
                canvas.drawText(checkMark, MARGIN_LEFT + 10f, y + 15f, markPaint)
                canvas.drawText("[${req.tierLabel}] ${req.title.take(56)}", MARGIN_LEFT + 95f, y + 15f, textBoldPaint)
                if (req.estimatedFeeUsd > 0L) {
                    val feeStr = "\$${req.estimatedFeeUsd}"
                    canvas.drawText(feeStr, MARGIN_RIGHT - 12f - textBoldPaint.measureText(feeStr), y + 15f, textBoldPaint)
                }

                var lineY = y + 27f
                wrappedAuth.forEach { line ->
                    canvas.drawText(line, MARGIN_LEFT + 10f, lineY, textRegularPaint)
                    lineY += 11f
                }
                y += cardHeight + 5f
            }

            y += 6f

            // Fee Breakdown & Appointments side-by-side (or stacked if needed)
            val feeBoxHeight = (48f + (doc.feeBreakdown.size * 14f) + 30f).coerceAtLeast(126f)
            val deadlineBoxHeight = (48f + (doc.scheduledDeadlines.take(4).size * 24f)).coerceAtLeast(126f)
            val rowHeight = maxOf(feeBoxHeight, deadlineBoxHeight)
            if (y + rowHeight > PAGE_HEIGHT - 44f) {
                y = startNewPage()
            }

            // Left Card: Itemized Fee & Tax Schedule
            canvas.drawRoundRect(MARGIN_LEFT, y, 322f, y + rowHeight, 8f, 8f, cardSurfacePaint)
            canvas.drawRoundRect(MARGIN_LEFT, y, 322f, y + rowHeight, 8f, 8f, cardStrokePaint)
            canvas.drawText("ITEMIZED FEE & TAX BREAKDOWN", MARGIN_LEFT + 10f, y + 18f, sectionTitlePaint)

            var feeY = y + 35f
            val nf = NumberFormat.getNumberInstance(Locale.US)
            doc.feeBreakdown.forEach { (label, fee) ->
                canvas.drawText(label.take(36), MARGIN_LEFT + 10f, feeY, textRegularPaint)
                val feeVal = "\$${nf.format(fee)}"
                canvas.drawText(feeVal, 312f - textBoldPaint.measureText(feeVal), feeY, textBoldPaint)
                feeY += 14f
            }
            canvas.drawLine(MARGIN_LEFT + 10f, feeY - 4f, 312f, feeY - 4f, cardStrokePaint)
            feeY += 8f
            canvas.drawText(
                "Total Initial Statutory Fees: \$${nf.format(doc.estimatedFirstTimeFeesUsd)}",
                MARGIN_LEFT + 10f,
                feeY,
                textBoldPaint
            )
            feeY += 12f
            canvas.drawText(
                "Taxes: ${String.format(Locale.US, "%.2f", doc.stateTaxPercent)}% State + ${String.format(Locale.US, "%.2f", doc.countyTaxPercent)}% County + ${String.format(Locale.US, "%.2f", doc.cityTaxPercent)}% City = ${String.format(Locale.US, "%.2f", doc.combinedTaxPercent)}%",
                MARGIN_LEFT + 10f,
                feeY,
                disclaimerPaint
            )

            // Right Card: Scheduled Deadlines & Appointments
            canvas.drawRoundRect(332f, y, MARGIN_RIGHT, y + rowHeight, 8f, 8f, cardSurfacePaint)
            canvas.drawRoundRect(332f, y, MARGIN_RIGHT, y + rowHeight, 8f, 8f, cardStrokePaint)
            canvas.drawText("DEADLINES & APPOINTMENTS", 342f, y + 18f, sectionTitlePaint)

            var dlY = y + 35f
            if (doc.scheduledDeadlines.isEmpty()) {
                canvas.drawText("No DMV appointments scheduled yet.", 342f, dlY, textRegularPaint)
                canvas.drawText("Use the app Calendar to add 24h & 2h alerts.", 342f, dlY + 14f, disclaimerPaint)
            } else {
                doc.scheduledDeadlines.take(4).forEach { dl ->
                    val statusText = if (dl.completed) "DONE: " else "DUE: "
                    val dateFormatted = TitleDeadlineEngine.formatDate(dl.targetEpochMs)
                    canvas.drawText(
                        "$statusText${dl.title.take(25)}",
                        342f,
                        dlY,
                        textBoldPaint
                    )
                    canvas.drawText(
                        "$dateFormatted at ${TitleDeadlineEngine.formatTime(dl.targetEpochMs)}",
                        342f,
                        dlY + 11f,
                        textRegularPaint
                    )
                    dlY += 24f
                }
            }
            y += rowHeight + 8f

            // Statutory Authority, Notary, Deadlines, Odometer & Inspection Notes
            val advisoryLines = buildList {
                if (doc.statutoryCodeCitation.isNotBlank()) {
                    addAll(wrapLines("Statutory Authority: ${doc.statutoryCodeCitation}", textBoldPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.officialFormsSummary.isNotBlank()) {
                    addAll(wrapLines("Official Forms: ${doc.officialFormsSummary}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.deadlineWindowSummary.isNotBlank()) {
                    addAll(wrapLines("Filing Deadlines: ${doc.deadlineWindowSummary}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.latePenaltySummary.isNotBlank()) {
                    addAll(wrapLines("Late Penalties: ${doc.latePenaltySummary}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.notarizationMandateDetail.isNotBlank()) {
                    addAll(wrapLines("Notarization Mandate: ${doc.notarizationMandateDetail}", textRegularPaint, CONTENT_WIDTH - 20f))
                } else if (doc.notaryRuleSummary.isNotBlank()) {
                    addAll(wrapLines("Notary Statute: ${doc.notaryRuleSummary}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.countyInspectionNote.isNotBlank()) {
                    addAll(wrapLines("County Inspection: ${doc.countyInspectionNote}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.odometerRuleSummary.isNotBlank()) {
                    addAll(wrapLines("Odometer (49 CFR 580.17): ${doc.odometerRuleSummary}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
                if (doc.officialDmvUrl.isNotBlank()) {
                    addAll(wrapLines("Official Agency Portal: ${doc.officialDmvUrl}", textRegularPaint, CONTENT_WIDTH - 20f))
                }
            }
            if (advisoryLines.isNotEmpty()) {
                val advHeight = 26f + (advisoryLines.size * 11.5f)
                if (y + advHeight > PAGE_HEIGHT - 36f) {
                    y = startNewPage()
                }
                canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + advHeight, 8f, 8f, cardSurfacePaint)
                canvas.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + advHeight, 8f, 8f, cardStrokePaint)
                canvas.drawText("STATUTORY AUTHORITY, NOTARY & DEADLINE ADVISORY", MARGIN_LEFT + 10f, y + 16f, sectionTitlePaint)
                var advY = y + 29f
                advisoryLines.forEach { line ->
                    if (advY > PAGE_HEIGHT - 34f) {
                        advY = startNewPage()
                    }
                    canvas.drawText(line, MARGIN_LEFT + 10f, advY, textRegularPaint)
                    advY += 11.5f
                }
            }

            drawFooter(canvas, pageNumber)
            pdf.finishPage(currentPage)
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    private fun writeFallbackPdf14(doc: DmvPreparationPacketDocument, outputStream: OutputStream) {
        val out = ByteArrayOutputStream()
        val objects = mutableListOf<String>()

        fun sanitize(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")

        val content = buildString {
            append("BT\n")
            append("/F1 14 Tf\n")
            append("28 800 Td (${sanitize(doc.packetHeaderTitle.take(64))}) Tj\n")
            append("/F2 10 Tf\n")
            append("0 -18 Td (Jurisdiction: ${sanitize(doc.cityName)}, ${sanitize(doc.countyName)}, ${doc.stateCode} - ${sanitize(doc.dmvAgencyName)}) Tj\n")
            append("0 -14 Td (Vehicle: ${sanitize(doc.vehicleTitle)} | VIN: ${sanitize(doc.vin ?: "Unassigned")} | ${sanitize(doc.sourceOrMsoLabel)}: ${sanitize(doc.sourceOrMsoValue)}) Tj\n")
            append("0 -14 Td (Readiness: ${doc.verifiedCount}/${doc.totalCount} Checks Verified) Tj\n")
            append("0 -16 Td (LEGAL NOTICE: Informational preparation checklist - not an official DMV/government filing.) Tj\n")
            append("0 -20 Td (CHECKLIST LEDGER:) Tj\n")
            append("/F2 9 Tf\n")
            doc.requirements.forEach { r ->
                val mark = if (r.verified) "[X]" else "[ ]"
                append("0 -14 Td (${mark} [${sanitize(r.tierLabel)}] ${sanitize(r.title.take(36))} - ${sanitize(r.formOrCodeRef.take(32))}) Tj\n")
            }
            append("0 -18 Td (FEE SCHEDULE:) Tj\n")
            doc.feeBreakdown.forEach { (label, fee) ->
                append("0 -13 Td (- ${sanitize(label)}: \$${fee}) Tj\n")
            }
            append("0 -16 Td (TOTAL ESTIMATED INITIAL FEES: \$${doc.estimatedFirstTimeFeesUsd} + ${String.format(Locale.US, "%.2f", doc.combinedTaxPercent)}% combined tax) Tj\n")
            if (doc.scheduledDeadlines.isNotEmpty()) {
                append("0 -18 Td (SCHEDULED DEADLINES:) Tj\n")
                doc.scheduledDeadlines.take(3).forEach { dl ->
                    append("0 -14 Td (- ${sanitize(dl.title.take(32))}: ${TitleDeadlineEngine.formatDate(dl.targetEpochMs)}) Tj\n")
                }
            }
            if (doc.statutoryCodeCitation.isNotBlank()) {
                append("0 -16 Td (STATUTORY AUTHORITY: ${sanitize(doc.statutoryCodeCitation.take(72))}) Tj\n")
            }
            if (doc.officialFormsSummary.isNotBlank()) {
                append("0 -12 Td (FORMS: ${sanitize(doc.officialFormsSummary.take(86))}) Tj\n")
            }
            if (doc.deadlineWindowSummary.isNotBlank()) {
                append("0 -12 Td (DEADLINES: ${sanitize(doc.deadlineWindowSummary.take(84))}) Tj\n")
            }
            if (doc.latePenaltySummary.isNotBlank()) {
                append("0 -12 Td (LATE PENALTY: ${sanitize(doc.latePenaltySummary.take(82))}) Tj\n")
            }
            if (doc.notarizationMandateDetail.isNotBlank()) {
                append("0 -12 Td (NOTARY: ${sanitize(doc.notarizationMandateDetail.take(86))}) Tj\n")
            }
            if (doc.odometerRuleSummary.isNotBlank()) {
                append("0 -12 Td (ODOMETER: ${sanitize(doc.odometerRuleSummary.take(86))}) Tj\n")
            }
            if (doc.officialDmvUrl.isNotBlank()) {
                append("0 -12 Td (PORTAL: ${sanitize(doc.officialDmvUrl.take(86))}) Tj\n")
            }
            append("0 -20 Td (Printed via Local Lemon Car | Document ID: ${sanitize(doc.packetId)}) Tj\n")
            append("ET\n")
        }

        objects.add("<< /Type /Catalog /Pages 2 0 R >>")
        objects.add("<< /Type /Pages /Kids [3 0 R] /Count 1 >>")
        objects.add(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                "/Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>"
        )
        objects.add("<< /Length ${content.toByteArray(Charsets.US_ASCII).size} >>\nstream\n$content\nendstream")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")

        out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
        val xrefOffsets = mutableListOf<Int>()
        var offset = out.size()

        objects.forEachIndexed { index, obj ->
            xrefOffsets.add(offset)
            val objBytes = "${index + 1} 0 obj\n$obj\nendobj\n".toByteArray(Charsets.US_ASCII)
            out.write(objBytes)
            offset += objBytes.size
        }

        val startXref = offset
        val xref = buildString {
            append("xref\n0 ${objects.size + 1}\n")
            append("0000000000 65535 f \n")
            xrefOffsets.forEach { off ->
                append(String.format(Locale.US, "%010d 00000 n \n", off))
            }
            append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
            append("startxref\n$startXref\n%%EOF\n")
        }
        out.write(xref.toByteArray(Charsets.US_ASCII))
        outputStream.write(out.toByteArray())
        outputStream.flush()
    }
}
