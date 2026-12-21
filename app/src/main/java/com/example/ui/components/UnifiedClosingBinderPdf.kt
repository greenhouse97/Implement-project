package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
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
import com.example.data.model.ClosingPaymentMethod
import com.example.data.model.ClosingWizardStepItem
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.NotaryWitnessRecord
import com.example.data.model.PaymentMilestoneItem
import com.example.data.model.SignatureRequirementItem
import com.example.data.model.StateRuleComparisonResult
import com.example.data.model.VerificationDocumentAttachment
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UnifiedClosingBinderDocument(
    val binderId: String,
    val vehicleTitle: String,
    val vin: String,
    val buyerName: String,
    val sellerName: String,
    val salePriceUsd: Long,
    val comparison: StateRuleComparisonResult,
    val checklistItems: List<ClosingWizardStepItem>,
    val completedItemIds: Set<String>,
    val generatedDateFormatted: String,
    val insuranceNote: String = "Active auto liability insurance policy required prior to driving on public roads.",
    val paymentMethod: ClosingPaymentMethod = ClosingPaymentMethod.CASHIERS_CHECK,
    val paymentMilestones: List<PaymentMilestoneItem> = emptyList(),
    val completedPaymentIds: Set<String> = emptySet(),
    val signatureItems: List<SignatureRequirementItem> = emptyList(),
    val completedSignatureIds: Set<String> = emptySet(),
    val notaryWitnessRecord: NotaryWitnessRecord = NotaryWitnessRecord(),
    val coSignerApproval: CoSignerApprovalRecord = CoSignerApprovalRecord(),
    val verificationAttachments: List<VerificationDocumentAttachment> = emptyList()
) {
    val verifiedCount: Int
        get() = checklistItems.count { completedItemIds.contains(it.id) }
    val totalCount: Int
        get() = checklistItems.size
    val signaturesCompletedCount: Int
        get() = signatureItems.count { completedSignatureIds.contains(it.id) }
    val paymentsCompletedCount: Int
        get() = paymentMilestones.count { completedPaymentIds.contains(it.id) }
}

/**
 * Generates a branded 3-page Unified Closing Binder PDF compiling:
 * - Page 1: Executive Cover, Vehicle Details, Origin vs Destination State Comparison, Alerts & Odometer Determination
 * - Page 2: Guided Closing Checklist, Destination Fee & Tax Estimate, Buyer/Seller Signature & Conditional Notary Block
 * - Page 3: Cut-Out Glovebox Transit Notice & Insurance Summary Card
 */
object UnifiedClosingBinderPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 28f
    private const val MARGIN_RIGHT = 567f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

    fun buildDocument(
        vehicleTitle: String,
        vin: String,
        buyerName: String,
        sellerName: String,
        comparison: StateRuleComparisonResult,
        checklistItems: List<ClosingWizardStepItem>,
        completedItemIds: Set<String>,
        insuranceNote: String = "Buyer active auto liability policy — verify limits meet destination state minimums.",
        paymentMethod: ClosingPaymentMethod = ClosingPaymentMethod.CASHIERS_CHECK,
        paymentMilestones: List<PaymentMilestoneItem> = emptyList(),
        completedPaymentIds: Set<String> = emptySet(),
        signatureItems: List<SignatureRequirementItem> = emptyList(),
        completedSignatureIds: Set<String> = emptySet(),
        notaryWitnessRecord: NotaryWitnessRecord = NotaryWitnessRecord(),
        coSignerApproval: CoSignerApprovalRecord = CoSignerApprovalRecord(),
        verificationAttachments: List<VerificationDocumentAttachment> = emptyList()
    ): UnifiedClosingBinderDocument {
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US)
        val binderId = "BINDER-${comparison.originRule.stateCode}-${comparison.destinationRule.stateCode}-${System.currentTimeMillis() % 100000}"
        return UnifiedClosingBinderDocument(
            binderId = binderId,
            vehicleTitle = vehicleTitle.ifBlank { "Private-Party Vehicle Transfer" },
            vin = vin.ifBlank { "Verify Physical 17-Char VIN" },
            buyerName = buyerName.ifBlank { "Buyer" },
            sellerName = sellerName.ifBlank { "Seller" },
            salePriceUsd = comparison.salePriceUsd,
            comparison = comparison,
            checklistItems = checklistItems,
            completedItemIds = completedItemIds,
            generatedDateFormatted = sdf.format(Date()),
            insuranceNote = insuranceNote,
            paymentMethod = paymentMethod,
            paymentMilestones = paymentMilestones,
            completedPaymentIds = completedPaymentIds,
            signatureItems = signatureItems,
            completedSignatureIds = completedSignatureIds,
            notaryWitnessRecord = notaryWitnessRecord,
            coSignerApproval = coSignerApproval,
            verificationAttachments = verificationAttachments
        )
    }

    fun suggestedFileName(doc: UnifiedClosingBinderDocument): String {
        val clean = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "Vehicle" }
        return "${clean}_${doc.comparison.originRule.stateCode}_to_${doc.comparison.destinationRule.stateCode}_Closing_Binder.pdf"
    }

    fun createPdfFile(context: Context, doc: UnifiedClosingBinderDocument): File {
        val dir = File(context.cacheDir, "dmv_packets").apply { mkdirs() }
        val safeId = doc.binderId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "$safeId.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(doc, out, context)
        }
        return file
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: UnifiedClosingBinderDocument): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out -> writePdfToStream(doc, out, context) }
        }

    fun sharePdf(context: Context, doc: UnifiedClosingBinderDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${doc.vehicleTitle} — Unified Closing Binder (${doc.comparison.originRule.stateCode} → ${doc.comparison.destinationRule.stateCode})"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is the Unified Closing Binder PDF compiling state rules comparison, signing checklist, fee estimate, signature/notary block, and glovebox transit card for ${doc.vehicleTitle}."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Unified Closing Binder PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share Closing Binder PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: UnifiedClosingBinderDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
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
                val info = PrintDocumentInfo.Builder(suggestedFileName(doc))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(3)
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
            printManager.print("${doc.vehicleTitle} Closing Binder", adapter, PrintAttributes.Builder().build())
        }.onFailure {
            Toast.makeText(context, "Could not launch system print dialog.", Toast.LENGTH_SHORT).show()
        }
    }

    fun writePdfToStream(
        doc: UnifiedClosingBinderDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val nativeResult = runCatching {
            val buffer = ByteArrayOutputStream()
            renderWithAndroidPdfDocument(doc, buffer, context)
            val bytes = buffer.toByteArray()
            if (bytes.size < 100) error("Empty PDF output")
            outputStream.write(bytes)
            outputStream.flush()
        }
        if (nativeResult.isFailure) {
            writeFallbackPdf14(doc, outputStream)
        }
    }

    private fun renderWithAndroidPdfDocument(
        doc: UnifiedClosingBinderDocument,
        outputStream: OutputStream,
        context: Context?
    ) {
        val pdf = PdfDocument()
        val nf = NumberFormat.getNumberInstance(Locale.US)
        try {
            val cardBg = Paint().apply { color = BrandPdfPalette.SURFACE_LIGHT; style = Paint.Style.FILL }
            val cardStroke = Paint().apply { color = BrandPdfPalette.STROKE_SLATE; style = Paint.Style.STROKE; strokeWidth = 1f }
            val emeraldBg = Paint().apply { color = BrandPdfPalette.EMERALD_TINT_BG; style = Paint.Style.FILL }
            val emeraldStroke = Paint().apply { color = BrandPdfPalette.EMERALD_PRIMARY; style = Paint.Style.STROKE; strokeWidth = 1.2f }
            val amberBg = Paint().apply { color = BrandPdfPalette.AMBER_BG; style = Paint.Style.FILL }
            val amberStroke = Paint().apply { color = Color.rgb(245, 158, 11); style = Paint.Style.STROKE; strokeWidth = 1f }

            val hTitle = Paint().apply { color = Color.WHITE; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
            val hSub = Paint().apply { color = BrandPdfPalette.HEADER_SUB_MINT; textSize = 9.2f; isAntiAlias = true }
            val secTitle = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 10f; isFakeBoldText = true; isAntiAlias = true }
            val bold = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 9f; isFakeBoldText = true; isAntiAlias = true }
            val body = Paint().apply { color = BrandPdfPalette.INK_SECONDARY; textSize = 8.2f; isAntiAlias = true }
            val emeraldInk = Paint().apply { color = BrandPdfPalette.EMERALD_TINT_INK; textSize = 8.4f; isFakeBoldText = true; isAntiAlias = true }
            val amberInk = Paint().apply { color = BrandPdfPalette.AMBER_INK; textSize = 8.2f; isFakeBoldText = true; isAntiAlias = true }
            val footerPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 7.4f; isAntiAlias = true }
            val dashed = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }

            fun drawFooter(c: Canvas, pageNum: Int) {
                c.drawText(
                    "Local Lemon Car · Unified Closing Binder (${doc.binderId}) · Page $pageNum of 3 · Verify all rules with official DMV/Tax Office.",
                    MARGIN_LEFT, PAGE_HEIGHT - 18f, footerPaint
                )
            }

            val comp = doc.comparison

            // ===================== PAGE 1: COVER & SIDE-BY-SIDE COMPARISON =====================
            val p1 = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            val c1 = p1.canvas
            BrandPdfPalette.drawHeaderAccentStripe(c1, PAGE_WIDTH.toFloat(), 86f)
            BrandPdfPalette.drawBrandCrestBadge(c1, context, MARGIN_RIGHT, 14f, size = 54f)
            c1.drawText("UNIFIED VEHICLE CLOSING BINDER", MARGIN_LEFT, 29f, hTitle)
            c1.drawText(
                "${comp.originRule.stateName} (${comp.originRule.stateCode})  ->  ${comp.destinationRule.stateName} (${comp.destinationRule.stateCode})  ·  ${comp.destinationCounty.countyName}",
                MARGIN_LEFT, 48f, hSub
            )
            c1.drawText(
                "Generated: ${doc.generatedDateFormatted}  |  Checklist: ${doc.verifiedCount}/${doc.totalCount} Verified  |  Binder ID: ${doc.binderId}",
                MARGIN_LEFT, 65f, hSub
            )

            var y = 98f
            // Vehicle & Parties Summary Card
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 72f, 8f, 8f, cardBg)
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 72f, 8f, 8f, cardStroke)
            c1.drawText("TRANSACTION SUMMARY", MARGIN_LEFT + 10f, y + 16f, secTitle)
            c1.drawText("Vehicle: ${doc.vehicleTitle.take(44)}", MARGIN_LEFT + 10f, y + 33f, bold)
            c1.drawText("VIN: ${doc.vin}", MARGIN_LEFT + 10f, y + 48f, body)
            c1.drawText("Sale Price: \$${nf.format(doc.salePriceUsd)}", MARGIN_LEFT + 10f, y + 62f, bold)
            c1.drawText("Buyer: ${doc.buyerName.take(28)}", 320f, y + 33f, body)
            c1.drawText("Seller: ${doc.sellerName.take(28)}", 320f, y + 48f, body)
            c1.drawText("Dest. Est. Fees + Tax: \$${nf.format(comp.estimatedDestClosingFeesUsd)}", 320f, y + 62f, emeraldInk)
            y += 84f

            // Key Action Alerts
            val alertLines = comp.alerts.take(4).flatMap { alert ->
                wrap("[${alert.title}] ${alert.detail}", body, CONTENT_WIDTH - 24f).take(2)
            }
            val alertH = 24f + alertLines.size * 11f
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + alertH, 8f, 8f, amberBg)
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + alertH, 8f, 8f, amberStroke)
            c1.drawText("KEY COMPLIANCE ALERTS & CONFLICTS", MARGIN_LEFT + 10f, y + 15f, amberInk)
            var ay = y + 28f
            alertLines.forEach { ln -> c1.drawText(ln, MARGIN_LEFT + 10f, ay, body); ay += 11f }
            y += alertH + 12f

            // Side-by-Side Comparison Table
            c1.drawText("ORIGIN (${comp.originRule.stateCode}) VS. DESTINATION (${comp.destinationRule.stateCode}) STATUTORY RULES", MARGIN_LEFT, y + 10f, secTitle)
            y += 18f

            val tableTop = y
            val colRuleX = MARGIN_LEFT + 8f
            val colOrigX = 188f
            val colDestX = 378f
            val headerRowH = 20f
            c1.drawRoundRect(MARGIN_LEFT, tableTop, MARGIN_RIGHT, tableTop + headerRowH, 4f, 4f, emeraldBg)
            c1.drawText("RULE / REQUIREMENT", colRuleX, tableTop + 13f, emeraldInk)
            c1.drawText("ORIGIN: ${comp.originRule.stateCode}", colOrigX, tableTop + 13f, emeraldInk)
            c1.drawText("DEST: ${comp.destinationRule.stateCode}", colDestX, tableTop + 13f, emeraldInk)
            y = tableTop + headerRowH

            comp.rows.forEachIndexed { idx, row ->
                val rh = 20f
                if (idx % 2 == 1 || row.highlightDifference) {
                    val rowPaint = Paint().apply {
                        color = if (row.highlightDifference) Color.rgb(254, 249, 195) else BrandPdfPalette.SURFACE_VARIANT
                        style = Paint.Style.FILL
                    }
                    c1.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rh, rowPaint)
                }
                c1.drawLine(MARGIN_LEFT, y + rh, MARGIN_RIGHT, y + rh, cardStroke)
                c1.drawText(row.label.take(28), colRuleX, y + 13f, bold)
                c1.drawText(row.originValue.take(30), colOrigX, y + 13f, body)
                c1.drawText(row.destinationValue.take(30), colDestX, y + 13f, if (row.highlightDifference) amberInk else body)
                y += rh
            }
            c1.drawRect(MARGIN_LEFT, tableTop, MARGIN_RIGHT, y, cardStroke)
            y += 12f

            // Federal Odometer Determination
            val odoLines = wrap(comp.odometerEvaluation.summary, body, CONTENT_WIDTH - 20f)
            val odoH = 24f + odoLines.size * 11f
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + odoH, 8f, 8f, emeraldBg)
            c1.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + odoH, 8f, 8f, emeraldStroke)
            c1.drawText("FEDERAL ODOMETER RULE (49 CFR § 580.17)", MARGIN_LEFT + 10f, y + 15f, emeraldInk)
            var oy = y + 28f
            odoLines.forEach { ln -> c1.drawText(ln, MARGIN_LEFT + 10f, oy, body); oy += 11f }

            y += odoH + 10f
            if (y < PAGE_HEIGHT - 44f) {
                c1.drawText("Official Portals:  ${comp.originRule.stateCode}: ${comp.originProfile.officialDmvUrl}", MARGIN_LEFT, y + 10f, footerPaint)
                c1.drawText("                          ${comp.destinationRule.stateCode}: ${comp.destinationProfile.officialDmvUrl}", MARGIN_LEFT, y + 21f, footerPaint)
            }

            drawFooter(c1, 1)
            pdf.finishPage(p1)

            // ===================== PAGE 2: CHECKLIST, FEES, SIGNATURES & NOTARY =====================
            val p2 = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
            val c2 = p2.canvas
            BrandPdfPalette.drawHeaderAccentStripe(c2, PAGE_WIDTH.toFloat(), 44f)
            c2.drawText("CLOSING CHECKLIST, FEES & SIGNATURE EXECUTION BLOCK", MARGIN_LEFT, 27f, hTitle)

            var y2 = 54f

            // Payment Milestones Summary
            if (doc.paymentMilestones.isNotEmpty()) {
                val paidAmount = doc.paymentMilestones.filter { doc.completedPaymentIds.contains(it.id) }.sumOf { it.amountUsd }
                val payH = 26f + doc.paymentMilestones.size * 13.5f
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + payH, 7f, 7f, cardBg)
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + payH, 7f, 7f, cardStroke)
                c2.drawText("PAYMENT MILESTONES · ${doc.paymentMethod.label.uppercase(Locale.US)}  (PAID \$${nf.format(paidAmount)} / \$${nf.format(doc.salePriceUsd)})", MARGIN_LEFT + 10f, y2 + 15f, secTitle)
                var py2 = y2 + 28f
                doc.paymentMilestones.forEach { pm ->
                    val done = doc.completedPaymentIds.contains(pm.id)
                    c2.drawText(if (done) "[X]" else "[ ]", MARGIN_LEFT + 10f, py2, if (done) emeraldInk else amberInk)
                    c2.drawText(pm.title.take(54), MARGIN_LEFT + 32f, py2, bold)
                    if (pm.amountUsd > 0L) {
                        val amtStr = "\$${nf.format(pm.amountUsd)}"
                        c2.drawText(amtStr, MARGIN_RIGHT - 10f - bold.measureText(amtStr), py2, bold)
                    } else {
                        val tag = if (done) "Verified" else "Check"
                        c2.drawText(tag, MARGIN_RIGHT - 10f - footerPaint.measureText(tag), py2, footerPaint)
                    }
                    py2 += 13.5f
                }
                y2 += payH + 8f
            }

            // Required Signatures Checklist
            if (doc.signatureItems.isNotEmpty()) {
                val sigH = 26f + doc.signatureItems.size * 14f
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + sigH, 7f, 7f, cardBg)
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + sigH, 7f, 7f, cardStroke)
                c2.drawText("REQUIRED SIGNATURES (${doc.signaturesCompletedCount}/${doc.signatureItems.size} SIGNED)", MARGIN_LEFT + 10f, y2 + 15f, secTitle)
                var sy2 = y2 + 28f
                doc.signatureItems.forEach { sig ->
                    val done = doc.completedSignatureIds.contains(sig.id)
                    c2.drawText(if (done) "[X]" else "[ ]", MARGIN_LEFT + 10f, sy2, if (done) emeraldInk else amberInk)
                    c2.drawText("[${sig.partyLabel}] ${sig.title.take(48)}", MARGIN_LEFT + 32f, sy2, bold)
                    val tag = if (sig.requiresNotaryPresence) "Notary Req." else sig.formRef.take(18)
                    c2.drawText(tag, MARGIN_RIGHT - 10f - footerPaint.measureText(tag), sy2, if (sig.requiresNotaryPresence) amberInk else footerPaint)
                    sy2 += 14f
                }
                y2 += sigH + 8f
            }

            // Compact Compliance Readiness Checklist (remaining items)
            c2.drawText("READINESS CHECKLIST (${doc.verifiedCount}/${doc.totalCount} VERIFIED)", MARGIN_LEFT, y2 + 10f, secTitle)
            y2 += 15f
            doc.checklistItems.forEach { item ->
                if (y2 > 505f) return@forEach
                val done = doc.completedItemIds.contains(item.id)
                val boxH = 20f
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + boxH, 5f, 5f, cardBg)
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + boxH, 5f, 5f, cardStroke)
                c2.drawText(if (done) "[X]" else "[ ]", MARGIN_LEFT + 8f, y2 + 13f, if (done) emeraldInk else amberInk)
                c2.drawText(item.title.take(56), MARGIN_LEFT + 30f, y2 + 13f, bold)
                val ref = item.authorityRef.take(26)
                c2.drawText(ref, MARGIN_RIGHT - 10f - footerPaint.measureText(ref), y2 + 13f, footerPaint)
                y2 += boxH + 4f
            }

            y2 += 5f
            // Destination Fee & Tax Estimate
            c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 64f, 7f, 7f, emeraldBg)
            c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 64f, 7f, 7f, emeraldStroke)
            c2.drawText("DESTINATION FEE & TAX ESTIMATE (${comp.destinationCity.cityName}, ${comp.destinationCounty.countyName}, ${comp.destinationRule.stateCode})", MARGIN_LEFT + 10f, y2 + 15f, emeraldInk)
            c2.drawText("Title: \$${comp.destinationRule.firstTimeTitleFeeUsd}  |  Reg: \$${comp.destinationRule.baseRegistrationFeeUsd}  |  Local: \$${comp.destinationCounty.countyFeeUsd + comp.destinationCity.cityFeeUsd}  |  Tax: \$${nf.format(comp.estimatedDestTotalTaxUsd)}", MARGIN_LEFT + 10f, y2 + 32f, body)
            c2.drawText("Total Estimated Closing Outlay: \$${nf.format(comp.estimatedDestClosingFeesUsd)}", MARGIN_LEFT + 10f, y2 + 50f, bold)
            y2 += 74f

            // Buyer & Seller Signature Lines
            c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 86f, 7f, 7f, cardBg)
            c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 86f, 7f, 7f, cardStroke)
            c2.drawText("HANDOFF ACKNOWLEDGMENT & WET-INK SIGNATURES", MARGIN_LEFT + 10f, y2 + 15f, secTitle)
            c2.drawLine(MARGIN_LEFT + 14f, y2 + 52f, 275f, y2 + 52f, cardStroke)
            c2.drawText("Buyer Signature (${doc.buyerName.take(24)})", MARGIN_LEFT + 14f, y2 + 64f, body)
            c2.drawText("Date: _______________", MARGIN_LEFT + 14f, y2 + 78f, footerPaint)

            c2.drawLine(312f, y2 + 52f, MARGIN_RIGHT - 14f, y2 + 52f, cardStroke)
            c2.drawText("Seller Signature (${doc.sellerName.take(24)})", 312f, y2 + 64f, body)
            c2.drawText("Date: _______________", 312f, y2 + 78f, footerPaint)
            y2 += 96f

            // Conditional Notary / Two-Witness Acknowledgment Block
            val showWitnessOrNotary = comp.requiresNotaryBlockInBinder || doc.notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED
            if (showWitnessOrNotary && y2 < PAGE_HEIGHT - 122f) {
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 98f, 7f, 7f, amberBg)
                c2.drawRoundRect(MARGIN_LEFT, y2, MARGIN_RIGHT, y2 + 98f, 7f, 7f, amberStroke)
                val nw = doc.notaryWitnessRecord
                if (nw.mode == NotaryExecutionMode.TWO_WITNESSES) {
                    c2.drawText("WITNESS / NOTARY EXECUTION BLOCK (${comp.destinationRule.stateCode} — ${nw.mode.label.uppercase(Locale.US)})", MARGIN_LEFT + 10f, y2 + 16f, amberInk)
                    val w1 = nw.witness1Name.ifBlank { "_________________________" }
                    val w2 = nw.witness2Name.ifBlank { "_________________________" }
                    c2.drawText("Witness #1 Name: $w1     Signature: _______________________", MARGIN_LEFT + 10f, y2 + 40f, body)
                    c2.drawText("Witness #2 Name: $w2     Signature: _______________________", MARGIN_LEFT + 10f, y2 + 64f, body)
                    c2.drawText("Pre-sign guardrail confirmed: ${if (nw.confirmedNotPreSigned) "YES" else "PENDING"}", MARGIN_LEFT + 10f, y2 + 84f, footerPaint)
                } else {
                    c2.drawText("NOTARY ACKNOWLEDGMENT WORKSHEET (${nw.summaryLabel().take(42)})", MARGIN_LEFT + 10f, y2 + 16f, amberInk)
                    c2.drawText("State of ___________________   County of ___________________", MARGIN_LEFT + 10f, y2 + 34f, body)
                    val nLine = "Notary: ${nw.notaryName.ifBlank { "________________________" }}   Comm. Exp: ${nw.commissionExpiry.ifBlank { "___________" }}"
                    c2.drawText(nLine, MARGIN_LEFT + 10f, y2 + 52f, body)
                    c2.drawLine(MARGIN_LEFT + 14f, y2 + 76f, 320f, y2 + 76f, cardStroke)
                    c2.drawText("Notary Signature · Not Pre-Signed Confirmed: ${if (nw.confirmedNotPreSigned) "YES" else "PENDING"}", MARGIN_LEFT + 14f, y2 + 88f, footerPaint)
                    c2.drawRoundRect(390f, y2 + 26f, MARGIN_RIGHT - 14f, y2 + 86f, 4f, 4f, dashed)
                    c2.drawText("NOTARY SEAL", 442f, y2 + 59f, footerPaint)
                }
                y2 += 108f
            }

            drawFooter(c2, 2)
            pdf.finishPage(p2)

            // ===================== PAGE 3: GLOVEBOX TRANSIT & INSURANCE CARD =====================
            val p3 = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 3).create())
            val c3 = p3.canvas
            BrandPdfPalette.drawHeaderAccentStripe(c3, PAGE_WIDTH.toFloat(), 64f)
            BrandPdfPalette.drawBrandCrestBadge(c3, context, MARGIN_RIGHT, 10f, size = 44f)
            c3.drawText("CUT-OUT GLOVEBOX TRANSIT & INSURANCE PACKET", MARGIN_LEFT, 29f, hTitle)
            c3.drawText("Informational Private-Party Notice — Obtain Official Temporary Tag if Required by ${comp.destinationRule.dmvAgencyName}", MARGIN_LEFT, 47f, hSub)

            var y3 = 90f
            c3.drawRoundRect(MARGIN_LEFT, y3, MARGIN_RIGHT, y3 + 210f, 10f, 10f, cardBg)
            c3.drawRoundRect(MARGIN_LEFT, y3, MARGIN_RIGHT, y3 + 210f, 10f, 10f, emeraldStroke)
            c3.drawRoundRect(MARGIN_LEFT + 12f, y3 + 12f, MARGIN_RIGHT - 12f, y3 + 38f, 6f, 6f, emeraldBg)
            c3.drawText("PRIVATE TRANSIT SUMMARY  ·  ${comp.originRule.stateCode} -> ${comp.destinationRule.stateCode}  ·  ${doc.binderId}", MARGIN_LEFT + 22f, y3 + 28f, emeraldInk)

            c3.drawText("VEHICLE", MARGIN_LEFT + 16f, y3 + 60f, footerPaint)
            c3.drawText(doc.vehicleTitle.take(46), MARGIN_LEFT + 16f, y3 + 74f, bold)
            c3.drawText("VIN", 340f, y3 + 60f, footerPaint)
            c3.drawText(doc.vin, 340f, y3 + 74f, bold)

            c3.drawText("BUYER / OPERATOR", MARGIN_LEFT + 16f, y3 + 104f, footerPaint)
            c3.drawText(doc.buyerName.take(30), MARGIN_LEFT + 16f, y3 + 118f, bold)
            c3.drawText("SELLER", 240f, y3 + 104f, footerPaint)
            c3.drawText(doc.sellerName.take(28), 240f, y3 + 118f, bold)
            c3.drawText("FILING DEADLINE", 420f, y3 + 104f, footerPaint)
            c3.drawText("${comp.destinationProfile.buyerTransferDeadlineDays} Days (${comp.destinationRule.stateCode})", 420f, y3 + 118f, amberInk)

            c3.drawText("DESTINATION TEMP PERMIT RULE", MARGIN_LEFT + 16f, y3 + 148f, footerPaint)
            val permitLines = wrap("${comp.destinationRule.tempPermitRuleName} — ${comp.destinationRule.tempPermitRequirements}", body, CONTENT_WIDTH - 32f).take(3)
            var py = y3 + 162f
            permitLines.forEach { ln -> c3.drawText(ln, MARGIN_LEFT + 16f, py, body); py += 12f }

            y3 += 238f
            c3.drawLine(MARGIN_LEFT, y3, MARGIN_RIGHT, y3, dashed)
            c3.drawText("FOLD / CUT HERE FOR GLOVEBOX INSURANCE SUMMARY", 178f, y3 - 6f, footerPaint)
            y3 += 22f

            c3.drawRoundRect(MARGIN_LEFT, y3, MARGIN_RIGHT, y3 + 160f, 10f, 10f, emeraldBg)
            c3.drawRoundRect(MARGIN_LEFT, y3, MARGIN_RIGHT, y3 + 160f, 10f, 10f, emeraldStroke)
            c3.drawText("INSURANCE & FINANCIAL RESPONSIBILITY REMINDER", MARGIN_LEFT + 16f, y3 + 22f, emeraldInk)
            c3.drawText("Vehicle: ${doc.vehicleTitle.take(46)}   |   VIN: ${doc.vin}", MARGIN_LEFT + 16f, y3 + 46f, bold)
            val insLines = wrap(doc.insuranceNote, body, CONTENT_WIDTH - 32f)
            var iy = y3 + 68f
            insLines.forEach { ln -> c3.drawText(ln, MARGIN_LEFT + 16f, iy, body); iy += 12f }
            c3.drawText("Policy Carrier: ___________________________   Policy #: ___________________________", MARGIN_LEFT + 16f, y3 + 116f, body)
            c3.drawText("Emergency Roadside / Agent Phone: ___________________________   Binder Ref: ${doc.binderId}", MARGIN_LEFT + 16f, y3 + 138f, body)

            // Co-Signer / Guarantor Electronic Approval Record (when included)
            val cs = doc.coSignerApproval
            if (cs.required) {
                val cy = y3 + 184f
                val isApproved = cs.status == ElectronicApprovalStatus.APPROVED
                c3.drawRoundRect(MARGIN_LEFT, cy, MARGIN_RIGHT, cy + 94f, 8f, 8f, if (isApproved) emeraldBg else amberBg)
                c3.drawRoundRect(MARGIN_LEFT, cy, MARGIN_RIGHT, cy + 94f, 8f, 8f, if (isApproved) emeraldStroke else amberStroke)
                c3.drawText(
                    "CO-SIGNER / GUARANTOR ELECTRONIC APPROVAL (${cs.status.label.uppercase(Locale.US)})",
                    MARGIN_LEFT + 14f, cy + 20f, if (isApproved) emeraldInk else amberInk
                )
                c3.drawText("Role: ${cs.role.label}   |   Name: ${cs.fullName.ifBlank { "Pending" }}   |   Contact: ${cs.contact.ifBlank { "N/A" }}", MARGIN_LEFT + 14f, cy + 38f, body)
                c3.drawText("Typed E-Signature: ${cs.typedSignature.ifBlank { "Pending" }}   |   ESIGN/UETA Consent: ${if (cs.consentElectronicRecord) "YES" else "NO"}", MARGIN_LEFT + 14f, cy + 56f, body)
                c3.drawText("Approval Ref: ${cs.approvalCode ?: "Pending"}   |   Timestamp: ${cs.approvedAtFormatted ?: "Pending"}", MARGIN_LEFT + 14f, cy + 74f, footerPaint)
            }

            // Identity & Residence Verification Vault Audit (when documents are attached)
            if (doc.verificationAttachments.isNotEmpty()) {
                val vy = if (cs.required) y3 + 292f else y3 + 184f
                val boxHeight = (36f + (doc.verificationAttachments.take(4).size * 15f)).coerceAtMost(112f)
                c3.drawRoundRect(MARGIN_LEFT, vy, MARGIN_RIGHT, vy + boxHeight, 8f, 8f, emeraldBg)
                c3.drawRoundRect(MARGIN_LEFT, vy, MARGIN_RIGHT, vy + boxHeight, 8f, 8f, emeraldStroke)
                c3.drawText(
                    "IDENTITY & PROOF OF RESIDENCE VAULT (${doc.verificationAttachments.size} ATTACHED · SHA-256)",
                    MARGIN_LEFT + 14f, vy + 18f, emeraldInk
                )
                var dy = vy + 34f
                doc.verificationAttachments.take(4).forEach { att ->
                    c3.drawText(att.summaryAuditLine().take(98), MARGIN_LEFT + 14f, dy, footerPaint)
                    dy += 14f
                }
            }

            drawFooter(c3, 3)
            pdf.finishPage(p3)

            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun writeFallbackPdf14(doc: UnifiedClosingBinderDocument, outputStream: OutputStream) {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").filter { it.code in 32..126 }
        val comp = doc.comparison
        val lines = buildList {
            add("LOCAL LEMON CAR - UNIFIED CLOSING BINDER PDF")
            add("Binder ID: ${doc.binderId} | ${comp.originRule.stateCode} -> ${comp.destinationRule.stateCode}")
            add("Vehicle: ${doc.vehicleTitle} | VIN: ${doc.vin} | Price: \$${doc.salePriceUsd}")
            add("Buyer: ${doc.buyerName} | Seller: ${doc.sellerName}")
            add("Notary Mode: ${doc.notaryWitnessRecord.summaryLabel()}")
            add("Pre-Sign Guardrail Confirmed: ${doc.notaryWitnessRecord.confirmedNotPreSigned}")
            add("Payment Method: ${doc.paymentMethod.label} (${doc.paymentsCompletedCount}/${doc.paymentMilestones.size} milestones)")
            add("Signatures Completed: ${doc.signaturesCompletedCount}/${doc.signatureItems.size}")
            if (doc.coSignerApproval.required) {
                add("Co-Signer / Guarantor: ${doc.coSignerApproval.summaryLabel()}")
            }
            if (doc.verificationAttachments.isNotEmpty()) {
                add("ID & Residence Vault: ${doc.verificationAttachments.size} document(s) attached")
                doc.verificationAttachments.forEach { att ->
                    add(" - ${att.summaryAuditLine()}")
                }
            }
            add("Odometer Rule: ${comp.odometerEvaluation.summary}")
            add("Dest Filing Window: ${comp.destinationProfile.buyerTransferDeadlineDays} days")
            add("Est Dest Closing Fees + Tax: \$${comp.estimatedDestClosingFeesUsd}")
            add("CHECKLIST: ${doc.verifiedCount}/${doc.totalCount} verified")
            doc.checklistItems.forEach { item ->
                val mark = if (doc.completedItemIds.contains(item.id)) "[X]" else "[ ]"
                add("$mark ${item.title}")
            }
        }
        val stream = buildString {
            append("BT\n/F1 10 Tf\n36 798 Td\n14 TL\n")
            lines.forEachIndexed { idx, line ->
                line.chunked(88).forEachIndexed { subIdx, part ->
                    if (idx == 0 && subIdx == 0) append("(${esc(part)}) Tj\n")
                    else append("T* (${esc(part)}) Tj\n")
                }
            }
            append("ET\n")
        }
        val streamBytes = stream.toByteArray(Charsets.US_ASCII)
        val objs = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${stream}endstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objs.forEach { obj -> offsets.add(sb.length); sb.append(obj) }
        val xrefStart = sb.length
        sb.append("xref\n0 ${objs.size + 1}\n0000000000 65535 f \n")
        offsets.drop(1).forEach { sb.append(String.format(Locale.US, "%010d 00000 n \n", it)) }
        sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        outputStream.write(sb.toString().toByteArray(Charsets.US_ASCII))
        outputStream.flush()
    }
}
