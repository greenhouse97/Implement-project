package com.example.data.model

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GigLeaseFilterChip(val key: String, val label: String) {
    ALL("ALL", "All"),
    ACTION_NEEDED("ACTION_NEEDED", "Action Needed"),
    IN_REVIEW("IN_REVIEW", "In Review"),
    APPROVED("APPROVED", "Approved"),
    DRAFTS("DRAFTS", "Drafts"),
    WITHDRAWN("WITHDRAWN", "Withdrawn")
}

data class GigLeaseDashboardCounts(
    val allCount: Int = 0,
    val actionNeededCount: Int = 0,
    val inReviewCount: Int = 0,
    val approvedCount: Int = 0,
    val draftCount: Int = 0,
    val withdrawnCount: Int = 0
) {
    fun countFor(chip: GigLeaseFilterChip): Int = when (chip) {
        GigLeaseFilterChip.ALL -> allCount
        GigLeaseFilterChip.ACTION_NEEDED -> actionNeededCount
        GigLeaseFilterChip.IN_REVIEW -> inReviewCount
        GigLeaseFilterChip.APPROVED -> approvedCount
        GigLeaseFilterChip.DRAFTS -> draftCount
        GigLeaseFilterChip.WITHDRAWN -> withdrawnCount
    }
}

enum class GigLeaseTimelineTone {
    COBALT,
    EMERALD,
    AMBER,
    NEUTRAL
}

data class GigLeaseTimelineStep(
    val label: String,
    val detail: String,
    val completed: Boolean,
    val current: Boolean
)

data class GigLeaseTimelineState(
    val steps: List<GigLeaseTimelineStep>,
    val progressFraction: Float,
    val tone: GigLeaseTimelineTone,
    val headline: String,
    val subtitle: String
)

object GigLeaseTrackingEngine {

    private val priorityOrder = mapOf(
        GigLeaseApplicationStatus.ACTION_NEEDED to 0,
        GigLeaseApplicationStatus.SUBMITTED to 1,
        GigLeaseApplicationStatus.APPROVED to 2,
        GigLeaseApplicationStatus.DRAFT to 3,
        GigLeaseApplicationStatus.WITHDRAWN to 4
    )

    fun computeCounts(applications: List<GigLeaseApplication>): GigLeaseDashboardCounts {
        var actionNeeded = 0
        var inReview = 0
        var approved = 0
        var drafts = 0
        var withdrawn = 0
        applications.forEach { app ->
            when (app.effectiveStatus()) {
                GigLeaseApplicationStatus.ACTION_NEEDED -> actionNeeded += 1
                GigLeaseApplicationStatus.SUBMITTED -> inReview += 1
                GigLeaseApplicationStatus.APPROVED -> approved += 1
                GigLeaseApplicationStatus.DRAFT -> drafts += 1
                GigLeaseApplicationStatus.WITHDRAWN -> withdrawn += 1
            }
        }
        return GigLeaseDashboardCounts(
            allCount = applications.size,
            actionNeededCount = actionNeeded,
            inReviewCount = inReview,
            approvedCount = approved,
            draftCount = drafts,
            withdrawnCount = withdrawn
        )
    }

    fun sortByPriority(applications: List<GigLeaseApplication>): List<GigLeaseApplication> =
        applications.sortedWith(
            compareBy<GigLeaseApplication> { priorityOrder[it.effectiveStatus()] ?: 5 }
                .thenByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
        )

