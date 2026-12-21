package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PromissoryMilestoneStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("Submitted"),
    CONFIRMED("Confirmed Paid")
}

data class PromissoryMilestone(
    val id: String,
    val index: Int,
    val title: String,
    val amountUsd: Long,
    val principalCreditUsd: Long,
    val remainingBalanceUsd: Long,
    val dueDateMillis: Long,
    val isDownPayment: Boolean = false,
    val status: PromissoryMilestoneStatus = PromissoryMilestoneStatus.PENDING,
    val paymentReference: String? = null,
    val confirmedAtMillis: Long? = null
) {
    fun formattedDueDate(): String =
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(dueDateMillis))

    fun formattedAmount(): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amountUsd)

    val detail: String get() = "Due ${formattedDueDate()} · Principal Credit: ${formattedAmount()} · Balance: ${NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(remainingBalanceUsd)}"
}

data class PromissorySchedule(
    val vehiclePriceUsd: Long,
    val downPaymentUsd: Long,
    val principalFinancedUsd: Long,
    val termMonths: Int,
    val cadence: String,
    val totalInstallments: Int,
    val periodicInstallmentAmountUsd: Long,
    val cureGraceDays: Int,
    val startEpochMillis: Long,
    val maturityEpochMillis: Long,
    val milestones: List<PromissoryMilestone>
) {
    val financedAmountUsd: Long get() = principalFinancedUsd
    val regularInstallmentUsd: Long get() = periodicInstallmentAmountUsd
    val agreementCode: String get() = "PN-${vehiclePriceUsd / 1000}K-${termMonths}M"

    fun totalPaidUsd(completedIds: Set<String>): Long =
        milestones.filter { completedIds.contains(it.id) }.sumOf { it.amountUsd }

    fun remainingPayoffUsd(completedIds: Set<String>): Long =
        (vehiclePriceUsd - totalPaidUsd(completedIds)).coerceAtLeast(0L)

    fun completedMilestonesCount(completedIds: Set<String>): Int =
        milestones.count { completedIds.contains(it.id) }

    fun isFullyPaid(completedIds: Set<String>): Boolean =
        milestones.isNotEmpty() && milestones.all { completedIds.contains(it.id) }

    fun nextDueMilestone(completedIds: Set<String>): PromissoryMilestone? =
        milestones.firstOrNull { !completedIds.contains(it.id) }

    fun completionFraction(completedIds: Set<String>): Float =
        if (milestones.isEmpty()) 0f
        else (completedMilestonesCount(completedIds).toFloat() / milestones.size.toFloat()).coerceIn(0f, 1f)
}

data class PromissoryPartySignature(
    val fullName: String = "",
    val name: String = fullName,
    val role: String = "",
    val typedSignature: String? = null,
    val signedAtFormatted: String = "",
    val timestampMillis: Long? = null,
    val hasSignature: Boolean = !typedSignature.isNullOrBlank()
)

data class PromissoryNoteDocument(
    val agreementCode: String,
    val roomCode: String,
    val stateJurisdictionCode: String,
    val vehicleTitle: String,
    val vin: String,
    val odometerMiles: Long,
    val odometerBrand: OdometerBrandStatus,
    val sellerName: String,
    val buyerName: String,
    val coSignerName: String? = null,
    val schedule: PromissorySchedule,
    val titleRetentionSecurityClause: String,
    val defaultAndCureClause: String,
    val prepaymentClause: String,
    val buyerSignature: PromissoryPartySignature,
    val sellerSignature: PromissoryPartySignature,
    val coSignerSignature: PromissoryPartySignature? = null,
    val nowMillis: Long = System.currentTimeMillis()
) {
    val governingState: String get() = stateJurisdictionCode
    val isBuyerSigned: Boolean get() = buyerSignature.hasSignature
    val isSellerSigned: Boolean get() = sellerSignature.hasSignature
    val isFullyExecuted: Boolean get() = isBuyerSigned && isSellerSigned
}

object InstallmentPromissoryNoteEngine {

    const val CADENCE_MONTHLY = "Monthly"
    const val CADENCE_BIWEEKLY = "Every 2 Weeks"
    const val CADENCE_WEEKLY = "Weekly"

