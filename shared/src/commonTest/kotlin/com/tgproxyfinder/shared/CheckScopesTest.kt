package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.checker.CheckScopes
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CheckScopesTest {

    private val now = 1_700_000_000_000L

    private fun entry(lastCheckAt: Long?): ProxyEntry = ProxyEntry(
        type = ProxyType.SOCKS5,
        host = "h.example.com",
        port = 1080,
        lastCheckAt = lastCheckAt,
    )

    @Test
    fun uncheckedExcludesChecked() {
        val list = listOf(entry(null), entry(now - 60_000), entry(null))
        val result = CheckScopes.unchecked(list)
        assertEquals(2, result.size)
        assertTrue(result.all { it.lastCheckAt == null })
    }

    @Test
    fun skipRecentDisabled() {
        val list = listOf(entry(now), entry(null))
        assertEquals(list, CheckScopes.skipRecent(list, 0, now))
    }

    @Test
    fun skipRecentByMinutes() {
        val fresh = entry(now - 5 * 60_000)      // проверен 5 минут назад
        val stale = entry(now - 30 * 60_000)     // проверен 30 минут назад
        val never = entry(null)
        val list = listOf(fresh, stale, never)

        // порог 10 минут: свежепроверенный пропускается, старый и непроверенный идут
        val result10 = CheckScopes.skipRecent(list, 10, now)
        assertEquals(listOf(stale, never), result10)

        // порог 2 минуты: оба проверенных старше порога, ничего не пропускается
        val result2 = CheckScopes.skipRecent(list, 2, now)
        assertEquals(list, result2)

        // порог 60 минут: оба проверенных свежее порога, идёт только непроверенный
        val result60 = CheckScopes.skipRecent(list, 60, now)
        assertEquals(listOf(never), result60)
    }

    @Test
    fun allReturnsSame() {
        val list = listOf(entry(null), entry(1L))
        assertEquals(list, CheckScopes.all(list))
    }
}
