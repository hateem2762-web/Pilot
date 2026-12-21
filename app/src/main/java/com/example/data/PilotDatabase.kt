package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskHistoryEntity::class,
        MacroEntity::class,
        SafetyLogEntity::class,
        AppProfileEntity::class,
        ContextMemoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PilotDatabase : RoomDatabase() {
    abstract fun pilotDao(): PilotDao

    companion object {
        @Volatile
        private var instance: PilotDatabase? = null

        fun getInstance(context: Context): PilotDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PilotDatabase::class.java,
                    "pilot_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
