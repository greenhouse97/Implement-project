package com.example.data.model

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class VerificationParty(val label: String) {
    BUYER("Buyer"),
    CO_SIGNER("Co-Signer / Guarantor")
}

enum class VerificationDocType(
    val label: String,
    val helperHint: String
) {
    GOVERNMENT_ID(
        label = "Government Photo ID",
        helperHint = "Driver's license, state ID, or passport (front image or PDF)"
    ),
    PROOF_OF_RESIDENCE(
        label = "Proof of Residence",
        helperHint = "Utility bill, bank statement, or signed lease dated within 60 days"
    )
}

enum class VerificationDocStatus(val label: String) {
    ATTACHED("Attached · Ready"),
    VERIFIED("Verified")
}

data class VerificationDocumentAttachment(
    val id: String,
    val party: VerificationParty,
    val docType: VerificationDocType,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256Prefix: String,
    val localVaultPath: String,
    val attachedAtFormatted: String,
    val status: VerificationDocStatus = VerificationDocStatus.ATTACHED
) {
    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true)

    fun formattedSize(): String = when {
        sizeBytes < 1024L -> "$sizeBytes B"
        sizeBytes < 1024L * 1024L -> "${(sizeBytes / 1024.0).toInt().coerceAtLeast(1)} KB"
        else -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
    }

    fun summaryAuditLine(): String =
        "${party.label} ${docType.label}: $fileName (${formattedSize()}) · SHA256:$sha256Prefix · ${status.label}"
}

/**
 * Manages app-private local storage for buyer and co-signer identity and residence documents.
 * Uses Android Photo Picker / SAF URIs via ContentResolver so zero broad storage permissions
 * are ever requested.
 */
object ClosingDocumentVault {
    const val MAX_FILE_BYTES = 10L * 1024L * 1024L
    private const val VAULT_DIR_NAME = "closing_docs_vault"

    fun isAllowedMimeType(mimeType: String?): Boolean {
        val normalized = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        return normalized.startsWith("image/") || normalized == "application/pdf"
    }

    fun sanitizeFileName(rawName: String): String {
        val base = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_', '.')
        return base.ifBlank { "verification_doc" }.take(64)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(separator = "") { b ->
            String.format(Locale.US, "%02X", b)
        }
    }

    fun requiredSlots(includeCoSigner: Boolean): List<Pair<VerificationParty, VerificationDocType>> = buildList {
        add(VerificationParty.BUYER to VerificationDocType.GOVERNMENT_ID)
        add(VerificationParty.BUYER to VerificationDocType.PROOF_OF_RESIDENCE)
        if (includeCoSigner) {
            add(VerificationParty.CO_SIGNER to VerificationDocType.GOVERNMENT_ID)
            add(VerificationParty.CO_SIGNER to VerificationDocType.PROOF_OF_RESIDENCE)
        }
    }

    fun findSlot(
        attachments: List<VerificationDocumentAttachment>,
        party: VerificationParty,
        docType: VerificationDocType
    ): VerificationDocumentAttachment? = attachments.firstOrNull {
        it.party == party && it.docType == docType
    }

    fun missingSlots(
        attachments: List<VerificationDocumentAttachment>,
        includeCoSigner: Boolean
    ): List<Pair<VerificationParty, VerificationDocType>> {
        val required = requiredSlots(includeCoSigner)
        return required.filter { (party, docType) ->
            findSlot(attachments, party, docType) == null
        }
    }

    fun fulfilledSlotCount(
        attachments: List<VerificationDocumentAttachment>,
        includeCoSigner: Boolean
    ): Int {
        val required = requiredSlots(includeCoSigner)
        return required.count { (party, docType) ->
            findSlot(attachments, party, docType) != null
        }
    }

