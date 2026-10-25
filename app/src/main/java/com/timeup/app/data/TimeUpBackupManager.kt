package com.timeup.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.timeup.app.timer.EventReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serverless, user-owned Google Drive backup & sync manager.
 *
 * Exports and imports the entire TimeUp state (Subjects, Study Logs, Period Goals,
 * Ideas, Events/Deadlines, and Preferences) as a portable JSON file (`timeup_backup.json`)
 * stored directly inside the user's personal Google Drive via Android's Storage Access
 * Framework / Google Drive Document Provider. No external server or developer database
 * ever touches the user's data, and the JSON schema is 100% compatible with a future Web app.
 */
object TimeUpBackupManager {

    suspend fun exportToUri(context: Context, dao: TimeUpDao, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            persistUriPermission(context, uri)
            val json = buildBackupJson(context, dao)
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@runCatching false

            val now = System.currentTimeMillis()
            context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("linked_drive_uri", uri.toString())
                .putLong("last_sync_ms", now)
                .apply()
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(context: Context, dao: TimeUpDao, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            persistUriPermission(context, uri)
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return@runCatching false

            restoreFromBackupJson(context, dao, raw)

            val now = System.currentTimeMillis()
            context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("linked_drive_uri", uri.toString())
                .putLong("last_sync_ms", now)
                .apply()
            true
        }.getOrDefault(false)
    }

    private fun persistUriPermission(context: Context, uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
    }

    private suspend fun buildBackupJson(context: Context, dao: TimeUpDao): String {
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)
        val root = JSONObject()
        root.put("app", "TimeUp")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val settings = JSONObject().apply {
            put("lang", prefs.getString("lang", "EL") ?: "EL")
            put("themeMode", prefs.getString("theme_mode", "LIGHT") ?: "LIGHT")
            put("defaultSubjectTargetMin", prefs.getInt("default_subject_target_min", 120))
            put("dailyTargetMin", prefs.getInt("daily_target_min", 120))
            put("weeklyTargetMin", prefs.getInt("weekly_target_min", 840))
            put("monthlyTargetMin", prefs.getInt("monthly_target_min", 3600))
            put("profileName", prefs.getString("profile_name", "") ?: "")
            put("googleEmail", prefs.getString("google_email", "") ?: "")
            put("autoSyncCalendar", prefs.getBoolean("auto_sync_calendar", false))
            put("notificationsEnabled", prefs.getBoolean("notifications_enabled", true))
            put("defaultEventRemOffset", prefs.getInt("default_event_rem_offset", 60))
            put("defaultEventRepInterval", prefs.getInt("default_event_rep_interval", 0))
            put("studyRemEnabled", prefs.getBoolean("study_rem_enabled", false))
            put("studyRemDaysMask", prefs.getInt("study_rem_days_mask", 0b1111111))
            put("studyRemHour", prefs.getInt("study_rem_hour", 17))
            put("studyRemMinute", prefs.getInt("study_rem_minute", 0))
            put("studyRemTimesPerDay", prefs.getInt("study_rem_times_per_day", 1))
            put("studyRemCustomMsg", prefs.getString("study_rem_custom_msg", "") ?: "")
        }
        root.put("settings", settings)

