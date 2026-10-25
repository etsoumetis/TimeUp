package com.timeup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.timeup.app.data.EventType
import com.timeup.app.data.SubjectEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.ui.theme.SubjectColorPalette
import java.time.LocalDate

@Composable
fun EditGeneralTargetsDialog(
    currentDailyMinutes: Int,
    currentWeeklyMinutes: Int,
    currentMonthlyMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (dailyMin: Int, weeklyMin: Int, monthlyMin: Int) -> Unit
) {
    val strings = LocalAppStrings.current
    var dailyHours by remember { mutableStateOf((currentDailyMinutes / 60).toString()) }
    var dailyMins by remember { mutableStateOf((currentDailyMinutes % 60).toString()) }
    var weeklyHours by remember { mutableStateOf((currentWeeklyMinutes / 60).toString()) }
    var monthlyHours by remember { mutableStateOf((currentMonthlyMinutes / 60).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editTargets, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.dailyGeneralGoalTitle, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyHours,
                        onValueChange = { dailyHours = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetHoursLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dailyMins,
                        onValueChange = { dailyMins = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Text(strings.weeklyGeneralGoalTitle, style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = weeklyHours,
                    onValueChange = { weeklyHours = it.filter { c -> c.isDigit() } },
                    label = { Text(strings.targetHoursLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(strings.monthlyGeneralGoalTitle, style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = monthlyHours,
                    onValueChange = { monthlyHours = it.filter { c -> c.isDigit() } },
                    label = { Text(strings.targetHoursLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val dMin = (dailyHours.toIntOrNull() ?: 0) * 60 + (dailyMins.toIntOrNull() ?: 0)
                val wMin = (weeklyHours.toIntOrNull() ?: 14) * 60
                val mMin = (monthlyHours.toIntOrNull() ?: 60) * 60
                onSave(dMin.coerceAtLeast(15), wMin.coerceAtLeast(30), mMin.coerceAtLeast(60))
                onDismiss()
            }) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSubjectDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, weeklyTargetMinutes: Int, colorHex: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var targetHours by remember { mutableStateOf("2") }
    var targetMins by remember { mutableStateOf("0") }
    var selectedColor by remember { mutableLongStateOf(SubjectColorPalette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addSubject, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.subjectNameLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(strings.weeklyTargetLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetHours,
                        onValueChange = { targetHours = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetHoursLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetMins,
                        onValueChange = { targetMins = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectColorPalette.forEach { colorHex ->
                        val isSelected = selectedColor == colorHex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorHex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalMin = (targetHours.toIntOrNull() ?: 0) * 60 + (targetMins.toIntOrNull() ?: 0)
                    if (name.isNotBlank() && totalMin > 0) {
                        onAdd(name, totalMin, selectedColor)
                        onDismiss()
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogStudyDialog(
    subjects: List<SubjectEntity>,
    initialSubjectId: Long? = null,
    onDismiss: () -> Unit,
    onLog: (subjectId: Long, durationMinutes: Int, note: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedSubjectId by remember {
        mutableLongStateOf(initialSubjectId ?: subjects.firstOrNull()?.id ?: 0L)
    }
    var hours by remember { mutableStateOf("2") }
    var minutes by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.logStudyTime, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = selectedSubjectId == sub.id,
                            onClick = { selectedSubjectId = sub.id },
                            label = { Text(sub.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetHoursLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { minutes = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Quick duration presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30 to "30λ/m", 60 to "1ώ/h", 120 to "2ώ/h", 180 to "3ώ/h").forEach { (mins, label) ->
                        FilterChip(
                            selected = ((hours.toIntOrNull() ?: 0) * 60 + (minutes.toIntOrNull() ?: 0)) == mins,
                            onClick = {
                                hours = (mins / 60).toString()
                                minutes = (mins % 60).toString()
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.noteLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalMin = (hours.toIntOrNull() ?: 0) * 60 + (minutes.toIntOrNull() ?: 0)
                    if (selectedSubjectId != 0L && totalMin > 0) {
                        onLog(selectedSubjectId, totalMin, note)
                        onDismiss()
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPeriodGoalDialog(
    initialHorizon: TimeHorizon,
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onAdd: (title: String, horizon: TimeHorizon, targetMinutes: Int, linkedSubjectId: Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(initialHorizon) }
    var targetHours by remember { mutableStateOf("0") }
    var targetMins by remember { mutableStateOf("0") }
    var linkedSubjectId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addGoal, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.ideaTitleLabel) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(strings.selectHorizonLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeHorizon.entries.forEach { h ->
                        val label = when (h) {
                            TimeHorizon.DAY -> strings.horizonDay
                            TimeHorizon.WEEK -> strings.horizonWeek
                            TimeHorizon.MONTH -> strings.horizonMonth
                            TimeHorizon.YEAR -> strings.horizonYear
                        }
                        FilterChip(
                            selected = horizon == h,
                            onClick = { horizon = h },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Προαιρετικός Στόχος Ώρας (Auto-Tick):",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetHours,
                        onValueChange = { targetHours = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetHoursLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetMins,
                        onValueChange = { targetMins = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.targetMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                if (subjects.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = linkedSubjectId == null,
                            onClick = { linkedSubjectId = null },
                            label = { Text(strings.horizonAll) }
                        )
                        subjects.forEach { s ->
                            FilterChip(
                                selected = linkedSubjectId == s.id,
                                onClick = { linkedSubjectId = s.id },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalMin = (targetHours.toIntOrNull() ?: 0) * 60 + (targetMins.toIntOrNull() ?: 0)
                    if (title.isNotBlank()) {
                        onAdd(title, horizon, totalMin, linkedSubjectId)
                        onDismiss()
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddIdeaDialog(
    initialHorizon: TimeHorizon = TimeHorizon.MONTH,
    onDismiss: () -> Unit,
    onAdd: (title: String, description: String, category: String, horizon: TimeHorizon) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Project") }
    var horizon by remember { mutableStateOf(initialHorizon) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addIdea, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.ideaTitleLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.ideaDescLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(strings.ideaCategoryLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text(strings.selectHorizonLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeHorizon.entries.forEach { h ->
                        val label = when (h) {
                            TimeHorizon.DAY -> strings.horizonDay
                            TimeHorizon.WEEK -> strings.horizonWeek
                            TimeHorizon.MONTH -> strings.horizonMonth
                            TimeHorizon.YEAR -> strings.horizonYear
                        }
                        FilterChip(
                            selected = horizon == h,
                            onClick = { horizon = h },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAdd(title, description, category, horizon)
                        onDismiss()
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEventDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onAdd: (title: String, type: EventType, date: LocalDate, timeRange: String, location: String, notes: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(EventType.CONFERENCE) }
    var dateString by remember { mutableStateOf(initialDate.toString()) }
    var timeRange by remember { mutableStateOf("10:00 - 14:00") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var daysOffset by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addEvent, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventType.entries.forEach { t ->
                        val label = when (t) {
                            EventType.CONFERENCE -> strings.typeConference
                            EventType.EVENT -> strings.typeEvent
                            EventType.ACTIVITY -> strings.typeActivity
                            EventType.DEADLINE -> strings.typeDeadline
                        }
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.eventTitleLabel) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dateString,
                    onValueChange = { dateString = it },
                    label = { Text(strings.eventDateLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to strings.today, 1 to "+1d", 7 to "+1w", 30 to "+1m").forEach { (offset, lbl) ->
                        FilterChip(
                            selected = daysOffset == offset && dateString == initialDate.plusDays(offset.toLong()).toString(),
                            onClick = {
                                daysOffset = offset
                                dateString = initialDate.plusDays(offset.toLong()).toString()
                            },
                            label = { Text(lbl) }
                        )
                    }
                }

                OutlinedTextField(
                    value = timeRange,
                    onValueChange = { timeRange = it },
                    label = { Text(strings.eventTimeLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(strings.eventLocationLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.noteLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val parsedDate = runCatching { LocalDate.parse(dateString.trim()) }
                            .getOrDefault(initialDate)
                        onAdd(title, type, parsedDate, timeRange, location, notes)
                        onDismiss()
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