    val VALID_CADENCES = listOf(CADENCE_MONTHLY, CADENCE_BIWEEKLY, CADENCE_WEEKLY)
    val VALID_TERM_MONTHS = listOf(12, 24, 36, 48, 60)
    val VALID_CURE_GRACE_DAYS = listOf(3, 5, 7, 10, 14)

    fun calculateTotalInstallments(termMonths: Int, cadence: String): Int {
        val clampedMonths = termMonths.coerceIn(1, 84)
        return when (cadence) {
            CADENCE_WEEKLY -> (clampedMonths * 52 / 12).coerceAtLeast(1)
            CADENCE_BIWEEKLY -> (clampedMonths * 26 / 12).coerceAtLeast(1)
            else -> clampedMonths
        }
    }

    fun intervalMillisForCadence(cadence: String): Long = when (cadence) {
        CADENCE_WEEKLY -> 7L * 86_400_000L
        CADENCE_BIWEEKLY -> 14L * 86_400_000L
        else -> 30L * 86_400_000L
    }

    fun calculateSchedule(
        vehiclePriceUsd: Long = 0L,
        purchasePriceUsd: Long = 0L,
        downPaymentUsd: Long,
        termMonths: Int = 36,
        cadence: String = CADENCE_MONTHLY,
        cureGraceDays: Int = 7,
        startEpochMillis: Long = System.currentTimeMillis()
    ): PromissorySchedule {
        val basePrice = if (vehiclePriceUsd > 0L) vehiclePriceUsd else purchasePriceUsd
        val cleanPrice = basePrice.coerceAtLeast(100L)
        val cleanDown = downPaymentUsd.coerceIn(0L, cleanPrice)
        val principalFinanced = (cleanPrice - cleanDown).coerceAtLeast(0L)
        val cleanTerm = termMonths.coerceIn(1, 84)
        val cleanCadence = if (cadence in VALID_CADENCES) cadence else CADENCE_MONTHLY
        val cleanGrace = if (cureGraceDays in VALID_CURE_GRACE_DAYS) cureGraceDays else 7

        val totalInstallments = if (principalFinanced == 0L) 0 else calculateTotalInstallments(cleanTerm, cleanCadence)
        val intervalMs = intervalMillisForCadence(cleanCadence)

        val periodicPayment = if (totalInstallments > 0) {
            (principalFinanced + totalInstallments - 1) / totalInstallments
        } else {
            0L
        }

        val milestones = mutableListOf<PromissoryMilestone>()
        var runningRemaining = cleanPrice

        if (cleanDown > 0L) {
            runningRemaining -= cleanDown
            milestones.add(
                PromissoryMilestone(
                    id = "pm_down_payment",
                    index = 0,
                    title = "Initial Down Payment",
                    amountUsd = cleanDown,
                    principalCreditUsd = cleanDown,
                    remainingBalanceUsd = runningRemaining,
                    dueDateMillis = startEpochMillis,
                    isDownPayment = true
                )
            )
        }

        var balanceToAmortize = principalFinanced
        for (i in 1..totalInstallments) {
            val isLast = (i == totalInstallments)
            val paymentAmount = if (isLast) balanceToAmortize else periodicPayment.coerceAtMost(balanceToAmortize)
            balanceToAmortize = (balanceToAmortize - paymentAmount).coerceAtLeast(0L)
            runningRemaining = balanceToAmortize

            milestones.add(
                PromissoryMilestone(
                    id = "pm_inst_$i",
                    index = i,
                    title = "Installment #$i of $totalInstallments",
                    amountUsd = paymentAmount,
                    principalCreditUsd = paymentAmount,
                    remainingBalanceUsd = runningRemaining,
                    dueDateMillis = startEpochMillis + (i * intervalMs),
                    isDownPayment = false
                )
            )
        }

        val maturityMs = if (milestones.isNotEmpty()) milestones.last().dueDateMillis else startEpochMillis

        return PromissorySchedule(
            vehiclePriceUsd = cleanPrice,
            downPaymentUsd = cleanDown,
            principalFinancedUsd = principalFinanced,
            termMonths = cleanTerm,
            cadence = cleanCadence,
            totalInstallments = totalInstallments,
            periodicInstallmentAmountUsd = periodicPayment,
            cureGraceDays = cleanGrace,
            startEpochMillis = startEpochMillis,
            maturityEpochMillis = maturityMs,
            milestones = milestones
        )
    }

