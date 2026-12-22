package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.PaperMailPreferences
import com.example.data.model.PaperMailStatus
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@Composable
fun UspsMailTimelineTracker(
    prefs: PaperMailPreferences,
    onSelectStatus: (PaperMailStatus) -> Unit,
    onSimulateNext: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStep = prefs.status.stepIndex()
    var isAutoPlaying by remember { mutableStateOf(false) }
    var showScanHistory by remember { mutableStateOf(true) }
    var expandedStatus by remember { mutableStateOf<PaperMailStatus?>(null) }

    val timelineEvents = remember(prefs) {
        GigLeaseBillingEngine.buildUspsTimelineEvents(prefs)
    }
    val etaLabel = remember(prefs) {
        GigLeaseBillingEngine.estimatedUspsDeliveryLabel(prefs)
    }

    LaunchedEffect(isAutoPlaying, prefs.status) {
        if (!isAutoPlaying) return@LaunchedEffect
        if (prefs.status == PaperMailStatus.DELIVERED) {
            isAutoPlaying = false
            return@LaunchedEffect
        }
        delay(1300L)
        onSimulateNext()
    }

    val progressFraction by animateFloatAsState(
        targetValue = activeStep / 3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "usps_timeline_progress"
    )
    val accentColor by animateColorAsState(
        targetValue = if (prefs.status == PaperMailStatus.DELIVERED) EmeraldTertiary else CobaltPrimary,
        animationSpec = tween(durationMillis = 280),
        label = "usps_timeline_accent"
    )
    val containerColor by animateColorAsState(
        targetValue = if (prefs.status == PaperMailStatus.DELIVERED) {
            EmeraldTertiaryContainer.copy(alpha = 0.45f)
        } else {
            CobaltContainer.copy(alpha = 0.42f)
        },
        animationSpec = tween(durationMillis = 280),
        label = "usps_timeline_container"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("gig_paper_timeline")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: current status, Simulated badge, and tracking ref
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = prefs.status,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith
                                    fadeOut(animationSpec = tween(160))
                            },
                            label = "usps_status_label_fade"
                        ) { current ->
                            Text(
                                text = current.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (current == PaperMailStatus.DELIVERED) {
                                    EmeraldTertiaryOnContainer
                                } else {
                                    CobaltOnContainer
                                },
                                modifier = Modifier.testTag("gig_paper_status_text")
                            )
                        }
                    }
                    Text(
                        text = etaLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PlusJakartaSansFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("gig_paper_eta_text")
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberSecondaryContainer,
                        modifier = Modifier.testTag("gig_paper_simulation_badge")
                    ) {
                        Text(
                            text = "Simulated",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AmberSecondaryOnContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "Ref: ${prefs.trackingRef.ifBlank { "PENDING" }}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Interactive 4-stage milestone stepper
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (prefs.status == PaperMailStatus.DELIVERED) {
                                        listOf(CobaltPrimary, EmeraldTertiary)
                                    } else {
                                        listOf(CobaltPrimary, CobaltPrimary.copy(alpha = 0.78f))
                                    }
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val stepMeta = listOf(
                        Triple(PaperMailStatus.NOT_REQUESTED, "Pending", Icons.Rounded.EditNote),
                        Triple(PaperMailStatus.QUEUED, "Queued", Icons.Rounded.Print),
                        Triple(PaperMailStatus.MAILED, "Mailed", Icons.Rounded.LocalShipping),
                        Triple(PaperMailStatus.DELIVERED, "Delivered", Icons.Rounded.MarkEmailRead)
                    )
                    stepMeta.forEachIndexed { idx, (stageStatus, shortLabel, icon) ->
                        val reached = idx <= activeStep
                        val isCurrent = idx == activeStep
                        UspsTimelineMilestoneNode(
                            status = stageStatus,
                            shortLabel = shortLabel,
                            icon = icon,
                            reached = reached,
                            isCurrent = isCurrent,
                            isDelivered = prefs.status == PaperMailStatus.DELIVERED,
                            onClick = {
                                isAutoPlaying = false
                                showScanHistory = true
                                expandedStatus = stageStatus
                                onSelectStatus(stageStatus)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Simulation Controls Row (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isAutoPlaying = false
                        onSimulateNext()
                    },
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_simulate_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Simulate Next",
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!isAutoPlaying && prefs.status == PaperMailStatus.DELIVERED) {
                            onReset()
                        }
                        isAutoPlaying = !isAutoPlaying
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isAutoPlaying) MaterialTheme.colorScheme.error.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_autoplay_button")
                ) {
                    Icon(
                        imageVector = if (isAutoPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isAutoPlaying) "Stop simulation" else "Auto-play simulation",
                        tint = if (isAutoPlaying) MaterialTheme.colorScheme.error else accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isAutoPlaying) "Stop" else "Auto-Play",
                        color = if (isAutoPlaying) MaterialTheme.colorScheme.error else accentColor,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        isAutoPlaying = false
                        onReset()
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_paper_simulate_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset timeline simulation",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Reset",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            HorizontalDivider(color = accentColor.copy(alpha = 0.14f))

            // Expandable USPS Scan Event History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { showScanHistory = !showScanHistory }
                    .padding(horizontal = 4.dp)
                    .testTag("gig_paper_scan_history_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Simulated USPS Scan Events (${activeStep + 1}/4 · Tap step to inspect)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showScanHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showScanHistory) "Hide scan events" else "Show scan events",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = showScanHistory,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(150))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gig_paper_scan_history")
                ) {
                    timelineEvents.reversed().forEach { event ->
                        val isUpcoming = !event.isCompleted && !event.isCurrent
                        val isExpanded = expandedStatus == event.status
                        val eventAccent = when {
                            event.status == PaperMailStatus.DELIVERED && !isUpcoming -> EmeraldTertiary
                            event.isCompleted -> EmeraldTertiary
                            event.isCurrent -> CobaltPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(
                                alpha = when {
                                    event.isCurrent -> 0.98f
                                    event.isCompleted -> 0.84f
                                    else -> 0.56f
                                }
                            ),
                            border = BorderStroke(
                                width = if (event.isCurrent || isExpanded) 1.dp else 0.5.dp,
                                color = when {
                                    event.isCurrent || isExpanded -> accentColor.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    expandedStatus = if (isExpanded) null else event.status
                                }
                                .heightIn(min = 48.dp)
                                .testTag("gig_paper_event_${event.status.key}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = when {
                                            event.status == PaperMailStatus.DELIVERED && !isUpcoming -> Icons.Rounded.CheckCircle
                                            event.isCompleted -> Icons.Rounded.CheckCircle
                                            event.status == PaperMailStatus.MAILED -> Icons.Rounded.LocalShipping
                                            event.status == PaperMailStatus.QUEUED -> Icons.Rounded.Print
                                            event.status == PaperMailStatus.DELIVERED -> Icons.Rounded.MarkEmailRead
                                            else -> Icons.Rounded.EditNote
                                        },
                                        contentDescription = null,
                                        tint = eventAccent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = event.title,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isUpcoming) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (isUpcoming) "Upcoming" else event.dayOffsetLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = PlusJakartaSansFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = event.detail,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = event.facilityLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = eventAccent
                                            )
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (isExpanded) {
                                                    "Collapse ${event.title} details"
                                                } else {
                                                    "Expand ${event.title} postmark and facility notes"
                                                },
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .testTag("gig_paper_event_chevron_${event.status.key}")
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                                    exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(140))
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentColor.copy(alpha = 0.08f),
                                        border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.2f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("gig_paper_event_details_${event.status.key}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = eventAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = event.postmarkTimestamp,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.testTag("gig_paper_event_postmark_${event.status.key}")
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Warehouse,
                                                    contentDescription = null,
                                                    tint = eventAccent,
                                                    modifier = Modifier
                                                        .padding(top = 1.dp)
                                                        .size(15.dp)
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = event.sortingFacilityNote,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = PlusJakartaSansFontFamily
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.testTag("gig_paper_event_facility_note_${event.status.key}")
                                                    )
                                                    Text(
                                                        text = "Scan Code: ${event.processingCode}${if (isUpcoming) " · Preview" else ""}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = SpaceGroteskFontFamily
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UspsTimelineMilestoneNode(
    status: PaperMailStatus,
    shortLabel: String,
    icon: ImageVector,
    reached: Boolean,
    isCurrent: Boolean,
    isDelivered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nodeScale by animateFloatAsState(
        targetValue = if (isCurrent) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "usps_node_scale_${status.key}"
    )
    val fill by animateColorAsState(
        targetValue = when {
            reached && isDelivered -> EmeraldTertiary
            reached -> CobaltPrimary
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "usps_node_fill_${status.key}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (reached) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "usps_node_icon_${status.key}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .semantics { contentDescription = "Simulate USPS milestone: ${status.label}" }
            .testTag("gig_paper_step_${status.key}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .scale(nodeScale)
                .background(color = fill, shape = CircleShape)
                .border(
                    width = if (isCurrent) 2.dp else 1.dp,
                    color = when {
                        isCurrent && isDelivered -> EmeraldTertiary.copy(alpha = 0.65f)
                        isCurrent -> CobaltPrimary.copy(alpha = 0.65f)
                        reached -> fill
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
            ),
            color = when {
                reached && isDelivered -> EmeraldTertiaryOnContainer
                reached -> CobaltOnContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
