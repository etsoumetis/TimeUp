package com.timeup.app.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.timeup.app.MainActivity
import com.timeup.app.R
import com.timeup.app.data.EventActivityEntity
import com.timeup.app.data.TimeUpDatabase
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object EventReminderScheduler {
    const val CHANNEL_ID = "event_reminders_sound"
    const val STUDY_CHANNEL_ID = "study_reminders_sound"
    private const val STUDY_ALARM_REQ_CODE = 90_001
    const val STUDY_NOTIF_ID = 90_002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val eventChannel = NotificationChannel(
            CHANNEL_ID,
            "Events & Deadlines",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            setSound(soundUri, audioAttrs)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val studyChannel = NotificationChannel(
            STUDY_CHANNEL_ID,
            "Study Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            setSound(soundUri, audioAttrs)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannel(eventChannel)
        nm.createNotificationChannel(studyChannel)
    }

    fun isMasterNotificationsEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("notifications_enabled", true)
    }

    fun schedule(context: Context, event: EventActivityEntity) {
        if (!isMasterNotificationsEnabled(context) ||
            event.id <= 0L ||
            event.isCompleted ||
            event.reminderOffsetMinutes < 0
        ) {
            cancel(context, event.id)
            return
        }
        val eventTimeMs = eventEpochMillis(event)
        val firstTriggerMs = eventTimeMs - event.reminderOffsetMinutes * 60_000L
        val now = System.currentTimeMillis()

        val triggerAt = when {
            firstTriggerMs > now -> firstTriggerMs
            eventTimeMs > now -> now + 5_000L
            else -> return
        }
        scheduleAt(context, event.id, triggerAt)
    }

    fun scheduleAt(context: Context, eventId: Long, triggerAtMillis: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmPendingIntent(context, eventId)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    fun cancel(context: Context, eventId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(alarmPendingIntent(context, eventId))
        NotificationManagerCompat.from(context).cancel(notifId(eventId))
    }

    fun openInGoogleCalendar(context: Context, event: EventActivityEntity) {
        val startMs = eventEpochMillis(event)
        val endMs = startMs + 60 * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
            putExtra(CalendarContract.Events.DESCRIPTION, event.notes)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /* ------------------------------------------------------------------ */
    /*  Scheduled Study Reminders (Days of Week + Times/Day + Custom Msg) */
    /* ------------------------------------------------------------------ */

    fun syncStudyReminders(context: Context) {
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
        val masterEnabled = prefs.getBoolean("notifications_enabled", true)
        val studyEnabled = prefs.getBoolean("study_rem_enabled", false)
        val daysMask = prefs.getInt("study_rem_days_mask", 0b1111111)
        val baseHour = prefs.getInt("study_rem_hour", 17).coerceIn(0, 23)
        val baseMinute = prefs.getInt("study_rem_minute", 0).coerceIn(0, 59)
        val timesPerDay = prefs.getInt("study_rem_times_per_day", 1).coerceIn(1, 5)

        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = studyAlarmPendingIntent(context)

        if (!masterEnabled || !studyEnabled || daysMask == 0) {
            am.cancel(pi)
            return
        }

        val nextMs = computeNextStudyTriggerMillis(
            nowMs = System.currentTimeMillis(),
            daysMask = daysMask,
            baseHour = baseHour,
            baseMinute = baseMinute,
            timesPerDay = timesPerDay
        )
        if (nextMs > 0L) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMs, pi)
        }
    }

    fun computeNextStudyTriggerMillis(
        nowMs: Long,
        daysMask: Int,
        baseHour: Int,
        baseMinute: Int,
        timesPerDay: Int
    ): Long {
        if (daysMask == 0) return -1L
        val zone = ZoneId.systemDefault()
        val nowDt = LocalDateTime.now(zone)
        val today = nowDt.toLocalDate()

        // Search today + next 7 days for the earliest future slot
        for (dayOffset in 0..7) {
            val candidateDate = today.plusDays(dayOffset.toLong())
            val dayBit = 1 shl (candidateDate.dayOfWeek.value - 1) // Monday = bit 0 .. Sunday = bit 6
            if ((daysMask and dayBit) == 0) continue

            for (slot in 0 until timesPerDay) {
                val totalMinutes = baseHour * 60 + baseMinute + slot * 180 // Spaced every 3 hours
                if (totalMinutes >= 24 * 60) break
                val h = totalMinutes / 60
                val m = totalMinutes % 60
                val slotDt = LocalDateTime.of(
                    candidateDate.year,
                    candidateDate.month,
                    candidateDate.dayOfMonth,
                    h,
                    m,
                    0
                )
                val slotMs = slotDt.atZone(zone).toInstant().toEpochMilli()
                if (slotMs > nowMs + 2_000L) {
                    return slotMs
                }
            }
        }
        return -1L
    }

    @SuppressLint("MissingPermission")
    fun postStudyNotificationNow(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
        val rawLang = prefs.getString("lang", "EL")
        val s = stringsFor(if (rawLang == "EN") AppLanguage.EN else AppLanguage.EL)
        val customMsg = prefs.getString("study_rem_custom_msg", "")?.trim().orEmpty()
        val bodyText = customMsg.ifBlank { s.studyRemDefaultBody }

        val openApp = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val n = NotificationCompat.Builder(context, STUDY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(s.studyRemDefaultTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFF2563EB.toInt())
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(STUDY_NOTIF_ID, n)
        }
    }

    fun openStudyReminderInGoogleCalendar(
        context: Context,
        daysMask: Int,
        hour: Int,
        minute: Int,
        customMessage: String
    ) {
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
        val rawLang = prefs.getString("lang", "EL")
        val s = stringsFor(if (rawLang == "EN") AppLanguage.EN else AppLanguage.EL)

        val byDayCodes = listOf(
            DayOfWeek.MONDAY to "MO",
            DayOfWeek.TUESDAY to "TU",
            DayOfWeek.WEDNESDAY to "WE",
            DayOfWeek.THURSDAY to "TH",
            DayOfWeek.FRIDAY to "FR",
            DayOfWeek.SATURDAY to "SA",
            DayOfWeek.SUNDAY to "SU"
        ).mapIndexedNotNull { idx, pair ->
            if ((daysMask and (1 shl idx)) != 0) pair.second else null
        }

        val now = LocalDate.now()
        val startDt = LocalDateTime.of(now.year, now.month, now.dayOfMonth, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val startMs = startDt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endMs = startMs + 60 * 60_000L

        val title = s.studyRemDefaultTitle
        val desc = customMessage.trim().ifBlank { s.studyRemDefaultBody }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, desc)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            if (byDayCodes.isNotEmpty()) {
                putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;BYDAY=${byDayCodes.joinToString(",")}")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun eventEpochMillis(event: EventActivityEntity): Long {
        val date = LocalDate.ofEpochDay(event.dateEpochDay)
        val dt = LocalDateTime.of(
            date.year, date.month, date.dayOfMonth,
            event.hour.coerceIn(0, 23),
            event.minute.coerceIn(0, 59)
        )
        return dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun alarmPendingIntent(context: Context, eventId: Long): PendingIntent {
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            action = EventReminderReceiver.ACTION_REMIND
            putExtra(EventReminderReceiver.EXTRA_EVENT_ID, eventId)
        }
        return PendingIntent.getBroadcast(
            context,
            notifId(eventId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun studyAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            action = EventReminderReceiver.ACTION_STUDY_REMIND
        }
        return PendingIntent.getBroadcast(
            context,
            STUDY_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notifId(eventId: Long): Int = 10_000 + (eventId % 50_000).toInt()
}

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext

        if (intent.action == ACTION_STUDY_REMIND) {
            if (EventReminderScheduler.isMasterNotificationsEnabled(app)) {
                EventReminderScheduler.postStudyNotificationNow(app)
            }
            EventReminderScheduler.syncStudyReminders(app)
            return
        }

        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        if (eventId <= 0L) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TimeUpDatabase.getInstance(app).dao()
                val event = dao.getEventById(eventId) ?: return@launch

                if (intent.action == ACTION_COMPLETE) {
                    dao.updateEvent(event.copy(isCompleted = true))
                    EventReminderScheduler.cancel(app, eventId)
                    return@launch
                }

                if (event.isCompleted || !EventReminderScheduler.isMasterNotificationsEnabled(app)) return@launch

                postNotification(app, event)

                // If repeat interval is configured (e.g. every 1h / 3h / 24h), schedule next reminder
                if (event.repeatIntervalMinutes > 0) {
                    val nextMs = System.currentTimeMillis() + event.repeatIntervalMinutes * 60_000L
                    val deadlineMs = EventReminderScheduler.eventEpochMillis(event) + 24 * 3_600_000L
                    if (nextMs <= deadlineMs) {
                        EventReminderScheduler.scheduleAt(app, event.id, nextMs)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(context: Context, event: EventActivityEntity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        EventReminderScheduler.ensureChannel(context)
        val rawLang = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE).getString("lang", "EL")
        val s = stringsFor(if (rawLang == "EN") AppLanguage.EN else AppLanguage.EL)

        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = PendingIntent.getBroadcast(
            context,
            EventReminderScheduler.notifId(event.id) + 50_000,
            Intent(context, EventReminderReceiver::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(EXTRA_EVENT_ID, event.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = listOf(event.timeRange, event.location, event.notes)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { s.upcoming }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val n = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(event.title)
            .setContentText(subtitle)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFF2563EB.toInt())
            .addAction(0, "✓ ${s.markDone}", completeIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(EventReminderScheduler.notifId(event.id), n)
        }
    }

    companion object {
        const val ACTION_REMIND = "com.timeup.app.event.REMIND"
        const val ACTION_COMPLETE = "com.timeup.app.event.COMPLETE"
        const val ACTION_STUDY_REMIND = "com.timeup.app.study.REMIND"
        const val EXTRA_EVENT_ID = "event_id"
    }
}
