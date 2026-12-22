package com.example.ui.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.ListingCoachAssessment
import com.example.data.model.ListingCoachChecklistItem
import com.example.data.model.ListingCoachEngine
import com.example.data.model.ListingCoachFieldTarget
import com.example.data.model.ListingCoachInput
import com.example.data.model.ListingReadinessLevel
import com.example.data.model.LocalPriceComparisonResult
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ListingCoachCard(
    assessment: ListingCoachAssessment,
    priceComparison: LocalPriceComparisonResult,
    onJumpToField: (ListingCoachFieldTarget) -> Unit,
    onOpenBuyerPreview: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveDraft: (() -> Unit)? = null,
    draftSavedMessage: String? = null,
    isBusy: Boolean = false,
    quickEditMode: Boolean = false
) {
    var checklistExpanded by remember { mutableStateOf(!quickEditMode) }
    var showCalculationInfo by remember { mutableStateOf(false) }

    val badgeContainer = when (assessment.readinessLevel) {
        ListingReadinessLevel.ALL_FIELDS_FILLED -> MaterialTheme.colorScheme.primaryContainer
        ListingReadinessLevel.NEARLY_COMPLETE -> MaterialTheme.colorScheme.tertiaryContainer
        ListingReadinessLevel.GOOD_START -> MaterialTheme.colorScheme.secondaryContainer
        ListingReadinessLevel.EARLY_DRAFT -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeContent = when (assessment.readinessLevel) {
        ListingReadinessLevel.ALL_FIELDS_FILLED -> MaterialTheme.colorScheme.onPrimaryContainer
        ListingReadinessLevel.NEARLY_COMPLETE -> MaterialTheme.colorScheme.onTertiaryContainer
        ListingReadinessLevel.GOOD_START -> MaterialTheme.colorScheme.onSecondaryContainer
        ListingReadinessLevel.EARLY_DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_coach_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Readiness Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.listing_coach_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = stringResource(R.string.listing_coach_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = badgeContainer,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("listing_coach_readiness_badge")
                ) {
                    Text(
                        text = "${assessment.completedCount}/${assessment.totalCount} · ${assessment.readinessPercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Progress Bar & Readiness Label
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Field completeness: ${assessment.readinessLevel.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("listing_coach_readiness_label")
                    )
                    TextButton(
                        onClick = { showCalculationInfo = !showCalculationInfo },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("listing_coach_how_calculated_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("How it works")
                    }
                }
                LinearProgressIndicator(
                    progress = {
                        (assessment.completedCount.toFloat() / assessment.totalCount.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = assessment.readinessLevel.encouragingHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Always render brief transparency note, plus full breakdown when expanded
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("listing_coach_calculation_note")
            ) {
                Text(
                    text = if (showCalculationInfo) {
                        assessment.calculationExplanation
                    } else {
                        stringResource(
                            R.string.listing_coach_calculation_note,
                            assessment.completedCount,
                            assessment.totalCount,
                            assessment.readinessPercent
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Checklist Header Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { checklistExpanded = !checklistExpanded }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("listing_coach_checklist_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val missingCount = (assessment.totalCount - assessment.completedCount).coerceAtLeast(0)
                Text(
                    text = if (missingCount == 0) {
                        "Completeness Checklist (all ${assessment.totalCount} filled)"
                    } else {
                        "Completeness Checklist ($missingCount remaining)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = if (checklistExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = if (checklistExpanded) {
                        "Collapse checklist"
                    } else {
                        "Expand checklist"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = checklistExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val orderedItems = remember(assessment.items) {
                        assessment.items.sortedBy { it.isCompleted }
                    }
                    orderedItems.forEach { item ->
                        ListingCoachChecklistRow(
                            item = item,
                            quickEditMode = quickEditMode,
                            onJump = { onJumpToField(item.target) }
                        )
                    }
                }
            }

            // Local Price Comparison Section
            LocalPriceComparisonSection(comparison = priceComparison)

            if (!draftSavedMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_coach_draft_saved_banner")
                ) {
                    Text(
                        text = draftSavedMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Actions: Buyer Preview & Optional Save Draft (non-blocking)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenBuyerPreview,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("coach_buyer_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Preview,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.listing_coach_preview_buyer))
                }
                if (onSaveDraft != null) {
                    OutlinedButton(
                        onClick = onSaveDraft,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("coach_save_draft_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.listing_coach_save_draft))
                    }
                }
            }
        }
    }
}

@Composable
private fun ListingCoachChecklistRow(
    item: ListingCoachChecklistItem,
    quickEditMode: Boolean,
    onJump: () -> Unit
) {
    val canJumpHere = !quickEditMode || item.editableInQuickEdit
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (item.isCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (item.isCompleted) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = if (item.isCompleted) "Completed" else "Incomplete",
                tint = if (item.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (quickEditMode && !item.editableInQuickEdit && !item.isCompleted) {
                        "${item.statusText} (set when creating listing)"
                    } else {
                        item.statusText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canJumpHere) {
                TextButton(
                    onClick = onJump,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("coach_jump_${item.target.name.lowercase()}")
                ) {
                    Text(item.actionLabel)
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalPriceComparisonSection(
    comparison: LocalPriceComparisonResult
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .testTag("listing_coach_price_comparison")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.listing_coach_price_comp_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            when (comparison) {
                is LocalPriceComparisonResult.NeedsMakeModelYear -> {
                    Text(
                        text = "Enter make, model, and year to check comparable active listings in your area.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is LocalPriceComparisonResult.InsufficientComparables -> {
                    Text(
                        text = "Too few local comparisons yet (${comparison.foundCount} of ${comparison.requiredCount} required active listings ${comparison.scopeLabel}). No price range shown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is LocalPriceComparisonResult.Available -> {
                    Text(
                        text = "${Formatters.price(comparison.minPriceUsd)} – ${Formatters.price(comparison.maxPriceUsd)} (Median ${Formatters.price(comparison.medianPriceUsd)})",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Source: ${comparison.sourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!comparison.sellerPriceComparisonText.isNullOrBlank()) {
                        Text(
                            text = comparison.sellerPriceComparisonText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.listing_coach_price_comp_never_auto),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingBuyerPreviewDialog(
    input: ListingCoachInput,
    onDismiss: () -> Unit
) {
    val previewCar = remember(input) {
        ListingCoachEngine.buildBuyerPreviewListing(input)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .testTag("listing_buyer_preview_dialog")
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.listing_coach_buyer_preview_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.listing_coach_buyer_preview_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("buyer_preview_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close buyer preview"
                        )
                    }
                }

                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.listing_coach_buyer_preview_card_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    CarListingCard(
                        listing = previewCar,
                        distanceMiles = 0.0,
                        isFavorite = false,
                        onToggleFavorite = {},
                        onClick = {}
                    )

                    HorizontalDivider()

                    Text(
                        text = stringResource(R.string.listing_coach_buyer_preview_detail_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CarPhoto(
                                imageKey = previewCar.imageKey,
                                photoBase64 = previewCar.photoBase64,
                                contentDescription = previewCar.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = previewCar.city,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = previewCar.condition,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = previewCar.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (previewCar.price > 0L) Formatters.price(previewCar.price) else "Price not set",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            val specSummary = buildString {
                                append(if (input.mileage != null) Formatters.mileage(previewCar.mileage) else "Mileage not set")
                                append(" · ${previewCar.bodyType} · ${previewCar.fuelType} · ${previewCar.transmission}")
                                if (!previewCar.drivetrain.isNullOrBlank()) append(" · ${previewCar.drivetrain}")
                                if (previewCar.mpgCombined != null) {
                                    val unit = if (previewCar.fuelType.equals("Electric", ignoreCase = true)) "MPGe" else "MPG"
                                    append(" · ${previewCar.mpgCombined} $unit")
                                }
                                if (!previewCar.color.isNullOrBlank()) append(" · ${previewCar.color}")
                            }
                            Text(
                                text = specSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!previewCar.vin.isNullOrBlank()) {
                                Text(
                                    text = "VIN: ${previewCar.vin}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Seller Notes",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = previewCar.description.ifBlank {
                                        "No seller notes entered yet. Buyers see your maintenance history and condition notes here."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (previewCar.description.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.accepted_payment_methods),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    previewCar.effectivePaymentMethods().forEach { method ->
                                        Surface(
                                            shape = RoundedCornerShape(50.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = method,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("buyer_preview_close_button")
                ) {
                    Text("Close Preview")
                }
            }
        }
    }
}