    fun importUriToVault(
        context: Context,
        uri: Uri,
        party: VerificationParty,
        docType: VerificationDocType
    ): Result<VerificationDocumentAttachment> = runCatching {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri) ?: guessMimeFromUri(uri)
        require(isAllowedMimeType(rawMime)) {
            "Only image files (JPG, PNG, HEIC) or PDF documents are supported."
        }
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val buf = stream.readBytes()
            require(buf.isNotEmpty()) { "Selected file is empty." }
            require(buf.size.toLong() <= MAX_FILE_BYTES) { "File exceeds the 10 MB security limit." }
            buf
        } ?: error("Could not read the selected file.")

        val displayName = resolveDisplayName(context, uri) ?: when {
            rawMime.equals("application/pdf", ignoreCase = true) -> "${docType.name.lowercase(Locale.US)}.pdf"
            else -> "${docType.name.lowercase(Locale.US)}.jpg"
        }
        val cleanName = sanitizeFileName(displayName)
        val vaultDir = File(context.filesDir, VAULT_DIR_NAME).apply { mkdirs() }
        val docId = UUID.randomUUID().toString()
        val destFile = File(vaultDir, "${docId.take(8)}_$cleanName")
        destFile.writeBytes(bytes)

        val shaPrefix = sha256Hex(bytes).take(12)
        val formattedTime = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
        VerificationDocumentAttachment(
            id = docId,
            party = party,
            docType = docType,
            fileName = cleanName,
            mimeType = rawMime,
            sizeBytes = bytes.size.toLong(),
            sha256Prefix = shaPrefix,
            localVaultPath = destFile.absolutePath,
            attachedAtFormatted = formattedTime,
            status = VerificationDocStatus.ATTACHED
        )
    }

    fun deleteFromVault(attachment: VerificationDocumentAttachment) {
        runCatching {
            val file = File(attachment.localVaultPath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    fun extractSmsRecipient(contact: String): String {
        val trimmed = contact.trim()
        if (trimmed.isEmpty() || trimmed.contains("@")) return ""
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 7) return ""
        return if (hasPlus) "+$digits" else digits
    }

    fun buildCoSignerUploadLink(stateCode: String, coSignerName: String): String {
        val st = stateCode.trim().uppercase(Locale.US).filter { it.isLetter() }.ifEmpty { "US" }.take(2)
        val initials = coSignerName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "CS" }
        return "https://app.locallemoncar.com/closing/upload?ref=DOC-$st-$initials"
    }

    fun buildCoSignerSmsReminderBody(
        coSignerName: String,
        roleLabel: String,
        vehicleTitle: String,
        missingDocLabels: List<String>,
        uploadLink: String
    ): String {
        val greeting = coSignerName.trim().takeIf { it.isNotEmpty() }?.let { "Hi $it," } ?: "Hi ($roleLabel),"
        val vehicle = vehicleTitle.trim().ifBlank { "our private-party vehicle transfer" }
        val docsList = if (missingDocLabels.isEmpty()) {
            "your verification documents"
        } else {
            missingDocLabels.joinToString(" & ")
        }
        return "$greeting quick reminder to upload $docsList for $vehicle so we can finalize the Title Closing Binder. Upload link: $uploadLink"
    }

    fun createSmsReminderIntent(phoneRecipient: String, messageBody: String): android.content.Intent {
        val smsUri = if (phoneRecipient.isNotBlank()) {
            Uri.parse("smsto:${Uri.encode(phoneRecipient)}")
        } else {
            Uri.parse("smsto:")
        }
        return android.content.Intent(android.content.Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", messageBody)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()

    private fun guessMimeFromUri(uri: Uri): String {
        val last = uri.lastPathSegment?.lowercase(Locale.US).orEmpty()
        return when {
            last.endsWith(".pdf") -> "application/pdf"
            last.endsWith(".png") -> "image/png"
            last.endsWith(".webp") -> "image/webp"
            last.endsWith(".heic") || last.endsWith(".heif") -> "image/heic"
            else -> "image/jpeg"
        }
    }
}
