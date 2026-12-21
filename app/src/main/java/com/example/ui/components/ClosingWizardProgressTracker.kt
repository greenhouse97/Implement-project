package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SupervisedUserCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalChecklistCategory
import com.example.data.model.ClosingWizardProgressSummary
import com.example.data.model.HeaderApprovalChecklistItem

/**
 * Dynamic visual progress indicator and interactive checklist for the Title Closing Wizard header:
 * - Spring-animated circular progress ring showing overall completion %
 * - Segmented stage bar highlighting Payments, Signatures, Co-Signer, Notary, and Documents
 * - Estimated completion time remaining and tappable remaining approvals/signatures pill
 * - Expandable checklist of remaining required signatures and document approvals with quick toggles & step jumps
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClosingWizardProgressTracker(
    progressSummary: ClosingWizardProgressSummary,
    approvalChecklist: List<HeaderApprovalChecklistItem>,
    onJumpToStep: (Int) -> Unit,
    onToggleSignature: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showOnlyRemaining by rememberSaveable { mutableStateOf(true) }

    val animatedRatio by animateFloatAsState(
        targetValue = (progressSummary.completionPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "wizard_tracker_ratio"
    )

    val containerBg = if (progressSummary.isComplete) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val borderColor = if (progressSummary.isComplete) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    val pendingItemsCount = remember(approvalChecklist) {
        approvalChecklist.count { !it.completed }
    }
    val doneItemsCount = approvalChecklist.size - pendingItemsCount
    val visibleItems = remember(approvalChecklist, showOnlyRemaining) {
        if (showOnlyRemaining) {
            val remaining = approvalChecklist.filter { !it.completed }
            if (remaining.isEmpty()) approvalChecklist else remaining
        } else {
            approvalChecklist
        }
    }

    val ringTrackColor = MaterialTheme.colorScheme.surface
    val ringActiveColor by animateColorAsState(
        targetValue = if (progressSummary.isComplete) {
            MaterialTheme.colorScheme.primary
        } else if (progressSummary.completionPercent >= 50) {
            MaterialTheme.colorScheme.primary
        } else {
            Color(0xFFD97706)
        },
        label = "wizard_ring_color"
    )

    val checklistScrollState = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_progress_tracker_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top interactive header row with circular progress ring
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("wizard_tracker_toggle"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dynamic Circular Progress Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("wizard_progress_ring")
                ) {
                    Canvas(modifier = Modifier.size(40.dp)) {
                        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = ringTrackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = ringActiveColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedRatio,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    if (progressSummary.isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "All closing requirements complete",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "${progressSummary.completionPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // ETA + Approvals summary
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (progressSummary.isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        AnimatedContent(
                            targetState = progressSummary.estimatedTimeLabel(),
                            transitionSpec = {
                                fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                                    fadeOut(spring(stiffness = Spring.StiffnessHigh))
                            },
                            label = "wizard_eta_label"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.testTag("wizard_tracker_eta_label")
                            )
                        }
                    }
                    Text(
                        text = "$doneItemsCount/${approvalChecklist.size} signatures & approvals verified",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("wizard_tracker_approvals_count")
                    )
                }

                // Tappable Remaining Signatures Pill -> Jumps to Step 4 (Signatures index 3)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (progressSummary.remainingSignatures > 0) {
                        Color(0xFFFEF3C7)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (progressSummary.remainingSignatures > 0) {
                            Color(0xFFF59E0B).copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onJumpToStep(3) }
                        .testTag("wizard_tracker_signatures_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (progressSummary.remainingSignatures > 0) Icons.Rounded.Draw else Icons.Rounded.CheckCircle,
                            contentDescription = "Jump to required signatures",
                            tint = if (progressSummary.remainingSignatures > 0) Color(0xFF92400E) else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (progressSummary.remainingSignatures > 0) {
                                "${progressSummary.remainingSignatures} sig${if (progressSummary.remainingSignatures == 1) "" else "s"}"
                            } else {
                                "Signed"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (progressSummary.remainingSignatures > 0) Color(0xFF92400E) else MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide approvals checklist" else "Show approvals checklist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Segmented stage progress indicator
            val hasCoSigner = approvalChecklist.any { it.category == ApprovalChecklistCategory.COSIGNER }
            val hasNotary = approvalChecklist.any { it.category == ApprovalChecklistCategory.NOTARY }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_segmented_progress_bar"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StageProgressSegment(
                    completed = progressSummary.remainingPayments == 0,
                    activeProgress = if (progressSummary.totalPayments > 0) {
                        (progressSummary.totalPayments - progressSummary.remainingPayments).toFloat() / progressSummary.totalPayments
                    } else 1f,
                    modifier = Modifier.weight(1f)
                )
                StageProgressSegment(
                    completed = progressSummary.remainingSignatures == 0,
                    activeProgress = if (progressSummary.totalSignatures > 0) {
                        (progressSummary.totalSignatures - progressSummary.remainingSignatures).toFloat() / progressSummary.totalSignatures
                    } else 1f,
                    modifier = Modifier.weight(1.3f)
                )
                if (hasCoSigner) {
                    StageProgressSegment(
                        completed = !progressSummary.coSignerPending,
                        activeProgress = if (progressSummary.coSignerPending) 0.15f else 1f,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                if (progressSummary.totalVerificationDocs > 0) {
                    val doneDocsCount = progressSummary.totalVerificationDocs - progressSummary.remainingVerificationDocs
                    StageProgressSegment(
                        completed = progressSummary.remainingVerificationDocs == 0,
                        activeProgress = doneDocsCount.toFloat() / progressSummary.totalVerificationDocs.toFloat(),
                        modifier = Modifier.weight(0.95f)
                    )
                }
                if (hasNotary) {
                    StageProgressSegment(
                        completed = !progressSummary.notaryGuardrailPending,
                        activeProgress = if (progressSummary.notaryGuardrailPending) 0.15f else 1f,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                val docItems = approvalChecklist.filter { it.category == ApprovalChecklistCategory.DOCUMENT }
                val doneDocs = docItems.count { it.completed }
                StageProgressSegment(
                    completed = progressSummary.remainingChecklist == 0,
                    activeProgress = if (docItems.isNotEmpty()) doneDocs.toFloat() / docItems.size else 1f,
                    modifier = Modifier.weight(1.2f)
                )
            }

            // Expandable interactive checklist for remaining required signatures & document approvals
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Filter & quick jump header row
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = showOnlyRemaining,
                            onClick = { showOnlyRemaining = true },
                            label = { Text("Remaining ($pendingItemsCount)") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wizard_checklist_filter_remaining")
                        )
                        FilterChip(
                            selected = !showOnlyRemaining,
                            onClick = { showOnlyRemaining = false },
                            label = { Text("All (${approvalChecklist.size})") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wizard_checklist_filter_all")
                        )
                        TrackerJumpChip(
                            label = if (progressSummary.remainingPayments > 0) {
                                "${progressSummary.remainingPayments} Payment${if (progressSummary.remainingPayments == 1) "" else "s"}"
                            } else {
                                "Payments Done"
                            },
                            isDone = progressSummary.remainingPayments == 0,
                            onClick = { onJumpToStep(2) },
                            tag = "wizard_jump_payments"
                        )
                    }

                    if (pendingItemsCount == 0 && showOnlyRemaining) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "All required signatures and document approvals are checked off.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Scrollable itemized checklist
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)
                            .verticalScroll(checklistScrollState)
                            .testTag("wizard_header_approval_checklist"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleItems.forEach { item ->
                            val canInlineToggle = item.category == ApprovalChecklistCategory.SIGNATURE ||
                                item.category == ApprovalChecklistCategory.DOCUMENT
                            ApprovalChecklistRow(
                                item = item,
                                onPrimaryClick = {
                                    when (item.category) {
                                        ApprovalChecklistCategory.SIGNATURE -> onToggleSignature(item.id)
                                        ApprovalChecklistCategory.DOCUMENT -> onToggleChecklistItem(item.id)
                                        ApprovalChecklistCategory.COSIGNER,
                                        ApprovalChecklistCategory.IDENTITY,
                                        ApprovalChecklistCategory.NOTARY -> onJumpToStep(item.targetStepIndex)
                                    }
                                },
                                onJumpClick = { onJumpToStep(item.targetStepIndex) },
                                showCheckbox = canInlineToggle
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageProgressSegment(
    completed: Boolean,
    activeProgress: Float,
    modifier: Modifier = Modifier
) {
    val fillFraction by animateFloatAsState(
        targetValue = if (completed) 1f else activeProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "wizard_stage_segment"
    )
    val trackColor = MaterialTheme.colorScheme.surface
    val fillColor = if (completed) MaterialTheme.colorScheme.primary else Color(0xFFF59E0B)

    Canvas(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
    ) {
        drawRect(color = trackColor)
        if (fillFraction > 0f) {
            drawRect(
                color = fillColor,
                size = size.copy(width = size.width * fillFraction)
            )
        }
    }
}

@Composable
private fun ApprovalChecklistRow(
    item: HeaderApprovalChecklistItem,
    onPrimaryClick: () -> Unit,
    onJumpClick: () -> Unit,
    showCheckbox: Boolean
) {
    val rowBg = if (item.completed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val rowBorder = if (item.completed) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    } else if (item.requiresNotary) {
        Color(0xFFF59E0B).copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }
    val categoryIcon = when (item.category) {
        ApprovalChecklistCategory.SIGNATURE -> Icons.Rounded.Draw
        ApprovalChecklistCategory.COSIGNER -> Icons.Rounded.SupervisedUserCircle
        ApprovalChecklistCategory.IDENTITY -> Icons.Rounded.Badge
        ApprovalChecklistCategory.NOTARY -> Icons.Rounded.Gavel
        ApprovalChecklistCategory.DOCUMENT -> Icons.Rounded.Description
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onPrimaryClick)
            .testTag("wizard_header_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (item.completed) {
                    Icons.Rounded.CheckCircle
                } else if (showCheckbox) {
                    Icons.Rounded.RadioButtonUnchecked
                } else {
                    categoryIcon
                },
                contentDescription = if (item.completed) "Completed" else "Pending ${item.category.label}",
                tint = if (item.completed) {
                    MaterialTheme.colorScheme.primary
                } else if (item.requiresNotary) {
                    Color(0xFFD97706)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (item.completed) {
                            MaterialTheme.colorScheme.primary
                        } else if (item.requiresNotary) {
                            Color(0xFF92400E)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = "· ${item.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onJumpClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wizard_header_jump_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open ${item.category.label} step",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TrackerJumpChip(
    label: String,
    isDone: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isDone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else Color(0xFFF59E0B).copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(Modifier.width(0.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDone) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF92400E)
            )
        }
    }
}
