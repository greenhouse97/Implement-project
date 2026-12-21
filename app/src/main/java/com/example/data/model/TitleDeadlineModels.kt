package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class TitleDeadlineType(
    val key: String,
    val label: String,
    val defaultTitle: String
) {
    DMV_APPOINTMENT("DMV_APPOINTMENT", "DMV Appointment", "State DMV Title & VIN Inspection"),
    COUNTY_TAX_DUE("COUNTY_TAX_DUE", "County Tax Due", "County Tax Assessor Filing & Fees"),
    EMISSIONS_SAFETY("EMISSIONS_SAFETY", "Inspection", "Smog / Emissions / Safety Inspection"),
    CUSTOM("CUSTOM", "Custom", "Title Preparation Deadline");

    companion object {
        fun fromKey(raw: String?): TitleDeadlineType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

data class TitleDeadlineItem(
    val id: String,
    val type: TitleDeadlineType,
    val title: String,
    val targetEpochMs: Long,
    val prepId: String,
    val vehicleTitle: String,
    val jurisdictionLabel: String,
    val completed: Boolean = false,
    val notes: String? = null
) {
    fun reminderRequestCode(): Int = (prepId.hashCode() * 31 + id.hashCode()).let {
        if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) % 100000
    }
}

data class CalendarDayCell(
    val year: Int,
    val month: Int, // 1-indexed (1 = January)
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val startOfDayEpochMs: Long
)

object TitleDeadlineEngine {

    private const val PREFIX_TYPE = "dl_t_"
    private const val PREFIX_TITLE = "dl_n_"
    private const val PREFIX_MS = "dl_m_"
    private const val PREFIX_DONE = "dl_d_"
    private const val PREFIX_NOTES = "dl_x_"

    fun parseDeadlines(prep: SellerTitlePrep): List<TitleDeadlineItem> {
        val notes = prep.itemNotes
        val ids = notes.keys.filter { it.startsWith(PREFIX_MS) }
            .map { it.removePrefix(PREFIX_MS) }
            .distinct()

        return ids.mapNotNull { id ->
            val msStr = notes[PREFIX_MS + id] ?: return@mapNotNull null
            val targetMs = msStr.toLongOrNull() ?: return@mapNotNull null
            val typeKey = notes[PREFIX_TYPE + id]
            val type = TitleDeadlineType.fromKey(typeKey)
            val title = notes[PREFIX_TITLE + id]?.ifBlank { null } ?: type.defaultTitle
            val completed = notes[PREFIX_DONE + id].equals("true", ignoreCase = true)
            val itemNote = notes[PREFIX_NOTES + id]

            TitleDeadlineItem(
                id = id,
                type = type,
                title = title,
                targetEpochMs = targetMs,
                prepId = prep.effectivePrepId(),
                vehicleTitle = prep.vehicleTitle,
                jurisdictionLabel = prep.jurisdictionLabel(),
                completed = completed,
                notes = itemNote
            )
        }.sortedBy { it.targetEpochMs }
    }

    fun parseAllDeadlines(preps: List<SellerTitlePrep>): List<TitleDeadlineItem> {
        return preps.flatMap { parseDeadlines(it) }.sortedBy { it.targetEpochMs }
    }

    fun saveDeadline(
        prep: SellerTitlePrep,
        item: TitleDeadlineItem
    ): SellerTitlePrep {
        val nextMap = prep.itemNotes.toMutableMap()
        nextMap[PREFIX_MS + item.id] = item.targetEpochMs.toString()
        nextMap[PREFIX_TYPE + item.id] = item.type.key
        nextMap[PREFIX_TITLE + item.id] = item.title.take(100)
        nextMap[PREFIX_DONE + item.id] = item.completed.toString()
        if (!item.notes.isNullOrBlank()) {
            nextMap[PREFIX_NOTES + item.id] = item.notes.take(200)
        } else {
            nextMap.remove(PREFIX_NOTES + item.id)
        }
        return prep.copy(itemNotes = nextMap)
    }

    fun removeDeadline(
        prep: SellerTitlePrep,
        deadlineId: String
    ): SellerTitlePrep {
        val nextMap = prep.itemNotes.toMutableMap()
        nextMap.remove(PREFIX_MS + deadlineId)
        nextMap.remove(PREFIX_TYPE + deadlineId)
        nextMap.remove(PREFIX_TITLE + deadlineId)
        nextMap.remove(PREFIX_DONE + deadlineId)
        nextMap.remove(PREFIX_NOTES + deadlineId)
        return prep.copy(itemNotes = nextMap)
    }

    fun toggleDeadline(
        prep: SellerTitlePrep,
        deadlineId: String
    ): SellerTitlePrep {
        val isDone = prep.itemNotes[PREFIX_DONE + deadlineId].equals("true", ignoreCase = true)
        val nextMap = prep.itemNotes.toMutableMap()
        nextMap[PREFIX_DONE + deadlineId] = (!isDone).toString()
        return prep.copy(itemNotes = nextMap)
    }

    fun formatDate(epochMs: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        val sdf = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
        return sdf.format(cal.time)
    }

    fun formatShortDate(epochMs: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        val sdf = SimpleDateFormat("MMM d", Locale.US)
        return sdf.format(cal.time)
    }

    fun formatTime(epochMs: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        val sdf = SimpleDateFormat("h:mm a", Locale.US)
        return sdf.format(cal.time)
    }

    fun formatDateTime(epochMs: Long): String {
        return "${formatDate(epochMs)} at ${formatTime(epochMs)}"
    }

    fun daysRemaining(epochMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
        val diff = epochMs - nowMs
        return diff / (24 * 60 * 60 * 1000L)
    }

    fun urgencyLabel(
        epochMs: Long,
        completed: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<String, Boolean> { // Label to isWarning
        if (completed) return "Verified Done" to false
        val calTarget = Calendar.getInstance().apply { timeInMillis = epochMs }
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }

        val sameDay = calTarget.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
            calTarget.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return "Due Today" to true

        calNow.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrow = calTarget.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
            calTarget.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)
        if (tomorrow) return "Due Tomorrow" to true

        val diff = epochMs - nowMs
        return if (diff < 0) {
            val overdueDays = kotlin.math.abs(diff / (24 * 60 * 60 * 1000L)) + 1
            "Overdue by $overdueDays d" to true
        } else {
            val days = diff / (24 * 60 * 60 * 1000L)
            "In $days days" to false
        }
    }

    fun getCalendarDaysForMonth(
        year: Int,
        month: Int, // 1-indexed: 1 = Jan, 12 = Dec
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<CalendarDayCell> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }

        val todayCal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        // Day of week for 1st of month: 1=Sun, 2=Mon, ...
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 (Sunday) to 7 (Saturday)
        val daysBefore = firstDayOfWeek - 1

        val cells = mutableListOf<CalendarDayCell>()

        // Previous month filler days
        if (daysBefore > 0) {
            val prevCal = (cal.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            val maxPrevDays = prevCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val prevYear = prevCal.get(Calendar.YEAR)
            val prevMonth = prevCal.get(Calendar.MONTH) + 1

            for (i in (maxPrevDays - daysBefore + 1)..maxPrevDays) {
                prevCal.set(Calendar.DAY_OF_MONTH, i)
                cells.add(
                    CalendarDayCell(
                        year = prevYear,
                        month = prevMonth,
                        dayOfMonth = i,
                        isCurrentMonth = false,
                        isToday = false,
                        startOfDayEpochMs = prevCal.timeInMillis
                    )
                )
            }
        }

        // Current month days
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..maxDays) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val isToday = (year == todayYear && month == todayMonth && day == todayDay)
            cells.add(
                CalendarDayCell(
                    year = year,
                    month = month,
                    dayOfMonth = day,
                    isCurrentMonth = true,
                    isToday = isToday,
                    startOfDayEpochMs = cal.timeInMillis
                )
            )
        }

        // Next month filler days to complete rows (up to multiple of 7)
        val remaining = (7 - (cells.size % 7)) % 7
        if (remaining > 0) {
            val nextCal = (cal.clone() as Calendar).apply {
                add(Calendar.MONTH, 1)
            }
            val nextYear = nextCal.get(Calendar.YEAR)
            val nextMonth = nextCal.get(Calendar.MONTH) + 1
            for (day in 1..remaining) {
                nextCal.set(Calendar.DAY_OF_MONTH, day)
                cells.add(
                    CalendarDayCell(
                        year = nextYear,
                        month = nextMonth,
                        dayOfMonth = day,
                        isCurrentMonth = false,
                        isToday = false,
                        startOfDayEpochMs = nextCal.timeInMillis
                    )
                )
            }
        }

        return cells
    }

    fun deadlinesForDay(
        deadlines: List<TitleDeadlineItem>,
        year: Int,
        month: Int,
        day: Int
    ): List<TitleDeadlineItem> {
        val cal = Calendar.getInstance()
        return deadlines.filter { item ->
            cal.timeInMillis = item.targetEpochMs
            cal.get(Calendar.YEAR) == year &&
                (cal.get(Calendar.MONTH) + 1) == month &&
                cal.get(Calendar.DAY_OF_MONTH) == day
        }
    }
}
