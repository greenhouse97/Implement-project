package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GigIntendedUse
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseEngine
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseResponsibilityEngine
import com.example.data.model.GigPlatformOption
import com.example.data.model.IncomeCadenceOption
import com.example.data.model.MockMvrCheckInput
import com.example.data.model.PreAgreementScheduleSummary
import com.example.data.model.UiState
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

private val GigStepTitles = listOf(
    "Identity & MVR",
    "Gig Proof",
    "Payment Ledger",
    "Insurance & Sign"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GigLeaseApplicationScreen(
    initialApplication: GigLeaseApplication,
    saveState: UiState<GigLeaseApplication> = UiState.Loading,
    onSaveApplication: (GigLeaseApplication, Boolean, (Result<GigLeaseApplication>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val nf = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var draft by remember(initialApplication.effectiveId()) { mutableStateOf(initialApplication) }
    var isSaving by remember { mutableStateOf(false) }
    var showLegalDisclosures by rememberSaveable { mutableStateOf(false) }
    var showCoverageNote by rememberSaveable { mutableStateOf(true) }
    var weeklyIncomeText by rememberSaveable { mutableStateOf("") }
    var weeklyBillsText by rememberSaveable { mutableStateOf("") }
    var pendingRetryApp by remember { mutableStateOf<GigLeaseApplication?>(null) }

    val progressTarget = (currentStep + 1).toFloat() / GigStepTitles.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "gig_lease_progress"
    )

    val feeWaived = remember(draft.activeGigPlatforms, draft.gigApprovalScreenshotBase64) {
        GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
            selectedPlatformKeys = draft.activeGigPlatforms,
            hasApprovalScreenshot = !draft.gigApprovalScreenshotBase64.isNullOrBlank()
        )
    }
    val ledger = remember(draft.planType, feeWaived) {
        GigLeaseEngine.calculateLedger(draft.effectivePlan(), feeWaived)
    }
    val scheduleSummary = remember(draft.planType, feeWaived, draft.firstDueDateOffsetDays) {
        GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
            plan = draft.effectivePlan(),
            backgroundCheckWaived = feeWaived,
            requestedDelayDays = draft.firstDueDateOffsetDays
        )
    }

    LaunchedEffect(saveState) {
        if (saveState is UiState.Error) {
            val res = snackbarHostState.showSnackbar(
                message = saveState.message,
                actionLabel = "Retry",
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                pendingRetryApp?.let { retryTarget ->
                    isSaving = true
                    onSaveApplication(retryTarget, retryTarget.status == GigLeaseApplicationStatus.SUBMITTED.key) {
                        isSaving = false
                    }
                }
            }
        }
    }

    fun triggerSave(target: GigLeaseApplication, isSubmit: Boolean, closeOnSuccess: Boolean) {
        val synced = target.copy(
            backgroundCheckFeeWaived = feeWaived,
            firstPeriodUsd = ledger.firstPeriodUsd,
            refundableDepositUsd = ledger.refundableDepositUsd,
            backgroundCheckFeeUsd = ledger.backgroundCheckFeeUsd,
            totalDueAtPickupUsd = ledger.totalDueAtPickupUsd
        )
        pendingRetryApp = synced
        isSaving = true
        onSaveApplication(synced, isSubmit) { result ->
            isSaving = false
            result.onSuccess { saved ->
                draft = saved
                pendingRetryApp = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isSubmit) "Application submitted! We'll review your MVR shortly."
                        else "Draft saved securely to your account."
                    )
                }
                if (closeOnSuccess) onDismiss()
            }.onFailure { err ->
                scope.launch {
                    val action = snackbarHostState.showSnackbar(
                        message = err.message ?: "Could not save application. Check connection.",
                        actionLabel = "Retry",
                        duration = SnackbarDuration.Long
                    )
                    if (action == SnackbarResult.ActionPerformed) {
                        triggerSave(synced, isSubmit, closeOnSuccess)
                    }
                }
            }
        }
    }

    // Zero-permission Android Photo Picker launchers
    val licensePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    GigLeaseEngine.compressUriToBase64Thumbnail(context, uri)
                }
                res.onSuccess { base64 ->
                    draft = draft.copy(licensePhotoBase64 = base64)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Could not attach license photo.")
                }
            }
        }
    }

    val gigScreenshotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    GigLeaseEngine.compressUriToBase64Thumbnail(context, uri)
                }
                res.onSuccess { base64 ->
                    draft = draft.copy(gigApprovalScreenshotBase64 = base64)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Could not attach screenshot.")
                }
            }
        }
    }

    LaunchedEffect(currentStep) {
        scrollState.animateScrollTo(0)
    }

    BackHandler {
        if (currentStep > 0) currentStep -= 1 else onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gig_lease_application_screen"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Column {
                                    Text(
                                        text = "Rent-to-Own & Gig Approval",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Step ${currentStep + 1} of ${GigStepTitles.size} · ${GigStepTitles[currentStep]}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = PlusJakartaSansFontFamily
                                        ),
                                        color = CobaltPrimary
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { if (currentStep > 0) currentStep -= 1 else onDismiss() },
                                    modifier = Modifier.testTag("gig_lease_back_icon")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            },
                            actions = {
                                TextButton(
                                    onClick = {
                                        triggerSave(
                                            target = draft.copy(status = GigLeaseApplicationStatus.DRAFT.key),
                                            isSubmit = false,
                                            closeOnSuccess = false
                                        )
                                    },
                                    enabled = !isSaving,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("gig_lease_save_draft_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Save,
                                        contentDescription = null,
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Draft", color = CobaltPrimary)
                                }
                            }
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = CobaltPrimary,
                            trackColor = CobaltContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )
                    }
                },
                bottomBar = {
                    Surface(tonalElevation = 4.dp, shadowElevation = 6.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (currentStep > 0) currentStep -= 1 else onDismiss() },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gig_lease_prev_button")
                            ) {
                                Text(if (currentStep > 0) "Back" else "Close", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    when (currentStep) {
                                        0 -> {
                                            val err = GigLeaseEngine.validateStepA(draft)
                                            if (err != null) {
                                                scope.launch { snackbarHostState.showSnackbar(err) }
                                            } else {
                                                currentStep = 1
                                            }
                                        }
                                        1 -> {
                                            val err = GigLeaseEngine.validateStepB(draft)
                                            if (err != null) {
                                                scope.launch { snackbarHostState.showSnackbar(err) }
                                            } else {
                                                currentStep = 2
                                            }
                                        }
                                        2 -> currentStep = 3
                                        else -> {
                                            val err = GigLeaseEngine.validateSubmission(draft)
                                            if (err != null) {
                                                scope.launch { snackbarHostState.showSnackbar(err) }
                                            } else {
                                                triggerSave(
                                                    target = draft.copy(status = GigLeaseApplicationStatus.SUBMITTED.key),
                                                    isSubmit = true,
                                                    closeOnSuccess = true
                                                )
                                            }
                                        }
                                    }
                                },
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (currentStep == 3) EmeraldTertiary else CobaltPrimary
                                ),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag(if (currentStep == 3) "gig_lease_submit_button" else "gig_lease_next_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (currentStep == 3) "Submit Application" else "Continue",
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (currentStep == 3) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Vehicle pill if launched from an eligible listing
                    if (draft.vehicleTitle.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CobaltContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Vehicle: ${draft.vehicleTitle}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CobaltOnContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Mandatory TILA / UDAAP / ECOA Non-Deceptive Disclosure Card (expandable)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberSecondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gig_lease_tila_disclosure_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showLegalDisclosures = !showLegalDisclosures },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Policy, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Program Disclosure (Lease-to-Own)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = AmberSecondaryOnContainer
                                    )
                                    Text(
                                        text = "Not a loan or traditional car sale. Due-at-pickup charges apply.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberSecondaryOnContainer
                                    )
                                }
                                AnimatedExpandChevron(
                                    expanded = showLegalDisclosures,
                                    tint = AmberSecondary,
                                    contentDescription = "Toggle program disclosures"
                                )
                            }
                            AnimatedVisibility(
                                visible = showLegalDisclosures,
                                enter = eligibilityExpandTransition(),
                                exit = eligibilityCollapseTransition()
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "• No traditional credit score required — eligibility is based on a valid government-issued ID, age 21+, and driving record (MVR) review. \$0 traditional down payment and \$0 buyout apply separately from actual due-at-pickup charges (\$250 refundable security deposit + first payment period + conditional \$40 background check if not waived).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberSecondaryOnContainer
                                    )
                                    Text(
                                        text = "• Why an application may be held or declined: Applications that meet every listed requirement move forward for approval. An application is only held (Action Needed) or declined for specific reasons — expired, unreadable, or mismatched ID; under age 21; disqualifying MVR items (suspended license, recent DUI/DWI, or major at-fault accident); missing required insurance; incomplete/inaccurate details; or vehicle availability.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberSecondaryOnContainer
                                    )
                                    Text(
                                        text = "• ECOA & Privacy Notice: We do not discriminate on protected characteristics. Driver's license data and MVR consent are stored privately in your account for screening only and are never shown on public listings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberSecondaryOnContainer
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "gig_lease_step_body"
                    ) { step ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (step) {
                                0 -> StepAIdentityAndMvr(
                                    draft = draft,
                                    onUpdate = { draft = it },
                                    onPickLicensePhoto = {
                                        licensePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )

                                1 -> StepBGigProof(
                                    draft = draft,
                                    feeWaived = feeWaived,
                                    onUpdate = { draft = it },
                                    onPickScreenshot = {
                                        gigScreenshotPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )

                                2 -> StepCPlanAndLedger(
                                    draft = draft,
                                    ledger = ledger,
                                    schedule = scheduleSummary,
                                    nf = nf,
                                    showCoverageNote = showCoverageNote,
                                    weeklyIncomeText = weeklyIncomeText,
                                    weeklyBillsText = weeklyBillsText,
                                    onWeeklyIncomeChange = { weeklyIncomeText = it },
                                    onWeeklyBillsChange = { weeklyBillsText = it },
                                    onToggleCoverageNote = { showCoverageNote = !showCoverageNote },
                                    onUpdate = { draft = it }
                                )

                                3 -> StepDInsuranceAndSubmit(
                                    draft = draft,
                                    ledger = ledger,
                                    schedule = scheduleSummary,
                                    nf = nf,
                                    onUpdate = { draft = it }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun StepAIdentityAndMvr(
    draft: GigLeaseApplication,
    onUpdate: (GigLeaseApplication) -> Unit,
    onPickLicensePhoto: () -> Unit
) {
    val ageYears = remember(draft.dateOfBirth) { GigLeaseEngine.calculateAgeYears(draft.dateOfBirth) }
    val underageError = draft.dateOfBirth.length >= 8 && ageYears != null && ageYears < GigLeaseEngine.MIN_DRIVER_AGE_YEARS
    val licensePreview = remember(draft.licensePhotoBase64) { decodeThumbnail(draft.licensePhotoBase64) }

    SectionCard("Driver Identity & Address", Icons.Rounded.Badge) {
        OutlinedTextField(
            value = draft.dateOfBirth,
            onValueChange = { onUpdate(draft.copy(dateOfBirth = it.take(10))) },
            label = { Text("Date of Birth (MM/DD/YYYY)") },
            placeholder = { Text("05/12/1995") },
            isError = underageError,
            supportingText = {
                if (underageError) {
                    Text("Must be at least 21 years old to qualify.")
                } else if (ageYears != null && ageYears >= 21) {
                    Text("Age $ageYears verified (21+ met).", color = EmeraldTertiary)
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gig_dob_input")
        )
        OutlinedTextField(
            value = draft.streetAddress,
            onValueChange = { onUpdate(draft.copy(streetAddress = it.take(120))) },
            label = { Text("Current Street Address") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gig_address_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft.city,
                onValueChange = { onUpdate(draft.copy(city = it.take(80))) },
                label = { Text("City") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("gig_city_input")
            )
            OutlinedTextField(
                value = draft.stateCode,
                onValueChange = { onUpdate(draft.copy(stateCode = GigLeaseEngine.normalizeStateCode(it))) },
                label = { Text("State") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .weight(0.7f)
                    .testTag("gig_state_input")
            )
            OutlinedTextField(
                value = draft.zipCode,
                onValueChange = { onUpdate(draft.copy(zipCode = it.filter(Char::isDigit).take(5))) },
                label = { Text("ZIP") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("gig_zip_input")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft.driverLicenseNumber,
                onValueChange = { onUpdate(draft.copy(driverLicenseNumber = it.take(40))) },
                label = { Text("Driver's License #") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("gig_dl_number_input")
            )
            OutlinedTextField(
                value = draft.licenseExpiration,
                onValueChange = { onUpdate(draft.copy(licenseExpiration = it.take(10))) },
                label = { Text("Exp (MM/YYYY)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gig_dl_exp_input")
            )
        }
        Text(
            text = "Stored strictly in your private account — never published on listings.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    SectionCard("Driver's License Photo (Photo Picker)", Icons.Rounded.AddPhotoAlternate) {
        PhotoPickerThumbnailCard(
            title = if (licensePreview != null) "Driver's License Attached" else "Upload Driver's License Photo",
            subtitle = "Uses Android Photo Picker — zero storage permissions requested.",
            bitmap = licensePreview,
            buttonLabel = if (licensePreview != null) "Replace Photo" else "Choose Photo",
            tag = "gig_pick_license_button",
            onClick = onPickLicensePhoto
        )
    }

    SectionCard("Driving History & MVR Consent", Icons.Rounded.VerifiedUser) {
        Text(
            text = "No traditional credit score required — eligibility is based on your valid government-issued ID, age 21+, and driving record (MVR) below.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CivicCheckboxRow(
            checked = draft.licenseValidNonSuspended,
            label = "My license is valid and not suspended (if recently moved, I can provide out-of-state residency proof).",
            tag = "gig_attest_valid_license",
            onCheckedChange = { onUpdate(draft.copy(licenseValidNonSuspended = it)) }
        )
        CivicCheckboxRow(
            checked = draft.noDuiPast5Years,
            label = "No DUI / DWI convictions in the past 5 years.",
            tag = "gig_attest_no_dui",
            onCheckedChange = { onUpdate(draft.copy(noDuiPast5Years = it)) }
        )
        CivicCheckboxRow(
            checked = draft.noMajorAccidentsPast3Years,
            label = "No major at-fault accidents in the past 3 years.",
            tag = "gig_attest_no_accidents",
            onCheckedChange = { onUpdate(draft.copy(noMajorAccidentsPast3Years = it)) }
        )
        HorizontalDivider()
        CivicCheckboxRow(
            checked = draft.mvrConsentAccepted,
            label = "I authorize the fleet partner and its insurance partner to obtain my driving record (MVR) and understand approval depends on it.",
            tag = "gig_mvr_consent_checkbox",
            accentColor = CobaltPrimary,
            onCheckedChange = { onUpdate(draft.copy(mvrConsentAccepted = it)) }
        )
    }

    SimulatedMvrPreCheckCard(
        input = remember(draft) { MockMvrCheckInput.fromApplication(draft) },
        editableFields = false,
        initiallyExpanded = true,
        testTagPrefix = "gig_step_a_mvr_precheck"
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepBGigProof(
    draft: GigLeaseApplication,
    feeWaived: Boolean,
    onUpdate: (GigLeaseApplication) -> Unit,
    onPickScreenshot: () -> Unit
) {
    val screenshotBitmap = remember(draft.gigApprovalScreenshotBase64) {
        decodeThumbnail(draft.gigApprovalScreenshotBase64)
    }

    SectionCard("Intended Vehicle Use", Icons.Rounded.DirectionsCar) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GigIntendedUse.entries.forEach { use ->
                val selected = use.key in draft.intendedUses
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) draft.intendedUses - use.key else draft.intendedUses + use.key
                        onUpdate(draft.copy(intendedUses = updated))
                    },
                    label = { Text(use.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CobaltContainer,
                        selectedLabelColor = CobaltOnContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_use_${use.key.lowercase(Locale.US)}")
                )
            }
        }
    }

    SectionCard("Active Gig Platforms", Icons.Rounded.VerifiedUser) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GigPlatformOption.entries.forEach { platform ->
                val selected = platform.key in draft.activeGigPlatforms
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) {
                            draft.activeGigPlatforms - platform.key
                        } else {
                            draft.activeGigPlatforms + platform.key
                        }
                        onUpdate(draft.copy(activeGigPlatforms = updated))
                    },
                    label = { Text(platform.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldTertiaryContainer,
                        selectedLabelColor = EmeraldTertiaryOnContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gig_platform_${platform.key.lowercase(Locale.US)}")
                )
            }
        }
    }

    // Amber / Emerald callout for $40 background check waiver
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (feeWaived) EmeraldTertiaryContainer.copy(alpha = 0.7f) else AmberSecondaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (feeWaived) EmeraldTertiary.copy(alpha = 0.5f) else AmberSecondary.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_fee_waiver_callout")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (feeWaived) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                contentDescription = null,
                tint = if (feeWaived) EmeraldTertiary else AmberSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (feeWaived) {
                    "$40 background check fee WAIVED! Your active platform approval screenshot qualifies."
                } else {
                    "Upload an active approval screenshot from Uber, Lyft, Amazon Flex, or another qualifying platform to waive the $40 background check fee. Otherwise, $40 applies at pickup."
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (feeWaived) EmeraldTertiaryOnContainer else AmberSecondaryOnContainer
            )
        }
    }

    SectionCard("Optional Gig-Platform Approval Screenshot", Icons.Rounded.AddPhotoAlternate) {
        PhotoPickerThumbnailCard(
            title = if (screenshotBitmap != null) "Approval Screenshot Attached" else "Upload Active Platform Screenshot",
            subtitle = "Optional · Used to verify active gig status for the $40 fee waiver.",
            bitmap = screenshotBitmap,
            buttonLabel = if (screenshotBitmap != null) "Replace Screenshot" else "Choose Screenshot",
            tag = "gig_pick_screenshot_button",
            onClick = onPickScreenshot
        )
    }
}

@Composable
private fun StepCPlanAndLedger(
    draft: GigLeaseApplication,
    ledger: com.example.data.model.GigLeaseLedgerBreakdown,
    schedule: PreAgreementScheduleSummary,
    nf: NumberFormat,
    showCoverageNote: Boolean,
    weeklyIncomeText: String,
    weeklyBillsText: String,
    onWeeklyIncomeChange: (String) -> Unit,
    onWeeklyBillsChange: (String) -> Unit,
    onToggleCoverageNote: () -> Unit,
    onUpdate: (GigLeaseApplication) -> Unit
) {
    val selectedPlan = draft.effectivePlan()

    Text(
        text = "Choose Your Track",
        style = MaterialTheme.typography.titleSmall.copy(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold
        )
    )

    GigLeasePlanType.entries.forEach { plan ->
        val selected = plan == selectedPlan
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) CobaltContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) CobaltPrimary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUpdate(draft.copy(planType = plan.key)) }
                .testTag("gig_plan_${plan.key.lowercase(Locale.US)}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) CobaltOnContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (plan.transfersTitle) EmeraldTertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = plan.buyoutLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (plan.transfersTitle) EmeraldTertiaryOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = plan.cadenceSummary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CobaltPrimary
                )
                Text(
                    text = plan.termSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Live "Due at Pickup" Civic Ledger
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, CobaltPrimary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gig_due_at_pickup_ledger")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Due at Pickup Civic Ledger",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Text(
                text = "Separate from $0 credit check, $0 traditional down payment, and $0 buyout.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()
            LedgerRow("First period (${selectedPlan.buyoutLabel})", nf.format(ledger.firstPeriodUsd))
            LedgerRow("Refundable security deposit", nf.format(ledger.refundableDepositUsd))
            LedgerRow(
                label = "Conditional background check",
                value = if (ledger.backgroundCheckWaived) "WAIVED ($0)" else nf.format(ledger.backgroundCheckFeeUsd),
                highlightColor = if (ledger.backgroundCheckWaived) EmeraldTertiary else AmberSecondary
            )
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Due at Pickup",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = nf.format(ledger.totalDueAtPickupUsd),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = CobaltPrimary,
                    modifier = Modifier.testTag("gig_ledger_total_amount")
                )
            }
        }
    }

    // Included Benefits Card
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldTertiaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleCoverageNote),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Included Fleet Benefits",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldTertiaryOnContainer,
                    modifier = Modifier.weight(1f)
                )
                AnimatedExpandChevron(
                    expanded = showCoverageNote,
                    tint = EmeraldTertiary,
                    contentDescription = "Toggle included benefits"
                )
            }
            AnimatedVisibility(
                visible = showCoverageNote,
                enter = eligibilityExpandTransition(),
                exit = eligibilityCollapseTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Text("• Routine maintenance: oil changes, filters, battery, and tires", style = MaterialTheme.typography.bodySmall, color = EmeraldTertiaryOnContainer)
                    Text("• Up to $300/month toward full-coverage insurance", style = MaterialTheme.typography.bodySmall, color = EmeraldTertiaryOnContainer)
                    Text("• GPS & dash cam protection included", style = MaterialTheme.typography.bodySmall, color = EmeraldTertiaryOnContainer)
                }
            }
        }
    }

    FlexibleFirstDueDateSection(
        schedule = schedule,
        selectedCadence = IncomeCadenceOption.fromKey(draft.incomeCadence),
        nf = nf,
        onSelectCadenceAndDelay = { cadence, delay ->
            val updatedSchedule = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
                plan = selectedPlan,
                backgroundCheckWaived = ledger.backgroundCheckWaived,
                requestedDelayDays = delay
            )
            onUpdate(
                draft.copy(
                    incomeCadence = cadence.key,
                    firstDueDateOffsetDays = updatedSchedule.firstDueDateOffsetDays,
                    firstDueDateIso = updatedSchedule.firstDueDateIso
                )
            )
        },
        onChangeDelayDays = { delay ->
            val updatedSchedule = GigLeaseResponsibilityEngine.buildPreAgreementSchedule(
                plan = selectedPlan,
                backgroundCheckWaived = ledger.backgroundCheckWaived,
                requestedDelayDays = delay
            )
            onUpdate(
                draft.copy(
                    firstDueDateOffsetDays = updatedSchedule.firstDueDateOffsetDays,
                    firstDueDateIso = updatedSchedule.firstDueDateIso
                )
            )
        },
        testTagPrefix = "gig_step_c_schedule"
    )

    AffordabilitySafeguardCard(
        plan = selectedPlan,
        weeklyIncomeText = weeklyIncomeText,
        weeklyBillsText = weeklyBillsText,
        onWeeklyIncomeChange = onWeeklyIncomeChange,
        onWeeklyBillsChange = onWeeklyBillsChange,
        testTagPrefix = "gig_step_c_affordability"
    )

    ClearOfferDisclosuresCard(
        isGeneralFinancingOverview = false,
        schedule = schedule,
        nf = nf,
        testTagPrefix = "gig_step_c_disclosures"
    )
}

