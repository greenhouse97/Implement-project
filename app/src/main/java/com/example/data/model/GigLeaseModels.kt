package com.example.data.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class GigLeasePlanType(
    val key: String,
    val title: String,
    val cadenceSummary: String,
    val termSummary: String,
    val firstPeriodUsd: Long,
    val refundableDepositUsd: Long,
    val buyoutLabel: String,
    val transfersTitle: Boolean
) {
    OWNERSHIP_WEEKLY(
        key = "OWNERSHIP_WEEKLY",
        title = "Ownership Track – Weekly",
        cadenceSummary = "$395 / week · due Mondays",
        termSummary = "18 consecutive months on-time to title transfer",
        firstPeriodUsd = 395L,
        refundableDepositUsd = 250L,
        buyoutLabel = "$0 buyout",
        transfersTitle = true
    ),
    OWNERSHIP_PAY_AS_YOU_EARN(
        key = "OWNERSHIP_PAY_AS_YOU_EARN",
        title = "Ownership Track – Pay As You Earn",
        cadenceSummary = "$60 / day after first week · prepay anytime",
        termSummary = "Full on-time weeks count toward 18-month ownership",
        firstPeriodUsd = 395L,
        refundableDepositUsd = 250L,
        buyoutLabel = "$0 buyout",
        transfersTitle = true
    ),
    LEASE_SIX_MONTH(
        key = "LEASE_SIX_MONTH",
        title = "6-Month Lease",
        cadenceSummary = "$415 / week",
        termSummary = "6-month minimum term · no ownership transfer",
        firstPeriodUsd = 415L,
        refundableDepositUsd = 250L,
        buyoutLabel = "Lease return",
        transfersTitle = false
    );

    companion object {
        fun fromKey(raw: String?): GigLeasePlanType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OWNERSHIP_WEEKLY
    }
}