    fun buildTitleRetentionSecurityClause(
        sellerName: String,
        buyerName: String,
        vehicleTitle: String,
        vin: String
    ): String {
        val s = sellerName.ifBlank { "Seller" }.trim()
        val b = buyerName.ifBlank { "Buyer" }.trim()
        val v = vehicleTitle.ifBlank { "Vehicle" }.trim()
        val id = vin.ifBlank { "VIN on Record" }.trim()
        return "PURCHASE-MONEY SECURITY INTEREST & TITLE RETENTION: Payee ($s) hereby retains the physical Certificate of Title and a continuing purchase-money security interest under Uniform Commercial Code (UCC) Article 9 in and to the $v (VIN: $id) until Maker ($b) pays the principal balance and all scheduled installments in full. Maker receives lawful custody and road operation privileges immediately upon execution, covenanting to maintain statutory liability insurance. Upon confirmation of final installment payment #final, Payee covenants to sign and deliver the Certificate of Title free and clear within 5 business days."
    }

    fun buildDefaultAndCureClause(cureGraceDays: Int, cadence: String): String {
        val c = cadence.lowercase(Locale.US)
        return "DEFAULT & STATUTORY CURE PERIOD: If Maker fails to pay any scheduled $c installment when due, Payee must deliver written notice of non-payment. Maker shall have a statutory right to cure with a grace period of exactly $cureGraceDays calendar days from written notice to cure the missed installment without acceleration or penalty. Failure to cure within $cureGraceDays days shall entitle Payee to demand immediate payment of the remaining principal balance or peaceful retaking pursuant to applicable state vehicle repossession law."
    }

    fun buildPrepaymentClause(): String =
        "PREPAYMENT PRIVILEGE: Maker reserves the right to prepay the remaining principal balance in full or in part at any time without premium or penalty. Any partial prepayment shall be applied directly to principal and shall accelerate the maturity date."

    fun buildDocument(
        room: ClosingRoom,
        schedule: PromissorySchedule? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): PromissoryNoteDocument {
        val effectiveSchedule = schedule ?: calculateSchedule(
            vehiclePriceUsd = room.salePriceUsd,
            downPaymentUsd = room.payLaterDownPaymentUsd,
            termMonths = room.payLaterTermMonths,
            cadence = room.payLaterCadence,
            cureGraceDays = room.payLaterCureGraceDays,
            startEpochMillis = room.createdAt?.toDate()?.time ?: nowMillis
        )

        val cleanOrigin = room.originStateCode.uppercase(Locale.US).take(2).ifBlank { "CA" }
        val cleanDest = room.destinationStateCode.uppercase(Locale.US).take(2).ifBlank { "US" }
        val codeSeed = (room.id.ifBlank { room.roomCode }).hashCode().toString().takeLast(4)
        val agreementCode = "PN-$cleanOrigin$cleanDest-$codeSeed"

        val sellerSig = PromissoryPartySignature(
            fullName = room.sellerName,
            typedSignature = room.signatureTimestamps["sig_seller_assignment"]?.let { "/s/ ${room.sellerName}" },
            timestampMillis = nowMillis
        )
        val buyerSig = PromissoryPartySignature(
            fullName = room.buyerName,
            typedSignature = room.signatureTimestamps["sig_buyer_acceptance"]?.let { "/s/ ${room.buyerName}" },
            timestampMillis = nowMillis
        )
        val coSignerSig = if (room.coSignerRequired && room.coSignerName.isNotBlank()) {
            PromissoryPartySignature(
                fullName = room.coSignerName,
                typedSignature = room.coSignerTypedSig.takeIf { it.isNotBlank() },
                timestampMillis = nowMillis
            )
        } else null

        return PromissoryNoteDocument(
            agreementCode = agreementCode,
            roomCode = room.roomCode.ifBlank { "CR-$cleanOrigin$cleanDest" },
            stateJurisdictionCode = cleanOrigin,
            vehicleTitle = room.vehicleTitle.ifBlank { "Motor Vehicle" },
            vin = room.vin.ifBlank { "1HGCV1F34LA000000" },
            odometerMiles = room.odometerMiles,
            odometerBrand = room.effectiveOdometerBrand(),
            sellerName = room.sellerName.ifBlank { "Seller" },
            buyerName = room.buyerName.ifBlank { "Buyer" },
            coSignerName = room.coSignerName.takeIf { room.coSignerRequired && it.isNotBlank() },
            schedule = effectiveSchedule,
            titleRetentionSecurityClause = buildTitleRetentionSecurityClause(room.sellerName, room.buyerName, room.vehicleTitle, room.vin),
            defaultAndCureClause = buildDefaultAndCureClause(effectiveSchedule.cureGraceDays, effectiveSchedule.cadence),
            prepaymentClause = buildPrepaymentClause(),
            buyerSignature = buyerSig,
            sellerSignature = sellerSig,
            coSignerSignature = coSignerSig,
            nowMillis = nowMillis
        )
    }

