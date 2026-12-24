package com.tgproxyfinder.shared.export

import com.tgproxyfinder.shared.link.TgLinks
import com.tgproxyfinder.shared.model.ProxyEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Формат экспорта списка прокси. */
enum class ExportFormat(val title: String, val extension: String) {
    TG_LINKS("Ссылки tg:// (по одной в строке)", "txt"),
    PLAIN("Простой список (host:port[:secret|:user:pass])", "txt"),
    JSON("JSON", "json"),
}

/** Минимальное представление прокси для экспорта. */
@Serializable
data class ProxyExportItem(
    val type: String,
    val host: String,
    val port: Int,
    val secret: String? = null,
    val user: String? = null,
    val pass: String? = null,
)

/** Формирование файлов экспорта списка прокси. */
object ProxyExport {

    fun content(entries: List<ProxyEntry>, format: ExportFormat): String = when (format) {
        ExportFormat.TG_LINKS -> tgLinks(entries)
        ExportFormat.PLAIN -> plain(entries)
        ExportFormat.JSON -> json(entries)
    }

    /** tg://-ссылки — можно вставить в Telegram/передать другому пользователю. */
    fun tgLinks(entries: List<ProxyEntry>): String =
        entries.joinToString("\n") { TgLinks.build(it) }

    /** Текстовый список в распространённых построчных форматах источников. */
    fun plain(entries: List<ProxyEntry>): String = entries.joinToString("\n") { e ->
        when (e.type) {
            com.tgproxyfinder.shared.model.ProxyType.MTPROTO ->
                "${e.host}:${e.port}:${e.secret ?: ""}"
            com.tgproxyfinder.shared.model.ProxyType.SOCKS5 -> buildString {
                append(e.host).append(':').append(e.port)
                if (!e.user.isNullOrEmpty() && !e.pass.isNullOrEmpty()) {
                    append(':').append(e.user).append(':').append(e.pass)
                }
            }
        }
    }

    /** JSON-массив (поля type/host/port/secret/user/pass). */
    fun json(entries: List<ProxyEntry>): String {
        val items = entries.map { e ->
            ProxyExportItem(
                type = e.type.name,
                host = e.host,
                port = e.port,
                secret = e.secret,
                user = e.user,
                pass = e.pass,
            )
        }
        return Json { prettyPrint = true }.encodeToString(ListSerializer(ProxyExportItem.serializer()), items)
    }

    /** Имя файла по умолчанию для формата. */
    fun defaultFileName(format: ExportFormat): String = when (format) {
        ExportFormat.TG_LINKS -> "tgproxyfinder-proxies-links.txt"
        ExportFormat.PLAIN -> "tgproxyfinder-proxies.txt"
        ExportFormat.JSON -> "tgproxyfinder-proxies.json"
    }
}