    fun filterApplications(
        applications: List<GigLeaseApplication>,
        filter: GigLeaseFilterChip
    ): List<GigLeaseApplication> {
        val sorted = sortByPriority(applications)
        return when (filter) {
            GigLeaseFilterChip.ALL -> sorted
            GigLeaseFilterChip.ACTION_NEEDED -> sorted.filter { it.effectiveStatus() == GigLeaseApplicationStatus.ACTION_NEEDED }
            GigLeaseFilterChip.IN_REVIEW -> sorted.filter { it.effectiveStatus() == GigLeaseApplicationStatus.SUBMITTED }
            GigLeaseFilterChip.APPROVED -> sorted.filter { it.effectiveStatus() == GigLeaseApplicationStatus.APPROVED }
            GigLeaseFilterChip.DRAFTS -> sorted.filter { it.effectiveStatus() == GigLeaseApplicationStatus.DRAFT }
            GigLeaseFilterChip.WITHDRAWN -> sorted.filter { it.effectiveStatus() == GigLeaseApplicationStatus.WITHDRAWN }
        }
    }

    fun topPriorityApplication(applications: List<GigLeaseApplication>): GigLeaseApplication? =
        sortByPriority(applications).firstOrNull()

    fun hasActiveLiveReview(applications: List<GigLeaseApplication>): Boolean =
        applications.any {
            val st = it.effectiveStatus()
            st == GigLeaseApplicationStatus.SUBMITTED || st == GigLeaseApplicationStatus.ACTION_NEEDED
        }

