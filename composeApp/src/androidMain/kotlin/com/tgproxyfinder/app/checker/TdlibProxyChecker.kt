package com.tgproxyfinder.app.checker

import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.log.AppLogger
import com.tgproxyfinder.shared.model.ProxyEntry
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Проверка прокси через нативную библиотеку Telegram (TDLib) для Android.
 * Используется метод TdApi.TestProxy, доступный до авторизации.
 */
class TdlibProxyChecker : ProxyChecker {

    private val clients = ArrayList<Client>(POOL_SIZE)
    private val roundRobin = AtomicInteger(0)

    @Volatile
    override var available: Boolean = false
        private set

    init {
        try {
            // Биндинги этого AAR (зеркало TGX) не грузят нативную библиотеку сами —
            // в статик-блоке Client.class нет System.loadLibrary. Грузим явно до
            // первого обращения к TDLib, иначе nativeClientExecute падает с
            // UnsatisfiedLinkError ("No implementation found").
            System.loadLibrary("tdjni")
            Client.execute(TdApi.SetLogVerbosityLevel(0))
            repeat(POOL_SIZE) {
                clients.add(Client.create({ }, null, null))
            }
            available = true
        } catch (t: Throwable) {
            available = false
            AppLogger.error(
                AppLogger.Category.APP,
                "Не удалось инициализировать нативную библиотеку Telegram (TDLib)",
                t,
            )
        }
    }

    override suspend fun check(entry: ProxyEntry, timeoutSec: Int, dcId: Int): CheckResult {
        if (!available || clients.isEmpty()) return CheckResult.Dead("библиотека недоступна")
        val client = clients[Math.floorMod(roundRobin.getAndIncrement(), clients.size)]
        val proxyType: TdApi.ProxyType = when (entry.type) {
            com.tgproxyfinder.shared.model.ProxyType.MTPROTO ->
                TdApi.ProxyTypeMtproto(entry.secret ?: return CheckResult.Dead("нет secret"))
            com.tgproxyfinder.shared.model.ProxyType.SOCKS5 ->
                TdApi.ProxyTypeSocks5(entry.user ?: "", entry.pass ?: "")
        }
        val startedAt = System.nanoTime()
        val proxy = TdApi.Proxy().apply {
            server = entry.host
            port = entry.port
            type = proxyType
        }
        val result = suspendCancellableCoroutine { cont ->
            client.send(
                TdApi.TestProxy(proxy, dcId, timeoutSec.toDouble()),
            ) { obj: TdApi.Object ->
                if (cont.isActive) cont.resume(obj)
            }
        }
        return when (result) {
            is TdApi.Ok -> CheckResult.Alive((System.nanoTime() - startedAt) / 1_000_000L)
            is TdApi.Error -> CheckResult.Dead("${result.code}: ${result.message}")
            else -> CheckResult.Dead("неожиданный ответ TDLib: ${result::class.simpleName}")
        }
    }

    override fun close() {
        // В этой сборке биндингов нет Client.close(): закрываем через TdApi.Close()
        clients.forEach { c ->
            try {
                c.send(TdApi.Close()) { }
            } catch (_: Exception) {
            }
        }
        clients.clear()
    }

    companion object {
        private const val POOL_SIZE = 4
    }
}
