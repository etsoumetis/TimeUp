package com.timeup.app.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.EventType
import com.timeup.app.data.IdeaEntity
import com.timeup.app.data.PeriodGoalEntity
import com.timeup.app.data.StudyLogEntity
import com.timeup.app.data.SubjectEntity
import com.timeup.app.data.TimeHorizon
import com.timeup.app.data.TimeUpBackupManager
import com.timeup.app.data.TimeUpDatabase
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.Strings
import com.timeup.app.i18n.stringsFor
import com.timeup.app.timer.EventReminderScheduler
import com.timeup.app.timer.TimerNotifier
import com.timeup.app.timer.TimerState
import com.timeup.app.timer.TimerStore
import com.timeup.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

enum class StatsRange { WEEK, MONTH, YEAR }

enum class OutcomeStatus { SUCCESS, FAILED, IN_PROGRESS, FUTURE }

data class DayOutcome(
    val label: String,
    val minutes: Int,
    val status: OutcomeStatus
)

data class SubjectWeek(
    val subject: SubjectEntity,
    val weekMinutes: Int,
    val todayMinutes: Int,
    val totalSuccessWeeks: Int = 0,
    val totalFailedWeeks: Int = 0,
    val lastWeekFailed: Boolean = false
) {
    val target: Int get() = subject.weeklyTargetMinutes
    val remaining: Int get() = (target - weekMinutes).coerceAtLeast(0)
    val fraction: Float get() = if (target > 0) (weekMinutes.toFloat() / target).coerceIn(0f, 1f) else 0f
    val done: Boolean get() = target > 0 && weekMinutes >= target
}

data class Bar(
    val label: String,
    val minutes: Int,
    val highlight: Boolean,
    val status: OutcomeStatus = OutcomeStatus.IN_PROGRESS
)

data class SubjectShare(
    val subject: SubjectEntity,
    val minutes: Int,
    val prevMinutes: Int,
    val periodSuccesses: Int = 0,
    val periodFailures: Int = 0
)

data class PeriodTotal(
    val label: String,
    val minutes: Int,
    val isCurrent: Boolean,
    val status: OutcomeStatus = OutcomeStatus.IN_PROGRESS
)

data class StatsUi(
    val range: StatsRange = StatsRange.WEEK,
    val title: String = "",
    val total: Int = 0,
    val prevTotal: Int = 0,
    val bars: List<Bar> = emptyList(),
    val dailyAvg: Int = 0,
    val bestDayLabel: String = "–",
    val bestDayMinutes: Int = 0,
    val sessions: Int = 0,
    val streak: Int = 0,
    val goalStreak: Int = 0,
    val dailyGoalSuccesses: Int = 0,
    val dailyGoalFailures: Int = 0,
    val subjectWeeksSuccesses: Int = 0,
    val subjectWeeksFailures: Int = 0,
    val eventsSuccesses: Int = 0,
    val eventsFailures: Int = 0,
    val eventsInProgress: Int = 0,
    val shares: List<SubjectShare> = emptyList(),
    val history: List<PeriodTotal> = emptyList(),
    val canGoForward: Boolean = false
)

data class GoalUi(
    val goal: PeriodGoalEntity,
    val currentMinutes: Int,
    val done: Boolean,
    val failed: Boolean,
    val subjectName: String?
)

data class LogUi(val log: StudyLogEntity, val subjectName: String, val color: Long)

data class UiState(
    val loaded: Boolean = false,
    val language: AppLanguage = AppLanguage.EL,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val profileName: String = "",
    val googleEmail: String = "",
    val autoSyncCalendar: Boolean = false,
    val linkedDriveUri: String = "",
    val lastSyncMillis: Long = 0L,
    val syncMessage: String? = null,
    val notificationsEnabled: Boolean = true,
    val defaultEventRemOffset: Int = 60,
    val defaultEventRepInterval: Int = 0,
    val studyRemEnabled: Boolean = false,
    val studyRemDaysMask: Int = 0b1111111,
    val studyRemHour: Int = 17,
    val studyRemMinute: Int = 0,
    val studyRemTimesPerDay: Int = 1,
    val studyRemCustomMsg: String = "",
    val defaultSubjectTarget: Int = 120,
    val today: LocalDate = LocalDate.now(),
    val dailyTarget: Int = 120,
    val weeklyTarget: Int = 840,
    val monthlyTarget: Int = 3600,
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val monthMinutes: Int = 0,
    val weekDayOutcomes: List<DayOutcome> = emptyList(),
    val weekDailySuccesses: Int = 0,
    val weekDailyFailures: Int = 0,
    val subjects: List<SubjectWeek> = emptyList(),
    val recentLogs: List<LogUi> = emptyList(),
    val events: List<EventActivityEntity> = emptyList(),
    val upcoming: List<EventActivityEntity> = emptyList(),
    val ideas: List<IdeaEntity> = emptyList(),
    val goalHorizon: TimeHorizon = TimeHorizon.WEEK,
    val goalDate: LocalDate = LocalDate.now(),
    val goals: List<GoalUi> = emptyList(),
    val stats: StatsUi = StatsUi()
)

class TimeUpViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val dao = TimeUpDatabase.getInstance(application).dao()
    private val prefs = application.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)

    private data class Config(
        val lang: AppLanguage,
        val themeMode: ThemeMode,
        val profileName: String,
        val googleEmail: String,
        val autoSyncCalendar: Boolean,
        val linkedDriveUri: String,
        val lastSyncMillis: Long,
        val syncMessage: String?,
        val notificationsEnabled: Boolean,
        val defaultEventRemOffset: Int,
        val defaultEventRepInterval: Int,
        val studyRemEnabled: Boolean,
        val studyRemDaysMask: Int,
        val studyRemHour: Int,
        val studyRemMinute: Int,
        val studyRemTimesPerDay: Int,
        val studyRemCustomMsg: String,
        val defaultSubjectTarget: Int,
        val dailyTarget: Int,
        val weeklyTarget: Int,
        val monthlyTarget: Int,
        val today: LocalDate,
        val statsRange: StatsRange,
        val statsAnchor: LocalDate,
        val goalHorizon: TimeHorizon,
        val goalDate: LocalDate
    )

    private val config = MutableStateFlow(
        Config(
            lang = if (prefs.getString("lang", "EL") == "EN") AppLanguage.EN else AppLanguage.EL,
            themeMode = runCatching { ThemeMode.valueOf(prefs.getString("theme_mode", "LIGHT") ?: "LIGHT") }.getOrDefault(ThemeMode.LIGHT),
            profileName = prefs.getString("profile_name", "") ?: "",
            googleEmail = prefs.getString("google_email", "") ?: "",
            autoSyncCalendar = prefs.getBoolean("auto_sync_calendar", false),
            linkedDriveUri = prefs.getString("linked_drive_uri", "") ?: "",
            lastSyncMillis = prefs.getLong("last_sync_ms", 0L),
            syncMessage = null,
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            defaultEventRemOffset = prefs.getInt("default_event_rem_offset", 60),
            defaultEventRepInterval = prefs.getInt("default_event_rep_interval", 0),
            studyRemEnabled = prefs.getBoolean("study_rem_enabled", false),
            studyRemDaysMask = prefs.getInt("study_rem_days_mask", 0b1111111),
            studyRemHour = prefs.getInt("study_rem_hour", 17),
            studyRemMinute = prefs.getInt("study_rem_minute", 0),
            studyRemTimesPerDay = prefs.getInt("study_rem_times_per_day", 1),
            studyRemCustomMsg = prefs.getString("study_rem_custom_msg", "") ?: "",
            defaultSubjectTarget = prefs.getInt("default_subject_target_min", 120),
            dailyTarget = prefs.getInt("daily_target_min", 120),
            weeklyTarget = prefs.getInt("weekly_target_min", 840),
            monthlyTarget = prefs.getInt("monthly_target_min", 3600),
            today = LocalDate.now(),
            statsRange = StatsRange.WEEK,
            statsAnchor = LocalDate.now(),
            goalHorizon = TimeHorizon.WEEK,
            goalDate = LocalDate.now()
        )
    )

    val timer: StateFlow<TimerState> = TimerStore.state

    private data class Db(
        val subjects: List<SubjectEntity>,
        val logs: List<StudyLogEntity>,
        val goals: List<PeriodGoalEntity>,
        val ideas: List<IdeaEntity>,
        val events: List<EventActivityEntity>
    )

    private val db = combine(
        dao.getAllSubjects(), dao.getAllStudyLogs(), dao.getAllPeriodGoals(), dao.getAllIdeas(), dao.getAllEvents()
    ) { s, l, g, i, e -> Db(s, l, g, i, e) }

    val ui: StateFlow<UiState> = combine(config, db) { cfg, d -> build(cfg, d) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        TimerStore.load(application)
        seedOnce()
    }

    /* ------------------------------------------------------------------ */
    /*  State building                                                     */
    /* ------------------------------------------------------------------ */

    private fun build(cfg: Config, d: Db): UiState {
        val s = stringsFor(cfg.lang)
        val today = cfg.today
        val todayE = today.toEpochDay()
        val (wStart, wEnd) = weekRange(today)
        val ym = YearMonth.from(today)
        val mStart = ym.atDay(1).toEpochDay()
        val mEnd = ym.atEndOfMonth().toEpochDay()

        val byDay: Map<Long, Int> = d.logs.groupBy { it.dateEpochDay }.mapValues { e -> e.value.sumOf { it.durationMinutes } }
        fun sumRange(a: Long, b: Long) = byDay.entries.filter { it.key in a..b }.sumOf { it.value }

        // 7-day daily goal outcomes for current week
        val weekDayOutcomes = (0..6).map { i ->
            val day = LocalDate.ofEpochDay(wStart + i)
            val min = byDay[day.toEpochDay()] ?: 0
            val met = cfg.dailyTarget > 0 && min >= cfg.dailyTarget
            val status = when {
                met -> OutcomeStatus.SUCCESS
                day.toEpochDay() < todayE -> OutcomeStatus.FAILED
                day.toEpochDay() == todayE -> OutcomeStatus.IN_PROGRESS
                else -> OutcomeStatus.FUTURE
            }
            DayOutcome(label = s.dayLetters[i], minutes = min, status = status)
        }
        val weekDailySuccesses = weekDayOutcomes.count { it.status == OutcomeStatus.SUCCESS }
        val weekDailyFailures = weekDayOutcomes.count { it.status == OutcomeStatus.FAILED }

        // Earliest week with study logs to measure past weekly subject successes/failures
        val earliestLogDay = d.logs.minOfOrNull { it.dateEpochDay }
        val firstTrackWeekStart = if (earliestLogDay != null && earliestLogDay < wStart) {
            weekRange(LocalDate.ofEpochDay(earliestLogDay)).first
        } else wStart

        val subjectWeeks = d.subjects.map { sub ->
            val logs = d.logs.filter { it.subjectId == sub.id }
            val wMin = logs.filter { it.dateEpochDay in wStart..wEnd }.sumOf { it.durationMinutes }
            val tMin = logs.filter { it.dateEpochDay == todayE }.sumOf { it.durationMinutes }

            var succ = if (sub.weeklyTargetMinutes > 0 && wMin >= sub.weeklyTargetMinutes) 1 else 0
            var fail = 0
            var lastFailed = false
            var ws = firstTrackWeekStart
            while (ws < wStart) {
                val we = ws + 6
                val pwMin = logs.filter { it.dateEpochDay in ws..we }.sumOf { it.durationMinutes }
                if (sub.weeklyTargetMinutes > 0) {
                    if (pwMin >= sub.weeklyTargetMinutes) {
                        succ++
                    } else {
                        fail++
                        if (ws == wStart - 7) lastFailed = true
                    }
                }
                ws += 7
            }

            SubjectWeek(
                subject = sub,
                weekMinutes = wMin,
                todayMinutes = tMin,
                totalSuccessWeeks = succ,
                totalFailedWeeks = fail,
                lastWeekFailed = lastFailed
            )
        }
        val subjectMap = d.subjects.associateBy { it.id }

        val recent = d.logs.take(12).map {
            val sub = subjectMap[it.subjectId]
            LogUi(it, sub?.name ?: "—", sub?.colorHex ?: 0xFF9B9A93)
        }

        val upcoming = d.events.filter { !it.isCompleted && it.dateEpochDay >= todayE }
            .sortedBy { it.dateEpochDay }
            .take(3)

        // Goals for the selected horizon/period
        val key = periodKey(cfg.goalDate, cfg.goalHorizon)
        val goalRange = periodRange(cfg.goalDate, cfg.goalHorizon)
        val isPastGoalPeriod = goalRange.last < todayE
        val goals = d.goals.filter { it.horizon == cfg.goalHorizon.name && it.periodKey == key }.map { g ->
            val minutes = if (g.targetMinutes > 0) {
                d.logs.filter { it.dateEpochDay in goalRange && (g.linkedSubjectId == null || it.subjectId == g.linkedSubjectId) }
                    .sumOf { it.durationMinutes }
            } else 0
            val isDone = g.isCompleted || (g.targetMinutes > 0 && minutes >= g.targetMinutes)
            GoalUi(
                goal = g,
                currentMinutes = minutes,
                done = isDone,
                failed = !isDone && isPastGoalPeriod,
                subjectName = g.linkedSubjectId?.let { subjectMap[it]?.name }
            )
        }.sortedBy { it.done }

        return UiState(
            loaded = true,
            language = cfg.lang,
            themeMode = cfg.themeMode,
            profileName = cfg.profileName,
            googleEmail = cfg.googleEmail,
            autoSyncCalendar = cfg.autoSyncCalendar,
            linkedDriveUri = cfg.linkedDriveUri,
            lastSyncMillis = cfg.lastSyncMillis,
            syncMessage = cfg.syncMessage,
            notificationsEnabled = cfg.notificationsEnabled,
            defaultEventRemOffset = cfg.defaultEventRemOffset,
            defaultEventRepInterval = cfg.defaultEventRepInterval,
            studyRemEnabled = cfg.studyRemEnabled,
            studyRemDaysMask = cfg.studyRemDaysMask,
            studyRemHour = cfg.studyRemHour,
            studyRemMinute = cfg.studyRemMinute,
            studyRemTimesPerDay = cfg.studyRemTimesPerDay,
            studyRemCustomMsg = cfg.studyRemCustomMsg,
            defaultSubjectTarget = cfg.defaultSubjectTarget,
            today = today,
            dailyTarget = cfg.dailyTarget,
            weeklyTarget = cfg.weeklyTarget,
            monthlyTarget = cfg.monthlyTarget,
            todayMinutes = byDay[todayE] ?: 0,
            weekMinutes = sumRange(wStart, wEnd),
            monthMinutes = sumRange(mStart, mEnd),
            weekDayOutcomes = weekDayOutcomes,
            weekDailySuccesses = weekDailySuccesses,
            weekDailyFailures = weekDailyFailures,
            subjects = subjectWeeks,
            recentLogs = recent,
            events = d.events.sortedWith(compareBy({ it.isCompleted }, { it.dateEpochDay })),
            upcoming = upcoming,
            ideas = d.ideas,
            goalHorizon = cfg.goalHorizon,
            goalDate = cfg.goalDate,
            goals = goals,
            stats = buildStats(cfg, d, byDay, s)
        )
    }

    private fun buildStats(cfg: Config, d: Db, byDay: Map<Long, Int>, s: Strings): StatsUi {
        val today = cfg.today
        val todayE = today.toEpochDay()
        val anchor = cfg.statsAnchor
        val range = cfg.statsRange
        fun sum(r: LongRange) = byDay.entries.filter { it.key in r }.sumOf { it.value }

        val cur = statsRange(anchor, range)
        val prevAnchor = shift(anchor, range, -1)
        val prev = statsRange(prevAnchor, range)

        val bars: List<Bar> = when (range) {
            StatsRange.WEEK -> (0..6).map { i ->
                val day = LocalDate.ofEpochDay(cur.first + i)
                val min = byDay[day.toEpochDay()] ?: 0
                val met = cfg.dailyTarget > 0 && min >= cfg.dailyTarget
                val st = when {
                    met -> OutcomeStatus.SUCCESS
                    day.toEpochDay() < todayE -> OutcomeStatus.FAILED
                    day.toEpochDay() == todayE -> OutcomeStatus.IN_PROGRESS
                    else -> OutcomeStatus.FUTURE
                }
                Bar(s.dayLetters[i], min, day == today, st)
            }
            StatsRange.MONTH -> {
                val ym = YearMonth.from(anchor)
                (1..ym.lengthOfMonth()).map { dayOfMonth ->
                    val day = ym.atDay(dayOfMonth)
                    val label = if (dayOfMonth == 1 || dayOfMonth % 7 == 1) dayOfMonth.toString() else ""
                    val min = byDay[day.toEpochDay()] ?: 0
                    val met = cfg.dailyTarget > 0 && min >= cfg.dailyTarget
                    val st = when {
                        met -> OutcomeStatus.SUCCESS
                        day.toEpochDay() < todayE -> OutcomeStatus.FAILED
                        day.toEpochDay() == todayE -> OutcomeStatus.IN_PROGRESS
                        else -> OutcomeStatus.FUTURE
                    }
                    Bar(label, min, day == today, st)
                }
            }
            StatsRange.YEAR -> (1..12).map { mo ->
                val ym = YearMonth.of(anchor.year, mo)
                val min = sum(ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay())
                val curYm = YearMonth.from(today)
                val met = cfg.monthlyTarget > 0 && min >= cfg.monthlyTarget
                val st = when {
                    met -> OutcomeStatus.SUCCESS
                    ym < curYm -> OutcomeStatus.FAILED
                    ym == curYm -> OutcomeStatus.IN_PROGRESS
                    else -> OutcomeStatus.FUTURE
                }
                Bar(s.monthLetters[mo - 1], min, ym == curYm, st)
            }
        }

        val total = sum(cur)
        val daysCounted = when {
            todayE < cur.first -> 0L
            todayE in cur -> todayE - cur.first + 1
            else -> cur.last - cur.first + 1
        }.coerceAtLeast(1)

        val best = byDay.entries.filter { it.key in cur && it.value > 0 }.maxByOrNull { it.value }
        val bestFmt = DateTimeFormatter.ofPattern("EEE d MMM", s.locale)

        // Current study streak (any study > 0)
        var streak = 0
        var cursor = if ((byDay[todayE] ?: 0) > 0) todayE else todayE - 1
        while ((byDay[cursor] ?: 0) > 0) {
            streak++
            cursor--
        }

        // Daily Goal Streak (consecutive days with >= dailyTarget)
        var goalStreak = 0
        if (cfg.dailyTarget > 0) {
            var gCursor = if ((byDay[todayE] ?: 0) >= cfg.dailyTarget) todayE else todayE - 1
            while ((byDay[gCursor] ?: 0) >= cfg.dailyTarget) {
                goalStreak++
                gCursor--
            }
        }

        // Daily goal successes & failures in current stats range
        var dailyGoalSuccesses = 0
        var dailyGoalFailures = 0
        if (cfg.dailyTarget > 0) {
            for (dayE in cur) {
                val min = byDay[dayE] ?: 0
                if (min >= cfg.dailyTarget) {
                    dailyGoalSuccesses++
                } else if (dayE < todayE) {
                    dailyGoalFailures++
                }
            }
        }

        // Weekly subject target successes & failures for weeks inside cur
        val firstMonday = LocalDate.ofEpochDay(cur.first)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()
        var subjectWeeksSuccesses = 0
        var subjectWeeksFailures = 0

        val shares = d.subjects.map { sub ->
            val logs = d.logs.filter { it.subjectId == sub.id }
            var subSucc = 0
            var subFail = 0
            var ws = firstMonday
            while (ws <= cur.last) {
                val we = ws + 6
                val wMin = logs.filter { it.dateEpochDay in ws..we }.sumOf { it.durationMinutes }
                if (sub.weeklyTargetMinutes > 0) {
                    if (wMin >= sub.weeklyTargetMinutes) {
                        subSucc++
                    } else if (we < todayE) {
                        subFail++
                    }
                }
                ws += 7
            }
            subjectWeeksSuccesses += subSucc
            subjectWeeksFailures += subFail

            SubjectShare(
                subject = sub,
                minutes = logs.filter { it.dateEpochDay in cur }.sumOf { it.durationMinutes },
                prevMinutes = logs.filter { it.dateEpochDay in prev }.sumOf { it.durationMinutes },
                periodSuccesses = subSucc,
                periodFailures = subFail
            )
        }.sortedByDescending { it.minutes }

        // Events & PeriodGoals successes vs failures in cur
        val eventsInRange = d.events.filter { it.dateEpochDay in cur }
        val evSucc = eventsInRange.count { it.isCompleted }
        val evFail = eventsInRange.count { !it.isCompleted && it.dateEpochDay < todayE }
        val evInProg = eventsInRange.count { !it.isCompleted && it.dateEpochDay >= todayE }

        val history = (5 downTo 0).map { back ->
            val a = shift(anchor, range, -back.toLong())
            val r = statsRange(a, range)
            val m = sum(r)
            val periodTarget = when (range) {
                StatsRange.WEEK -> cfg.weeklyTarget
                StatsRange.MONTH -> cfg.monthlyTarget
                StatsRange.YEAR -> cfg.monthlyTarget * 12
            }
            val st = when {
                periodTarget > 0 && m >= periodTarget -> OutcomeStatus.SUCCESS
                r.last < todayE -> OutcomeStatus.FAILED
                else -> OutcomeStatus.IN_PROGRESS
            }
            PeriodTotal(shortLabel(a, range, s), m, back == 0, st)
        }

        return StatsUi(
            range = range,
            title = title(anchor, range, s),
            total = total,
            prevTotal = sum(prev),
            bars = bars,
            dailyAvg = (total / daysCounted).toInt(),
            bestDayLabel = best?.let { LocalDate.ofEpochDay(it.key).format(bestFmt) } ?: "–",
            bestDayMinutes = best?.value ?: 0,
            sessions = d.logs.count { it.dateEpochDay in cur },
            streak = streak,
            goalStreak = goalStreak,
            dailyGoalSuccesses = dailyGoalSuccesses,
            dailyGoalFailures = dailyGoalFailures,
            subjectWeeksSuccesses = subjectWeeksSuccesses,
            subjectWeeksFailures = subjectWeeksFailures,
            eventsSuccesses = evSucc,
            eventsFailures = evFail,
            eventsInProgress = evInProg,
            shares = shares,
            history = history,
            canGoForward = statsRange(anchor, range).first < statsRange(today, range).first
        )
    }

    private fun title(anchor: LocalDate, range: StatsRange, s: Strings): String = when (range) {
        StatsRange.WEEK -> {
            val r = statsRange(anchor, range)
            val a = LocalDate.ofEpochDay(r.first)
            val b = LocalDate.ofEpochDay(r.last)
            val fmt = DateTimeFormatter.ofPattern("d MMM", s.locale)
            if (a.month == b.month) "${a.dayOfMonth} – ${b.format(fmt)}" else "${a.format(fmt)} – ${b.format(fmt)}"
        }
        StatsRange.MONTH -> anchor.format(DateTimeFormatter.ofPattern("LLLL yyyy", s.locale)).replaceFirstChar { it.uppercase(s.locale) }
        StatsRange.YEAR -> anchor.year.toString()
    }

    private fun shortLabel(anchor: LocalDate, range: StatsRange, s: Strings): String = when (range) {
        StatsRange.WEEK -> LocalDate.ofEpochDay(statsRange(anchor, range).first).format(DateTimeFormatter.ofPattern("d MMM", s.locale))
        StatsRange.MONTH -> anchor.format(DateTimeFormatter.ofPattern("LLL", s.locale)).replaceFirstChar { it.uppercase(s.locale) }.trimEnd('.')
        StatsRange.YEAR -> anchor.year.toString()
    }

    /* ------------------------------------------------------------------ */
    /*  Settings                                                           */
    /* ------------------------------------------------------------------ */

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString("lang", lang.name).apply()
        config.update { it.copy(lang = lang) }
        TimerNotifier.ensureChannel(app)
        TimerNotifier.sync(app)
        EventReminderScheduler.ensureChannel(app)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        config.update { it.copy(themeMode = mode) }
    }

    fun setDefaultSubjectTarget(minutes: Int) {
        val safe = minutes.coerceAtLeast(15)
        prefs.edit().putInt("default_subject_target_min", safe).apply()
        config.update { it.copy(defaultSubjectTarget = safe) }
    }

    fun applyDefaultTargetToAllSubjects() {
        val target = config.value.defaultSubjectTarget
        viewModelScope.launch {
            ui.value.subjects.forEach { sw ->
                dao.updateSubject(sw.subject.copy(weeklyTargetMinutes = target))
            }
        }
    }

    fun updateTargets(daily: Int, weekly: Int, monthly: Int) {
        prefs.edit()
            .putInt("daily_target_min", daily)
            .putInt("weekly_target_min", weekly)
            .putInt("monthly_target_min", monthly)
            .apply()
        config.update { it.copy(dailyTarget = daily, weeklyTarget = weekly, monthlyTarget = monthly) }
    }

    fun saveProfile(name: String, email: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        prefs.edit()
            .putString("profile_name", cleanName)
            .putString("google_email", cleanEmail)
            .apply()
        config.update { it.copy(profileName = cleanName, googleEmail = cleanEmail) }
    }

    fun disconnectGoogleAccount() {
        prefs.edit()
            .remove("google_email")
            .remove("linked_drive_uri")
            .apply()
        config.update { it.copy(googleEmail = "", linkedDriveUri = "") }
    }

    fun setAutoSyncCalendar(enabled: Boolean) {
        prefs.edit().putBoolean("auto_sync_calendar", enabled).apply()
        config.update { it.copy(autoSyncCalendar = enabled) }
    }

    fun exportToDrive(uri: Uri) {
        val s = stringsFor(config.value.lang)
        viewModelScope.launch {
            val ok = TimeUpBackupManager.exportToUri(app, dao, uri)
            if (ok) {
                val now = prefs.getLong("last_sync_ms", System.currentTimeMillis())
                val linked = prefs.getString("linked_drive_uri", uri.toString()) ?: uri.toString()
                config.update {
                    it.copy(
                        linkedDriveUri = linked,
                        lastSyncMillis = now,
                        syncMessage = s.syncSuccessMsg
                    )
                }
            } else {
                config.update { it.copy(syncMessage = s.syncErrorMsg) }
            }
        }
    }

    fun syncNowToLinkedDrive(onNeedFilePicker: () -> Unit) {
        val linked = config.value.linkedDriveUri
        if (linked.isBlank()) {
            onNeedFilePicker()
            return
        }
        val s = stringsFor(config.value.lang)
        viewModelScope.launch {
            val uri = runCatching { Uri.parse(linked) }.getOrNull()
            if (uri == null) {
                onNeedFilePicker()
                return@launch
            }
            val ok = TimeUpBackupManager.exportToUri(app, dao, uri)
            if (ok) {
                val now = prefs.getLong("last_sync_ms", System.currentTimeMillis())
                config.update { it.copy(lastSyncMillis = now, syncMessage = s.syncSuccessMsg) }
            } else {
                onNeedFilePicker()
            }
        }
    }

    fun importFromDrive(uri: Uri) {
        val s = stringsFor(config.value.lang)
        viewModelScope.launch {
            val ok = TimeUpBackupManager.importFromUri(app, dao, uri)
            if (ok) {
                val lang = if (prefs.getString("lang", "EL") == "EN") AppLanguage.EN else AppLanguage.EL
                val themeMode = runCatching {
                    ThemeMode.valueOf(prefs.getString("theme_mode", "LIGHT") ?: "LIGHT")
                }.getOrDefault(ThemeMode.LIGHT)
                config.update {
                    it.copy(
                        lang = lang,
                        themeMode = themeMode,
                        profileName = prefs.getString("profile_name", "") ?: "",
                        googleEmail = prefs.getString("google_email", "") ?: "",
                        autoSyncCalendar = prefs.getBoolean("auto_sync_calendar", false),
                        linkedDriveUri = prefs.getString("linked_drive_uri", uri.toString()) ?: uri.toString(),
                        lastSyncMillis = prefs.getLong("last_sync_ms", System.currentTimeMillis()),
                        notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
                        defaultEventRemOffset = prefs.getInt("default_event_rem_offset", 60),
                        defaultEventRepInterval = prefs.getInt("default_event_rep_interval", 0),
                        studyRemEnabled = prefs.getBoolean("study_rem_enabled", false),
                        studyRemDaysMask = prefs.getInt("study_rem_days_mask", 0b1111111),
                        studyRemHour = prefs.getInt("study_rem_hour", 17),
                        studyRemMinute = prefs.getInt("study_rem_minute", 0),
                        studyRemTimesPerDay = prefs.getInt("study_rem_times_per_day", 1),
                        studyRemCustomMsg = prefs.getString("study_rem_custom_msg", "") ?: "",
                        defaultSubjectTarget = prefs.getInt("default_subject_target_min", 120),
                        dailyTarget = prefs.getInt("daily_target_min", 120),
                        weeklyTarget = prefs.getInt("weekly_target_min", 840),
                        monthlyTarget = prefs.getInt("monthly_target_min", 3600),
                        syncMessage = stringsFor(lang).restoreSuccessMsg
                    )
                }
            } else {
                config.update { it.copy(syncMessage = s.syncErrorMsg) }
            }
        }
    }

    fun clearSyncMessage() {
        config.update { it.copy(syncMessage = null) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        config.update { it.copy(notificationsEnabled = enabled) }
        EventReminderScheduler.syncStudyReminders(app)
        viewModelScope.launch {
            dao.getAllEventsSnapshot().forEach { ev ->
                if (enabled) EventReminderScheduler.schedule(app, ev)
                else EventReminderScheduler.cancel(app, ev.id)
            }
        }
    }

    fun setDefaultEventReminders(offsetMinutes: Int, repeatIntervalMinutes: Int) {
        prefs.edit()
            .putInt("default_event_rem_offset", offsetMinutes)
            .putInt("default_event_rep_interval", repeatIntervalMinutes)
            .apply()
        config.update {
            it.copy(
                defaultEventRemOffset = offsetMinutes,
                defaultEventRepInterval = repeatIntervalMinutes
            )
        }
    }

    fun updateStudyReminders(
        enabled: Boolean = config.value.studyRemEnabled,
        daysMask: Int = config.value.studyRemDaysMask,
        hour: Int = config.value.studyRemHour,
        minute: Int = config.value.studyRemMinute,
        timesPerDay: Int = config.value.studyRemTimesPerDay,
        customMsg: String = config.value.studyRemCustomMsg
    ) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val safeTimes = timesPerDay.coerceIn(1, 5)
        prefs.edit()
            .putBoolean("study_rem_enabled", enabled)
            .putInt("study_rem_days_mask", daysMask)
            .putInt("study_rem_hour", safeHour)
            .putInt("study_rem_minute", safeMinute)
            .putInt("study_rem_times_per_day", safeTimes)
            .putString("study_rem_custom_msg", customMsg)
            .apply()
        config.update {
            it.copy(
                studyRemEnabled = enabled,
                studyRemDaysMask = daysMask,
                studyRemHour = safeHour,
                studyRemMinute = safeMinute,
                studyRemTimesPerDay = safeTimes,
                studyRemCustomMsg = customMsg
            )
        }
        EventReminderScheduler.syncStudyReminders(app)
    }

    fun sendTestStudyNotification() {
        EventReminderScheduler.postStudyNotificationNow(app)
    }

    fun syncStudyReminderToGoogleCalendar() {
        val cfg = config.value
        EventReminderScheduler.openStudyReminderInGoogleCalendar(
            context = app,
            daysMask = cfg.studyRemDaysMask,
            hour = cfg.studyRemHour,
            minute = cfg.studyRemMinute,
            customMessage = cfg.studyRemCustomMsg
        )
    }

    fun refreshDay() {
        val now = LocalDate.now()
        if (config.value.today != now) config.update { it.copy(today = now) }
    }

    /* ------------------------------------------------------------------ */
    /*  Subjects & logs                                                    */
    /* ------------------------------------------------------------------ */

    fun saveSubject(existing: SubjectEntity?, name: String, weeklyTarget: Int, color: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                dao.insertSubject(SubjectEntity(name = name.trim(), weeklyTargetMinutes = weeklyTarget, colorHex = color))
            } else {
                dao.updateSubject(existing.copy(name = name.trim(), weeklyTargetMinutes = weeklyTarget, colorHex = color))
                TimerStore.renameIfActive(app, existing.id, name.trim())
                TimerNotifier.sync(app)
            }
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        if (TimerStore.current(app).subjectId == subject.id) discardTimer()
        viewModelScope.launch {
            dao.deleteLogsForSubject(subject.id)
            dao.deleteSubject(subject)
        }
    }

    fun logStudy(subjectId: Long, minutes: Int, date: LocalDate, note: String) {
        if (minutes <= 0) return
        viewModelScope.launch {
            dao.insertStudyLog(
                StudyLogEntity(subjectId = subjectId, dateEpochDay = date.toEpochDay(), durationMinutes = minutes, note = note.trim())
            )
        }
    }

    fun deleteLog(log: StudyLogEntity) {
        viewModelScope.launch { dao.deleteStudyLog(log) }
    }

    /* ------------------------------------------------------------------ */
    /*  Stopwatch                                                          */
    /* ------------------------------------------------------------------ */

    fun startTimer(subject: SubjectEntity) {
        val current = TimerStore.current(app)
        if (current.isActive && current.subjectId != subject.id) finishTimer()
        if (current.isActive && current.subjectId == subject.id) {
            resumeTimer()
            return
        }
        TimerStore.start(app, subject.id, subject.name)
        TimerNotifier.sync(app)
    }

    fun pauseTimer() {
        TimerStore.pause(app)
        TimerNotifier.sync(app)
    }

    fun resumeTimer() {
        TimerStore.resume(app)
        TimerNotifier.sync(app)
    }

    fun finishTimer() {
        val s = TimerStore.current(app)
        val minutes = s.elapsedMinutes()
        TimerStore.clear(app)
        TimerNotifier.sync(app)
        if (s.isActive && minutes > 0) logStudy(s.subjectId, minutes, LocalDate.now(), "")
    }

    fun discardTimer() {
        TimerStore.clear(app)
        TimerNotifier.sync(app)
    }

    /** Called after the notification permission is granted. */
    fun syncNotification() = TimerNotifier.sync(app)

    /* ------------------------------------------------------------------ */
    /*  Stats navigation                                                   */
    /* ------------------------------------------------------------------ */

    fun setStatsRange(range: StatsRange) = config.update { it.copy(statsRange = range, statsAnchor = it.today) }

    fun shiftStats(delta: Long) = config.update { it.copy(statsAnchor = shift(it.statsAnchor, it.statsRange, delta)) }

    /* ------------------------------------------------------------------ */
    /*  Goals                                                              */
    /* ------------------------------------------------------------------ */

    fun setGoalHorizon(h: TimeHorizon) = config.update { it.copy(goalHorizon = h, goalDate = it.today) }

    fun shiftGoalPeriod(delta: Long) = config.update {
        it.copy(
            goalDate = when (it.goalHorizon) {
                TimeHorizon.DAY -> it.goalDate.plusDays(delta)
                TimeHorizon.WEEK -> it.goalDate.plusWeeks(delta)
                TimeHorizon.MONTH -> it.goalDate.plusMonths(delta)
                TimeHorizon.YEAR -> it.goalDate.plusYears(delta)
            }
        )
    }

    fun addGoal(title: String, targetMinutes: Int, subjectId: Long?) {
        if (title.isBlank()) return
        val cfg = config.value
        viewModelScope.launch {
            dao.insertPeriodGoal(
                PeriodGoalEntity(
                    title = title.trim(),
                    horizon = cfg.goalHorizon.name,
                    periodKey = periodKey(cfg.goalDate, cfg.goalHorizon),
                    targetMinutes = targetMinutes,
                    linkedSubjectId = subjectId
                )
            )
        }
    }

    fun toggleGoal(goal: PeriodGoalEntity) = viewModelScope.launch { dao.updatePeriodGoal(goal.copy(isCompleted = !goal.isCompleted)) }

    fun deleteGoal(goal: PeriodGoalEntity) = viewModelScope.launch { dao.deletePeriodGoal(goal) }

    /* ------------------------------------------------------------------ */
    /*  Ideas                                                              */
    /* ------------------------------------------------------------------ */

    fun addIdea(title: String, description: String, category: String, horizon: TimeHorizon) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.insertIdea(
                IdeaEntity(
                    title = title.trim(),
                    description = description.trim(),
                    category = category.trim(),
                    horizon = horizon.name,
                    periodKey = periodKey(config.value.today, horizon)
                )
            )
        }
    }

    fun toggleIdeaPin(idea: IdeaEntity) = viewModelScope.launch { dao.updateIdea(idea.copy(isPinned = !idea.isPinned)) }
    fun toggleIdeaDone(idea: IdeaEntity) = viewModelScope.launch { dao.updateIdea(idea.copy(isCompleted = !idea.isCompleted)) }
    fun deleteIdea(idea: IdeaEntity) = viewModelScope.launch { dao.deleteIdea(idea) }

    /* ------------------------------------------------------------------ */
    /*  Events                                                             */
    /* ------------------------------------------------------------------ */

    fun addEvent(
        title: String,
        type: EventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
        reminderOffsetMinutes: Int,
        repeatIntervalMinutes: Int,
        location: String,
        notes: String,
        openGoogleCalendar: Boolean = false
    ) {
        if (title.isBlank()) return
        val formattedTime = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        viewModelScope.launch {
            val entity = EventActivityEntity(
                title = title.trim(),
                type = type.name,
                dateEpochDay = date.toEpochDay(),
                timeRange = formattedTime,
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                reminderOffsetMinutes = reminderOffsetMinutes,
                repeatIntervalMinutes = repeatIntervalMinutes,
                location = location.trim(),
                notes = notes.trim()
            )
            val id = dao.insertEvent(entity)
            val saved = entity.copy(id = id)
            EventReminderScheduler.schedule(app, saved)
            if (openGoogleCalendar || config.value.autoSyncCalendar) {
                EventReminderScheduler.openInGoogleCalendar(app, saved)
            }
        }
    }

    fun toggleEvent(event: EventActivityEntity) = viewModelScope.launch {
        val updated = event.copy(isCompleted = !event.isCompleted)
        dao.updateEvent(updated)
        if (updated.isCompleted) {
            EventReminderScheduler.cancel(app, updated.id)
        } else {
            EventReminderScheduler.schedule(app, updated)
        }
    }

    fun deleteEvent(event: EventActivityEntity) = viewModelScope.launch {
        EventReminderScheduler.cancel(app, event.id)
        dao.deleteEvent(event)
    }

    fun openEventInGoogleCalendar(event: EventActivityEntity) {
        EventReminderScheduler.openInGoogleCalendar(app, event)
    }

    /* ------------------------------------------------------------------ */

    private fun seedOnce() {
        if (prefs.getBoolean("seeded_v2", false)) return
        prefs.edit().putBoolean("seeded_v2", true).apply()
        viewModelScope.launch {
            if (dao.getSubjectCount() == 0) {
                dao.insertSubject(SubjectEntity(name = "Λογισμός", colorHex = 0xFF2563EB, weeklyTargetMinutes = 120))
                dao.insertSubject(SubjectEntity(name = "Γραμμική Άλγεβρα", colorHex = 0xFF16A34A, weeklyTargetMinutes = 120))
            }
        }
    }

    companion object {
        fun weekRange(date: LocalDate): Pair<Long, Long> {
            val start = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return start.toEpochDay() to start.plusDays(6).toEpochDay()
        }

        fun statsRange(anchor: LocalDate, range: StatsRange): LongRange = when (range) {
            StatsRange.WEEK -> weekRange(anchor).let { it.first..it.second }
            StatsRange.MONTH -> YearMonth.from(anchor).let { it.atDay(1).toEpochDay()..it.atEndOfMonth().toEpochDay() }
            StatsRange.YEAR -> LocalDate.of(anchor.year, 1, 1).toEpochDay()..LocalDate.of(anchor.year, 12, 31).toEpochDay()
        }

        fun shift(anchor: LocalDate, range: StatsRange, delta: Long): LocalDate = when (range) {
            StatsRange.WEEK -> anchor.plusWeeks(delta)
            StatsRange.MONTH -> anchor.plusMonths(delta)
            StatsRange.YEAR -> anchor.plusYears(delta)
        }

        fun periodRange(date: LocalDate, h: TimeHorizon): LongRange = when (h) {
            TimeHorizon.DAY -> date.toEpochDay()..date.toEpochDay()
            TimeHorizon.WEEK -> statsRange(date, StatsRange.WEEK)
            TimeHorizon.MONTH -> statsRange(date, StatsRange.MONTH)
            TimeHorizon.YEAR -> statsRange(date, StatsRange.YEAR)
        }

        fun periodKey(date: LocalDate, horizon: TimeHorizon): String = when (horizon) {
            TimeHorizon.DAY -> date.toString()
            TimeHorizon.WEEK -> {
                val wf = WeekFields.ISO
                "%d-W%02d".format(date.get(wf.weekBasedYear()), date.get(wf.weekOfWeekBasedYear()))
            }
            TimeHorizon.MONTH -> "%d-%02d".format(date.year, date.monthValue)
            TimeHorizon.YEAR -> date.year.toString()
        }
    }
}
