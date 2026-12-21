package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CalendarDayCell
import com.example.data.model.SellerTitlePrep
import com.example.data.model.TitleDeadlineEngine
import com.example.data.model.TitleDeadlineItem
import com.example.data.model.TitleDeadlineType
import com.example.data.notification.TitleReminderScheduler
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.DateFormatSymbols
import java.util.Calendar

@Composable
fun TitleDeadlineCalendarView(
    preps: List<SellerTitlePrep>,
    selectedPrepId: String? = null,
    onSaveDeadline: (SellerTitlePrep, TitleDeadlineItem) -> Unit,
    onDeleteDeadline: (SellerTitlePrep, String) -> Unit,
    onToggleDeadlineDone: (SellerTitlePrep, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(currentCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(currentCal.get(Calendar.MONTH) + 1) }
    var selectedDay by remember { mutableStateOf<CalendarDayCell?>(null) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingDeadline by remember { mutableStateOf<TitleDeadlineItem?>(null) }

    // Aggregate deadlines across target prep or all preps
    val activePreps = remember(preps, selectedPrepId) {
        if (!selectedPrepId.isNullOrBlank()) {
            preps.filter { it.effectivePrepId() == selectedPrepId }
        } else {
            preps
        }
    }
    val allDeadlines = remember(activePreps) {
        TitleDeadlineEngine.parseAllDeadlines(activePreps)
    }

    val monthCells = remember(displayedYear, displayedMonth) {
        TitleDeadlineEngine.getCalendarDaysForMonth(displayedYear, displayedMonth)
    }

    val monthName = remember(displayedMonth) {
        DateFormatSymbols.getInstance().months[displayedMonth - 1]
    }

    val selectedDayDeadlines = remember(selectedDay, allDeadlines) {
        selectedDay?.let { day ->
            TitleDeadlineEngine.deadlinesForDay(allDeadlines, day.year, day.month, day.dayOfMonth)
        }.orEmpty()
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("title_deadline_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Month Navigation + Add Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "$monthName $displayedYear",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${allDeadlines.count { !it.completed }} upcoming DMV & tax deadlines",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (displayedMonth == 1) {
                                displayedMonth = 12
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("title_calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous Month"
                        )
                    }
                    IconButton(
                        onClick = {
                            if (displayedMonth == 12) {
                                displayedMonth = 1
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("title_calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next Month"
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            editingDeadline = null
                            showScheduleDialog = true
                        },
                        enabled = activePreps.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("title_calendar_schedule_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Schedule")
                    }
                }
            }

            // Days of week header (Sun -> Sat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val shortDays = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                shortDays.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Month Grid
            val rows = monthCells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { cell ->
                            val cellDeadlines = remember(cell, allDeadlines) {
                                TitleDeadlineEngine.deadlinesForDay(
                                    allDeadlines,
                                    cell.year,
                                    cell.month,
                                    cell.dayOfMonth
                                )
                            }
                            val isSelected = selectedDay == cell
                            CalendarDayCellComposable(
                                cell = cell,
                                isSelected = isSelected,
                                deadlines = cellDeadlines,
                                onClick = {
                                    selectedDay = if (isSelected) null else cell
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Selected Day or Upcoming Agenda List
            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedDay != null) {
                        "Deadlines on ${DateFormatSymbols.getInstance().shortMonths[selectedDay!!.month - 1]} ${selectedDay!!.dayOfMonth}"
                    } else {
                        "Upcoming Deadlines & Appointments"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (selectedDay != null) {
                    TextButton(
                        onClick = { selectedDay = null },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Show All")
                    }
                }
            }

            val displayedList = if (selectedDay != null) selectedDayDeadlines else allDeadlines

            if (displayedList.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (selectedDay != null) "No deadlines on this date." else "No appointments or due dates scheduled yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedList.forEach { item ->
                        val matchingPrep = activePreps.firstOrNull { it.effectivePrepId() == item.prepId }
                        DeadlineAgendaCard(
                            item = item,
                            onToggleDone = {
                                if (matchingPrep != null) {
                                    onToggleDeadlineDone(matchingPrep, item.id)
                                }
                            },
                            onEdit = {
                                editingDeadline = item
                                showScheduleDialog = true
                            },
                            onDelete = {
                                if (matchingPrep != null) {
                                    onDeleteDeadline(matchingPrep, item.id)
                                    Toast.makeText(context, "Deadline removed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showScheduleDialog && activePreps.isNotEmpty()) {
        ScheduleDeadlineBottomSheet(
            preps = activePreps,
            initialPrepId = editingDeadline?.prepId ?: selectedPrepId ?: activePreps.first().effectivePrepId(),
            initialItem = editingDeadline,
            defaultEpochMs = selectedDay?.startOfDayEpochMs ?: (System.currentTimeMillis() + 86400000L * 3),
            onSave = { targetPrep, deadline ->
                onSaveDeadline(targetPrep, deadline)
                TitleReminderScheduler.scheduleReminders(
                    context = context,
                    reminderId = deadline.reminderRequestCode(),
                    targetMillis = deadline.targetEpochMs,
                    title = deadline.title,
                    vehicleTitle = targetPrep.vehicleTitle
                )
                Toast.makeText(context, "Reminder scheduled (24h & 2h alerts active)", Toast.LENGTH_SHORT).show()
                showScheduleDialog = false
                editingDeadline = null
            },
            onDismiss = {
                showScheduleDialog = false
                editingDeadline = null
            }
        )
    }
}

@Composable
private fun CalendarDayCellComposable(
    cell: CalendarDayCell,
    isSelected: Boolean,
    deadlines: List<TitleDeadlineItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        cell.isToday -> MaterialTheme.colorScheme.surfaceVariant
        else -> Color.Transparent
    }
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        !cell.isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        cell.isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("title_calendar_day_${cell.year}_${cell.month}_${cell.dayOfMonth}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = cell.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                ),
                color = contentColor
            )

            if (deadlines.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    deadlines.take(3).forEach { deadline ->
                        val dotColor = when {
                            deadline.completed -> MaterialTheme.colorScheme.tertiary
                            deadline.type == TitleDeadlineType.COUNTY_TAX_DUE -> MaterialTheme.colorScheme.secondary
                            deadline.type == TitleDeadlineType.DMV_APPOINTMENT -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeadlineAgendaCard(
    item: TitleDeadlineItem,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (urgencyText, isUrgent) = remember(item.targetEpochMs, item.completed) {
        TitleDeadlineEngine.urgencyLabel(item.targetEpochMs, item.completed)
    }

    val typeBg = when (item.type) {
        TitleDeadlineType.DMV_APPOINTMENT -> MaterialTheme.colorScheme.primaryContainer
        TitleDeadlineType.COUNTY_TAX_DUE -> MaterialTheme.colorScheme.secondaryContainer
        TitleDeadlineType.EMISSIONS_SAFETY -> MaterialTheme.colorScheme.tertiaryContainer
        TitleDeadlineType.CUSTOM -> MaterialTheme.colorScheme.surfaceVariant
    }

    val typeFg = when (item.type) {
        TitleDeadlineType.DMV_APPOINTMENT -> MaterialTheme.colorScheme.onPrimaryContainer
        TitleDeadlineType.COUNTY_TAX_DUE -> MaterialTheme.colorScheme.onSecondaryContainer
        TitleDeadlineType.EMISSIONS_SAFETY -> MaterialTheme.colorScheme.onTertiaryContainer
        TitleDeadlineType.CUSTOM -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (item.completed) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (isUrgent) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("title_agenda_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = item.completed,
                onCheckedChange = { onToggleDone() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("title_agenda_checkbox_${item.id}")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = typeBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.type.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = typeFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = if (isUrgent) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else if (item.completed) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = urgencyText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isUrgent) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else if (item.completed) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "${TitleDeadlineEngine.formatDate(item.targetEpochMs)} at ${TitleDeadlineEngine.formatTime(item.targetEpochMs)} · ${item.vehicleTitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Alerts 24h & 2h before (${item.jurisdictionLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!item.notes.isNullOrBlank()) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit deadline",
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete deadline",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleDeadlineBottomSheet(
    preps: List<SellerTitlePrep>,
    initialPrepId: String,
    initialItem: TitleDeadlineItem? = null,
    defaultEpochMs: Long,
    onSave: (SellerTitlePrep, TitleDeadlineItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPrepId by remember { mutableStateOf(initialPrepId) }
    val currentPrep = preps.firstOrNull { it.effectivePrepId() == selectedPrepId } ?: preps.first()

    var selectedType by remember {
        mutableStateOf(initialItem?.type ?: TitleDeadlineType.DMV_APPOINTMENT)
    }
    var titleInput by remember {
        mutableStateOf(initialItem?.title ?: selectedType.defaultTitle)
    }
    var notesInput by remember {
        mutableStateOf(initialItem?.notes.orEmpty())
    }

    // Date & Time pickers
    val initialCal = remember {
        Calendar.getInstance().apply {
            timeInMillis = initialItem?.targetEpochMs ?: defaultEpochMs
        }
    }
    var selectedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH) + 1) }
    var selectedDay by remember { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var selectedHour by remember { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY).let { if (it == 0) 10 else it }) }
    var selectedMinute by remember { mutableIntStateOf(initialCal.get(Calendar.MINUTE).let { if (it == 0) 0 else 30 }) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("schedule_deadline_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (initialItem != null) "Edit Deadline & Reminders" else "Schedule DMV & Tax Deadline",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            // Info notice about 24h & 2h alerts
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Local push notifications will trigger 24 hours and 2 hours before this deadline on your device.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Target Vehicle Selector (if more than 1 prep)
            if (preps.size > 1) {
                Text(
                    text = "Vehicle Prep Checklist",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    preps.forEach { prep ->
                        FilterChip(
                            selected = prep.effectivePrepId() == selectedPrepId,
                            onClick = { selectedPrepId = prep.effectivePrepId() },
                            label = { Text(prep.vehicleTitle) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            // Deadline Type Selector
            Text(
                text = "Deadline Type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TitleDeadlineType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            if (titleInput == TitleDeadlineType.DMV_APPOINTMENT.defaultTitle ||
                                titleInput == TitleDeadlineType.COUNTY_TAX_DUE.defaultTitle ||
                                titleInput == TitleDeadlineType.EMISSIONS_SAFETY.defaultTitle ||
                                titleInput == TitleDeadlineType.CUSTOM.defaultTitle
                            ) {
                                titleInput = type.defaultTitle
                            }
                        },
                        label = { Text(type.label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            // Title
            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it.take(80) },
                label = { Text("Deadline / Appointment Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_deadline_title_input")
            )

            // Date Pickers (Days ahead presets + quick select)
            Text(
                text = "Appointment Date & Time",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Tomorrow" to 1,
                    "In 3 Days" to 3,
                    "In 1 Week" to 7,
                    "In 2 Weeks" to 14,
                    "In 30 Days" to 30
                ).forEach { (label, daysAhead) ->
                    OutlinedButton(
                        onClick = {
                            val target = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, daysAhead)
                            }
                            selectedYear = target.get(Calendar.YEAR)
                            selectedMonth = target.get(Calendar.MONTH) + 1
                            selectedDay = target.get(Calendar.DAY_OF_MONTH)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(label)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = "$selectedMonth/$selectedDay/$selectedYear",
                    onValueChange = { /* read only preview from presets or simple spinner */ },
                    readOnly = true,
                    label = { Text("Date (M/D/YYYY)") },
                    modifier = Modifier.weight(1.2f)
                )

                OutlinedTextField(
                    value = String.format(java.util.Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                    onValueChange = { /* read only */ },
                    readOnly = true,
                    label = { Text("Time") },
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Time Selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "9:00 AM" to (9 to 0),
                    "10:30 AM" to (10 to 30),
                    "1:00 PM" to (13 to 0),
                    "2:30 PM" to (14 to 30),
                    "4:00 PM" to (16 to 0)
                ).forEach { (timeStr, pair) ->
                    FilterChip(
                        selected = selectedHour == pair.first && selectedMinute == pair.second,
                        onClick = {
                            selectedHour = pair.first
                            selectedMinute = pair.second
                        },
                        label = { Text(timeStr) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it.take(200) },
                label = { Text("Filing Notes / Location (optional)") },
                placeholder = { Text("e.g. County Annex Window 4, bring original MSO") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_deadline_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val computedCal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, selectedYear)
                            set(Calendar.MONTH, selectedMonth - 1)
                            set(Calendar.DAY_OF_MONTH, selectedDay)
                            set(Calendar.HOUR_OF_DAY, selectedHour)
                            set(Calendar.MINUTE, selectedMinute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val deadlineItem = TitleDeadlineItem(
                            id = initialItem?.id ?: "dl_${System.currentTimeMillis() % 1000000}",
                            type = selectedType,
                            title = titleInput.trim().ifBlank { selectedType.defaultTitle },
                            targetEpochMs = computedCal.timeInMillis,
                            prepId = currentPrep.effectivePrepId(),
                            vehicleTitle = currentPrep.vehicleTitle,
                            jurisdictionLabel = currentPrep.jurisdictionLabel(),
                            completed = initialItem?.completed ?: false,
                            notes = notesInput.trim().ifBlank { null }
                        )
                        onSave(currentPrep, deadlineItem)
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .minimumInteractiveComponentSize()
                        .testTag("schedule_deadline_submit_button")
                ) {
                    Text(if (initialItem != null) "Update Reminder" else "Schedule & Set Alerts")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
