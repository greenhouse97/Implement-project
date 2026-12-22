package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GigLeaseHubCard(
    applicationsState: UiState<List<GigLeaseApplication>>,
    onOpenTracker: () -> Unit,
    onStartNew: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDisclosure by rememberSaveable { mutableStateOf(false) }
    val applications = (applicationsState as? UiState.Success)?.data.orEmpty()
    val counts = remember(applications) { GigLeaseTrackingEngine.computeCounts(applications) }
    val topApp = remember(applications) { GigLeaseTrackingEngine.topPriorityApplication(applications) }
    val hasActiveReview = remember(applications) { GigLeaseTrackingEngine.hasActiveLiveReview(applications) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gig_lease_hub_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.24f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        shape = RoundedCornerShape(12.dp),
                        color = CobaltContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = CobaltPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Rent-to-Own Tracker",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Live review status for gig-lease applications",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PlusJakartaSansFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (hasActiveReview) {
                    LiveSyncDotBadge()
                }
            }

            when (applicationsState) {
                is UiState.Loading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp)),
                            color = CobaltPrimary,
                            trackColor = CobaltContainer
                        )
                        Text(
                            text = "Syncing your applications...",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PlusJakartaSansFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberSecondaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = AmberSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = applicationsState.message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily
                                ),
                                color = AmberSecondaryOnContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_lease_hub_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (applications.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CobaltContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "\$0 credit check · \$0 traditional down · \$0 buyout",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = CobaltOnContainer
                                    )
                                }
                                Text(
                                    text = "Actual due at pickup starts at \$645 (first week + \$250 refundable deposit), plus \$40 background check unless waived with gig approval proof.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (counts.actionNeededCount > 0) {
                                CountPill("${counts.actionNeededCount} Action Needed", AmberSecondaryContainer, AmberSecondaryOnContainer)
                            }
                            if (counts.inReviewCount > 0) {
                                CountPill("${counts.inReviewCount} In Review", CobaltContainer, CobaltOnContainer)
                            }
                            if (counts.approvedCount > 0) {
                                CountPill("${counts.approvedCount} Approved", EmeraldTertiaryContainer, EmeraldTertiaryOnContainer)
                            }
                            if (counts.draftCount > 0) {
                                CountPill("${counts.draftCount} Draft", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (counts.withdrawnCount > 0) {
                                CountPill("${counts.withdrawnCount} Withdrawn", MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (topApp != null) {
                            val timeline = remember(topApp) { GigLeaseTrackingEngine.buildTimeline(topApp) }
                            val accentColor = when (timeline.tone) {
                                GigLeaseTimelineTone.EMERALD -> EmeraldTertiary
                                GigLeaseTimelineTone.AMBER -> AmberSecondary
                                GigLeaseTimelineTone.COBALT -> CobaltPrimary
                                GigLeaseTimelineTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gig_lease_hub_top_preview")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = topApp.vehicleTitle.ifBlank { "General Pre-Approval" },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = GigLeaseTrackingEngine.formatRelativeUpdated(
                                                topApp.updatedAt ?: topApp.createdAt
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = timeline.headline,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = accentColor
                                    )
                                    LinearProgressIndicator(
                                        progress = { timeline.progressFraction },
                                        color = accentColor,
                                        trackColor = accentColor.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (applications.isEmpty()) {
                TextButton(
                    onClick = { showDisclosure = !showDisclosure },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_lease_hub_disclosure_toggle")
                ) {
                    AnimatedExpandChevron(
                        expanded = showDisclosure,
                        tint = CobaltPrimary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (showDisclosure) "Hide lease disclosure" else "Lease-to-own & privacy notice",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CobaltPrimary
                    )
                }
                AnimatedVisibility(
                    visible = showDisclosure,
                    enter = eligibilityExpandTransition(),
                    exit = eligibilityCollapseTransition()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = CobaltPrimary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "This is a lease-to-own program, not a loan or traditional car sale. Driver's license photos and MVR consents are stored strictly in your private owner-scoped account and never shared on public listings.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PlusJakartaSansFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (applications.isEmpty()) {
                Button(
                    onClick = onStartNew,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("gig_lease_hub_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Start Rent-to-Own Application",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenTracker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("gig_lease_hub_open_tracker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Open Tracker",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onStartNew,
                        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gig_lease_hub_start_button")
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
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountPill(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun LiveSyncDotBadge(label: String = "Live") {
    val transition = rememberInfiniteTransition(label = "gig_live_sync")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gig_live_pulse"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = EmeraldTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(EmeraldTertiary)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = EmeraldTertiaryOnContainer
            )
        }
    }
}

internal fun eligibilityExpandTransition() =
    expandVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeIn(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

internal fun eligibilityCollapseTransition() =
    shrinkVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    ) + fadeOut(
        animationSpec = spring(stiffness = Spring.StiffnessMedium)
    )

@Composable
internal fun AnimatedExpandChevron(
    expanded: Boolean,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = expanded,
        animationSpec = tween(durationMillis = 200),
        label = "expand_chevron_crossfade"
    ) { isExpanded ->
        Icon(
            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

