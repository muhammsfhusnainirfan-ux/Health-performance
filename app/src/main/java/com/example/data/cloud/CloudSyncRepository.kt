package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.RoutineRepository
import com.example.data.local.decodePresetBlocks
import com.example.data.local.encodePresetBlocks
import com.example.model.CheckInStatus
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import com.example.model.RoutinePriority
import com.example.model.SkipReason
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudBackupSummary(
    val routinesCount: Int,
    val logsCount: Int,
    val presetsCount: Int,
    val timestampMillis: Long
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Please sign in with Google to use cloud backup." }
        return uid
    }

    suspend fun backupToCloud(
        routines: List<RoutineBlock>,
        presets: List<RoutinePreset>,
        logs: List<RoutineLog>
    ): Result<CloudBackupSummary> {
        var currentPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)

            val existingRoutineIds = userDoc.collection("routines").get().await().documents.map { it.id }.toSet()
            val existingPresetIds = userDoc.collection("presets").get().await().documents.map { it.id }.toSet()
            val existingLogIds = userDoc.collection("logs").get().await().documents.map { it.id }.toSet()

            // Backup presets
            presets.forEach { preset ->
                val docId = RoutineRepository.sanitizeId(preset.id)
                val ref = userDoc.collection("presets").document(docId)
                currentPath = ref.path
                val basePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to preset.name.trim().take(80).ifBlank { "Preset" },
                    "description" to preset.description.trim().take(300),
                    "iconKey" to preset.iconKey.take(32).ifBlank { "WORK" },
                    "blocksJson" to encodePresetBlocks(preset.blocks).take(16000),
                    "activePreset" to preset.isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingPresetIds) {
                    val updateMap = basePayload.filterKeys { it != "userId" }.filterValues { it != null }
                    ref.update(updateMap).await()
                } else {
                    basePayload["createdAt"] = FieldValue.serverTimestamp()
                    @Suppress("UNCHECKED_CAST")
                    ref.set(basePayload.filterValues { it != null } as Map<String, Any>).await()
                }
            }

            // Backup routines
            routines.forEach { routine ->
                val docId = RoutineRepository.sanitizeId(routine.id)
                val ref = userDoc.collection("routines").document(docId)
                currentPath = ref.path
                val safeStart = routine.startMinute.coerceIn(0, 1425)
                val safeEnd = routine.endMinute.coerceIn(safeStart + 15, 1440)
                val basePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to routine.title.trim().take(120).ifBlank { "Routine" },
                    "category" to routine.category.name,
                    "startMinute" to safeStart,
                    "endMinute" to safeEnd,
                    "daysOfWeekCsv" to routine.daysOfWeek.filter { it in 1..7 }.distinct().sorted().joinToString(",").take(32),
                    "priority" to routine.priority.name,
                    "notes" to routine.notes.trim().take(500).ifBlank { null },
                    "reminderEnabled" to routine.reminderEnabled,
                    "active" to routine.active,
                    "presetId" to routine.presetId?.take(128)?.ifBlank { null },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingRoutineIds) {
                    val updateMap = basePayload.filterKeys { it != "userId" }.filterValues { it != null }
                    ref.update(updateMap).await()
                } else {
                    basePayload["createdAt"] = FieldValue.serverTimestamp()
                    @Suppress("UNCHECKED_CAST")
                    ref.set(basePayload.filterValues { it != null } as Map<String, Any>).await()
                }
            }

            // Backup logs
            logs.take(300).forEach { log ->
                val docId = RoutineRepository.sanitizeId(log.id)
                val ref = userDoc.collection("logs").document(docId)
                currentPath = ref.path
                val safeStart = log.scheduledStartMinute.coerceIn(0, 1425)
                val safeEnd = log.scheduledEndMinute.coerceIn(safeStart + 15, 1440)
                val basePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "routineId" to RoutineRepository.sanitizeId(log.routineId),
                    "routineTitle" to log.routineTitle.trim().take(120).ifBlank { "Routine" },
                    "category" to log.category.name,
                    "dateIso" to log.dateIso.take(10),
                    "scheduledStartMinute" to safeStart,
                    "scheduledEndMinute" to safeEnd,
                    "status" to log.status.name,
                    "partialPercent" to log.partialPercent.coerceIn(0, 100),
                    "actualMinutes" to log.actualMinutes.coerceIn(0, 1440),
                    "skipReason" to log.skipReason?.name,
                    "note" to log.note.trim().take(500).ifBlank { null },
                    "completedAtMillis" to log.completedAtMillis?.takeIf { it >= 0L },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingLogIds) {
                    val updateMap = basePayload.filterKeys { it != "userId" }.filterValues { it != null }
                    ref.update(updateMap).await()
                } else {
                    basePayload["createdAt"] = FieldValue.serverTimestamp()
                    @Suppress("UNCHECKED_CAST")
                    ref.set(basePayload.filterValues { it != null } as Map<String, Any>).await()
                }
            }

            Result.success(
                CloudBackupSummary(
                    routinesCount = routines.size,
                    logsCount = logs.take(300).size,
                    presetsCount = presets.size,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloud(): Result<Triple<List<RoutineBlock>, List<RoutinePreset>, List<RoutineLog>>> {
        var currentPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)

            currentPath = "users/$uid/routines"
            val routinesSnap = userDoc.collection("routines").get().await()
            val routines = routinesSnap.toObjects(
                CloudRoutineDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { doc ->
                val updatedMillis = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                val createdMillis = doc.createdAt?.toDate()?.time ?: updatedMillis
                RoutineBlock(
                    id = doc.id,
                    title = doc.title,
                    category = RoutineCategory.fromName(doc.category),
                    startMinute = doc.startMinute.toInt().coerceIn(0, 1425),
                    endMinute = doc.endMinute.toInt().coerceIn(doc.startMinute.toInt() + 15, 1440),
                    daysOfWeek = doc.daysOfWeekCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 },
                    priority = RoutinePriority.fromName(doc.priority),
                    notes = doc.notes.orEmpty(),
                    reminderEnabled = doc.reminderEnabled,
                    active = doc.active,
                    presetId = doc.presetId,
                    createdAtMillis = createdMillis,
                    updatedAtMillis = updatedMillis
                )
            }

            currentPath = "users/$uid/presets"
            val presetsSnap = userDoc.collection("presets").get().await()
            val presets = presetsSnap.toObjects(
                CloudPresetDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { doc ->
                val updatedMillis = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                val createdMillis = doc.createdAt?.toDate()?.time ?: updatedMillis
                RoutinePreset(
                    id = doc.id,
                    name = doc.name,
                    description = doc.description,
                    iconKey = doc.iconKey,
                    blocks = decodePresetBlocks(doc.blocksJson),
                    isActive = doc.activePreset,
                    createdAtMillis = createdMillis,
                    updatedAtMillis = updatedMillis
                )
            }

            currentPath = "users/$uid/logs"
            val logsSnap = userDoc.collection("logs").get().await()
            val logs = logsSnap.toObjects(
                CloudLogDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { doc ->
                val updatedMillis = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                RoutineLog(
                    id = doc.id,
                    routineId = doc.routineId,
                    routineTitle = doc.routineTitle,
                    category = RoutineCategory.fromName(doc.category),
                    dateIso = doc.dateIso,
                    scheduledStartMinute = doc.scheduledStartMinute.toInt().coerceIn(0, 1425),
                    scheduledEndMinute = doc.scheduledEndMinute.toInt().coerceIn(doc.scheduledStartMinute.toInt() + 15, 1440),
                    status = CheckInStatus.fromName(doc.status),
                    partialPercent = doc.partialPercent.toInt().coerceIn(0, 100),
                    actualMinutes = doc.actualMinutes.toInt().coerceAtLeast(0),
                    skipReason = SkipReason.fromName(doc.skipReason),
                    note = doc.note.orEmpty(),
                    completedAtMillis = doc.completedAtMillis,
                    updatedAtMillis = updatedMillis
                )
            }

            Result.success(Triple(routines, presets, logs))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }
}
