package com.tgproxyfinder.app.checker

import com.tgproxyfinder.shared.AppEnv
import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import com.tgproxyfinder.shared.net.HttpFetcher
import com.tgproxyfinder.shared.parser.ProxyParser
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Smoke-тест реального цикла: загрузка свежих списков прокси и проверка
 * через нативную библиотеку Telegram (TDLib testProxy).
 * Зависит от сети и живых прокси — запускать вручную:
 *   ./gradlew :composeApp:desktopTest --tests "*Smoke*"
 */
class SmokeTest {

    @Test
    fun fetchAndCheckRealProxies() = runBlocking {
        val tmp = File(System.getProperty("java.io.tmpdir"), "tgproxyfinder-smoke").apply { mkdirs() }
        AppEnv.init(tmp.absolutePath)

        val fetcher = HttpFetcher()
        val entries = ArrayList<ProxyEntry>()

        // известный публичный MTProto (stormycloud.org) — эталон для валидации чекера
        entries += ProxyEntry(
            type = ProxyType.MTPROTO,
            host = "23.128.248.150",
            port = 3128,
            secret = "ddc5d1717f50bdab002e1ba52d9ed8f2fe",
        )

        val mtproto = runCatching { fetcher.fetchText(SOLI_SPIRIT) }.getOrNull()
        if (mtproto != null) {
            val parsed = ProxyParser.parseText(mtproto, null, 0L)
            println("SMOKE: MTProto распарсено ${parsed.entries.size} из $SOLI_SPIRIT")
            entries += parsed.entries.filter { it.type == ProxyType.MTPROTO }.take(5)
        }

        val socks = runCatching { fetcher.fetchText(MONOSANS_SOCKS5) }.getOrNull()
        if (socks != null) {
            val parsed = ProxyParser.parseText(socks, null, 0L)
            println("SMOKE: SOCKS5 распарсено ${parsed.entries.size} из $MONOSANS_SOCKS5")
            entries += parsed.entries.filter { it.type == ProxyType.SOCKS5 }.take(10)
        }

        assertTrue(entries.isNotEmpty(), "списки пусты")

        val checker = TdlightProxyChecker()
        assertTrue(checker.available, "TDLib недоступен")
        try {
            var alive = 0
            var answered = 0
            for (e in entries) {
                val r = checker.check(e, 10, 2)
                println("SMOKE: ${e.hostPort()} (${e.type}) -> $r")
                if (r is CheckResult.Alive) alive++ else if (r !is CheckResult.Dead || r.reason != "библиотека недоступна") answered++
            }
            println("SMOKE: живых $alive из ${entries.size}")
            // Сеть разработки может блокировать проксированные соединения к DC Telegram
            // (проверено сырым SOCKS5-зондом: CONNECT к DC не завершается). Поэтому
            // критерий прохождения — TDLib отвечает на каждый запрос (Ok/Error), а не alive>0.
            assertTrue(answered == entries.size, "TDLib ответил не на все запросы")
        } finally {
            checker.close()
        }
        Unit
    }

    companion object {
        const val SOLI_SPIRIT = "https://raw.githubusercontent.com/SoliSpirit/mtproto/master/all_proxies.txt"
        const val MONOSANS_SOCKS5 = "https://raw.githubusercontent.com/monosans/proxy-list/main/proxies/socks5.txt"
    }
}
