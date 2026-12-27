package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudRoutineDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "WORK",
    val startMinute: Long = 540L,
    val endMinute: Long = 600L,
    val daysOfWeekCsv: String = "1,2,3,4,5",
    val priority: String = "MEDIUM",
    val notes: String? = null,
    val reminderEnabled: Boolean = true,
    val active: Boolean = true,
    val presetId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val routineId: String = "",
    val routineTitle: String = "",
    val category: String = "WORK",
    val dateIso: String = "",
    val scheduledStartMinute: Long = 540L,
    val scheduledEndMinute: Long = 600L,
    val status: String = "PENDING",
    val partialPercent: Long = 0L,
    val actualMinutes: Long = 0L,
    val skipReason: String? = null,
    val note: String? = null,
    val completedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPresetDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "WORK",
    val blocksJson: String = "[]",
    val activePreset: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