enum class GigLeaseApplicationStatus(
    val key: String,
    val badgeLabel: String
) {
    DRAFT("DRAFT", "Draft"),
    SUBMITTED("SUBMITTED", "Submitted"),
    APPROVED("APPROVED", "Approved"),
    ACTION_NEEDED("ACTION_NEEDED", "Action Needed"),
    WITHDRAWN("WITHDRAWN", "Withdrawn");

    companion object {
        fun fromKey(raw: String?): GigLeaseApplicationStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class GigIntendedUse(val key: String, val label: String) {
    COMMUTING("COMMUTING", "Commuting / Personal"),
    RIDESHARE("RIDESHARE", "Rideshare (Uber, Lyft)"),
    DELIVERY("DELIVERY", "Delivery (DoorDash, Flex, etc.)")
}

enum class GigPlatformOption(
    val key: String,
    val label: String,
    val qualifiesForFeeWaiver: Boolean
) {
    UBER("UBER", "Uber", true),
    LYFT("LYFT", "Lyft", true),
    DOORDASH("DOORDASH", "DoorDash", true),
    UBER_EATS("UBER_EATS", "Uber Eats", true),
    INSTACART("INSTACART", "Instacart", true),
    GRUBHUB("GRUBHUB", "Grubhub", true),
    AMAZON_FLEX("AMAZON_FLEX", "Amazon Flex", true),
    WALMART_SPARK("WALMART_SPARK", "Walmart Spark Driver", true),
    OTHER("OTHER", "Other", false)
}

data class GigLeaseLedgerBreakdown(
    val plan: GigLeasePlanType,
    val firstPeriodUsd: Long,
    val refundableDepositUsd: Long,
    val backgroundCheckFeeUsd: Long,
    val backgroundCheckWaived: Boolean,
    val totalDueAtPickupUsd: Long
)

/**
 * Owner-scoped Rent-to-Own & Gig-Approval application stored under
 * `/users/{uid}/gigLeaseApplications/{applicationId}`.
 *
 * Notice all boolean properties avoid the `is`-prefix so Firestore
 * `CustomClassMapper` serializes exact field names matching `firestore.rules`.
 */
@Keep
@IgnoreExtraProperties
data class GigLeaseApplication(
    @DocumentId
    val id: String = "",
    val applicationId: String = "",
    val userId: String = "",
    val listingId: String? = null,
    val vehicleTitle: String = "",
    val status: String = GigLeaseApplicationStatus.DRAFT.key,
    val planType: String = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
    // Step A: Identity & Driver's License for MVR (strictly owner-scoped, never mirrored to public listings)
    val dateOfBirth: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val stateCode: String = "",
    val zipCode: String = "",
    val driverLicenseNumber: String = "",
    val licenseExpiration: String = "",
    val licensePhotoBase64: String? = null,
    val licenseValidNonSuspended: Boolean = false,
    val noDuiPast5Years: Boolean = false,
    val noMajorAccidentsPast3Years: Boolean = false,
    val mvrConsentAccepted: Boolean = false,
    val movedRecentlyNote: String = "",
    // Step B: Intended Use & Gig-Platform Proof
    val intendedUses: List<String> = emptyList(),
    val activeGigPlatforms: List<String> = emptyList(),
    val gigApprovalScreenshotBase64: String? = null,
    val backgroundCheckFeeWaived: Boolean = false,
    // Step C: Due-at-Pickup Ledger Snapshot & Responsible First-Payment Timing
    val firstPeriodUsd: Long = 395L,
    val refundableDepositUsd: Long = 250L,
    val backgroundCheckFeeUsd: Long = 40L,
    val totalDueAtPickupUsd: Long = 685L,
    val firstDueDateOffsetDays: Int = GigLeaseResponsibilityEngine.DEFAULT_FIRST_DUE_DELAY_DAYS,
    val firstDueDateIso: String = "",
    val incomeCadence: String = IncomeCadenceOption.WEEKLY.key,
    // Step D: Gig Insurance Readiness & Final Agreements
    val rideshareEndorsementAcknowledged: Boolean = false,
    val sixMonthMinimumAcknowledged: Boolean = false,
    val conditionalBgCheckAuthorized: Boolean = false,
    val termsPrivacyCertified: Boolean = false,
    // Optional Review Tracking Metadata (populated by review backend or withdrawal action)
    val reviewStage: String? = null,
    val reviewerNote: String? = null,
    val mvrVerificationStatus: String? = null,
    val withdrawnAt: Timestamp? = null,
    // Post-Approval Pickup Checklist & Self-Logged Payment Schedule Tracker (no bank/card PII)
    val pickupChecklistIds: List<String> = emptyList(),
    val pickupScheduleNote: String = "",
    val pickupSettlementConfirmed: Boolean = false,
    val leasePaymentLogs: List<GigLeasePaymentLog> = emptyList(),
    // Flexible Billing, Shortfall Rollover & Masked ACH Exception Workflow (no raw bank/routing numbers)
    val carriedForwardShortfallUsd: Long = 0L,
    val lastShortfallNote: String = "",
    val insufficientFundsDeclaredAtIso: String = "",
    val achExceptionItems: List<AchExceptionItem> = emptyList(),
    val bankInstitutionLabel: String = "",
    val bankAccountLast4: String = "",
    // Paper Billing & Legal Document Mailing Preferences & Dispatch Status
    val paperMailEnabled: Boolean = false,
    val paperMailScope: String = PaperMailScope.BOTH.key,
    val paperMailRecipient: String = "",
    val paperMailStreet: String = "",
    val paperMailUnit: String = "",
    val paperMailCity: String = "",
    val paperMailState: String = "",
    val paperMailZip: String = "",
    val paperMailStatus: String = PaperMailStatus.NOT_REQUESTED.key,
    val paperMailTrackingRef: String = "",
    val paperMailUpdatedIso: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun effectiveId(): String = id.ifBlank { applicationId }
    fun effectivePlan(): GigLeasePlanType = GigLeasePlanType.fromKey(planType)
    fun effectiveStatus(): GigLeaseApplicationStatus = GigLeaseApplicationStatus.fromKey(status)
    fun draftEditable(): Boolean =
        effectiveStatus() == GigLeaseApplicationStatus.DRAFT ||
            effectiveStatus() == GigLeaseApplicationStatus.ACTION_NEEDED
    fun canWithdraw(): Boolean =
        effectiveStatus() == GigLeaseApplicationStatus.SUBMITTED ||
            effectiveStatus() == GigLeaseApplicationStatus.ACTION_NEEDED
    fun effectiveReviewStage(): String {
        val raw = reviewStage?.trim()?.uppercase(Locale.US)
        val valid = setOf("SUBMITTED", "MVR_SCREENING", "FLEET_REVIEW", "APPROVED", "ACTION_NEEDED", "WITHDRAWN")
        if (raw != null && raw in valid) return raw
        return when (effectiveStatus()) {
            GigLeaseApplicationStatus.DRAFT -> "DRAFT"
            GigLeaseApplicationStatus.SUBMITTED -> "MVR_SCREENING"
            GigLeaseApplicationStatus.APPROVED -> "APPROVED"
            GigLeaseApplicationStatus.ACTION_NEEDED -> "ACTION_NEEDED"
            GigLeaseApplicationStatus.WITHDRAWN -> "WITHDRAWN"
        }
    }
    fun effectiveMvrStatus(): String {
        val raw = mvrVerificationStatus?.trim()?.uppercase(Locale.US)
        val valid = setOf("PENDING", "PASSED", "ACTION_NEEDED")
        if (raw != null && raw in valid) return raw
        return when (effectiveStatus()) {
            GigLeaseApplicationStatus.APPROVED -> "PASSED"
            GigLeaseApplicationStatus.ACTION_NEEDED -> "ACTION_NEEDED"
            else -> if (effectiveReviewStage() == "FLEET_REVIEW") "PASSED" else "PENDING"
        }
    }
}

object GigLeaseEngine {
    const val CONDITIONAL_BACKGROUND_CHECK_USD = 40L
    const val REFUNDABLE_SECURITY_DEPOSIT_USD = 250L
    const val MIN_DRIVER_AGE_YEARS = 21
    const val MAX_THUMBNAIL_BASE64_CHARS = 210_000

    fun newApplicationId(): String =
        "gig_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    fun qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys: Collection<String>,
        hasApprovalScreenshot: Boolean
    ): Boolean {
        if (!hasApprovalScreenshot) return false
        val qualifyingKeys = GigPlatformOption.entries
            .filter { it.qualifiesForFeeWaiver }
            .map { it.key }
            .toSet()
        return selectedPlatformKeys.any { it in qualifyingKeys }
    }

    fun calculateLedger(
        plan: GigLeasePlanType,
        backgroundCheckWaived: Boolean
    ): GigLeaseLedgerBreakdown {
        val bgFee = if (backgroundCheckWaived) 0L else CONDITIONAL_BACKGROUND_CHECK_USD
        val total = plan.firstPeriodUsd + plan.refundableDepositUsd + bgFee
        return GigLeaseLedgerBreakdown(
            plan = plan,
            firstPeriodUsd = plan.firstPeriodUsd,
            refundableDepositUsd = plan.refundableDepositUsd,
            backgroundCheckFeeUsd = bgFee,
            backgroundCheckWaived = backgroundCheckWaived,
            totalDueAtPickupUsd = total
        )
    }

    /**
     * Parses MM/DD/YYYY or YYYY-MM-DD and checks if the driver is at least 21 years old today.
     */
    fun calculateAgeYears(
        dobInput: String,
        today: Calendar = Calendar.getInstance()
    ): Int? {
        val trimmed = dobInput.trim()
        val year: Int
        val month: Int
        val day: Int
        val mdy = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").matchEntire(trimmed)
        val ymd = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").matchEntire(trimmed)
        when {
            mdy != null -> {
                month = mdy.groupValues[1].toIntOrNull() ?: return null
                day = mdy.groupValues[2].toIntOrNull() ?: return null
                year = mdy.groupValues[3].toIntOrNull() ?: return null
            }
            ymd != null -> {
                year = ymd.groupValues[1].toIntOrNull() ?: return null
                month = ymd.groupValues[2].toIntOrNull() ?: return null
                day = ymd.groupValues[3].toIntOrNull() ?: return null
            }
            else -> return null
        }
        if (month !in 1..12 || day !in 1..31 || year < 1900 || year > today.get(Calendar.YEAR)) {
            return null
        }
        val dobCal = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(year, month - 1, day)
        }
        return runCatching {
            val checkYear = dobCal.get(Calendar.YEAR)
            val checkMonth = dobCal.get(Calendar.MONTH)
            val checkDay = dobCal.get(Calendar.DAY_OF_MONTH)
            var age = today.get(Calendar.YEAR) - checkYear
            val todayMonth = today.get(Calendar.MONTH)
            val todayDay = today.get(Calendar.DAY_OF_MONTH)
            if (todayMonth < checkMonth || (todayMonth == checkMonth && todayDay < checkDay)) {
                age -= 1
            }
            age
        }.getOrNull()
    }

    fun meetsMinimumAge21(dobInput: String, today: Calendar = Calendar.getInstance()): Boolean {
        val age = calculateAgeYears(dobInput, today) ?: return false
        return age >= MIN_DRIVER_AGE_YEARS
    }

    fun validateStepA(app: GigLeaseApplication, today: Calendar = Calendar.getInstance()): String? = when {
        app.dateOfBirth.isBlank() -> "Enter your Date of Birth (MM/DD/YYYY)."
        calculateAgeYears(app.dateOfBirth, today) == null -> "Enter a valid Date of Birth (MM/DD/YYYY)."
        !meetsMinimumAge21(app.dateOfBirth, today) -> "Drivers must be at least 21 years old to apply."
        app.streetAddress.isBlank() -> "Enter your current street address."
        app.city.isBlank() -> "Enter your city."
        app.stateCode.trim().length != 2 -> "Enter a 2-letter state code (e.g. CA)."
        app.zipCode.filter(Char::isDigit).length != 5 -> "Enter a valid 5-digit ZIP code."
        app.driverLicenseNumber.trim().length < 4 -> "Enter your driver's license number."
        app.licenseExpiration.isBlank() -> "Enter your license expiration date (MM/YYYY)."
        app.licensePhotoBase64.isNullOrBlank() -> "Upload a driver's license photo using the Photo Picker."
        !app.licenseValidNonSuspended -> "Confirm your license is valid and not suspended."
        !app.noDuiPast5Years -> "Confirm no DUI/DWI in the past 5 years."
        !app.noMajorAccidentsPast3Years -> "Confirm no major at-fault accidents in the past 3 years."
        !app.mvrConsentAccepted -> "Please check the MVR authorization checkbox to continue."
        else -> null
    }

    fun validateStepB(app: GigLeaseApplication): String? = when {
        app.intendedUses.isEmpty() -> "Select at least one intended use for the vehicle."
        else -> null
    }

    fun validateSubmission(
        app: GigLeaseApplication,
        today: Calendar = Calendar.getInstance()
    ): String? {
        validateStepA(app, today)?.let { return it }
        validateStepB(app)?.let { return it }
        return when {
            !app.rideshareEndorsementAcknowledged -> "Acknowledge the rideshare/commercial insurance requirement."
            !app.sixMonthMinimumAcknowledged -> "Acknowledge the 6-month minimum lease term."
            !app.conditionalBgCheckAuthorized -> "Authorize the conditional $40 background check disclosure."
            !app.termsPrivacyCertified -> "Certify the Terms and Privacy notice to submit."
            else -> null
        }
    }

    fun normalizeStateCode(raw: String): String =
        raw.trim().uppercase(Locale.US).filter { it in 'A'..'Z' }.take(2)

    /**
     * Decodes a Photo Picker image URI into a safely downscaled JPEG Base64 thumbnail
     * so it fits comfortably inside the owner-scoped Firestore document with zero
     * storage permissions required.
     */
    fun compressUriToBase64Thumbnail(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 560,
        jpegQuality: Int = 60
    ): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected image.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val srcW = bounds.outWidth.coerceAtLeast(1)
        val srcH = bounds.outHeight.coerceAtLeast(1)
        var sampleSize = 1
        while (srcW / sampleSize > maxDimensionPx * 2 || srcH / sampleSize > maxDimensionPx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: error("Unsupported image format.")
        val scale = (maxDimensionPx.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
            .coerceAtMost(1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else decoded

        var quality = jpegQuality
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= 12
        } while (encoded.length > MAX_THUMBNAIL_BASE64_CHARS && quality >= 24)

        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        if (encoded.length > MAX_THUMBNAIL_BASE64_CHARS) {
            error("Selected photo is too large. Please pick a smaller image.")
        }
        encoded
    }
}
