package com.example.ui.components

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClosingDocumentVault
import com.example.data.model.VerificationDocStatus
import com.example.data.model.VerificationDocType
import com.example.data.model.VerificationDocumentAttachment
import com.example.data.model.VerificationParty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun DocumentVerificationStepContent(
    attachments: List<VerificationDocumentAttachment>,
    buyerName: String,
    coSignerRequired: Boolean,
    coSignerName: String,
    coSignerContact: String = "",
    coSignerRoleLabel: String = "Co-Signer / Guarantor",
    vehicleTitle: String = "",
    destinationStateCode: String = "",
    onAttach: (VerificationDocumentAttachment) -> Unit,
    onToggleVerified: (String) -> Unit,
    onRemove: (VerificationDocumentAttachment) -> Unit,
    onOpenCoSignerStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTarget by remember { mutableStateOf<Pair<VerificationParty, VerificationDocType>?>(null) }
    var busySlotKey by remember { mutableStateOf<String?>(null) }
    var lastReminderSentAt by remember { mutableStateOf<String?>(null) }

    fun handleSelectedUri(uri: android.net.Uri?) {
        val target = activeTarget
        activeTarget = null
        if (uri == null || target == null) return
        val (party, docType) = target
        val slotKey = "${party.name}_${docType.name}"
        busySlotKey = slotKey
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ClosingDocumentVault.importUriToVault(context, uri, party, docType)
            }
            busySlotKey = null
            result.onSuccess { attachment ->
                // Clean up any previous file occupying this same slot
                ClosingDocumentVault.findSlot(attachments, party, docType)?.let { old ->
                    withContext(Dispatchers.IO) { ClosingDocumentVault.deleteFromVault(old) }
                }
                onAttach(attachment)
                Toast.makeText(
                    context,
                    "${party.label} ${docType.label} securely attached.",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message ?: "Could not attach document.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Zero-permission Android Photo Picker for ID / document images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleSelectedUri(uri) }

    // Zero-permission Storage Access Framework picker for PDFs or scanned files
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handleSelectedUri(uri) }

    val requiredCount = ClosingDocumentVault.requiredSlots(coSignerRequired).size
    val fulfilledCount = ClosingDocumentVault.fulfilledSlotCount(attachments, coSignerRequired)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_doc_verification_step"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Security & Privacy Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Private On-Device Vault · $fulfilledCount/$requiredCount Attached",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Files are imported via Android's zero-permission picker into app-private storage with a SHA-256 integrity hash (10 MB max per file).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // BUYER SECTION (always required)
        PartyVerificationSectionHeader(
            title = "Buyer Verification",
            subtitle = buyerName.ifBlank { "Primary Buyer" },
            isRequired = true,
            icon = Icons.Rounded.Badge
        )

        VerificationDocType.entries.forEach { docType ->
            val existing = ClosingDocumentVault.findSlot(attachments, VerificationParty.BUYER, docType)
            val slotKey = "${VerificationParty.BUYER.name}_${docType.name}"
            VerificationDocumentSlotCard(
                party = VerificationParty.BUYER,
                docType = docType,
                attachment = existing,
                isBusy = busySlotKey == slotKey,
                onPickPhoto = {
                    activeTarget = VerificationParty.BUYER to docType
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickFile = {
                    activeTarget = VerificationParty.BUYER to docType
                    documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                },
                onToggleVerified = { existing?.let { onToggleVerified(it.id) } },
                onRemove = { existing?.let(onRemove) }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        // CO-SIGNER / GUARANTOR SECTION
        PartyVerificationSectionHeader(
            title = "Co-Signer / Guarantor Verification",
            subtitle = if (coSignerRequired) {
                coSignerName.ifBlank { "Co-Signer / Guarantor" }
            } else {
                "Optional · Enable Co-Signer step if needed"
            },
            isRequired = coSignerRequired,
            icon = Icons.Rounded.SupervisedUserCircle
        )

        if (!coSignerRequired) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "No co-signer added yet. You can still pre-attach docs or enable co-signer e-signing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenCoSignerStep,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wizard_docs_open_cosigner_button")
                    ) {
                        Text("Co-Signer")
                    }
                }
            }
        }

        AnimatedVisibility(visible = coSignerRequired || attachments.any { it.party == VerificationParty.CO_SIGNER }) {
            val missingCoSignerDocs = remember(attachments) {
                VerificationDocType.entries.filter { docType ->
                    ClosingDocumentVault.findSlot(attachments, VerificationParty.CO_SIGNER, docType) == null
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (coSignerRequired && missingCoSignerDocs.isNotEmpty()) {
                    val recipientPhone = remember(coSignerContact) {
                        ClosingDocumentVault.extractSmsRecipient(coSignerContact)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF3C7).copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_docs_cosigner_sms_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${missingCoSignerDocs.size} pending $coSignerRoleLabel doc${if (missingCoSignerDocs.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF78350F)
                                    )
                                    Text(
                                        text = "Missing: ${missingCoSignerDocs.joinToString(", ") { it.label }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            if (lastReminderSentAt != null) {
                                Text(
                                    text = "Last SMS reminder opened at $lastReminderSentAt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF78350F)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val uploadLink = ClosingDocumentVault.buildCoSignerUploadLink(
                                        stateCode = destinationStateCode,
                                        coSignerName = coSignerName
                                    )
                                    val smsBody = ClosingDocumentVault.buildCoSignerSmsReminderBody(
                                        coSignerName = coSignerName,
                                        roleLabel = coSignerRoleLabel,
                                        vehicleTitle = vehicleTitle,
                                        missingDocLabels = missingCoSignerDocs.map { it.label },
                                        uploadLink = uploadLink
                                    )
                                    val smsIntent = ClosingDocumentVault.createSmsReminderIntent(
                                        phoneRecipient = recipientPhone,
                                        messageBody = smsBody
                                    )
                                    val launched = runCatching {
                                        context.startActivity(smsIntent)
                                        true
                                    }.getOrElse {
                                        runCatching {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, smsBody)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Send Document Upload Reminder").apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                            true
                                        }.getOrDefault(false)
                                    }
                                    if (launched) {
                                        lastReminderSentAt = java.text.SimpleDateFormat("h:mm a", Locale.US)
                                            .format(java.util.Date())
                                        Toast.makeText(
                                            context,
                                            if (recipientPhone.isNotBlank()) "SMS reminder opened for $recipientPhone." else "SMS reminder ready — pick a recipient.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "No messaging app available on this device.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("wizard_docs_cosigner_sms_reminder_button")
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (recipientPhone.isNotBlank()) "Send SMS Reminder Link" else "Send SMS Reminder",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                VerificationDocType.entries.forEach { docType ->
                    val existing = ClosingDocumentVault.findSlot(attachments, VerificationParty.CO_SIGNER, docType)
                    val slotKey = "${VerificationParty.CO_SIGNER.name}_${docType.name}"
                    VerificationDocumentSlotCard(
                        party = VerificationParty.CO_SIGNER,
                        docType = docType,
                        attachment = existing,
                        isBusy = busySlotKey == slotKey,
                        onPickPhoto = {
                            activeTarget = VerificationParty.CO_SIGNER to docType
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickFile = {
                            activeTarget = VerificationParty.CO_SIGNER to docType
                            documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                        },
                        onToggleVerified = { existing?.let { onToggleVerified(it.id) } },
                        onRemove = { existing?.let(onRemove) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PartyVerificationSectionHeader(
    title: String,
    subtitle: String,
    isRequired: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isRequired) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = if (isRequired) "Required" else "Optional",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isRequired) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun VerificationDocumentSlotCard(
    party: VerificationParty,
    docType: VerificationDocType,
    attachment: VerificationDocumentAttachment?,
    isBusy: Boolean,
    onPickPhoto: () -> Unit,
    onPickFile: () -> Unit,
    onToggleVerified: () -> Unit,
    onRemove: () -> Unit
) {
    val slotTag = "${party.name.lowercase(Locale.US)}_${docType.name.lowercase(Locale.US)}"
    val isVerified = attachment?.status == VerificationDocStatus.VERIFIED
    val borderColor = when {
        isVerified -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        attachment != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }
    val containerColor = when {
        isVerified -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        attachment != null -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_doc_slot_$slotTag")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Slot Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (docType == VerificationDocType.GOVERNMENT_ID) {
                            Icons.Rounded.Badge
                        } else {
                            Icons.Rounded.Home
                        },
                        contentDescription = null,
                        tint = if (attachment != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = docType.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = docType.helperHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                val (badgeBg, badgeInk, badgeLabel) = when {
                    isVerified -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, "Verified")
                    attachment != null -> Triple(Color(0xFFE0F2FE), Color(0xFF075985), "Attached")
                    else -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "Missing")
                }
                Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeInk,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            if (isBusy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Securing file in private vault…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (attachment != null) {
                // Attached file preview & audit card
                val previewBitmap = remember(attachment.localVaultPath, attachment.isImage) {
                    if (!attachment.isImage) null else runCatching {
                        val file = File(attachment.localVaultPath)
                        if (file.exists()) {
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                        } else null
                    }.getOrNull()
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "${party.label} ${docType.label} preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (attachment.mimeType.equals("application/pdf", true)) {
                                        Icons.Rounded.PictureAsPdf
                                    } else {
                                        Icons.Rounded.Description
                                    },
                                    contentDescription = "Attached document icon",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = attachment.fileName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${attachment.formattedSize()} · ${attachment.attachedAtFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "SHA-256: ${attachment.sha256Prefix}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wizard_doc_remove_$slotTag")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${party.label} ${docType.label}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Verify & Replace Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isVerified) {
                        FilledTonalButton(
                            onClick = onToggleVerified,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_doc_verify_$slotTag")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Verified", maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onToggleVerified,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_doc_verify_$slotTag")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mark Verified", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 48.dp)
                            .testTag("wizard_doc_replace_$slotTag")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace", maxLines = 1)
                    }
                }
            } else {
                // Upload Action Row (Zero-Permission Photo Picker + SAF Document Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("wizard_doc_pick_photo_$slotTag")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Photo", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPickFile,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("wizard_doc_pick_pdf_$slotTag")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF / File", maxLines = 1)
                    }
                }
            }
        }
    }
}
