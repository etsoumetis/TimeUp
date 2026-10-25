package com.timeup.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.IdeaEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatClock
import com.timeup.app.i18n.stringsFor
import com.timeup.app.timer.TimerState
import com.timeup.app.ui.components.Dot
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.RoundIconButton
import com.timeup.app.ui.components.squishClick
import com.timeup.app.ui.screens.EventDetailSheet
import com.timeup.app.ui.screens.EventSheet
import com.timeup.app.ui.screens.GoalSheet
import com.timeup.app.ui.screens.IdeaDetailSheet
import com.timeup.app.ui.screens.IdeaSheet
import com.timeup.app.ui.screens.LogTimeSheet
import com.timeup.app.ui.screens.PlanScreen
import com.timeup.app.ui.screens.SettingsScreen
import com.timeup.app.ui.screens.StatsScreen
import com.timeup.app.ui.screens.StudyScreen
import com.timeup.app.ui.screens.SubjectSheet
import com.timeup.app.ui.screens.TodayScreen
import com.timeup.app.ui.theme.T
import com.timeup.app.ui.theme.TimeUpTheme
import com.timeup.app.viewmodel.TimeUpViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: TimeUpViewModel = viewModel()
            val ui by vm.ui.collectAsStateWithLifecycle()
            TimeUpTheme(themeMode = ui.themeMode) {
                TimeUpApp(vm = vm)
            }
        }
    }
}

