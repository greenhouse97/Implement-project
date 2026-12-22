package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CarListing
import com.example.data.model.DriveSureInspection
import com.example.data.model.DriveSureInspectionEngine
import com.example.data.model.InspectionCheckResult
import com.example.data.model.InspectionChecklistItem
import com.example.data.model.InspectionPhoto
import com.example.data.model.InspectionSection
import com.example.data.model.InspectionStatus
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.SlateOnContainer
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DriveSureInspectionSheet(
    listing: CarListing?,
    vehicleTitle: String,
    currentUserId: String,
    currentUserName: String,
    inspection: DriveSureInspection?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitRequest: (dateTime: String, location: String, message: String) -> Unit,
    onAccept: (inspection: DriveSureInspection, note: String) -> Unit,
    onCounterProposal: (inspection: DriveSureInspection, dateTime: String, location: String, note: String) -> Unit,
    onDecline: (inspection: DriveSureInspection, reason: String) -> Unit,
    onCancel: (inspection: DriveSureInspection, reason: String) -> Unit,
    onSaveDraft: (
        inspection: DriveSureInspection,
        inspectorName: String,
        inspectorCredentials: String,
        items: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>
    ) -> Unit,
    onFinalize: (
        inspection: DriveSureInspection,
        inspectorName: String,
        inspectorCredentials: String,
        items: List<InspectionChecklistItem>,
        photos: List<InspectionPhoto>,
        disclaimerAck: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // New request state
    var reqDateTime by remember { mutableStateOf("") }
    var reqLocation by remember { mutableStateOf(listing?.city.orEmpty()) }
    var reqMessage by remember { mutableStateOf("") }
    var reqError by remember { mutableStateOf<String?>(null) }

    // Scheduling response / counter state
    var responseNote by remember { mutableStateOf("") }
    var showCounterForm by remember { mutableStateOf(false) }
    var counterDateTime by remember(inspection?.effectiveId()) {
        mutableStateOf(inspection?.proposedDateTimeLabel.orEmpty())
    }
    var counterLocation by remember(inspection?.effectiveId()) {
        mutableStateOf(inspection?.proposedLocation.orEmpty())
    }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showDeclineConfirm by remember { mutableStateOf(false) }

    // Checklist / report state
    var inspectorName by remember(inspection?.effectiveId()) { mutableStateOf(inspection?.inspectorName.orEmpty()) }
    var inspectorCredentials by remember(inspection?.effectiveId()) { mutableStateOf(inspection?.inspectorCredentials.orEmpty()) }
    var checklistItems by remember(inspection?.effectiveId()) {
        mutableStateOf(DriveSureInspectionEngine.normalizedChecklist(inspection?.checklistItems.orEmpty()))
    }
    var photos by remember(inspection?.effectiveId()) { mutableStateOf(inspection?.photos.orEmpty()) }
    var photoCaptionDraft by remember { mutableStateOf("") }
    var photoError by remember { mutableStateOf<String?>(null) }
    var expandedSection by remember { mutableStateOf<InspectionSection?>(InspectionSection.EXTERIOR_BODY) }
    var showFinalizeConfirm by remember { mutableStateOf(false) }
    var finalizeAckChecked by remember { mutableStateOf(false) }

    LaunchedEffect(inspection?.updatedAt, inspection?.status) {
        if (inspection != null) {
            inspectorName = inspection.inspectorName
            inspectorCredentials = inspection.inspectorCredentials
            checklistItems = DriveSureInspectionEngine.normalizedChecklist(inspection.checklistItems)
            photos = inspection.photos
            if (!showCounterForm) {
                counterDateTime = inspection.proposedDateTimeLabel
                counterLocation = inspection.proposedLocation
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (photos.size >= DriveSureInspectionEngine.MAX_PHOTOS) {
            photoError = "Maximum of ${DriveSureInspectionEngine.MAX_PHOTOS} photos reached."
            return@rememberLauncherForActivityResult
        }
        photoError = null
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                DriveSureInspectionEngine.compressInspectionPhoto(context, uri)
            }
            res.onSuccess { encoded ->
                photos = photos + InspectionPhoto(
                    photoId = DriveSureInspectionEngine.newPhotoId(),
                    caption = photoCaptionDraft.trim().take(120),
                    imageBase64 = encoded,
                    addedByUid = currentUserId,
                    addedByName = currentUserName.ifBlank { "Participant" }.take(50)
                )
                photoCaptionDraft = ""
            }.onFailure { err ->
                photoError = err.localizedMessage ?: "Could not attach selected photo."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("drivesure_inspection_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DriveSure Inspection",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = vehicleTitle.ifBlank { listing?.title ?: "Vehicle Listing" },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (inspection != null) {
                    DriveSureStatusPill(
                        status = inspection.statusEnum(),
                        modifier = Modifier.testTag("drivesure_sheet_status_pill")
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("drivesure_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close inspection sheet")
                }
            }

            // No-guarantee disclaimer notice (always visible)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AmberSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drivesure_disclaimer_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AmberSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = DriveSureInspectionEngine.NO_GUARANTEE_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                        color = AmberSecondaryOnContainer
                    )
                }
            }

            if (inspection == null) {
                // --- NEW REQUEST FORM (BUYER) ---
                Text(
                    text = "Coordinate directly with the seller to pick a time and location for your independent pre-purchase inspection. No mechanic booking or payment is processed here.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reqDateTime,
                    onValueChange = { reqDateTime = it.take(80); reqError = null },
                    label = { Text("Proposed date & time") },
                    placeholder = { Text("e.g. Sat, Dec 26 · 10:30 AM") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drivesure_request_datetime_input")
                )
                OutlinedTextField(
                    value = reqLocation,
                    onValueChange = { reqLocation = it.take(160); reqError = null },
                    label = { Text("Proposed location") },
                    placeholder = { Text("Shop name or safe public meetup spot") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drivesure_request_location_input")
                )
                OutlinedTextField(
                    value = reqMessage,
                    onValueChange = { reqMessage = it.take(400) },
                    label = { Text("Optional message to seller") },
                    placeholder = { Text("Share preferences or questions about access") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drivesure_request_message_input")
                )
                if (reqError != null) {
                    Text(
                        text = reqError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }
                Button(
                    onClick = {
                        val err = DriveSureInspectionEngine.validateRequestInput(reqDateTime, reqLocation)
                        if (err != null) {
                            reqError = err
                        } else {
                            onSubmitRequest(reqDateTime, reqLocation, reqMessage)
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("drivesure_submit_request_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Submit Request")
                }
            } else {
                val status = inspection.statusEnum()
                val canAccept = DriveSureInspectionEngine.canAcceptProposal(inspection, currentUserId)
                val canCounter = DriveSureInspectionEngine.canCounterProposal(inspection, currentUserId)
                val canDecline = DriveSureInspectionEngine.canDecline(inspection, currentUserId)
                val canCancel = DriveSureInspectionEngine.canCancel(inspection, currentUserId)
                val canEdit = DriveSureInspectionEngine.canEditReport(inspection, currentUserId)
                val counts = remember(checklistItems) { DriveSureInspectionEngine.summarizeChecklist(checklistItems) }

                // Schedule Summary Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = CobaltPrimary)
                            Text(
                                text = inspection.proposedDateTimeLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = inspection.proposedLocation,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (inspection.buyerMessage.isNotBlank()) {
                            Text(
                                text = "Buyer note: ${inspection.buyerMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (inspection.responseNote.isNotBlank()) {
                            Text(
                                text = "Latest note: ${inspection.responseNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Buyer: ${inspection.buyerName} · Seller: ${inspection.sellerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Scheduling Response Controls
                if (status.isOpenRequest) {
                    OutlinedTextField(
                        value = responseNote,
                        onValueChange = { responseNote = it.take(300) },
                        label = { Text("Optional note or reason") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drivesure_response_note_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (canAccept) {
                            Button(
                                onClick = { onAccept(inspection, responseNote) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_accept_button")
                            ) {
                                Text("Accept Time")
                            }
                        }
                        if (canCounter) {
                            OutlinedButton(
                                onClick = { showCounterForm = !showCounterForm },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_toggle_counter_button")
                            ) {
                                Text(if (showCounterForm) "Hide New Time" else "Propose Different Time")
                            }
                        }
                        if (canDecline) {
                            OutlinedButton(
                                onClick = { showDeclineConfirm = true },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_decline_button")
                            ) {
                                Text("Decline", color = ErrorRed)
                            }
                        }
                        if (canCancel) {
                            TextButton(
                                onClick = { showCancelConfirm = true },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_cancel_button")
                            ) {
                                Text("Cancel Request", color = ErrorRed)
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCounterForm) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = counterDateTime,
                                onValueChange = { counterDateTime = it.take(80) },
                                label = { Text("New date & time") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drivesure_counter_datetime_input")
                            )
                            OutlinedTextField(
                                value = counterLocation,
                                onValueChange = { counterLocation = it.take(160) },
                                label = { Text("New location") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drivesure_counter_location_input")
                            )
                            Button(
                                onClick = {
                                    onCounterProposal(inspection, counterDateTime, counterLocation, responseNote)
                                    showCounterForm = false
                                },
                                enabled = !isBusy && counterDateTime.trim().length >= 3 && counterLocation.trim().length >= 3,
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_send_counter_button")
                            ) {
                                Text("Send Proposed Time")
                            }
                        }
                    }
                }

                // Checklist & Report Section (Editable once ACCEPTED / REPORT_IN_PROGRESS; Read-only when COMPLETED)
                if (canEdit || status == InspectionStatus.COMPLETED) {
                    HorizontalDivider()

                    // Summary bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (status == InspectionStatus.COMPLETED) "Completed Inspection Report" else "Guided Checklist (16 Points)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(18.dp))
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryCountChip("${counts.passCount} Pass", EmeraldTertiaryContainer, EmeraldTertiaryOnContainer)
                        SummaryCountChip("${counts.needsAttentionCount} Needs attention", AmberSecondaryContainer, AmberSecondaryOnContainer)
                        SummaryCountChip("${counts.notInspectedCount} Not inspected", SlateContainer, SlateOnContainer)
                    }

                    if (status == InspectionStatus.COMPLETED) {
                        Text(
                            text = "Finalized by ${inspection.finalizedByName ?: inspection.lastEditedByName} (${inspection.finalizedByRole ?: inspection.lastEditedByRole})",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldTertiary,
                            modifier = Modifier.testTag("drivesure_finalized_attribution")
                        )
                    } else {
                        Text(
                            text = "Last edited by ${inspection.lastEditedByName} (${inspection.lastEditedByRole}). Either buyer or seller may update and explicitly finalize.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Inspector metadata — ALWAYS labeled user-provided & unverified
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AmberSecondaryContainer
                                ) {
                                    Text(
                                        text = DriveSureInspectionEngine.UNVERIFIED_INSPECTOR_BADGE,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AmberSecondaryOnContainer,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                            .testTag("drivesure_unverified_inspector_badge")
                                    )
                                }
                            }
                            Text(
                                text = DriveSureInspectionEngine.UNVERIFIED_INSPECTOR_NOTE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (canEdit) {
                                OutlinedTextField(
                                    value = inspectorName,
                                    onValueChange = { inspectorName = it.take(80) },
                                    label = { Text("Inspector name (optional, unverified)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drivesure_inspector_name_input")
                                )
                                OutlinedTextField(
                                    value = inspectorCredentials,
                                    onValueChange = { inspectorCredentials = it.take(120) },
                                    label = { Text("Credentials / shop note (optional, unverified)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drivesure_inspector_creds_input")
                                )
                            } else {
                                Text(
                                    text = "Inspector: ${inspectorName.ifBlank { "Not entered" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (inspectorCredentials.isNotBlank()) {
                                    Text(
                                        text = "Credentials / shop note: $inspectorCredentials",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 5 Grouped Checklist Sections
                    InspectionSection.entries.forEach { section ->
                        val sectionItems = checklistItems.filter { it.sectionKey == section.key }
                        val isExpanded = status == InspectionStatus.COMPLETED || expandedSection == section
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    onClick = {
                                        if (status != InspectionStatus.COMPLETED) {
                                            expandedSection = if (expandedSection == section) null else section
                                        }
                                    },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("drivesure_section_header_${section.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = section.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (status != InspectionStatus.COMPLETED) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (isExpanded) "Collapse section" else "Expand section"
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        sectionItems.forEach { item ->
                                            val resultEnum = InspectionCheckResult.fromKey(item.result)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (canEdit) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        InspectionCheckResult.entries.forEach { opt ->
                                                            val selected = resultEnum == opt
                                                            val selColor = when (opt) {
                                                                InspectionCheckResult.PASS -> EmeraldTertiaryContainer
                                                                InspectionCheckResult.NEEDS_ATTENTION -> AmberSecondaryContainer
                                                                InspectionCheckResult.NOT_INSPECTED -> SlateContainer
                                                            }
                                                            FilterChip(
                                                                selected = selected,
                                                                onClick = {
                                                                    checklistItems = checklistItems.map { existingItem ->
                                                                        if (existingItem.itemId == item.itemId) {
                                                                            existingItem.copy(result = opt.key)
                                                                        } else existingItem
                                                                    }
                                                                },
                                                                label = { Text(opt.label, maxLines = 1) },
                                                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = selColor),
                                                                modifier = Modifier
                                                                    .heightIn(min = 48.dp)
                                                                    .testTag("drivesure_check_${item.itemId}_${opt.key}")
                                                            )
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = item.notes,
                                                        onValueChange = { txt ->
                                                            checklistItems = checklistItems.map { existingItem ->
                                                                if (existingItem.itemId == item.itemId) {
                                                                    existingItem.copy(notes = txt.take(300))
                                                                } else existingItem
                                                            }
                                                        },
                                                        label = { Text("Notes (optional)") },
                                                        singleLine = true,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                } else {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val (bg, fg) = when (resultEnum) {
                                                            InspectionCheckResult.PASS -> EmeraldTertiaryContainer to EmeraldTertiaryOnContainer
                                                            InspectionCheckResult.NEEDS_ATTENTION -> AmberSecondaryContainer to AmberSecondaryOnContainer
                                                            InspectionCheckResult.NOT_INSPECTED -> SlateContainer to SlateOnContainer
                                                        }
                                                        SummaryCountChip(resultEnum.label, bg, fg)
                                                        if (item.notes.isNotBlank()) {
                                                            Text(
                                                                text = item.notes,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Compressed Photos (Max 3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Optional Photos (${photos.size}/${DriveSureInspectionEngine.MAX_PHOTOS})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (canEdit && photos.size < DriveSureInspectionEngine.MAX_PHOTOS) {
                            OutlinedTextField(
                                value = photoCaptionDraft,
                                onValueChange = { photoCaptionDraft = it.take(120) },
                                label = { Text("Caption for next photo (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_add_photo_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Attach Photo Thumbnail")
                            }
                        }
                        if (photoError != null) {
                            Text(photoError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                        }
                        photos.forEach { photo ->
                            val bitmap = remember(photo.imageBase64) {
                                runCatching {
                                    val bytes = Base64.decode(photo.imageBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                }.getOrNull()
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = photo.caption.ifBlank { "Inspection photo" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.size(64.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = photo.caption.ifBlank { "Inspection photo" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Added by ${photo.addedByName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (canEdit) {
                                        IconButton(
                                            onClick = { photos = photos.filterNot { it.photoId == photo.photoId } },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", tint = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Action Buttons (Draft vs Explicit Finalize)
                    if (canEdit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveDraft(inspection, inspectorName, inspectorCredentials, checklistItems, photos)
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_save_draft_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Draft")
                            }
                            Button(
                                onClick = {
                                    finalizeAckChecked = false
                                    showFinalizeConfirm = true
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("drivesure_finalize_button")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Finalize Report")
                            }
                        }
                    }
                }

                // Activity Log Timeline
                if (inspection.activityLog.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Activity History",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("drivesure_activity_log")
                    ) {
                        inspection.activityLog.asReversed().forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${entry.actorName} (${entry.actorRole}) · ${entry.timestampLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CobaltPrimary
                                    )
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showCancelConfirm && inspection != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel Inspection Request?") },
            text = { Text("This marks the request as cancelled for both parties. You can submit a new request on the listing later.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancel(inspection, responseNote)
                    },
                    modifier = Modifier.testTag("drivesure_confirm_cancel_button")
                ) {
                    Text("Cancel Request", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("Keep Open") }
            }
        )
    }

    if (showDeclineConfirm && inspection != null) {
        AlertDialog(
            onDismissRequest = { showDeclineConfirm = false },
            title = { Text("Decline Inspection Request?") },
            text = { Text("Let the buyer know if you cannot accommodate this inspection request.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeclineConfirm = false
                        onDecline(inspection, responseNote)
                    },
                    modifier = Modifier.testTag("drivesure_confirm_decline_button")
                ) {
                    Text("Decline", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineConfirm = false }) { Text("Back") }
            }
        )
    }

    if (showFinalizeConfirm && inspection != null) {
        val counts = DriveSureInspectionEngine.summarizeChecklist(checklistItems)
        AlertDialog(
            onDismissRequest = { showFinalizeConfirm = false },
            title = { Text("Finalize DriveSure Report?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Summary: ${counts.passCount} Pass · ${counts.needsAttentionCount} Needs attention · ${counts.notInspectedCount} Not inspected. Finalizing locks the report for both buyer and seller.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = finalizeAckChecked,
                            onCheckedChange = { finalizeAckChecked = it },
                            modifier = Modifier.testTag("drivesure_finalize_ack_checkbox")
                        )
                        Text(
                            text = "I understand inspector details are unverified and this report does not guarantee vehicle condition.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinalizeConfirm = false
                        onFinalize(inspection, inspectorName, inspectorCredentials, checklistItems, photos, true)
                    },
                    enabled = finalizeAckChecked && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("drivesure_confirm_finalize_button")
                ) {
                    Text("Finalize & Lock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalizeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SummaryCountChip(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
