package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionProxyBid
import com.example.data.model.AuctionStatus
import com.example.data.model.AuctionType
import com.example.data.model.CarListing
import com.example.data.model.VehicleAuction
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.CarPhoto
import com.example.ui.components.HostAuctionDialog
import com.example.ui.components.LiveAuctionArenaDialog
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuctionsScreen(
    auctions: List<VehicleAuction>,
    selectedAuction: VehicleAuction?,
    userListings: List<CarListing>,
    currentUserId: String,
    onSelectAuction: (String?) -> Unit,
    onPlaceBid: (auctionId: String, amountUsd: Long) -> Unit,
    onRsvpAttendee: (auctionId: String) -> Unit,
    myProxyBids: Map<String, AuctionProxyBid> = emptyMap(),
    onSetProxyBid: (auctionId: String, maxBidUsd: Long, enabled: Boolean) -> Unit = { _, _, _ -> },
    onAcceptToClosingRoom: (VehicleAuction) -> Unit = {},
    isAcceptingClosingRoom: Boolean = false,
    onHostAuction: (
        listing: CarListing,
        auctionType: AuctionType,
        startingBidUsd: Long,
        reservePriceUsd: Long?,
        durationHours: Long,
        venueName: String?,
        venueAddress: String?,
        eventDateLabel: String?,
        bidIncrementUsd: Long,
        note: String
    ) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showHostDialog by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Live clock ticker
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val filteredAuctions = remember(auctions, selectedFilter, currentUserId, currentTimeMillis) {
        when (selectedFilter) {
            "ONLINE" -> auctions.filter { it.auctionType == AuctionType.ONLINE_LIVE }
            "MEETUP" -> auctions.filter { it.auctionType == AuctionType.IN_PERSON_MEETUP }
            "MY_BIDS" -> auctions.filter {
                it.highBidderId == currentUserId ||
                    it.bids.any { bid -> bid.bidderId == currentUserId } ||
                    it.isUserAttendee(currentUserId)
            }
            else -> auctions
        }
    }

    val liveCount = remember(auctions, currentTimeMillis) {
        auctions.count { it.effectiveStatus(currentTimeMillis) == AuctionStatus.LIVE }
    }
    val meetupCount = remember(auctions) {
        auctions.count { it.auctionType == AuctionType.IN_PERSON_MEETUP }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BrandLogoBadge(
                                size = 32.dp,
                                cornerRadius = 8.dp,
                                testTag = "auctions_brand_logo"
                            )
                            Text(
                                text = "Vehicle Auctions",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Live online bidding & scheduled local meetup events",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { showHostDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auctions_host_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Host Auction")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showHostDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("auctions_host_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Gavel, contentDescription = null)
                    Text("Host", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Stats Banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Text(
                                    text = "$liveCount LIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = "· $meetupCount Meetups · Anti-Sniping Active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" },
                    label = { Text("All (${auctions.size})") },
                    modifier = Modifier.testTag("auction_filter_all")
                )
                FilterChip(
                    selected = selectedFilter == "ONLINE",
                    onClick = { selectedFilter = "ONLINE" },
                    label = { Text("Live Online") },
                    modifier = Modifier.testTag("auction_filter_online")
                )
                FilterChip(
                    selected = selectedFilter == "MEETUP",
                    onClick = { selectedFilter = "MEETUP" },
                    label = { Text("Meetups") },
                    modifier = Modifier.testTag("auction_filter_meetup")
                )
                FilterChip(
                    selected = selectedFilter == "MY_BIDS",
                    onClick = { selectedFilter = "MY_BIDS" },
                    label = { Text("My Bids / RSVP") },
                    modifier = Modifier.testTag("auction_filter_my_bids")
                )
            }

            // Auction Cards List
            if (filteredAuctions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "No auctions found in this view",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Switch filters or tap 'Host Auction' to create one for your vehicle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredAuctions, key = { it.id }) { auction ->
                        AuctionCard(
                            auction = auction,
                            myProxyBid = myProxyBids[auction.id],
                            currentUserId = currentUserId,
                            currentTimeMillis = currentTimeMillis,
                            onEnterArena = { onSelectAuction(auction.id) },
                            onAcceptToClosing = { onAcceptToClosingRoom(auction) },
                            onQuickRsvp = { onRsvpAttendee(auction.id) }
                        )
                    }
                }
            }
        }
    }

    // Live Auction Arena Sheet
    if (selectedAuction != null) {
        LiveAuctionArenaDialog(
            auction = selectedAuction,
            currentUserId = currentUserId,
            onPlaceBid = { amountUsd ->
                onPlaceBid(selectedAuction.id, amountUsd)
            },
            onRsvpAttendee = {
                onRsvpAttendee(selectedAuction.id)
            },
            myProxyBid = myProxyBids[selectedAuction.id],
            onSetProxyBid = { maxUsd, enabled ->
                onSetProxyBid(selectedAuction.id, maxUsd, enabled)
            },
            onAcceptToClosingRoom = {
                onAcceptToClosingRoom(selectedAuction)
            },
            isAcceptingClosingRoom = isAcceptingClosingRoom,
            onDismiss = { onSelectAuction(null) }
        )
    }

    // Host Auction Dialog
    if (showHostDialog) {
        HostAuctionDialog(
            sellerListings = userListings,
            onHostAuction = { listing, type, startBid, reserve, duration, venue, address, schedule, inc, note ->
                onHostAuction(listing, type, startBid, reserve, duration, venue, address, schedule, inc, note)
                showHostDialog = false
            },
            onDismiss = { showHostDialog = false }
        )
    }
}

