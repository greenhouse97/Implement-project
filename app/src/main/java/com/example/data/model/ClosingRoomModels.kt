package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.abs

enum class OdometerBrandStatus(
    val key: String,
    val label: String,
    val certificationText: String
) {
    ACTUAL(
        key = "ACTUAL",
        label = "Actual Mileage",
        certificationText = "I hereby state that the odometer now reads the mileage stated above and to the best of my knowledge reflects the ACTUAL mileage of the vehicle described herein."
    ),
    EXCEEDS_LIMITS(
        key = "EXCEEDS_LIMITS",
        label = "Exceeds Mechanical Limits",
        certificationText = "I hereby certify that to the best of my knowledge the odometer reading reflects the amount of mileage IN EXCESS OF ITS MECHANICAL LIMITS."
    ),
    NOT_ACTUAL(
        key = "NOT_ACTUAL",
        label = "Not Actual (Warning)",
        certificationText = "WARNING — ODOMETER DISCREPANCY: I hereby certify that the odometer reading is NOT the actual mileage and should NOT be relied upon."
    ),
    EXEMPT(
        key = "EXEMPT",
        label = "Exempt (49 CFR § 580.17)",
        certificationText = "STATUTORY EXEMPTION: Vehicle is 20 model years old or older (MY 2010 or prior / >= 20 years) and is exempt from Federal Odometer Disclosure requirements under 49 CFR § 580.17."
    );

    companion object {
        fun fromKey(raw: String?): OdometerBrandStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACTUAL
    }
}

