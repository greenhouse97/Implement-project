package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionProxyBid
import com.example.data.model.ClosingRoom
import com.example.data.model.DealDeskEngine
import com.example.data.model.DealDeskNegotiation
import com.example.data.model.DealDeskStatus
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleSaleConfirmation

/**
 * Compact, scannable action banner pinned inside active chat threads and vehicle detail views
 * to launch or resume a synced Closing Room directly from an accepted Deal Desk offer,
 * auction bid, or agreed chat price.
 */
@Composable
fun ClosingHandoffBannerCard(
    currentUserId: String,
    closingRoom: ClosingRoom? = null,
    auction: VehicleAuction? = null,
    proxyBid: AuctionProxyBid? = null,
    saleConfirmation: VehicleSaleConfirmation? = null,
    dealDeskNegotiation: DealDeskNegotiation? = null,
    isBusy: Boolean = false,
    onOpenClosingRoom: (ClosingRoom) -> Unit = {},
    onAcceptAuctionToClosing: (VehicleAuction) -> Unit = {},
    onEnterAuctionArena: ((VehicleAuction) -> Unit)? = null,
    onCreateClosingFromSale: (() -> Unit)? = null,
    onOpenClosingFromDealDesk: ((DealDeskNegotiation) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeSale = saleConfirmation?.takeIf { it.status != "cancelled" }
    val acceptedDeal = dealDeskNegotiation?.takeIf { it.statusEnum() == DealDeskStatus.ACCEPTED }
    val showBanner = closingRoom != null || acceptedDeal != null || auction != null || activeSale != null
    if (!showBanner) return

    val isSyncedRoom = closingRoom != null
    val isDealCancelled = closingRoom?.isDealDeskTitleCancelled() == true
    val canAcceptAuction = auction?.canUserAcceptToClosing(currentUserId) == true
    val auctionHasClosing = auction?.hasClosingHandoff() == true

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isDealCancelled -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            isSyncedRoom || acceptedDeal != null || auctionHasClosing ->
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isDealCancelled) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("closing_handoff_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = when {
                            isSyncedRoom || acceptedDeal != null || auctionHasClosing -> Icons.Rounded.Handshake
                            auction != null -> Icons.Rounded.Gavel
                            else -> Icons.Rounded.VerifiedUser
                        },
                        contentDescription = null,
                        tint = if (isDealCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = when {
                                closingRoom != null && isDealCancelled ->
                                    "Closing Room ${closingRoom.roomCode} · Paused (Title)"
                                closingRoom != null && closingRoom.hasDealDeskLink() ->
                                    "Closing Room ${closingRoom.roomCode} · Deal Desk v${closingRoom.dealDeskVersionNumber ?: 1}"
                                closingRoom != null ->
                                    "Closing Room ${closingRoom.roomCode} · ${closingRoom.completionPercent}% ready"
                                acceptedDeal != null ->
                                    "Deal Desk v${acceptedDeal.currentVersionNumber} Accepted · Closing Ready"
                                auction != null && auctionHasClosing ->
                                    "Auction Accepted · Closing Room Ready"
                                auction != null && auction.highBidderId != null ->
                                    "High Bid ${AuctionFormatters.formatUsd(auction.currentHighBidUsd)} · ${auction.highBidderName ?: "Bidder"}"
                                auction != null ->
                                    "Live Auction · Starting ${AuctionFormatters.formatUsd(auction.startingBidUsd)}"
                                activeSale != null ->
                                    "Agreed Sale · ${AuctionFormatters.formatUsd(activeSale.agreedPriceUsd)}"
                                else -> "Closing Room Handoff"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDealCancelled) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                closingRoom != null && isDealCancelled ->
                                    "Deal Desk cancelled under clean-title contingency · Review status"
                                closingRoom != null && closingRoom.hasDealDeskLink() -> {
                                    val dep = closingRoom.dealDeskCreditedDepositUsd ?: 0L
                                    val bal = closingRoom.dealDeskRemainingBalanceUsd() ?: closingRoom.salePriceUsd
                                    "${DealDeskEngine.formatUsd(closingRoom.salePriceUsd)} · Dep −${DealDeskEngine.formatUsd(dep)} · Bal ${DealDeskEngine.formatUsd(bal)}"
                                }
                                closingRoom != null ->
                                    "${AuctionFormatters.formatUsd(closingRoom.salePriceUsd)} · ${closingRoom.originStateCode} -> ${closingRoom.destinationStateCode} synced terms"
                                acceptedDeal != null ->
                                    "${DealDeskEngine.formatUsd(acceptedDeal.proposedPriceUsd)} · Deposit −${DealDeskEngine.formatUsd(acceptedDeal.depositAmountUsd)} · Bal ${DealDeskEngine.formatUsd(acceptedDeal.remainingBalanceUsd)}"
                                auction != null && auctionHasClosing ->
                                    "Agreed ${AuctionFormatters.formatUsd(auction.resolvedAcceptedAmountUsd())} with ${auction.resolvedWinnerName() ?: "Winner"}"
                                auction != null && canAcceptAuction ->
                                    if (auction.sellerId == currentUserId) {
                                        "Accept current high bid directly into a synced closing room"
                                    } else {
                                        "Reserve met — open your synced title & Bill of Sale closing room"
                                    }
                                auction != null ->
                                    if (proxyBid?.enabled == true) {
                                        "Auto-Proxy active up to ${AuctionFormatters.formatUsd(proxyBid.maxBidUsd)} · ${auction.totalBidsCount} bids"
                                    } else {
                                        "${auction.totalBidsCount} bids · ${AuctionFormatters.formatCountdown(auction.timeRemainingMillis())} left"
                                    }
                                activeSale != null ->
                                    "Sync e-signatures, notary & auto-filled Bill of Sale PDF"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (proxyBid?.enabled == true && closingRoom == null && acceptedDeal == null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "PROXY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    closingRoom != null -> {
                        Button(
                            onClick = { onOpenClosingRoom(closingRoom) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("closing_handoff_resume_button")
                        ) {
                            Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDealCancelled) "Review Closing Room" else "Resume Closing Room")
                        }
                        if (auction != null && onEnterAuctionArena != null) {
                            OutlinedButton(
                                onClick = { onEnterAuctionArena(auction) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("closing_handoff_open_arena_button")
                            ) {
                                Text("Arena")
                            }
                        }
                    }

                    acceptedDeal != null && onOpenClosingFromDealDesk != null -> {
                        Button(
                            onClick = { onOpenClosingFromDealDesk(acceptedDeal) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("closing_handoff_create_from_deal_desk_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Synced Closing Room")
                            }
                        }
                    }

                    auction != null && canAcceptAuction -> {
                        Button(
                            onClick = { onAcceptAuctionToClosing(auction) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("closing_handoff_accept_auction_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (auctionHasClosing) {
                                        "Open Closing Room"
                                    } else if (auction.sellerId == currentUserId) {
                                        "Accept ${AuctionFormatters.formatUsd(auction.currentHighBidUsd)} & Close"
                                    } else {
                                        "Open Closing Room"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (onEnterAuctionArena != null) {
                            OutlinedButton(
                                onClick = { onEnterAuctionArena(auction) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("closing_handoff_open_arena_button")
                            ) {
                                Text("Arena")
                            }
                        }
                    }

                    auction != null && onEnterAuctionArena != null -> {
                        Button(
                            onClick = { onEnterAuctionArena(auction) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("closing_handoff_open_arena_button")
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (currentUserId == auction.sellerId) "Manage Live Auction"
                                else "Bid & Auto-Proxy in Arena"
                            )
                        }
                    }

                    activeSale != null && onCreateClosingFromSale != null -> {
                        Button(
                            onClick = onCreateClosingFromSale,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("closing_handoff_create_from_sale_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Synced Closing Room")
                            }
                        }
                    }
                }
            }
        }
    }
}

