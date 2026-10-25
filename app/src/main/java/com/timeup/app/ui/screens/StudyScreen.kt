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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timeup.app.data.StudyLogEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatClock
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.timer.TimerState
import com.timeup.app.ui.components.Dot
import com.timeup.app.ui.components.EmptyNote
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.ProgressLine
import com.timeup.app.ui.components.RoundIconButton
import com.timeup.app.ui.components.SectionHeader
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.theme.T
import com.timeup.app.viewmodel.SubjectWeek
import com.timeup.app.viewmodel.UiState
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun StudyScreen(
    ui: UiState,
    timer: TimerState,
    onStartTimer: (SubjectEntity) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onFinishTimer: () -> Unit,
    onDiscardTimer: () -> Unit,
    onOpenManualLog: (subjectId: Long?) -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (SubjectEntity) -> Unit,
    onDeleteLog: (StudyLogEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer.isRunning, timer.runningSince, timer.accumulatedMs) {
        nowMs = System.currentTimeMillis()
        while (timer.isRunning) {
            delay(500L)
            nowMs = System.currentTimeMillis()
        }
    }

    val elapsedMs = if (timer.isActive) timer.elapsedMs(nowMs) else 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.navStudy,
                    style = T.type.headline,
                    color = c.ink,
                    modifier = Modifier.weight(1f)
                )
                PillButton(
                    text = "+ ${s.newSubject}",
                    onClick = onAddSubject,
                    style = PillStyle.Soft,
                    height = 40.dp
                )
            }
        }

        // Active Stopwatch Card (appears prominently while timing a subject)
        if (timer.isActive) {
            item {
                Tile(padding = 24.dp) {
                    Text(
                        text = if (timer.isRunning) s.running else s.paused,
                        style = T.type.label,
                        color = if (timer.isRunning) c.activeBlue else c.inkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = timer.subjectName,
                        style = T.type.title,
                        color = c.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = formatClock(elapsedMs),
                        style = T.type.display.copy(fontSize = 52.sp, lineHeight = 56.sp),
                        color = c.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundIconButton(
                            icon = Icons.Rounded.Close,
                            onClick = onDiscardTimer,
                            style = PillStyle.Soft,
                            size = 48.dp,
                            contentDescription = s.discard
                        )
                        PillButton(
                            text = if (timer.isRunning) s.pause else s.resume,
                            icon = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            style = PillStyle.Soft,
                            onClick = { if (timer.isRunning) onPauseTimer() else onResumeTimer() },
                            modifier = Modifier.weight(1f),
                            height = 48.dp
                        )
                        PillButton(
                            text = s.finish,
                            icon = Icons.Rounded.Check,
                            style = PillStyle.Ink,
                            onClick = onFinishTimer,
                            modifier = Modifier.weight(1f),
                            height = 48.dp
                        )
                    }
                }
            }
        }

        // Subjects with direct "Χρονομέτρηση" & "Καταχώρηση ωρών" buttons
        if (ui.subjects.isEmpty()) {
            item {
                Tile {
                    Text(s.noSubjectsTitle, style = T.type.title, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(s.noSubjectsBody, style = T.type.body, color = c.inkSoft)
                    Spacer(Modifier.height(18.dp))
                    PillButton(text = s.addSubject, icon = Icons.Rounded.Add, onClick = onAddSubject)
                }
            }
        } else {
            items(ui.subjects, key = { "study_sub_${it.subject.id}" }) { item ->
                StudySubjectCard(
                    item = item,
                    isTimingThis = timer.isActive && timer.subjectId == item.subject.id,
                    onEdit = { onEditSubject(item.subject) },
                    onStartTimer = { onStartTimer(item.subject) },
                    onManualLog = { onOpenManualLog(item.subject.id) }
                )
            }
        }

        // Recent study sessions
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(text = s.sessions)
        }

        if (ui.recentLogs.isEmpty()) {
            item {
                EmptyNote(s.noData)
            }
        } else {
            items(ui.recentLogs, key = { "log_${it.log.id}" }) { item ->
                val dateStr = LocalDate.ofEpochDay(item.log.dateEpochDay)
                    .format(DateTimeFormatter.ofPattern("EEE d MMM", s.locale))
                Tile(padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.subjectName,
                                style = T.type.bodyStrong,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subline = if (item.log.note.isNotBlank()) "$dateStr · ${item.log.note}" else dateStr
                            Text(subline, style = T.type.caption, color = c.inkSoft)
                        }
                        Text(
                            formatMinutes(item.log.durationMinutes, s),
                            style = T.type.title,
                            color = c.ink
                        )
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = { onDeleteLog(item.log) },
                            style = PillStyle.Outline,
                            size = 34.dp,
                            iconSize = 17.dp,
                            contentDescription = s.delete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudySubjectCard(
    item: SubjectWeek,
    isTimingThis: Boolean,
    onEdit: () -> Unit,
    onStartTimer: () -> Unit,
    onManualLog: () -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors
    // Blue while in progress, Green when completed
    val statusColor = if (item.done) c.success else c.activeBlue

    Tile(onClick = onEdit, padding = 18.dp) {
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
            Spacer(Modifier.width(10.dp))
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
        }

        Spacer(Modifier.height(12.dp))

        ProgressLine(
            fraction = if (item.done) 1f else item.fraction.coerceAtLeast(0.06f),
            color = statusColor,
            track = c.surfaceAlt,
            height = 6.dp
        )

        Spacer(Modifier.height(14.dp))

        // Two clean action buttons per subject: Χρονομέτρηση (Stopwatch) & Καταχώρηση ωρών (Manual)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillButton(
                text = if (isTimingThis) s.running else s.startTimerBtn,
                icon = Icons.Rounded.PlayArrow,
                style = PillStyle.Ink,
                onClick = onStartTimer,
                modifier = Modifier.weight(1f),
                height = 42.dp
            )
            PillButton(
                text = "+ ${s.manualEntryBtn}",
                onClick = onManualLog,
                style = PillStyle.Soft,
                modifier = Modifier.weight(1f),
                height = 42.dp
            )
        }
    }
}
