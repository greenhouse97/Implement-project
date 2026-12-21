package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.DashPathEffect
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
import com.example.data.model.PrintableTransitPassDocument
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

object PrintableTransitPassPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun suggestedFileName(doc: PrintableTransitPassDocument): String {
        val cleanTitle = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "Vehicle" }
        return "${cleanTitle}_${doc.stateCode}_Transit_Insurance_Pass.pdf"
    }

    fun createPdfFile(context: Context, doc: PrintableTransitPassDocument): File {
        val dir = File(context.cacheDir, "schedules").apply { mkdirs() }
        val safeCode = doc.passCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeCode.pdf")
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(doc, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: PrintableTransitPassDocument): Result<Unit> {
        return runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out ->
                writePdfToStream(doc, out, context)
            }
        }
    }

    fun sharePdf(context: Context, doc: PrintableTransitPassDocument) {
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
                    "${doc.vehicleTitle} — ${doc.stateCode} Private Transit Pass & Insurance Card (${doc.passCode})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Printable Transit Pass & Insurance Card").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share printable transit PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: PrintableTransitPassDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val jobName = "${doc.vehicleTitle} (${doc.stateCode} Transit & Insurance Card)"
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
                    .setPageCount(1)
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
        doc: PrintableTransitPassDocument,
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

    private fun renderWithAndroidPdfDocument(
        doc: PrintableTransitPassDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val emeraldBgPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_BG
                style = Paint.Style.FILL
            }
            val emeraldBorderPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_PRIMARY
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
            val amberBgPaint = Paint().apply {
                color = BrandPdfPalette.AMBER_BG
                style = Paint.Style.FILL
            }
            val cardSurfacePaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_LIGHT
                style = Paint.Style.FILL
            }
            val cardStrokePaint = Paint().apply {
                color = BrandPdfPalette.HEADER_SLATE
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val dashedCutPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 14f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headerSubPaint = Paint().apply {
                color = BrandPdfPalette.HEADER_SUB_MINT
                textSize = 10f
                isAntiAlias = true
            }
            val bigCodePaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                textSize = 24f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val labelPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 9.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = BrandPdfPalette.INK_PRIMARY
                textSize = 11.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = BrandPdfPalette.INK_SECONDARY
                textSize = 10f
                isAntiAlias = true
            }
            val emeraldTextPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_INK
                textSize = 10f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val footerPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 8.5f
                isAntiAlias = true
            }

            // 1. Branded Emerald & Slate Header Banner
            BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 96f)
            BrandPdfPalette.drawBrandCrestBadge(canvas, context, 567f, 18f, size = 58f)
            canvas.drawText(
                "LOCAL LEMON CAR · PRIVATE TRANSIT PASS & PACKET",
                28f,
                32f,
                headerTitlePaint
            )
            canvas.drawText(
                "Jurisdiction: ${doc.cityName}, ${doc.countyName}, ${doc.stateName} (${doc.stateCode})  ·  Non-Official Pre-DMV Packet",
                28f,
                54f,
                headerSubPaint
            )
            canvas.drawText(
                "Pass ID: ${doc.passCode}   |   Issued: ${doc.issuedLabel}",
                28f,
                74f,
                headerSubPaint
            )

            // 2. Printable Windshield / Transit Pass Box
            canvas.drawRoundRect(28f, 112f, 567f, 344f, 10f, 10f, cardSurfacePaint)
            canvas.drawRoundRect(28f, 112f, 567f, 344f, 10f, 10f, cardStrokePaint)

            canvas.drawRoundRect(42f, 126f, 553f, 150f, 6f, 6f, emeraldBgPaint)
            canvas.drawText(
                "VALIDATED FOR ${doc.cityName.uppercase(Locale.US)}, ${doc.countyName.uppercase(Locale.US)}, ${doc.stateCode}  ·  ${doc.validWindowLabel.uppercase(Locale.US)}",
                52f,
                141.5f,
                emeraldTextPaint
            )

            canvas.drawText(doc.passCode, 42f, 184f, bigCodePaint)
            canvas.drawText("EXPIRES: ${doc.expiresLabel}", 360f, 180f, valuePaint)

            canvas.drawText("VEHICLE", 42f, 212f, labelPaint)
            canvas.drawText(doc.vehicleTitle.take(44), 42f, 228f, valuePaint)
            canvas.drawText("VIN", 360f, 212f, labelPaint)
            canvas.drawText(doc.vin ?: "Verify Physical VIN Plate", 360f, 228f, valuePaint)

            canvas.drawText("BUYER / OPERATOR", 42f, 256f, labelPaint)
            canvas.drawText(doc.buyerName.take(28), 42f, 272f, valuePaint)
            canvas.drawText("SELLER", 220f, 256f, labelPaint)
            canvas.drawText(doc.sellerName.take(26), 220f, 272f, valuePaint)
            canvas.drawText("EST. REG / TAX FEES", 400f, 256f, labelPaint)
            canvas.drawText(usd(doc.estimatedClosingFeesUsd), 400f, 272f, valuePaint)

            canvas.drawText("TITLE & REGISTRATION SERVICE", 42f, 300f, labelPaint)
            canvas.drawText(doc.titleServiceLabel, 42f, 316f, valuePaint)
            canvas.drawText("ONLINE NOTARY (RON)", 320f, 300f, labelPaint)
            canvas.drawText(
                if (doc.onlineNotaryEnabled) "Selected (Verified RON)" else "In-Person Signing",
                320f,
                316f,
                valuePaint
            )

            if (doc.secondaryHolderSummary != null) {
                canvas.drawText("SECONDARY TITLE HOLDER ($0 FREE LOCAL)", 42f, 334f, labelPaint)
                canvas.drawText(doc.secondaryHolderSummary.take(65), 42f, 348f, valuePaint)
            }

            // Cut line for Insurance / Glovebox Card
            canvas.drawLine(28f, 368f, 567f, 368f, dashedCutPaint)
            canvas.drawText("CUT / FOLD BELOW FOR GLOVEBOX INSURANCE & TRANSIT SUMMARY CARD", 125f, 363f, labelPaint)

            // 3. Printable Glovebox Insurance Card
            canvas.drawRoundRect(28f, 384f, 567f, 574f, 10f, 10f, emeraldBgPaint)
            canvas.drawRoundRect(28f, 384f, 567f, 574f, 10f, 10f, emeraldBorderPaint)

            canvas.drawText("TRANSIT INSURANCE & FINANCIAL RESPONSIBILITY SUMMARY CARD", 44f, 408f, emeraldTextPaint)
            canvas.drawText("Vehicle: ${doc.vehicleTitle}", 44f, 434f, valuePaint)
            canvas.drawText("VIN: ${doc.vin ?: "Not Provided"}", 360f, 434f, valuePaint)

            canvas.drawText("COVERAGE / POLICY SUMMARY", 44f, 462f, labelPaint)
            canvas.drawText(doc.insuranceTierLabel, 44f, 478f, valuePaint)
            canvas.drawText("LIMITS / REQUIREMENT", 44f, 504f, labelPaint)
            canvas.drawText(doc.insuranceLimitsLabel.take(78), 44f, 520f, bodyPaint)

            canvas.drawText("CERTIFICATE / PASS REF", 44f, 546f, labelPaint)
            canvas.drawText(doc.insuranceCertificateCode ?: doc.passCode, 44f, 562f, valuePaint)
            canvas.drawText("VALID DATES", 320f, 546f, labelPaint)
            canvas.drawText("${doc.issuedLabel} -> ${doc.expiresLabel}", 320f, 562f, bodyPaint)

            // 4. Jurisdiction Rules & Notary Summary
            canvas.drawRoundRect(28f, 590f, 567f, 778f, 8f, 8f, amberBgPaint)
            canvas.drawText("${doc.dmvAgencyName.uppercase(Locale.US)} · STATUTORY & LOCAL COMPLIANCE RULES", 44f, 608f, valuePaint)
            val ruleBodyPaint = Paint(bodyPaint).apply { textSize = 8.4f }
            var ruleY = 622f
            fun drawRuleLine(text: String) {
                if (ruleY > 768f || text.isBlank()) return
                ruleY = drawWrappedTextReturningY(canvas, text, 44f, ruleY, 508f, 10.5f, ruleBodyPaint, maxY = 770f)
            }
            if (doc.statutoryCitation.isNotBlank() || doc.transferDeadlineSummary.isNotBlank()) {
                val citPart = doc.statutoryCitation.takeIf { it.isNotBlank() }?.let { "Statute: $it" }.orEmpty()
                val dlPart = doc.transferDeadlineSummary.takeIf { it.isNotBlank() }?.let { "Deadlines: $it" }.orEmpty()
                val notaryPart = doc.notaryMandateLabel.takeIf { it.isNotBlank() }?.let { "Mandate: $it" }.orEmpty()
                drawRuleLine(listOf(citPart, dlPart, notaryPart).filter { it.isNotBlank() }.joinToString("  |  "))
            }
            drawRuleLine("Permit Rule: ${doc.permitRuleName} — ${doc.permitRequirements}")
            drawRuleLine("Local Inspection: ${doc.inspectionRuleNote}")
            drawRuleLine("Title Notary: ${doc.onlineNotarySummary}")
            if (doc.officialDmvUrl.isNotBlank()) {
                drawRuleLine("Official Agency Portal: ${doc.officialDmvUrl}")
            }
            if (doc.secondaryHolderAdvisoryNote != null) {
                drawRuleLine("Family / Minor Title: ${doc.secondaryHolderAdvisoryNote}")
            }

            // 5. Compliance Footer
            canvas.drawText(
                "NOTICE: Informational private transit pass & insurance card packet. Local Lemon Car is not a government agency or DMV.",
                28f,
                792f,
                footerPaint
            )
            canvas.drawText(
                "Verify and obtain any required official state temporary tag via ${doc.dmvAgencyName} before operating on public roads.",
                28f,
                806f,
                footerPaint
            )

            pdf.finishPage(page)
            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun drawWrappedTextReturningY(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
        maxY: Float = Float.MAX_VALUE
    ): Float {
        val words = text.split(" ")
        var line = StringBuilder()
        var y = startY
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                if (y <= maxY) canvas.drawText(line.toString(), x, y, paint)
                line = StringBuilder(word)
                y += lineHeight
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty() && y <= maxY) {
            canvas.drawText(line.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }

    internal fun writeFallbackPdf14(
        doc: PrintableTransitPassDocument,
        outputStream: OutputStream
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val lines = buildList {
            add("LOCAL LEMON CAR - PRIVATE TRANSIT PASS & INSURANCE CARD")
            add("Pass Code: ${doc.passCode} | State/County/City: ${doc.cityName}, ${doc.countyName}, ${doc.stateCode}")
            add("Vehicle: ${doc.vehicleTitle} | VIN: ${doc.vin ?: "Not Provided"}")
            add("Buyer: ${doc.buyerName} | Seller: ${doc.sellerName}")
            if (doc.secondaryHolderSummary != null) {
                add("Secondary Title Holder ($0 Free Local): ${doc.secondaryHolderSummary}")
            }
            add("Title Option: ${doc.titleServiceLabel}")
            add("Online Notary: ${doc.onlineNotarySummary}")
            add("Valid Window: ${doc.validWindowLabel} (${doc.issuedLabel} -> ${doc.expiresLabel})")
            add("Est. Registration/Tax/Fees: ${usd(doc.estimatedClosingFeesUsd)}")
            add("")
            add("--- INSURANCE SUMMARY CARD ---")
            add("Coverage: ${doc.insuranceTierLabel}")
            add("Limits: ${doc.insuranceLimitsLabel}")
            add("Ref: ${doc.insuranceCertificateCode ?: doc.passCode}")
            add("")
            add("--- JURISDICTION RULES (${doc.dmvAgencyName}) ---")
            if (doc.statutoryCitation.isNotBlank()) {
                add("Statute: ${doc.statutoryCitation}")
            }
            if (doc.transferDeadlineSummary.isNotBlank()) {
                add("Filing Deadlines: ${doc.transferDeadlineSummary}")
            }
            if (doc.notaryMandateLabel.isNotBlank()) {
                add("Notary Mandate: ${doc.notaryMandateLabel}")
            }
            add("Permit Rule: ${doc.permitRuleName}")
            add("Requirements: ${doc.permitRequirements}")
            add("Inspection: ${doc.inspectionRuleNote}")
            if (doc.officialDmvUrl.isNotBlank()) {
                add("Official DMV Portal: ${doc.officialDmvUrl}")
            }
            if (doc.secondaryHolderAdvisoryNote != null) {
                add("Family / Minor Title: ${doc.secondaryHolderAdvisoryNote}")
            }
            add("Notice: Informational private packet only - not a government DMV plate.")
        }

        val contentStream = buildString {
            append("BT\n/F1 10 Tf\n36 798 Td\n15 TL\n")
            lines.forEachIndexed { idx, line ->
                val wrapped = line.chunked(88)
                wrapped.forEachIndexed { subIdx, part ->
                    if (idx == 0 && subIdx == 0) {
                        append("(${esc(part)}) Tj\n")
                    } else {
                        append("T* (${esc(part)}) Tj\n")
                    }
                }
            }
            append("ET\n")
        }
        val contentBytes = contentStream.toByteArray(Charsets.US_ASCII)

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n${contentStream}endstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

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
}
