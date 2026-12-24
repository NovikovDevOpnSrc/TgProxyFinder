package com.tgproxyfinder.shared.model

import kotlinx.serialization.Serializable

/** Тип прокси. */
enum class ProxyType { MTPROTO, SOCKS5 }

/** Статус работоспособности прокси. */
enum class AliveStatus { UNKNOWN, ALIVE, DEAD }

@Serializable
data class ProxySource(
    val id: String,
    val url: String,
    val addedAt: Long,
    val enabled: Boolean = true,
    val lastFetchAt: Long? = null,
    val lastFetchOk: Boolean? = null,
    val lastProxyCount: Int = 0,
    val lastError: String? = null,
    /** manual | seed | auto */
    val origin: String = "manual",
)

@Serializable
data class Exclusion(
    /** URL файла либо "owner/repo" */
    val pattern: String,
    val reason: String,
    val createdAt: Long,
)

@Serializable
data class ProxyEntry(
    val type: ProxyType,
    val host: String,
    val port: Int,
    val secret: String? = null,
    val user: String? = null,
    val pass: String? = null,
    val sourceId: String? = null,
    val alive: AliveStatus = AliveStatus.UNKNOWN,
    val lastLatencyMs: Long? = null,
    val lastCheckAt: Long? = null,
    val consecutiveFailures: Int = 0,
    val firstSeenAt: Long = 0,
    val lastSeenAt: Long = 0,
) {
    val key: String
        get() = normalizeKey(type, host, port, secret, user, pass)

    fun hostPort(): String = "$host:$port"
}

/** Ключ дедупликации прокси. */
fun normalizeKey(
    type: ProxyType,
    host: String,
    port: Int,
    secret: String?,
    user: String?,
    pass: String?,
): String {
    val cred = when (type) {
        ProxyType.MTPROTO -> secret?.lowercase().orEmpty()
        ProxyType.SOCKS5 -> (user?.lowercase().orEmpty()) + ":" + (pass.orEmpty())
    }
    return type.name + "|" + host.lowercase() + ":" + port + "|" + cred
}

@Serializable
data class AppSettings(
    /** Таймаут проверки одного прокси, сек */
    val checkTimeoutSec: Int = 10,
    /** Общий уровень параллельности проверки */
    val parallelism: Int = 32,
    /** Дата-центр Telegram для проверки (1..5) */
    val dcId: Int = 2,
    /** Необязательный GitHub PAT для автопоиска (повышает лимиты API) */
    val githubToken: String = "",
    /** Автоудаление мёртвых прокси после N неудач подряд (0 = отключено) */
    val autoRemoveDeadAfter: Int = 0,
    /** Область «пропустить проверенных»: не перепроверять прокси, проверенные менее N минут назад (0 = выкл.) */
    val skipCheckedWithinMin: Int = 0,
    /** Язык интерфейса: "auto" (по языку системы) | "ru" | "en" */
    val lang: String = "auto",
)

/** Кандидат, найденный автопоиском на GitHub. */
data class SourceCandidate(
    val repoFullName: String,
    val repoUrl: String,
    val stars: Int,
    val description: String?,
    val rawUrl: String,
    val proxyCount: Int,
)
