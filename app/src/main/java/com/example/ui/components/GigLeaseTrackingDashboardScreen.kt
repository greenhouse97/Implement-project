package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseFilterChip
import com.example.data.model.GigLeaseTimelineState
import com.example.data.model.GigLeaseTimelineTone
import com.example.data.model.GigLeaseTrackingEngine
import com.example.data.model.UiState
import com.example.ui.theme.AmberSecondary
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
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GigLeaseTrackingDashboardScreen(
    applicationsState: UiState<List<GigLeaseApplication>>,
    onStartNew: () -> Unit,
    onOpenApplication: (GigLeaseApplication) -> Unit,
    onOpenPickupPayments: (GigLeaseApplication) -> Unit,
    onDuplicateAsDraft: (GigLeaseApplication) -> Unit,
    onWithdrawApplication: (GigLeaseApplication) -> Unit,
    onDeleteDraft: (GigLeaseApplication) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    var selectedFilterName by rememberSaveable { mutableStateOf(GigLeaseFilterChip.ALL.name) }
    val selectedFilter = remember(selectedFilterName) {
        GigLeaseFilterChip.entries.firstOrNull { it.name == selectedFilterName } ?: GigLeaseFilterChip.ALL
    }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }
    var pendingWithdraw by remember { mutableStateOf<GigLeaseApplication?>(null) }
    var pendingDelete by remember { mutableStateOf<GigLeaseApplication?>(null) }

    val applications = (applicationsState as? UiState.Success)?.data.orEmpty()
    val counts = remember(applications) { GigLeaseTrackingEngine.computeCounts(applications) }
    val filteredApps = remember(applications, selectedFilter) {
        GigLeaseTrackingEngine.filterApplications(applications, selectedFilter)
    }
    val hasActiveReview = remember(applications) { GigLeaseTrackingEngine.hasActiveLiveReview(applications) }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gig_lease_tracking_dashboard"),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("gig_tracker_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close application tracker"
                            )
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Application Tracker",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Synced live with your account",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (hasActiveReview) {
                                    LiveSyncDotBadge("Live")
                                }
                            }
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = onStartNew,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_new_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = CobaltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "New",
                                color = CobaltPrimary,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Summary Strip
                    item(key = "summary_strip") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMetricTile(
                                label = "Action Needed",
                                count = counts.actionNeededCount,
                                bg = if (counts.actionNeededCount > 0) AmberSecondaryContainer else MaterialTheme.colorScheme.surface,
                                fg = if (counts.actionNeededCount > 0) AmberSecondaryOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricTile(
                                label = "In Review",
                                count = counts.inReviewCount,
                                bg = if (counts.inReviewCount > 0) CobaltContainer else MaterialTheme.colorScheme.surface,
                                fg = if (counts.inReviewCount > 0) CobaltOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricTile(
                                label = "Approved",
                                count = counts.approvedCount,
                                bg = if (counts.approvedCount > 0) EmeraldTertiaryContainer else MaterialTheme.colorScheme.surface,
                                fg = if (counts.approvedCount > 0) EmeraldTertiaryOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Status Filter Chips with Live Count Badges
                    item(key = "filter_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("gig_tracker_filter_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GigLeaseFilterChip.entries.forEach { chip ->
                                val isSelected = chip == selectedFilter
                                val count = counts.countFor(chip)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedFilterName = chip.name },
                                    label = {
                                        Text(
                                            text = "${chip.label} ($count)",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CobaltContainer,
                                        selectedLabelColor = CobaltOnContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("gig_tracker_chip_${chip.key.lowercase()}")
                                )
                            }
                        }
                    }

                    when (applicationsState) {
                        is UiState.Loading -> {
                            item(key = "loading") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = CobaltPrimary,
                                            trackColor = CobaltContainer
                                        )
                                        Text(
                                            text = "Loading real-time application status...",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        is UiState.Error -> {
                            item(key = "error") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = AmberSecondaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = AmberSecondary
                                            )
                                            Text(
                                                text = "Could not sync applications",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = AmberSecondaryOnContainer
                                            )
                                        }
                                        Text(
                                            text = applicationsState.message,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = AmberSecondaryOnContainer
                                        )
                                        Button(
                                            onClick = onRetry,
                                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("gig_tracker_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Retry Sync")
                                        }
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            if (filteredApps.isEmpty()) {
                                item(key = "empty") {
                                    TrackerEmptyState(
                                        filter = selectedFilter,
                                        hasAnyApplications = applications.isNotEmpty(),
                                        onShowAll = { selectedFilterName = GigLeaseFilterChip.ALL.name },
                                        onStartNew = onStartNew
                                    )
                                }
                            } else {
                                items(
                                    items = filteredApps,
                                    key = { "tracker_${it.effectiveId()}" }
                                ) { app ->
                                    val appId = app.effectiveId()
                                    val isExpanded = appId in expandedIds
                                    GigLeaseTrackingCard(
                                        application = app,
                                        expanded = isExpanded,
                                        nf = nf,
                                        onToggleExpanded = {
                                            expandedIds = if (isExpanded) {
                                                expandedIds - appId
                                            } else {
                                                expandedIds + appId
                                            }
                                        },
                                        onOpen = { onOpenApplication(app) },
                                        onOpenPickupPayments = { onOpenPickupPayments(app) },
                                        onDuplicate = { onDuplicateAsDraft(app) },
                                        onWithdrawClick = { pendingWithdraw = app },
                                        onDeleteClick = { pendingDelete = app }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom compliance note
                    item(key = "compliance_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = "Lease-to-own program, not a loan or traditional sale. Driver's license numbers and photo uploads are kept private in your owner-scoped account and hidden from this summary view.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    pendingWithdraw?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingWithdraw = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = AmberSecondary
                )
            },
            title = {
                Text(
                    text = "Withdraw application?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            },
            text = {
                Text(
                    text = "This removes \"${target.vehicleTitle.ifBlank { "General Pre-Approval" }}\" from active review. Your record stays saved under Withdrawn so you can start a new copy anytime.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onWithdrawApplication(target)
                        pendingWithdraw = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_tracker_confirm_withdraw_button")
                ) {
                    Text("Withdraw", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingWithdraw = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Active")
                }
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Delete draft?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            },
            text = {
                Text(
                    text = "Permanently delete your draft for \"${target.vehicleTitle.ifBlank { "General Pre-Approval" }}\"? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDraft(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_tracker_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = fg.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GigLeaseTrackingCard(
    application: GigLeaseApplication,
    expanded: Boolean,
    nf: NumberFormat,
    onToggleExpanded: () -> Unit,
    onOpen: () -> Unit,
    onOpenPickupPayments: () -> Unit,
    onDuplicate: () -> Unit,
    onWithdrawClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val status = application.effectiveStatus()
    val plan = application.effectivePlan()
    val timeline = remember(application) { GigLeaseTrackingEngine.buildTimeline(application) }
    val animatedProgress by animateFloatAsState(
        targetValue = timeline.progressFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "gig_tracker_progress_${application.effectiveId()}"
    )

    val (accent, containerBg, containerFg) = when (timeline.tone) {
        GigLeaseTimelineTone.EMERALD -> Triple(EmeraldTertiary, EmeraldTertiaryContainer, EmeraldTertiaryOnContainer)
        GigLeaseTimelineTone.AMBER -> Triple(AmberSecondary, AmberSecondaryContainer, AmberSecondaryOnContainer)
        GigLeaseTimelineTone.COBALT -> Triple(CobaltPrimary, CobaltContainer, CobaltOnContainer)
        GigLeaseTimelineTone.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_tracker_card_${application.effectiveId()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = application.vehicleTitle.ifBlank { "General Pre-Approval" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${plan.title} · Updated ${
                            GigLeaseTrackingEngine.formatRelativeUpdated(
                                application.updatedAt ?: application.createdAt
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PlusJakartaSansFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = containerBg
                ) {
                    Text(
                        text = status.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = containerFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 4-Stage Review Timeline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = timeline.headline,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accent
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                TimelineStepRow(timeline = timeline, accent = accent)
            }

            // Reviewer Note Callout (when present)
            val note = application.reviewerNote?.takeIf { it.isNotBlank() }
            if (note != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PlusJakartaSansFontFamily
                            ),
                            color = containerFg
                        )
                    }
                }
            }

            // Expandable Verification & Fee Breakdown
            TextButton(
                onClick = onToggleExpanded,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gig_tracker_details_toggle_${application.effectiveId()}")
            ) {
                Text(
                    text = if (expanded) "Hide verification & fee breakdown" else "Verification & Due-at-Pickup breakdown",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CobaltPrimary
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = "Verification Checklist",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    VerificationRow(
                        label = "Driver's License photo attached",
                        verified = !application.licensePhotoBase64.isNullOrBlank(),
                        trailing = if (!application.licensePhotoBase64.isNullOrBlank()) "Attached" else "Missing"
                    )
                    VerificationRow(
                        label = "MVR screening consent",
                        verified = application.mvrConsentAccepted,
                        trailing = application.effectiveMvrStatus().replace('_', ' ').lowercase(Locale.US)
                            .replaceFirstChar { it.titlecase(Locale.US) }
                    )
                    VerificationRow(
                        label = "Gig platform approval proof",
                        verified = application.backgroundCheckFeeWaived,
                        trailing = if (application.backgroundCheckFeeWaived) "$40 waived" else "$40 fee applies"
                    )
                    VerificationRow(
                        label = "Rideshare insurance acknowledged",
                        verified = application.rideshareEndorsementAcknowledged,
                        trailing = if (application.rideshareEndorsementAcknowledged) "Signed" else "Pending"
                    )
                    VerificationRow(
                        label = "6-month minimum lease term",
                        verified = application.sixMonthMinimumAcknowledged,
                        trailing = if (application.sixMonthMinimumAcknowledged) "Signed" else "Pending"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CobaltContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Due at Pickup Ledger",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CobaltOnContainer
                            )
                            LedgerLine("First period payment", nf.format(application.firstPeriodUsd))
                            LedgerLine("Refundable security deposit", nf.format(application.refundableDepositUsd))
                            LedgerLine(
                                label = "Background check fee",
                                value = if (application.backgroundCheckFeeWaived) "$0 (Waived)" else nf.format(application.backgroundCheckFeeUsd)
                            )
                            HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.2f))
                            LedgerLine(
                                label = "Total Due at Pickup",
                                value = nf.format(application.totalDueAtPickupUsd),
                                emphasized = true
                            )
                        }
                    }
                }
            }

            // Contextual Driver Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    GigLeaseApplicationStatus.DRAFT -> {
                        Button(
                            onClick = onOpen,
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_resume_${application.effectiveId()}")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Resume Draft")
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gig_tracker_delete_${application.effectiveId()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete draft application",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    GigLeaseApplicationStatus.ACTION_NEEDED -> {
                        Button(
                            onClick = onOpen,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_edit_resubmit_${application.effectiveId()}")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit & Resubmit", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onWithdrawClick,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_withdraw_${application.effectiveId()}")
                        ) {
                            Text("Withdraw")
                        }
                    }

                    GigLeaseApplicationStatus.SUBMITTED -> {
                        OutlinedButton(
                            onClick = onOpen,
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_view_${application.effectiveId()}")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("View Summary", color = CobaltPrimary)
                        }
                        OutlinedButton(
                            onClick = onWithdrawClick,
                            border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_withdraw_${application.effectiveId()}")
                        ) {
                            Text("Withdraw", color = AmberSecondary)
                        }
                    }

                    GigLeaseApplicationStatus.APPROVED -> {
                        Button(
                            onClick = onOpenPickupPayments,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_pickup_payments_${application.effectiveId()}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pickup & Payments", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onOpen,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_view_${application.effectiveId()}")
                        ) {
                            Text("Details")
                        }
                    }

                    GigLeaseApplicationStatus.WITHDRAWN -> {
                        OutlinedButton(
                            onClick = onOpen,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_view_${application.effectiveId()}")
                        ) {
                            Text("View Details")
                        }
                        Button(
                            onClick = onDuplicate,
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("gig_tracker_duplicate_${application.effectiveId()}")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Copy")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineStepRow(
    timeline: GigLeaseTimelineState,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        timeline.steps.forEach { step ->
            val dotColor = when {
                step.completed -> accent
                step.current -> accent
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (step.completed) dotColor else dotColor.copy(alpha = if (step.current) 0.55f else 0.35f)
                        )
                )
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = if (step.completed || step.current) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (step.completed || step.current) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VerificationRow(
    label: String,
    verified: Boolean,
    trailing: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
                contentDescription = null,
                tint = if (verified) EmeraldTertiary else AmberSecondary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (verified) EmeraldTertiary else AmberSecondary
        )
    }
}

@Composable
private fun LedgerLine(
    label: String,
    value: String,
    emphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) {
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                )
            },
            color = if (emphasized) CobaltOnContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (emphasized) {
                MaterialTheme.typography.titleSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            color = if (emphasized) CobaltPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TrackerEmptyState(
    filter: GigLeaseFilterChip,
    hasAnyApplications: Boolean,
    onShowAll: () -> Unit,
    onStartNew: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_tracker_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = CobaltContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(26.dp)
                )
            }
            Text(
                text = if (hasAnyApplications) {
                    "No ${filter.label.lowercase(Locale.US)} applications"
                } else {
                    "No applications yet"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (hasAnyApplications) {
                    "Switch back to All to view every draft, submitted, approved, or withdrawn application."
                } else {
                    "Start a Rent-to-Own & Gig-Approval application to track live review progress here."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasAnyApplications) {
                OutlinedButton(
                    onClick = onShowAll,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_tracker_show_all_button")
                ) {
                    Text("Show All Applications")
                }
            } else {
                Button(
                    onClick = onStartNew,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_tracker_empty_start_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start Application")
                }
            }
        }
    }
}
