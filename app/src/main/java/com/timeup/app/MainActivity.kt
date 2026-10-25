package com.timeup.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.EnglishStrings
import com.timeup.app.i18n.GreekStrings
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.ui.screens.EventsScreen
import com.timeup.app.ui.screens.IdeasScreen
import com.timeup.app.ui.screens.LogStudyDialog
import com.timeup.app.ui.screens.OverviewScreen
import com.timeup.app.ui.screens.SubjectsScreen
import com.timeup.app.ui.theme.TimeUpTheme
import com.timeup.app.viewmodel.TimeUpViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TimeUpTheme {
                TimeUpApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeUpApp(viewModel: TimeUpViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentStrings = if (uiState.language == AppLanguage.EL) GreekStrings else EnglishStrings

    var selectedTab by remember { mutableIntStateOf(0) }
    var logDialogSubjectId by remember { mutableStateOf<Long?>(null) }
    var showLogStudyDialog by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalAppStrings provides currentStrings) {
        val strings = LocalAppStrings.current

        if (showLogStudyDialog && uiState.subjectProgressList.isNotEmpty()) {
            LogStudyDialog(
                subjects = uiState.subjectProgressList.map { it.subject },
                initialSubjectId = logDialogSubjectId,
                onDismiss = { showLogStudyDialog = false },
                onLog = { subId, mins, note ->
                    viewModel.logStudySession(
                        subjectId = subId,
                        durationMinutes = mins,
                        note = note,
                        date = uiState.selectedDate
                    )
                }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.appSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = { viewModel.toggleLanguage() }
                        ) {
                            Icon(Icons.Default.Language, contentDescription = "Language")
                            Text(
                                text = " ${uiState.language.label}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = strings.tabOverview) },
                        label = { Text(strings.tabOverview) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = strings.tabSubjects) },
                        label = { Text(strings.tabSubjects) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Lightbulb, contentDescription = strings.tabIdeas) },
                        label = { Text(strings.tabIdeas) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = strings.tabEvents) },
                        label = { Text(strings.tabEvents) }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> OverviewScreen(
                        uiState = uiState,
                        onSelectHorizon = viewModel::selectHorizon,
                        onShiftPeriod = viewModel::shiftPeriod,
                        onJumpToToday = viewModel::jumpToToday,
                        onQuickLogStudy = { subId, mins ->
                            viewModel.logStudySession(
                                subjectId = subId,
                                durationMinutes = mins,
                                note = "",
                                date = uiState.selectedDate
                            )
                        },
                        onOpenCustomLog = { subId ->
                            logDialogSubjectId = subId
                            showLogStudyDialog = true
                        },
                        onUpdateGeneralTargets = viewModel::updateGeneralTargets,
                        onAddPeriodGoal = { title, horizon, targetMin, subId ->
                            viewModel.addPeriodGoal(
                                title = title,
                                horizon = horizon,
                                date = uiState.selectedDate,
                                targetMinutes = targetMin,
                                linkedSubjectId = subId
                            )
                        },
                        onTogglePeriodGoal = viewModel::togglePeriodGoal,
                        onDeletePeriodGoal = viewModel::deletePeriodGoal
                    )

                    1 -> SubjectsScreen(
                        uiState = uiState,
                        onAddSubject = viewModel::addSubject,
                        onDeleteSubject = viewModel::deleteSubject,
                        onOpenLogDialog = { subId ->
                            logDialogSubjectId = subId
                            showLogStudyDialog = true
                        },
                        onDeleteLog = viewModel::deleteStudyLog,
                        onSelectTimerSubject = viewModel::selectTimerSubject,
                        onToggleTimer = viewModel::toggleTimer,
                        onResetTimer = viewModel::resetTimer,
                        onSaveTimerSession = { viewModel.saveTimerSession() }
                    )

                    2 -> IdeasScreen(
                        uiState = uiState,
                        onAddIdea = { title, desc, cat, horizon ->
                            viewModel.addIdea(
                                title = title,
                                description = desc,
                                category = cat,
                                horizon = horizon,
                                date = uiState.selectedDate
                            )
                        },
                        onTogglePin = viewModel::toggleIdeaPin,
                        onToggleCompleted = viewModel::toggleIdeaCompleted,
                        onDeleteIdea = viewModel::deleteIdea
                    )

                    3 -> EventsScreen(
                        uiState = uiState,
                        onAddEvent = viewModel::addEvent,
                        onToggleCompleted = viewModel::toggleEventCompleted,
                        onDeleteEvent = viewModel::deleteEvent
                    )
                }
            }
        }
    }
}
