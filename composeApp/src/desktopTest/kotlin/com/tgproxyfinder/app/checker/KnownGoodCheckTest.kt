package com.tgproxyfinder.app.checker

import com.tgproxyfinder.shared.AppEnv
import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.parser.ProxyParser
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Проверка прокси, подтверждённо рабочих пользователем (через сам Telegram),
 * нашим TDLib-чекером. Запуск вручную:
 *   ./gradlew :composeApp:desktopTest --tests "*KnownGood*"
 */
class KnownGoodCheckTest {

    private val links = listOf(
        "https://t.me/proxy?server=gram.blog&port=853&secret=ee695c0e4188358e4ebb6d7a489185f6a96d742e6772616d2e796f75",
        "https://t.me/proxy?server=akenai.tg&port=853&secret=ee54ce330e4690cc297d2b031ff3f288b06d742e616b656e61692e636c69636b",
        "https://t.me/proxy?server=mtproxygram.lol&port=853&secret=ee608f40eb7d1aad1fbc6405c5ed2669616d742e6d7470726f78796772616d2e6f6e6c696e65",
        "https://t.me/proxy?server=kamipo69.p.lite64.xyz&port=443&secret=ee425883d8e3a1cf13ce05b6881d0c0b416c69746536342e73697465",
        "https://t.me/proxy?server=signal.mtp.mom&port=443&secret=eeb18bb8c019bf022611a46377e3f0262a6c69746536342e73697465",
        "https://t.me/proxy?server=ultra.mishutkin.click&port=443&secret=eed02e349163d9ea4376a2ae6a94fc550b64726976652e676f6f676c652e636f6d",
    )

    @Test
    fun checkKnownWorking() = runBlocking {
        val tmp = File(System.getProperty("java.io.tmpdir"), "tgproxyfinder-smoke").apply { mkdirs() }
        AppEnv.init(tmp.absolutePath)

        val entries = links.map { link ->
            val e = ProxyParser.parseLine(link)
            assertNotNull(e, "не распарсилась ссылка: $link")
            e
        }

        val checker = TdlightProxyChecker()
        assertTrue(checker.available, "TDLib недоступен")
        try {
            var alive = 0
            for (e in entries) {
                val r = checker.check(e, 10, 2)
                println("KNOWN: ${e.hostPort()} -> $r")
                if (r is CheckResult.Alive) alive++
            }
            println("KNOWN: ИТОГ живых $alive из ${entries.size}")
        } finally {
            checker.close()
        }
        Unit
    }
}
