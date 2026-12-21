package com.example.data.model

import kotlin.math.ceil

enum class QuizTopic(val label: String) {
    WARRANTY_LAWS("Local Warranty Laws"),
    ESCROW_TERMS("Escrow & Payment Terms"),
    TITLE_COMPLIANCE("Title & Closing Rules")
}

enum class QuizAudience(val label: String) {
    BOTH("Buyer & Seller"),
    BUYER("Buyer"),
    SELLER("Seller")
}

data class ClosingQuizQuestion(
    val id: String,
    val topic: QuizTopic,
    val audience: QuizAudience,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val authorityRef: String
)

data class ClosingQuizEvaluation(
    val answeredCount: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val scorePercent: Int,
    val passThreshold: Int,
    val passed: Boolean
) {
    fun summaryBadge(): String = when {
        totalQuestions == 0 -> "Not started"
        passed -> "Passed ($correctCount/$totalQuestions)"
        answeredCount == totalQuestions -> "Review needed ($correctCount/$totalQuestions)"
        else -> "$answeredCount/$totalQuestions answered"
    }
}

/**
 * Generates state-specific, payment-aware pre-signing knowledge quiz questions
 * covering local private-party warranty laws, escrow release terms, odometer/lien rules,
 * notarization requirements, and filing windows.
 */
object ClosingKnowledgeQuizEngine {

