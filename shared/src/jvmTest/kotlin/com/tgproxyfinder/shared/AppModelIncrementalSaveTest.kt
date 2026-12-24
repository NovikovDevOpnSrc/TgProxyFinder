package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import com.tgproxyfinder.shared.store.FileIo
import com.tgproxyfinder.shared.store.JsonStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.ListSerializer
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Инкрементальное сохранение: статусы попадают на диск ещё ДО конца проверки. */
class AppModelIncrementalSaveTest {

    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        val tmp = Files.createTempDirectory("tgpf-save-test").toFile()
        AppEnv.init(tmp.absolutePath)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    /** Все отвечают быстро, кроме блокирующей записи — она висит до release. */
    private class FakeChecker(private val gate: CompletableDeferred<Unit>) : ProxyChecker {
        override val available = true

        override suspend fun check(entry: ProxyEntry, timeoutSec: Int, dcId: Int): CheckResult {
            if (entry.host == BLOCKER) {
                gate.await()
                return CheckResult.Dead("unreachable")
            }
            delay(10)
            return CheckResult.Alive(100)
        }
    }

    @Test
    fun savesStatusesWhileCheckStillRunning() {
        val gate = CompletableDeferred<Unit>()

        // В реальном приложении записи живут в базе модели (загружены из store
        // или влиты из источников); checkProxies обновляет статусы только известных
        // базе записей. Сеем их в store ДО создания модели — init загрузит в proxyMap.
        val fast = (1..450).map {
            ProxyEntry(type = ProxyType.SOCKS5, host = "h$it.example.com", port = 1080)
        }
        val blocker = ProxyEntry(type = ProxyType.SOCKS5, host = BLOCKER, port = 1080)
        JsonStore().save("proxies.json", fast + blocker, ListSerializer(ProxyEntry.serializer()))

        val model = AppModel(FakeChecker(gate), scope)
        // все записи проверяются параллельно (блокирующая не мешает остальным);
        // таймаут поднят, чтобы блокирующая не отвалилась по нему раньше времени
        model.updateSettings { it.copy(parallelism = 600, checkTimeoutSec = 60) }

        model.checkProxies(model.proxies.value)

        // дожидаемся, когда все быстрые записи проверены (блокирующая держит проверку)
        runBlocking {
            withTimeout(15_000) {
                while ((model.checkProgress.value?.done ?: 0) < fast.size) delay(20)
            }
        }
        assertTrue(model.checkRunning, "проверка должна ещё идти, пока блокирующая запись не отвечена")

        // статус 200-й и 400-й записи уже должен быть на диске (SAVE_EVERY = 200);
        // чтение ретраится — на Windows попадает в окно атомарной замены файла
        var json: String? = null
        runBlocking {
            withTimeout(10_000) {
                while (json == null) {
                    json = FileIo.readTextOrNull("proxies.json")
                    if (json == null) delay(50)
                }
            }
        }
        assertNotNull(json, "proxies.json должен существовать до конца проверки")
        assertTrue(json.contains("\"lastCheckAt\""), "в файле должны быть проверенные статусы")

        gate.complete(Unit)
        runBlocking {
            withTimeout(15_000) {
                while (model.checkRunning) delay(20)
            }
        }
        assertTrue(json.isNotBlank())
    }

    companion object {
        private const val BLOCKER = "blocker.example.com"
    }
}
