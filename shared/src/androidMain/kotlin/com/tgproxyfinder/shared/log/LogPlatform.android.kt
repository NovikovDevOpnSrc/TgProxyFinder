package com.tgproxyfinder.shared.log

import android.os.Build
import com.tgproxyfinder.shared.dataFileOf
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

internal actual fun formatTimestamp(timeMs: Long): String =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(timeMs), ZoneId.systemDefault()).format(FORMAT)

internal actual fun currentMillis(): Long = System.currentTimeMillis()

internal actual object LogFileSupport {
    private const val MAX_BYTES = 2L * 1024 * 1024

    actual fun logFilePath(): String? = dataFileOf("logs/errors.log")?.absolutePath

    actual fun appendLine(line: String) {
        val f = dataFileOf("logs/errors.log") ?: return
        f.parentFile?.mkdirs()
        if (f.exists() && f.length() > MAX_BYTES) {
            val rotated = File(f.parentFile, "errors.log.1")
            rotated.delete()
            f.renameTo(rotated)
        }
        f.appendText(if (line.endsWith("\n")) line else line + "\n")
    }

    actual fun readLogText(): String = try {
        val f = dataFileOf("logs/errors.log")
        val rotated = dataFileOf("logs/errors.log.1")
        buildString {
            rotated?.takeIf { it.isFile }?.let {
                append(it.readText())
                if (!endsWith("\n")) append('\n')
                append("--- ротация ---\n")
            }
            f?.takeIf { it.isFile }?.let { append(it.readText()) }
        }
    } catch (_: Exception) {
        ""
    }
}