@Composable
private fun AuctionCard(
    auction: VehicleAuction,
    myProxyBid: AuctionProxyBid?,
    currentUserId: String,
    currentTimeMillis: Long,
    onEnterArena: () -> Unit,
    onAcceptToClosing: () -> Unit,
    onQuickRsvp: () -> Unit
) {
    val remainingMillis = auction.timeRemainingMillis(currentTimeMillis)
    val effectiveStatus = auction.effectiveStatus(currentTimeMillis)
    val isUserWinning = auction.isUserWinning(currentUserId)
    val isUserRsvpd = auction.isUserAttendee(currentUserId)
    val userPaddle = auction.userPaddleNumber(currentUserId)
    val canHandoffToClosing = auction.canUserAcceptToClosing(currentUserId, currentTimeMillis)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEnterArena() }
            .testTag("auction_card_${auction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Vehicle Image Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                CarPhoto(
                    imageKey = auction.vehicleImageKey,
                    photoBase64 = null,
                    contentDescription = auction.vehicleTitle,
                    modifier = Modifier.fillMaxSize()
                )

                // Format Pill (Top-Left)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (auction.auctionType == AuctionType.ONLINE_LIVE) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f)
                    },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (auction.auctionType == AuctionType.ONLINE_LIVE) Icons.Rounded.AccessTime else Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = auction.auctionType.shortLabel.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                // Clock Overlay (Bottom-Right)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = AuctionFormatters.formatCountdown(remainingMillis),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            // Card Body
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
                            text = auction.vehicleTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${auction.vehicleCity} · ${auction.sellerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (auction.sellerVerified) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified Seller",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Reserve Tag
                    val reserve = auction.reservePriceUsd
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            reserve == null -> MaterialTheme.colorScheme.primaryContainer
                            auction.isReserveMet -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = when {
                                reserve == null -> "NO RESERVE"
                                auction.isReserveMet -> "RESERVE MET"
                                else -> "RESERVE PENDING"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                reserve == null -> MaterialTheme.colorScheme.onPrimaryContainer
                                auction.isReserveMet -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // In-person venue summary if Meetup
                if (auction.auctionType == AuctionType.IN_PERSON_MEETUP && auction.venueName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${auction.venueName} (${auction.attendees.size} Attendees)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Price and Bids Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CURRENT BID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = AuctionFormatters.formatUsd(auction.currentHighBidUsd),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // User Status Badges
                        if (isUserWinning) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "YOU'RE WINNING",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (userPaddle != null) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Paddle #$userPaddle",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onEnterArena,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auction_enter_arena_${auction.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (effectiveStatus == AuctionStatus.LIVE) "Bid Now" else "View Auction")
                        }
                    }
                }

                if (myProxyBid?.enabled == true || canHandoffToClosing || auction.hasClosingHandoff()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (myProxyBid?.enabled == true) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Auto-Proxy Max ${AuctionFormatters.formatUsd(myProxyBid.maxBidUsd)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (canHandoffToClosing) {
                            OutlinedButton(
                                onClick = onAcceptToClosing,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auction_card_closing_handoff_${auction.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Handshake,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (auction.hasClosingHandoff()) "Open Closing Room"
                                    else "Accept & Close"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
