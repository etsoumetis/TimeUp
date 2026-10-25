package com.timeup.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SubjectEntity::class,
        StudyLogEntity::class,
        PeriodGoalEntity::class,
        IdeaEntity::class,
        EventActivityEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TimeUpDatabase : RoomDatabase() {
    abstract fun dao(): TimeUpDao

    companion object {
        @Volatile
        private var INSTANCE: TimeUpDatabase? = null

        fun getInstance(context: Context): TimeUpDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TimeUpDatabase::class.java,
                    "timeup_offline_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
