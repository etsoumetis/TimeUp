package com.timeup.app.timer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State of the single study stopwatch. Time is never "counted" in the
 * background — we persist the moment the timer started (plus any time
 * accumulated before a pause) so the elapsed time survives the app being
 * closed, the screen being locked or the process being killed.
 */
data class TimerState(
    val subjectId: Long = NONE,
    val subjectName: String = "",
    val accumulatedMs: Long = 0L,
    val runningSince: Long = 0L
) {
    val isActive: Boolean get() = subjectId != NONE
    val isRunning: Boolean get() = isActive && runningSince > 0L

    fun elapsedMs(now: Long = System.currentTimeMillis()): Long =
        accumulatedMs + if (isRunning) (now - runningSince).coerceAtLeast(0L) else 0L

    /** Rounded to the nearest minute (30 s or more counts as a minute). */
    fun elapsedMinutes(now: Long = System.currentTimeMillis()): Int =
        ((elapsedMs(now) + 30_000L) / 60_000L).toInt()

    companion object {
        const val NONE = -1L
    }
}

object TimerStore {
    private const val PREFS = "timeup_timer"
    private const val K_SUBJECT = "subject_id"
    private const val K_NAME = "subject_name"
    private const val K_ACC = "accumulated_ms"
    private const val K_SINCE = "running_since"

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _state.value = TimerState(
            subjectId = p.getLong(K_SUBJECT, TimerState.NONE),
            subjectName = p.getString(K_NAME, "") ?: "",
            accumulatedMs = p.getLong(K_ACC, 0L),
            runningSince = p.getLong(K_SINCE, 0L)
        )
        loaded = true
    }

    fun current(context: Context): TimerState {
        load(context)
        return _state.value
    }

    fun start(context: Context, subjectId: Long, subjectName: String) {
        persist(context, TimerState(subjectId, subjectName, 0L, System.currentTimeMillis()))
    }

    fun pause(context: Context) {
        val s = current(context)
        if (!s.isRunning) return
        persist(context, s.copy(accumulatedMs = s.elapsedMs(), runningSince = 0L))
    }

    fun resume(context: Context) {
        val s = current(context)
        if (!s.isActive || s.isRunning) return
        persist(context, s.copy(runningSince = System.currentTimeMillis()))
    }

    fun clear(context: Context) {
        persist(context, TimerState())
    }

    fun renameIfActive(context: Context, subjectId: Long, newName: String) {
        val s = current(context)
        if (s.subjectId == subjectId) persist(context, s.copy(subjectName = newName))
    }

    private fun persist(context: Context, s: TimerState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(K_SUBJECT, s.subjectId)
            .putString(K_NAME, s.subjectName)
            .putLong(K_ACC, s.accumulatedMs)
            .putLong(K_SINCE, s.runningSince)
            .apply()
        _state.value = s
        loaded = true
    }
}
