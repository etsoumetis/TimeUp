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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object EventReminderScheduler {
    const val CHANNEL_ID = "event_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Events & Deadlines",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    fun schedule(context: Context, event: EventActivityEntity) {
        if (event.id <= 0L || event.isCompleted || event.reminderOffsetMinutes < 0) {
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

    fun notifId(eventId: Long): Int = 10_000 + (eventId % 50_000).toInt()
}

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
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

                if (event.isCompleted) return@launch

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

        val n = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(event.title)
            .setContentText(subtitle)
            .setContentIntent(openApp)
            .setAutoCancel(true)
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
        const val EXTRA_EVENT_ID = "event_id"
    }
}
