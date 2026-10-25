package com.timeup.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeUpDao {

    // --- Subjects ---
    @Query("SELECT * FROM subjects ORDER BY id ASC")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun getSubjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Delete
    suspend fun deleteSubject(subject: SubjectEntity)

    @Query("DELETE FROM study_logs WHERE subjectId = :subjectId")
    suspend fun deleteLogsForSubject(subjectId: Long)

    // --- Study Logs ---
    @Query("SELECT * FROM study_logs ORDER BY dateEpochDay DESC, createdAt DESC")
    fun getAllStudyLogs(): Flow<List<StudyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyLog(log: StudyLogEntity): Long

    @Delete
    suspend fun deleteStudyLog(log: StudyLogEntity)

    // --- Period Goals (Day / Week / Month / Year) ---
    @Query("SELECT * FROM period_goals ORDER BY isCompleted ASC, id DESC")
    fun getAllPeriodGoals(): Flow<List<PeriodGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodGoal(goal: PeriodGoalEntity): Long

    @Update
    suspend fun updatePeriodGoal(goal: PeriodGoalEntity)

    @Delete
    suspend fun deletePeriodGoal(goal: PeriodGoalEntity)

    // --- Ideas (Day / Week / Month / Year) ---
    @Query("SELECT * FROM ideas ORDER BY isPinned DESC, isCompleted ASC, createdAt DESC")
    fun getAllIdeas(): Flow<List<IdeaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdea(idea: IdeaEntity): Long

    @Update
    suspend fun updateIdea(idea: IdeaEntity)

    @Delete
    suspend fun deleteIdea(idea: IdeaEntity)

    // --- Conferences, Events & Activities ---
    @Query("SELECT * FROM events_activities ORDER BY isCompleted ASC, dateEpochDay ASC")
    fun getAllEvents(): Flow<List<EventActivityEntity>>

    @Query("SELECT * FROM events_activities WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): EventActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventActivityEntity): Long

    @Update
    suspend fun updateEvent(event: EventActivityEntity)

    @Delete
    suspend fun deleteEvent(event: EventActivityEntity)

    // --- Cloud Backup / Restore Snapshots ---
    @Query("SELECT * FROM subjects ORDER BY id ASC")
    suspend fun getAllSubjectsSnapshot(): List<SubjectEntity>

    @Query("SELECT * FROM study_logs ORDER BY id ASC")
    suspend fun getAllStudyLogsSnapshot(): List<StudyLogEntity>

    @Query("SELECT * FROM period_goals ORDER BY id ASC")
    suspend fun getAllPeriodGoalsSnapshot(): List<PeriodGoalEntity>

    @Query("SELECT * FROM ideas ORDER BY id ASC")
    suspend fun getAllIdeasSnapshot(): List<IdeaEntity>

    @Query("SELECT * FROM events_activities ORDER BY id ASC")
    suspend fun getAllEventsSnapshot(): List<EventActivityEntity>

    @Query("DELETE FROM subjects")
    suspend fun deleteAllSubjects()

    @Query("DELETE FROM study_logs")
    suspend fun deleteAllStudyLogs()

    @Query("DELETE FROM period_goals")
    suspend fun deleteAllPeriodGoals()

    @Query("DELETE FROM ideas")
    suspend fun deleteAllIdeas()

    @Query("DELETE FROM events_activities")
    suspend fun deleteAllEvents()
}
