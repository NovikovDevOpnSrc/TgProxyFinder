package com.tgproxyfinder.shared.checker

import com.tgproxyfinder.shared.model.ProxyEntry

/**
 * Области выбора прокси для повторной проверки.
 * Прокси считается «проверенным», если у него заполнен lastCheckAt.
 */
object CheckScopes {

    /** Все кандидаты без исключений. */
    fun all(candidates: List<ProxyEntry>): List<ProxyEntry> = candidates

    /** Только ни разу не проверенные (lastCheckAt == null). */
    fun unchecked(candidates: List<ProxyEntry>): List<ProxyEntry> =
        candidates.filter { it.lastCheckAt == null }

    /**
     * Все, кроме проверенных в последние [withinMin] минут.
     * [withinMin] <= 0 — без ограничения по времени (все кандидаты).
     * Никогда не проверенные всегда включаются.
     */
    fun skipRecent(candidates: List<ProxyEntry>, withinMin: Int, nowMs: Long): List<ProxyEntry> {
        if (withinMin <= 0) return candidates
        val threshold = nowMs - withinMin * 60_000L
        return candidates.filter { it.lastCheckAt == null || it.lastCheckAt <= threshold }
    }
}