        val subjectsArr = JSONArray()
        dao.getAllSubjectsSnapshot().forEach { s ->
            subjectsArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("colorHex", s.colorHex)
                put("weeklyTargetMinutes", s.weeklyTargetMinutes)
            })
        }
        root.put("subjects", subjectsArr)

        val logsArr = JSONArray()
        dao.getAllStudyLogsSnapshot().forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("subjectId", l.subjectId)
                put("dateEpochDay", l.dateEpochDay)
                put("durationMinutes", l.durationMinutes)
                put("note", l.note)
                put("createdAt", l.createdAt)
            })
        }
        root.put("studyLogs", logsArr)

        val goalsArr = JSONArray()
        dao.getAllPeriodGoalsSnapshot().forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("horizon", g.horizon)
                put("periodKey", g.periodKey)
                put("isCompleted", g.isCompleted)
                put("targetMinutes", g.targetMinutes)
                if (g.linkedSubjectId != null) put("linkedSubjectId", g.linkedSubjectId)
            })
        }
        root.put("periodGoals", goalsArr)

        val ideasArr = JSONArray()
        dao.getAllIdeasSnapshot().forEach { i ->
            ideasArr.put(JSONObject().apply {
                put("id", i.id)
                put("title", i.title)
                put("description", i.description)
                put("category", i.category)
                put("horizon", i.horizon)
                put("periodKey", i.periodKey)
                put("isPinned", i.isPinned)
                put("isCompleted", i.isCompleted)
                put("createdAt", i.createdAt)
            })
        }
        root.put("ideas", ideasArr)

        val eventsArr = JSONArray()
        dao.getAllEventsSnapshot().forEach { e ->
            eventsArr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("type", e.type)
                put("dateEpochDay", e.dateEpochDay)
                put("timeRange", e.timeRange)
                put("hour", e.hour)
                put("minute", e.minute)
                put("reminderOffsetMinutes", e.reminderOffsetMinutes)
                put("repeatIntervalMinutes", e.repeatIntervalMinutes)
                put("location", e.location)
                put("notes", e.notes)
                put("isCompleted", e.isCompleted)
            })
        }
        root.put("events", eventsArr)

        return root.toString(2)
    }

    private suspend fun restoreFromBackupJson(context: Context, dao: TimeUpDao, rawJson: String) {
        val root = JSONObject(rawJson)
        val prefs = context.getSharedPreferences("timeup_prefs", Context.MODE_PRIVATE)

        root.optJSONObject("settings")?.let { st ->
            prefs.edit()
                .putString("lang", st.optString("lang", "EL"))
                .putString("theme_mode", st.optString("themeMode", "LIGHT"))
                .putInt("default_subject_target_min", st.optInt("defaultSubjectTargetMin", 120))
                .putInt("daily_target_min", st.optInt("dailyTargetMin", 120))
                .putInt("weekly_target_min", st.optInt("weeklyTargetMin", 840))
                .putInt("monthly_target_min", st.optInt("monthlyTargetMin", 3600))
                .putString("profile_name", st.optString("profileName", prefs.getString("profile_name", "") ?: ""))
                .putString("google_email", st.optString("googleEmail", prefs.getString("google_email", "") ?: ""))
                .putBoolean("auto_sync_calendar", st.optBoolean("autoSyncCalendar", false))
                .putBoolean("notifications_enabled", st.optBoolean("notificationsEnabled", true))
                .putInt("default_event_rem_offset", st.optInt("defaultEventRemOffset", 60))
                .putInt("default_event_rep_interval", st.optInt("defaultEventRepInterval", 0))
                .putBoolean("study_rem_enabled", st.optBoolean("studyRemEnabled", false))
                .putInt("study_rem_days_mask", st.optInt("studyRemDaysMask", 0b1111111))
                .putInt("study_rem_hour", st.optInt("studyRemHour", 17))
                .putInt("study_rem_minute", st.optInt("studyRemMinute", 0))
                .putInt("study_rem_times_per_day", st.optInt("studyRemTimesPerDay", 1))
                .putString("study_rem_custom_msg", st.optString("studyRemCustomMsg", ""))
                .apply()
            EventReminderScheduler.syncStudyReminders(context)
        }

        dao.deleteAllEvents()
        dao.deleteAllIdeas()
        dao.deleteAllPeriodGoals()
        dao.deleteAllStudyLogs()
        dao.deleteAllSubjects()

        root.optJSONArray("subjects")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val o = arr.getJSONObject(idx)
                dao.insertSubject(
                    SubjectEntity(
                        id = o.optLong("id", 0),
                        name = o.getString("name"),
                        colorHex = o.optLong("colorHex", 0xFF2563EB),
                        weeklyTargetMinutes = o.optInt("weeklyTargetMinutes", 120)
                    )
                )
            }
        }

        root.optJSONArray("studyLogs")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val o = arr.getJSONObject(idx)
                dao.insertStudyLog(
                    StudyLogEntity(
                        id = o.optLong("id", 0),
                        subjectId = o.getLong("subjectId"),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        durationMinutes = o.getInt("durationMinutes"),
                        note = o.optString("note", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        root.optJSONArray("periodGoals")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val o = arr.getJSONObject(idx)
                val linked = if (o.has("linkedSubjectId") && !o.isNull("linkedSubjectId")) o.getLong("linkedSubjectId") else null
                dao.insertPeriodGoal(
                    PeriodGoalEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        horizon = o.optString("horizon", TimeHorizon.WEEK.name),
                        periodKey = o.getString("periodKey"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        targetMinutes = o.optInt("targetMinutes", 0),
                        linkedSubjectId = linked
                    )
                )
            }
        }

        root.optJSONArray("ideas")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val o = arr.getJSONObject(idx)
                dao.insertIdea(
                    IdeaEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        category = o.optString("category", ""),
                        horizon = o.optString("horizon", TimeHorizon.MONTH.name),
                        periodKey = o.optString("periodKey", ""),
                        isPinned = o.optBoolean("isPinned", false),
                        isCompleted = o.optBoolean("isCompleted", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        root.optJSONArray("events")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val o = arr.getJSONObject(idx)
                val ev = EventActivityEntity(
                    id = o.optLong("id", 0),
                    title = o.getString("title"),
                    type = o.optString("type", EventType.EVENT.name),
                    dateEpochDay = o.getLong("dateEpochDay"),
                    timeRange = o.optString("timeRange", "10:00"),
                    hour = o.optInt("hour", 10),
                    minute = o.optInt("minute", 0),
                    reminderOffsetMinutes = o.optInt("reminderOffsetMinutes", 60),
                    repeatIntervalMinutes = o.optInt("repeatIntervalMinutes", 0),
                    location = o.optString("location", ""),
                    notes = o.optString("notes", ""),
                    isCompleted = o.optBoolean("isCompleted", false)
                )
                val savedId = dao.insertEvent(ev)
                EventReminderScheduler.schedule(context, ev.copy(id = savedId))
            }
        }
    }
}
