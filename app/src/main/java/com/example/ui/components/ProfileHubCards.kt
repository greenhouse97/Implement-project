package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.Conversation
import com.example.data.model.EditableGallerySlot
import com.example.data.model.FavoriteListing
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.ListingCoachEngine
import com.example.data.model.ListingCoachFieldTarget
import com.example.data.model.MarketplaceConstants
import com.example.data.model.SavedSearch
import com.example.data.model.toCoachInput
import kotlinx.coroutines.launch

object ProfileHubHelpers {
    /**
     * Returns conversations received by the user: any inquiry on listings they are selling
     * plus any thread where the other participant sent the most recent message.
     */
    fun filterReceivedMessages(
        conversations: List<Conversation>,
        currentUserId: String
    ): List<Conversation> {
        return conversations
            .filter { conv ->
                conv.sellerId == currentUserId ||
                    (conv.lastSenderId.isNotBlank() && conv.lastSenderId != currentUserId)
            }
            .sortedWith(
                compareByDescending<Conversation> {
                    it.lastSenderId.isNotBlank() && it.lastSenderId != currentUserId
                }.thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            )
    }

    fun validateListingEditInput(
        priceText: String,
        mileageText: String,
        description: String
    ): String? {
        val price = priceText.trim().toLongOrNull()
        val mileage = mileageText.trim().toLongOrNull()
        return when {
            price == null || price !in 100L..10000000L -> "Price must be between $100 and $10,000,000."
            mileage == null || mileage !in 0L..2000000L -> "Mileage must be between 0 and 2,000,000."
            description.trim().isEmpty() -> "Seller description cannot be empty."
            else -> null
        }
    }

