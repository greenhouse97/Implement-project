package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class TestDriveStatus(val key: String, val label: String) {
    REQUESTED("REQUESTED", "Requested"),
    RESCHEDULED("RESCHEDULED", "New Time Proposed"),
    CONFIRMED("CONFIRMED", "Confirmed"),
    DECLINED("DECLINED", "Declined"),
    CANCELLED("CANCELLED", "Cancelled"),
    COMPLETED("COMPLETED", "Completed");

    companion object {
        fun fromKey(raw: String?): TestDriveStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class TestDriveAppointment(
    @DocumentId val id: String = "",
    val appointmentId: String = "",
    val listingId: String = "",
    val vehicleTitle: String = "",
    val listingPrice: Long = 0L,
    val dealerId: String? = null,
    val dealerName: String? = null,
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantIds: List<String> = emptyList(),
    val scheduledDateLabel: String = "",
    val timeWindowLabel: String = "",
    val meetupLocation: String = "",
    val buyerNote: String = "",
    val responseNote: String = "",
    val hasTradeIn: Boolean = false,
    val tradeInSummary: String? = null,
    val status: String = TestDriveStatus.REQUESTED.key,
    val lastProposedByUid: String = "",
    val lastProposedByRole: String = "BUYER",
    val confirmedAt: Timestamp? = null,
    val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveId(): String = appointmentId.ifBlank { id }.ifBlank { "${listingId}_${buyerId}" }

    fun effectiveStatus(): TestDriveStatus = TestDriveStatus.fromKey(status)
}

object TestDriveEngine {
    val TIME_WINDOW_PRESETS = listOf(
        "10:00 AM - 10:45 AM",
        "12:30 PM - 1:15 PM",
        "3:00 PM - 3:45 PM",
        "5:15 PM - 6:00 PM"
    )

    fun resolveAppointmentId(listingId: String, buyerId: String): String =
        "${listingId}_${buyerId}".take(128)

    fun buildUpcomingDatePresets(nowEpochMs: Long = System.currentTimeMillis()): List<String> {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowEpochMs
        return (1..5).map { offset ->
            cal.timeInMillis = nowEpochMs + offset * 86_400_000L
            fmt.format(cal.time)
        }
    }

    fun canConfirm(appointment: TestDriveAppointment, actorUid: String): Boolean {
        val status = appointment.effectiveStatus()
        return (status == TestDriveStatus.REQUESTED || status == TestDriveStatus.RESCHEDULED) &&
            actorUid.isNotBlank() &&
            actorUid in appointment.participantIds &&
            actorUid != appointment.lastProposedByUid
    }

    fun canReschedule(appointment: TestDriveAppointment, actorUid: String): Boolean {
        val status = appointment.effectiveStatus()
        return status != TestDriveStatus.COMPLETED &&
            actorUid.isNotBlank() &&
            actorUid in appointment.participantIds
    }

    fun canDecline(appointment: TestDriveAppointment, actorUid: String): Boolean {
        val status = appointment.effectiveStatus()
        return (status == TestDriveStatus.REQUESTED ||
            status == TestDriveStatus.RESCHEDULED ||
            status == TestDriveStatus.CONFIRMED) &&
            actorUid == appointment.sellerId
    }

    fun canCancel(appointment: TestDriveAppointment, actorUid: String): Boolean {
        val status = appointment.effectiveStatus()
        return (status == TestDriveStatus.REQUESTED ||
            status == TestDriveStatus.RESCHEDULED ||
            status == TestDriveStatus.CONFIRMED) &&
            actorUid == appointment.buyerId
    }

    fun canComplete(appointment: TestDriveAppointment, actorUid: String): Boolean {
        return appointment.effectiveStatus() == TestDriveStatus.CONFIRMED &&
            actorUid.isNotBlank() &&
            actorUid in appointment.participantIds
    }

    fun buildCalendarEventTitleAndNotes(appointment: TestDriveAppointment): Pair<String, String> {
        val host = appointment.dealerName?.takeIf { it.isNotBlank() } ?: appointment.sellerName
        val title = "Test Drive: ${appointment.vehicleTitle}"
        val desc = buildString {
            append("Showroom / Meetup with $host\n")
            append("Date & Window: ${appointment.scheduledDateLabel} · ${appointment.timeWindowLabel}\n")
            append("Location: ${appointment.meetupLocation}")
            if (appointment.hasTradeIn && !appointment.tradeInSummary.isNullOrBlank()) {
                append("\nTrade-in appraisal: ${appointment.tradeInSummary}")
            }
            if (appointment.buyerNote.isNotBlank()) {
                append("\nNotes: ${appointment.buyerNote}")
            }
        }
        return title to desc
    }
}
