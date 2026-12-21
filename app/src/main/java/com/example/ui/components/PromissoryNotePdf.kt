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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.PromissoryNoteDocument
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PromissoryNotePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 32f
    private const val MARGIN_RIGHT = 563f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

    const val KEY_BUYER_NOTE_SIG = "sig_buyer_promissory_note"
    const val KEY_SELLER_NOTE_SIG = "sig_seller_promissory_note"

    fun suggestedFileName(doc: PromissoryNoteDocument): String {
        val clean = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "Vehicle" }
        return "${clean}_Promissory_Note_Security_Agreement.pdf"
    }

    fun createPdfFile(context: Context, doc: PromissoryNoteDocument): File {
        val dir = File(context.cacheDir, "dmv_packets").apply { mkdirs() }
        val safeId = doc.agreementCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "PromissoryNote_$safeId.pdf")
        FileOutputStream(file).use { out ->
            writeFallbackPdf14(doc, out)
        }
        return file
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: PromissoryNoteDocument): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out -> writePdfToStream(doc, out, context) }
        }

    fun sharePdf(context: Context, doc: PromissoryNoteDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Promissory Note & Security Agreement — ${doc.vehicleTitle} (${doc.agreementCode})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Promissory Note PDF"))
        }.onFailure {
            Toast.makeText(context, "Unable to share Promissory Note PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: PromissoryNoteDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Print service unavailable on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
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
                    .setPageCount(2)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) return
                FileOutputStream(destination.fileDescriptor).use { out ->
                    writePdfToStream(doc, out, context)
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        }
        printManager.print("Promissory Note — ${doc.vehicleTitle}", adapter, PrintAttributes.Builder().build())
    }

    fun writePdfToStream(doc: PromissoryNoteDocument, output: OutputStream, context: Context? = null) {
        val pdf = PdfDocument()
        try {
            renderPageOne(pdf, doc, context)
            renderPageTwo(pdf, doc, context)
            pdf.writeTo(output)
        } catch (e: Throwable) {
            writeFallbackPdf14(doc, output)
        } finally {
            pdf.close()
        }
    }

    private fun renderPageOne(pdf: PdfDocument, doc: PromissoryNoteDocument, context: Context?) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val c = page.canvas

        BrandPdfPalette.drawHeaderAccentStripe(c, PAGE_WIDTH.toFloat(), 68f)
        BrandPdfPalette.drawBrandCrestBadge(c, context, MARGIN_RIGHT, 8f, 52f)

        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 13.5f; isFakeBoldText = true; isAntiAlias = true }
        val subPaint = Paint().apply { color = BrandPdfPalette.HEADER_SUB_MINT; textSize = 8.5f; isAntiAlias = true }
        val boldPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true }
        val primaryPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 9f; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 8f; isAntiAlias = true }
        val borderPaint = Paint().apply { color = BrandPdfPalette.STROKE_SLATE; style = Paint.Style.STROKE; strokeWidth = 1f }
        val tintBgPaint = Paint().apply { color = BrandPdfPalette.SURFACE_VARIANT; style = Paint.Style.FILL }
        val emeraldTintPaint = Paint().apply { color = BrandPdfPalette.EMERALD_TINT_BG; style = Paint.Style.FILL }
        val amberTintPaint = Paint().apply { color = BrandPdfPalette.AMBER_BG; style = Paint.Style.FILL }

        c.drawText("PROMISSORY NOTE & INSTALLMENT SECURITY AGREEMENT", MARGIN_LEFT, 28f, titlePaint)
        c.drawText("Code: ${doc.agreementCode}  ·  Room: ${doc.roomCode}  ·  UCC Article 9 Purchase-Money Security", MARGIN_LEFT, 44f, subPaint)
        val dateStr = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date(doc.nowMillis))
        c.drawText("Execution Date: $dateStr  ·  Jurisdiction: ${doc.stateJurisdictionCode} Statutory Law", MARGIN_LEFT, 57f, subPaint)

        var y = 84f
        // Parties and Vehicle Summary Card
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 74f, tintBgPaint)
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 74f, borderPaint)
        c.drawText("PARTIES & COLLATERAL VEHICLE", MARGIN_LEFT + 10f, y + 16f, boldPaint)
        c.drawText("Maker (Buyer): ${doc.buyerName}  ·  Payee (Seller): ${doc.sellerName}", MARGIN_LEFT + 10f, y + 32f, primaryPaint)
        if (!doc.coSignerName.isNullOrBlank()) {
            c.drawText("Co-Signer / Backup Guarantor: ${doc.coSignerName}", MARGIN_LEFT + 10f, y + 46f, primaryPaint)
        }
        c.drawText("Vehicle: ${doc.vehicleTitle}  ·  VIN: ${doc.vin}", MARGIN_LEFT + 10f, y + 60f, boldPaint)
        c.drawText("Odometer: ${NumberFormat.getNumberInstance(Locale.US).format(doc.odometerMiles)} mi (${doc.odometerBrand.label})", MARGIN_LEFT + 320f, y + 60f, mutedPaint)
        y += 86f

        // Financial Terms Summary Card
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 80f, emeraldTintPaint)
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 80f, borderPaint)
        c.drawText("FINANCING & AMORTIZATION TERMS", MARGIN_LEFT + 10f, y + 16f, boldPaint)
        val col1X = MARGIN_LEFT + 10f
        val col2X = MARGIN_LEFT + 180f
        val col3X = MARGIN_LEFT + 360f

        c.drawText("Total Purchase Price: ${nf.format(doc.schedule.vehiclePriceUsd)}", col1X, y + 34f, primaryPaint)
        c.drawText("Down Payment: ${nf.format(doc.schedule.downPaymentUsd)}", col1X, y + 50f, primaryPaint)
        c.drawText("Principal Financed: ${nf.format(doc.schedule.principalFinancedUsd)}", col1X, y + 66f, boldPaint)

        c.drawText("Term: ${doc.schedule.termMonths} Months", col2X, y + 34f, primaryPaint)
        c.drawText("Cadence: ${doc.schedule.cadence}", col2X, y + 50f, primaryPaint)
        c.drawText("Total Payments: ${doc.schedule.totalInstallments}", col2X, y + 66f, primaryPaint)

        c.drawText("Periodic Payment: ${nf.format(doc.schedule.periodicInstallmentAmountUsd)}", col3X, y + 34f, boldPaint)
        val maturityStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(doc.schedule.maturityEpochMillis))
        c.drawText("Maturity Date: $maturityStr", col3X, y + 50f, primaryPaint)
        c.drawText("Prepayment Penalty: $0 (None)", col3X, y + 66f, mutedPaint)
        y += 92f

        // Covenants Section
        c.drawText("PROMISSORY COVENANTS & SECURITY AGREEMENT", MARGIN_LEFT, y + 14f, boldPaint)
        y += 24f

        // 1. Promise to pay
        val promiseText = "1. PROMISE TO PAY: For value received, Maker unconditionally promises to pay to the order of Payee the principal sum of ${nf.format(doc.schedule.principalFinancedUsd)} USD in ${doc.schedule.totalInstallments} consecutive ${doc.schedule.cadence.lowercase(Locale.US)} installments of ${nf.format(doc.schedule.periodicInstallmentAmountUsd)} USD, beginning on the date specified in the amortization schedule on Page 2."
        wrapLines(promiseText, primaryPaint, CONTENT_WIDTH).forEach { line ->
            c.drawText(line, MARGIN_LEFT, y, primaryPaint)
            y += 13f
        }
        y += 6f

        // 2. Title Retention & UCC Security
        c.drawRect(MARGIN_LEFT, y - 4f, MARGIN_RIGHT, y + 78f, amberTintPaint)
        c.drawRect(MARGIN_LEFT, y - 4f, MARGIN_RIGHT, y + 78f, borderPaint)
        c.drawText("TITLE SECURITY NOTICE (UCC ARTICLE 9)", MARGIN_LEFT + 8f, y + 11f, boldPaint)
        var ty = y + 25f
        wrapLines(doc.titleRetentionSecurityClause, primaryPaint, CONTENT_WIDTH - 16f).forEach { line ->
            c.drawText(line, MARGIN_LEFT + 8f, ty, primaryPaint)
            ty += 13f
        }
        y += 88f

        // 3. Default and Cure
        wrapLines("2. " + doc.defaultAndCureClause, primaryPaint, CONTENT_WIDTH).forEach { line ->
            c.drawText(line, MARGIN_LEFT, y, primaryPaint)
            y += 13f
        }
        y += 6f

        // 4. Prepayment
        wrapLines("3. " + doc.prepaymentClause, primaryPaint, CONTENT_WIDTH).forEach { line ->
            c.drawText(line, MARGIN_LEFT, y, primaryPaint)
            y += 13f
        }
        y += 6f

        // 5. Insurance & Maintenance
        val maintText = "4. INSURANCE & OPERATION: Maker shall maintain continuous collision, comprehensive, and minimum state liability insurance naming Payee as loss payee until final satisfaction. Maker shall operate the vehicle lawfully and assume all risk of loss or mechanical repair."
        wrapLines(maintText, primaryPaint, CONTENT_WIDTH).forEach { line ->
            c.drawText(line, MARGIN_LEFT, y, primaryPaint)
            y += 13f
        }

        c.drawText("Agreement Code: ${doc.agreementCode}  ·  Page 1 of 2", MARGIN_LEFT, PAGE_HEIGHT - 22f, mutedPaint)
        pdf.finishPage(page)
    }

    private fun renderPageTwo(pdf: PdfDocument, doc: PromissoryNoteDocument, context: Context?) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page = pdf.startPage(pageInfo)
        val c = page.canvas

        BrandPdfPalette.drawHeaderAccentStripe(c, PAGE_WIDTH.toFloat(), 48f)

        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 12f; isFakeBoldText = true; isAntiAlias = true }
        val boldPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 9f; isFakeBoldText = true; isAntiAlias = true }
        val primaryPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 8.5f; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 8f; isAntiAlias = true }
        val borderPaint = Paint().apply { color = BrandPdfPalette.STROKE_SLATE; style = Paint.Style.STROKE; strokeWidth = 1f }
        val headerBgPaint = Paint().apply { color = BrandPdfPalette.SURFACE_VARIANT; style = Paint.Style.FILL }

        c.drawText("SCHEDULE OF PAYMENTS & PARTY EXECUTION SIGNATURES", MARGIN_LEFT, 28f, titlePaint)

        var y = 62f
        c.drawText("ITEMIZED AMORTIZATION SCHEDULE", MARGIN_LEFT, y, boldPaint)
        y += 8f

        // Table Header
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, headerBgPaint)
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 18f, borderPaint)
        c.drawText("Payment", MARGIN_LEFT + 8f, y + 12f, boldPaint)
        c.drawText("Due Date", MARGIN_LEFT + 75f, y + 12f, boldPaint)
        c.drawText("Payment Amount", MARGIN_LEFT + 175f, y + 12f, boldPaint)
        c.drawText("Principal Credit", MARGIN_LEFT + 285f, y + 12f, boldPaint)
        c.drawText("Remaining Payoff", MARGIN_LEFT + 395f, y + 12f, boldPaint)
        y += 18f

        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val previewMilestones = doc.schedule.milestones.take(24)
        for (m in previewMilestones) {
            val rowY = y
            c.drawRect(MARGIN_LEFT, rowY, MARGIN_RIGHT, rowY + 14f, borderPaint)
            val titleLabel = if (m.isDownPayment) "Down Payment" else "#${m.index}"
            c.drawText(titleLabel, MARGIN_LEFT + 8f, rowY + 10f, primaryPaint)
            c.drawText(m.formattedDueDate(), MARGIN_LEFT + 75f, rowY + 10f, primaryPaint)
            c.drawText(nf.format(m.amountUsd), MARGIN_LEFT + 175f, rowY + 10f, boldPaint)
            c.drawText(nf.format(m.principalCreditUsd), MARGIN_LEFT + 285f, rowY + 10f, primaryPaint)
            c.drawText(nf.format(m.remainingBalanceUsd), MARGIN_LEFT + 395f, rowY + 10f, primaryPaint)
            y += 14f
        }

        if (doc.schedule.milestones.size > 24) {
            val remainingCount = doc.schedule.milestones.size - 24
            c.drawText("... and $remainingCount subsequent installments as scheduled through maturity.", MARGIN_LEFT + 8f, y + 12f, mutedPaint)
            y += 18f
        }

        y += 12f
        c.drawText("PARTY EXECUTION & E-SIGNATURES (UETA / ESIGN COMPLIANT)", MARGIN_LEFT, y, boldPaint)
        y += 10f

        val boxWidth = (CONTENT_WIDTH - 12f) / 2f
        drawSignatureBox(c, "Maker (Buyer)", doc.buyerName, doc.buyerSignature, MARGIN_LEFT, y, boxWidth, boldPaint, primaryPaint, mutedPaint, borderPaint)
        drawSignatureBox(c, "Payee (Seller)", doc.sellerName, doc.sellerSignature, MARGIN_LEFT + boxWidth + 12f, y, boxWidth, boldPaint, primaryPaint, mutedPaint, borderPaint)

        y += 120f
        if (!doc.coSignerName.isNullOrBlank() && doc.coSignerSignature != null) {
            c.drawText("Co-Signer / Guarantor Execution: ${doc.coSignerName} (${doc.coSignerSignature.typedSignature ?: "Wet-Ink Fallback Line: _______________"})", MARGIN_LEFT, y, mutedPaint)
            y += 16f
        }

        c.drawText("Agreement Code: ${doc.agreementCode}  ·  Page 2 of 2", MARGIN_LEFT, PAGE_HEIGHT - 22f, mutedPaint)
        pdf.finishPage(page)
    }

    private fun drawSignatureBox(
        c: Canvas,
        roleTitle: String,
        legalName: String,
        sig: com.example.data.model.PromissoryPartySignature,
        x: Float,
        y: Float,
        width: Float,
        boldPaint: Paint,
        primaryPaint: Paint,
        mutedPaint: Paint,
        borderPaint: Paint
    ) {
        val boxHeight = 110f
        c.drawRect(x, y, x + width, y + boxHeight, borderPaint)
        c.drawText(roleTitle, x + 8f, y + 15f, boldPaint)
        c.drawText("Print Legal Name: ${legalName.take(30)}", x + 8f, y + 28f, mutedPaint)

        val esignTop = y + 36f
        val esignHeight = 38f
        val esignBg = Paint().apply {
            color = if (sig.hasSignature) BrandPdfPalette.EMERALD_TINT_BG else BrandPdfPalette.SURFACE_LIGHT
            style = Paint.Style.FILL
        }
        c.drawRect(x + 8f, esignTop, x + width - 8f, esignTop + esignHeight, esignBg)
        c.drawRect(x + 8f, esignTop, x + width - 8f, esignTop + esignHeight, borderPaint)

        if (sig.hasSignature) {
            val sigInkPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 11f; isFakeBoldText = true; textSkewX = -0.2f; isAntiAlias = true }
            c.drawText(sig.typedSignature.orEmpty().take(28), x + 12f, esignTop + 18f, sigInkPaint)
            c.drawText("Verified Electronic Signature (ESIGN/UETA)", x + 12f, esignTop + 30f, mutedPaint)
        } else {
            c.drawText("Complete signature in Closing Room or sign wet-ink line below", x + 12f, esignTop + 22f, mutedPaint)
        }

        val wetY = esignTop + esignHeight + 22f
        c.drawLine(x + 8f, wetY, x + width - 8f, wetY, borderPaint)
        c.drawText("Wet-Ink Signature Line                         Date: ____________", x + 8f, wetY + 11f, mutedPaint)
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(word)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    fun writeFallbackPdf14(doc: PromissoryNoteDocument, output: OutputStream) {
        val nf = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(doc.nowMillis))
        val maturityStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(doc.schedule.maturityEpochMillis))

        val lines = mutableListOf(
            "PROMISSORY NOTE & INSTALLMENT SECURITY AGREEMENT",
            "Agreement Code: ${doc.agreementCode} | Room Code: ${doc.roomCode} | Date: $dateStr",
            "Maker (Buyer): ${doc.buyerName} | Payee (Seller): ${doc.sellerName}",
            "Vehicle: ${doc.vehicleTitle} | VIN: ${doc.vin}",
            "Principal Financed: ${nf.format(doc.schedule.principalFinancedUsd)} | Down Payment: ${nf.format(doc.schedule.downPaymentUsd)}",
            "Installment Plan: ${nf.format(doc.schedule.periodicInstallmentAmountUsd)} / ${doc.schedule.cadence} x ${doc.schedule.totalInstallments} payments",
            "Maturity Date: $maturityStr | Prepayment Penalty: $0 (None)",
            "TITLE SECURITY (UCC ARTICLE 9):",
            "Seller retains physical Certificate of Title as purchase-money security interest until final payoff.",
            "Buyer covenants to maintain statutory liability & collision insurance.",
            "DEFAULT & CURE: ${doc.schedule.cureGraceDays}-day statutory written cure notice before acceleration.",
            "Buyer Signature: ${doc.buyerSignature.typedSignature ?: "Wet-Ink Line: ____________________"}",
            "Seller Signature: ${doc.sellerSignature.typedSignature ?: "Wet-Ink Line: ____________________"}",
            "SCHEDULE SUMMARY (First 5 Milestones):"
        )

        for (m in doc.schedule.milestones.take(5)) {
            lines.add("${m.title}: ${nf.format(m.amountUsd)} due ${m.formattedDueDate()} (Balance: ${nf.format(m.remainingBalanceUsd)})")
        }
        lines.add("Complete remaining milestones as recorded in Closing Room (${doc.roomCode}).")

        val streamContent = buildString {
            append("BT\n/F1 9.5 Tf\n")
            var yPos = 804
            lines.forEach { raw ->
                val safe = raw.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                append("1 0 0 1 32 $yPos Tm ($safe) Tj\n")
                yPos -= 18
            }
            append("ET\n")
        }
        val streamBytes = streamContent.toByteArray(Charsets.US_ASCII)
        val buf = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()
        fun writeStr(s: String) = buf.write(s.toByteArray(Charsets.US_ASCII))
        writeStr("%PDF-1.4\n")
        offsets.add(buf.size()); writeStr("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n")
        offsets.add(buf.size()); writeStr("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n")
        offsets.add(buf.size()); writeStr("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n")
        offsets.add(buf.size()); writeStr("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n")
        offsets.add(buf.size()); writeStr("5 0 obj << /Length ${streamBytes.size} >> stream\n")
        buf.write(streamBytes)
        writeStr("\nendstream\nendobj\n")
        val xrefOffset = buf.size()
        writeStr("xref\n0 6\n0000000000 65535 f \n")
        offsets.forEach { off ->
            writeStr(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        writeStr("trailer << /Size 6 /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        output.write(buf.toByteArray())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromissoryNotePdfDialog(
    document: PromissoryNoteDocument,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val suggestedName = remember(document) { PromissoryNotePdfExporter.suggestedFileName(document) }
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val result = PromissoryNotePdfExporter.savePdfToUri(context, uri, document)
            val msg = if (result.isSuccess) "Promissory Note saved to device." else "Error saving Promissory Note PDF."
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("promissory_note_pdf_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Promissory Note & Security Agreement",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${document.agreementCode} · ${document.vehicleTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("promissory_note_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close preview"
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { PromissoryNotePdfExporter.sharePdf(context, document) },
                                modifier = Modifier.testTag("promissory_note_share_icon")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share PDF"
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    Surface(
                        tonalElevation = 4.dp,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { PromissoryNotePdfExporter.printPdf(context, document) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("promissory_note_print_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Print, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Print")
                            }
                            Button(
                                onClick = { savePdfLauncher.launch(suggestedName) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("promissory_note_download_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save PDF")
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "UCC Article 9 Installment Promissory Note",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Financing Agreement Code: ${document.agreementCode}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Financial summary card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Financing Summary",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Vehicle Price", style = MaterialTheme.typography.bodyMedium)
                                Text(nf.format(document.schedule.vehiclePriceUsd), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Down Payment", style = MaterialTheme.typography.bodyMedium)
                                Text(nf.format(document.schedule.downPaymentUsd), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Principal Financed", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(nf.format(document.schedule.principalFinancedUsd), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Installment Plan", style = MaterialTheme.typography.bodyMedium)
                                Text("${nf.format(document.schedule.periodicInstallmentAmountUsd)} / ${document.schedule.cadence}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Payments", style = MaterialTheme.typography.bodyMedium)
                                Text("${document.schedule.totalInstallments} (${document.schedule.termMonths} mos)", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    // Title Retention Notice
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Title Held Until Payoff",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Seller (${document.sellerName}) holds the physical Certificate of Title under UCC purchase-money security interest. Buyer receives full vehicle possession and road privileges.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // Amortization Schedule Preview
                    Text(
                        text = "Amortization Milestones (${document.schedule.milestones.size} payments)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    document.schedule.milestones.take(12).forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = m.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Due ${m.formattedDueDate()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = nf.format(m.amountUsd),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Balance ${nf.format(m.remainingBalanceUsd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (document.schedule.milestones.size > 12) {
                        Text(
                            text = "+ ${document.schedule.milestones.size - 12} more scheduled installments in generated PDF",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