    fun buildQuestions(
        comparison: StateRuleComparisonResult,
        paymentMethod: ClosingPaymentMethod,
        hasLienholder: Boolean
    ): List<ClosingQuizQuestion> {
        val destCode = comparison.destinationRule.stateCode
        val destCite = comparison.destinationProfile.statutoryCodeCitation.ifBlank { "$destCode Motor Vehicle Code" }
        val deadlineDays = comparison.destinationProfile.buyerTransferDeadlineDays
        val requiresNotary = comparison.requiresNotaryBlockInBinder

        val q1Warranty = ClosingQuizQuestion(
            id = "quiz_warranty_asis",
            topic = QuizTopic.WARRANTY_LAWS,
            audience = QuizAudience.BOTH,
            prompt = "In a typical private-party vehicle sale registered in $destCode, what implied warranty applies once signed \"As-Is\"?",
            options = listOf(
                "No implied dealer warranty applies unless the seller expressly states one in writing or commits fraud",
                "An automatic 90-day / 3,000-mile bumper-to-bumper Lemon Law warranty applies",
                "The DMV reimburses mechanical repair costs for the first 30 days",
                "The buyer may unilaterally cancel within 7 business days for any reason"
            ),
            correctIndex = 0,
            explanation = "Most state Lemon Laws cover new retail dealer sales only. Private-party \"As-Is\" sales transfer repair risk to the buyer at closing unless a written warranty is signed or material fraud occurred.",
            authorityRef = destCite
        )

        val q2Notary = ClosingQuizQuestion(
            id = "quiz_notary_mandate",
            topic = QuizTopic.TITLE_COMPLIANCE,
            audience = QuizAudience.BOTH,
            prompt = "For a title transfer into $destCode (${comparison.destinationProfile.notarizationMandate.badgeLabel}), when should the seller sign the title assignment?",
            options = if (requiresNotary) {
                listOf(
                    "Only in front of the notary public or required witnesses after ID check",
                    "Days before meeting so the paperwork feels faster",
                    "Only after mailing the title to the buyer unsigned",
                    "With erasable pencil first, then ink at home"
                )
            } else {
                listOf(
                    "In matching ink during the live handoff once payment clears and odometer is recorded",
                    "Blank with no buyer name or mileage entered",
                    "Two weeks after the buyer has driven out of state",
                    "On a photocopy instead of the original Certificate of Title"
                )
            },
            correctIndex = 0,
            explanation = if (requiresNotary) {
                "$destCode mandates notarization or subscribing witnesses for title assignment. Pre-signing outside their presence invalidates the assignment and can force a duplicate title."
            } else {
                "$destCode does not require a notary block for standard transfers, so never leave buyer name or odometer blank—execute cleanly in ink at handoff."
            },
            authorityRef = "$destCode · ${comparison.destinationProfile.notarizationMandate.badgeLabel}"
        )

        val q3Escrow = when (paymentMethod) {
            ClosingPaymentMethod.ESCROW -> ClosingQuizQuestion(
                id = "quiz_escrow_release",
                topic = QuizTopic.ESCROW_TERMS,
                audience = QuizAudience.BOTH,
                prompt = "When closing through an escrow service, when should escrow funds be released to the seller?",
                options = listOf(
                    "Only after the inspection window closes and the buyer confirms title/VIN match",
                    "Before the buyer inspects the vehicle or confirms the VIN",
                    "As soon as the seller texts a photo of the key fob",
                    "Immediately upon listing the vehicle online"
                ),
                correctIndex = 0,
                explanation = "Escrow protects both parties: funds stay locked in a neutral account until the agreed inspection period ends and the signed title, VIN, and keys are verified.",
                authorityRef = "Escrow Release Terms"
            )
            ClosingPaymentMethod.CASHIERS_CHECK -> ClosingQuizQuestion(
                id = "quiz_cashiers_check",
                topic = QuizTopic.ESCROW_TERMS,
                audience = QuizAudience.SELLER,
                prompt = "When accepting a cashier's check at closing, how should the seller verify the funds safely?",
                options = listOf(
                    "Meet inside the issuing bank branch or verify directly with the teller before handing over the title",
                    "Accept a mobile check deposit screenshot as proof of cleared funds",
                    "Ship the vehicle immediately because cashier's checks can never be forged",
                    "Trust the printed watermark without verifying the bank account"
                ),
                correctIndex = 0,
                explanation = "Counterfeit cashier's checks are common in private sales. Confirm authenticity directly with a teller at the issuing bank before releasing title and keys.",
                authorityRef = "Payment Settlement Safety"
            )
            ClosingPaymentMethod.WIRE_TRANSFER -> ClosingQuizQuestion(
                id = "quiz_wire_transfer",
                topic = QuizTopic.ESCROW_TERMS,
                audience = QuizAudience.BOTH,
                prompt = "What is the key settlement rule for a domestic bank wire transfer during a vehicle closing?",
                options = listOf(
                    "Wait until the receiving bank confirms settled funds; wires are irreversible once sent",
                    "Release keys based on an emailed PDF claiming the wire is scheduled",
                    "Use a wire transfer before confirming the seller holds the clean title",
                    "Assume a wire can always be reversed with one click after pickup"
                ),
                correctIndex = 0,
                explanation = "Bank wires are generally final and irreversible. Buyers should verify title/VIN first, and sellers should confirm settled posting with their bank—never a screenshot.",
                authorityRef = "Wire Settlement Terms"
            )
            ClosingPaymentMethod.CASH -> ClosingQuizQuestion(
                id = "quiz_cash_bank",
                topic = QuizTopic.ESCROW_TERMS,
                audience = QuizAudience.BOTH,
                prompt = "What is the safest procedure for completing a cash private-party vehicle sale?",
                options = listOf(
                    "Count and deposit cash together at a bank teller window and execute a signed Bill of Sale receipt",
                    "Meet late at night in an unlit parking lot without a written receipt",
                    "Leave cash inside the glovebox prior to seeing the title",
                    "Skip the purchase price line on the Bill of Sale"
                ),
                correctIndex = 0,
                explanation = "Completing cash payment at a bank lets the teller screen for counterfeit bills and gives both parties an immediate deposit receipt matching the signed Bill of Sale.",
                authorityRef = "Cash Handoff Best Practice"
            )
        }

        val q4LienOrOdo = if (hasLienholder) {
            ClosingQuizQuestion(
                id = "quiz_lien_payoff",
                topic = QuizTopic.ESCROW_TERMS,
                audience = QuizAudience.BUYER,
                prompt = "Because this vehicle has an active lienholder, where should the lien payoff amount be paid?",
                options = listOf(
                    "Directly to the lender/lienholder per a written 10-day payoff letter with lien release instructions",
                    "Directly to the seller in cash with a verbal promise to pay the bank later",
                    "Ignored until the next annual registration renewal",
                    "Split among unrelated third-party payment apps"
                ),
                correctIndex = 0,
                explanation = "A buyer only receives clear title once the lender records the lien release. Always remit payoff funds directly to the lienholder using an official payoff quote.",
                authorityRef = "UCC Art. 9 · Lien Release"
            )
        } else {
            ClosingQuizQuestion(
                id = "quiz_odometer_disclosure",
                topic = QuizTopic.WARRANTY_LAWS,
                audience = QuizAudience.SELLER,
                prompt = "Under Federal & $destCode odometer law, what happens when the seller signs an odometer disclosure?",
                options = listOf(
                    "They legally certify the exact mileage (or mark Exceeds Limits / Not Actual) with penalties for tampering",
                    "They may round the mileage down to the nearest 10,000 miles",
                    "It is optional on every vehicle regardless of model year",
                    "Only the buyer has to record mileage verbally"
                ),
                correctIndex = 0,
                explanation = comparison.odometerEvaluation.summary,
                authorityRef = "49 U.S.C. § 32705 · Odometer Rule"
            )
        }

        val q5Deadline = ClosingQuizQuestion(
            id = "quiz_filing_deadline",
            topic = QuizTopic.TITLE_COMPLIANCE,
            audience = QuizAudience.SELLER,
            prompt = "After transferring into $destCode (buyer filing window: $deadlineDays days), how does the seller protect against future tolls or parking tickets?",
            options = listOf(
                "Remove license plates if required and file a Release of Liability / Notice of Transfer immediately",
                "Leave plates registered indefinitely and assume the buyer will transfer it eventually",
                "Cancel the Bill of Sale and discard all photos of the signed title",
                "Ask the buyer to keep using the seller's active auto insurance policy"
            ),
            correctIndex = 0,
            explanation = "Filing a Notice of Transfer / Release of Liability and retaining your plates shields the seller from citations, tolls, and civil liability occurring after the handoff date.",
            authorityRef = "$destCode · ${deadlineDays}-Day Filing Window"
        )

        return listOf(q1Warranty, q2Notary, q3Escrow, q4LienOrOdo, q5Deadline)
    }

    fun evaluate(
        questions: List<ClosingQuizQuestion>,
        selectedAnswers: Map<String, Int>
    ): ClosingQuizEvaluation {
        if (questions.isEmpty()) {
            return ClosingQuizEvaluation(0, 0, 0, 0, 0, false)
        }
        val answered = questions.count { selectedAnswers.containsKey(it.id) }
        val correct = questions.count { q -> selectedAnswers[q.id] == q.correctIndex }
        val pct = ((correct.toFloat() / questions.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val threshold = ceil(questions.size * 0.8).toInt().coerceAtLeast(1)
        val passed = answered == questions.size && correct >= threshold
        return ClosingQuizEvaluation(
            answeredCount = answered,
            correctCount = correct,
            totalQuestions = questions.size,
            scorePercent = pct,
            passThreshold = threshold,
            passed = passed
        )
    }
}
