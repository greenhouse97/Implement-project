package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.components.AffordabilitySafeguardCard
import com.example.ui.components.AnimatedExpandChevron
import com.example.ui.components.ClearOfferDisclosuresCard
import com.example.ui.components.FlexibleFirstDueDateSection
import com.example.ui.components.SimulatedMvrPreCheckCard
import com.example.ui.components.eligibilityCollapseTransition
import com.example.ui.components.eligibilityExpandTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.IncomeCadenceOption
import com.example.data.model.MockMvrCheckInput
import com.example.ui.theme.AmberSecondary
import java.text.NumberFormat
import java.util.Locale
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.BrandDeepSlate
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Compact hub entry card that opens [FinancingLandingScreen].
 * Keeps all unconfirmed provider/rate/fee details as explicit placeholders.
 */
@Composable
fun FinancingOptionsHubCard(
    onOpenOverview: () -> Unit,
    businessName: String = "[BUSINESS NAME]",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("financing_hub_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = CobaltPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Financing Options Overview",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$businessName · Terms vary; review full disclosures before accepting.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PlusJakartaSansFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenOverview,
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("financing_hub_open_button")
            ) {
                Text(
                    text = "Check your options",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CobaltPrimary
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Polished, mobile-friendly informational financing landing page.
 *
 * Uses clear placeholders for all unconfirmed APR, fee, schedule, expiration, and
 * provider fields. Intentionally omits deceptive "guaranteed approval" wording to
 * remain consistent with TILA/UDAAP transparency and the explicit disclosure that
 * terms and eligibility vary and applications may be declined.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancingLandingScreen(
    businessName: String = "[BUSINESS NAME]",
    onCheckOptions: () -> Unit,
    onCheckOptionsWithPreCheck: ((MockMvrCheckInput) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showFullDisclosure by rememberSaveable { mutableStateOf(false) }
    var preCheckInput by remember {
        mutableStateOf(MockMvrCheckInput(requireMvrConsent = false))
    }
    var selectedCadence by remember { mutableStateOf(IncomeCadenceOption.WEEKLY) }
    var firstDueDelayDays by rememberSaveable {
        mutableStateOf(GigLeaseResponsibilityEngine.DEFAULT_FIRST_DUE_DELAY_DAYS)
    }
    var weeklyIncomeText by rememberSaveable { mutableStateOf("") }
    var weeklyBillsText by rememberSaveable { mutableStateOf("") }
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val sampleSchedule = remember(firstDueDelayDays) {
        GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
            backgroundCheckWaived = true,
            requestedDelayDays = firstDueDelayDays
        )
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("financing_landing_screen"),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("financing_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Financing Options",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = businessName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("financing_landing_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Hero Section
                    item(key = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(BrandDeepSlate, CobaltPrimary)
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "$businessName · Financing Overview",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }

                                Text(
                                    text = "Clear, flexible financing options designed for real life",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )

                                Text(
                                    text = "No traditional credit score required — eligibility is based on a valid government-issued ID, age 21+, and driving record (MVR) review. No obligation to accept until you review every final term, rate, and fee.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = Color.White.copy(alpha = 0.9f)
                                )

                                Button(
                                    onClick = onCheckOptions,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = BrandDeepSlate
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("financing_check_options_button")
                                ) {
                                    Text(
                                        text = "Check your options",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Text(
                                    text = "Offer expiration: [OFFER EXPIRATION DATE PLACEHOLDER]",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // 2. Nearby Disclosure Area (prominent & scannable directly under CTA)
                    item(key = "nearby_disclosure") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AmberSecondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("financing_nearby_disclosure")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    tint = AmberSecondary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "When an Application Moves Forward — Review Full Terms Before Accepting",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = AmberSecondaryOnContainer
                                    )
                                    Text(
                                        text = "If you meet the listed criteria and complete verification, your application moves forward for approval. An application is only held for follow-up or declined for specific reasons — such as an expired, unreadable, or mismatched ID; being under age 21; disqualifying driving record (MVR) items (e.g., suspended license, recent DUI/DWI, or major at-fault accident); missing required insurance confirmation; incomplete or inaccurate details; or vehicle availability. Review all final APR, fee, and repayment terms before accepting any offer.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = PlusJakartaSansFontFamily
                                        ),
                                        color = AmberSecondaryOnContainer
                                    )
                                }
                            }
                        }
                    }

                    // 3. Offer Highlights Section
                    item(key = "highlights_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "What the offer may include",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Actual options shown depend on eligibility and the financing provider's final agreement.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = PlusJakartaSansFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item(key = "highlight_cards") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OfferHighlightCard(
                                icon = Icons.Rounded.CalendarMonth,
                                iconTint = AmberSecondary,
                                iconBg = AmberSecondaryContainer,
                                badgeText = "Eligible applicants",
                                badgeFg = AmberSecondaryOnContainer,
                                badgeBg = AmberSecondaryContainer,
                                title = "No payments for up to 90 days",
                                description = "Deferred payment start may be available for eligible applicants. Interest, fee, or accrual details are listed in [REPAYMENT SCHEDULE PLACEHOLDER].",
                                testTag = "financing_highlight_90_days"
                            )
                            OfferHighlightCard(
                                icon = Icons.Rounded.Payments,
                                iconTint = EmeraldTertiary,
                                iconBg = EmeraldTertiaryContainer,
                                badgeText = "Subject to eligibility",
                                badgeFg = EmeraldTertiaryOnContainer,
                                badgeBg = EmeraldTertiaryContainer,
                                title = "\$0-down options",
                                description = "Select applicants may qualify for \$0-down options depending on final review. Any upfront amounts or charges are disclosed before acceptance in [FEES PLACEHOLDER].",
                                testTag = "financing_highlight_zero_down"
                            )
                            OfferHighlightCard(
                                icon = Icons.Rounded.ReceiptLong,
                                iconTint = CobaltPrimary,
                                iconBg = CobaltContainer,
                                badgeText = "Alternative proof",
                                badgeFg = CobaltOnContainer,
                                badgeBg = CobaltContainer,
                                title = "Third-party service payment proof",
                                description = "Applications may consider agreeable third-party services use as proof of payments. Accepted platforms and documentation rules: [ACCEPTED SERVICES PLACEHOLDER].",
                                testTag = "financing_highlight_proof"
                            )
                            OfferHighlightCard(
                                icon = Icons.Rounded.Badge,
                                iconTint = CobaltPrimary,
                                iconBg = CobaltContainer,
                                badgeText = "Valid ID · 21+ · MVR",
                                badgeFg = CobaltOnContainer,
                                badgeBg = CobaltContainer,
                                title = "Fast decisions with valid ID",
                                description = "No traditional credit score required. Eligibility is reviewed using your valid government-issued ID, age 21+ confirmation, and driving record (MVR) history. Applications are only held or declined if a listed requirement isn't met or details can't be verified.",
                                testTag = "financing_highlight_id_decision"
                            )
                        }
                    }

                    // 4. Placeholder Terms & Provider Ledger
                    item(key = "terms_ledger") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.22f)),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("financing_terms_ledger")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Key Terms Summary (Unconfirmed Details)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Replace these placeholders with verified provider disclosures before publishing a live offer.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                TermsPlaceholderRow(
                                    label = "Eligibility Basis",
                                    value = "No traditional credit score required · Valid government-issued ID, age 21+, and driving record (MVR) review"
                                )
                                TermsPlaceholderRow(label = "APR", value = "[APR PLACEHOLDER]")
                                TermsPlaceholderRow(label = "Fees", value = "[FEES PLACEHOLDER]")
                                TermsPlaceholderRow(
                                    label = "Repayment Schedule",
                                    value = "[REPAYMENT SCHEDULE PLACEHOLDER]"
                                )
                                TermsPlaceholderRow(
                                    label = "Offer Expiration",
                                    value = "[OFFER EXPIRATION DATE PLACEHOLDER]"
                                )
                                TermsPlaceholderRow(
                                    label = "Provider Information",
                                    value = "[PROVIDER NAME, LICENSE & CONTACT PLACEHOLDER]"
                                )
                                TermsPlaceholderRow(
                                    label = "Eligible Proof Services",
                                    value = "[ACCEPTED SERVICES PLACEHOLDER]"
                                )
                            }
                        }
                    }

                    // 4b. Clear Offer Disclosures ("$0 due today" explanation, Total Cost, APR/Fees, Missed Payments)
                    item(key = "clear_offer_disclosures") {
                        ClearOfferDisclosuresCard(
                            isGeneralFinancingOverview = true,
                            schedule = null,
                            nf = nf,
                            testTagPrefix = "financing_offer_disclosures"
                        )
                    }

                    // 4c. Flexible First-Payment Timing & Affordability Safeguards
                    item(key = "flexible_timing_preview") {
                        FlexibleFirstDueDateSection(
                            schedule = sampleSchedule,
                            selectedCadence = selectedCadence,
                            nf = nf,
                            onSelectCadenceAndDelay = { cadence, delay ->
                                selectedCadence = cadence
                                firstDueDelayDays = delay
                            },
                            onChangeDelayDays = { delay -> firstDueDelayDays = delay },
                            testTagPrefix = "financing_schedule_timing"
                        )
                    }

                    item(key = "affordability_safeguards") {
                        AffordabilitySafeguardCard(
                            plan = GigLeasePlanType.OWNERSHIP_WEEKLY,
                            weeklyIncomeText = weeklyIncomeText,
                            weeklyBillsText = weeklyBillsText,
                            onWeeklyIncomeChange = { weeklyIncomeText = it },
                            onWeeklyBillsChange = { weeklyBillsText = it },
                            lateFeePolicyNote = "Late fee & grace terms: [LATE FEE & GRACE PERIOD PLACEHOLDER]. Review hardship options below.",
                            testTagPrefix = "financing_affordability"
                        )
                    }

                    // 4d. Instant Eligibility & Simulated MVR Pre-Check Utility
                    item(key = "simulated_mvr_precheck") {
                        SimulatedMvrPreCheckCard(
                            input = preCheckInput,
                            editableFields = true,
                            initiallyExpanded = false,
                            onInputChanged = { preCheckInput = it },
                            onUseInApplication = { checkedInput ->
                                onCheckOptionsWithPreCheck?.invoke(checkedInput) ?: onCheckOptions()
                            },
                            testTagPrefix = "financing_mvr_precheck"
                        )
                    }

                    // 5. Simple 3-Step Flow
                    item(key = "how_it_works") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "How it works",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StepRow(
                                    stepNumber = "1",
                                    title = "Verify your identity",
                                    body = "Provide a valid government-issued ID, confirm you are 21+, and authorize a driving record (MVR) review."
                                )
                                StepRow(
                                    stepNumber = "2",
                                    title = "Review available options",
                                    body = "See whether you qualify and inspect full APR, fees, and repayment dates if offered."
                                )
                                StepRow(
                                    stepNumber = "3",
                                    title = "Decide with confidence",
                                    body = "Accept only after reviewing and agreeing to the complete terms from [PROVIDER NAME PLACEHOLDER]."
                                )
                            }
                        }
                    }

                    // 6. Expandable Full Disclosures
                    item(key = "full_disclosures") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                TextButton(
                                    onClick = { showFullDisclosure = !showFullDisclosure },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("financing_disclosure_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = CobaltPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (showFullDisclosure) "Hide full disclosures" else "Read full disclosures & placeholders",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = CobaltPrimary
                                            )
                                        }
                                        AnimatedExpandChevron(
                                            expanded = showFullDisclosure,
                                            tint = CobaltPrimary,
                                            contentDescription = if (showFullDisclosure) "Collapse disclosures" else "Expand disclosures"
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = showFullDisclosure,
                                    enter = eligibilityExpandTransition(),
                                    exit = eligibilityCollapseTransition()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Informational overview for $businessName: No traditional credit score is required. Applicants who meet every published requirement (valid government-issued ID, age 21+, qualifying driving record (MVR), and required insurance) move forward with [PROVIDER NAME, LICENSE & CONTACT PLACEHOLDER]. An application is only held for follow-up or declined when a listed requirement isn't met — such as an expired/mismatched ID, under age 21, disqualifying MVR item, incomplete/inaccurate details, missing insurance confirmation, or vehicle availability.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "No unconfirmed terms are presented as final: All rates ([APR PLACEHOLDER]), fees ([FEES PLACEHOLDER]), payment deferral/repayment terms ([REPAYMENT SCHEDULE PLACEHOLDER]), and expiration dates ([OFFER EXPIRATION DATE PLACEHOLDER]) must be reviewed in the full written agreement before accepting.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = PlusJakartaSansFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. Bottom CTA Row
                    item(key = "bottom_cta") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Button(
                                onClick = onCheckOptions,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CobaltPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("financing_bottom_check_options_button")
                            ) {
                                Text(
                                    text = "Check your options",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("financing_close_button")
                            ) {
                                Text(
                                    text = "Close",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferHighlightCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    badgeText: String,
    badgeFg: Color,
    badgeBg: Color,
    title: String,
    description: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = PlusJakartaSansFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TermsPlaceholderRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = PlusJakartaSansFontFamily
            ),
            color = CobaltPrimary
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun StepRow(
    stepNumber: String,
    title: String,
    body: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(CobaltContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = CobaltOnContainer
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = PlusJakartaSansFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
