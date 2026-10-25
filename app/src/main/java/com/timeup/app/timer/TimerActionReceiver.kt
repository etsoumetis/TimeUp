package com.timeup.app.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timeup.app.data.StudyLogEntity
import com.timeup.app.data.TimeUpDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Handles the Pause / Resume / Finish buttons of the timer notification. */
class TimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            ACTION_PAUSE -> {
                TimerStore.pause(app)
                TimerNotifier.sync(app)
            }
            ACTION_RESUME -> {
                TimerStore.resume(app)
                TimerNotifier.sync(app)
            }
            ACTION_FINISH -> {
                val state = TimerStore.current(app)
                TimerStore.clear(app)
                TimerNotifier.sync(app)
                val minutes = state.elapsedMinutes()
                if (state.isActive && minutes > 0) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            TimeUpDatabase.getInstance(app).dao().insertStudyLog(
                                StudyLogEntity(
                                    subjectId = state.subjectId,
                                    dateEpochDay = LocalDate.now().toEpochDay(),
                                    durationMinutes = minutes
                                )
                            )
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.timeup.app.timer.PAUSE"
        const val ACTION_RESUME = "com.timeup.app.timer.RESUME"
        const val ACTION_FINISH = "com.timeup.app.timer.FINISH"
    }
}
