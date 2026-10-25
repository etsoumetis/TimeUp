@file:OptIn(ExperimentalLayoutApi::class)

package com.timeup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.IdeaEntity
import com.timeup.app.data.PeriodGoalEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.CheckCircle
import com.timeup.app.ui.components.Chip
import com.timeup.app.ui.components.EmptyNote
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.RoundIconButton
import com.timeup.app.ui.components.Segmented
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.theme.T
import com.timeup.app.viewmodel.TimeUpViewModel
import com.timeup.app.viewmodel.UiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PlanScreen(
    ui: UiState,
    onSelectGoalHorizon: (TimeHorizon) -> Unit,
    onShiftGoalPeriod: (Long) -> Unit,
    onOpenNewGoal: () -> Unit,
    onToggleGoal: (PeriodGoalEntity) -> Unit,
    onDeleteGoal: (PeriodGoalEntity) -> Unit,
    onOpenNewIdea: (TimeHorizon) -> Unit,
    onSelectIdea: (IdeaEntity) -> Unit,
    onToggleIdeaDone: (IdeaEntity) -> Unit,
    onOpenNewEvent: () -> Unit,
    onSelectEvent: (EventActivityEntity) -> Unit,
    onToggleEventDone: (EventActivityEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val todayE = ui.today.toEpochDay()

    var section by rememberSaveable { mutableIntStateOf(0) } // 0 = Goals, 1 = Ideas, 2 = Events
    var ideaFilter by remember { mutableStateOf<TimeHorizon?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Add button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.navPlan, style = T.type.headline, color = c.ink, modifier = Modifier.weight(1f))
                PillButton(
                    text = "+ " + when (section) {
                        0 -> s.newGoal
                        1 -> s.newIdea
                        else -> s.newEvent
                    },
                    onClick = {
                        when (section) {
                            0 -> onOpenNewGoal()
                            1 -> onOpenNewIdea(ideaFilter ?: TimeHorizon.MONTH)
                            else -> onOpenNewEvent()
                        }
                    },
                    style = PillStyle.Ink,
                    height = 42.dp
                )
            }
            Spacer(Modifier.height(14.dp))
            Segmented(
                options = listOf(s.goals, s.ideas, s.events),
                selected = section,
                onSelect = { section = it }
            )
        }

        when (section) {
            /* ---------------------------------------------------------- */
            /*  0. GOALS (Day / Week / Month / Year)                      */
            /* ---------------------------------------------------------- */
            0 -> {
                val goalSucc = ui.goals.count { it.done }
                val goalFail = ui.goals.count { it.failed }
                val goalProg = ui.goals.count { !it.done && !it.failed }

                item {
                    Tile(padding = 18.dp) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimeHorizon.entries.forEach { h ->
                                Chip(
                                    text = horizonLabel(h.name, s),
                                    selected = ui.goalHorizon == h,
                                    onClick = { onSelectGoalHorizon(h) }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoundIconButton(
                                icon = Icons.Rounded.ChevronLeft,
                                onClick = { onShiftGoalPeriod(-1L) },
                                style = PillStyle.Soft,
                                size = 36.dp
                            )
                            Text(
                                text = TimeUpViewModel.periodKey(ui.goalDate, ui.goalHorizon),
                                style = T.type.title,
                                color = c.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            RoundIconButton(
                                icon = Icons.Rounded.ChevronRight,
                                onClick = { onShiftGoalPeriod(1L) },
                                style = PillStyle.Soft,
                                size = 36.dp
                            )
                        }
                        if (ui.goals.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✓ $goalSucc ${s.successesWord}", style = T.type.caption, color = c.success)
                                Spacer(Modifier.width(12.dp))
                                Text("• $goalProg ${s.inProgressLabel}", style = T.type.caption, color = c.activeBlue)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "✗ $goalFail ${s.failuresWord}",
                                    style = T.type.caption,
                                    color = if (goalFail > 0) c.danger else c.muted
                                )
                            }
                        }
                    }
                }

                if (ui.goals.isEmpty()) {
                    item { EmptyNote(s.noGoals) }
                } else {
                    items(ui.goals, key = { "goal_${it.goal.id}" }) { g ->
                        val statusColor = when {
                            g.done -> c.success
                            g.failed -> c.danger
                            else -> c.activeBlue
                        }
                        val statusLabel = when {
                            g.done -> s.done
                            g.failed -> s.failedLabel
                            else -> s.inProgressLabel
                        }
                        Tile(padding = 18.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CheckCircle(
                                    checked = g.done,
                                    onToggle = { onToggleGoal(g.goal) },
                                    color = statusColor
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = g.goal.title,
                                        style = T.type.title,
                                        color = if (g.done) c.muted else c.ink,
                                        textDecoration = if (g.done) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    val subTag = g.subjectName?.let { " · $it" } ?: ""
                                    val timePart = if (g.goal.targetMinutes > 0) {
                                        "${formatMinutes(g.currentMinutes, s)} / ${formatMinutes(g.goal.targetMinutes, s)}$subTag · "
                                    } else ""
                                    Text(
                                        text = "$timePart$statusLabel",
                                        style = T.type.caption,
                                        color = statusColor
                                    )
                                }
                                RoundIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    onClick = { onDeleteGoal(g.goal) },
                                    style = PillStyle.Outline,
                                    size = 34.dp,
                                    iconSize = 17.dp
                                )
                            }
                        }
                    }
                }
            }

            /* ---------------------------------------------------------- */
            /*  1. IDEAS (Organized by Day / Week / Month / Year)         */
            /* ---------------------------------------------------------- */
            1 -> {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Chip(
                            text = s.all,
                            selected = ideaFilter == null,
                            onClick = { ideaFilter = null }
                        )
                        TimeHorizon.entries.forEach { h ->
                            Chip(
                                text = horizonLabel(h.name, s),
                                selected = ideaFilter == h,
                                onClick = { ideaFilter = h }
                            )
                        }
                    }
                }

                val filteredIdeas = if (ideaFilter == null) {
                    ui.ideas
                } else {
                    ui.ideas.filter { it.horizon == ideaFilter?.name }
                }

                if (filteredIdeas.isEmpty()) {
                    item { EmptyNote(s.noIdeas) }
                } else {
                    items(filteredIdeas, key = { "idea_${it.id}" }) { idea ->
                        Tile(
                            padding = 18.dp,
                            onClick = { onSelectIdea(idea) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CheckCircle(
                                    checked = idea.isCompleted,
                                    onToggle = { onToggleIdeaDone(idea) },
                                    color = if (idea.isCompleted) c.success else c.activeBlue
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = listOf(horizonLabel(idea.horizon, s), idea.periodKey, idea.category)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · ")
                                                .uppercase(s.locale),
                                            style = T.type.overline,
                                            color = if (idea.isPinned) c.activeBlue else c.muted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (idea.isPinned) {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = null,
                                                tint = c.activeBlue,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = idea.title,
                                        style = T.type.title,
                                        color = if (idea.isCompleted) c.muted else c.ink,
                                        textDecoration = if (idea.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (idea.description.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = idea.description,
                                            style = T.type.body,
                                            color = c.inkSoft,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            /* ---------------------------------------------------------- */
            /*  2. EVENTS & DEADLINES (With Reminders & Google Calendar)  */
            /* ---------------------------------------------------------- */
            else -> {
                val evSucc = ui.events.count { it.isCompleted }
                val evFail = ui.events.count { !it.isCompleted && it.dateEpochDay < todayE }
                val evProg = ui.events.count { !it.isCompleted && it.dateEpochDay >= todayE }

                if (ui.events.isNotEmpty()) {
                    item {
                        Tile(padding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✓ $evSucc ${s.successesWord}", style = T.type.caption, color = c.success)
                                Text("• $evProg ${s.inProgressLabel}", style = T.type.caption, color = c.activeBlue)
                                Text(
                                    "✗ $evFail ${s.failuresWord}",
                                    style = T.type.caption,
                                    color = if (evFail > 0) c.danger else c.muted
                                )
                            }
                        }
                    }
                }

                if (ui.events.isEmpty()) {
                    item { EmptyNote(s.noEvents) }
                } else {
                    items(ui.events, key = { "ev_${it.id}" }) { ev ->
                        val date = LocalDate.ofEpochDay(ev.dateEpochDay)
                        val dateFmt = date.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", s.locale))
                        val isFailed = !ev.isCompleted && ev.dateEpochDay < todayE
                        val statusColor = when {
                            ev.isCompleted -> c.success
                            isFailed -> c.danger
                            else -> c.activeBlue
                        }
                        val statusWord = when {
                            ev.isCompleted -> s.done
                            isFailed -> s.failedLabel
                            else -> s.inProgressLabel
                        }
                        Tile(
                            padding = 18.dp,
                            onClick = { onSelectEvent(ev) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CheckCircle(
                                    checked = ev.isCompleted,
                                    onToggle = { onToggleEventDone(ev) },
                                    color = statusColor
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${eventTypeLabel(ev.type, s).uppercase(s.locale)} · $dateFmt · $statusWord",
                                            style = T.type.overline,
                                            color = statusColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (ev.reminderOffsetMinutes >= 0 && !ev.isCompleted) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = null,
                                                tint = statusColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = ev.title,
                                        style = T.type.title,
                                        color = if (ev.isCompleted) c.muted else c.ink,
                                        textDecoration = if (ev.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    val meta = listOf(ev.timeRange, ev.location).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(meta, style = T.type.caption, color = c.inkSoft)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
