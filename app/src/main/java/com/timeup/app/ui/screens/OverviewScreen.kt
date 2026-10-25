package com.timeup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.timeup.app.data.PeriodGoalEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.theme.EmeraldSuccess
import com.timeup.app.viewmodel.SubjectProgress
import com.timeup.app.viewmodel.TimeUpUiState
import com.timeup.app.viewmodel.TimeUpViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
fun OverviewScreen(
    uiState: TimeUpUiState,
    onSelectHorizon: (TimeHorizon) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onQuickLogStudy: (subjectId: Long, minutes: Int) -> Unit,
    onOpenCustomLog: (subjectId: Long?) -> Unit,
    onUpdateGeneralTargets: (daily: Int, weekly: Int, monthly: Int) -> Unit,
    onAddPeriodGoal: (title: String, horizon: TimeHorizon, targetMin: Int, subjectId: Long?) -> Unit,
    onTogglePeriodGoal: (PeriodGoalEntity) -> Unit,
    onDeletePeriodGoal: (PeriodGoalEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var showEditTargetsDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    if (showEditTargetsDialog) {
        EditGeneralTargetsDialog(
            currentDailyMinutes = uiState.dailyGeneralTargetMinutes,
            currentWeeklyMinutes = uiState.weeklyGeneralTargetMinutes,
            currentMonthlyMinutes = uiState.monthlyGeneralTargetMinutes,
            onDismiss = { showEditTargetsDialog = false },
            onSave = onUpdateGeneralTargets
        )
    }

    if (showAddGoalDialog) {
        AddPeriodGoalDialog(
            initialHorizon = uiState.selectedHorizon,
            subjects = uiState.subjectProgressList.map { it.subject },
            onDismiss = { showAddGoalDialog = false },
            onAdd = onAddPeriodGoal
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Horizon Selector (Day / Week / Month / Year) & Date Navigator
        item {
            HorizonAndDateBar(
                selectedHorizon = uiState.selectedHorizon,
                selectedDate = uiState.selectedDate,
                onSelectHorizon = onSelectHorizon,
                onShiftPeriod = onShiftPeriod,
                onJumpToToday = onJumpToToday
            )
        }

        // 2. Auto-Sync Explanation & Global Study Targets Card
        item {
            GlobalStudyTargetsCard(
                uiState = uiState,
                onEditTargets = { showEditTargetsDialog = true }
            )
        }

        // 3. Weekly Goals per Subject (Auto-Ticking simultaneously with Daily Goal!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.weeklySubjectGoalsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onOpenCustomLog(null) }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.logStudyTime)
                }
            }
        }

        items(uiState.subjectProgressList, key = { it.subject.id }) { item ->
            SubjectAutoSyncCard(
                progress = item,
                onQuickLog = { mins -> onQuickLogStudy(item.subject.id, mins) },
                onCustomLog = { onOpenCustomLog(item.subject.id) }
            )
        }

        // 4. Custom Period Goals & Tasks (for selected Day / Week / Month / Year)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val periodLabel = TimeUpViewModel.getPeriodKey(uiState.selectedDate, uiState.selectedHorizon)
                Column {
                    Text(
                        text = strings.customPeriodGoalsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showAddGoalDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addGoal)
                }
            }
        }

        if (uiState.goalsForSelectedPeriod.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Δεν υπάρχουν επιπλέον στόχοι για αυτή την περίοδο. Πάτησε «+ ${strings.addGoal}».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.goalsForSelectedPeriod, key = { it.goal.id }) { goalStatus ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (goalStatus.effectiveCompleted) {
                            EmeraldSuccess.copy(alpha = 0.10f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = goalStatus.effectiveCompleted,
                            onCheckedChange = { onTogglePeriodGoal(goalStatus.goal) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goalStatus.goal.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (goalStatus.effectiveCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (goalStatus.goal.targetMinutes > 0) {
                                val subSuffix = goalStatus.linkedSubjectName?.let { " ($it)" } ?: ""
                                Text(
                                    text = "${formatMinutes(goalStatus.currentMinutes, strings)} / ${formatMinutes(goalStatus.goal.targetMinutes, strings)}$subSuffix",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (goalStatus.isAutoCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onDeletePeriodGoal(goalStatus.goal) }) {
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

        // 5. Events & Activities falling in the selected period
        if (uiState.eventsForSelectedPeriod.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.eventsHeaderTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(uiState.eventsForSelectedPeriod, key = { "ev_${it.id}" }) { ev ->
                val evDate = LocalDate.ofEpochDay(ev.dateEpochDay)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "$evDate • ${ev.timeRange}" + if (ev.location.isNotBlank()) " • ${ev.location}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizonAndDateBar(
    selectedHorizon: TimeHorizon,
    selectedDate: LocalDate,
    onSelectHorizon: (TimeHorizon) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onJumpToToday: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TimeHorizon.entries.forEach { horizon ->
                    val label = when (horizon) {
                        TimeHorizon.DAY -> strings.horizonDay
                        TimeHorizon.WEEK -> strings.horizonWeek
                        TimeHorizon.MONTH -> strings.horizonMonth
                        TimeHorizon.YEAR -> strings.horizonYear
                    }
                    FilterChip(
                        selected = selectedHorizon == horizon,
                        onClick = { onSelectHorizon(horizon) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val formattedPeriod = remember(selectedDate, selectedHorizon) {
                when (selectedHorizon) {
                    TimeHorizon.DAY -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy"))
                    TimeHorizon.WEEK -> {
                        val mon = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                        val sun = selectedDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                        val fmt = DateTimeFormatter.ofPattern("dd MMM")
                        "${mon.format(fmt)} - ${sun.format(fmt)} (${selectedDate.year})"
                    }
                    TimeHorizon.MONTH -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                    TimeHorizon.YEAR -> selectedDate.year.toString()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onShiftPeriod(-1L) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedPeriod,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedDate != LocalDate.now()) {
                        TextButton(
                            onClick = onJumpToToday,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(strings.today, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                IconButton(onClick = { onShiftPeriod(1L) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
private fun GlobalStudyTargetsCard(
    uiState: TimeUpUiState,
    onEditTargets: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dailyFraction = (uiState.studiedSelectedDayMinutes.toFloat() / uiState.dailyGeneralTargetMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val weeklyFraction = (uiState.studiedSelectedWeekMinutes.toFloat() / uiState.weeklyGeneralTargetMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val monthlyFraction = (uiState.studiedSelectedMonthMinutes.toFloat() / uiState.monthlyGeneralTargetMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.autoSyncBannerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                AssistChip(
                    onClick = onEditTargets,
                    label = { Text(strings.editTargets) },
                    leadingIcon = {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
            }

            Text(
                text = strings.autoSyncBannerDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )

            // 1. Daily General Goal Row (with auto-tick!)
            GoalProgressRow(
                title = strings.dailyGeneralGoalTitle,
                studiedMinutes = uiState.studiedSelectedDayMinutes,
                targetMinutes = uiState.dailyGeneralTargetMinutes,
                isMet = uiState.isDailyGeneralGoalMet,
                progressFraction = dailyFraction
            )

            // 2. Weekly General Goal Row
            GoalProgressRow(
                title = strings.weeklyGeneralGoalTitle,
                studiedMinutes = uiState.studiedSelectedWeekMinutes,
                targetMinutes = uiState.weeklyGeneralTargetMinutes,
                isMet = uiState.isWeeklyGeneralGoalMet,
                progressFraction = weeklyFraction
            )

            // 3. Monthly General Goal Row
            GoalProgressRow(
                title = strings.monthlyGeneralGoalTitle,
                studiedMinutes = uiState.studiedSelectedMonthMinutes,
                targetMinutes = uiState.monthlyGeneralTargetMinutes,
                isMet = uiState.isMonthlyGeneralGoalMet,
                progressFraction = monthlyFraction
            )
        }
    }
}

@Composable
private fun GoalProgressRow(
    title: String,
    studiedMinutes: Int,
    targetMinutes: Int,
    isMet: Boolean,
    progressFraction: Float
) {
    val strings = LocalAppStrings.current
    val remaining = (targetMinutes - studiedMinutes).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isMet) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isMet) EmeraldSuccess else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isMet) TextDecoration.LineThrough else TextDecoration.None
                    )
                }

                Text(
                    text = "${formatMinutes(studiedMinutes, strings)} / ${formatMinutes(targetMinutes, strings)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isMet) EmeraldSuccess else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (isMet) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (isMet) {
                    "✅ ${strings.goalCompleted}"
                } else {
                    "${strings.remainingTime}: ${formatMinutes(remaining, strings)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isMet) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubjectAutoSyncCard(
    progress: SubjectProgress,
    onQuickLog: (Int) -> Unit,
    onCustomLog: () -> Unit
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
                    Icon(
                        imageVector = if (progress.isWeeklyGoalMet) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (progress.isWeeklyGoalMet) EmeraldSuccess else subjectColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = progress.subject.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (progress.isWeeklyGoalMet) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = "${strings.studiedToday}: ${formatMinutes(progress.studiedOnDayMinutes, strings)} • ${strings.studiedThisWeek}: ${formatMinutes(progress.studiedInWeekMinutes, strings)} / ${formatMinutes(progress.subject.weeklyTargetMinutes, strings)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (progress.isWeeklyGoalMet) EmeraldSuccess.copy(alpha = 0.15f) else subjectColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (progress.isWeeklyGoalMet) {
                            strings.completedBadge
                        } else {
                            "${strings.remainingTime}: ${formatMinutes(progress.remainingWeekMinutes, strings)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (progress.isWeeklyGoalMet) EmeraldSuccess else subjectColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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

            // Quick Log Row (+30m, +1h, +2h, Custom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.quickLog}:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { onQuickLog(30) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("+30${strings.minutesShort}", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onQuickLog(60) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("+1${strings.hoursShort}", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = { onQuickLog(120) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = subjectColor.copy(alpha = 0.18f),
                        contentColor = subjectColor
                    )
                ) {
                    Text("+2${strings.hoursShort}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onCustomLog,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("+ ...", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
