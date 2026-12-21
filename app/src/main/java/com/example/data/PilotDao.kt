package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PilotDao {
    // Task History
    @Query("SELECT * FROM task_history ORDER BY timestampMs DESC LIMIT 100")
    fun observeTasks(): Flow<List<TaskHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskHistoryEntity): Long

    @Query("UPDATE task_history SET summary = :summary, stepsSummary = :stepsSummary, status = :status WHERE id = :id")
    suspend fun updateTask(id: Long, summary: String, stepsSummary: String, status: String)

    @Query("DELETE FROM task_history WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM task_history")
    suspend fun clearAllTasks()

    // Macros
    @Query("SELECT * FROM macros ORDER BY id ASC")
    fun observeMacros(): Flow<List<MacroEntity>>

    @Query("SELECT COUNT(*) FROM macros")
    suspend fun countMacros(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMacro(macro: MacroEntity)

    @Query("DELETE FROM macros WHERE id = :id")
    suspend fun deleteMacro(id: Long)

    // Safety Logs
    @Query("SELECT * FROM safety_logs ORDER BY timestampMs DESC LIMIT 200")
    fun observeSafetyLogs(): Flow<List<SafetyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafetyLog(log: SafetyLogEntity)

    @Query("DELETE FROM safety_logs")
    suspend fun clearSafetyLogs()

    // App Profiles
    @Query("SELECT * FROM app_profiles ORDER BY displayName ASC")
    fun observeAppProfiles(): Flow<List<AppProfileEntity>>

    @Query("SELECT COUNT(*) FROM app_profiles")
    suspend fun countAppProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppProfile(profile: AppProfileEntity)

    @Query("DELETE FROM app_profiles WHERE packageName = :packageName")
    suspend fun deleteAppProfile(packageName: String)

    // Context Memory
    @Query("SELECT * FROM context_memory ORDER BY category ASC, keyLabel ASC")
    fun observeContextMemory(): Flow<List<ContextMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContextMemory(entry: ContextMemoryEntity)

    @Query("DELETE FROM context_memory WHERE id = :id")
    suspend fun deleteContextMemory(id: Long)
}
