package com.tgproxyfinder.app.checker

import com.tgproxyfinder.shared.AppEnv
import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.model.ProxyType
import com.tgproxyfinder.shared.net.HttpFetcher
import com.tgproxyfinder.shared.parser.ProxyParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import kotlin.test.Test

/**
 * Массовая параллельная проверка всего списка SoliSpirit для сравнения с TMProxySearch.
 * Запуск вручную: ./gradlew :composeApp:desktopTest --tests "*BulkCheck*"
 */
class BulkCheckTest {

    @Test
    fun bulkCheckAllSoliSpirit() = runBlocking {
        val tmp = File(System.getProperty("java.io.tmpdir"), "tgproxyfinder-smoke").apply { mkdirs() }
        AppEnv.init(tmp.absolutePath)

        val text = HttpFetcher().fetchText(
            "https://raw.githubusercontent.com/SoliSpirit/mtproto/master/all_proxies.txt",
        )
        val parsed = ProxyParser.parseText(text, null, 0L)
        val entries = parsed.entries.filter { it.type == ProxyType.MTPROTO }
        println("BULK: всего MTProto: ${entries.size}")

        val checker = TdlightProxyChecker()
        check(checker.available) { "TDLib недоступен" }
        val semaphore = Semaphore(16)
        try {
            coroutineScope {
                val alive = entries.map { e ->
                    async(Dispatchers.Default) {
                        semaphore.withPermit {
                            e to checker.check(e, 10, 2)
                        }
                    }
                }.map { it.await() }
                var aliveCount = 0
                val reasons = HashMap<String, Int>()
                for ((e, r) in alive) {
                    if (r is CheckResult.Alive) {
                        aliveCount++
                        println("BULK: ALIVE ${e.hostPort()} latency=${r.latencyMs}ms")
                    } else {
                        val reason = (r as CheckResult.Dead).reason
                        reasons[reason] = (reasons[reason] ?: 0) + 1
                    }
                }
                println("BULK: ИТОГ живых=$aliveCount из ${entries.size}")
                reasons.forEach { (r, c) -> println("BULK: причина '$r' x$c") }
            }
        } finally {
            checker.close()
        }
        Unit
    }
}
