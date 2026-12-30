package com.nurra.islamic.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class LogLevel {
    DEBUG, INFO, WARNING, ERROR
}

data class NurraLogEntry(
    val id: Long,
    val timestamp: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
)

object NurraLogger {

    private const val MAX_MEMORY_LOGS = 1000
    private const val MAX_FILE_SIZE_BYTES = 500 * 1024L // 500 KB file rotation limit

    private val logList = mutableListOf<NurraLogEntry>()
    private val _logsState = MutableStateFlow<List<NurraLogEntry>>(emptyList())
    val logsState: StateFlow<List<NurraLogEntry>> = _logsState.asStateFlow()

    private var appContext: Context? = null
    private var counter = 0L

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = File(appContext!!.filesDir, "nurra_app_logs.txt")
                if (file.exists() && file.length() > 0) {
                    val lines = file.readLines(Charsets.UTF_8).takeLast(MAX_MEMORY_LOGS)
                    val parsed = mutableListOf<NurraLogEntry>()
                    lines.forEach { line ->
                        val parts = line.split(" | ", limit = 4)
                        if (parts.size == 4) {
                            val time = parts[0].toLongOrNull() ?: System.currentTimeMillis()
                            val lvl = try { LogLevel.valueOf(parts[1]) } catch (_: Exception) { LogLevel.INFO }
                            val tag = parts[2]
                            val msg = parts[3].replace("\\n", "\n")
                            parsed.add(NurraLogEntry(++counter, time, lvl, tag, msg))
                        }
                    }
                    synchronized(logList) {
                        logList.clear()
                        logList.addAll(parsed)
                        _logsState.value = logList.toList()
                    }
                }
            } catch (e: Exception) {
                Log.e("NurraLogger", "Failed to load log history: ${e.message}")
            }
        }
    }

    fun d(tag: String, message: String) {
        try { Log.d(tag, message) } catch (_: Throwable) {}
        log(LogLevel.DEBUG, tag, message)
    }

    fun i(tag: String, message: String) {
        try { Log.i(tag, message) } catch (_: Throwable) {}
        log(LogLevel.INFO, tag, message)
    }

    fun w(tag: String, message: String) {
        try { Log.w(tag, message) } catch (_: Throwable) {}
        log(LogLevel.WARNING, tag, message)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val fullMsg = if (throwable != null) "$message\n${throwable.stackTraceToString()}" else message
        try { Log.e(tag, fullMsg) } catch (_: Throwable) {}
        log(LogLevel.ERROR, tag, fullMsg)
    }

    private fun log(level: LogLevel, tag: String, message: String) {
        val entry = NurraLogEntry(
            id = ++counter,
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message
        )

        synchronized(logList) {
            logList.add(entry)
            if (logList.size > MAX_MEMORY_LOGS) {
                logList.removeAt(0)
            }
            _logsState.value = logList.toList()
        }

        appContext?.let { ctx ->
            CoroutineScope(Dispatchers.IO).launch {
                appendToFile(ctx, entry)
            }
        }
    }

    private fun appendToFile(context: Context, entry: NurraLogEntry) {
        try {
            val file = File(context.filesDir, "nurra_app_logs.txt")
            if (file.exists() && file.length() > MAX_FILE_SIZE_BYTES) {
                val oldFile = File(context.filesDir, "nurra_app_logs.old")
                if (oldFile.exists()) oldFile.delete()
                file.renameTo(oldFile)
            }

            val line = "${entry.timestamp} | ${entry.level.name} | ${entry.tag} | ${entry.message.replace("\n", "\\n")}\n"
            FileOutputStream(file, true).use { out ->
                out.write(line.toByteArray(Charsets.UTF_8))
            }
        } catch (_: Exception) {}
    }

    fun clearLogs() {
        synchronized(logList) {
            logList.clear()
            _logsState.value = emptyList()
        }
        appContext?.let { ctx ->
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val file = File(ctx.filesDir, "nurra_app_logs.txt")
                    if (file.exists()) file.delete()
                    val oldFile = File(ctx.filesDir, "nurra_app_logs.old")
                    if (oldFile.exists()) oldFile.delete()
                } catch (_: Exception) {}
            }
        }
    }
}
