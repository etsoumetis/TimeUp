package com.timeup.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TimeHorizon {
    DAY,
    WEEK,
    MONTH,
    YEAR
}

enum class EventType {
    CONFERENCE,
    EVENT,
    ACTIVITY,
    DEADLINE
}

/**
 * Represents a course or subject (e.g., "Λογισμός / Calculus") with a weekly target in minutes.
 */
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF4F46E5,
    val weeklyTargetMinutes: Int = 120 // Default: 2 hours per week
)

/**
 * Represents a logged study session for a specific subject on a specific date.
 * Automatically contributes to:
 * 1) The General Daily Study Goal for that date
 * 2) The Subject's Weekly Study Goal for that ISO week
 * 3) The General Weekly & Monthly Study Totals
 */
@Entity(tableName = "study_logs")
data class StudyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val dateEpochDay: Long, // LocalDate.toEpochDay()
    val durationMinutes: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Custom goals/tasks organized in the Day / Week / Month / Year system.
 * Can optionally be linked to study minutes (general or specific subject) for auto-completion,
 * or manually checked off.
 */
@Entity(tableName = "period_goals")
data class PeriodGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val horizon: String, // DAY, WEEK, MONTH, YEAR
    val periodKey: String, // e.g., "2026-10-25", "2026-W43", "2026-10", "2026"
    val isCompleted: Boolean = false,
    val targetMinutes: Int = 0, // If > 0, auto-ticks when study minutes in that period reach targetMinutes
    val linkedSubjectId: Long? = null
)

/**
 * Ideas, thoughts, and plans organized by Day, Week, Month, or Year.
 */
@Entity(tableName = "ideas")
data class IdeaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Project",
    val horizon: String = TimeHorizon.MONTH.name, // DAY, WEEK, MONTH, YEAR
    val periodKey: String = "", // e.g. "2026-10", "2026"
    val isPinned: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Conferences, Events, Extracurricular Activities, and Deadlines.
 */
@Entity(tableName = "events_activities")
data class EventActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String = EventType.CONFERENCE.name, // CONFERENCE, EVENT, ACTIVITY, DEADLINE
    val dateEpochDay: Long, // LocalDate.toEpochDay()
    val timeRange: String = "10:00",
    val hour: Int = 10,
    val minute: Int = 0,
    val reminderOffsetMinutes: Int = 60, // -1 = none, 0 = on time, 15, 60, 1440 (1 day), 2880 (2 days)
    val repeatIntervalMinutes: Int = 0,  // 0 = once, 60 = every 1h, 180 = every 3h, 1440 = daily
    val location: String = "",
    val notes: String = "",
    val isCompleted: Boolean = false
)
