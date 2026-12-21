package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.ClosingDocumentVault
import com.example.data.model.ClosingPaymentMethod
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.NotaryWitnessRecord
import com.example.data.model.PaymentMilestoneItem
import com.example.data.model.SignatureRequirementItem
import com.example.data.model.StateRuleComparisonResult
import com.example.data.model.VerificationDocumentAttachment
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ClosingAuditTrailDocument(
    val auditId: String,
    val generatedAtFormatted: String,
    val integritySealSha256: String,
    val vehicleTitle: String,
    val vin: String,
    val buyerName: String,
    val sellerName: String,
    val salePriceUsd: Long,
    val comparison: StateRuleComparisonResult,
    val verificationAttachments: List<VerificationDocumentAttachment>,
    val signatureItems: List<SignatureRequirementItem>,
    val completedSignatureIds: Set<String>,
    val signatureTimestamps: Map<String, String>,
    val coSignerApproval: CoSignerApprovalRecord,
    val notaryWitnessRecord: NotaryWitnessRecord,
    val paymentMethod: ClosingPaymentMethod,
    val paymentMilestones: List<PaymentMilestoneItem>,
    val completedPaymentIds: Set<String>,
    val paymentTimestamps: Map<String, String>,
    val completedChecklistCount: Int,
    val totalChecklistCount: Int
)

/**
 * Generates a tamper-evident Secure Audit Trail PDF capturing all uploaded IDs,
 * proof of residence attachments, required signatures, co-signer ESIGN approvals,
 * notary witness checks, payment confirmations, timestamps, and an overall SHA-256 seal.
 */
object ClosingAuditTrailPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 28f
    private const val MARGIN_RIGHT = 567f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT

    fun buildDocument(
        binderDoc: UnifiedClosingBinderDocument,
        signatureTimestamps: Map<String, String> = emptyMap(),
        paymentTimestamps: Map<String, String> = emptyMap()
    ): ClosingAuditTrailDocument {
        val now = System.currentTimeMillis()
        val generatedAt = SimpleDateFormat("MMM d, yyyy · h:mm:ss a", Locale.US).format(Date(now))
        val auditId = "AUDIT-${binderDoc.comparison.originRule.stateCode}-${binderDoc.comparison.destinationRule.stateCode}-${now % 100000}"
        val canonicalPayload = buildCanonicalSealPayload(
            auditId = auditId,
            binderDoc = binderDoc,
            signatureTimestamps = signatureTimestamps,
            paymentTimestamps = paymentTimestamps
        )
        val integritySeal = ClosingDocumentVault.sha256Hex(canonicalPayload.toByteArray(Charsets.UTF_8)).take(24)

        return ClosingAuditTrailDocument(
            auditId = auditId,
            generatedAtFormatted = generatedAt,
            integritySealSha256 = integritySeal,
            vehicleTitle = binderDoc.vehicleTitle,
            vin = binderDoc.vin,
            buyerName = binderDoc.buyerName,
            sellerName = binderDoc.sellerName,
            salePriceUsd = binderDoc.salePriceUsd,
            comparison = binderDoc.comparison,
            verificationAttachments = binderDoc.verificationAttachments,
            signatureItems = binderDoc.signatureItems,
            completedSignatureIds = binderDoc.completedSignatureIds,
            signatureTimestamps = signatureTimestamps,
            coSignerApproval = binderDoc.coSignerApproval,
            notaryWitnessRecord = binderDoc.notaryWitnessRecord,
            paymentMethod = binderDoc.paymentMethod,
            paymentMilestones = binderDoc.paymentMilestones,
            completedPaymentIds = binderDoc.completedPaymentIds,
            paymentTimestamps = paymentTimestamps,
            completedChecklistCount = binderDoc.verifiedCount,
            totalChecklistCount = binderDoc.totalCount
        )
    }

    internal fun buildCanonicalSealPayload(
        auditId: String,
        binderDoc: UnifiedClosingBinderDocument,
        signatureTimestamps: Map<String, String>,
        paymentTimestamps: Map<String, String>
    ): String = buildString {
        append(auditId).append('|')
        append(binderDoc.vin).append('|')
        append(binderDoc.comparison.originRule.stateCode).append("->").append(binderDoc.comparison.destinationRule.stateCode).append('|')
        binderDoc.verificationAttachments.sortedBy { it.id }.forEach { att ->
            append("DOC:").append(att.party.name).append(':').append(att.docType.name)
                .append(':').append(att.sha256Prefix).append(':').append(att.status.name).append('|')
        }
        binderDoc.signatureItems.sortedBy { it.id }.forEach { sig ->
            val signed = binderDoc.completedSignatureIds.contains(sig.id)
            append("SIG:").append(sig.id).append(':').append(signed)
                .append(':').append(signatureTimestamps[sig.id].orEmpty()).append('|')
        }
        val cs = binderDoc.coSignerApproval
        if (cs.required) {
            append("CS:").append(cs.role.name).append(':').append(cs.status.name)
                .append(':').append(cs.approvalCode.orEmpty()).append(':').append(cs.approvedAtFormatted.orEmpty()).append('|')
        }
        append("NOTARY:").append(binderDoc.notaryWitnessRecord.mode.name)
            .append(':').append(binderDoc.notaryWitnessRecord.confirmedNotPreSigned).append('|')
        binderDoc.paymentMilestones.sortedBy { it.id }.forEach { pm ->
            val paid = binderDoc.completedPaymentIds.contains(pm.id)
            append("PAY:").append(pm.id).append(':').append(paid)
                .append(':').append(paymentTimestamps[pm.id].orEmpty()).append('|')
        }
    }

    fun suggestedFileName(doc: ClosingAuditTrailDocument): String {
        val clean = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "Vehicle" }
        return "${clean}_${doc.comparison.originRule.stateCode}_to_${doc.comparison.destinationRule.stateCode}_Audit_Trail.pdf"
    }

    fun createPdfFile(context: Context, doc: ClosingAuditTrailDocument): File {
        val dir = File(context.cacheDir, "dmv_packets").apply { mkdirs() }
        val safeId = doc.auditId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "$safeId.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(doc, out)
        }
        return file
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: ClosingAuditTrailDocument): Result<Unit> =
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out -> writePdfToStream(doc, out) }
        }

    fun sharePdf(context: Context, doc: ClosingAuditTrailDocument) {
        runCatching {
            val file = createPdfFile(context, doc)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${doc.vehicleTitle} — Secure Closing Audit Trail")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is the Secure Audit Trail PDF (${doc.auditId}) with SHA-256 seal ${doc.integritySealSha256}, uploaded ID/residence digests, signatures, and timestamps."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Share Secure Audit Trail PDF").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            Toast.makeText(context, "Could not share Audit Trail PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun writePdfToStream(doc: ClosingAuditTrailDocument, outputStream: OutputStream) {
        val nativeResult = runCatching {
            val buffer = java.io.ByteArrayOutputStream()
            renderWithAndroidPdfDocument(doc, buffer)
            val bytes = buffer.toByteArray()
            if (bytes.size < 100) error("Empty PDF output")
            outputStream.write(bytes)
            outputStream.flush()
        }
        if (nativeResult.isFailure) {
            writeFallbackPdf14(doc, outputStream)
        }
    }

    private fun renderWithAndroidPdfDocument(doc: ClosingAuditTrailDocument, outputStream: OutputStream) {

        val nf = NumberFormat.getNumberInstance(Locale.US)
        val slateDark = Color.parseColor("#121E2E")
        val emerald = Color.parseColor("#059669")
        val emeraldLight = Color.parseColor("#ECFDF5")
        val amberLight = Color.parseColor("#FEF3C7")
        val amberInk = Color.parseColor("#92400E")
        val bodyInk = Color.parseColor("#334155")
        val mutedInk = Color.parseColor("#64748B")
        val borderColor = Color.parseColor("#CBD5E1")

        val headerBg = Paint().apply { color = slateDark }
        val emeraldBg = Paint().apply { color = emeraldLight }
        val emeraldStroke = Paint().apply { color = emerald; style = Paint.Style.STROKE; strokeWidth = 1f }
        val amberBg = Paint().apply { color = amberLight }
        val amberStroke = Paint().apply { color = Color.parseColor("#F59E0B"); style = Paint.Style.STROKE; strokeWidth = 1f }
        val boxStroke = Paint().apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f; isFakeBoldText = true }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); textSize = 8.8f }
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateDark; textSize = 10.5f; isFakeBoldText = true }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateDark; textSize = 8.6f; isFakeBoldText = true }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyInk; textSize = 8.1f }
        val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; textSize = 7.7f; isFakeBoldText = true }
        val amberText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amberInk; textSize = 8.1f; isFakeBoldText = true }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 7.2f }

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var c = page.canvas
        var y = 0f

        fun drawFooter() {
            c.drawLine(MARGIN_LEFT, PAGE_HEIGHT - 34f, MARGIN_RIGHT, PAGE_HEIGHT - 34f, boxStroke)
            c.drawText("Ref: ${doc.auditId}   |   SHA-256 Seal: ${doc.integritySealSha256}", MARGIN_LEFT, PAGE_HEIGHT - 20f, footerPaint)
            c.drawText("Page $pageNum", MARGIN_RIGHT - 34f, PAGE_HEIGHT - 20f, footerPaint)
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 46f) {
                drawFooter()
                pdf.finishPage(page)
                pageNum += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                c = page.canvas
                y = 32f
            }
        }

        // Executive Security Header
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, headerBg)
        c.drawText("SECURE CLOSING AUDIT TRAIL REPORT", MARGIN_LEFT, 31f, whiteTitle)
        c.drawText(
            "${doc.vehicleTitle.take(44)}   |   VIN: ${doc.vin}   |   ${doc.comparison.originRule.stateCode} → ${doc.comparison.destinationRule.stateCode}",
            MARGIN_LEFT, 48f, whiteSub
        )
        c.drawText(
            "Audit ID: ${doc.auditId}   |   Generated: ${doc.generatedAtFormatted}   |   SHA-256 Seal: ${doc.integritySealSha256}",
            MARGIN_LEFT, 65f, whiteSub
        )
        y = 102f

        // Parties & Summary Strip
        c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 40f, 7f, 7f, emeraldBg)
        c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 40f, 7f, 7f, emeraldStroke)
        c.drawText("Buyer: ${doc.buyerName}   |   Seller: ${doc.sellerName}   |   Price: \$${nf.format(doc.salePriceUsd)}", MARGIN_LEFT + 12f, y + 16f, bold)
        c.drawText(
            "IDs Attached: ${doc.verificationAttachments.size}   |   Signatures: ${doc.completedSignatureIds.size}/${doc.signatureItems.size}   |   Checklist: ${doc.completedChecklistCount}/${doc.totalChecklistCount}",
            MARGIN_LEFT + 12f, y + 31f, mono
        )
        y += 56f

        // Section 1: Uploaded ID & Proof of Residence Documents
        c.drawText("1. UPLOADED ID & PROOF OF RESIDENCE VAULT", MARGIN_LEFT, y, sectionTitle)
        y += 10f
        if (doc.verificationAttachments.isEmpty()) {
            ensureSpace(30f)
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 24f, 5f, 5f, amberBg)
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 24f, 5f, 5f, amberStroke)
            c.drawText("No identity or proof-of-residence files attached at export time.", MARGIN_LEFT + 10f, y + 15f, amberText)
            y += 36f
        } else {
            doc.verificationAttachments.forEach { att ->
                ensureSpace(38f)
                c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 32f, 5f, 5f, boxStroke)
                c.drawText("[${att.status.label.uppercase(Locale.US)}] ${att.party.label} — ${att.docType.label}", MARGIN_LEFT + 10f, y + 13f, bold)
                c.drawText("${att.fileName} (${att.formattedSize()}) · ${att.attachedAtFormatted}", MARGIN_LEFT + 10f, y + 25f, body)
                c.drawText("SHA-256: ${att.sha256Prefix}", MARGIN_RIGHT - 112f, y + 13f, mono)
                y += 37f
            }
            y += 6f
        }

        // Section 2: Required Signatures Log & Timestamps
        ensureSpace(28f)
        c.drawText("2. REQUIRED SIGNATURES LOG & TIMESTAMPS", MARGIN_LEFT, y, sectionTitle)
        y += 10f
        doc.signatureItems.forEach { sig ->
            ensureSpace(32f)
            val isSigned = doc.completedSignatureIds.contains(sig.id)
            val ts = doc.signatureTimestamps[sig.id] ?: if (isSigned) "Confirmed during session" else "Pending"
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 26f, 5f, 5f, if (isSigned) emeraldBg else boxStroke)
            c.drawText("${if (isSigned) "[SIGNED]" else "[PENDING]"} ${sig.title} (${sig.partyLabel})", MARGIN_LEFT + 10f, y + 11f, bold)
            c.drawText("Form: ${sig.formRef} · ${if (sig.requiresNotaryPresence) "Notary presence required" else "Standard wet-ink"} · Timestamp: $ts", MARGIN_LEFT + 10f, y + 22f, body)
            y += 31f
        }
        y += 6f

        // Section 3: Co-Signer / Guarantor Electronic Approval
        ensureSpace(58f)
        c.drawText("3. CO-SIGNER / GUARANTOR ELECTRONIC APPROVAL (ESIGN / UETA)", MARGIN_LEFT, y, sectionTitle)
        y += 10f
        val cs = doc.coSignerApproval
        if (!cs.required) {
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 24f, 5f, 5f, boxStroke)
            c.drawText("Co-signer / guarantor electronic approval was not required for this transaction.", MARGIN_LEFT + 10f, y + 15f, body)
            y += 36f
        } else {
            val isApproved = cs.status == ElectronicApprovalStatus.APPROVED
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 48f, 6f, 6f, if (isApproved) emeraldBg else amberBg)
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 48f, 6f, 6f, if (isApproved) emeraldStroke else amberStroke)
            c.drawText("Status: ${cs.status.label}   |   Role: ${cs.role.label}   |   Name: ${cs.fullName.ifBlank { "Unnamed" }}", MARGIN_LEFT + 10f, y + 15f, bold)
            c.drawText("Typed E-Sig: ${cs.typedSignature.ifBlank { "Pending" }}   |   ESIGN Consent: ${if (cs.consentElectronicRecord) "YES" else "NO"}   |   Financial Ack: ${if (cs.consentFinancialResponsibility) "YES" else "NO"}", MARGIN_LEFT + 10f, y + 28f, body)
            c.drawText("Approval Code: ${cs.approvalCode ?: "Pending"}   |   Timestamp: ${cs.approvedAtFormatted ?: "Pending"}", MARGIN_LEFT + 10f, y + 41f, mono)
            y += 60f
        }

        // Section 4: Notary / Witness Guardrail
        ensureSpace(50f)
        c.drawText("4. WITNESS & NOTARIZATION EXECUTION GUARDRAIL", MARGIN_LEFT, y, sectionTitle)
        y += 10f
        c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 36f, 5f, 5f, boxStroke)
        c.drawText("Mode: ${doc.notaryWitnessRecord.summaryLabel()}", MARGIN_LEFT + 10f, y + 14f, bold)
        c.drawText(
            "Commission Expiry: ${doc.notaryWitnessRecord.commissionExpiry.ifBlank { "N/A" }}   |   Not Pre-Signed Guardrail: ${if (doc.notaryWitnessRecord.confirmedNotPreSigned) "CONFIRMED" else "PENDING"}",
            MARGIN_LEFT + 10f, y + 27f, body
        )
        y += 48f

        // Section 5: Payment Milestones & Timestamps
        ensureSpace(28f)
        c.drawText("5. PAYMENT MILESTONES (${doc.paymentMethod.label.uppercase(Locale.US)})", MARGIN_LEFT, y, sectionTitle)
        y += 10f
        doc.paymentMilestones.forEach { pm ->
            ensureSpace(26f)
            val isPaid = doc.completedPaymentIds.contains(pm.id)
            val ts = doc.paymentTimestamps[pm.id] ?: if (isPaid) "Confirmed" else "Pending"
            c.drawRoundRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 21f, 4f, 4f, if (isPaid) emeraldBg else boxStroke)
            c.drawText(
                "${if (isPaid) "[PAID]" else "[OPEN]"} ${pm.title} — \$${nf.format(pm.amountUsd)}   |   $ts",
                MARGIN_LEFT + 10f, y + 14f, body
            )
            y += 25f
        }

        // Wrap-up notice
        ensureSpace(34f)
        y += 8f
        c.drawText(
            "Notice: This audit log summarizes on-device document SHA-256 digests and user-confirmed signing timestamps. Original files remain inside app-private storage.",
            MARGIN_LEFT, y, footerPaint
        )

        drawFooter()
        pdf.finishPage(page)
        try {
            pdf.writeTo(outputStream)
        } finally {
            runCatching { pdf.close() }
        }
    }

    private fun writeFallbackPdf14(doc: ClosingAuditTrailDocument, outputStream: OutputStream) {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").filter { it.code in 32..126 }
        val lines = buildList {
            add("SECURE CLOSING AUDIT TRAIL REPORT")
            add("Audit ID: ${doc.auditId} | Generated: ${doc.generatedAtFormatted}")
            add("SHA-256 Integrity Seal: ${doc.integritySealSha256}")
            add("Vehicle: ${doc.vehicleTitle} | VIN: ${doc.vin}")
            add("Transfer: ${doc.comparison.originRule.stateCode} -> ${doc.comparison.destinationRule.stateCode} | Price: \$${doc.salePriceUsd}")
            add("Buyer: ${doc.buyerName} | Seller: ${doc.sellerName}")
            add("UPLOADED IDS & PROOF OF RESIDENCE (${doc.verificationAttachments.size})")
            doc.verificationAttachments.forEach { add(" - ${it.summaryAuditLine()} @ ${it.attachedAtFormatted}") }
            add("SIGNATURES (${doc.completedSignatureIds.size}/${doc.signatureItems.size})")
            doc.signatureItems.forEach { sig ->
                val done = doc.completedSignatureIds.contains(sig.id)
                val ts = doc.signatureTimestamps[sig.id] ?: if (done) "Confirmed" else "Pending"
                add(" - [${if (done) "X" else " "}] ${sig.title} (${sig.partyLabel}) @ $ts")
            }
            add("CO-SIGNER: ${doc.coSignerApproval.summaryLabel()}")
            add("NOTARY: ${doc.notaryWitnessRecord.summaryLabel()} | Pre-Sign Confirmed: ${doc.notaryWitnessRecord.confirmedNotPreSigned}")
            add("PAYMENTS (${doc.paymentMethod.label})")
            doc.paymentMilestones.forEach { pm ->
                val done = doc.completedPaymentIds.contains(pm.id)
                val ts = doc.paymentTimestamps[pm.id] ?: if (done) "Confirmed" else "Pending"
                add(" - [${if (done) "X" else " "}] ${pm.title} \$${pm.amountUsd} @ $ts")
            }
        }
        val stream = buildString {
            append("BT\n/F1 9.5 Tf\n32 802 Td\n13 TL\n")
            lines.forEachIndexed { idx, line ->
                line.chunked(90).forEachIndexed { subIdx, part ->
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
