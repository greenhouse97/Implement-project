package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.FederalOdometerEvaluation
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.NotaryWitnessRecord
import com.example.data.model.OdometerBrandStatus
import com.example.data.model.StateRuleComparisonResult
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PartySignatureStamp(
    val partyRole: String,
    val legalName: String,
    val typedESignature: String?,
    val signedAt: String?,
    val isVerified: Boolean
) {
    val hasESignature: Boolean
        get() = !typedESignature.isNullOrBlank()
}

data class StateBillOfSaleDocument(
    val documentId: String,
    val roomCode: String,
    val generatedAtFormatted: String,
    val comparison: StateRuleComparisonResult,
    val vehicleTitle: String,
    val vin: String,
    val salePriceUsd: Long,
    val odometerMiles: Long,
    val odometerBrand: OdometerBrandStatus,
    val odometerEvaluation: FederalOdometerEvaluation,
    val buyerName: String,
    val sellerName: String,
    val paymentMethod: ClosingPaymentMethod,
    val hasLienholder: Boolean,
    val lienPayoffUsd: Long,
    val sellerSignature: PartySignatureStamp,
    val buyerSignature: PartySignatureStamp,
    val coSignerApproval: CoSignerApprovalRecord,
    val notaryWitnessRecord: NotaryWitnessRecord
) {
    val officialFormRef: String
        get() = comparison.destinationProfile.billOfSaleOrReleaseFormId

    val statutoryCitation: String
        get() = comparison.destinationProfile.statutoryCodeCitation

    val dmvAgencyName: String
        get() = comparison.destinationRule.dmvAgencyName

    val buyerTransferDeadlineDays: Int
        get() = comparison.destinationProfile.buyerTransferDeadlineDays
}

/**
 * Generates an auto-filled, state-compliant Motor Vehicle Bill of Sale & Federal Odometer Disclosure
 * PDF (49 U.S.C. § 32705 / 49 CFR § 580.17) tailored to the destination state's statutory form,
 * automatic 20-year odometer exemption rule with brand checkboxes, embedded electronic signatures
 * paired with wet-ink fallback lines, lienholder payoff terms, and conditional notary/witness jurat.
 */
object StateBillOfSalePdfExporter {

    const val KEY_SELLER_ESIGN = "sig_seller_esign"
    const val KEY_BUYER_ESIGN = "sig_buyer_esign"

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 28f
    private const val MARGIN_RIGHT = 567f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

    fun buildDocument(
        roomCode: String = "",
        vehicleTitle: String,
        vin: String,
        buyerName: String,
        sellerName: String,
        odometerMiles: Long,
        odometerBrand: OdometerBrandStatus,
        comparison: StateRuleComparisonResult,
        paymentMethod: ClosingPaymentMethod = ClosingPaymentMethod.CASHIERS_CHECK,
        hasLienholder: Boolean = false,
        lienPayoffUsd: Long = 0L,
        completedSignatureIds: Set<String> = emptySet(),
        signatureTimestamps: Map<String, String> = emptyMap(),
        coSignerApproval: CoSignerApprovalRecord = CoSignerApprovalRecord(),
        notaryWitnessRecord: NotaryWitnessRecord = NotaryWitnessRecord(),
        nowMillis: Long = System.currentTimeMillis()
    ): StateBillOfSaleDocument {
        val stamp = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(nowMillis))
        val docId = "BOS-${comparison.originRule.stateCode}-${comparison.destinationRule.stateCode}-${nowMillis % 100000}"
        val effectiveBrand = if (!comparison.odometerEvaluation.disclosureRequired && odometerMiles <= 0L) {
            OdometerBrandStatus.EXEMPT
        } else {
            odometerBrand
        }
        val resolvedSellerName = sellerName.ifBlank { "Seller (Print Legal Name)" }
        val resolvedBuyerName = buyerName.ifBlank { "Buyer (Print Legal Name)" }

