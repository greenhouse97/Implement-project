package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DriveSureInspection
import com.example.data.model.DriveSureInspectionEngine
import com.example.data.model.InspectionStatus
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnErrorContainerLight
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

data class InspectionBadgeColors(
    val container: Color,
    val content: Color,
    val accent: Color
)

@Composable
fun inspectionStatusColors(status: InspectionStatus): InspectionBadgeColors = when (status) {
    InspectionStatus.REQUESTED, InspectionStatus.REPORT_IN_PROGRESS ->
        InspectionBadgeColors(CobaltContainer, CobaltOnContainer, CobaltPrimary)
    InspectionStatus.COUNTER_PROPOSED ->
        InspectionBadgeColors(AmberSecondaryContainer, AmberSecondaryOnContainer, AmberSecondary)
    InspectionStatus.ACCEPTED, InspectionStatus.COMPLETED ->
        InspectionBadgeColors(EmeraldTertiaryContainer, EmeraldTertiaryOnContainer, EmeraldTertiary)
    InspectionStatus.DECLINED, InspectionStatus.CANCELLED ->
        InspectionBadgeColors(ErrorContainerLight, OnErrorContainerLight, ErrorRed)
}

@Composable
fun DriveSureStatusPill(
    status: InspectionStatus,
    modifier: Modifier = Modifier
) {
    val palette = inspectionStatusColors(status)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.container,
        modifier = modifier
    ) {
        Text(
            text = status.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = palette.content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Compact DriveSure Inspection banner shared across active vehicle listings,
 * listing messaging threads, and the Closing Room wizard.
 */
@Composable
fun DriveSureInspectionBanner(
    inspection: DriveSureInspection?,
    isOwner: Boolean,
    isListingActive: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    val status = inspection?.statusEnum()
    val counts = remember(inspection?.checklistItems) {
        inspection?.let { DriveSureInspectionEngine.summarizeChecklist(it.checklistItems) }
    }
    val palette = status?.let { inspectionStatusColors(it) }
    val showRequestEntry = inspection == null && !isOwner && isListingActive
    if (inspection == null && !showRequestEntry && errorMessage == null && !isLoading) return

    val borderColor = palette?.accent?.copy(alpha = 0.45f)
        ?: MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("drivesure_inspection_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette?.container ?: CobaltContainer
                    ) {
                        Icon(
                            imageVector = when (status) {
                                InspectionStatus.COMPLETED -> Icons.Rounded.AssignmentTurnedIn
                                InspectionStatus.REQUESTED, InspectionStatus.COUNTER_PROPOSED -> Icons.Rounded.Schedule
                                InspectionStatus.DECLINED, InspectionStatus.CANCELLED -> Icons.Rounded.WarningAmber
                                else -> Icons.Rounded.FactCheck
                            },
                            contentDescription = "DriveSure Inspection",
                            tint = palette?.accent ?: CobaltPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "DriveSure Inspection",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                errorMessage != null -> errorMessage
                                isLoading -> "Loading inspection status..."
                                inspection == null -> "Arrange an independent pre-purchase inspection with the seller."
                                status == InspectionStatus.COMPLETED && counts != null ->
                                    "${counts.passCount} Pass · ${counts.needsAttentionCount} Attention · ${counts.notInspectedCount} Not inspected"
                                status == InspectionStatus.REPORT_IN_PROGRESS && counts != null ->
                                    "Draft saved · ${counts.passCount + counts.needsAttentionCount}/${counts.totalCount} checked"
                                else -> "${inspection.proposedDateTimeLabel} · ${inspection.proposedLocation}"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                            color = if (errorMessage != null) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (status != null) {
                    Spacer(Modifier.width(8.dp))
                    DriveSureStatusPill(
                        status = status,
                        modifier = Modifier.testTag("drivesure_banner_status_pill")
                    )
                }
            }

            if (inspection != null && status == InspectionStatus.COMPLETED) {
                Text(
                    text = "Finalized by ${inspection.finalizedByName ?: inspection.lastEditedByName} (${inspection.finalizedByRole ?: inspection.lastEditedByRole}) · Does not guarantee condition.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val buttonLabel = when {
                inspection == null -> "Request Inspection"
                status == InspectionStatus.COMPLETED -> "View Report"
                status?.canEditChecklist == true -> "Open Checklist"
                status?.isOpenRequest == true -> if (isOwner) "Review Request" else "Manage Request"
                else -> "View History"
            }

            if (inspection == null) {
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("request_inspection_button")
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(buttonLabel)
                }
            } else {
                OutlinedButton(
                    onClick = onOpen,
                    border = BorderStroke(1.dp, (palette?.accent ?: CobaltPrimary).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_inspection_button")
                ) {
                    Text(
                        text = buttonLabel,
                        color = palette?.accent ?: CobaltPrimary,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}
