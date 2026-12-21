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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Print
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.GigProposalDocument
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

object GigProposalPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun suggestedFileName(doc: GigProposalDocument): String {
        val cleanTitle = doc.vehicleTitle
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "Vehicle" }
        return "${cleanTitle}_Gig_Zero_Down_Plan.pdf"
    }

    fun createPdfFile(context: Context, doc: GigProposalDocument): File {
        val dir = File(context.cacheDir, "schedules").apply { mkdirs() }
        val safeCode = doc.proposalCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(dir, "$safeCode.pdf")
        FileOutputStream(outFile).use { stream ->
            writePdfToStream(doc, stream, context)
        }
        return outFile
    }

    fun savePdfToUri(context: Context, uri: Uri, doc: GigProposalDocument): Result<Unit> {
        return runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination output stream.")
            stream.use { out ->
                writePdfToStream(doc, out, context)
            }
        }
    }

    fun sharePdf(context: Context, doc: GigProposalDocument) {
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
                    "${doc.vehicleTitle} — $0-Down Gig Driver Plan (${doc.proposalCode})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share $0-Down Gig Plan PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Could not share gig plan PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun printPdf(context: Context, doc: GigProposalDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Printing is not supported on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val jobName = "${doc.vehicleTitle} ($0-Down Gig Plan)"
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
        doc: GigProposalDocument,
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
        doc: GigProposalDocument,
        outputStream: OutputStream,
        context: Context? = null
    ) {
        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val boxBgPaint = Paint().apply {
                color = BrandPdfPalette.SURFACE_LIGHT
                style = Paint.Style.FILL
            }
            val boxStrokePaint = Paint().apply {
                color = BrandPdfPalette.EMERALD_PRIMARY
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 13.5f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = BrandPdfPalette.HEADER_SUB_MINT
                textSize = 10f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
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
            val footerPaint = Paint().apply {
                color = BrandPdfPalette.INK_MUTED
                textSize = 8.5f
                isAntiAlias = true
            }

            BrandPdfPalette.drawHeaderAccentStripe(canvas, PAGE_WIDTH.toFloat(), 88f)
            BrandPdfPalette.drawBrandCrestBadge(canvas, context, 567f, 15f, size = 56f)
            canvas.drawText(
                "LOCAL LEMON CAR · $0-DOWN GIG & COURIER PLAN PROPOSAL",
                28f,
                32f,
                titlePaint
            )
            canvas.drawText(
                "Proposal ID: ${doc.proposalCode}  |  City: ${doc.city}",
                28f,
                52f,
                subPaint
            )
            canvas.drawText(
                "Authorized Platforms: ${doc.platformsLabel}",
                28f,
                70f,
                subPaint
            )

            canvas.drawRoundRect(28f, 106f, 567f, 260f, 10f, 10f, boxBgPaint)
            canvas.drawRoundRect(28f, 106f, 567f, 260f, 10f, 10f, boxStrokePaint)

            canvas.drawText("VEHICLE & ASKING PRICE", 42f, 128f, labelPaint)
            canvas.drawText("${doc.vehicleTitle.take(36)} (${usd(doc.vehiclePriceUsd)})", 42f, 144f, valuePaint)
            canvas.drawText("VIN", 360f, 128f, labelPaint)
            canvas.drawText(doc.vin ?: "Inspect at Handoff", 360f, 144f, valuePaint)

            canvas.drawText("DRIVER (BUYER / RENTER)", 42f, 168f, labelPaint)
            canvas.drawText(doc.buyerName.take(24), 42f, 184f, valuePaint)
            canvas.drawText("VEHICLE OWNER (SELLER)", 240f, 168f, labelPaint)
            canvas.drawText(doc.sellerName.take(24), 240f, 184f, valuePaint)
            canvas.drawText("DOWN PAYMENT", 440f, 168f, labelPaint)
            canvas.drawText("$0 DUE AT PICKUP", 440f, 184f, valuePaint)

            canvas.drawText("PLAN SCHEDULE", 42f, 210f, labelPaint)
            canvas.drawText(
                "${doc.modeLabel} · ${usd(doc.perPeriodUsd)} (${doc.cadenceLabel}) x ${doc.termWeeks} wks",
                42f,
                226f,
                valuePaint
            )
            canvas.drawText("MILEAGE CAP: ${doc.mileageCapLabel}  |  EQUITY: ${doc.equityCreditLabel}", 42f, 246f, bodyPaint)

            canvas.drawText("BUYOUT EQUITY & PAYOFF MILESTONES", 28f, 288f, sectionPaint)
            var y = 308f
            doc.milestones.forEach { milestone ->
                val line = "${milestone.label}: Paid ${usd(milestone.totalPaidUsd)} · Equity Credit ${usd(milestone.equityCreditedUsd)} · Remaining Buyout ${usd(milestone.remainingBuyoutUsd)}"
                canvas.drawText(line, 28f, y, bodyPaint)
                y += 18f
            }

            y += 14f
            canvas.drawText("INSURANCE & PLATFORM COMPLIANCE", 28f, y, sectionPaint)
            y += 18f
            y = drawWrappedText(canvas, doc.insuranceAdvisory, 28f, y, 536f, 13.5f, bodyPaint)

            if (doc.customNote.isNotBlank()) {
                y += 12f
                canvas.drawText("DRIVER SCHEDULE NOTE", 28f, y, sectionPaint)
                y += 18f
                drawWrappedText(canvas, doc.customNote, 28f, y, 536f, 13.5f, bodyPaint)
            }

            val sigY = 738f
            canvas.drawLine(28f, sigY, 275f, sigY, boxStrokePaint)
            canvas.drawText("Vehicle Owner Signature & Date (${doc.sellerName.take(20)})", 28f, sigY + 14f, labelPaint)
            canvas.drawLine(320f, sigY, 567f, sigY, boxStrokePaint)
            canvas.drawText("Driver Signature & Date (${doc.buyerName.take(20)})", 320f, sigY + 14f, labelPaint)

            canvas.drawText(doc.complianceDisclaimer.take(98), 28f, 796f, footerPaint)
            canvas.drawText(doc.complianceDisclaimer.drop(98).take(98), 28f, 810f, footerPaint)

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
        doc: GigProposalDocument,
        outputStream: OutputStream
    ) {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val lines = buildList {
            add("LOCAL LEMON CAR - $0-DOWN GIG & COURIER PLAN PROPOSAL")
            add("Proposal ID: ${doc.proposalCode} | City: ${doc.city}")
            add("Vehicle: ${doc.vehicleTitle} (${usd(doc.vehiclePriceUsd)}) | VIN: ${doc.vin ?: "Inspect at Meetup"}")
            add("Driver: ${doc.buyerName} | Owner: ${doc.sellerName}")
            add("Authorized Platforms: ${doc.platformsLabel}")
            add("Plan: ${doc.modeLabel} | Down Payment: $0")
            add("Schedule: ${usd(doc.perPeriodUsd)} (${doc.cadenceLabel}) x ${doc.termWeeks} weeks | Mileage: ${doc.mileageCapLabel}")
            add("Equity Terms: ${doc.equityCreditLabel}")
            add("")
            add("--- MILESTONES ---")
            doc.milestones.forEach { m ->
                add("${m.label}: Paid ${usd(m.totalPaidUsd)} | Equity ${usd(m.equityCreditedUsd)} | Buyout ${usd(m.remainingBuyoutUsd)}")
            }
            add("")
            add("--- INSURANCE ADVISORY ---")
            add(doc.insuranceAdvisory)
            if (doc.customNote.isNotBlank()) {
                add("Driver Note: ${doc.customNote}")
            }
            add("")
            add(doc.complianceDisclaimer)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GigProposalPdfDialog(
    document: GigProposalDocument,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val suggestedName = remember(document) {
        GigProposalPdfExporter.suggestedFileName(document)
    }
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val result = GigProposalPdfExporter.savePdfToUri(context, uri, document)
            val msg = if (result.isSuccess) {
                "Gig plan PDF saved."
            } else {
                "Could not save gig plan PDF."
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gig_proposal_pdf_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "$0-Down Gig Plan Packet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${document.modeLabel} · ${document.proposalCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("gig_proposal_pdf_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close gig PDF preview"
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    Surface(
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { GigProposalPdfExporter.printPdf(context, document) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_proposal_print_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.printable_pass_print_action))
                            }

                            FilledTonalButton(
                                onClick = { GigProposalPdfExporter.sharePdf(context, document) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_proposal_share_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.printable_pass_share_action))
                            }

                            Button(
                                onClick = { savePdfLauncher.launch(suggestedName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_proposal_save_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.printable_pass_save_action))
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
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$0-DOWN THIRD-PARTY GIG DRIVER SCHEDULE",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "${document.vehicleTitle} · ${Formatters.price(document.vehiclePriceUsd)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "Platforms: ${document.platformsLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalShipping,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$0 Down · ${Formatters.price(document.perPeriodUsd)} (${document.cadenceLabel}) x ${document.termWeeks} wks",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }

                                Text(
                                    text = document.proposalCode,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                GigField("Driver", document.buyerName)
                                GigField("Vehicle Owner", document.sellerName)
                                GigField("VIN", document.vin ?: "Verify physical VIN at meetup")
                                GigField("Agreement Type", document.modeLabel)
                                GigField("Mileage & Equity", "${document.mileageCapLabel} · ${document.equityCreditLabel}")
                                GigField("Insurance Requirement", document.insuranceAdvisory)
                                if (document.customNote.isNotBlank()) {
                                    GigField("Driver Note", document.customNote)
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Buyout & Payoff Milestones",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider()
                            document.milestones.forEach { milestone ->
                                Text(
                                    text = "${milestone.label}: Paid ${Formatters.price(milestone.totalPaidUsd)} · Equity Credit ${Formatters.price(milestone.equityCreditedUsd)} · Remaining Buyout ${Formatters.price(milestone.remainingBuyoutUsd)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            HorizontalDivider()
                            Text(
                                text = document.complianceDisclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GigField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
