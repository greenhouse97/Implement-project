package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionType
import com.example.data.model.CarListing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HostAuctionDialog(
    sellerListings: List<CarListing>,
    preselectedListing: CarListing? = null,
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
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedListing by remember {
        mutableStateOf(preselectedListing ?: sellerListings.firstOrNull())
    }
    var auctionType by remember { mutableStateOf(AuctionType.ONLINE_LIVE) }
    var startingBidInput by remember(selectedListing) {
        val defaultStart = selectedListing?.price?.let { (it * 0.75).toLong() } ?: 5000L
        mutableStateOf(defaultStart.toString())
    }
    var reservePriceInput by remember(selectedListing) {
        val defaultReserve = selectedListing?.price ?: 10000L
        mutableStateOf(defaultReserve.toString())
    }
    var hasReserve by remember { mutableStateOf(true) }
    var durationHours by remember { mutableLongStateOf(24L) }
    var bidIncrement by remember { mutableLongStateOf(250L) }

    // In-person meetup fields
    var venueName by remember { mutableStateOf("Presidio Car Paddock & Meetup Grounds") }
    var venueAddress by remember { mutableStateOf("103 Montgomery St, San Francisco, CA") }
    var eventDateLabel by remember { mutableStateOf("Saturday 2:00 PM - 5:00 PM") }
    var sellerNote by remember { mutableStateOf("") }

    var formError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .testTag("host_auction_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Host Vehicle Auction",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Launch a live digital or in-person meetup auction",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_host_auction_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Vehicle Selection
                item {
                    Text(
                        text = "1. Select Vehicle to Auction",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (sellerListings.isEmpty() && selectedListing == null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "You don't have any active listings yet. Create a listing first to host an auction.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allCandidateListings = if (selectedListing != null && !sellerListings.contains(selectedListing)) {
                                listOf(selectedListing!!) + sellerListings
                            } else {
                                sellerListings
                            }
                            allCandidateListings.forEach { listing ->
                                FilterChip(
                                    selected = selectedListing?.id == listing.id,
                                    onClick = {
                                        selectedListing = listing
                                        val newStart = (listing.price * 0.75).toLong()
                                        startingBidInput = newStart.toString()
                                        reservePriceInput = listing.price.toString()
                                    },
                                    label = { Text("${listing.year} ${listing.title.take(20)}") },
                                    modifier = Modifier.testTag("host_auction_select_${listing.id}")
                                )
                            }
                        }
                    }
                }

                // 2. Auction Format Picker
                item {
                    Text(
                        text = "2. Auction Format",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = auctionType == AuctionType.ONLINE_LIVE,
                            onClick = { auctionType = AuctionType.ONLINE_LIVE },
                            label = { Text("Live Online") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("host_type_online")
                        )
                        FilterChip(
                            selected = auctionType == AuctionType.IN_PERSON_MEETUP,
                            onClick = { auctionType = AuctionType.IN_PERSON_MEETUP },
                            label = { Text("In-Person Meetup") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("host_type_meetup")
                        )
                    }
                    Text(
                        text = auctionType.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 3. Pricing & Reserve Settings
                item {
                    Text(
                        text = "3. Starting Bid & Reserve Price",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = startingBidInput,
                        onValueChange = { input ->
                            startingBidInput = input.filter { it.isDigit() }.take(8)
                            formError = null
                        },
                        prefix = { Text("$") },
                        label = { Text("Starting Bid (USD)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("host_starting_bid_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = hasReserve,
                            onClick = { hasReserve = true },
                            label = { Text("With Reserve Price") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !hasReserve,
                            onClick = { hasReserve = false },
                            label = { Text("No Reserve (Absolute)") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (hasReserve) {
                        OutlinedTextField(
                            value = reservePriceInput,
                            onValueChange = { input ->
                                reservePriceInput = input.filter { it.isDigit() }.take(8)
                                formError = null
                            },
                            prefix = { Text("$") },
                            label = { Text("Reserve Price (USD)") },
                            placeholder = { Text("Hidden minimum price") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_reserve_bid_input")
                        )
                        Text(
                            text = "Vehicle will only sell if bidding reaches or exceeds your reserve price.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 4. Duration & Increment
                item {
                    Text(
                        text = "4. Auction Duration & Increments",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Duration",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val durations = listOf(
                        1L to "1 Hour (Rapid)",
                        6L to "6 Hours",
                        24L to "24 Hours (1 Day)",
                        72L to "3 Days",
                        168L to "7 Days"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        durations.forEach { (hrs, label) ->
                            FilterChip(
                                selected = durationHours == hrs,
                                onClick = { durationHours = hrs },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "Minimum Bid Increment",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(100L, 250L, 500L, 1000L).forEach { inc ->
                            FilterChip(
                                selected = bidIncrement == inc,
                                onClick = { bidIncrement = inc },
                                label = { Text("+$inc") }
                            )
                        }
                    }
                }

                // 5. In-Person Meetup Venue Details (if In-Person selected)
                if (auctionType == AuctionType.IN_PERSON_MEETUP) {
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
                                        text = "In-Person Meetup Venue Details",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedTextField(
                                    value = venueName,
                                    onValueChange = { venueName = it.take(60) },
                                    label = { Text("Venue / Paddock Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("host_venue_name_input")
                                )
                                OutlinedTextField(
                                    value = venueAddress,
                                    onValueChange = { venueAddress = it.take(80) },
                                    label = { Text("Venue Address") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("host_venue_address_input")
                                )
                                OutlinedTextField(
                                    value = eventDateLabel,
                                    onValueChange = { eventDateLabel = it.take(60) },
                                    label = { Text("Event Date & Time Schedule") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("host_event_schedule_input")
                                )
                            }
                        }
                    }
                }

                // 6. Seller Note & Anti-Sniping Protection
                item {
                    OutlinedTextField(
                        value = sellerNote,
                        onValueChange = { sellerNote = it.take(200) },
                        label = { Text("Seller Auction Notes (Optional)") },
                        placeholder = { Text("Inspection availability, vehicle history highlights, terms") },
                        modifier = Modifier.fillMaxWidth().testTag("host_seller_note_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Fair-Market Auction Rules: Anti-sniping active (bids in final 2m add +2m). High bid creates a bilateral purchase agreement.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (formError != null) {
                    item {
                        Text(
                            text = formError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Launch Action Button
            Button(
                onClick = {
                    val listing = selectedListing
                    if (listing == null) {
                        formError = "Please select a vehicle to auction."
                        return@Button
                    }
                    val startBid = startingBidInput.toLongOrNull() ?: 0L
                    if (startBid <= 0L) {
                        formError = "Starting bid must be greater than $0."
                        return@Button
                    }
                    val reserve = if (hasReserve) {
                        val res = reservePriceInput.toLongOrNull() ?: 0L
                        if (res < startBid) {
                            formError = "Reserve price cannot be lower than starting bid."
                            return@Button
                        }
                        res
                    } else null

                    onHostAuction(
                        listing,
                        auctionType,
                        startBid,
                        reserve,
                        durationHours,
                        if (auctionType == AuctionType.IN_PERSON_MEETUP) venueName else null,
                        if (auctionType == AuctionType.IN_PERSON_MEETUP) venueAddress else null,
                        if (auctionType == AuctionType.IN_PERSON_MEETUP) eventDateLabel else null,
                        bidIncrement,
                        sellerNote
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("host_auction_submit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Launch Vehicle Auction",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
