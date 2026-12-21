package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CoSignerApprovalHelper
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.CoSignerRole
import com.example.data.model.ElectronicApprovalStatus
import com.example.notifications.LocalNotificationHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoSignerApprovalStepContent(
    record: CoSignerApprovalRecord,
    vehicleTitle: String,
    originStateCode: String,
    destinationStateCode: String,
    salePriceUsd: Long,
    onUpdate: (CoSignerApprovalRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationHelper = remember(context) { LocalNotificationHelper(context) }
    var hasNotifPermission by remember { mutableStateOf(notificationHelper.hasNotificationPermission()) }
    var pendingNotificationRecord by remember { mutableStateOf<CoSignerApprovalRecord?>(null) }
    val nf = NumberFormat.getNumberInstance(Locale.US)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        val pending = pendingNotificationRecord
        pendingNotificationRecord = null
        if (granted && pending != null && !pending.approvalCode.isNullOrBlank()) {
            val posted = notificationHelper.notifyCoSignerSigned(
                signerName = pending.fullName,
                roleLabel = pending.role.label,
                vehicleTitle = vehicleTitle,
                approvalCode = pending.approvalCode,
                stateCode = destinationStateCode
            )
            if (posted) {
                Toast.makeText(context, "Co-signer e-sign alert sent.", Toast.LENGTH_SHORT).show()
            }
        } else if (!granted && pending != null) {
            Toast.makeText(
                context,
                "Approval saved. Enable notifications to receive e-sign alerts.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Optional Toggle Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupervisedUserCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Require Co-Signer / Guarantor Approval",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Capture ESIGN/UETA electronic consent, share a request, and embed verification in the Closing Binder PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = record.required,
                    onCheckedChange = { enabled ->
                        onUpdate(
                            if (enabled) {
                                record.copy(
                                    required = true,
                                    status = if (record.status == ElectronicApprovalStatus.NOT_REQUIRED) {
                                        ElectronicApprovalStatus.PENDING
                                    } else record.status
                                )
                            } else {
                                record.copy(
                                    required = false,
                                    status = ElectronicApprovalStatus.NOT_REQUIRED,
                                    approvalCode = null,
                                    approvedAtFormatted = null
                                )
                            }
                        )
                    },
                    modifier = Modifier.testTag("wizard_cosigner_toggle")
                )
            }
        }

        AnimatedVisibility(visible = record.required) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Status Banner
                val (statusBg, statusInk, statusBorder) = when (record.status) {
                    ElectronicApprovalStatus.APPROVED -> Triple(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    )
                    ElectronicApprovalStatus.DECLINED -> Triple(
                        Color(0xFFFEE2E2),
                        Color(0xFF991B1B),
                        Color(0xFFEF4444).copy(alpha = 0.45f)
                    )
                    ElectronicApprovalStatus.INVITED -> Triple(
                        Color(0xFFE0F2FE),
                        Color(0xFF075985),
                        Color(0xFF0EA5E9).copy(alpha = 0.45f)
                    )
                    else -> Triple(
                        Color(0xFFFEF3C7),
                        Color(0xFF92400E),
                        Color(0xFFF59E0B).copy(alpha = 0.5f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_cosigner_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (record.status == ElectronicApprovalStatus.APPROVED) {
                                Icons.Rounded.VerifiedUser
                            } else if (record.status == ElectronicApprovalStatus.DECLINED) {
                                Icons.Rounded.Block
                            } else {
                                Icons.Rounded.SupervisedUserCircle
                            },
                            contentDescription = null,
                            tint = statusInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Status: ${record.status.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusInk
                            )
                            if (record.status == ElectronicApprovalStatus.APPROVED && !record.approvalCode.isNullOrBlank()) {
                                Text(
                                    text = "Ref: ${record.approvalCode} · ${record.approvedAtFormatted.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusInk
                                )
                                Text(
                                    text = if (hasNotifPermission) {
                                        "Local push alert dispatched"
                                    } else {
                                        "Tap below to allow notification alerts"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusInk.copy(alpha = 0.85f),
                                    modifier = Modifier.testTag("wizard_cosigner_alert_status")
                                )
                            } else {
                                Text(
                                    text = "Complete the fields & ESIGN consent below, or share a request directly with the ${record.role.label.lowercase(Locale.US)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusInk.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                if (record.status == ElectronicApprovalStatus.APPROVED &&
                    !record.approvalCode.isNullOrBlank() &&
                    !hasNotifPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    FilledTonalButton(
                        onClick = {
                            pendingNotificationRecord = record
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("wizard_cosigner_enable_alert_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enable & Send E-Sign Alert")
                    }
                }

                // Role Selector
                Text(
                    text = "Approving Party Role",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoSignerRole.entries.forEach { role ->
                        FilterChip(
                            selected = record.role == role,
                            onClick = { onUpdate(record.copy(role = role)) },
                            label = { Text(role.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wizard_cosigner_role_${role.name.lowercase(Locale.US)}")
                        )
                    }
                }

                OutlinedTextField(
                    value = record.fullName,
                    onValueChange = { onUpdate(record.copy(fullName = it)) },
                    label = { Text("${record.role.label} Full Legal Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_cosigner_name_input")
                )

                OutlinedTextField(
                    value = record.contact,
                    onValueChange = { onUpdate(record.copy(contact = it)) },
                    label = { Text("Email or Mobile Number (for Request)") },
                    placeholder = { Text("name@example.com or (555) 123-4567") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_cosigner_contact_input")
                )

                // Share Approval Request via native Android share sheet
                OutlinedButton(
                    onClick = {
                        val summary = buildString {
                            append("Co-Signer / Guarantor Electronic Approval Request\n")
                            append("Role: ${record.role.label}\n")
                            append("Vehicle: ${vehicleTitle.ifBlank { "Private-Party Vehicle" }}\n")
                            append("Transfer: $originStateCode → $destinationStateCode\n")
                            append("Agreed Price: \$${nf.format(salePriceUsd)}\n")
                            append("Please review and reply confirming electronic approval for the Title Closing Binder.")
                        }
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Co-Signer Approval Request: ${vehicleTitle.ifBlank { "Vehicle Transfer" }}")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            val chooser = Intent.createChooser(sendIntent, "Send E-Approval Request").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                            if (record.status == ElectronicApprovalStatus.PENDING) {
                                onUpdate(record.copy(status = ElectronicApprovalStatus.INVITED))
                            }
                        }.onFailure {
                            Toast.makeText(context, "No app available to share approval request.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("wizard_cosigner_share_request_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send E-Approval Request")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // ESIGN / UETA Consent & Typed E-Signature
                Text(
                    text = "Electronic Approval & Consent (ESIGN / UETA)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onUpdate(record.copy(consentFinancialResponsibility = !record.consentFinancialResponsibility))
                        }
                        .testTag("wizard_cosigner_consent_financial")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = record.consentFinancialResponsibility,
                            onCheckedChange = { onUpdate(record.copy(consentFinancialResponsibility = it)) }
                        )
                        Text(
                            text = "I acknowledge my responsibility as ${record.role.label} for this \$${nf.format(salePriceUsd)} vehicle transfer.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onUpdate(record.copy(consentElectronicRecord = !record.consentElectronicRecord))
                        }
                        .testTag("wizard_cosigner_consent_esign")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = record.consentElectronicRecord,
                            onCheckedChange = { onUpdate(record.copy(consentElectronicRecord = it)) }
                        )
                        Text(
                            text = "I consent to execute this approval electronically under the ESIGN Act (15 U.S.C. § 7001) & UETA.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = record.typedSignature,
                    onValueChange = { onUpdate(record.copy(typedSignature = it)) },
                    label = { Text("Typed Electronic Signature") },
                    placeholder = { Text(record.fullName.ifBlank { "Type full legal name" }) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_cosigner_signature_input")
                )

                // Approve / Decline / Reset Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (record.status == ElectronicApprovalStatus.APPROVED || record.status == ElectronicApprovalStatus.DECLINED) {
                        OutlinedButton(
                            onClick = {
                                onUpdate(
                                    record.copy(
                                        status = ElectronicApprovalStatus.PENDING,
                                        approvalCode = null,
                                        approvedAtFormatted = null
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_cosigner_reset_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = {
                                onUpdate(
                                    record.copy(
                                        status = ElectronicApprovalStatus.DECLINED,
                                        approvalCode = null,
                                        approvedAtFormatted = null
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_cosigner_decline_button")
                        ) {
                            Text("Decline")
                        }
                        Button(
                            enabled = record.isReadyToApprove,
                            onClick = {
                                val now = System.currentTimeMillis()
                                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(now))
                                val code = CoSignerApprovalHelper.generateApprovalCode(
                                    fullName = record.fullName,
                                    stateCode = destinationStateCode,
                                    epochMillis = now
                                )
                                val approvedRecord = record.copy(
                                    status = ElectronicApprovalStatus.APPROVED,
                                    approvalCode = code,
                                    approvedAtFormatted = fmt
                                )
                                onUpdate(approvedRecord)
                                hasNotifPermission = notificationHelper.hasNotificationPermission()
                                if (hasNotifPermission) {
                                    val posted = notificationHelper.notifyCoSignerSigned(
                                        signerName = approvedRecord.fullName,
                                        roleLabel = approvedRecord.role.label,
                                        vehicleTitle = vehicleTitle,
                                        approvalCode = code,
                                        stateCode = destinationStateCode
                                    )
                                    Toast.makeText(
                                        context,
                                        if (posted) "E-sign confirmed & alert sent." else "E-sign confirmed (${code}).",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingNotificationRecord = approvedRecord
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    Toast.makeText(context, "E-sign confirmed (${code}).", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_cosigner_approve_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Approve & E-Sign", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
