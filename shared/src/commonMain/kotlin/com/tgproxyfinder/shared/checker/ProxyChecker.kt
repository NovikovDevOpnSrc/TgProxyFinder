package com.tgproxyfinder.shared.checker

import com.tgproxyfinder.shared.model.ProxyEntry

/** Результат проверки прокси. */
sealed interface CheckResult {
    data class Alive(val latencyMs: Long) : CheckResult
    data class Dead(val reason: String) : CheckResult
}

/**
 * Проверка работоспособности прокси через нативную библиотеку Telegram (TDLib).
 *
 * Реализации живут в composeApp:
 *  - desktop: TDLight (it.tdlight), TdApi.TestProxy
 *  - android: org.drinkless.tdlib.Client, TdApi.TestProxy
 */
interface ProxyChecker {
    /** Инициализация выполнена и нативная библиотека доступна. */
    val available: Boolean

    /** Проверить один прокси. Блокируется до timeoutSec + небольшая надбавка. */
    suspend fun check(entry: ProxyEntry, timeoutSec: Int, dcId: Int): CheckResult

    /** Освободить ресурсы (клиенты TDLib). Реализация по умолчанию — ничего. */
    fun close() {}
}

/** Прогресс пакетной проверки для UI. */
data class CheckProgress(
    val total: Int,
    val done: Int,
    val alive: Int,
    val dead: Int,
    val current: String,
)
