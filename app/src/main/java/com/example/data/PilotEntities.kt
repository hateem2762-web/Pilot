package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_history")
data class TaskHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val summary: String,
    val stepsSummary: String,
    val status: String, // SUCCESS, CANCELLED, FAILED, RUNNING
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerPhrase: String,
    val commandPrompt: String,
    val iconName: String = "bolt"
)

@Entity(tableName = "safety_logs")
data class SafetyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolName: String,
    val riskLevel: String,
    val decision: String, // ALLOWED, APPROVED, REJECTED, BLOCKED_SENSITIVE
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_profiles")
data class AppProfileEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val behaviorHint: String,
    val isTrusted: Boolean = false
)

@Entity(tableName = "context_memory")
data class ContextMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyLabel: String,
    val valueText: String,
    val category: String = "Kişi" // Kişi, Tercih, Kısayol
)
