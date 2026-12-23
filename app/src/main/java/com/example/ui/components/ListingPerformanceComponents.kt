package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.ListingPerformanceItem
import com.example.data.model.PerformanceSuggestion
import com.example.data.model.PerformanceSuggestionAction
import com.example.data.model.PerformanceTimeRange
import com.example.data.model.PerformanceTrend
import com.example.data.model.PriceAdjustmentSuggestion
import com.example.data.model.SellerPerformanceDashboardData
import com.example.data.model.UiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ListingPerformanceSummaryCard(
    dashboardState: UiState<SellerPerformanceDashboardData>,
    selectedRange: PerformanceTimeRange,
    onOpenDashboard: () -> Unit,
    onRetry: () -> Unit,
    onCreateListing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_performance_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.listing_perf_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${selectedRange.label} · ${stringResource(R.string.listing_perf_subtitle)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onOpenDashboard,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("listing_performance_open_button")
                ) {
                    Text(stringResource(R.string.listing_perf_open_dashboard))
                }
            }

            when (dashboardState) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("listing_performance_summary_loading")
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Loading buyer interest metrics…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("listing_performance_summary_error")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = dashboardState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("listing_performance_summary_retry")
                            ) {
                                Text(stringResource(R.string.listing_perf_retry))
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val data = dashboardState.data
                    if (data.activeListingsCount == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("listing_performance_summary_empty"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.listing_perf_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = onCreateListing,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("+ List a Car")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PerformanceMetricChip(
                                icon = Icons.Outlined.Visibility,
                                label = "Views",
                                value = data.totalViews.toString(),
                                modifier = Modifier.weight(1f),
                                testTag = "perf_summary_views"
                            )
                            PerformanceMetricChip(
                                icon = Icons.Outlined.BookmarkBorder,
                                label = "Saves",
                                value = data.totalCurrentSaves.toString(),
                                modifier = Modifier.weight(1f),
                                testTag = "perf_summary_saves"
                            )
                            PerformanceMetricChip(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                label = "Inquiries",
                                value = data.totalInquiries.toString(),
                                highlight = data.totalAwaitingReply > 0,
                                modifier = Modifier.weight(1f),
                                testTag = "perf_summary_inquiries"
                            )
                        }
                        if (data.totalAwaitingReply > 0) {
                            Text(
                                text = "${data.totalAwaitingReply} inquiry ${if (data.totalAwaitingReply == 1) "thread is" else "threads are"} awaiting your reply.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (data.hasLimitedOverallData) {
                            Text(
                                text = "Limited activity so far — open dashboard for checklist tips and tracking scope.",
                                style = MaterialTheme.typography.bodySmall,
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
fun ListingPerformanceDashboardDialog(
    dashboardState: UiState<SellerPerformanceDashboardData>,
    selectedRange: PerformanceTimeRange,
    onSelectRange: (PerformanceTimeRange) -> Unit,
    onRetry: () -> Unit,
    onEditListing: (CarListing) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenInbox: () -> Unit,
    onCreateListing: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .widthIn(max = 640.dp)
                .testTag("listing_performance_dashboard_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.listing_perf_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Private seller-only analytics for your active listings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("listing_performance_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.listing_perf_close)
                        )
                    }
                }

                // Time Range Selector
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .testTag("listing_performance_time_range_selector")
                ) {
                    PerformanceTimeRange.entries.forEachIndexed { index, range ->
                        SegmentedButton(
                            selected = selectedRange == range,
                            onClick = { onSelectRange(range) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = PerformanceTimeRange.entries.size
                            ),
                            modifier = Modifier.testTag("perf_range_${range.name.lowercase()}")
                        ) {
                            Text(range.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

                when (dashboardState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("listing_performance_dashboard_loading"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Loading seller performance metrics…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                                .testTag("listing_performance_dashboard_error"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Unable to load listing performance",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = dashboardState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("listing_performance_dashboard_retry")
                                ) {
                                    Text(stringResource(R.string.listing_perf_retry))
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        val data = dashboardState.data
                        if (data.activeListingsCount == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                                    .testTag("listing_performance_dashboard_empty"),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.BarChart,
                                    title = stringResource(R.string.listing_perf_empty_title),
                                    subtitle = stringResource(R.string.listing_perf_empty_subtitle),
                                    action = {
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onCreateListing()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Post Your Car")
                                        }
                                    }
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("listing_performance_list"),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Portfolio Totals Card
                                item(key = "portfolio_totals") {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 1.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Active Portfolio · ${data.activeListingsCount} ${if (data.activeListingsCount == 1) "vehicle" else "vehicles"} (${data.timeRange.label})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                PerformanceMetricChip(
                                                    icon = Icons.Outlined.Visibility,
                                                    label = "Unique Views",
                                                    value = data.totalViews.toString(),
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "perf_portfolio_views"
                                                )
                                                PerformanceMetricChip(
                                                    icon = Icons.Outlined.BookmarkBorder,
                                                    label = if (data.timeRange == PerformanceTimeRange.ALL_TIME) "Saves" else "Saves (${data.timeRange.shortLabel} / Total)",
                                                    value = if (data.timeRange == PerformanceTimeRange.ALL_TIME) {
                                                        data.totalCurrentSaves.toString()
                                                    } else {
                                                        "${data.totalSavesInRange} / ${data.totalCurrentSaves}"
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "perf_portfolio_saves"
                                                )
                                                PerformanceMetricChip(
                                                    icon = Icons.Outlined.ChatBubbleOutline,
                                                    label = "Inquiries",
                                                    value = data.totalInquiries.toString(),
                                                    highlight = data.totalAwaitingReply > 0,
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "perf_portfolio_inquiries"
                                                )
                                            }
                                            if (data.totalAwaitingReply > 0) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${data.totalAwaitingReply} buyer inquiry awaiting reply",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onOpenInbox()
                                                        },
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("perf_portfolio_open_inbox")
                                                    ) {
                                                        Text("Reply in Inbox")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Privacy & Non-Automation Disclosure
                                item(key = "privacy_disclosure") {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = stringResource(R.string.listing_perf_privacy_note),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = stringResource(R.string.listing_perf_non_auto_note),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                // Per-Listing Cards
                                items(data.items, key = { "perf_${it.listing.id}" }) { item ->
                                    ListingPerformanceDetailCard(
                                        item = item,
                                        timeRange = data.timeRange,
                                        onEditListing = { onEditListing(item.listing) },
                                        onOpenListing = {
                                            onDismiss()
                                            onOpenListing(item.listing.id)
                                        },
                                        onOpenInbox = {
                                            onDismiss()
                                            onOpenInbox()
                                        }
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

@Composable
private fun ListingPerformanceDetailCard(
    item: ListingPerformanceItem,
    timeRange: PerformanceTimeRange,
    onEditListing: () -> Unit,
    onOpenListing: () -> Unit,
    onOpenInbox: () -> Unit
) {
    val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_listing_card_${item.listing.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${currencyFmt.format(item.listing.price)} · ${item.listing.city} · ${item.coachAssessment.completedCount}/${item.coachAssessment.totalCount} details",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.hasLimitedData) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("perf_limited_badge_${item.listing.id}")
                    ) {
                        Text(
                            text = stringResource(R.string.listing_perf_limited_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PerformanceMetricChip(
                    icon = Icons.Outlined.Visibility,
                    label = if (item.uniqueViewDaysCount > 0) {
                        "Views (${item.uniqueViewDaysCount}d)"
                    } else {
                        "Unique Views"
                    },
                    value = item.viewsCount.toString(),
                    modifier = Modifier.weight(1f),
                    testTag = "perf_views_${item.listing.id}"
                )
                PerformanceMetricChip(
                    icon = Icons.Outlined.BookmarkBorder,
                    label = if (timeRange == PerformanceTimeRange.ALL_TIME) {
                        "Active Saves"
                    } else {
                        "Saves (${timeRange.shortLabel})"
                    },
                    value = if (timeRange == PerformanceTimeRange.ALL_TIME) {
                        item.totalCurrentSavesCount.toString()
                    } else {
                        "${item.savesInRangeCount} (${item.totalCurrentSavesCount} total)"
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "perf_saves_${item.listing.id}"
                )
                PerformanceMetricChip(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = if (item.awaitingReplyCount > 0) {
                        "Inquiries (${item.awaitingReplyCount} new)"
                    } else {
                        "Inquiries"
                    },
                    value = item.inquiriesCount.toString(),
                    highlight = item.awaitingReplyCount > 0,
                    modifier = Modifier.weight(1f),
                    testTag = "perf_inquiries_${item.listing.id}"
                )
            }

            // Trend Row
            TrendSummaryBanner(
                trend = item.trend,
                listingId = item.listing.id
            )

            // Non-Automated Price Adjustment Suggestion (Comps & View Velocity)
            item.priceAdjustmentSuggestion?.let { priceSuggestion ->
                PriceAdjustmentSuggestionCard(
                    suggestion = priceSuggestion,
                    listingId = item.listing.id,
                    onReviewPrice = onEditListing
                )
            }

            // Limited / New / Pre-tracking Data Note
            if (!item.dataNotice.isNullOrBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.testTag("perf_notice_${item.listing.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = item.dataNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Actionable Non-Automated Suggestions
            if (item.suggestions.isNotEmpty()) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Practical Next Steps (Optional)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    item.suggestions.forEach { suggestion ->
                        SuggestionRow(
                            suggestion = suggestion,
                            onAction = { action ->
                                when (action) {
                                    PerformanceSuggestionAction.EDIT_LISTING -> onEditListing()
                                    PerformanceSuggestionAction.OPEN_INBOX -> onOpenInbox()
                                    PerformanceSuggestionAction.VIEW_LISTING -> onOpenListing()
                                }
                            }
                        )
                    }
                }
            }

            // Quick Links
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenListing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("perf_view_listing_${item.listing.id}")
                ) {
                    Text("View Listing")
                }
                FilledTonalButton(
                    onClick = onEditListing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("perf_edit_listing_${item.listing.id}")
                ) {
                    Text("Edit & Coach")
                }
            }
        }
    }
}

@Composable
private fun PerformanceMetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    testTag: String = ""
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = modifier.then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrendSummaryBanner(
    trend: PerformanceTrend,
    listingId: String
) {
    val (bgColor, fgColor, icon, text) = when (trend) {
        is PerformanceTrend.Available -> {
            val container = when {
                trend.isPositive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                trend.isFlat -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
            }
            val content = when {
                trend.isPositive -> MaterialTheme.colorScheme.primary
                trend.isFlat -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onTertiaryContainer
            }
            val ic = when {
                trend.isPositive -> Icons.AutoMirrored.Rounded.TrendingUp
                trend.isFlat -> Icons.AutoMirrored.Rounded.TrendingFlat
                else -> Icons.AutoMirrored.Rounded.TrendingDown
            }
            Quadruple(container, content, ic, "${trend.summary} (simple comparison, not statistically significant)")
        }
        is PerformanceTrend.LimitedData -> {
            Quadruple(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Outlined.Info,
                trend.reason
            )
        }
        is PerformanceTrend.Unavailable -> {
            Quadruple(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Outlined.Info,
                trend.reason
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_trend_${listingId}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fgColor
            )
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: PerformanceSuggestion,
    onAction: (PerformanceSuggestionAction) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_suggestion_${suggestion.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = suggestion.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val actionType = suggestion.actionType
            val actionLabel = suggestion.actionLabel
            if (actionType != null && !actionLabel.isNullOrBlank()) {
                TextButton(
                    onClick = { onAction(actionType) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("perf_suggestion_action_${suggestion.id}")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun PriceAdjustmentSuggestionCard(
    suggestion: PriceAdjustmentSuggestion,
    listingId: String,
    onReviewPrice: () -> Unit
) {
    val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perf_price_suggestion_${listingId}")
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
                    text = stringResource(R.string.listing_perf_price_suggestion_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("perf_velocity_${listingId}")
                ) {
                    Text(
                        text = "${suggestion.demandLevel} · ${suggestion.velocityLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "${currencyFmt.format(suggestion.suggestedLowUsd)} – ${currencyFmt.format(suggestion.suggestedHighUsd)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Local median ${currencyFmt.format(suggestion.compMedianUsd)} · ${suggestion.comparableCount} active comps (range ${currencyFmt.format(suggestion.compMinUsd)}–${currencyFmt.format(suggestion.compMaxUsd)})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = suggestion.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.listing_perf_price_suggestion_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onReviewPrice,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("perf_review_price_${listingId}")
                ) {
                    Text(stringResource(R.string.listing_perf_price_suggestion_review_cta))
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
