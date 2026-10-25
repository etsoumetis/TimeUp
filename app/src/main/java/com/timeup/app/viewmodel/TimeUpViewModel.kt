package com.timeup.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.EventType
import com.timeup.app.data.IdeaEntity
import com.timeup.app.data.PeriodGoalEntity
import com.timeup.app.data.StudyLogEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.data.TimeUpDatabase
import com.timeup.app.i18n.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

data class SubjectProgress(
    val subject: SubjectEntity,
    val studiedOnDayMinutes: Int,
    val studiedInWeekMinutes: Int,
    val studiedInMonthMinutes: Int,
    val studiedTotalMinutes: Int,
    val remainingWeekMinutes: Int,
    val isWeeklyGoalMet: Boolean,
    val weekProgressFraction: Float,
    val dailyBreakdown: List<Pair<LocalDate, Int>> // Mon..Sun of selected week
)

data class PeriodGoalWithStatus(
    val goal: PeriodGoalEntity,
    val isAutoCompleted: Boolean,
    val currentMinutes: Int,
    val effectiveCompleted: Boolean,
    val linkedSubjectName: String?
)

data class StudyLogWithSubject(
    val log: StudyLogEntity,
    val subjectName: String,
    val subjectColorHex: Long
)

data class TimeUpUiState(
    val language: AppLanguage = AppLanguage.EL,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedHorizon: TimeHorizon = TimeHorizon.DAY,
    // Global Targets (in minutes)
    val dailyGeneralTargetMinutes: Int = 120,   // Default: 2 hours / day general study
    val weeklyGeneralTargetMinutes: Int = 840,  // Default: 14 hours / week general study
    val monthlyGeneralTargetMinutes: Int = 3600,// Default: 60 hours / month general study
    // Computed Global Study Totals
    val studiedSelectedDayMinutes: Int = 0,
    val studiedSelectedWeekMinutes: Int = 0,
    val studiedSelectedMonthMinutes: Int = 0,
    val studiedAllTimeMinutes: Int = 0,
    val isDailyGeneralGoalMet: Boolean = false,
    val isWeeklyGeneralGoalMet: Boolean = false,
    val isMonthlyGeneralGoalMet: Boolean = false,
    // Subjects & Progress
    val subjectProgressList: List<SubjectProgress> = emptyList(),
    val totalRemainingSubjectWeekMinutes: Int = 0,
    // Logs
    val logsForSelectedDay: List<StudyLogWithSubject> = emptyList(),
    val logsForSelectedWeek: List<StudyLogWithSubject> = emptyList(),
    // Period Goals (Day / Week / Month / Year)
    val goalsForSelectedPeriod: List<PeriodGoalWithStatus> = emptyList(),
    // Ideas
    val allIdeas: List<IdeaEntity> = emptyList(),
    // Conferences, Events & Activities
    val allEvents: List<EventActivityEntity> = emptyList(),
    val eventsForSelectedPeriod: List<EventActivityEntity> = emptyList(),
    // Live Study Timer
    val timerRunning: Boolean = false,
    val timerElapsedSeconds: Int = 0,
    val timerSelectedSubjectId: Long? = null
)

class TimeUpViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = TimeUpDatabase.getInstance(application).dao()
    private val prefs = application.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        if (prefs.getString("lang", "EL") == "EN") AppLanguage.EN else AppLanguage.EL
    )
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _selectedHorizon = MutableStateFlow(TimeHorizon.DAY)

    private val _dailyGeneralTarget = MutableStateFlow(prefs.getInt("daily_target_min", 120))
    private val _weeklyGeneralTarget = MutableStateFlow(prefs.getInt("weekly_target_min", 840))
    private val _monthlyGeneralTarget = MutableStateFlow(prefs.getInt("monthly_target_min", 3600))

    // Live timer flows
    private val _timerRunning = MutableStateFlow(false)
    private val _timerElapsedSeconds = MutableStateFlow(0)
    private val _timerSelectedSubjectId = MutableStateFlow<Long?>(null)
    private var timerJob: Job? = null

    init {
        seedInitialDataIfNeeded()
    }

    private data class UserConfigState(
        val lang: AppLanguage,
        val date: LocalDate,
        val horizon: TimeHorizon,
        val dailyTarget: Int,
        val weeklyTarget: Int,
        val monthlyTarget: Int,
        val timerRunning: Boolean,
        val timerSeconds: Int,
        val timerSubjectId: Long?
    )

    private val configFlow = combine(
        _language,
        _selectedDate,
        _selectedHorizon,
        _dailyGeneralTarget,
        _weeklyGeneralTarget
    ) { lang, date, horizon, dailyT, weeklyT ->
        UserConfigState(
            lang = lang,
            date = date,
            horizon = horizon,
            dailyTarget = dailyT,
            weeklyTarget = weeklyT,
            monthlyTarget = _monthlyGeneralTarget.value,
            timerRunning = _timerRunning.value,
            timerSeconds = _timerElapsedSeconds.value,
            timerSubjectId = _timerSelectedSubjectId.value
        )
    }.combine(
        combine(_monthlyGeneralTarget, _timerRunning, _timerElapsedSeconds, _timerSelectedSubjectId) { mT, run, sec, subId ->
            Quadruple(mT, run, sec, subId)
        }
    ) { base, timerQuad ->
        base.copy(
            monthlyTarget = timerQuad.first,
            timerRunning = timerQuad.second,
            timerSeconds = timerQuad.third,
            timerSubjectId = timerQuad.fourth
        )
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private val dbFlow = combine(
        dao.getAllSubjects(),
        dao.getAllStudyLogs(),
        dao.getAllPeriodGoals(),
        dao.getAllIdeas(),
        dao.getAllEvents()
    ) { subjects, logs, goals, ideas, events ->
        DbSnapshot(subjects, logs, goals, ideas, events)
    }

    private data class DbSnapshot(
        val subjects: List<SubjectEntity>,
        val logs: List<StudyLogEntity>,
        val goals: List<PeriodGoalEntity>,
        val ideas: List<IdeaEntity>,
        val events: List<EventActivityEntity>
    )

    val uiState: StateFlow<TimeUpUiState> = combine(configFlow, dbFlow) { cfg, db ->
        val selectedEpochDay = cfg.date.toEpochDay()
        val weekStart = cfg.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = cfg.date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val weekStartEpoch = weekStart.toEpochDay()
        val weekEndEpoch = weekEnd.toEpochDay()

        val yearMonth = YearMonth.from(cfg.date)
        val monthStartEpoch = yearMonth.atDay(1).toEpochDay()
        val monthEndEpoch = yearMonth.atEndOfMonth().toEpochDay()

        val yearStartEpoch = LocalDate.of(cfg.date.year, 1, 1).toEpochDay()
        val yearEndEpoch = LocalDate.of(cfg.date.year, 12, 31).toEpochDay()

        // Compute global study minutes
        val dayMinutes = db.logs.filter { it.dateEpochDay == selectedEpochDay }.sumOf { it.durationMinutes }
        val weekMinutes = db.logs.filter { it.dateEpochDay in weekStartEpoch..weekEndEpoch }.sumOf { it.durationMinutes }
        val monthMinutes = db.logs.filter { it.dateEpochDay in monthStartEpoch..monthEndEpoch }.sumOf { it.durationMinutes }
        val allTimeMinutes = db.logs.sumOf { it.durationMinutes }

        // Subject progress calculation with auto-tick logic
        val weekDays = (0L..6L).map { weekStart.plusDays(it) }
        val subjectProgressList = db.subjects.map { subject ->
            val subLogs = db.logs.filter { it.subjectId == subject.id }
            val subDayMin = subLogs.filter { it.dateEpochDay == selectedEpochDay }.sumOf { it.durationMinutes }
            val subWeekMin = subLogs.filter { it.dateEpochDay in weekStartEpoch..weekEndEpoch }.sumOf { it.durationMinutes }
            val subMonthMin = subLogs.filter { it.dateEpochDay in monthStartEpoch..monthEndEpoch }.sumOf { it.durationMinutes }
            val subTotalMin = subLogs.sumOf { it.durationMinutes }
            val remainingWeek = (subject.weeklyTargetMinutes - subWeekMin).coerceAtLeast(0)
            val isGoalMet = subWeekMin >= subject.weeklyTargetMinutes && subject.weeklyTargetMinutes > 0
            val progress = if (subject.weeklyTargetMinutes > 0) {
                (subWeekMin.toFloat() / subject.weeklyTargetMinutes.toFloat()).coerceIn(0f, 1f)
            } else 1f
            val breakdown = weekDays.map { d ->
                val dEpoch = d.toEpochDay()
                d to subLogs.filter { it.dateEpochDay == dEpoch }.sumOf { it.durationMinutes }
            }

            SubjectProgress(
                subject = subject,
                studiedOnDayMinutes = subDayMin,
                studiedInWeekMinutes = subWeekMin,
                studiedInMonthMinutes = subMonthMin,
                studiedTotalMinutes = subTotalMin,
                remainingWeekMinutes = remainingWeek,
                isWeeklyGoalMet = isGoalMet,
                weekProgressFraction = progress,
                dailyBreakdown = breakdown
            )
        }

        val subjectMap = db.subjects.associateBy { it.id }

        val logsDay = db.logs
            .filter { it.dateEpochDay == selectedEpochDay }
            .map { log ->
                val sub = subjectMap[log.subjectId]
                StudyLogWithSubject(
                    log = log,
                    subjectName = sub?.name ?: "Μάθημα / Subject",
                    subjectColorHex = sub?.colorHex ?: 0xFF4F46E5
                )
            }

        val logsWeek = db.logs
            .filter { it.dateEpochDay in weekStartEpoch..weekEndEpoch }
            .map { log ->
                val sub = subjectMap[log.subjectId]
                StudyLogWithSubject(
                    log = log,
                    subjectName = sub?.name ?: "Μάθημα / Subject",
                    subjectColorHex = sub?.colorHex ?: 0xFF4F46E5
                )
            }

        // Period Goals for selected horizon & date
        val activePeriodKey = getPeriodKey(cfg.date, cfg.horizon)
        val periodLogsRange = when (cfg.horizon) {
            TimeHorizon.DAY -> selectedEpochDay..selectedEpochDay
            TimeHorizon.WEEK -> weekStartEpoch..weekEndEpoch
            TimeHorizon.MONTH -> monthStartEpoch..monthEndEpoch
            TimeHorizon.YEAR -> yearStartEpoch..yearEndEpoch
        }
        val goalsForPeriod = db.goals
            .filter { it.horizon == cfg.horizon.name && it.periodKey == activePeriodKey }
            .map { goal ->
                val currentMin = if (goal.targetMinutes > 0) {
                    db.logs.filter { log ->
                        log.dateEpochDay in periodLogsRange &&
                            (goal.linkedSubjectId == null || log.subjectId == goal.linkedSubjectId)
                    }.sumOf { it.durationMinutes }
                } else 0
                val autoDone = goal.targetMinutes > 0 && currentMin >= goal.targetMinutes
                PeriodGoalWithStatus(
                    goal = goal,
                    isAutoCompleted = autoDone,
                    currentMinutes = currentMin,
                    effectiveCompleted = goal.isCompleted || autoDone,
                    linkedSubjectName = goal.linkedSubjectId?.let { subjectMap[it]?.name }
                )
            }

        val eventsInPeriod = db.events.filter { it.dateEpochDay in periodLogsRange }

        val effectiveTimerSubId = cfg.timerSubjectId ?: db.subjects.firstOrNull()?.id

        TimeUpUiState(
            language = cfg.lang,
            selectedDate = cfg.date,
            selectedHorizon = cfg.horizon,
            dailyGeneralTargetMinutes = cfg.dailyTarget,
            weeklyGeneralTargetMinutes = cfg.weeklyTarget,
            monthlyGeneralTargetMinutes = cfg.monthlyTarget,
            studiedSelectedDayMinutes = dayMinutes,
            studiedSelectedWeekMinutes = weekMinutes,
            studiedSelectedMonthMinutes = monthMinutes,
            studiedAllTimeMinutes = allTimeMinutes,
            isDailyGeneralGoalMet = dayMinutes >= cfg.dailyTarget && cfg.dailyTarget > 0,
            isWeeklyGeneralGoalMet = weekMinutes >= cfg.weeklyTarget && cfg.weeklyTarget > 0,
            isMonthlyGeneralGoalMet = monthMinutes >= cfg.monthlyTarget && cfg.monthlyTarget > 0,
            subjectProgressList = subjectProgressList,
            totalRemainingSubjectWeekMinutes = subjectProgressList.sumOf { it.remainingWeekMinutes },
            logsForSelectedDay = logsDay,
            logsForSelectedWeek = logsWeek,
            goalsForSelectedPeriod = goalsForPeriod,
            allIdeas = db.ideas,
            allEvents = db.events,
            eventsForSelectedPeriod = eventsInPeriod,
            timerRunning = cfg.timerRunning,
            timerElapsedSeconds = cfg.timerSeconds,
            timerSelectedSubjectId = effectiveTimerSubId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimeUpUiState()
    )

    // --- Navigation & Language ---
    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EL) AppLanguage.EN else AppLanguage.EL
        _language.value = next
        prefs.edit().putString("lang", next.name).apply()
    }

    fun selectHorizon(horizon: TimeHorizon) {
        _selectedHorizon.value = horizon
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun shiftPeriod(delta: Long) {
        val current = _selectedDate.value
        _selectedDate.value = when (_selectedHorizon.value) {
            TimeHorizon.DAY -> current.plusDays(delta)
            TimeHorizon.WEEK -> current.plusWeeks(delta)
            TimeHorizon.MONTH -> current.plusMonths(delta)
            TimeHorizon.YEAR -> current.plusYears(delta)
        }
    }

    fun jumpToToday() {
        _selectedDate.value = LocalDate.now()
    }

    // --- Global Targets ---
    fun updateGeneralTargets(dailyMinutes: Int, weeklyMinutes: Int, monthlyMinutes: Int) {
        val d = dailyMinutes.coerceAtLeast(15)
        val w = weeklyMinutes.coerceAtLeast(30)
        val m = monthlyMinutes.coerceAtLeast(60)
        _dailyGeneralTarget.value = d
        _weeklyGeneralTarget.value = w
        _monthlyGeneralTarget.value = m
        prefs.edit()
            .putInt("daily_target_min", d)
            .putInt("weekly_target_min", w)
            .putInt("monthly_target_min", m)
            .apply()
    }

    // --- Subjects & Study Logs ---
    fun addSubject(name: String, weeklyTargetMinutes: Int, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertSubject(
                SubjectEntity(
                    name = name.trim(),
                    weeklyTargetMinutes = weeklyTargetMinutes.coerceAtLeast(15),
                    colorHex = colorHex
                )
            )
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            dao.deleteLogsForSubject(subject.id)
            dao.deleteSubject(subject)
        }
    }

    fun logStudySession(
        subjectId: Long,
        durationMinutes: Int,
        note: String = "",
        date: LocalDate = _selectedDate.value
    ) {
        if (durationMinutes <= 0) return
        viewModelScope.launch {
            dao.insertStudyLog(
                StudyLogEntity(
                    subjectId = subjectId,
                    dateEpochDay = date.toEpochDay(),
                    durationMinutes = durationMinutes,
                    note = note.trim()
                )
            )
        }
    }

    fun deleteStudyLog(log: StudyLogEntity) {
        viewModelScope.launch {
            dao.deleteStudyLog(log)
        }
    }

    // --- Live Study Timer ---
    fun selectTimerSubject(subjectId: Long) {
        _timerSelectedSubjectId.value = subjectId
    }

    fun toggleTimer() {
        if (_timerRunning.value) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        if (_timerRunning.value) return
        _timerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_timerRunning.value) {
                delay(1000L)
                _timerElapsedSeconds.value += 1
            }
        }
    }

    private fun pauseTimer() {
        _timerRunning.value = false
        timerJob?.cancel()
    }

    fun resetTimer() {
        pauseTimer()
        _timerElapsedSeconds.value = 0
    }

    fun saveTimerSession(note: String = "") {
        val elapsedSec = _timerElapsedSeconds.value
        val minutes = (elapsedSec / 60).coerceAtLeast(1) // At least 1 min if user saves
        val subId = _timerSelectedSubjectId.value ?: uiState.value.subjectProgressList.firstOrNull()?.subject?.id
        if (subId != null && elapsedSec > 0) {
            logStudySession(
                subjectId = subId,
                durationMinutes = minutes,
                note = note.ifBlank { "Live Timer Session" },
                date = LocalDate.now()
            )
            resetTimer()
        }
    }

    // --- Period Goals (Day / Week / Month / Year) ---
    fun addPeriodGoal(
        title: String,
        horizon: TimeHorizon = _selectedHorizon.value,
        date: LocalDate = _selectedDate.value,
        targetMinutes: Int = 0,
        linkedSubjectId: Long? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.insertPeriodGoal(
                PeriodGoalEntity(
                    title = title.trim(),
                    horizon = horizon.name,
                    periodKey = getPeriodKey(date, horizon),
                    targetMinutes = targetMinutes.coerceAtLeast(0),
                    linkedSubjectId = linkedSubjectId
                )
            )
        }
    }

    fun togglePeriodGoal(goal: PeriodGoalEntity) {
        viewModelScope.launch {
            dao.updatePeriodGoal(goal.copy(isCompleted = !goal.isCompleted))
        }
    }

    fun deletePeriodGoal(goal: PeriodGoalEntity) {
        viewModelScope.launch {
            dao.deletePeriodGoal(goal)
        }
    }

    // --- Ideas (Day / Week / Month / Year) ---
    fun addIdea(
        title: String,
        description: String,
        category: String,
        horizon: TimeHorizon,
        date: LocalDate = _selectedDate.value
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.insertIdea(
                IdeaEntity(
                    title = title.trim(),
                    description = description.trim(),
                    category = category.trim().ifBlank { "General" },
                    horizon = horizon.name,
                    periodKey = getPeriodKey(date, horizon)
                )
            )
        }
    }

    fun toggleIdeaPin(idea: IdeaEntity) {
        viewModelScope.launch {
            dao.updateIdea(idea.copy(isPinned = !idea.isPinned))
        }
    }

    fun toggleIdeaCompleted(idea: IdeaEntity) {
        viewModelScope.launch {
            dao.updateIdea(idea.copy(isCompleted = !idea.isCompleted))
        }
    }

    fun deleteIdea(idea: IdeaEntity) {
        viewModelScope.launch {
            dao.deleteIdea(idea)
        }
    }

    // --- Conferences, Events & Activities ---
    fun addEvent(
        title: String,
        type: EventType,
        date: LocalDate,
        timeRange: String,
        location: String,
        notes: String
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.insertEvent(
                EventActivityEntity(
                    title = title.trim(),
                    type = type.name,
                    dateEpochDay = date.toEpochDay(),
                    timeRange = timeRange.trim(),
                    location = location.trim(),
                    notes = notes.trim()
                )
            )
        }
    }

    fun toggleEventCompleted(event: EventActivityEntity) {
        viewModelScope.launch {
            dao.updateEvent(event.copy(isCompleted = !event.isCompleted))
        }
    }

    fun deleteEvent(event: EventActivityEntity) {
        viewModelScope.launch {
            dao.deleteEvent(event)
        }
    }

    private fun seedInitialDataIfNeeded() {
        viewModelScope.launch {
            if (dao.getSubjectCount() == 0) {
                val today = LocalDate.now()
                // 1. Seed initial subjects matching user's example (2h/week each)
                val calcId = dao.insertSubject(
                    SubjectEntity(
                        name = "Λογισμός / Calculus",
                        colorHex = 0xFF4F46E5, // Indigo
                        weeklyTargetMinutes = 120 // 2 hours per week
                    )
                )
                val algId = dao.insertSubject(
                    SubjectEntity(
                        name = "Γραμμική Άλγεβρα / Linear Algebra",
                        colorHex = 0xFF0D9488, // Teal
                        weeklyTargetMinutes = 120 // 2 hours per week
                    )
                )
                val csId = dao.insertSubject(
                    SubjectEntity(
                        name = "Αλγόριθμοι & Δομές Δεδομένων",
                        colorHex = 0xFFD97706, // Amber
                        weeklyTargetMinutes = 180 // 3 hours per week
                    )
                )

                // Seed a sample log on an earlier day of the current week or today so user can see progress
                dao.insertStudyLog(
                    StudyLogEntity(
                        subjectId = algId,
                        dateEpochDay = today.toEpochDay(),
                        durationMinutes = 60,
                        note = "Πίνακες & Ορίζουσες (Κεφ. 2)"
                    )
                )

                // Seed Period Goals across Day / Week / Month / Year
                dao.insertPeriodGoal(
                    PeriodGoalEntity(
                        title = "Επίλυση 10 ασκήσεων ολοκληρωμάτων",
                        horizon = TimeHorizon.DAY.name,
                        periodKey = getPeriodKey(today, TimeHorizon.DAY),
                        linkedSubjectId = calcId,
                        targetMinutes = 0
                    )
                )
                dao.insertPeriodGoal(
                    PeriodGoalEntity(
                        title = "Ολοκλήρωση Εργασίας #1 στους Αλγορίθμους",
                        horizon = TimeHorizon.WEEK.name,
                        periodKey = getPeriodKey(today, TimeHorizon.WEEK),
                        linkedSubjectId = csId,
                        targetMinutes = 120
                    )
                )
                dao.insertPeriodGoal(
                    PeriodGoalEntity(
                        title = "Επανάληψη ύλης ενδιάμεσης εξέτασης (Πρόοδος)",
                        horizon = TimeHorizon.MONTH.name,
                        periodKey = getPeriodKey(today, TimeHorizon.MONTH)
                    )
                )
                dao.insertPeriodGoal(
                    PeriodGoalEntity(
                        title = "Επιτυχία σε όλα τα μαθήματα του έτους & δημοσίευση project",
                        horizon = TimeHorizon.YEAR.name,
                        periodKey = getPeriodKey(today, TimeHorizon.YEAR)
                    )
                )

                // Seed Ideas organized by Day / Week / Month / Year
                dao.insertIdea(
                    IdeaEntity(
                        title = "Δημιουργία cheat-sheet με τους βασικούς τύπους Λογισμού",
                        description = "Να συγκεντρώσω παραγώγους, ολοκληρώματα και σειρές Taylor σε 2 σελίδες PDF.",
                        category = "Μελέτη / Study",
                        horizon = TimeHorizon.WEEK.name,
                        periodKey = getPeriodKey(today, TimeHorizon.WEEK),
                        isPinned = true
                    )
                )
                dao.insertIdea(
                    IdeaEntity(
                        title = "Συμμετοχή σε Hackathon & Παρουσίαση Android Εφαρμογής",
                        description = "Οργάνωση ομάδας 3 ατόμων και προετοιμασία ιδέας για φοιτητικό διαγωνισμό.",
                        category = "Project",
                        horizon = TimeHorizon.MONTH.name,
                        periodKey = getPeriodKey(today, TimeHorizon.MONTH),
                        isPinned = true
                    )
                )
                dao.insertIdea(
                    IdeaEntity(
                        title = "Θερινή Πρακτική Άσκηση / Ερευνητικό Εργαστήριο",
                        description = "Αναζήτηση θέσεων και προετοιμασία βιογραφικού/GitHub portfolio.",
                        category = "Καριέρα / Career",
                        horizon = TimeHorizon.YEAR.name,
                        periodKey = getPeriodKey(today, TimeHorizon.YEAR)
                    )
                )

                // Seed Conferences, Events & Activities
                dao.insertEvent(
                    EventActivityEntity(
                        title = "Πανελλήνιο Συνέδριο Πληροφορικής & AI",
                        type = EventType.CONFERENCE.name,
                        dateEpochDay = today.plusDays(4).toEpochDay(),
                        timeRange = "10:00 - 17:00",
                        location = "Αμφιθέατρο Κεντρικού Κτιρίου / Online",
                        notes = "Εγγραφή στις ομιλίες Machine Learning & Mobile Dev"
                    )
                )
                dao.insertEvent(
                    EventActivityEntity(
                        title = "Workshop: Σύγχρονη Ανάπτυξη Εφαρμογών",
                        type = EventType.EVENT.name,
                        dateEpochDay = today.plusDays(1).toEpochDay(),
                        timeRange = "18:00 - 20:00",
                        location = "Εργαστήριο Β",
                        notes = "Να έχω μαζί μου το laptop"
                    )
                )
                dao.insertEvent(
                    EventActivityEntity(
                        title = "Προπόνηση / Γυμναστήριο",
                        type = EventType.ACTIVITY.name,
                        dateEpochDay = today.toEpochDay(),
                        timeRange = "19:30 - 21:00",
                        location = "Αθλητικό Κέντρο",
                        notes = "Αποφόρτιση μετά το διάβασμα"
                    )
                )
            }
        }
    }

    companion object {
        fun getPeriodKey(date: LocalDate, horizon: TimeHorizon): String {
            return when (horizon) {
                TimeHorizon.DAY -> date.toString() // YYYY-MM-DD
                TimeHorizon.WEEK -> {
                    val wf = WeekFields.ISO
                    val week = date.get(wf.weekOfWeekBasedYear())
                    val weekYear = date.get(wf.weekBasedYear())
                    "%d-W%02d".format(weekYear, week)
                }
                TimeHorizon.MONTH -> "%d-%02d".format(date.year, date.monthValue)
                TimeHorizon.YEAR -> date.year.toString()
            }
        }
    }
}
