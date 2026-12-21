package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionProxyBid
import com.example.data.model.AuctionStatus
import com.example.data.model.AuctionType
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleBid
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveAuctionArenaDialog(
    auction: VehicleAuction,
    currentUserId: String,
    onPlaceBid: (amountUsd: Long) -> Unit,
    onRsvpAttendee: () -> Unit,
    myProxyBid: AuctionProxyBid? = null,
    onSetProxyBid: ((maxBidUsd: Long, enabled: Boolean) -> Unit)? = null,
    onAcceptToClosingRoom: (() -> Unit)? = null,
    isAcceptingClosingRoom: Boolean = false,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Live Clock Ticker
    LaunchedEffect(auction.id, auction.endTimeMillis) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMillis = auction.timeRemainingMillis(currentTimeMillis)
    val effectiveStatus = auction.effectiveStatus(currentTimeMillis)
    val isEndingSoon = effectiveStatus == AuctionStatus.LIVE && remainingMillis in 1..120_000L

    // Pulse animation for urgent countdown
    val infiniteTransition = rememberInfiniteTransition(label = "auction_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val userPaddle = auction.userPaddleNumber(currentUserId)
    val isUserRsvpd = auction.isUserAttendee(currentUserId)
    val isUserWinning = auction.isUserWinning(currentUserId)

    var customBidInput by remember(auction.currentHighBidUsd) {
        mutableStateOf(auction.minNextBidUsd.toString())
    }
    var bidError by remember { mutableStateOf<String?>(null) }
    var proxyMaxInput by remember(auction.id, myProxyBid?.maxBidUsd) {
        mutableStateOf((myProxyBid?.maxBidUsd ?: (auction.minNextBidUsd + 1500L)).toString())
    }
    var proxyError by remember { mutableStateOf<String?>(null) }

    val jurisdictionDraft = remember(auction.vehicleCity) {
        var matched = JurisdictionRegistrationEngine.SUPPORTED_STATES.first().let { state ->
            val county = state.counties.first()
            RegistrationPrepDraft(
                stateCode = state.stateCode,
                countyName = county.countyName,
                cityName = county.cities.first().cityName
            )
        }
        for (state in JurisdictionRegistrationEngine.SUPPORTED_STATES) {
            if (auction.vehicleCity.contains(state.stateCode, ignoreCase = true) ||
                auction.vehicleCity.contains(state.stateName, ignoreCase = true)
            ) {
                for (county in state.counties) {
                    val rawCounty = county.countyName.removeSuffix(" County").removeSuffix(" Parish")
                    if (auction.vehicleCity.contains(rawCounty, ignoreCase = true)) {
                        val city = county.cities.firstOrNull { auction.vehicleCity.contains(it.cityName, ignoreCase = true) }
                            ?: county.cities.first()
                        matched = RegistrationPrepDraft(
                            stateCode = state.stateCode,
                            countyName = county.countyName,
                            cityName = city.cityName
                        )
                        break
                    }
                }
            }
        }
        matched
    }

    val evaluatedBidPrice = remember(customBidInput, auction.currentHighBidUsd) {
        val parsed = customBidInput.toLongOrNull() ?: auction.currentHighBidUsd
        parsed.coerceAtLeast(100L)
    }

    val taxBreakdown = remember(jurisdictionDraft, evaluatedBidPrice) {
        JurisdictionRegistrationEngine.calculateBreakdown(evaluatedBidPrice, jurisdictionDraft)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .testTag("live_auction_arena_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Bar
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
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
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
                                text = "Hosted by ${auction.sellerName}",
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
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_auction_arena_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Vehicle Photo & Status Header Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            ) {
                                CarPhoto(
                                    imageKey = auction.vehicleImageKey,
                                    photoBase64 = null,
                                    contentDescription = auction.vehicleTitle,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Auction Format Badge (Top-Left)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (auction.auctionType == AuctionType.ONLINE_LIVE) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.9f)
                                    } else {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isEndingSoon) Color.White.copy(alpha = pulseAlpha)
                                                    else Color.White
                                                )
                                        )
                                        Text(
                                            text = auction.auctionType.shortLabel.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }

                                // Paddle Badge if User is RSVP'd (Top-Right)
                                if (userPaddle != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ConfirmationNumber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Paddle #$userPaddle",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiary
                                            )
                                        }
                                    }
                                }
                            }

                            if (auction.note.isNotBlank()) {
                                Text(
                                    text = auction.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Live Countdown & Anti-Sniping Alert Box
                item {
                    val timerBgColor by animateColorAsState(
                        targetValue = if (isEndingSoon) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        },
                        label = "timer_bg"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = timerBgColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auction_countdown_card")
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = if (isEndingSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (effectiveStatus == AuctionStatus.LIVE) "AUCTION CLOCK" else "STATUS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isEndingSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = AuctionFormatters.formatCountdown(remainingMillis),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isEndingSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            // Anti-sniping indicator
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Anti-Sniping Protection: Bids in last 2m extend timer +2:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Current High Bid & Reserve Status Gauge
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "CURRENT HIGH BID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = AuctionFormatters.formatUsd(auction.currentHighBidUsd),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "${auction.totalBidsCount} Bids",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // High Bidder / User Status
                            if (auction.highBidderName != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isUserWinning) Icons.Rounded.CheckCircle else Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = if (isUserWinning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isUserWinning) "★ You are currently the highest bidder!"
                                        else "Leader: ${auction.highBidderName}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isUserWinning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            // Reserve status meter
                            val reserve = auction.reservePriceUsd
                            if (reserve != null) {
                                val progress = (auction.currentHighBidUsd.toFloat() / reserve.toFloat()).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (auction.isReserveMet) "✓ Reserve Met (Vehicle Sells)" else "Reserve Pending",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (auction.isReserveMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            text = "Starting ${AuctionFormatters.formatUsd(auction.startingBidUsd)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (auction.isReserveMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "NO RESERVE AUCTION — Sells to highest bidder regardless of price!",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // 3a. Direct Accept-to-Closing-Room Handoff Card
                val canHandoffToClosing = auction.canUserAcceptToClosing(currentTimeMillis.let { _ -> currentUserId }, currentTimeMillis)
                if (canHandoffToClosing && onAcceptToClosingRoom != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("arena_closing_handoff_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Handshake,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (auction.hasClosingHandoff()) {
                                                "Accepted · Synced Closing Room Ready"
                                            } else if (auction.sellerId == currentUserId) {
                                                "Instant Accept to Closing Room"
                                            } else {
                                                "Winning Bid Ready for Title Closing"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Carry ${AuctionFormatters.formatUsd(auction.resolvedAcceptedAmountUsd())} with ${auction.resolvedWinnerName() ?: "High Bidder"} straight into Title Transfer, e-Signatures & Bill of Sale PDF.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = onAcceptToClosingRoom,
                                    enabled = !isAcceptingClosingRoom,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("auction_accept_to_closing_button")
                                ) {
                                    if (isAcceptingClosingRoom) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (auction.hasClosingHandoff()) {
                                                "Open Synced Closing Room"
                                            } else if (auction.sellerId == currentUserId) {
                                                "Accept ${AuctionFormatters.formatUsd(auction.currentHighBidUsd)} & Open Closing Room"
                                            } else {
                                                "Launch Synced Closing Room"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3b. Private Auto-Proxy Maximum Bid Ceiling Card (Non-seller buyer, while LIVE)
                if (effectiveStatus == AuctionStatus.LIVE && currentUserId != auction.sellerId && onSetProxyBid != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auction_proxy_bid_card")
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Private Auto-Proxy Bid",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (myProxyBid?.enabled == true) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (myProxyBid?.enabled == true) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (myProxyBid?.enabled == true) {
                                                    "ACTIVE MAX ${AuctionFormatters.formatUsd(myProxyBid.maxBidUsd)}"
                                                } else {
                                                    "PRIVATE"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (myProxyBid?.enabled == true) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Automatically counters outbids by +${AuctionFormatters.formatUsd(auction.bidIncrementUsd)} up to your private ceiling. Only you see your max.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(1000L, 2500L, 5000L).forEach { delta ->
                                        val ceiling = auction.minNextBidUsd + delta
                                        FilterChip(
                                            selected = proxyMaxInput == ceiling.toString(),
                                            onClick = {
                                                proxyMaxInput = ceiling.toString()
                                                proxyError = null
                                            },
                                            label = { Text("+${AuctionFormatters.formatUsd(delta)} (${AuctionFormatters.formatUsd(ceiling)})") },
                                            modifier = Modifier.testTag("auction_proxy_chip_$delta")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = proxyMaxInput,
                                        onValueChange = { input ->
                                            proxyMaxInput = input.filter { it.isDigit() }.take(9)
                                            proxyError = null
                                        },
                                        prefix = { Text("$") },
                                        label = { Text("Secret Max Bid") },
                                        singleLine = true,
                                        isError = proxyError != null,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("auction_proxy_max_input")
                                    )
                                    Button(
                                        onClick = {
                                            val parsed = proxyMaxInput.toLongOrNull() ?: 0L
                                            if (parsed < auction.minNextBidUsd) {
                                                proxyError = "Set max >= ${AuctionFormatters.formatUsd(auction.minNextBidUsd)}"
                                            } else {
                                                onSetProxyBid(parsed, true)
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("auction_save_proxy_button")
                                    ) {
                                        Text(if (myProxyBid?.enabled == true) "Update Max" else "Enable Auto-Bid")
                                    }
                                }

                                if (myProxyBid?.enabled == true) {
                                    OutlinedButton(
                                        onClick = { onSetProxyBid(myProxyBid.maxBidUsd, false) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("auction_disable_proxy_button")
                                    ) {
                                        Text("Pause Auto-Proxy")
                                    }
                                }

                                if (proxyError != null) {
                                    Text(
                                        text = proxyError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // 3c. State, County & City Tax & DMV Title Compliance Ledger
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auction_tax_ledger_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "State & Local Tax Compliance",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "${taxBreakdown.stateRule.stateCode} DMV LAWS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${taxBreakdown.cityRule.cityName}, ${taxBreakdown.countyRule.countyName}, ${taxBreakdown.stateRule.stateName} jurisdiction tax & title schedule",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            // Itemized Tax Lines
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Evaluated Bid Amount",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = AuctionFormatters.formatUsd(evaluatedBidPrice),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Estimated Sales Tax (${String.format(Locale.US, "%.2f", taxBreakdown.combinedTaxPercent)}% combined)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = AuctionFormatters.formatUsd(taxBreakdown.estimatedSalesTaxUsd),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${taxBreakdown.stateRule.dmvAgencyName} Title & Base Reg",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = AuctionFormatters.formatUsd(taxBreakdown.titleOrReplacementFeeUsd + taxBreakdown.stateRegistrationFeeUsd),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${taxBreakdown.countyRule.countyName} Local Fee",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = AuctionFormatters.formatUsd(taxBreakdown.countyAndCityLocalFeeUsd),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Out-the-Door Est.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = AuctionFormatters.formatUsd(evaluatedBidPrice + taxBreakdown.totalEstimatedClosingFeesUsd),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Inspection: ${taxBreakdown.countyRule.inspectionRuleNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 4. In-Person Meetup Venue Card & Attendee Check-In
                if (auction.auctionType == AuctionType.IN_PERSON_MEETUP) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "In-Person Meetup Venue",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = auction.venueName ?: "Local Automotive Meetup",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = auction.venueAddress ?: auction.vehicleCity,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (auction.eventDateLabel != null) {
                                    Text(
                                        text = "Schedule: ${auction.eventDateLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${auction.attendees.size} Registered Attendees",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (!isUserRsvpd) {
                                        Button(
                                            onClick = onRsvpAttendee,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("auction_rsvp_paddle_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ConfirmationNumber,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("RSVP & Get Paddle")
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Paddle #$userPaddle (Checked In)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Live Bid Stream / Ticker
                item {
                    Text(
                        text = "Live Bid Stream (${auction.bids.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (auction.bids.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No bids placed yet. Be the first to bid at ${AuctionFormatters.formatUsd(auction.startingBidUsd)}!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(auction.bids) { bid ->
                        BidStreamItem(bid = bid, isLeader = bid.bidId == auction.bids.firstOrNull()?.bidId)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 6. Sticky Bottom Bidding Action Bar
            if (effectiveStatus == AuctionStatus.LIVE) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick increment buttons
                        Text(
                            text = "Quick-Bid Increments (Min: ${AuctionFormatters.formatUsd(auction.minNextBidUsd)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100L, 250L, 500L, 1000L).forEach { inc ->
                                val candidate = auction.currentHighBidUsd + inc
                                FilterChip(
                                    selected = customBidInput == candidate.toString(),
                                    onClick = {
                                        customBidInput = candidate.toString()
                                        bidError = null
                                    },
                                    label = { Text("+$inc (${AuctionFormatters.formatUsd(candidate)})") },
                                    modifier = Modifier.testTag("auction_quick_inc_$inc")
                                )
                            }
                        }

                        // Bid Input Field + Submit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customBidInput,
                                onValueChange = { input ->
                                    val digitsOnly = input.filter { it.isDigit() }.take(9)
                                    customBidInput = digitsOnly
                                    bidError = null
                                },
                                prefix = { Text("$") },
                                label = { Text("Your Bid") },
                                singleLine = true,
                                isError = bidError != null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auction_bid_input")
                            )

                            Button(
                                onClick = {
                                    val parsed = customBidInput.toLongOrNull() ?: 0L
                                    if (parsed < auction.minNextBidUsd) {
                                        bidError = "Min: ${AuctionFormatters.formatUsd(auction.minNextBidUsd)}"
                                    } else {
                                        onPlaceBid(parsed)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("auction_place_bid_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Place Bid",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (bidError != null) {
                            Text(
                                text = bidError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (effectiveStatus == AuctionStatus.ENDED) "This auction has ended. Winning bid: ${AuctionFormatters.formatUsd(auction.currentHighBidUsd)}"
                        else "This auction will start soon.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BidStreamItem(
    bid: VehicleBid,
    isLeader: Boolean
) {
    val fmt = remember { SimpleDateFormat("h:mm:ss a", Locale.US) }
    val timeLabel = remember(bid.timestampMillis) { fmt.format(Date(bid.timestampMillis)) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isLeader) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = bid.bidderName.ifBlank { "Bidder" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isLeader) FontWeight.Bold else FontWeight.Medium
                    )
                    if (bid.paddleNumber != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Paddle #${bid.paddleNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (bid.isAutoProxy) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "AUTO-PROXY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isLeader) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "HIGH BID",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = AuctionFormatters.formatUsd(bid.amountUsd),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isLeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