enum class ClosingRoomStatus(
    val key: String,
    val badgeLabel: String
) {
    ACTIVE("ACTIVE", "In Progress"),
    READY_TO_CLOSE("READY_TO_CLOSE", "Ready to Sign"),
    COMPLETED("COMPLETED", "Closing Complete");

    companion object {
        fun fromKey(raw: String?): ClosingRoomStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

/**
 * Live buyer-and-seller synced Closing Room stored in Firestore (`/closingRooms/{roomId}`).
 * Notice all boolean properties avoid the `is` prefix so Firestore `CustomClassMapper`
 * serializes exact field names matching `firestore.rules`.
 */
@Keep
@IgnoreExtraProperties
data class ClosingRoom(
    @DocumentId
    val id: String = "",
    val roomId: String = "",
    val roomCode: String = "",
    val creatorId: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val participantIds: List<String> = emptyList(),
    val listingId: String? = null,
    val originStateCode: String = "CA",
    val destinationStateCode: String = "KY",
    val vehicleTitle: String = "",
    val vin: String = "",
    val odometerMiles: Long = 0L,
    val odometerBrand: String = OdometerBrandStatus.ACTUAL.key,
    val salePriceUsd: Long = 18_000L,
    val buyerName: String = "",
    val sellerName: String = "",
    val hasLienholder: Boolean = false,
    val lienPayoffUsd: Long = 0L,
    val paymentMethodName: String = ClosingPaymentMethod.CASHIERS_CHECK.name,
    val completedPaymentIds: List<String> = emptyList(),
    val paymentTimestamps: Map<String, String> = emptyMap(),
    val completedSignatureIds: List<String> = emptyList(),
    val signatureTimestamps: Map<String, String> = emptyMap(),
    val coSignerRequired: Boolean = false,
    val coSignerRoleName: String = CoSignerRole.CO_BUYER.name,
    val coSignerName: String = "",
    val coSignerContact: String = "",
    val coSignerStatusName: String = ElectronicApprovalStatus.NOT_REQUIRED.name,
    val coSignerTypedSig: String = "",
    val coSignerApprovalCode: String? = null,
    val coSignerApprovedAt: String? = null,
    val notaryModeName: String = NotaryExecutionMode.NOT_REQUIRED.name,
    val notaryName: String = "",
    val commissionExpiry: String = "",
    val witness1Name: String = "",
    val witness2Name: String = "",
    val confirmedNotPreSigned: Boolean = false,
    val completedChecklistIds: List<String> = emptyList(),
    val handoverChecklistIds: List<String> = emptyList(),
    val handoverTimestamps: Map<String, String> = emptyMap(),
    val quizAnswers: Map<String, Int> = emptyMap(),
    val attachedDocSummaries: List<String> = emptyList(),
    val payLaterEnabled: Boolean = false,
    val payLaterDownPaymentUsd: Long = 0L,
    val payLaterFinancedAmountUsd: Long = 0L,
    val payLaterTermMonths: Int = 36,
    val payLaterCadence: String = "Monthly",
    val payLaterInstallmentAmountUsd: Long = 0L,
    val payLaterTotalInstallments: Int = 36,
    val payLaterCureGraceDays: Int = 7,
    val payLaterNoteAgreementCode: String? = null,
    val buyerSentPaymentIds: List<String> = emptyList(),
    val sellerConfirmedPaymentIds: List<String> = emptyList(),
    val paymentReferenceNotes: Map<String, String> = emptyMap(),
    val buyerNoteTypedSig: String = "",
    val buyerNoteSignedAt: String? = null,
    val buyerNoteIntentAttested: Boolean = false,
    val sellerNoteTypedSig: String = "",
    val sellerNoteSignedAt: String? = null,
    val sellerNoteIntentAttested: Boolean = false,
    val completionPercent: Int = 0,
    val remainingSignatures: Int = 0,
    val estimatedMinutesRemaining: Int = 15,
    val billOfSaleGeneratedAt: String? = null,
    val roomStatus: String = ClosingRoomStatus.ACTIVE.key,
    val dealDeskId: String? = null,
    val dealDeskVersionNumber: Int? = null,
    val dealDeskAgreedPriceUsd: Long? = null,
    val dealDeskCreditedDepositUsd: Long? = null,
    val dealDeskPickupDateLabel: String? = null,
    val dealDeskCleanTitleContingency: Boolean = false,
    val dealDeskTitleContingencyNote: String? = null,
    val dealDeskHandoffStatus: String? = null,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun isPayLaterDeal(): Boolean =
        payLaterEnabled || (payLaterFinancedAmountUsd > 0L)
    fun effectiveRoomId(): String = id.ifBlank { roomId }

    fun hasDealDeskLink(): Boolean = !dealDeskId.isNullOrBlank()

    fun isDealDeskTitleCancelled(): Boolean =
        dealDeskHandoffStatus.equals(DealDeskStatus.CANCELLED_TITLE_CONTINGENCY.key, ignoreCase = true)

    fun dealDeskRemainingBalanceUsd(): Long? {
        val agreed = dealDeskAgreedPriceUsd ?: return null
        val deposit = (dealDeskCreditedDepositUsd ?: 0L).coerceIn(0L, agreed)
        return (agreed - deposit).coerceAtLeast(0L)
    }

    fun handoverCompletedCount(): Int =
        handoverChecklistIds.distinct().size

    fun effectiveStatus(): ClosingRoomStatus = ClosingRoomStatus.fromKey(roomStatus)

    fun effectiveOdometerBrand(): OdometerBrandStatus = OdometerBrandStatus.fromKey(odometerBrand)

    fun roleLabelFor(userId: String): String = when {
        userId.isNotBlank() && userId == sellerId -> "Seller"
        userId.isNotBlank() && userId == buyerId -> "Buyer"
        userId.isNotBlank() && userId == creatorId -> "Organizer"
        else -> "Participant"
    }

    fun counterpartySummary(currentUserId: String): String = when {
        currentUserId == sellerId && buyerName.isNotBlank() -> "Buyer: $buyerName"
        currentUserId == buyerId && sellerName.isNotBlank() -> "Seller: $sellerName"
        buyerId.isNotBlank() && sellerId.isNotBlank() -> "Synced Buyer & Seller"
        else -> "Solo Draft · Tap to link party"
    }

    fun isSyncedWithCounterparty(): Boolean =
        buyerId.isNotBlank() && sellerId.isNotBlank() && participantIds.size >= 2

    fun nextActionHeadline(): String = when {
        isDealDeskTitleCancelled() -> "Paused — Deal Desk cancelled (title contingency)"
        effectiveStatus() == ClosingRoomStatus.COMPLETED -> "Closing Packet & Bill of Sale Complete"
        remainingSignatures > 0 -> "$remainingSignatures signature${if (remainingSignatures == 1) "" else "s"} pending"
        billOfSaleGeneratedAt.isNullOrBlank() -> "Ready to export State Bill of Sale & Binder"
        else -> "Final review & handoff"
    }

    companion object {
        fun buildRoomCode(origin: String, dest: String, seed: String): String {
            val cleanOrigin = origin.uppercase(Locale.US).take(2).ifBlank { "US" }
            val cleanDest = dest.uppercase(Locale.US).take(2).ifBlank { "US" }
            val suffix = (abs(seed.hashCode()) % 9000 + 1000).toString()
            return "CR-$cleanOrigin$cleanDest-$suffix"
        }

        fun resolveParticipants(
            creatorId: String,
            buyerId: String,
            sellerId: String
        ): List<String> = listOf(creatorId, buyerId, sellerId)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(2)

        fun computeRoomStatus(
            completionPercent: Int,
            remainingSignatures: Int,
            billOfSaleGeneratedAt: String?
        ): ClosingRoomStatus = when {
            completionPercent >= 100 && remainingSignatures == 0 && !billOfSaleGeneratedAt.isNullOrBlank() ->
                ClosingRoomStatus.COMPLETED
            completionPercent >= 80 && remainingSignatures <= 1 ->
                ClosingRoomStatus.READY_TO_CLOSE
            else ->
                ClosingRoomStatus.ACTIVE
        }
    }
}
