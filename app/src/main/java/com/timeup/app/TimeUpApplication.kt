package com.timeup.app

import android.app.Application
import com.timeup.app.timer.EventReminderScheduler
import com.timeup.app.timer.TimerNotifier
import com.timeup.app.timer.TimerStore

class TimeUpApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TimerStore.load(this)
        TimerNotifier.ensureChannel(this)
        EventReminderScheduler.ensureChannel(this)
        EventReminderScheduler.syncStudyReminders(this)
        TimerNotifier.sync(this)
    }
}
