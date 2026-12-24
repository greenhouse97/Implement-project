package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.Conversation
import com.example.data.model.ConversationFilterEngine
import com.example.data.model.ConversationRoleFilter
import com.example.data.model.ConversationStatusFilter
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.UiState
import com.example.data.model.UnreadConversationEngine
import com.example.data.model.VehicleSaleConfirmation
import com.example.ui.components.CarPhoto
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.LoadMoreActionButton
import com.example.ui.viewmodel.MainViewModel

@Composable
fun MessagesScreen(
    viewModel: MainViewModel,
    onOpenConversation: (String) -> Unit,
    onOpenListingMessaging: (String) -> Unit,
    onOpenLiveSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val hasMoreConversations by viewModel.hasMoreConversations.collectAsStateWithLifecycle()
    val isLoadingMoreConversations by viewModel.isLoadingMoreConversations.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val saleConfirmationsState by viewModel.saleConfirmationsState.collectAsStateWithLifecycle()
    val readTimestamps by viewModel.readConversationTimestamps.collectAsStateWithLifecycle()
    val unreadTotal by viewModel.unreadConversationCount.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var roleFilter by rememberSaveable { mutableStateOf(ConversationRoleFilter.ALL) }
    var statusFilter by rememberSaveable { mutableStateOf(ConversationStatusFilter.ALL) }
    var showNewConversationDialog by remember { mutableStateOf(false) }

    val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val listingPhotoLookup = remember(allActive) {
        allActive.associate { it.id to it.photoBase64 }
    }
    val saleConfirmationMap = remember(saleConfirmationsState) {
        ((saleConfirmationsState as? UiState.Success)?.data.orEmpty()).associateBy { it.id }
    }
    val availableListings = remember(allActive, viewModel.currentUserId) {
        allActive.filter { it.sellerId != viewModel.currentUserId && it.status == "active" }
    }
    val existingConversations = (conversationsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrandLogoBadge(
                        size = 34.dp,
                        cornerRadius = 9.dp,
                        testTag = "messages_brand_logo"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.messages_title),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            if (unreadTotal > 0) {
                                Badge(modifier = Modifier.testTag("messages_header_unread_badge")) {
                                    Text("$unreadTotal new")
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.messages_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = { showNewConversationDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("new_conversation_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.new_conversation))
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("messages_live_support_card")
                    .clickable(onClick = onOpenLiveSupport)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = stringResource(R.string.live_support_cta),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.live_support_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.live_support_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenLiveSupport,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("messages_live_support_button")
                    ) {
                        Text("Ask")
                    }
                }
            }

            if (existingConversations.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_conversations_hint)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("messages_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConversationRoleFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            ConversationRoleFilter.ALL -> existingConversations.size
                            ConversationRoleFilter.BUYING -> existingConversations.count { it.buyerId == viewModel.currentUserId }
                            ConversationRoleFilter.SELLING -> existingConversations.count { it.sellerId == viewModel.currentUserId }
                        }
                        FilterChip(
                            selected = roleFilter == filter,
                            onClick = { roleFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("messages_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val unreadFilterCount = UnreadConversationEngine.unreadCount(
                        conversations = existingConversations,
                        currentUserId = viewModel.currentUserId,
                        readTimestamps = readTimestamps
                    )
                    val salePendingCount = existingConversations.count { conv ->
                        val sale = saleConfirmationMap[conv.id]?.takeIf { it.status != "cancelled" }
                        sale != null && !SaleConfirmationHelpers.isCompleted(sale)
                    }
                    val finalizedCount = existingConversations.count { conv ->
                        val sale = saleConfirmationMap[conv.id]?.takeIf { it.status != "cancelled" }
                        sale != null && SaleConfirmationHelpers.isCompleted(sale)
                    }

                    ConversationStatusFilter.entries.forEach { sFilter ->
                        val label = when (sFilter) {
                            ConversationStatusFilter.ALL -> sFilter.label
                            ConversationStatusFilter.UNREAD -> "${sFilter.label} ($unreadFilterCount)"
                            ConversationStatusFilter.SALE_PENDING -> "${sFilter.label} ($salePendingCount)"
                            ConversationStatusFilter.FINALIZED -> "${sFilter.label} ($finalizedCount)"
                        }
                        FilterChip(
                            selected = statusFilter == sFilter,
                            onClick = {
                                statusFilter = if (statusFilter == sFilter && sFilter != ConversationStatusFilter.ALL) {
                                    ConversationStatusFilter.ALL
                                } else {
                                    sFilter
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("messages_status_filter_${sFilter.name.lowercase()}")
                        )
                    }

                    if (unreadTotal > 0) {
                        TextButton(
                            onClick = { viewModel.markAllConversationsRead() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("messages_mark_all_read_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Mark all read")
                        }
                    }
                }
            }

            when (val state = conversationsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    com.example.ui.components.InlineErrorRetryBanner(
                        title = "Unable to load messages",
                        message = state.message,
                        onRetry = { viewModel.retryConversations() },
                        testTag = "messages_error_banner"
                    )
                }

                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmptyStateCard(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = stringResource(R.string.no_conversations_yet),
                                subtitle = stringResource(R.string.no_conversations_subtitle)
                            )
                            Button(
                                onClick = { showNewConversationDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("empty_start_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddComment,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.start_seller_chat_title))
                            }
                        }
                    } else {
                        val filteredConversations = remember(
                            state.data,
                            roleFilter,
                            statusFilter,
                            searchQuery,
                            viewModel.currentUserId,
                            readTimestamps,
                            saleConfirmationMap
                        ) {
                            ConversationFilterEngine.filter(
                                conversations = state.data,
                                currentUserId = viewModel.currentUserId,
                                roleFilter = roleFilter,
                                statusFilter = statusFilter,
                                query = searchQuery,
                                readTimestamps = readTimestamps,
                                saleConfirmations = saleConfirmationMap
                            )
                        }

                        if (filteredConversations.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = stringResource(R.string.no_matching_conversations),
                                subtitle = "Try clearing your search or switching conversation filters."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredConversations, key = { it.id }) { conv ->
                                    val isUnread = UnreadConversationEngine.isUnread(
                                        conv = conv,
                                        currentUserId = viewModel.currentUserId,
                                        readTimestamps = readTimestamps
                                    )
                                    ConversationListItem(
                                        conv = conv,
                                        photoBase64 = listingPhotoLookup[conv.listingId],
                                        saleConfirmation = saleConfirmationMap[conv.id],
                                        currentUserId = viewModel.currentUserId,
                                        isUnread = isUnread,
                                        onClick = {
                                            viewModel.markConversationRead(conv.id, conv.updatedAt)
                                            onOpenConversation(conv.id)
                                        }
                                    )
                                }
                                if (hasMoreConversations) {
                                    item(key = "load_more_conversations") {
                                        LoadMoreActionButton(
                                            label = stringResource(R.string.load_more_conversations),
                                            isLoading = isLoadingMoreConversations,
                                            onClick = { viewModel.loadMoreConversations() },
                                            testTag = "load_more_conversations_button"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showNewConversationDialog = true },
            icon = { Icon(Icons.Rounded.AddComment, contentDescription = null) },
            text = { Text(stringResource(R.string.start_seller_chat_title)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("new_conversation_fab")
        )
    }

    if (showNewConversationDialog) {
        StartConversationDialog(
            listings = availableListings,
            existingConversations = existingConversations,
            onDismiss = { showNewConversationDialog = false },
            onOpenListingMessaging = { listing ->
                showNewConversationDialog = false
                onOpenListingMessaging(listing.id)
            },
            onStartConversation = { listing, message, onError ->
                viewModel.startConversationWithSeller(
                    listing = listing,
                    initialMessage = message,
                    onFailure = { err ->
                        onError(err.localizedMessage ?: "Failed to start conversation.")
                    },
                    onOpened = { convId ->
                        showNewConversationDialog = false
                        onOpenConversation(convId)
                    }
                )
            }
        )
    }
}

@Composable
private fun ConversationListItem(
    conv: Conversation,
    photoBase64: String?,
    saleConfirmation: VehicleSaleConfirmation?,
    currentUserId: String,
    isUnread: Boolean,
    onClick: () -> Unit
) {
    val isBuyer = conv.buyerId == currentUserId
    val otherName = if (isBuyer) conv.sellerName else conv.buyerName
    val roleLabel = if (isBuyer) "Seller" else "Buyer"
    val previewLine = if (conv.lastSenderId == currentUserId) {
        "You: ${conv.lastMessage}"
    } else {
        conv.lastMessage
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isUnread) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_card_${conv.id}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CarPhoto(
                imageKey = conv.listingImageKey,
                photoBase64 = photoBase64,
                contentDescription = conv.listingTitle,
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        if (isUnread) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(8.dp)
                                    .testTag("conversation_unread_dot_${conv.id}")
                            ) {}
                        }
                        Text(
                            text = "$otherName ($roleLabel)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = Formatters.relativeTime(conv.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Text(
                    text = "${conv.listingTitle} · ${Formatters.price(conv.listingPrice)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isUnread) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isUnread) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (saleConfirmation != null && saleConfirmation.status != "cancelled") {
                    val completed = SaleConfirmationHelpers.isCompleted(saleConfirmation)
                    val awaitingMe = SaleConfirmationHelpers.isAwaitingMyConfirmation(saleConfirmation, currentUserId)
                    val badgeLabel = when {
                        completed -> "Sale Finalized · Certificate"
                        awaitingMe -> "Action Needed · Confirm Sale"
                        else -> "Sale Confirmation Pending"
                    }
                    val badgeBg = when {
                        completed -> MaterialTheme.colorScheme.tertiaryContainer
                        awaitingMe -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val badgeFg = when {
                        completed -> MaterialTheme.colorScheme.onTertiaryContainer
                        awaitingMe -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                        modifier = Modifier.testTag("conversation_sale_badge_${conv.id}")
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartConversationDialog(
    listings: List<CarListing>,
    existingConversations: List<Conversation>,
    onDismiss: () -> Unit,
    onOpenListingMessaging: (CarListing) -> Unit,
    onStartConversation: (CarListing, String, (String) -> Unit) -> Unit
) {
    var listingFilter by remember { mutableStateOf("") }
    var selectedListing by remember(listings) { mutableStateOf(listings.firstOrNull()) }
    var initialMessage by remember {
        mutableStateOf("Hi! Is this vehicle still available for a local viewing and test drive?")
    }
    var isSending by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val filteredListings = remember(listings, listingFilter) {
        val kw = listingFilter.trim().lowercase()
        if (kw.isEmpty()) listings
        else listings.filter { car ->
            car.title.lowercase().contains(kw) ||
                car.sellerName.lowercase().contains(kw) ||
                car.city.lowercase().contains(kw)
        }
    }

    LaunchedEffect(filteredListings) {
        if (selectedListing == null || filteredListings.none { it.id == selectedListing?.id }) {
            selectedListing = filteredListings.firstOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = { Text(stringResource(R.string.start_seller_chat_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (listings.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_other_listings_to_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = listingFilter,
                        onValueChange = { listingFilter = it },
                        placeholder = { Text(stringResource(R.string.search_listings_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_chat_listing_search")
                    )

                    Text(
                        text = "Select a car & seller:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredListings, key = { it.id }) { car ->
                            val isSelected = selectedListing?.id == car.id
                            val hasActiveChat = existingConversations.any { it.listingId == car.id }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("picker_listing_${car.id}")
                                    .clickable {
                                        selectedListing = car
                                        errorText = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CarPhoto(
                                        imageKey = car.imageKey,
                                        photoBase64 = car.photoBase64,
                                        contentDescription = car.title,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${car.title} · ${Formatters.price(car.price)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = buildString {
                                                append("Seller: ${car.sellerName} · ${car.city}")
                                                if (hasActiveChat) append(" · Existing chat")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = initialMessage,
                        onValueChange = { initialMessage = it.take(1000) },
                        label = { Text("Message to seller") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_chat_message_input")
                    )

                    if (listings.isNotEmpty() && selectedListing != null) {
                        OutlinedButton(
                            onClick = { selectedListing?.let(onOpenListingMessaging) },
                            enabled = !isSending,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_full_listing_chat_button")
                        ) {
                            Text("Open Dedicated Messaging Screen")
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (listings.isNotEmpty()) {
                Button(
                    onClick = {
                        val target = selectedListing
                        if (target == null) {
                            errorText = "Select a vehicle first."
                        } else if (initialMessage.isBlank()) {
                            errorText = "Enter an opening message for the seller."
                        } else {
                            isSending = true
                            errorText = null
                            onStartConversation(target, initialMessage) { errMsg ->
                                isSending = false
                                errorText = errMsg
                            }
                        }
                    },
                    enabled = !isSending && selectedListing != null && initialMessage.isNotBlank(),
                    modifier = Modifier.testTag("start_chat_confirm_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Send & Open Chat")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending
            ) {
                Text(if (listings.isEmpty()) "Close" else "Cancel")
            }
        }
    )
}
