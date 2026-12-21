package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EmptyStateCard

private data class FaqEntry(
    val id: String,
    val category: String,
    val question: String,
    val answer: String
)

private val FAQ_CATEGORIES = listOf(
    "All",
    "Listing Cars",
    "Messaging",
    "Vehicle History",
    "Saved & Alerts"
)

private val FAQ_ENTRIES = listOf(
    FaqEntry(
        id = "list_camera",
        category = "Listing Cars",
        question = "How do I capture and upload photos of my car?",
        answer = "Open Explore and tap Sell Car. At the top of the listing form, tap Take Photo to launch your device camera or Gallery to choose an existing picture. Local Lemon Car automatically rotates, resizes, and compresses the photo before uploading it to your live Firestore listing."
    ),
    FaqEntry(
        id = "list_vin",
        category = "Listing Cars",
        question = "How does VIN Quick-Fill work when selling a car?",
        answer = "Enter your vehicle's 17-character VIN (excluding letters I, O, and Q) and tap Lookup. Local Lemon Car queries the official NHTSA vPIC decoder to auto-fill Model Year, Make, Model, Body Type, Fuel Type, Transmission, and Drivetrain—making your listing more trustworthy to buyers."
    ),
    FaqEntry(
        id = "list_payment_options",
        category = "Listing Cars",
        question = "How do payment methods and $0-deposit schedules work?",
        answer = "Sellers pick which meetup payment methods they accept (such as Cash, Cashier's Check, Checking / ACH at a bank, Bank Wire, or Certified Escrow). You can also optionally indicate openness to a written weekly, biweekly, or monthly schedule. Local Lemon Car never processes money or runs credit checks—always finalize transfers safely in person at a bank branch."
    ),
    FaqEntry(
        id = "msg_start",
        category = "Messaging",
        question = "How do I message a seller about a vehicle?",
        answer = "On any car detail page, tap Message Seller to customize an introductory note and open a private real-time chat thread synced via Firestore. You can also jump to the Messages tab and tap New Chat to pick any active local car and start messaging immediately."
    ),
    FaqEntry(
        id = "msg_organize",
        category = "Messaging",
        question = "How are Buying and Selling conversations organized?",
        answer = "Inside Messages, use the filter chips (All, Buying, Selling) and search bar to quickly separate cars you are inquiring about from buyers messaging you about your own listings."
    ),
    FaqEntry(
        id = "history_free_recalls",
        category = "Vehicle History",
        question = "What is included in the built-in Vehicle History & Recalls check?",
        answer = "Every car detail page lets you tap View History & Recalls to fetch official U.S. NHTSA safety recalls matching the vehicle's Year, Make, and Model—completely free for buyers. If the seller provided a 17-character VIN and a CarsXE key is configured, it also displays NMVTIS title, brand, and odometer history events."
    ),
    FaqEntry(
        id = "history_carfax_autocheck",
        category = "Vehicle History",
        question = "How do I purchase a CARFAX or AutoCheck report?",
        answer = "When a listing includes a 17-character VIN, the Vehicle History & Recalls card provides direct Buy CARFAX and Buy AutoCheck buttons pre-filled with that vehicle's VIN so you can purchase a full third-party accident and ownership report. If a listing doesn't show a VIN yet, tap Ask Seller for VIN to request it directly in chat."
    ),
    FaqEntry(
        id = "saved_cars_alerts",
        category = "Saved & Alerts",
        question = "How do Saved Cars and Saved Search alerts notify me?",
        answer = "Tap the heart icon on any listing to bookmark it in My Saved Cars (accessible from both the Saved tab and your Profile). To get notified when new cars appear, set your location, make/model, price range, mileage, transmission, MPG, and drivetrain filters in Explore, then tap Save Alert. Whenever a matching car is listed, you'll receive an instant alert if notifications are enabled."
    ),
    FaqEntry(
        id = "reviews_trust",
        category = "Saved & Alerts",
        question = "How do 5-star car and seller ratings work?",
        answer = "After inspecting, test-driving, or purchasing a vehicle, open the listing page and tap Rate Car & Seller to submit a 1–5 star score, interaction outcome, and written feedback. Average seller ratings appear on listing cards and near the top of every vehicle detail page."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen(
    onBack: () -> Unit,
    onOpenLiveSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var expandedIds by remember { mutableStateOf(setOf(FAQ_ENTRIES.first().id)) }

    val filteredFaqs = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        FAQ_ENTRIES.filter { entry ->
            val matchesCategory = selectedCategory == "All" || entry.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                entry.question.lowercase().contains(q) ||
                entry.answer.lowercase().contains(q) ||
                entry.category.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.faq_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("faq_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.faq_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.faq_search_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear FAQ search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("faq_search_input")
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FAQ_CATEGORIES.forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                modifier = Modifier.testTag("faq_category_chip_$category")
                            )
                        }
                    }
                }

                if (filteredFaqs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.HelpOutline,
                            title = "No matching FAQ topics",
                            subtitle = "Try another keyword or reach out directly in Live Support Chat."
                        )
                    }
                } else {
                    items(filteredFaqs, key = { it.id }) { entry ->
                        val isExpanded = expandedIds.contains(entry.id)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = if (isExpanded) 2.dp else 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("faq_item_${entry.id}")
                                .clickable {
                                    expandedIds = if (isExpanded) {
                                        expandedIds - entry.id
                                    } else {
                                        expandedIds + entry.id
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = entry.question,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = if (isExpanded) "Collapse answer" else "Expand answer",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HorizontalDivider()
                                        Text(
                                            text = entry.answer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Still have a question?",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Chat with Local Lemon Car Live Support anytime for help with listings, VIN decoding, CARFAX/AutoCheck links, or local meetups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Button(
                                onClick = onOpenLiveSupport,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("faq_live_support_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.live_support_cta))
                            }
                        }
                    }
                }
            }
        }
    }
}