    fun buildDocument(
        roomCode: String,
        vehicleTitle: String,
        vin: String,
        governingState: String,
        buyerName: String,
        sellerName: String,
        schedule: PromissorySchedule,
        buyerSignature: PromissoryPartySignature? = null,
        sellerSignature: PromissoryPartySignature? = null,
        coSignerSignature: PromissoryPartySignature? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): PromissoryNoteDocument {
        val cleanState = governingState.uppercase(Locale.US).take(2).ifBlank { "CA" }
        val codeSeed = (roomCode + vehicleTitle).hashCode().toString().takeLast(4)
        val agreementCode = "PN-$cleanState-$codeSeed"

        return PromissoryNoteDocument(
            agreementCode = agreementCode,
            roomCode = roomCode.ifBlank { "CR-$cleanState" },
            stateJurisdictionCode = cleanState,
            vehicleTitle = vehicleTitle.ifBlank { "Motor Vehicle" },
            vin = vin.ifBlank { "1HGCV1F34LA000000" },
            odometerMiles = 0L,
            odometerBrand = OdometerBrandStatus.ACTUAL,
            sellerName = sellerName.ifBlank { "Seller" },
            buyerName = buyerName.ifBlank { "Buyer" },
            coSignerName = null,
            schedule = schedule,
            titleRetentionSecurityClause = buildTitleRetentionSecurityClause(sellerName, buyerName, vehicleTitle, vin),
            defaultAndCureClause = buildDefaultAndCureClause(schedule.cureGraceDays, schedule.cadence),
            prepaymentClause = buildPrepaymentClause(),
            buyerSignature = buyerSignature ?: PromissoryPartySignature(fullName = buyerName.ifBlank { "Buyer" }),
            sellerSignature = sellerSignature ?: PromissoryPartySignature(fullName = sellerName.ifBlank { "Seller" }),
            coSignerSignature = coSignerSignature,
            nowMillis = nowMillis
        )
    }

    fun formatChatSummary(doc: PromissoryNoteDocument): String {
        val base = formatChatSummary(doc.vehicleTitle, doc.schedule, doc.sellerName, doc.buyerName)
        val status = if (doc.isFullyExecuted) "Fully Executed (Dual Signatures)" else "Pending Signatures"
        return "$base\n• **Status**: $status"
    }

    fun formatChatSummary(
        vehicleTitle: String,
        schedule: PromissorySchedule,
        sellerName: String,
        buyerName: String
    ): String {
        val usdFormat = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val priceStr = usdFormat.format(schedule.vehiclePriceUsd)
        val downStr = usdFormat.format(schedule.downPaymentUsd)
        val financedStr = usdFormat.format(schedule.principalFinancedUsd)
        val periodicStr = usdFormat.format(schedule.periodicInstallmentAmountUsd)
        val matureDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(schedule.maturityEpochMillis))

        return buildString {
            append("📜 **Get Now Pay Later Agreement: Promissory Note**\n")
            append("• **Vehicle**: $vehicleTitle\n")
            append("• **Total Price**: $priceStr (Down: $downStr · Financed: $financedStr)\n")
            append("• **Installment Plan**: $periodicStr / ${schedule.cadence} × ${schedule.totalInstallments} payments (${schedule.termMonths} mos)\n")
            append("• **Title Security**: Seller retains physical title as UCC purchase-money security interest until final payoff\n")
            append("• **Grace Period**: ${schedule.cureGraceDays}-day written notice cure window before default\n")
            append("• **Estimated Maturity**: $matureDate (0% peer-to-peer prepayment penalty)\n")
            append("• **Parties**: Maker ($buyerName) & Payee ($sellerName)")
        }
    }
}