    fun buildTimeline(application: GigLeaseApplication): GigLeaseTimelineState {
        val status = application.effectiveStatus()
        val stage = application.effectiveReviewStage()
        val feeWaiverNote = if (application.backgroundCheckFeeWaived) {
            "Gig proof attached ($40 waived)"
        } else {
            "$40 background check applies"
        }

        return when (status) {
            GigLeaseApplicationStatus.DRAFT -> GigLeaseTimelineState(
                steps = listOf(
                    GigLeaseTimelineStep("Submitted", "Finish all 4 steps to submit", completed = false, current = true),
                    GigLeaseTimelineStep("MVR & Screening", "Starts after submission", completed = false, current = false),
                    GigLeaseTimelineStep("Fleet Review", feeWaiverNote, completed = false, current = false),
                    GigLeaseTimelineStep("Decision", "Approved or action needed", completed = false, current = false)
                ),
                progressFraction = 0.12f,
                tone = GigLeaseTimelineTone.NEUTRAL,
                headline = "Draft saved — ready to finish",
                subtitle = "Complete identity, gig proof, plan ledger, and consents to enter review."
            )

            GigLeaseApplicationStatus.WITHDRAWN -> GigLeaseTimelineState(
                steps = listOf(
                    GigLeaseTimelineStep("Submitted", "Application was submitted", completed = true, current = false),
                    GigLeaseTimelineStep("MVR & Screening", "Stopped upon withdrawal", completed = false, current = false),
                    GigLeaseTimelineStep("Fleet Review", "Closed by driver", completed = false, current = false),
                    GigLeaseTimelineStep("Decision", "Withdrawn", completed = false, current = true)
                ),
                progressFraction = 0.25f,
                tone = GigLeaseTimelineTone.NEUTRAL,
                headline = "Application withdrawn",
                subtitle = "No longer in active review. You can start a new copy anytime."
            )

            GigLeaseApplicationStatus.APPROVED -> GigLeaseTimelineState(
                steps = listOf(
                    GigLeaseTimelineStep("Submitted", "Consents signed & queued", completed = true, current = false),
                    GigLeaseTimelineStep("MVR & Screening", "Driving record cleared", completed = true, current = false),
                    GigLeaseTimelineStep("Fleet Review", feeWaiverNote, completed = true, current = false),
                    GigLeaseTimelineStep("Decision", "Approved for pickup", completed = true, current = false)
                ),
                progressFraction = 1.0f,
                tone = GigLeaseTimelineTone.EMERALD,
                headline = "Approved for pickup",
                subtitle = application.reviewerNote?.takeIf { it.isNotBlank() }
                    ?: "Review your due-at-pickup ledger and rideshare insurance checklist."
            )

            GigLeaseApplicationStatus.ACTION_NEEDED -> GigLeaseTimelineState(
                steps = listOf(
                    GigLeaseTimelineStep("Submitted", "Consents signed & received", completed = true, current = false),
                    GigLeaseTimelineStep("MVR & Screening", if (application.effectiveMvrStatus() == "PASSED") "Cleared" else "Needs attention", completed = application.effectiveMvrStatus() == "PASSED", current = application.effectiveMvrStatus() != "PASSED"),
                    GigLeaseTimelineStep("Fleet Review", "Follow-up requested", completed = false, current = application.effectiveMvrStatus() == "PASSED"),
                    GigLeaseTimelineStep("Decision", "Waiting on your update", completed = false, current = false)
                ),
                progressFraction = if (application.effectiveMvrStatus() == "PASSED") 0.68f else 0.45f,
                tone = GigLeaseTimelineTone.AMBER,
                headline = "Action needed to continue",
                subtitle = application.reviewerNote?.takeIf { it.isNotBlank() }
                    ?: "Edit your application to update flagged information and resubmit."
            )

            GigLeaseApplicationStatus.SUBMITTED -> when (stage) {
                "SUBMITTED" -> GigLeaseTimelineState(
                    steps = listOf(
                        GigLeaseTimelineStep("Submitted", "Consents signed & queued", completed = true, current = false),
                        GigLeaseTimelineStep("MVR & Screening", "Queued for screening", completed = false, current = true),
                        GigLeaseTimelineStep("Fleet Review", feeWaiverNote, completed = false, current = false),
                        GigLeaseTimelineStep("Decision", "Pending review completion", completed = false, current = false)
                    ),
                    progressFraction = 0.30f,
                    tone = GigLeaseTimelineTone.COBALT,
                    headline = "Submitted — queued for MVR",
                    subtitle = application.reviewerNote?.takeIf { it.isNotBlank() }
                        ?: "Status updates here automatically when screening begins."
                )

                "FLEET_REVIEW" -> GigLeaseTimelineState(
                    steps = listOf(
                        GigLeaseTimelineStep("Submitted", "Consents signed & queued", completed = true, current = false),
                        GigLeaseTimelineStep("MVR & Screening", "Driving record cleared", completed = true, current = false),
                        GigLeaseTimelineStep("Fleet Review", feeWaiverNote, completed = false, current = true),
                        GigLeaseTimelineStep("Decision", "Final decision pending", completed = false, current = false)
                    ),
                    progressFraction = 0.75f,
                    tone = GigLeaseTimelineTone.COBALT,
                    headline = "In final fleet review",
                    subtitle = application.reviewerNote?.takeIf { it.isNotBlank() }
                        ?: "MVR check cleared. Verifying gig proof and pickup terms."
                )

                else -> GigLeaseTimelineState(
                    steps = listOf(
                        GigLeaseTimelineStep("Submitted", "Consents signed & queued", completed = true, current = false),
                        GigLeaseTimelineStep("MVR & Screening", "License & record check active", completed = false, current = true),
                        GigLeaseTimelineStep("Fleet Review", feeWaiverNote, completed = false, current = false),
                        GigLeaseTimelineStep("Decision", "Pending review completion", completed = false, current = false)
                    ),
                    progressFraction = 0.50f,
                    tone = GigLeaseTimelineTone.COBALT,
                    headline = "MVR & screening in progress",
                    subtitle = application.reviewerNote?.takeIf { it.isNotBlank() }
                        ?: "Updates appear here in real time when your driving record clears."
                )
            }
        }
    }

    fun formatRelativeUpdated(
        timestamp: Timestamp?,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val date = timestamp?.toDate() ?: return "Just now"
        val diffMs = (nowMillis - date.time).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L && sameDay(date.time, nowMillis) -> "${hours}h ago"
            hours < 48L -> "Yesterday"
            else -> SimpleDateFormat("MMM d", Locale.US).format(Date(date.time))
        }
    }

    private fun sameDay(aMs: Long, bMs: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = aMs }
        val cb = Calendar.getInstance().apply { timeInMillis = bMs }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }
}
