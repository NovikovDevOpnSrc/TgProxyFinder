package com.tgproxyfinder.app.checker

import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.log.AppLogger
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import it.tdlight.ClientFactory
import it.tdlight.Init
import it.tdlight.Log
import it.tdlight.ResultHandler
import it.tdlight.TelegramClient
import it.tdlight.UpdatesHandler
import it.tdlight.jni.TdApi
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Проверка прокси через нативную библиотеку Telegram (TDLib / TDLight) для desktop.
 * Используется метод TdApi.TestProxy, доступный до авторизации.
 */
class TdlightProxyChecker : ProxyChecker {

    private var factory: ClientFactory? = null
    private val clients = ArrayList<TelegramClient>(POOL_SIZE)
    private val roundRobin = AtomicInteger(0)

    @Volatile
    override var available: Boolean = false
        private set

    init {
        try {
            Init.init()
            Log.setVerbosityLevel(0)
            val f = ClientFactory.create()
            factory = f
            repeat(POOL_SIZE) {
                val client = f.createClient()
                client.initialize(UpdatesHandler { _ -> }, null, null)
                clients.add(client)
            }
            available = true
        } catch (t: Throwable) {
            available = false
            AppLogger.error(
                AppLogger.Category.APP,
                "Не удалось инициализировать нативную библиотеку Telegram (TDLight)",
                t,
            )
        }
    }

    override suspend fun check(entry: ProxyEntry, timeoutSec: Int, dcId: Int): CheckResult {
        if (!available || clients.isEmpty()) return CheckResult.Dead("библиотека недоступна")
        val client = clients[Math.floorMod(roundRobin.getAndIncrement(), clients.size)]
        val proxyType: TdApi.ProxyType = when (entry.type) {
            ProxyType.MTPROTO ->
                TdApi.ProxyTypeMtproto(entry.secret ?: return CheckResult.Dead("нет secret"))
            ProxyType.SOCKS5 ->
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
                ResultHandler<TdApi.Ok> { obj ->
                    if (cont.isActive) cont.resume(obj)
                },
            )
        }
        return when (result) {
            is TdApi.Ok -> CheckResult.Alive((System.nanoTime() - startedAt) / 1_000_000L)
            is TdApi.Error -> CheckResult.Dead("${result.code}: ${result.message}")
            else -> CheckResult.Dead("неожиданный ответ TDLib: ${result::class.simpleName}")
        }
    }

    override fun close() {
        clients.clear()
        try {
            factory?.close()
        } catch (_: Exception) {
        }
        factory = null
    }

    companion object {
        /** Пул клиентов TDLib: каждый обрабатывает запросы конкурентно. */
        private const val POOL_SIZE = 4
    }
}