        val sellerESig = signatureTimestamps[KEY_SELLER_ESIGN]?.trim()?.takeIf { it.isNotEmpty() }
        val sellerSignedAt = signatureTimestamps["sig_seller_assignment"]
            ?: signatureTimestamps["sig_bill_of_sale"]
            ?: signatureTimestamps["sig_odometer_disclosure"]
        val sellerVerified = sellerESig != null ||
            completedSignatureIds.contains("sig_seller_assignment") ||
            completedSignatureIds.contains("sig_bill_of_sale")

        val buyerESig = signatureTimestamps[KEY_BUYER_ESIGN]?.trim()?.takeIf { it.isNotEmpty() }
        val buyerSignedAt = signatureTimestamps["sig_buyer_acceptance"]
            ?: signatureTimestamps["sig_bill_of_sale"]
            ?: signatureTimestamps["sig_odometer_disclosure"]
        val buyerVerified = buyerESig != null ||
            completedSignatureIds.contains("sig_buyer_acceptance") ||
            completedSignatureIds.contains("sig_bill_of_sale")

        return StateBillOfSaleDocument(
            documentId = docId,
            roomCode = roomCode.ifBlank { "WIZARD-DRAFT" },
            generatedAtFormatted = stamp,
            comparison = comparison,
            vehicleTitle = vehicleTitle.ifBlank { "Private-Party Motor Vehicle" },
            vin = vin.ifBlank { "Verify 17-Char VIN Prior to Signing" },
            salePriceUsd = comparison.salePriceUsd,
            odometerMiles = odometerMiles.coerceAtLeast(0L),
            odometerBrand = effectiveBrand,
            odometerEvaluation = comparison.odometerEvaluation,
            buyerName = resolvedBuyerName,
            sellerName = resolvedSellerName,
            paymentMethod = paymentMethod,
            hasLienholder = hasLienholder,
            lienPayoffUsd = lienPayoffUsd.coerceAtLeast(0L),
            sellerSignature = PartySignatureStamp(
                partyRole = "Seller (Transferor)",
                legalName = resolvedSellerName,
                typedESignature = sellerESig,
                signedAt = sellerSignedAt,
                isVerified = sellerVerified
            ),
            buyerSignature = PartySignatureStamp(
                partyRole = "Buyer (Transferee)",
                legalName = resolvedBuyerName,
                typedESignature = buyerESig,
                signedAt = buyerSignedAt,
                isVerified = buyerVerified
            ),
            coSignerApproval = coSignerApproval,
            notaryWitnessRecord = notaryWitnessRecord
        )
    }

    fun suggestedFileName(doc: StateBillOfSaleDocument): String {
        val clean = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "Vehicle" }
        return "${clean}_${doc.comparison.destinationRule.stateCode}_Bill_Of_Sale_Odometer.pdf"
    }

    fun createPdfFile(context: Context, doc: StateBillOfSaleDocument): File {
        val dir = File(context.cacheDir, "dmv_packets").apply { mkdirs() }
        val safeId = doc.documentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "$safeId.pdf")
        FileOutputStream(file).use { out -> writePdfToStream(doc, out, context) }
        return file
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: StateBillOfSaleDocument): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out -> writePdfToStream(doc, out, context) }
        }

    fun sharePdf(context: Context, doc: StateBillOfSaleDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${doc.comparison.destinationRule.stateCode} Bill of Sale & Odometer — ${doc.vehicleTitle}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Auto-Filled Bill of Sale PDF"))
        }.onFailure {
            Toast.makeText(context, "Unable to share Bill of Sale PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: StateBillOfSaleDocument) {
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
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writePdfToStream(doc, out, context)
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.localizedMessage ?: "Failed to render Bill of Sale PDF")
                }
            }
        }
        printManager.print("${doc.comparison.destinationRule.stateCode}_Bill_Of_Sale_${doc.documentId}", adapter, null)
    }

    fun writePdfToStream(doc: StateBillOfSaleDocument, output: OutputStream, context: Context? = null) {
        val rendered = runCatching {
            val pdf = PdfDocument()
            drawPage1BillOfSaleAndOdometer(pdf, doc, context)
            drawPage2TermsSignaturesAndNotary(pdf, doc)
            pdf.writeTo(output)
            pdf.close()
        }
        if (rendered.isFailure) {
            writeFallbackPdf14(doc, output)
        }
    }

    private fun drawPage1BillOfSaleAndOdometer(
        pdf: PdfDocument,
        doc: StateBillOfSaleDocument,
        context: Context?
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val c = page.canvas
        val nf = NumberFormat.getNumberInstance(Locale.US)

        val primaryPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 10.5f; isAntiAlias = true }
        val boldPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 10.5f; isFakeBoldText = true; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 8.8f; isAntiAlias = true }
        val labelPaint = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true }
        val borderPaint = Paint().apply { color = BrandPdfPalette.STROKE_SLATE; style = Paint.Style.STROKE; strokeWidth = 1f }
        val boxBgPaint = Paint().apply { color = BrandPdfPalette.SURFACE_LIGHT; style = Paint.Style.FILL }

        // Header Banner
        BrandPdfPalette.drawHeaderAccentStripe(c, PAGE_WIDTH.toFloat(), 80f)
        BrandPdfPalette.drawBrandCrestBadge(c, context, MARGIN_RIGHT, 14f, 50f)
        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 16f; isFakeBoldText = true; isAntiAlias = true }
        val subPaint = Paint().apply { color = BrandPdfPalette.HEADER_SUB_MINT; textSize = 9.8f; isAntiAlias = true }
        c.drawText("${doc.comparison.destinationRule.stateCode} MOTOR VEHICLE BILL OF SALE", MARGIN_LEFT, 30f, titlePaint)
        c.drawText("& FEDERAL ODOMETER DISCLOSURE (49 U.S.C. § 32705)", MARGIN_LEFT, 46f, subPaint)
        c.drawText("Form Ref: ${doc.officialFormRef} · Room ${doc.roomCode} · ${doc.generatedAtFormatted}", MARGIN_LEFT, 64f, subPaint)

        var y = 98f
        c.drawText("STATUTORY AUTHORITY: ${doc.dmvAgencyName} (${doc.statutoryCitation})", MARGIN_LEFT, y, labelPaint)
        y += 12f

        // 1. Parties, Price, VIN & Lien Warranty Box
        val vehicleBoxHeight = 148f
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + vehicleBoxHeight, boxBgPaint)
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + vehicleBoxHeight, borderPaint)
        var vy = y + 17f
        c.drawText("1. PARTIES, VEHICLE IDENTIFICATION & CONSIDERATION", MARGIN_LEFT + 10f, vy, labelPaint)
        vy += 17f
        c.drawText("Seller (Transferor):", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText(doc.sellerName.take(30), MARGIN_LEFT + 130f, vy, primaryPaint)
        c.drawText("Buyer (Transferee):", 315f, vy, boldPaint)
        c.drawText(doc.buyerName.take(28), 425f, vy, primaryPaint)
        vy += 17f
        c.drawText("Vehicle Year/Make/Model:", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText(doc.vehicleTitle.take(54), MARGIN_LEFT + 155f, vy, primaryPaint)
        vy += 17f
        c.drawText("17-Character VIN:", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText(doc.vin, MARGIN_LEFT + 130f, vy, boldPaint)
        c.drawText("Route:", 350f, vy, boldPaint)
        c.drawText("${doc.comparison.originRule.stateCode} -> ${doc.comparison.destinationRule.stateCode}", 395f, vy, primaryPaint)
        vy += 17f
        c.drawText("Agreed Purchase Price:", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText("$${nf.format(doc.salePriceUsd)} USD", MARGIN_LEFT + 155f, vy, boldPaint)
        c.drawText("Payment Rail:", 315f, vy, boldPaint)
        c.drawText(doc.paymentMethod.label, 395f, vy, primaryPaint)
        vy += 17f
        val lienText = if (doc.hasLienholder) {
            "Active Lien Payoff: $${nf.format(doc.lienPayoffUsd)} (Seller guarantees clear lien release)"
        } else {
            "Free & Clear Title: Seller warrants vehicle is free of all liens & encumbrances"
        }
        c.drawText("Title / Lien Warranty:", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText(lienText.take(66), MARGIN_LEFT + 130f, vy, primaryPaint)
        vy += 17f
        c.drawText("Co-Signer / Guarantor:", MARGIN_LEFT + 10f, vy, boldPaint)
        c.drawText(doc.coSignerApproval.summaryLabel().take(66), MARGIN_LEFT + 145f, vy, primaryPaint)
        y += vehicleBoxHeight + 14f

        // 2. Federal Odometer Disclosure Statement Box with Visual Checkboxes
        val odoBoxHeight = 256f
        val odoTint = Paint().apply {
            color = if (doc.odometerBrand == OdometerBrandStatus.NOT_ACTUAL) BrandPdfPalette.AMBER_BG else BrandPdfPalette.EMERALD_TINT_BG
            style = Paint.Style.FILL
        }
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 26f, odoTint)
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + odoBoxHeight, borderPaint)
        c.drawText(
            "2. FEDERAL & STATE ODOMETER DISCLOSURE STATEMENT (${doc.odometerEvaluation.citation})",
            MARGIN_LEFT + 10f,
            y + 17f,
            labelPaint
        )

        var oy = y + 44f
        val readingLabel = if (doc.odometerBrand == OdometerBrandStatus.EXEMPT || !doc.odometerEvaluation.disclosureRequired) {
            "${nf.format(doc.odometerMiles)} miles (EXEMPT UNDER 49 CFR § 580.17)"
        } else {
            "${nf.format(doc.odometerMiles)} miles (no tenths)"
        }
        c.drawText("Odometer Reading at Transfer:", MARGIN_LEFT + 10f, oy, boldPaint)
        c.drawText(readingLabel, MARGIN_LEFT + 190f, oy, boldPaint)
        oy += 16f
        c.drawText("20-Year Exemption Check:", MARGIN_LEFT + 10f, oy, boldPaint)
        c.drawText(doc.odometerEvaluation.summary.take(72), MARGIN_LEFT + 155f, oy, mutedPaint)
        oy += 18f

        // Render all 4 statutory odometer brand checkboxes
        c.drawText("Odometer Certification (Check Applicable Box):", MARGIN_LEFT + 10f, oy, labelPaint)
        oy += 14f
        OdometerBrandStatus.entries.forEach { brand ->
            val checked = doc.odometerBrand == brand
            drawCheckbox(c, MARGIN_LEFT + 12f, oy - 10f, 11f, checked, borderPaint)
            val optionText = when (brand) {
                OdometerBrandStatus.ACTUAL -> "Actual Mileage — reading reflects true mileage of vehicle"
                OdometerBrandStatus.EXCEEDS_LIMITS -> "Exceeds Mechanical Limits — reading is in excess of mechanical limits"
                OdometerBrandStatus.NOT_ACTUAL -> "Not Actual Mileage — WARNING: ODOMETER DISCREPANCY"
                OdometerBrandStatus.EXEMPT -> "Exempt (49 CFR § 580.17) — vehicle is 20 model years old or older"
            }
            c.drawText(optionText, MARGIN_LEFT + 30f, oy - 1f, if (checked) boldPaint else primaryPaint)
            oy += 18f
        }
        oy += 6f
        wrapLines(doc.odometerBrand.certificationText, primaryPaint, CONTENT_WIDTH - 24f).take(3).forEach { line ->
            c.drawText(line, MARGIN_LEFT + 10f, oy, primaryPaint)
            oy += 13f
        }
        oy += 6f
        c.drawText(
            "Federal Law Note: Failure to complete or providing a false statement may result in fines and/or imprisonment.",
            MARGIN_LEFT + 10f,
            oy,
            mutedPaint
        )
        y += odoBoxHeight + 16f

        // 3. Bill of Sale & Odometer Dual Signature Blocks (E-Sign + Wet-Ink Fallback)
        c.drawText("3. BILL OF SALE & ODOMETER ACKNOWLEDGMENT SIGNATURES (E-SIGN + WET-INK FALLBACK)", MARGIN_LEFT, y, labelPaint)
        y += 12f
        drawDualSignatureBox(c, doc.sellerSignature, MARGIN_LEFT, y, 256f, boldPaint, primaryPaint, mutedPaint, borderPaint)
        drawDualSignatureBox(c, doc.buyerSignature, 311f, y, 256f, boldPaint, primaryPaint, mutedPaint, borderPaint)

        c.drawText("Document ID ${doc.documentId} · Page 1 of 2", MARGIN_LEFT, PAGE_HEIGHT - 22f, mutedPaint)
        pdf.finishPage(page)
    }

    private fun drawPage2TermsSignaturesAndNotary(
        pdf: PdfDocument,
        doc: StateBillOfSaleDocument
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page = pdf.startPage(pageInfo)
        val c = page.canvas
        val nf = NumberFormat.getNumberInstance(Locale.US)

        val primaryPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 10.5f; isAntiAlias = true }
        val boldPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 10.5f; isFakeBoldText = true; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = BrandPdfPalette.INK_MUTED; textSize = 9f; isAntiAlias = true }
        val labelPaint = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true }
        val borderPaint = Paint().apply { color = BrandPdfPalette.STROKE_SLATE; style = Paint.Style.STROKE; strokeWidth = 1f }

        BrandPdfPalette.drawHeaderAccentStripe(c, PAGE_WIDTH.toFloat(), 58f)
        val titlePaint = Paint().apply { color = Color.WHITE; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
        val subPaint = Paint().apply { color = BrandPdfPalette.HEADER_SUB_MINT; textSize = 9.5f; isAntiAlias = true }
        c.drawText("TERMS, TAX FILING WINDOW, SIGNATURES & NOTARIAL JURAT", MARGIN_LEFT, 26f, titlePaint)
        c.drawText("${doc.vehicleTitle} · VIN: ${doc.vin} · ${doc.documentId}", MARGIN_LEFT, 44f, subPaint)

        var y = 80f
        c.drawText("4. AS-IS SALE & STATUTORY TRANSFER TERMS", MARGIN_LEFT, y, labelPaint)
        y += 16f
        val terms = listOf(
            "A. Consideration & Receipt: Seller acknowledges receipt of $${nf.format(doc.salePriceUsd)} USD via ${doc.paymentMethod.label} from Buyer for transfer of the motor vehicle described on Page 1.",
            "B. As-Is Condition: Except as expressly stated in a written dealer/service contract, this private-party vehicle is sold AS-IS, WHERE-IS with no implied warranties of merchantability or fitness.",
            "C. Transfer Window (${doc.comparison.destinationRule.stateCode}): Buyer must file title application (${doc.comparison.destinationProfile.titleApplicationFormId}) within ${doc.buyerTransferDeadlineDays} days to avoid late penalties (${doc.comparison.destinationProfile.latePenaltySummary}).",
            "D. Estimated Destination Taxes & Fees: $${nf.format(doc.comparison.estimatedDestClosingFeesUsd)} estimated total closing taxes & base DMV fees upon registration in ${doc.comparison.destinationRule.stateCode}."
        )
        terms.forEach { para ->
            wrapLines(para, primaryPaint, CONTENT_WIDTH).forEach { line ->
                c.drawText(line, MARGIN_LEFT, y, primaryPaint)
                y += 14f
            }
            y += 5f
        }

        if (doc.coSignerApproval.required) {
            y += 4f
            val esignBg = Paint().apply {
                color = if (doc.coSignerApproval.status == ElectronicApprovalStatus.APPROVED) {
                    BrandPdfPalette.EMERALD_TINT_BG
                } else {
                    BrandPdfPalette.SURFACE_LIGHT
                }
                style = Paint.Style.FILL
            }
            c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 84f, esignBg)
            c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 84f, borderPaint)
            c.drawText("5. CO-SIGNER / GUARANTOR ESIGN AUTHORIZATION & WET-INK FALLBACK", MARGIN_LEFT + 10f, y + 17f, labelPaint)
            c.drawText(
                "Party: ${doc.coSignerApproval.fullName.ifBlank { "Pending Name" }} (${doc.coSignerApproval.role.label}) · Status: ${doc.coSignerApproval.status.label}",
                MARGIN_LEFT + 10f, y + 34f, primaryPaint
            )
            c.drawText(
                "ESIGN Signature: ${doc.coSignerApproval.typedSignature.ifBlank { "Pending" }} · Code: ${doc.coSignerApproval.approvalCode ?: "N/A"} · ${doc.coSignerApproval.approvedAtFormatted ?: "Awaiting"}",
                MARGIN_LEFT + 10f, y + 50f, boldPaint
            )
            c.drawText(
                "Wet-Ink Backup (if required by DMV/Lender): ______________________________   Date: ____________",
                MARGIN_LEFT + 10f, y + 71f, mutedPaint
            )
            y += 96f
        }

        y += 8f
        val notaryHeight = if (doc.comparison.requiresNotaryBlockInBinder || doc.notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED) 186f else 108f
        c.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + notaryHeight, borderPaint)
        c.drawText("6. NOTARY PUBLIC JURAT / WITNESS ATTESTATION", MARGIN_LEFT + 10f, y + 18f, labelPaint)
        var ny = y + 36f
        c.drawText(
            "Execution Mode: ${doc.notaryWitnessRecord.mode.label} · Origin ${doc.comparison.originRule.stateCode} / Dest ${doc.comparison.destinationRule.stateCode}",
            MARGIN_LEFT + 10f, ny, boldPaint
        )
        ny += 18f
        if (doc.comparison.requiresNotaryBlockInBinder || doc.notaryWitnessRecord.mode != NotaryExecutionMode.NOT_REQUIRED) {
            c.drawText(
                "Subscribed and sworn before me this ____ day of ____________, 20____ in ________________ County, State of ______.",
                MARGIN_LEFT + 10f, ny, primaryPaint
            )
            ny += 24f
            c.drawText(
                "Notary Name: ${doc.notaryWitnessRecord.notaryName.ifBlank { "___________________________" }}   Exp: ${doc.notaryWitnessRecord.commissionExpiry.ifBlank { "________" }}",
                MARGIN_LEFT + 10f, ny, primaryPaint
            )
            ny += 24f
            c.drawText("Notary Signature: _____________________________________    [OFFICIAL SEAL]", MARGIN_LEFT + 10f, ny, boldPaint)
            ny += 24f
            c.drawText(
                "Witnesses (if statutory alternative): 1) ${doc.notaryWitnessRecord.witness1Name.ifBlank { "___________________" }}  2) ${doc.notaryWitnessRecord.witness2Name.ifBlank { "___________________" }}",
                MARGIN_LEFT + 10f, ny, mutedPaint
            )
        } else {
            c.drawText(
                "Standard private-party transfer between ${doc.comparison.originRule.stateCode} and ${doc.comparison.destinationRule.stateCode} does not require notarization.",
                MARGIN_LEFT + 10f, ny, primaryPaint
            )
            ny += 18f
            c.drawText("Both parties retain identical ESIGN-verified or wet-ink closing packet copies for DMV filing.", MARGIN_LEFT + 10f, ny, mutedPaint)
        }

        c.drawText("Document ID ${doc.documentId} · Page 2 of 2", MARGIN_LEFT, PAGE_HEIGHT - 22f, mutedPaint)
        pdf.finishPage(page)
    }

    private fun drawCheckbox(
        c: Canvas,
        x: Float,
        y: Float,
        size: Float,
        checked: Boolean,
        borderPaint: Paint
    ) {
        if (checked) {
            val fillPaint = Paint().apply { color = BrandPdfPalette.EMERALD_PRIMARY; style = Paint.Style.FILL }
            c.drawRect(x, y, x + size, y + size, fillPaint)
            val checkPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                isAntiAlias = true
            }
            val path = Path().apply {
                moveTo(x + size * 0.22f, y + size * 0.55f)
                lineTo(x + size * 0.44f, y + size * 0.78f)
                lineTo(x + size * 0.82f, y + size * 0.25f)
            }
            c.drawPath(path, checkPaint)
        } else {
            c.drawRect(x, y, x + size, y + size, borderPaint)
        }
    }

    private fun drawDualSignatureBox(
        c: Canvas,
        stamp: PartySignatureStamp,
        x: Float,
        y: Float,
        width: Float,
        boldPaint: Paint,
        primaryPaint: Paint,
        mutedPaint: Paint,
        borderPaint: Paint
    ) {
        val boxHeight = 148f
        c.drawRect(x, y, x + width, y + boxHeight, borderPaint)
        c.drawText(stamp.partyRole, x + 8f, y + 16f, boldPaint)
        c.drawText("Legal Name: ${stamp.legalName.take(26)}", x + 8f, y + 30f, mutedPaint)

        // Top sub-box: Captured ESIGN or pending prompt
        val esignTop = y + 38f
        val esignHeight = 52f
        val esignBg = Paint().apply {
            color = if (stamp.hasESignature || stamp.isVerified) BrandPdfPalette.EMERALD_TINT_BG else BrandPdfPalette.SURFACE_LIGHT
            style = Paint.Style.FILL
        }
        c.drawRect(x + 8f, esignTop, x + width - 8f, esignTop + esignHeight, esignBg)
        c.drawRect(x + 8f, esignTop, x + width - 8f, esignTop + esignHeight, borderPaint)

        if (stamp.hasESignature) {
            val esignLabelPaint = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 8.2f; isFakeBoldText = true; isAntiAlias = true }
            val sigInkPaint = Paint().apply { color = BrandPdfPalette.INK_PRIMARY; textSize = 11.5f; isFakeBoldText = true; textSkewX = -0.2f; isAntiAlias = true }
            c.drawText("CAPTURED E-SIGNATURE (ESIGN/UETA)", x + 14f, esignTop + 13f, esignLabelPaint)
            c.drawText(stamp.typedESignature.orEmpty().take(26), x + 14f, esignTop + 31f, sigInkPaint)
            c.drawText("Signed: ${stamp.signedAt ?: "Verified in Closing Room"}", x + 14f, esignTop + 44f, mutedPaint)
        } else if (stamp.isVerified) {
            val esignLabelPaint = Paint().apply { color = BrandPdfPalette.EMERALD_DARK; textSize = 8.5f; isFakeBoldText = true; isAntiAlias = true }
            c.drawText("SESSION SIGNATURE CONFIRMED", x + 14f, esignTop + 16f, esignLabelPaint)
            c.drawText("Timestamp: ${stamp.signedAt ?: "Confirmed"}", x + 14f, esignTop + 33f, primaryPaint)
            c.drawText("Sign wet-ink line below if DMV requires", x + 14f, esignTop + 45f, mutedPaint)
        } else {
            c.drawText("No E-Signature Captured", x + 14f, esignTop + 20f, mutedPaint)
            c.drawText("Complete wet-ink signature line below", x + 14f, esignTop + 35f, primaryPaint)
        }

        // Bottom sub-section: Wet-ink fallback line
        val wetY = esignTop + esignHeight + 30f
        c.drawLine(x + 8f, wetY, x + width - 8f, wetY, borderPaint)
        c.drawText("Wet-Ink Fallback Signature (DMV / Notary)     Date: ________", x + 8f, wetY + 13f, mutedPaint)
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

    fun writeFallbackPdf14(doc: StateBillOfSaleDocument, output: OutputStream) {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        fun brandBox(brand: OdometerBrandStatus, label: String): String =
            "${if (doc.odometerBrand == brand) "[X]" else "[ ]"} $label"

        val sellerESignLine = if (doc.sellerSignature.hasESignature) {
            "Seller E-Signature: ${doc.sellerSignature.typedESignature} (${doc.sellerSignature.signedAt ?: "Verified"}) | Wet-Ink Fallback: ____________"
        } else {
            "Seller Signature: Wet-Ink Line ________________________ (${if (doc.sellerSignature.isVerified) "Confirmed" else "Pending"})"
        }
        val buyerESignLine = if (doc.buyerSignature.hasESignature) {
            "Buyer E-Signature: ${doc.buyerSignature.typedESignature} (${doc.buyerSignature.signedAt ?: "Verified"}) | Wet-Ink Fallback: ____________"
        } else {
            "Buyer Signature: Wet-Ink Line ________________________ (${if (doc.buyerSignature.isVerified) "Confirmed" else "Pending"})"
        }

        val lines = listOf(
            "${doc.comparison.destinationRule.stateCode} MOTOR VEHICLE BILL OF SALE & ODOMETER DISCLOSURE",
            "Form Reference: ${doc.officialFormRef} (${doc.statutoryCitation})",
            "Document ID: ${doc.documentId} | Room: ${doc.roomCode} | Date: ${doc.generatedAtFormatted}",
            "Seller: ${doc.sellerName} | Buyer: ${doc.buyerName}",
            "Vehicle: ${doc.vehicleTitle} | VIN: ${doc.vin}",
            "Route: ${doc.comparison.originRule.stateCode} -> ${doc.comparison.destinationRule.stateCode}",
            "Sale Price: $${nf.format(doc.salePriceUsd)} USD | Payment: ${doc.paymentMethod.label}",
            "Lien Warranty: ${if (doc.hasLienholder) "Lien Payoff $${nf.format(doc.lienPayoffUsd)}" else "Free & Clear"}",
            "FEDERAL ODOMETER DISCLOSURE (49 U.S.C. 32705 / 49 CFR 580.17):",
            "Reading: ${nf.format(doc.odometerMiles)} miles | Status: ${doc.odometerBrand.label}",
            brandBox(OdometerBrandStatus.ACTUAL, "Actual Mileage"),
            brandBox(OdometerBrandStatus.EXCEEDS_LIMITS, "Exceeds Mechanical Limits"),
            brandBox(OdometerBrandStatus.NOT_ACTUAL, "Not Actual Mileage (Warning)"),
            brandBox(OdometerBrandStatus.EXEMPT, "Exempt (20+ Model Years / 49 CFR 580.17)"),
            "Model Year Rule: ${doc.odometerEvaluation.summary}",
            sellerESignLine,
            buyerESignLine,
            "Co-Signer: ${doc.coSignerApproval.summaryLabel()} | ESIGN: ${doc.coSignerApproval.typedSignature.ifBlank { "N/A" }}",
            "Notary / Witness: ${doc.notaryWitnessRecord.summaryLabel()} (Mandatory Block: ${if (doc.comparison.requiresNotaryBlockInBinder) "YES" else "NO"})",
            "Filing Deadline (${doc.comparison.destinationRule.stateCode}): ${doc.buyerTransferDeadlineDays} days | Est. Fees: $${nf.format(doc.comparison.estimatedDestClosingFeesUsd)}",
            "AS-IS CLAUSE: Private-party sale AS-IS WHERE-IS; no implied warranties."
        )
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
