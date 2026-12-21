package com.example.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Authenticated cloud sync repository for Pilot tasks, macros, and non-sensitive memories.
 * Always initializes FirebaseFirestore with R.string.firestore_database_id (never default DB).
 */
class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Bulut senkronizasyonu için Google ile giriş yapın.")

    fun observeTasks(uid: String): Flow<List<CloudTask>> = flow {
        require(uid.isNotBlank()) { "UID boş olamaz." }
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMacros(uid: String): Flow<List<CloudMacro>> = flow {
        require(uid.isNotBlank()) { "UID boş olamaz." }
        val path = "users/$uid/macros"
        emitAll(
            db.collection("users").document(uid).collection("macros")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMacro::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTask(command: String, summary: String, stepsSummary: String, status: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val safeStatus = if (status in setOf("RUNNING", "SUCCESS", "CANCELLED", "FAILED")) status else "RUNNING"
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "command" to command.trim().take(1000).ifEmpty { "Komut" },
                "summary" to summary.take(2000),
                "stepsSummary" to stepsSummary.take(3000),
                "status" to safeStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(taskId: String, summary: String, stepsSummary: String, status: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID boş olamaz." }
            val safeStatus = if (status in setOf("RUNNING", "SUCCESS", "CANCELLED", "FAILED")) status else "SUCCESS"
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "summary" to summary.take(2000),
                    "stepsSummary" to stepsSummary.take(3000),
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMacro(name: String, triggerPhrase: String, commandPrompt: String, iconName: String = "bolt"): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("macros").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(80),
                "triggerPhrase" to triggerPhrase.trim().take(120),
                "commandPrompt" to commandPrompt.trim().take(1000),
                "iconName" to iconName.take(32).ifBlank { "bolt" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMemory(keyLabel: String, valueText: String, category: String = "Kişi"): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("memories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "keyLabel" to keyLabel.trim().take(100),
                "valueText" to valueText.trim().take(500),
                "category" to category.trim().take(40).ifBlank { "Kişi" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collection/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection(collection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
