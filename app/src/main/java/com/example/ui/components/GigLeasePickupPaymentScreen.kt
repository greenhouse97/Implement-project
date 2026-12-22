package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AchExceptionItem
import com.example.data.model.BillItemVisualStatus
import com.example.data.model.BillingPaymentChannel
import com.example.data.model.FlexiblePaymentSubmission
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseBillingEngine
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.PaperMailPreferences
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AmberSecondaryContainer
import com.example.ui.theme.AmberSecondaryOnContainer
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltOnContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.EmeraldTertiaryContainer
import com.example.ui.theme.EmeraldTertiaryOnContainer
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GigLeasePickupPaymentScreen(
    application: GigLeaseApplication,
    onSavePickupProgress: (List<String>, String, Boolean) -> Unit,
    onLogPayment: (Long, Int, String) -> Unit,
    onRemovePayment: (String) -> Unit,
    onDismiss: () -> Unit,
    onLogFlexiblePayment: ((FlexiblePaymentSubmission) -> Unit)? = null,
    onSaveAchDecisions: (List<AchExceptionItem>, Long, String) -> Unit = { _, _, _ -> },
    onSavePaperMail: (PaperMailPreferences, String) -> Unit = { _, _ -> }
) {
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val plan = application.effectivePlan()
    val schedule = remember(application) {
        GigLeasePickupPaymentEngine.calculateScheduleProgress(application)
    }

    var localChecklistIds by remember(application.effectiveId(), application.pickupChecklistIds) {
        mutableStateOf(application.pickupChecklistIds.toSet())
    }
    var pickupNote by remember(application.effectiveId(), application.pickupScheduleNote) {
        mutableStateOf(application.pickupScheduleNote)
    }
    var settlementConfirmed by remember(application.effectiveId(), application.pickupSettlementConfirmed) {
        mutableStateOf(application.pickupSettlementConfirmed)
    }

    val checklistProgress = remember(localChecklistIds) {
        GigLeasePickupPaymentEngine.checklistProgress(localChecklistIds)
    }
    val animatedChecklist by animateFloatAsState(
        targetValue = checklistProgress.progressFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pickup_checklist_progress"
    )
    val animatedSchedule by animateFloatAsState(
        targetValue = schedule.progressFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "lease_schedule_progress"
    )

    var showPaymentForm by rememberSaveable { mutableStateOf(false) }
    var selectedPayeDays by rememberSaveable { mutableIntStateOf(1) }
    var customAmountText by remember(application.effectiveId(), plan, selectedPayeDays) {
        val defaultAmt = if (plan == GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN) {
            GigLeasePickupPaymentEngine.PAY_AS_YOU_EARN_DAILY_USD * selectedPayeDays
        } else {
            schedule.defaultLogAmountUsd
        }
        mutableStateOf(defaultAmt.toString())
    }
    var paymentNoteText by rememberSaveable { mutableStateOf("") }
    var declareInsufficientFunds by rememberSaveable { mutableStateOf(false) }
    var selectedChannel by rememberSaveable { mutableStateOf(BillingPaymentChannel.EXTERNAL_ACH) }
    var bankLabelText by remember(application.effectiveId(), application.bankInstitutionLabel) {
        mutableStateOf(application.bankInstitutionLabel)
    }
    var bankLast4Text by remember(application.effectiveId(), application.bankAccountLast4) {
        mutableStateOf(application.bankAccountLast4)
    }
    var paymentError by remember { mutableStateOf<String?>(null) }
    var pendingRemoveLog by remember { mutableStateOf<GigLeasePaymentLog?>(null) }
    val availableStatementPeriods = remember(
        application.leasePaymentLogs,
        application.insufficientFundsDeclaredAtIso,
        application.paperMailUpdatedIso
    ) {
        GigLeaseBillingEngine.availableStatementPeriods(application)
    }
    var selectedStatementPeriodKey by rememberSaveable(application.effectiveId()) {
        mutableStateOf(availableStatementPeriods.firstOrNull()?.key ?: "ALL")
    }
    var showStatementPdfDialog by remember { mutableStateOf(false) }
    var activePdfMailPrefs by remember { mutableStateOf<PaperMailPreferences?>(null) }
    var selectedBillStatusFilter by rememberSaveable { mutableStateOf<BillItemVisualStatus?>(null) }

    val billSummary = remember(application) {
        GigLeaseBillingEngine.calculateBillSummary(application)
    }
    val filteredPaymentLogs = remember(application.leasePaymentLogs, application.achExceptionItems, selectedBillStatusFilter) {
        val target = selectedBillStatusFilter
        if (target == null) {
            application.leasePaymentLogs
        } else {
            application.leasePaymentLogs.filter { entry ->
                GigLeaseBillingEngine.resolveBillItemStatus(entry, application.achExceptionItems) == target
            }
        }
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
                .testTag("gig_lease_pickup_payment_screen"),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("gig_pickup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to application tracker"
                            )
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Pickup & Payments",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = application.vehicleTitle.ifBlank { "Approved Rent-to-Own Vehicle" },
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
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Due-at-Pickup Settlement Card
                    item(key = "settlement_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (settlementConfirmed) EmeraldTertiary.copy(alpha = 0.4f)
                                else AmberSecondary.copy(alpha = 0.4f)
                            ),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                            imageVector = Icons.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = if (settlementConfirmed) EmeraldTertiary else CobaltPrimary
                                        )
                                        Text(
                                            text = "Due-at-Pickup Settlement",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (settlementConfirmed) EmeraldTertiaryContainer else AmberSecondaryContainer
                                    ) {
                                        Text(
                                            text = if (settlementConfirmed) "Confirmed" else "Pending",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (settlementConfirmed) EmeraldTertiaryOnContainer else AmberSecondaryOnContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CobaltContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "\$0 credit check · \$0 traditional down · ${plan.buyoutLabel}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = CobaltOnContainer
                                        )
                                        HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.16f))
                                        PickupLedgerRow("First period payment", nf.format(application.firstPeriodUsd))
                                        PickupLedgerRow("Refundable security deposit", nf.format(application.refundableDepositUsd))
                                        PickupLedgerRow(
                                            "Background check fee",
                                            if (application.backgroundCheckFeeWaived) "\$0 (Waived)" else nf.format(application.backgroundCheckFeeUsd)
                                        )
                                        HorizontalDivider(color = CobaltPrimary.copy(alpha = 0.22f))
                                        PickupLedgerRow("Total Due at Pickup", nf.format(application.totalDueAtPickupUsd), bold = true)
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mark due-at-pickup paid at handoff",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settlementConfirmed,
                                        onCheckedChange = { checked ->
                                            settlementConfirmed = checked
                                            onSavePickupProgress(
                                                localChecklistIds.toList(),
                                                pickupNote,
                                                checked
                                            )
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldTertiary),
                                        modifier = Modifier.testTag("gig_pickup_settlement_switch")
                                    )
                                }
                            }
                        }
                    }

                    // 2. 5-Item Interactive Pre-Pickup Checklist
                    item(key = "checklist_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.24f)),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = CobaltPrimary)
                                        Text(
                                            text = "Pre-Pickup Checklist",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Text(
                                        text = "${checklistProgress.completedCount}/${checklistProgress.totalCount}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (checklistProgress.readyForPickup) EmeraldTertiary else CobaltPrimary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedChecklist },
                                    color = if (checklistProgress.readyForPickup) EmeraldTertiary else CobaltPrimary,
                                    trackColor = CobaltContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )

                                GigLeasePickupPaymentEngine.PICKUP_CHECKLIST_ITEMS.forEach { item ->
                                    val checked = item.id in localChecklistIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val updated = if (checked) {
                                                    localChecklistIds - item.id
                                                } else {
                                                    localChecklistIds + item.id
                                                }
                                                localChecklistIds = updated
                                                onSavePickupProgress(
                                                    updated.toList(),
                                                    pickupNote,
                                                    settlementConfirmed
                                                )
                                            }
                                            .padding(vertical = 4.dp)
                                            .testTag("gig_pickup_item_${item.id}"),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(checkedColor = EmeraldTertiary)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = item.detail,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = PlusJakartaSansFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = pickupNote,
                                    onValueChange = {
                                        if (it.length <= GigLeasePickupPaymentEngine.MAX_PICKUP_NOTE_CHARS) {
                                            pickupNote = it
                                        }
                                    },
                                    label = { Text("Preferred pickup date, time & location") },
                                    placeholder = { Text("e.g. Saturday 10:30 AM · Fleet Hub") },
                                    maxLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gig_pickup_note_input")
                                )

                                OutlinedButton(
                                    onClick = {
                                        onSavePickupProgress(
                                            localChecklistIds.toList(),
                                            pickupNote,
                                            settlementConfirmed
                                        )
                                    },
                                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("gig_pickup_save_note_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Pickup Window", color = CobaltPrimary)
                                }
                            }
                        }
                    }

                    // 2b. Flexible Bill & Carried-Forward Shortfall Summary
                    item(key = "bill_summary_card") {
                        CurrentBillAndRolloverSummaryCard(application = application)
                    }

                    // 2c. Comprehensive Monthly Statement PDF Generator & Download
                    item(key = "monthly_statement_card") {
                        MonthlyStatementPdfCard(
                            application = application,
                            availablePeriods = availableStatementPeriods,
                            selectedPeriodKey = selectedStatementPeriodKey,
                            onSelectPeriod = { selectedStatementPeriodKey = it },
                            onOpenStatementPreview = { _ ->
                                activePdfMailPrefs = null
                                showStatementPdfDialog = true
                            }
                        )
                    }

                    // 3. Plan-Specific Payment Schedule Tracker
                    item(key = "schedule_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.3f)),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = EmeraldTertiary)
                                        Column {
                                            Text(
                                                text = "Payment Schedule",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = plan.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = PlusJakartaSansFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (plan.transfersTitle) EmeraldTertiaryContainer else CobaltContainer
                                    ) {
                                        Text(
                                            text = "${schedule.completedFullWeeks}/${schedule.targetWeeks} wks",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (plan.transfersTitle) EmeraldTertiaryOnContainer else CobaltOnContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { animatedSchedule },
                                    color = if (plan.transfersTitle) EmeraldTertiary else CobaltPrimary,
                                    trackColor = if (plan.transfersTitle) EmeraldTertiaryContainer else CobaltContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Logged Total",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = nf.format(schedule.totalLoggedPaymentsUsd),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = EmeraldTertiary
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Remaining Term",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${schedule.remainingWeeks} wks left",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Text(
                                    text = buildString {
                                        append("${schedule.milestoneLabel} · ${schedule.nextDueLabel}")
                                        if (application.firstDueDateIso.isNotBlank()) {
                                            append(" · Chosen first due date: ${application.firstDueDateIso} (${application.firstDueDateOffsetDays}d)")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Button(
                                    onClick = { showPaymentForm = !showPaymentForm },
                                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("gig_payment_toggle_log_form_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (showPaymentForm) "Hide Payment Entry" else "Log Payment")
                                }

                                AnimatedVisibility(
                                    visible = showPaymentForm,
                                    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                                    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (plan == GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN) {
                                                Text(
                                                    text = "Pay As You Earn Prepay Days",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    listOf(1 to "1 day (\$60)", 3 to "3 days (\$180)", 7 to "7 days (\$420)").forEach { (days, label) ->
                                                        FilterChip(
                                                            selected = selectedPayeDays == days,
                                                            onClick = { selectedPayeDays = days },
                                                            label = { Text(label) },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = CobaltContainer,
                                                                selectedLabelColor = CobaltOnContainer
                                                            ),
                                                            modifier = Modifier
                                                                .heightIn(min = 48.dp)
                                                                .testTag("gig_paye_days_chip_$days")
                                                        )
                                                    }
                                                }
                                            }
                                            OutlinedTextField(
                                                value = customAmountText,
                                                onValueChange = {
                                                    customAmountText = it.filter(Char::isDigit).take(6)
                                                    paymentError = null
                                                },
                                                label = { Text("Amount paid anytime (USD)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                isError = paymentError != null,
                                                supportingText = paymentError?.let { msg -> { Text(msg) } },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("gig_payment_amount_input")
                                            )

                                            Text(
                                                text = "Payment channel (external reference only)",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                BillingPaymentChannel.entries.forEach { channel ->
                                                    FilterChip(
                                                        selected = selectedChannel == channel,
                                                        onClick = { selectedChannel = channel },
                                                        label = { Text(channel.label) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = CobaltContainer,
                                                            selectedLabelColor = CobaltOnContainer
                                                        ),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("gig_payment_channel_${channel.key}")
                                                    )
                                                }
                                            }

                                            AnimatedVisibility(visible = selectedChannel == BillingPaymentChannel.EXTERNAL_ACH) {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        OutlinedTextField(
                                                            value = bankLabelText,
                                                            onValueChange = {
                                                                bankLabelText = it.take(GigLeaseBillingEngine.MAX_INSTITUTION_CHARS)
                                                            },
                                                            label = { Text("Bank nickname") },
                                                            placeholder = { Text("e.g. Chase Checking") },
                                                            singleLine = true,
                                                            modifier = Modifier
                                                                .weight(1.4f)
                                                                .testTag("gig_payment_bank_label_input")
                                                        )
                                                        OutlinedTextField(
                                                            value = bankLast4Text,
                                                            onValueChange = {
                                                                bankLast4Text = it.filter(Char::isDigit).take(4)
                                                            },
                                                            label = { Text("Last 4") },
                                                            placeholder = { Text("4821") },
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                            singleLine = true,
                                                            modifier = Modifier
                                                                .weight(0.8f)
                                                                .testTag("gig_payment_bank_last4_input")
                                                        )
                                                    }
                                                    Text(
                                                        text = "Masked last 4 digits only — do not enter full bank account or routing numbers.",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        declareInsufficientFunds = !declareInsufficientFunds
                                                        paymentError = null
                                                    }
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Declare insufficient funds",
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                    Text(
                                                        text = "Add any unpaid balance onto your next due bill",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = declareInsufficientFunds,
                                                    onCheckedChange = {
                                                        declareInsufficientFunds = it
                                                        paymentError = null
                                                    },
                                                    colors = SwitchDefaults.colors(checkedTrackColor = AmberSecondary),
                                                    modifier = Modifier.testTag("gig_payment_insufficient_funds_switch")
                                                )
                                            }

                                            val parsedPreviewAmount = customAmountText.toLongOrNull() ?: 0L
                                            val previewRollover = if (declareInsufficientFunds) {
                                                (billSummary.currentBillDueUsd - parsedPreviewAmount).coerceAtLeast(0L)
                                            } else {
                                                0L
                                            }
                                            if (declareInsufficientFunds) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = AmberSecondaryContainer.copy(alpha = 0.6f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "Paying ${nf.format(parsedPreviewAmount)} now · Adding ${nf.format(previewRollover)} to next due bill (total ${nf.format(billSummary.basePeriodDueUsd + previewRollover)}).",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        color = AmberSecondaryOnContainer,
                                                        modifier = Modifier
                                                            .padding(10.dp)
                                                            .testTag("gig_payment_rollover_preview_text")
                                                    )
                                                }
                                            }

                                            OutlinedTextField(
                                                value = paymentNoteText,
                                                onValueChange = {
                                                    if (it.length <= GigLeasePickupPaymentEngine.MAX_PAYMENT_NOTE_CHARS) {
                                                        paymentNoteText = it
                                                    }
                                                },
                                                label = { Text("Receipt or reference note (optional)") },
                                                placeholder = { Text("No bank or card numbers") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("gig_payment_note_input")
                                            )
                                            Button(
                                                onClick = {
                                                    val parsed = customAmountText.toLongOrNull() ?: 0L
                                                    if (!declareInsufficientFunds && parsed <= 0L) {
                                                        paymentError = "Enter an amount greater than \$0."
                                                        return@Button
                                                    }
                                                    val days = if (plan == GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN) {
                                                        selectedPayeDays
                                                    } else {
                                                        7
                                                    }
                                                    if (onLogFlexiblePayment != null) {
                                                        onLogFlexiblePayment(
                                                            FlexiblePaymentSubmission(
                                                                amountUsd = parsed,
                                                                daysCovered = if (declareInsufficientFunds && parsed == 0L) 0 else days,
                                                                channel = selectedChannel,
                                                                declareInsufficientFunds = declareInsufficientFunds,
                                                                institutionLabel = bankLabelText,
                                                                bankLast4 = bankLast4Text,
                                                                referenceNote = paymentNoteText
                                                            )
                                                        )
                                                    } else {
                                                        onLogPayment(parsed, days, paymentNoteText)
                                                    }
                                                    paymentNoteText = ""
                                                    declareInsufficientFunds = false
                                                    showPaymentForm = false
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("gig_payment_submit_log_button")
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (declareInsufficientFunds) {
                                                        "Confirm Shortfall & Roll Balance"
                                                    } else {
                                                        "Save Payment Log"
                                                    },
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3b. Flagged External ACH Return-vs-Pay Cutoff Decision Panel
                    item(key = "ach_exception_card") {
                        AchExceptionDecisionCard(
                            application = application,
                            onSaveAchDecision = onSaveAchDecisions
                        )
                    }

                    // 4. Payment Logbook History & Visual Status Chips
                    item(key = "history_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Recorded Payment History (${application.leasePaymentLogs.size})",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            if (application.leasePaymentLogs.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedBillStatusFilter == null,
                                        onClick = { selectedBillStatusFilter = null },
                                        label = { Text("All (${application.leasePaymentLogs.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CobaltContainer,
                                            selectedLabelColor = CobaltOnContainer
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("gig_bill_filter_ALL")
                                    )
                                    BillItemVisualStatus.entries.forEach { statusOption ->
                                        val count = application.leasePaymentLogs.count { log ->
                                            GigLeaseBillingEngine.resolveBillItemStatus(log, application.achExceptionItems) == statusOption
                                        }
                                        val selectedBg = when (statusOption) {
                                            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryContainer
                                            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryContainer
                                            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltContainer
                                        }
                                        val selectedFg = when (statusOption) {
                                            BillItemVisualStatus.PAID_IN_FULL -> EmeraldTertiaryOnContainer
                                            BillItemVisualStatus.SHORTFALL_ROLLED_OVER -> AmberSecondaryOnContainer
                                            BillItemVisualStatus.PENDING_ACH_CUTOFF -> CobaltOnContainer
                                        }
                                        FilterChip(
                                            selected = selectedBillStatusFilter == statusOption,
                                            onClick = {
                                                selectedBillStatusFilter =
                                                    if (selectedBillStatusFilter == statusOption) null else statusOption
                                            },
                                            label = { Text("${statusOption.label} ($count)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = selectedBg,
                                                selectedLabelColor = selectedFg
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("gig_bill_filter_${statusOption.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (application.leasePaymentLogs.isEmpty()) {
                        item(key = "history_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "No payments logged yet. Tap Log Payment after each weekly or daily payment to track progress.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (filteredPaymentLogs.isEmpty()) {
                        item(key = "history_filter_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No bill items currently match \"${selectedBillStatusFilter?.label.orEmpty()}\".",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredPaymentLogs,
                            key = { "paylog_${it.paymentId}" }
                        ) { entry ->
                            BillHistoryItemCard(
                                entry = entry,
                                achExceptionItems = application.achExceptionItems,
                                onRequestRemove = { pendingRemoveLog = entry }
                            )
                        }
                    }

                    // 4b. Paper Billing & Legal Document Mailing Preferences + PDF
                    item(key = "paper_mail_card") {
                        PaperMailPreferencesCard(
                            application = application,
                            onSavePaperMail = onSavePaperMail,
                            onOpenPdfPreview = { prefs ->
                                activePdfMailPrefs = prefs
                                showStatementPdfDialog = true
                            }
                        )
                    }

                    // 5. Late-Payment & Hardship Support Safeguards
                    item(key = "hardship_support") {
                        var showPickupHardship by rememberSaveable { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gig_pickup_hardship_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showPickupHardship = !showPickupHardship }
                                        .testTag("gig_pickup_hardship_toggle"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Late-Payment & Hardship Options",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = CobaltPrimary
                                    )
                                    AnimatedExpandChevron(
                                        expanded = showPickupHardship,
                                        tint = CobaltPrimary,
                                        contentDescription = "Toggle hardship options"
                                    )
                                }
                                AnimatedVisibility(
                                    visible = showPickupHardship,
                                    enter = eligibilityExpandTransition(),
                                    exit = eligibilityCollapseTransition()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(top = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        GigLeaseResponsibilityEngine.HARDSHIP_AND_LATE_OPTIONS.forEach { option ->
                                            Text(
                                                text = "• $option",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        GigLeaseResponsibilityEngine.MISSED_PAYMENT_CONSEQUENCES.forEach { item ->
                                            Text(
                                                text = "• $item",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Privacy & Self-Logged Disclaimer Footer
                    item(key = "disclaimer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = "Self-logged driver tracking ledger for your personal records. Local Lemon Car never asks for or stores bank account, routing, or card numbers.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    pendingRemoveLog?.let { log ->
        AlertDialog(
            onDismissRequest = { pendingRemoveLog = null },
            title = {
                Text(
                    text = "Remove payment entry?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            },
            text = {
                Text(
                    text = "Remove ${nf.format(log.amountUsd)} (${log.paidDateIso}) from your tracking ledger?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PlusJakartaSansFontFamily)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemovePayment(log.paymentId)
                        pendingRemoveLog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_payment_confirm_remove_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveLog = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showStatementPdfDialog) {
        val mailPrefsForDialog = activePdfMailPrefs ?: GigLeaseBillingEngine.defaultPaperMailPreferences(application)
        val dialogPacket = remember(application, mailPrefsForDialog, selectedStatementPeriodKey) {
            GigLeaseStatementPdfExporter.buildPacket(
                application = application,
                mailPrefs = mailPrefsForDialog,
                statementPeriodKey = selectedStatementPeriodKey
            )
        }
        GigLeaseStatementPdfDialog(
            packet = dialogPacket,
            onDismiss = {
                showStatementPdfDialog = false
                activePdfMailPrefs = null
            },
            availablePeriods = availableStatementPeriods,
            selectedPeriodKey = selectedStatementPeriodKey,
            onSelectPeriod = { selectedStatementPeriodKey = it }
        )
    }
}

@Composable
private fun PickupLedgerRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) {
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSansFontFamily)
            },
            color = if (bold) CobaltOnContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) {
                MaterialTheme.typography.titleSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            color = if (bold) CobaltPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}
