package com.timeup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.Dot
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.ProgressLine
import com.timeup.app.ui.components.Ring
import com.timeup.app.ui.components.RoundIconButton
import com.timeup.app.ui.components.SectionHeader
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.theme.T
import com.timeup.app.viewmodel.DayOutcome
import com.timeup.app.viewmodel.OutcomeStatus
import com.timeup.app.viewmodel.SubjectWeek
import com.timeup.app.viewmodel.UiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    ui: UiState,
    onOpenLog: (subjectId: Long?) -> Unit,
    onStartTimer: (SubjectEntity) -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (SubjectEntity) -> Unit,
    onOpenEvent: (EventActivityEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val dateLabel = ui.today
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM", s.locale))
        .replaceFirstChar { it.uppercase(s.locale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean header
        item {
            Column(Modifier.fillMaxWidth()) {
                Text(dateLabel, style = T.type.label, color = c.inkSoft)
                Spacer(Modifier.height(2.dp))
                Text(s.navToday, style = T.type.headline, color = c.ink)
            }
        }

        // Daily & Weekly Hero Tile
        item {
            TodayHeroTile(
                todayMinutes = ui.todayMinutes,
                dailyTarget = ui.dailyTarget,
                weekMinutes = ui.weekMinutes,
                weeklyTarget = ui.weeklyTarget,
                monthMinutes = ui.monthMinutes,
                monthlyTarget = ui.monthlyTarget,
                weekDayOutcomes = ui.weekDayOutcomes,
                weekDailySuccesses = ui.weekDailySuccesses,
                weekDailyFailures = ui.weekDailyFailures,
                hasSubjects = ui.subjects.isNotEmpty(),
                onLogTime = { onOpenLog(null) }
            )
        }

        // Subjects weekly progress
        item {
            SectionHeader(
                text = s.thisWeek,
                action = "+ ${s.addSubject}",
                onAction = onAddSubject
            )
        }

        if (ui.subjects.isEmpty()) {
            item {
                Tile {
                    Text(s.noSubjectsTitle, style = T.type.title, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(s.noSubjectsBody, style = T.type.body, color = c.inkSoft)
                    Spacer(Modifier.height(18.dp))
                    PillButton(
                        text = s.addSubject,
                        icon = Icons.Rounded.Add,
                        onClick = onAddSubject
                    )
                }
            }
        } else {
            items(ui.subjects, key = { it.subject.id }) { item ->
                SubjectWeekTile(
                    item = item,
                    onTap = { onEditSubject(item.subject) },
                    onLog = { onOpenLog(item.subject.id) },
                    onStart = { onStartTimer(item.subject) }
                )
            }
        }

        // Upcoming events (if any)
        if (ui.upcoming.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(text = s.upcoming)
            }
            items(ui.upcoming, key = { "up_${it.id}" }) { ev ->
                val date = LocalDate.ofEpochDay(ev.dateEpochDay)
                val dayStr = date.format(DateTimeFormatter.ofPattern("d MMM", s.locale))
                Tile(
                    padding = 18.dp,
                    onClick = { onOpenEvent(ev) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(c.activeBlue, 9.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                eventTypeLabel(ev.type, s),
                                style = T.type.caption,
                                color = c.activeBlue
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(ev.title, style = T.type.title, color = c.ink)
                            if (ev.location.isNotBlank() || ev.timeRange.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    listOf(ev.timeRange, ev.location).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = T.type.caption,
                                    color = c.muted
                                )
                            }
                        }
                        Text(dayStr, style = T.type.bodyStrong, color = c.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHeroTile(
    todayMinutes: Int,
    dailyTarget: Int,
    weekMinutes: Int,
    weeklyTarget: Int,
    monthMinutes: Int,
    monthlyTarget: Int,
    weekDayOutcomes: List<DayOutcome>,
    weekDailySuccesses: Int,
    weekDailyFailures: Int,
    hasSubjects: Boolean,
    onLogTime: () -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val dayFraction = if (dailyTarget > 0) (todayMinutes.toFloat() / dailyTarget).coerceIn(0f, 1f) else 0f
    val dayDone = dailyTarget > 0 && todayMinutes >= dailyTarget
    val dayRemaining = (dailyTarget - todayMinutes).coerceAtLeast(0)
    // Blue while in progress, Green when completed
    val statusColor = if (dayDone) c.success else c.activeBlue

    Tile(padding = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${s.day} · ${s.goal} ${formatMinutes(dailyTarget, s)}",
                    style = T.type.label,
                    color = c.inkSoft
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatMinutes(todayMinutes, s),
                    style = T.type.display,
                    color = c.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (dayDone) "✓ ${s.done}" else "${s.inProgressLabel} · ${formatMinutes(dayRemaining, s)} ${s.left}",
                    style = T.type.label,
                    color = statusColor
                )
            }

            Ring(
                fraction = dayFraction.coerceAtLeast(if (dayDone) 1f else 0.06f),
                modifier = Modifier.size(88.dp),
                color = statusColor,
                track = c.surfaceAlt,
                stroke = 9.dp
            ) {
                if (dayDone) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = c.success,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Text(
                        text = "${(dayFraction * 100).toInt()}%",
                        style = T.type.bodyStrong,
                        color = c.activeBlue
                    )
                }
            }
        }

        // 7-day weekly frequency strip (Green = met daily target, Red = past day failed, Blue = today in progress)
        if (weekDayOutcomes.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceAlt)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.week} · ${s.dailyGoalSuccessRate}",
                        style = T.type.caption,
                        color = c.inkSoft
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "✓ $weekDailySuccesses ${s.successesWord}",
                            style = T.type.caption,
                            color = c.success
                        )
                        Text(
                            text = "✗ $weekDailyFailures ${s.failuresWord}",
                            style = T.type.caption,
                            color = if (weekDailyFailures > 0) c.danger else c.muted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDayOutcomes.forEach { dayOut ->
                        val bg = when (dayOut.status) {
                            OutcomeStatus.SUCCESS -> c.success
                            OutcomeStatus.FAILED -> c.danger
                            OutcomeStatus.IN_PROGRESS -> c.activeBlue
                            OutcomeStatus.FUTURE -> Color.Transparent
                        }
                        val fg = when (dayOut.status) {
                            OutcomeStatus.FUTURE -> c.muted
                            else -> Color.White
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (dayOut.status == OutcomeStatus.FUTURE) {
                                            Modifier.border(1.dp, c.line, CircleShape)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (dayOut.status) {
                                    OutcomeStatus.SUCCESS -> Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    OutcomeStatus.FAILED -> Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    else -> Text(
                                        text = dayOut.label,
                                        style = T.type.caption,
                                        color = fg
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = dayOut.label,
                                style = T.type.caption,
                                color = when (dayOut.status) {
                                    OutcomeStatus.SUCCESS -> c.success
                                    OutcomeStatus.FAILED -> c.danger
                                    OutcomeStatus.IN_PROGRESS -> c.activeBlue
                                    OutcomeStatus.FUTURE -> c.muted
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Compact Week & Month summary bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MiniHorizonStat(
                label = s.week,
                current = weekMinutes,
                target = weeklyTarget,
                modifier = Modifier.weight(1f)
            )
            MiniHorizonStat(
                label = s.month,
                current = monthMinutes,
                target = monthlyTarget,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasSubjects) {
            Spacer(Modifier.height(18.dp))
            PillButton(
                text = "+ ${s.manualEntryBtn}",
                onClick = onLogTime,
                style = PillStyle.Ink,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
}

@Composable
private fun MiniHorizonStat(
    label: String,
    current: Int,
    target: Int,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val done = target > 0 && current >= target
    val frac = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
    val barColor = if (done) c.success else c.activeBlue

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = T.type.caption, color = c.inkSoft)
            Text(
                text = "${formatMinutes(current, s)} / ${formatMinutes(target, s)}",
                style = T.type.caption,
                color = barColor
            )
        }
        Spacer(Modifier.height(6.dp))
        ProgressLine(
            fraction = frac.coerceAtLeast(if (done) 1f else 0.06f),
            color = barColor,
            track = c.surfaceAlt,
            height = 5.dp
        )
    }
}

@Composable
fun SubjectWeekTile(
    item: SubjectWeek,
    onTap: () -> Unit,
    onLog: () -> Unit,
    onStart: () -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors

    // Status-driven color: Green when completed, Blue while in progress (current week has not ended yet!)
    val statusColor = if (item.done) c.success else c.activeBlue

    Tile(onClick = onTap, padding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.done) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(c.success),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = c.bg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                Dot(statusColor, 10.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.subject.name,
                    style = T.type.title,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val statusText = if (item.done) {
                    "${formatMinutes(item.weekMinutes, s)} / ${formatMinutes(item.target, s)} · ${s.done}"
                } else {
                    "${formatMinutes(item.weekMinutes, s)} / ${formatMinutes(item.target, s)} · ${s.inProgressLabel} (${formatMinutes(item.remaining, s)} ${s.left})"
                }
                Text(
                    statusText,
                    style = T.type.caption,
                    color = statusColor
                )
                if (item.totalSuccessWeeks > 0 || item.totalFailedWeeks > 0) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "✓ ${item.totalSuccessWeeks} ${s.successesWord}",
                            style = T.type.caption,
                            color = c.success
                        )
                        Text(
                            text = "✗ ${item.totalFailedWeeks} ${s.failuresWord}",
                            style = T.type.caption,
                            color = if (item.totalFailedWeeks > 0) c.danger else c.muted
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            RoundIconButton(
                icon = Icons.Rounded.Add,
                onClick = onLog,
                style = PillStyle.Soft,
                size = 38.dp,
                iconSize = 18.dp,
                contentDescription = s.addTime
            )
            Spacer(Modifier.width(6.dp))
            RoundIconButton(
                icon = Icons.Rounded.PlayArrow,
                onClick = onStart,
                style = PillStyle.Ink,
                size = 38.dp,
                iconSize = 18.dp,
                contentDescription = s.startTimerBtn
            )
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(
            fraction = if (item.done) 1f else item.fraction.coerceAtLeast(0.06f),
            color = statusColor,
            track = c.surfaceAlt,
            height = 6.dp
        )
    }
}
