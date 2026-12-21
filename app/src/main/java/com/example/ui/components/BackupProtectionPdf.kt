package com.example.ui.components

import android.content.Context
import android.content.Intent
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
import com.example.data.model.BackupProtectionDocument
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

object BackupProtectionPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun suggestedFileName(doc: BackupProtectionDocument): String {
        val cleanTitle = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "Vehicle" }
        return "${cleanTitle}_Backup_Protection_Agreement.pdf"
    }

    fun createPdfFile(context: Context, doc: BackupProtectionDocument): File {
        val dir = File(context.cacheDir, "schedules").apply { mkdirs() }
        val safeCode = doc.agreementCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeCode.pdf")
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(doc, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: BackupProtectionDocument): Result<Unit> {
        return runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out ->
                writePdfToStream(doc, out, context)
            }
        }
    }

    fun sharePdf(context: Context, doc: BackupProtectionDocument) {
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
                    "${doc.vehicleTitle} — Mutual Backup Protection Agreement (${doc.agreementCode})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Backup Protection Agreement PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share backup protection PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: BackupProtectionDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val jobName = "${doc.vehicleTitle} (Backup Protection Agreement)"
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
        doc: BackupProtectionDocument,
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
        doc: BackupProtectionDocument,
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
            val amberBgPaint = Paint().apply {
                color = BrandPdfPalette.AMBER_BG
                style = Paint.Style.FILL
            }
            val cardSurfacePaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_LIGHT
                style = Paint.Style.FILL
            }
            val cardStrokePaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_PRIMARY
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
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
            val sectionTitlePaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_DARK
                textSize = 11.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val labelPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 9f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = BrandPdfPalette.INK_PRIMARY
                textSize = 11f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = BrandPdfPalette.INK_SECONDARY
                textSize = 9.5f
                isAntiAlias = true
            }
            val emeraldTextPaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_TINT_INK
                textSize = 10.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val footerPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 8.5f
                isAntiAlias = true
            }

            // Branded Emerald & Slate Header Banner
            BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 92f)
            BrandPdfPalette.drawBrandCrestBadge(canvas, context, 567f, 17f, size = 56f)
            canvas.drawText(
                "LOCAL LEMON CAR · BACKUP PROTECTION AGREEMENT",
                28f,
                32f,
                headerTitlePaint
            )
            canvas.drawText(
                "No-Money-Down & Pay-Later Anti-Scam Safeguards  |  Agreement ID: ${doc.agreementCode}",
                28f,
                52f,
                headerSubPaint
            )
            canvas.drawText(
                "Issued: ${doc.issuedLabel}  |  Protection Score: ${doc.protectionScore}/100 (${doc.gradeLabel})",
                28f,
                70f,
                headerSubPaint
            )

            // Vehicle & Parties Box
            canvas.drawRoundRect(28f, 108f, 567f, 248f, 10f, 10f, cardSurfacePaint)
            canvas.drawRoundRect(28f, 108f, 567f, 248f, 10f, 10f, cardStrokePaint)

            canvas.drawRoundRect(42f, 120f, 553f, 144f, 6f, 6f, emeraldBgPaint)
            canvas.drawText(
                "ANTI-SCAM AUDIT: ${doc.gradeLabel.uppercase(Locale.US)} (${doc.protectionScore}/100) · ${doc.titleSecurityMode.shortLabel.uppercase(Locale.US)}",
                52f,
                135.5f,
                emeraldTextPaint
            )

            canvas.drawText("VEHICLE & PRICE", 42f, 166f, labelPaint)
            canvas.drawText("${doc.vehicleTitle.take(36)} (${usd(doc.vehiclePriceUsd)})", 42f, 181f, valuePaint)
            canvas.drawText("VIN", 360f, 166f, labelPaint)
            canvas.drawText(doc.vin ?: "Inspect Dashboard VIN at Meetup", 360f, 181f, valuePaint)

            canvas.drawText("SELLER", 42f, 204f, labelPaint)
            canvas.drawText(
                "${doc.sellerName.take(22)}${if (doc.sellerVerified) " (Verified ID)" else ""}",
                42f,
                219f,
                valuePaint
            )
            canvas.drawText("BUYER", 240f, 204f, labelPaint)
            canvas.drawText(doc.buyerName.take(24), 240f, 219f, valuePaint)
            canvas.drawText("PAY-LATER SCHEDULE", 400f, 204f, labelPaint)
            val scheduleSummary = "${usd(doc.downPaymentUsd)} down · ${usd(doc.monthlyPaymentUsd)}/mo x ${doc.termMonths}m"
            canvas.drawText(scheduleSummary.take(30), 400f, 219f, valuePaint)

            canvas.drawText("BACKUP GUARANTOR / RESERVE: ${doc.guarantorSummary} | Reserve Buffer: ${usd(doc.reserveBufferUsd)}", 42f, 239f, bodyPaint)

            // Clauses Section
            canvas.drawText("PROTECTIVE CLAUSES & MISSED-PAYMENT SAFE HARBORS", 28f, 276f, sectionTitlePaint)
            var currentY = 296f
            doc.clauses.forEach { clause ->
                currentY = drawWrappedText(canvas, clause, 28f, currentY, 536f, 13.5f, bodyPaint) + 8f
            }

            // Active Shields & Red-Flag Summary Box
            val shieldsTop = (currentY + 6f).coerceAtMost(540f)
            canvas.drawRoundRect(28f, shieldsTop, 567f, shieldsTop + 148f, 8f, 8f, amberBgPaint)
            canvas.drawText("VERIFIED ANTI-SCAM SHIELDS & REMAINING WARNINGS", 42f, shieldsTop + 20f, sectionTitlePaint)
            var shieldY = shieldsTop + 38f
            doc.activeShields.take(5).forEach { shield ->
                shieldY = drawWrappedText(canvas, "[OK] $shield", 42f, shieldY, 510f, 12.5f, bodyPaint) + 3f
            }
            doc.remainingWarnings.take(2).forEach { warn ->
                shieldY = drawWrappedText(canvas, "[WARN] $warn", 42f, shieldY, 510f, 12.5f, bodyPaint) + 3f
            }

            // Signature Lines
            val sigY = 740f
            canvas.drawLine(28f, sigY, 275f, sigY, cardStrokePaint)
            canvas.drawText("Seller Signature & Date (${doc.sellerName.take(20)})", 28f, sigY + 14f, labelPaint)
            canvas.drawLine(320f, sigY, 567f, sigY, cardStrokePaint)
            canvas.drawText("Buyer Signature & Date (${doc.buyerName.take(20)})", 320f, sigY + 14f, labelPaint)

            // Compliance Footer
            canvas.drawText(
                "NOTICE: Peer-to-peer anti-scam agreement packet only. Local Lemon Car does not hold escrow, process payments, or originate loans.",
                28f,
                796f,
                footerPaint
            )
            canvas.drawText(
                "Complete physical ID/VIN checks and payment handoffs in person at a public bank branch or police safe-exchange zone.",
                28f,
                810f,
                footerPaint
            )

            pdf.finishPage(page)
            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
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

    internal fun writeFallbackPdf14(
        doc: BackupProtectionDocument,
        outputStream: OutputStream
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val lines = buildList {
            add("LOCAL LEMON CAR - BACKUP PROTECTION AGREEMENT")
            add("Agreement Code: ${doc.agreementCode} | Issued: ${doc.issuedLabel}")
            add("Vehicle: ${doc.vehicleTitle} (${usd(doc.vehiclePriceUsd)}) | VIN: ${doc.vin ?: "Inspect at Meetup"}")
            add("Seller: ${doc.sellerName} (Verified: ${doc.sellerVerified}) | Buyer: ${doc.buyerName}")
            add("Pay-Later Terms: ${usd(doc.downPaymentUsd)} down | ${usd(doc.monthlyPaymentUsd)}/mo x ${doc.termMonths}m (${doc.paymentCadence})")
            add("Protection Audit: ${doc.gradeLabel} (${doc.protectionScore}/100)")
            add("Title Security: ${doc.titleSecurityMode.label}")
            add("Backup Guarantor: ${doc.guarantorSummary} | Reserve Buffer: ${usd(doc.reserveBufferUsd)}")
            add("Cure Grace: ${doc.cureGraceDays} Days | Voluntary Return Window: ${doc.voluntaryReturnWindowDays} Days")
            add("")
            add("--- PROTECTIVE CLAUSES ---")
            doc.clauses.forEach { add(it) }
            if (doc.remainingWarnings.isNotEmpty()) {
                add("")
                add("--- REMAINING WARNINGS ---")
                doc.remainingWarnings.forEach { add("WARN: $it") }
            }
            add("")
            add("Notice: Peer-to-peer anti-scam packet only - no in-app loan origination or escrow custody.")
        }

        val contentStream = buildString {
            append("BT\n/F1 9.5 Tf\n34 800 Td\n14 TL\n")
            lines.forEachIndexed { idx, line ->
                val wrapped = if (line.isEmpty()) listOf("") else line.chunked(90)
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
