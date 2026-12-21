package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.DeliveryMethod
import com.example.data.model.InsuranceSummaryDocument
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsuranceQuoteCalculator
import java.io.File
import java.io.FileOutputStream

private val PdfPaperSurface = Color(0xFFFFFFFF)
private val PdfInkPrimary = Color(0xFF0F172A)
private val PdfInkSecondary = Color(0xFF475569)
private val PdfHairline = Color(0xFFCBD5E1)
private val PdfHeaderNavy = Color(0xFF121E2E)
private val PdfAccentRed = Color(0xFF059669)
private val PdfSealGreen = Color(0xFF047857)
private val PdfSealBg = Color(0xFFD1FAE5)

@Composable
fun PdfLikeInsuranceDocumentCard(
    document: InsuranceSummaryDocument,
    senderTimestamp: String? = null,
    onExpandPreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PdfPaperSurface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, PdfHairline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pdf_insurance_summary_document")
            .then(if (onExpandPreview != null) Modifier.clickable(onClick = onExpandPreview) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top official PDF banner strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PdfHeaderNavy)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BrandLogoBadge(
                                size = 24.dp,
                                cornerRadius = 6.dp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PdfAccentRed
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.pdf_insurance_doc_badge),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "LOCAL LEMON CAR",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = PdfSealBg,
                            border = BorderStroke(1.dp, PdfSealGreen.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = PdfSealGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = document.confirmationStatus.uppercase(),
                                    color = PdfSealGreen,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.pdf_insurance_doc_header),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "Certificate No: ${document.certificateCode}",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("pdf_insurance_certificate_code")
                    )
                }
            }

            // Document body styled like a formal insurance summary sheet
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Parties block
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, PdfHairline, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "INSURED BUYER",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PdfInkSecondary
                        )
                        Text(
                            text = document.buyerName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PdfInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "RELEASING SELLER",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PdfInkSecondary
                        )
                        Text(
                            text = document.sellerName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PdfInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Vehicle & Policy Table
                PdfDocumentRow("Vehicle Covered", document.vehicleSummary)
                if (!document.vin.isNullOrBlank()) {
                    PdfDocumentRow("VIN", document.vin, monospace = true)
                }
                HorizontalDivider(color = PdfHairline)
                PdfDocumentRow("Coverage Tier", "${document.durationLabel} · ${document.tierLabel}")
                PdfDocumentRow("Protection Limits", document.liabilityLimitLabel)
                PdfDocumentRow(
                    "Deductible / Pass",
                    "${if (document.deductibleUsd == 0L) "$0" else "$${document.deductibleUsd}"} Deductible · Est. $${document.estimatedPremiumUsd}"
                )
                HorizontalDivider(color = PdfHairline)
                PdfDocumentRow("Delivery Handoff", "${document.deliveryLabel} (${document.handoffCity})")
                PdfDocumentRow("Effective Window", "${document.effectiveLabel} -> ${document.expiresLabel}")

                // Legal / compliance footer inside paper sheet
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(0.8.dp, PdfHairline)
                ) {
                    Text(
                        text = stringResource(R.string.transit_insurance_disclaimer),
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = PdfInkSecondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                // PDF Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { InsurancePdfExporter.sharePdf(context, document) },
                        border = BorderStroke(1.dp, PdfHeaderNavy.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_insurance_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = PdfHeaderNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pdf_insurance_doc_share),
                            color = PdfHeaderNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onExpandPreview != null) {
                        OutlinedButton(
                            onClick = onExpandPreview,
                            border = BorderStroke(1.dp, PdfHairline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("preview_insurance_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.pdf_insurance_doc_preview),
                                tint = PdfInkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Preview",
                                color = PdfInkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (!senderTimestamp.isNullOrBlank()) {
                    Text(
                        text = "Generated in thread · $senderTimestamp",
                        fontSize = 10.sp,
                        color = PdfInkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfDocumentRow(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = PdfInkSecondary,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            color = PdfInkPrimary,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
fun PdfInsuranceFullPreviewDialog(
    document: InsuranceSummaryDocument,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .testTag("pdf_insurance_full_preview_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.transit_insurance_certificate_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_pdf_preview_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                PdfLikeInsuranceDocumentCard(document = document)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenerateInsuranceFromSaleDialog(
    vehicleTitle: String,
    vehiclePrice: Long,
    vehicleYear: Long,
    defaultCity: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onGenerate: (
        duration: TransitDuration,
        tier: TransitCoverageTier,
        deliveryMethod: DeliveryMethod,
        handoffCity: String
    ) -> Unit
) {
    var selectedDuration by remember { mutableStateOf(TransitDuration.DAYS_3) }
    var selectedTier by remember { mutableStateOf(TransitCoverageTier.FULL) }
    var selectedDelivery by remember { mutableStateOf(DeliveryMethod.IN_PERSON) }
    var handoffCity by remember(defaultCity) { mutableStateOf(defaultCity.ifBlank { "Local Meetup" }) }
    var localError by remember { mutableStateOf<String?>(null) }

    val quote = TransitInsuranceQuoteCalculator.calculate(
        vehiclePrice = vehiclePrice.takeIf { it > 0L } ?: 15_000L,
        vehicleYear = vehicleYear,
        duration = selectedDuration,
        tier = selectedTier
    )

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(stringResource(R.string.generate_insurance_certificate_cta)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = vehicleTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.pdf_insurance_doc_generate_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Coverage Duration", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransitDuration.entries.forEach { dur ->
                        FilterChip(
                            selected = selectedDuration == dur,
                            onClick = { selectedDuration = dur },
                            label = { Text(dur.label) },
                            modifier = Modifier.testTag("gen_cert_duration_${dur.key}")
                        )
                    }
                }

                Text("Coverage Tier", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransitCoverageTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            label = { Text(tier.label) },
                            modifier = Modifier.testTag("gen_cert_tier_${tier.key}")
                        )
                    }
                }

                Text("Delivery Handoff", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DeliveryMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedDelivery == method,
                            onClick = { selectedDelivery = method },
                            label = { Text(method.shortLabel) },
                            modifier = Modifier.testTag("gen_cert_delivery_${method.key}")
                        )
                    }
                }

                OutlinedTextField(
                    value = handoffCity,
                    onValueChange = {
                        handoffCity = it.take(80)
                        localError = null
                    },
                    label = { Text("Handoff City / Meetup Spot") },
                    singleLine = true,
                    isError = localError != null,
                    supportingText = localError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gen_cert_city_input")
                )

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Summary Estimate: $${quote.totalPremiumUsd} · ${quote.liabilityLimitLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val city = handoffCity.trim()
                    if (city.isEmpty()) {
                        localError = "Enter a handoff city."
                    } else {
                        onGenerate(selectedDuration, selectedTier, selectedDelivery, city)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("gen_cert_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.generate_insurance_certificate_cta))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

object InsurancePdfExporter {
    fun createPdfFile(context: Context, doc: InsuranceSummaryDocument): File {
        val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val safeName = doc.certificateCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeName.pdf")

        val rows = listOf(
            "Insured Buyer" to doc.buyerName,
            "Releasing Seller" to doc.sellerName,
            "Vehicle" to doc.vehicleSummary,
            "VIN" to (doc.vin ?: "Not Provided"),
            "Coverage Duration" to doc.durationLabel,
            "Coverage Tier" to doc.tierLabel,
            "Estimated One-Time Pass" to "$${doc.estimatedPremiumUsd}",
            "Deductible" to if (doc.deductibleUsd == 0L) "$0" else "$${doc.deductibleUsd}",
            "Protection Limits" to doc.liabilityLimitLabel,
            "Delivery Handoff" to "${doc.deliveryLabel} (${doc.handoffCity})",
            "Effective" to doc.effectiveLabel,
            "Expires" to doc.expiresLabel
        )

        val nativePdfResult = runCatching {
            val pdf = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                BrandPdfPalette.drawHeaderAccentStripe(canvas, 595f, 118f)
                BrandPdfPalette.drawBrandCrestBadge(canvas, context, 559f, 28f, size = 60f)

                val titlePaint = Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 16f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val subPaint = Paint().apply {
                    color = BrandPdfPalette.HEADER_SUB_MINT
                    textSize = 11.5f
                    isAntiAlias = true
                }
                canvas.drawText("LOCAL LEMON CAR · TRANSIT INSURANCE SUMMARY", 36f, 44f, titlePaint)
                canvas.drawText("Certificate No: ${doc.certificateCode}   |   Status: ${doc.confirmationStatus}", 36f, 72f, subPaint)
                canvas.drawText("Vehicle: ${doc.vehicleSummary}", 36f, 94f, subPaint)

                val labelPaint = Paint().apply {
                    color = BrandPdfPalette.INK_MUTED
                    textSize = 11f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val valuePaint = Paint().apply {
                    color = BrandPdfPalette.INK_PRIMARY
                    textSize = 13f
                    isAntiAlias = true
                }
                val linePaint = Paint().apply {
                    color = BrandPdfPalette.STROKE_SLATE
                    strokeWidth = 1f
                }

                var y = 160f
                rows.forEach { (label, value) ->
                    canvas.drawText(label, 36f, y, labelPaint)
                    canvas.drawText(value, 220f, y, valuePaint)
                    y += 14f
                    canvas.drawLine(36f, y, 559f, y, linePaint)
                    y += 26f
                }

                val footerPaint = Paint().apply {
                    color = BrandPdfPalette.INK_MUTED
                    textSize = 10f
                    isAntiAlias = true
                }
                canvas.drawText(
                    "Informational digital delivery summary generated from dual-party confirmations in Local Lemon Car.",
                    36f,
                    y + 24f,
                    footerPaint
                )
                canvas.drawText(
                    "Local Lemon Car is not an insurance carrier; bind official coverage with your insurer before driving.",
                    36f,
                    y + 40f,
                    footerPaint
                )

                pdf.finishPage(page)
                FileOutputStream(outFile).use { stream ->
                    pdf.writeTo(stream)
                }
            } finally {
                runCatching { pdf.close() }
            }
        }

        if (nativePdfResult.isFailure) {
            writeFallbackPdf14(outFile, doc, rows)
        }
        return outFile
    }

    private fun writeFallbackPdf14(
        outFile: File,
        doc: InsuranceSummaryDocument,
        rows: List<Pair<String, String>>
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val lines = buildList {
            add("LOCAL LEMON CAR - TEMPORARY TRANSIT INSURANCE SUMMARY")
            add("Certificate No: ${doc.certificateCode} | Status: ${doc.confirmationStatus}")
            add("")
            rows.forEach { (k, v) -> add("$k: $v") }
            add("")
            add("Informational digital delivery summary generated from dual-party confirmations.")
        }
        val contentStream = buildString {
            append("BT\n/F1 11 Tf\n48 790 Td\n16 TL\n")
            lines.forEachIndexed { idx, line ->
                if (idx == 0) {
                    append("(${esc(line)}) Tj\n")
                } else {
                    append("T* (${esc(line)}) Tj\n")
                }
            }
            append("ET\n")
        }
        val contentBytes = contentStream.toByteArray(Charsets.US_ASCII)

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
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
            sb.append(String.format(java.util.Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        sb.append("startxref\n$xrefStart\n%%EOF\n")

        outFile.writeText(sb.toString(), Charsets.US_ASCII)
    }

    fun sharePdf(context: Context, doc: InsuranceSummaryDocument) {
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
                putExtra(Intent.EXTRA_SUBJECT, "Temporary Transit Insurance Summary (${doc.certificateCode})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Insurance Summary PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not export PDF summary on this device.", Toast.LENGTH_SHORT).show()
        }
    }
}
