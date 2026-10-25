package com.timeup.app.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.timeup.app.MainActivity
import com.timeup.app.R
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.formatClock
import com.timeup.app.i18n.stringsFor

/**
 * Ongoing notification that shows the live stopwatch in the status bar and
 * on the lock screen. The system renders the ticking chronometer itself, so
 * it keeps counting even when the app is closed.
 */
object TimerNotifier {
    private const val CHANNEL_ID = "study_timer"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val s = stringsFor(language(context))
        val channel = NotificationChannel(CHANNEL_ID, s.notifChannel, NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun sync(context: Context, state: TimerState = TimerStore.current(context)) {
        val nm = NotificationManagerCompat.from(context)
        if (!state.isActive) {
            nm.cancel(NOTIFICATION_ID)
            return
        }
        if (!canPost(context)) return
        ensureChannel(context)

        val s = stringsFor(language(context))
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(state.subjectName)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFFF5C35.toInt())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (state.isRunning) {
            builder
                .setUsesChronometer(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis() - state.elapsedMs())
                .setContentText(s.notifRunning)
                .addAction(0, s.pause.uppercase(s.locale), action(context, TimerActionReceiver.ACTION_PAUSE, 1))
        } else {
            builder
                .setUsesChronometer(false)
                .setShowWhen(false)
                .setContentText("${s.notifPaused} · ${formatClock(state.elapsedMs())}")
                .addAction(0, s.resume.uppercase(s.locale), action(context, TimerActionReceiver.ACTION_RESUME, 2))
        }
        builder.addAction(0, s.notifStop.uppercase(s.locale), action(context, TimerActionReceiver.ACTION_FINISH, 3))

        try {
            nm.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call — nothing to do.
        }
    }

    private fun action(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, TimerActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun language(context: Context): AppLanguage {
        val raw = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE).getString("lang", "EL")
        return if (raw == "EN") AppLanguage.EN else AppLanguage.EL
    }
}
