package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Проверка сценария «Стоп»: прогресс сбрасывается, модель готова к новой проверке. */
class AppModelCancelTest {

    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        val tmp = Files.createTempDirectory("tgpf-cancel-test").toFile()
        AppEnv.init(tmp.absolutePath)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    /** Первый вызов отвечает быстро, остальные висят до отмены. */
    private class FakeChecker : ProxyChecker {
        override val available = true
        private val calls = java.util.concurrent.atomic.AtomicInteger(0)

        override suspend fun check(entry: ProxyEntry, timeoutSec: Int, dcId: Int): CheckResult {
            val n = calls.incrementAndGet()
            return if (n == 1) {
                delay(50)
                CheckResult.Alive(100)
            } else {
                delay(60_000)
                CheckResult.Dead("unreachable")
            }
        }
    }

    @Test
    fun stopResetsProgressAndAllowsNewCheck() {
        val model = AppModel(FakeChecker(), scope)
        val entries = (1..5).map { ProxyEntry(type = ProxyType.SOCKS5, host = "h$it.example.com", port = 1080) }

        model.checkProxies(entries)
        runBlocking {
            withTimeout(5000) {
                while (model.checkProgress.value == null) delay(20)
            }
        }
        assertNotNull(model.checkProgress.value, "прогресс должен появиться после первого результата")
        assertTrue(model.checkRunning)

        model.cancelCheck()
        assertNull(model.checkProgress.value, "после «Стоп» прогресс должен сброситься мгновенно")

        // задание завершается (finally сохраняет результаты) — новая проверка доступна
        runBlocking {
            withTimeout(5000) {
                while (model.checkRunning) delay(20)
            }
        }
        assertNull(model.checkProgress.value, "после завершения задания прогресс остаётся сброшенным")

        model.checkProxies(entries.take(1))
        runBlocking {
            withTimeout(5000) {
                while (!model.checkRunning) delay(20)
            }
        }
        assertTrue(model.checkRunning, "повторная проверка должна запускаться")
        model.cancelCheck()
    }
}
