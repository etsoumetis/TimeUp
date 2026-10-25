package com.timeup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.timeup.app.data.StudyLogEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.theme.AmberWarning
import com.timeup.app.ui.theme.EmeraldSuccess
import com.timeup.app.viewmodel.SubjectProgress
import com.timeup.app.viewmodel.TimeUpUiState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SubjectsScreen(
    uiState: TimeUpUiState,
    onAddSubject: (name: String, weeklyTargetMinutes: Int, colorHex: Long) -> Unit,
    onDeleteSubject: (SubjectEntity) -> Unit,
    onOpenLogDialog: (subjectId: Long?) -> Unit,
    onDeleteLog: (StudyLogEntity) -> Unit,
    onSelectTimerSubject: (Long) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveTimerSession: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showAddSubjectDialog by remember { mutableStateOf(false) }

    if (showAddSubjectDialog) {
        AddSubjectDialog(
            onDismiss = { showAddSubjectDialog = false },
            onAdd = onAddSubject
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Total Study Summary Banner
        item {
            StudySummaryCard(uiState = uiState)
        }

        // 2. Live Study Timer Card
        item {
            LiveStudyTimerCard(
                uiState = uiState,
                onSelectSubject = onSelectTimerSubject,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onSaveSession = onSaveTimerSession
            )
        }

        // 3. Subjects Header & Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tabSubjects,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onOpenLogDialog(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.logStudyTime, style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { showAddSubjectDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addSubject, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 4. Detailed Subject Cards with Remaining Hours & 7-Day Breakdown
        items(uiState.subjectProgressList, key = { "sub_${it.subject.id}" }) { progress ->
            DetailedSubjectCard(
                progress = progress,
                selectedDate = uiState.selectedDate,
                onLogClick = { onOpenLogDialog(progress.subject.id) },
                onDeleteSubject = { onDeleteSubject(progress.subject) }
            )
        }

        // 5. Detailed Study History for Selected Week
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.dailyHistoryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.logsForSelectedWeek.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = strings.noStudyLogsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.logsForSelectedWeek, key = { "log_${it.log.id}" }) { item ->
                val logDate = LocalDate.ofEpochDay(item.log.dateEpochDay)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(item.subjectColorHex))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(item.subjectName, fontWeight = FontWeight.Bold)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(item.subjectColorHex).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "+${formatMinutes(item.log.durationMinutes, strings)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(item.subjectColorHex),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "$logDate" + if (item.log.note.isNotBlank()) " • ${item.log.note}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLog(item.log) }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudySummaryCard(uiState: TimeUpUiState) {
    val strings = LocalAppStrings.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.totalStudySummary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill(
                    label = strings.studiedToday,
                    value = formatMinutes(uiState.studiedSelectedDayMinutes, strings),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = strings.studiedThisWeek,
                    value = formatMinutes(uiState.studiedSelectedWeekMinutes, strings),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = strings.studiedThisMonth,
                    value = formatMinutes(uiState.studiedSelectedMonthMinutes, strings),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = strings.studiedTotal,
                    value = formatMinutes(uiState.studiedAllTimeMinutes, strings),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.remainingForWeek,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (uiState.totalRemainingSubjectWeekMinutes == 0) {
                            "0${strings.minutesShort} ✅"
                        } else {
                            formatMinutes(uiState.totalRemainingSubjectWeekMinutes, strings)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.totalRemainingSubjectWeekMinutes == 0) EmeraldSuccess else AmberWarning
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStudyTimerCard(
    uiState: TimeUpUiState,
    onSelectSubject: (Long) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveSession: () -> Unit
) {
    val strings = LocalAppStrings.current
    val hrs = uiState.timerElapsedSeconds / 3600
    val mins = (uiState.timerElapsedSeconds % 3600) / 60
    val secs = uiState.timerElapsedSeconds % 60
    val formattedClock = "%02d:%02d:%02d".format(hrs, mins, secs)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.liveTimerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (uiState.subjectProgressList.isNotEmpty()) {
                Text(
                    text = strings.timerSelectSubject,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.subjectProgressList.forEach { sp ->
                        FilterChip(
                            selected = uiState.timerSelectedSubjectId == sp.subject.id,
                            onClick = { onSelectSubject(sp.subject.id) },
                            label = { Text(sp.subject.name) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formattedClock,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.timerRunning) EmeraldSuccess else MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = onToggleTimer) {
                        Icon(
                            imageVector = if (uiState.timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (uiState.timerRunning) strings.pauseTimer else strings.startTimer)
                    }

                    if (uiState.timerElapsedSeconds > 0) {
                        FilledTonalButton(onClick = onSaveSession) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onResetTimer) {
                            Icon(Icons.Default.Refresh, contentDescription = strings.resetTimer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedSubjectCard(
    progress: SubjectProgress,
    selectedDate: LocalDate,
    onLogClick: () -> Unit,
    onDeleteSubject: () -> Unit
) {
    val strings = LocalAppStrings.current
    val subjectColor = Color(progress.subject.colorHex)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(subjectColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = progress.subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (progress.isWeeklyGoalMet) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = onDeleteSubject, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.weeklyTargetLabel}: ${formatMinutes(progress.studiedInWeekMinutes, strings)} / ${formatMinutes(progress.subject.weeklyTargetMinutes, strings)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (progress.isWeeklyGoalMet) {
                        strings.completedBadge
                    } else {
                        "${strings.remainingTime}: ${formatMinutes(progress.remainingWeekMinutes, strings)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (progress.isWeeklyGoalMet) EmeraldSuccess else subjectColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progress.weekProgressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (progress.isWeeklyGoalMet) EmeraldSuccess else subjectColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 7-Day Breakdown for the selected week (Mon..Sun) so user never forgets what they studied each day
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                progress.dailyBreakdown.forEach { (dayDate, dayMin) ->
                    val isSelectedDay = dayDate == selectedDate
                    val dayShort = dayDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            dayMin > 0 -> subjectColor.copy(alpha = 0.16f)
                            isSelectedDay -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelectedDay) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (dayMin > 0) formatMinutes(dayMin, strings) else "-",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (dayMin > 0) subjectColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.studiedThisMonth}: ${formatMinutes(progress.studiedInMonthMinutes, strings)} • ${strings.studiedTotal}: ${formatMinutes(progress.studiedTotalMinutes, strings)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onLogClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.logStudyTime, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