    fun formatSavedSearchSummary(search: SavedSearch): String {
        return buildString {
            if (!search.locationLabel.isNullOrBlank()) {
                append("${search.locationLabel} (${search.radiusMiles} mi)")
            } else {
                append("Within ${search.radiusMiles} mi")
            }
            val makeModel = listOfNotNull(
                search.make?.takeIf { it.isNotBlank() },
                search.model?.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            if (makeModel.isNotBlank()) append(" · $makeModel")
            if (search.bodyType != "All") append(" · ${search.bodyType}")
            val minP = search.minPrice ?: 0L
            if (minP > 0L) {
                append(" · ${Formatters.price(minP)}–${Formatters.price(search.maxPrice)}")
            } else {
                append(" · Up to ${Formatters.price(search.maxPrice)}")
            }
            val maxMi = search.maxMileage
            if (maxMi != null && maxMi < 200000L) {
                append(" · ≤${Formatters.mileage(maxMi)}")
            }
            if (!search.transmission.isNullOrBlank()) append(" · ${search.transmission}")
            if (!search.drivetrain.isNullOrBlank()) append(" · ${search.drivetrain}")
            if (!search.fuelType.isNullOrBlank()) append(" · ${search.fuelType}")
            val minMpg = search.minMpg ?: 0L
            if (minMpg > 0L) append(" · ≥$minMpg MPG")
        }
    }
}

@Composable
fun ProfileSellerListingCard(
    car: CarListing,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onMarkSold: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = car.status == "active"
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isActive) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_listing_card_${car.id}")
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CarPhoto(
                    imageKey = car.imageKey,
                    photoBase64 = car.photoBase64,
                    contentDescription = car.title,
                    modifier = Modifier
                        .size(width = 92.dp, height = 68.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = car.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Text(
                                text = car.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${Formatters.price(car.price)} · ${Formatters.mileage(car.mileage)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = buildString {
                            append(car.city)
                            if (!car.drivetrain.isNullOrBlank()) append(" · ${car.drivetrain}")
                            append(" · ${car.transmission}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isActive) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("profile_edit_listing_${car.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    FilledTonalButton(
                        onClick = onMarkSold,
                        modifier = Modifier.testTag("profile_mark_sold_${car.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark Sold")
                    }
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("profile_delete_listing_${car.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun ProfileReceivedMessageCard(
    conv: Conversation,
    photoBase64: String?,
    currentUserId: String,
    onOpenThread: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSellerRole = conv.sellerId == currentUserId
    val senderName = if (isSellerRole) conv.buyerName else conv.sellerName
    val roleLabel = if (isSellerRole) "Buyer" else "Seller"
    val isIncomingLast = conv.lastSenderId.isNotBlank() && conv.lastSenderId != currentUserId

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isIncomingLast) 3.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_received_msg_${conv.id}")
            .clickable(onClick = onOpenThread)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarPhoto(
                imageKey = conv.listingImageKey,
                photoBase64 = photoBase64,
                contentDescription = conv.listingTitle,
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isIncomingLast) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(8.dp)
                            ) {}
                        }
                        Text(
                            text = "$senderName ($roleLabel)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isIncomingLast) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = Formatters.relativeTime(conv.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${conv.listingTitle} · ${Formatters.price(conv.listingPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (conv.lastSenderId == currentUserId) "You: ${conv.lastMessage}" else conv.lastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpenThread,
                modifier = Modifier.testTag("profile_reply_msg_${conv.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Reply")
            }
        }
    }
}

@Composable
fun ProfileSavedCarRow(
    fav: FavoriteListing,
    onOpenListing: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackPhotoBase64: String? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_saved_car_${fav.listingId}")
            .clickable(onClick = onOpenListing)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarPhoto(
                imageKey = fav.imageKey,
                photoBase64 = fav.photoBase64 ?: fallbackPhotoBase64,
                contentDescription = fav.title,
                modifier = Modifier
                    .size(width = 88.dp, height = 66.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fav.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${Formatters.price(fav.price)} · ${Formatters.mileage(fav.mileage)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = fav.city,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Remove from saved cars",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun ProfileSavedSearchRow(
    search: SavedSearch,
    onRunSearch: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_saved_search_${search.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = search.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ProfileHubHelpers.formatSavedSearchSummary(search),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = search.alertsEnabled,
                    onCheckedChange = onToggleAlerts,
                    modifier = Modifier.testTag("profile_search_alert_switch_${search.id}")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRunSearch,
                    modifier = Modifier.testTag("profile_run_search_${search.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View Matches")
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("profile_delete_search_${search.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditActiveListingDialog(
    listing: CarListing,
    onDismiss: () -> Unit,
    onSave: (price: Long, mileage: Long, condition: String, description: String, onComplete: (Boolean) -> Unit) -> Unit,
    allActiveListings: List<CarListing> = emptyList(),
    searchRadiusMiles: Int = ListingCoachEngine.DEFAULT_COMPARISON_RADIUS_MILES,
    onLoadGallerySlots: (suspend (listingId: String, coverPhotoBase64: String?) -> List<EditableGallerySlot>)? = null,
    onSaveWithGallery: ((price: Long, mileage: Long, condition: String, description: String, gallerySlots: List<EditableGallerySlot>, onComplete: (Boolean) -> Unit) -> Unit)? = null
) {
    var priceText by remember(listing.id) { mutableStateOf(listing.price.toString()) }
    var mileageText by remember(listing.id) { mutableStateOf(listing.mileage.toString()) }
    var condition by remember(listing.id) { mutableStateOf(listing.condition) }
    var description by remember(listing.id) { mutableStateOf(listing.description) }
    var gallerySlots by remember(listing.id) {
        mutableStateOf(
            GuidedPhotoSlotEngine.initialEditableSlots(coverPhotoBase64 = listing.photoBase64)
        )
    }
    var photosDirty by remember(listing.id) { mutableStateOf(false) }
    var loadingGallery by remember(listing.id) { mutableStateOf(onLoadGallerySlots != null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showBuyerPreview by remember { mutableStateOf(false) }

    LaunchedEffect(listing.id, onLoadGallerySlots) {
        if (onLoadGallerySlots != null) {
            loadingGallery = true
            val loaded = runCatching {
                onLoadGallerySlots(listing.id, listing.photoBase64)
            }.getOrNull()
            if (loaded != null) {
                gallerySlots = GuidedPhotoSlotEngine.normalizeSlots(loaded)
            }
            loadingGallery = false
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val priceMileageBringIntoView = remember { BringIntoViewRequester() }
    val descriptionBringIntoView = remember { BringIntoViewRequester() }
    val priceFocus = remember { FocusRequester() }
    val mileageFocus = remember { FocusRequester() }
    val descriptionFocus = remember { FocusRequester() }

    val effectiveCoverPhoto = remember(gallerySlots, listing.photoBase64) {
        GuidedPhotoSlotEngine.effectiveCoverPhotoBase64(gallerySlots, listing.photoBase64)
    }
    val coachInput = remember(listing, priceText, mileageText, condition, description, effectiveCoverPhoto) {
        listing.toCoachInput().copy(
            price = priceText.toLongOrNull(),
            mileage = mileageText.toLongOrNull(),
            condition = condition,
            description = description,
            hasPhoto = !effectiveCoverPhoto.isNullOrBlank(),
            photoBase64 = effectiveCoverPhoto
        )
    }
    val coachAssessment = remember(coachInput) {
        ListingCoachEngine.evaluate(coachInput)
    }
    val localPriceComparison = remember(allActiveListings, listing, priceText, searchRadiusMiles) {
        ListingCoachEngine.computeLocalPriceComparison(
            activeListings = allActiveListings,
            make = listing.make,
            model = listing.model,
            year = listing.year,
            cityLabel = listing.city,
            latitude = listing.latitude,
            longitude = listing.longitude,
            radiusMiles = searchRadiusMiles.coerceAtLeast(ListingCoachEngine.DEFAULT_COMPARISON_RADIUS_MILES),
            sellerPriceUsd = priceText.toLongOrNull(),
            excludeListingId = listing.id
        )
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.edit_listing_title),
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (loadingGallery) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Loading listing photo angles…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val photoCount = GuidedPhotoSlotEngine.populatedSlots(gallerySlots).size
                    GuidedPhotoSlotPickerRow(
                        slots = gallerySlots,
                        onSlotsChange = { nextSlots ->
                            gallerySlots = nextSlots
                            photosDirty = true
                        },
                        titleOverride = stringResource(R.string.guided_photos_edit_section, photoCount),
                        modifier = Modifier.testTag("edit_listing_photo_picker")
                    )

                    ListingCoachCard(
                        assessment = coachAssessment,
                        priceComparison = localPriceComparison,
                        quickEditMode = true,
                        onJumpToField = { target ->
                            coroutineScope.launch {
                                when (target) {
                                    ListingCoachFieldTarget.PRICE -> {
                                        priceMileageBringIntoView.bringIntoView()
                                        priceFocus.requestFocus()
                                    }
                                    ListingCoachFieldTarget.MILEAGE -> {
                                        priceMileageBringIntoView.bringIntoView()
                                        mileageFocus.requestFocus()
                                    }
                                    ListingCoachFieldTarget.DESCRIPTION -> {
                                        descriptionBringIntoView.bringIntoView()
                                        descriptionFocus.requestFocus()
                                    }
                                    else -> Unit
                                }
                            }
                        },
                        onOpenBuyerPreview = { showBuyerPreview = true },
                        isBusy = isSaving
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(priceMileageBringIntoView),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter(Char::isDigit).take(8) },
                            label = { Text("Price ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(priceFocus)
                                .testTag("edit_listing_price_input")
                        )
                        OutlinedTextField(
                            value = mileageText,
                            onValueChange = { mileageText = it.filter(Char::isDigit).take(7) },
                            label = { Text("Mileage") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(mileageFocus)
                                .testTag("edit_listing_mileage_input")
                        )
                    }
                    Text(
                        text = "Condition",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarketplaceConstants.CONDITIONS.forEach { option ->
                            FilterChip(
                                selected = condition == option,
                                onClick = { condition = option },
                                label = { Text(option) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(1000) },
                        label = { Text("Seller Notes") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(descriptionBringIntoView)
                            .focusRequester(descriptionFocus)
                            .testTag("edit_listing_description_input")
                    )
                    if (errorText != null) {
                        Text(
                            text = errorText ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val validationError = ProfileHubHelpers.validateListingEditInput(
                                priceText = priceText,
                                mileageText = mileageText,
                                description = description
                            )
                            if (validationError != null) {
                                errorText = validationError
                                return@Button
                            }
                            isSaving = true
                            errorText = null
                            val parsedPrice = priceText.trim().toLong()
                            val parsedMileage = mileageText.trim().toLong()
                            val trimmedDesc = description.trim()
                            if (photosDirty && onSaveWithGallery != null) {
                                onSaveWithGallery(
                                    parsedPrice,
                                    parsedMileage,
                                    condition,
                                    trimmedDesc,
                                    gallerySlots
                                ) { success ->
                                    isSaving = false
                                    if (success) onDismiss()
                                }
                            } else {
                                onSave(
                                    parsedPrice,
                                    parsedMileage,
                                    condition,
                                    trimmedDesc
                                ) { success ->
                                    isSaving = false
                                    if (success) onDismiss()
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_listing_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Save Changes")
                        }
                    }
                }
            }
        }
    }

    if (showBuyerPreview) {
        ListingBuyerPreviewDialog(
            input = coachInput,
            onDismiss = { showBuyerPreview = false }
        )
    }
}
