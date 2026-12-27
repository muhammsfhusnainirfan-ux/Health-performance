package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.RoutineBlock
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object ExportUtils {

    fun buildCsv(logs: List<RoutineLog>): String {
        val sb = StringBuilder()
        sb.appendLine("date,routine_title,category,scheduled_start,scheduled_end,status,partial_percent,actual_minutes,score_percent,skip_reason,note")
        logs.sortedWith(compareByDescending<RoutineLog> { it.dateIso }.thenBy { it.scheduledStartMinute }).forEach { log ->
            sb.appendLine(
                listOf(
                    csvEscape(log.dateIso),
                    csvEscape(log.routineTitle),
                    csvEscape(log.category.label),
                    csvEscape(DateUtils.formatMinuteOfDay(log.scheduledStartMinute)),
                    csvEscape(DateUtils.formatMinuteOfDay(log.scheduledEndMinute)),
                    csvEscape(log.status.label),
                    log.partialPercent.toString(),
                    log.actualMinutes.toString(),
                    log.scorePercent.toString(),
                    csvEscape(log.skipReason?.label.orEmpty()),
                    csvEscape(log.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildJson(
        routines: List<RoutineBlock>,
        presets: List<RoutinePreset>,
        logs: List<RoutineLog>
    ): String {
        val root = JSONObject()
        root.put("app", "RoutinePulse")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val routinesArr = JSONArray()
        routines.forEach { r ->
            routinesArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("category", r.category.name)
                put("startMinute", r.startMinute)
                put("endMinute", r.endMinute)
                put("daysOfWeek", JSONArray(r.daysOfWeek))
                put("priority", r.priority.name)
                put("notes", r.notes)
                put("reminderEnabled", r.reminderEnabled)
                put("active", r.active)
                put("presetId", r.presetId ?: JSONObject.NULL)
            })
        }
        root.put("routines", routinesArr)

        val presetsArr = JSONArray()
        presets.forEach { p ->
            val blocksArr = JSONArray()
            p.blocks.forEach { b ->
                blocksArr.put(JSONObject().apply {
                    put("title", b.title)
                    put("category", b.category.name)
                    put("startMinute", b.startMinute)
                    put("endMinute", b.endMinute)
                    put("daysOfWeek", JSONArray(b.daysOfWeek))
                    put("priority", b.priority.name)
                    put("reminderEnabled", b.reminderEnabled)
                    put("notes", b.notes)
                })
            }
            presetsArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("description", p.description)
                put("iconKey", p.iconKey)
                put("isActive", p.isActive)
                put("blocks", blocksArr)
            })
        }
        root.put("presets", presetsArr)

        val logsArr = JSONArray()
        logs.forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("routineId", l.routineId)
                put("routineTitle", l.routineTitle)
                put("category", l.category.name)
                put("dateIso", l.dateIso)
                put("scheduledStartMinute", l.scheduledStartMinute)
                put("scheduledEndMinute", l.scheduledEndMinute)
                put("status", l.status.name)
                put("partialPercent", l.partialPercent)
                put("actualMinutes", l.actualMinutes)
                put("scorePercent", l.scorePercent)
                put("skipReason", l.skipReason?.name ?: JSONObject.NULL)
                put("note", l.note)
            })
        }
        root.put("logs", logsArr)

        return root.toString(2)
    }

    fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            "\"$escaped\""
        } else escaped
    }
}
