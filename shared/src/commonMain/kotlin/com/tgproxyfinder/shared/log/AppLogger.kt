package com.tgproxyfinder.shared.log

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Логгер ошибок работы программы.
 *
 * Пишет записи в файл logs/errors.log в директории данных приложения
 * (асинхронно, без блокировки вызывающего кода) и держит кольцевой буфер
 * последних записей для просмотра в UI. При превышении 2 МБ файл
 * ротируется в errors.log.1.
 */
object AppLogger {

    enum class Level { INFO, WARN, ERROR }

    data class LogRecord(
        val timeMs: Long,
        val timeFormatted: String,
        val level: Level,
        val category: String,
        val message: String,
    ) {
        fun render(): String = "$timeFormatted ${level.name.padEnd(5)} [$category] $message"
    }

    object Category {
        const val APP = "APP"
        const val FETCH = "FETCH"
        const val PARSE = "PARSE"
        const val CHECK = "CHECK"
        const val GITHUB = "GITHUB"
    }

    private const val RING_CAPACITY = 500

    private val ring = ArrayDeque<LogRecord>(RING_CAPACITY)
    private val channel = Channel<String>(Channel.UNLIMITED)
    private var started = false
    private val lock = Any()

    /** Собственный scope drain-корутины: лог живёт дольше любой модели/экрана. */
    private val drainScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Копия кольцевого буфера (старые -> новые). */
    val records: List<LogRecord>
        get() = synchronized(lock) { ring.toList() }

    /** Путь к файлу лога (или null, если окружение ещё не инициализировано). */
    val logFilePath: String? get() = LogFileSupport.logFilePath()

    /** Полный текст лога: файл + записи текущей сессии из буфера. */
    fun exportText(): String {
        val fileText = LogFileSupport.readLogText()
        val sessionText = records.joinToString("\n") { it.render() }
        return buildString {
            if (fileText.isNotEmpty()) {
                append("=== errors.log (файл) ===\n")
                append(fileText)
                if (!fileText.endsWith("\n")) append('\n')
            }
            append("\n=== текущая сессия ===\n")
            append(sessionText)
        }
    }

    fun start(scope: CoroutineScope) {
        synchronized(lock) {
            if (started) return
            started = true
        }
        drainScope.launch {
            for (line in channel) {
                try {
                    LogFileSupport.appendLine(line)
                } catch (_: Exception) {
                    // лог не должен ломать приложение
                }
            }
        }
    }

    fun info(category: String, message: String) = write(Level.INFO, category, message)
    fun warn(category: String, message: String, throwable: Throwable? = null) =
        write(Level.WARN, category, message, throwable)
    fun error(category: String, message: String, throwable: Throwable? = null) =
        write(Level.ERROR, category, message, throwable)

    private fun write(level: Level, category: String, message: String, throwable: Throwable? = null) {
        val now = currentMillis()
        val text = buildString {
            append(message)
            if (throwable != null) {
                append(" :: ")
                append(throwable::class.simpleName)
                append(": ")
                append(throwable.message)
            }
        }
        val record = LogRecord(now, formatTimestamp(now), level, category, text)
        synchronized(lock) {
            if (ring.size == RING_CAPACITY) ring.removeFirst()
            ring.addLast(record)
        }
        if (level != Level.INFO) {
            channel.trySend(record.render())
        }
    }
}

/** Платформенные файловые операции для лога. */
internal expect object LogFileSupport {
    /** Абсолютный путь к logs/errors.log либо null, если AppEnv не инициализирован. */
    fun logFilePath(): String?

    /** Дописать строку в errors.log с ротацией при 2 МБ. */
    fun appendLine(line: String)

    /** Прочитать текст errors.log (пустая строка при отсутствии). */
    fun readLogText(): String
}

/** Локальное время в формате yyyy-MM-dd HH:mm:ss. */
internal expect fun formatTimestamp(timeMs: Long): String

/** Текущее время в миллисекундах. */
internal expect fun currentMillis(): Long