@Composable
private fun StepDInsuranceAndSubmit(
    draft: GigLeaseApplication,
    ledger: com.example.data.model.GigLeaseLedgerBreakdown,
    schedule: PreAgreementScheduleSummary,
    nf: NumberFormat,
    onUpdate: (GigLeaseApplication) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AmberSecondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Mandatory Gig Insurance Readiness",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AmberSecondaryOnContainer
                )
            }
            Text(
                text = "Standard personal auto policies exclude rideshare and delivery driving. To avoid denied claims, drivers must maintain a personal policy with a rideshare endorsement — or a commercial auto policy where endorsements are unavailable.",
                style = MaterialTheme.typography.bodySmall,
                color = AmberSecondaryOnContainer
            )
            CivicCheckboxRow(
                checked = draft.rideshareEndorsementAcknowledged,
                label = "I understand I must maintain a rideshare endorsement or commercial auto policy for gig driving.",
                tag = "gig_insurance_ack_checkbox",
                accentColor = AmberSecondary,
                onCheckedChange = { onUpdate(draft.copy(rideshareEndorsementAcknowledged = it)) }
            )
        }
    }

    SectionCard("Final Agreements & Exact Schedule", Icons.Rounded.VerifiedUser) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CobaltContainer.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gig_step_d_exact_schedule_summary")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${draft.effectivePlan().title} · \$0 due today",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CobaltOnContainer
                )
                Text(
                    text = "Due at pickup: ${nf.format(ledger.totalDueAtPickupUsd)} · First recurring due: ${schedule.firstDueDateFormatted} (${schedule.recurringCadenceLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobaltOnContainer
                )
                Text(
                    text = "Full ${schedule.totalInstallmentWeeks}-wk payment total: ${nf.format(schedule.totalScheduledPaymentsUsd)} (+ \$250 refundable deposit; 0% APR lease-to-own).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()
        CivicCheckboxRow(
            checked = draft.sixMonthMinimumAcknowledged,
            label = "I acknowledge the 6-month minimum lease term requirement.",
            tag = "gig_six_month_ack_checkbox",
            onCheckedChange = { onUpdate(draft.copy(sixMonthMinimumAcknowledged = it)) }
        )
        CivicCheckboxRow(
            checked = draft.mvrConsentAccepted,
            label = "I authorize the fleet partner and its insurance partner to obtain my driving record (MVR).",
            tag = "gig_final_mvr_checkbox",
            accentColor = CobaltPrimary,
            onCheckedChange = { onUpdate(draft.copy(mvrConsentAccepted = it)) }
        )
        CivicCheckboxRow(
            checked = draft.conditionalBgCheckAuthorized,
            label = if (ledger.backgroundCheckWaived) {
                "Background check fee waived via attached platform proof ($0 due)."
            } else {
                "I authorize the conditional $40 background check fee due at pickup."
            },
            tag = "gig_bg_check_auth_checkbox",
            onCheckedChange = { onUpdate(draft.copy(conditionalBgCheckAuthorized = it)) }
        )
        CivicCheckboxRow(
            checked = draft.termsPrivacyCertified,
            label = "I certify my information is accurate and agree to the Terms & Privacy Notice (TILA/UDAAP/ECOA disclosures reviewed).",
            tag = "gig_terms_cert_checkbox",
            accentColor = EmeraldTertiary,
            onCheckedChange = { onUpdate(draft.copy(termsPrivacyCertified = it)) }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            content()
        }
    }
}

@Composable
private fun CivicCheckboxRow(
    checked: Boolean,
    label: String,
    tag: String,
    accentColor: Color = CobaltPrimary,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = accentColor),
            modifier = Modifier.testTag(tag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PhotoPickerThumbnailCard(
    title: String,
    subtitle: String,
    bitmap: ImageBitmap?,
    buttonLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CobaltContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(tag)
        ) {
            Text(buttonLabel, maxLines = 1)
        }
    }
}

@Composable
private fun LedgerRow(
    label: String,
    value: String,
    highlightColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun decodeThumbnail(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}
