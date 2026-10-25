@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.timeup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.EventType
import com.timeup.app.data.IdeaEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.Strings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.Chip
import com.timeup.app.ui.components.Field
import com.timeup.app.ui.components.FieldLabel
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.Segmented
import com.timeup.app.ui.components.Stepper
import com.timeup.app.ui.theme.SubjectPalette
import com.timeup.app.ui.theme.T
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/* ------------------------------------------------------------------ */
/*  Sheet shell                                                        */
/* ------------------------------------------------------------------ */

@Composable
fun AppSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = T.colors.bg,
        contentColor = T.colors.ink,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(T.colors.line)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(title, style = T.type.headline, color = T.colors.ink)
            Spacer(Modifier.height(24.dp))
            content(close)
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Shared pickers                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun DurationPicker(minutes: Int, onChange: (Int) -> Unit) {
    val s = LocalAppStrings.current
    Text(
        formatMinutes(minutes, s),
        style = T.type.display,
        color = if (minutes > 0) T.colors.ink else T.colors.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
    Spacer(Modifier.height(12.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        listOf(15, 30, 45, 60, 90, 120, 180).forEach { m ->
            Chip(formatMinutes(m, s), selected = minutes == m, onClick = { onChange(m) })
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stepper(
            value = (minutes / 60).toString(),
            caption = s.hoursWord,
            onMinus = { onChange((minutes - 60).coerceAtLeast(0)) },
            onPlus = { onChange(minutes + 60) },
            modifier = Modifier.weight(1f)
        )
        Stepper(
            value = (minutes % 60).toString(),
            caption = s.minutesWord,
            onMinus = { onChange((minutes - 5).coerceAtLeast(0)) },
            onPlus = { onChange(minutes + 5) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DateChooser(
    date: LocalDate,
    today: LocalDate,
    onChange: (LocalDate) -> Unit,
    future: Boolean = false
) {
    val s = LocalAppStrings.current
    var showPicker by remember { mutableStateOf(false) }
    val second = if (future) today.plusDays(1) else today.minusDays(1)
    val custom = date != today && date != second
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(s.today, selected = date == today, onClick = { onChange(today) })
        Chip(if (future) s.tomorrow else s.yesterday, selected = date == second, onClick = { onChange(second) })
        Chip(
            if (custom) date.format(DateTimeFormatter.ofPattern("EEE d MMM", s.locale)) else s.otherDate,
            selected = custom,
            onClick = { showPicker = true }
        )
    }
    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(LocalDate.ofEpochDay(it / 86_400_000L)) }
                    showPicker = false
                }) { Text("OK", color = T.colors.ink) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(s.cancel, color = T.colors.inkSoft) } }
        ) {
            DatePicker(state = state, showModeToggle = false)
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Manual time log                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun LogTimeSheet(
    subjects: List<SubjectEntity>,
    initialSubjectId: Long?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (subjectId: Long, minutes: Int, date: LocalDate, note: String) -> Unit
) {
    val s = LocalAppStrings.current
    var subjectId by remember { mutableLongStateOf(initialSubjectId ?: subjects.firstOrNull()?.id ?: -1L) }
    var minutes by remember { mutableIntStateOf(60) }
    var date by remember { mutableStateOf(today) }
    var note by remember { mutableStateOf("") }

    AppSheet(title = s.logTitle, onDismiss = onDismiss) { close ->
        FieldLabel(s.subject)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { sub ->
                Chip(sub.name, selected = sub.id == subjectId, onClick = { subjectId = sub.id })
            }
        }
        Spacer(Modifier.height(24.dp))
        FieldLabel(s.duration)
        DurationPicker(minutes) { minutes = it }
        Spacer(Modifier.height(24.dp))
        FieldLabel(s.date)
        DateChooser(date, today, { date = it })
        Spacer(Modifier.height(20.dp))
        Field(note, { note = it }, s.note)
        Spacer(Modifier.height(28.dp))
        PillButton(
            s.save,
            onClick = {
                onSave(subjectId, minutes, date, note)
                close()
            },
            enabled = subjectId >= 0 && minutes > 0,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Subject add / edit                                                 */
/* ------------------------------------------------------------------ */

@Composable
fun SubjectSheet(
    existing: SubjectEntity?,
    defaultWeeklyTarget: Int = 120,
    onDismiss: () -> Unit,
    onSave: (name: String, weeklyTarget: Int, color: Long) -> Unit,
    onDelete: (() -> Unit)?
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var target by remember { mutableIntStateOf(existing?.weeklyTargetMinutes ?: defaultWeeklyTarget) }

    AppSheet(title = if (existing == null) s.newSubject else s.editSubject, onDismiss = onDismiss) { close ->
        Field(name, { name = it }, s.subjectName, textStyle = T.type.title)
        Spacer(Modifier.height(24.dp))
        FieldLabel(s.weeklyGoal)
        Stepper(
            value = formatMinutes(target, s),
            caption = s.perWeek,
            onMinus = { target = (target - 30).coerceAtLeast(30) },
            onPlus = { target += 30 },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(32.dp))
        PillButton(
            s.save,
            onClick = {
                onSave(name, target, existing?.colorHex ?: SubjectPalette.first())
                close()
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
        if (onDelete != null) {
            Spacer(Modifier.height(10.dp))
            PillButton(
                s.delete,
                icon = Icons.Rounded.DeleteOutline,
                style = PillStyle.Outline,
                onClick = {
                    onDelete()
                    close()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Events                                                             */
/* ------------------------------------------------------------------ */

fun eventTypeLabel(type: String, s: Strings) = when (type) {
    EventType.CONFERENCE.name -> s.typeConference
    EventType.EVENT.name -> s.typeEvent
    EventType.ACTIVITY.name -> s.typeActivity
    EventType.DEADLINE.name -> s.typeDeadline
    else -> type
}

@Composable
fun EventSheet(
    today: LocalDate,
    defaultReminderOffset: Int = 60,
    defaultRepeatInterval: Int = 0,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        type: EventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
        reminderOffsetMinutes: Int,
        repeatIntervalMinutes: Int,
        location: String,
        notes: String,
        openGoogleCalendar: Boolean
    ) -> Unit
) {
    val s = LocalAppStrings.current
    var type by remember { mutableStateOf(EventType.EVENT) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var hour by remember { mutableIntStateOf(10) }
    var minute by remember { mutableIntStateOf(0) }
    var reminderOffset by remember { mutableIntStateOf(defaultReminderOffset) }
    var repeatInterval by remember { mutableIntStateOf(defaultRepeatInterval) }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var openGoogleCal by remember { mutableStateOf(false) }

    val reminderOptions = listOf(
        -1 to s.remNone,
        0 to s.remOnTime,
        15 to s.rem15m,
        60 to s.rem1h,
        1440 to s.rem1d,
        2880 to s.rem2d
    )

    val repeatOptions = listOf(
        0 to s.repOnce,
        60 to s.rep1h,
        180 to s.rep3h,
        1440 to s.repDaily
    )

    AppSheet(title = s.newEvent, onDismiss = onDismiss) { close ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EventType.entries.forEach { t ->
                Chip(eventTypeLabel(t.name, s), selected = t == type, onClick = { type = t })
            }
        }
        Spacer(Modifier.height(18.dp))
        Field(title, { title = it }, s.titleField, textStyle = T.type.title)

        Spacer(Modifier.height(22.dp))
        FieldLabel(s.date)
        DateChooser(date, today, { date = it }, future = true)

        Spacer(Modifier.height(20.dp))
        FieldLabel(s.time)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stepper(
                value = "%02d".format(hour),
                caption = s.hoursWord,
                onMinus = { hour = (hour + 23) % 24 },
                onPlus = { hour = (hour + 1) % 24 },
                modifier = Modifier.weight(1f)
            )
            Stepper(
                value = "%02d".format(minute),
                caption = s.minutesWord,
                onMinus = { minute = (minute + 45) % 60 },
                onPlus = { minute = (minute + 15) % 60 },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))
        FieldLabel(s.reminderLabel)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reminderOptions.forEach { (offset, label) ->
                Chip(label, selected = reminderOffset == offset, onClick = { reminderOffset = offset })
            }
        }

        if (reminderOffset >= 0) {
            Spacer(Modifier.height(18.dp))
            FieldLabel(s.repeatLabel)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeatOptions.forEach { (rep, label) ->
                    Chip(label, selected = repeatInterval == rep, onClick = { repeatInterval = rep })
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Field(location, { location = it }, s.location)
        Spacer(Modifier.height(10.dp))
        Field(notes, { notes = it }, s.details, singleLine = false, minLines = 2)

        Spacer(Modifier.height(16.dp))
        Chip(
            text = "📅 ${s.addToGoogleCal}",
            selected = openGoogleCal,
            onClick = { openGoogleCal = !openGoogleCal }
        )

        Spacer(Modifier.height(24.dp))
        PillButton(
            s.save,
            onClick = {
                onSave(title, type, date, hour, minute, reminderOffset, repeatInterval, location, notes, openGoogleCal)
                close()
            },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun EventDetailSheet(
    event: EventActivityEntity,
    onDismiss: () -> Unit,
    onOpenGoogleCalendar: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val date = LocalDate.ofEpochDay(event.dateEpochDay)
    AppSheet(title = event.title, onDismiss = onDismiss) { close ->
        val meta = listOf(
            eventTypeLabel(event.type, s),
            date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", s.locale)),
            event.timeRange
        ).filter { it.isNotBlank() }.joinToString("  ·  ")
        Text(meta, style = T.type.label, color = T.colors.activeBlue)
        if (event.location.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(event.location, style = T.type.body, color = T.colors.ink)
        }
        if (event.notes.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(event.notes, style = T.type.body, color = T.colors.inkSoft)
        }
        Spacer(Modifier.height(28.dp))
        PillButton(
            s.addToGoogleCal,
            icon = Icons.Rounded.CalendarMonth,
            style = PillStyle.Soft,
            onClick = { onOpenGoogleCalendar(); close() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        PillButton(
            if (event.isCompleted) s.markUndone else s.markDone,
            icon = if (event.isCompleted) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check,
            onClick = { onToggle(); close() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        PillButton(
            s.delete, icon = Icons.Rounded.DeleteOutline, style = PillStyle.Outline,
            onClick = { onDelete(); close() }, modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Ideas                                                              */
/* ------------------------------------------------------------------ */

fun horizonLabel(h: String, s: Strings) = when (h) {
    TimeHorizon.DAY.name -> s.day
    TimeHorizon.WEEK.name -> s.week
    TimeHorizon.MONTH.name -> s.month
    TimeHorizon.YEAR.name -> s.year
    else -> h
}

@Composable
fun IdeaSheet(
    initialHorizon: TimeHorizon,
    onDismiss: () -> Unit,
    onSave: (String, String, String, TimeHorizon) -> Unit
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(initialHorizon) }

    AppSheet(title = s.newIdea, onDismiss = onDismiss) { close ->
        Field(title, { title = it }, s.titleField, textStyle = T.type.title)
        Spacer(Modifier.height(10.dp))
        Field(details, { details = it }, s.details, singleLine = false, minLines = 3)
        Spacer(Modifier.height(10.dp))
        Field(category, { category = it }, s.category)
        Spacer(Modifier.height(24.dp))
        FieldLabel(s.horizon)
        Segmented(
            options = TimeHorizon.entries.map { horizonLabel(it.name, s) },
            selected = horizon.ordinal,
            onSelect = { horizon = TimeHorizon.entries[it] }
        )
        Spacer(Modifier.height(28.dp))
        PillButton(
            s.save,
            onClick = { onSave(title, details, category, horizon); close() },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun IdeaDetailSheet(
    idea: IdeaEntity,
    onDismiss: () -> Unit,
    onPin: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    AppSheet(title = idea.title, onDismiss = onDismiss) { close ->
        Text(
            listOf(horizonLabel(idea.horizon, s), idea.category).filter { it.isNotBlank() }.joinToString("  ·  "),
            style = T.type.label, color = T.colors.inkSoft
        )
        if (idea.description.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(idea.description, style = T.type.body, color = T.colors.ink)
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                if (idea.isPinned) s.unpin else s.pin, icon = Icons.Rounded.PushPin, style = PillStyle.Soft,
                onClick = { onPin(); close() }, modifier = Modifier.weight(1f)
            )
            PillButton(
                if (idea.isCompleted) s.markUndone else s.markDone,
                icon = if (idea.isCompleted) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check,
                onClick = { onToggle(); close() }, modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        PillButton(
            s.delete, icon = Icons.Rounded.DeleteOutline, style = PillStyle.Outline,
            onClick = { onDelete(); close() }, modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Goals                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun GoalSheet(
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Int, Long?) -> Unit
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(0) }
    var subjectId by remember { mutableStateOf<Long?>(null) }

    AppSheet(title = s.newGoal, onDismiss = onDismiss) { close ->
        Field(title, { title = it }, s.titleField, textStyle = T.type.title)
        Spacer(Modifier.height(24.dp))
        FieldLabel(s.timeGoalOptional)
        Stepper(
            value = if (minutes == 0) "—" else formatMinutes(minutes, s),
            onMinus = { minutes = (minutes - 30).coerceAtLeast(0) },
            onPlus = { minutes += 30 },
            modifier = Modifier.fillMaxWidth()
        )
        if (minutes > 0 && subjects.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(s.anySubject, selected = subjectId == null, onClick = { subjectId = null })
                subjects.forEach { sub ->
                    Chip(sub.name, selected = subjectId == sub.id, onClick = { subjectId = sub.id }, leading = Color(sub.colorHex))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        PillButton(
            s.save,
            onClick = { onSave(title, minutes, if (minutes > 0) subjectId else null); close() },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