@Composable
fun TimeUpApp(vm: TimeUpViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val strings = stringsFor(ui.language)
    val c = T.colors
    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.syncNotification()
    }

    val startTimerWithPerm: (SubjectEntity) -> Unit = { subject ->
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.startTimer(subject)
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }

    // Sheet states
    var logSubjectId by remember { mutableStateOf<Long?>(null) }
    var showLogSheet by remember { mutableStateOf(false) }

    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showSubjectSheet by remember { mutableStateOf(false) }

    var showNewGoalSheet by remember { mutableStateOf(false) }

    var newIdeaHorizon by remember { mutableStateOf(TimeHorizon.MONTH) }
    var showNewIdeaSheet by remember { mutableStateOf(false) }
    var selectedIdea by remember { mutableStateOf<IdeaEntity?>(null) }

    var showNewEventSheet by remember { mutableStateOf(false) }
    var selectedEvent by remember { mutableStateOf<EventActivityEntity?>(null) }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        val s = LocalAppStrings.current

        if (showLogSheet && ui.subjects.isNotEmpty()) {
            LogTimeSheet(
                subjects = ui.subjects.map { it.subject },
                initialSubjectId = logSubjectId,
                today = ui.today,
                onDismiss = { showLogSheet = false },
                onSave = { subId, mins, date, note ->
                    vm.logStudy(subId, mins, date, note)
                }
            )
        }

        if (showSubjectSheet) {
            val target = editingSubject
            SubjectSheet(
                existing = target,
                defaultWeeklyTarget = ui.defaultSubjectTarget,
                onDismiss = { showSubjectSheet = false },
                onSave = { name, weeklyTarget, color ->
                    vm.saveSubject(target, name, weeklyTarget, color)
                },
                onDelete = if (target != null) {
                    { vm.deleteSubject(target) }
                } else null
            )
        }

        if (showNewGoalSheet) {
            GoalSheet(
                subjects = ui.subjects.map { it.subject },
                onDismiss = { showNewGoalSheet = false },
                onSave = vm::addGoal
            )
        }

        if (showNewIdeaSheet) {
            IdeaSheet(
                initialHorizon = newIdeaHorizon,
                onDismiss = { showNewIdeaSheet = false },
                onSave = vm::addIdea
            )
        }

        selectedIdea?.let { idea ->
            IdeaDetailSheet(
                idea = idea,
                onDismiss = { selectedIdea = null },
                onPin = { vm.toggleIdeaPin(idea) },
                onToggle = { vm.toggleIdeaDone(idea) },
                onDelete = { vm.deleteIdea(idea) }
            )
        }

        if (showNewEventSheet) {
            EventSheet(
                today = ui.today,
                defaultReminderOffset = ui.defaultEventRemOffset,
                defaultRepeatInterval = ui.defaultEventRepInterval,
                onDismiss = { showNewEventSheet = false },
                onSave = { title, type, date, hour, minute, remOffset, repInt, loc, notes, openCal ->
                    if (remOffset >= 0 && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    vm.addEvent(title, type, date, hour, minute, remOffset, repInt, loc, notes, openCal)
                }
            )
        }

        selectedEvent?.let { ev ->
            EventDetailSheet(
                event = ev,
                onDismiss = { selectedEvent = null },
                onOpenGoogleCalendar = { vm.openEventInGoogleCalendar(ev) },
                onToggle = { vm.toggleEvent(ev) },
                onDelete = { vm.deleteEvent(ev) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .statusBarsPadding()
        ) {
            Column(Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = timer.isActive && tab != 1,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ActiveTimerBanner(
                        timer = timer,
                        onOpenStudy = { tab = 1 },
                        onTogglePause = { if (timer.isRunning) vm.pauseTimer() else vm.resumeTimer() },
                        onFinish = vm::finishTimer
                    )
                }

                Box(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> TodayScreen(
                            ui = ui,
                            onOpenLog = { subId ->
                                logSubjectId = subId
                                showLogSheet = true
                            },
                            onStartTimer = { sub ->
                                startTimerWithPerm(sub)
                                tab = 1
                            },
                            onAddSubject = {
                                editingSubject = null
                                showSubjectSheet = true
                            },
                            onEditSubject = { sub ->
                                editingSubject = sub
                                showSubjectSheet = true
                            },
                            onOpenEvent = { ev -> selectedEvent = ev }
                        )

                        1 -> StudyScreen(
                            ui = ui,
                            timer = timer,
                            onStartTimer = startTimerWithPerm,
                            onPauseTimer = vm::pauseTimer,
                            onResumeTimer = vm::resumeTimer,
                            onFinishTimer = vm::finishTimer,
                            onDiscardTimer = vm::discardTimer,
                            onOpenManualLog = { subId ->
                                logSubjectId = subId
                                showLogSheet = true
                            },
                            onAddSubject = {
                                editingSubject = null
                                showSubjectSheet = true
                            },
                            onEditSubject = { sub ->
                                editingSubject = sub
                                showSubjectSheet = true
                            },
                            onDeleteLog = vm::deleteLog
                        )

                        2 -> StatsScreen(
                            stats = ui.stats,
                            onSelectRange = vm::setStatsRange,
                            onShiftPeriod = vm::shiftStats
                        )

                        3 -> PlanScreen(
                            ui = ui,
                            onSelectGoalHorizon = vm::setGoalHorizon,
                            onShiftGoalPeriod = vm::shiftGoalPeriod,
                            onOpenNewGoal = { showNewGoalSheet = true },
                            onToggleGoal = vm::toggleGoal,
                            onDeleteGoal = vm::deleteGoal,
                            onOpenNewIdea = { h ->
                                newIdeaHorizon = h
                                showNewIdeaSheet = true
                            },
                            onSelectIdea = { selectedIdea = it },
                            onToggleIdeaDone = vm::toggleIdeaDone,
                            onOpenNewEvent = { showNewEventSheet = true },
                            onSelectEvent = { selectedEvent = it },
                            onToggleEventDone = vm::toggleEvent
                        )

                        4 -> SettingsScreen(
                            ui = ui,
                            onSaveProfile = vm::saveProfile,
                            onDisconnectGoogle = vm::disconnectGoogleAccount,
                            onAutoSyncCalendar = vm::setAutoSyncCalendar,
                            onExportToDrive = vm::exportToDrive,
                            onSyncNowToDrive = vm::syncNowToLinkedDrive,
                            onImportFromDrive = vm::importFromDrive,
                            onClearSyncMessage = vm::clearSyncMessage,
                            onSetNotificationsEnabled = vm::setNotificationsEnabled,
                            onSetDefaultEventReminders = vm::setDefaultEventReminders,
                            onUpdateStudyReminders = vm::updateStudyReminders,
                            onTestStudyNotification = vm::sendTestStudyNotification,
                            onSyncStudyReminderToCalendar = vm::syncStudyReminderToGoogleCalendar,
                            onThemeMode = vm::setThemeMode,
                            onLanguage = vm::setLanguage,
                            onDefaultSubjectTarget = vm::setDefaultSubjectTarget,
                            onApplyDefaultToAll = vm::applyDefaultTargetToAllSubjects,
                            onUpdateTargets = vm::updateTargets
                        )
                    }
                }
            }

            // Custom 5-tab Floating Pill Dock (Today, Study, Stats, Plan, Profile)
            FloatingNavDock(
                selected = tab,
                onSelect = { tab = it },
                labels = listOf(s.navToday, s.navStudy, s.navStats, s.navPlan, s.navSettings),
                icons = listOf(
                    Icons.Rounded.WbSunny,
                    Icons.Rounded.Schedule,
                    Icons.Rounded.BarChart,
                    Icons.Rounded.CalendarToday,
                    Icons.Rounded.Person
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun ActiveTimerBanner(
    timer: TimerState,
    onOpenStudy: () -> Unit,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit
) {
    val c = T.colors
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer.isRunning, timer.runningSince, timer.accumulatedMs) {
        now = System.currentTimeMillis()
        while (timer.isRunning) {
            delay(500L)
            now = System.currentTimeMillis()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 8.dp)
            .squishClick(pressedScale = 0.98f, onClick = onOpenStudy)
            .clip(CircleShape)
            .background(c.ink)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(if (timer.isRunning) c.success else c.muted, 8.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = timer.subjectName,
            style = T.type.label,
            color = c.bg,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatClock(timer.elapsedMs(now)),
            style = T.type.title,
            color = c.bg
        )
        Spacer(Modifier.width(10.dp))
        RoundIconButton(
            icon = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            onClick = onTogglePause,
            style = PillStyle.Soft,
            size = 32.dp,
            iconSize = 16.dp
        )
        Spacer(Modifier.width(6.dp))
        RoundIconButton(
            icon = Icons.Rounded.Check,
            onClick = onFinish,
            style = PillStyle.Soft,
            size = 32.dp,
            iconSize = 16.dp
        )
    }
}

@Composable
private fun FloatingNavDock(
    selected: Int,
    onSelect: (Int) -> Unit,
    labels: List<String>,
    icons: List<ImageVector>,
    modifier: Modifier = Modifier
) {
    val c = T.colors
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.line, CircleShape)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val isSel = selected == idx
            val bg by animateColorAsState(if (isSel) c.ink else c.surface, tween(200), label = "navBg")
            val fg by animateColorAsState(if (isSel) c.bg else c.inkSoft, tween(200), label = "navFg")
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .squishClick(pressedScale = 0.92f) { onSelect(idx) }
                    .clip(CircleShape)
                    .background(bg)
                    .padding(horizontal = if (isSel) 15.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icons[idx], contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
                if (isSel) {
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = T.type.label, color = fg, maxLines = 1)
                }
            }
        }
    }
}
