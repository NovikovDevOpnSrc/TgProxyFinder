package com.tgproxyfinder.shared.parser

import com.tgproxyfinder.shared.model.AliveStatus
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType

/**
 * Парсер списков прокси из текста источников.
 *
 * Поддерживаемые форматы (автоопределение по содержимому):
 *  1. JSON-массив объектов: [{"server":..,"port":..,"secret":..}] и вариации имён полей;
 *  2. строки host:port                          (SOCKS5 без авторизации);
 *  3. строки host:port:user:pass                (SOCKS5);
 *  4. строки user:pass@host:port                (SOCKS5);
 *  5. URI tg://proxy?... / tg://socks?... / https://t.me/proxy?... / t.me/socks?...
 *  6. строки socks5://[user:pass@]host:port     (SOCKS5);
 *  7. строки host:port:secret                   (MTProto, если secret похож на MTProto-секрет).
 */
object ProxyParser {

    data class ParseResult(
        val entries: List<ProxyEntry>,
        val totalLines: Int,
        val badLines: Int,
        val sampleBad: List<String>,
    )

    fun parseText(text: String, sourceId: String?, now: Long): ParseResult {
        val trimmed = text.trim()
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            parseJsonOrNull(trimmed, sourceId, now)
                ?: parseLines(trimmed, sourceId, now)
        } else {
            parseLines(trimmed, sourceId, now)
        }
    }

    // ------------------------------------------------------------- построчный

    private fun parseLines(text: String, sourceId: String?, now: Long): ParseResult {
        val entries = ArrayList<ProxyEntry>()
        var bad = 0
        val sampleBad = ArrayList<String>(4)
        var total = 0
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue
            total++
            val entry = parseLine(line)
            if (entry != null) {
                entries.add(entry.copy(sourceId = sourceId, firstSeenAt = now, lastSeenAt = now))
            } else {
                bad++
                if (sampleBad.size < 4) sampleBad.add(line.take(120))
            }
        }
        return ParseResult(entries, total, bad, sampleBad)
    }

    /** Разбор одной строки любого построчного формата. */
    fun parseLine(line: String, now: Long = 0L): ProxyEntry? {
        val l = line.trim()
        if (l.isEmpty()) return null

        // tg:// и t.me/... ссылки
        if (l.startsWith("tg://", ignoreCase = true) ||
            l.contains("://t.me/", ignoreCase = true) ||
            l.startsWith("t.me/", ignoreCase = true) ||
            l.contains("://telegram.me/", ignoreCase = true) ||
            l.startsWith("telegram.me/", ignoreCase = true) ||
            l.contains("://telegram.dog/", ignoreCase = true)
        ) {
            return parseTgStyleUri(l)
        }

        // схема socks5://... / socks://... / mtproto://...
        val schemeIdx = l.indexOf("://")
        if (schemeIdx > 0 && schemeIdx <= 8) {
            val scheme = l.substring(0, schemeIdx).lowercase()
            if (scheme == "socks5" || scheme == "socks4" || scheme == "socks" || scheme == "mtproto") {
                val rest = l.substring(schemeIdx + 3)
                val userInfoEnd = rest.lastIndexOf('@')
                return if (userInfoEnd >= 0) {
                    val creds = rest.substring(0, userInfoEnd)
                    val hostPort = rest.substring(userInfoEnd + 1)
                    val (user, pass) = splitCreds(creds) ?: return null
                    buildSocks5(hostPort, user, pass)
                } else {
                    if (scheme == "mtproto") null else buildSocks5(rest, null, null)
                }
            }
            // чужая схема (http://...) — не прокси-строка
            return null
        }

        // user:pass@host:port
        val atIdx = l.lastIndexOf('@')
        if (atIdx > 0) {
            val creds = l.substring(0, atIdx)
            val hostPort = l.substring(atIdx + 1)
            val (user, pass) = splitCreds(creds) ?: return null
            if (user != null) return buildSocks5(hostPort, user, pass)
        }

        // количеству частей по двоеточиям (IPv6 в списках практически не встречается)
        val parts = l.split(':')
        return when (parts.size) {
            2 -> buildSocks5(l, null, null)
            3 -> {
                val secret = parts[2]
                if (looksLikeMtprotoSecret(secret)) buildMtproto(parts[0], parts[1], secret)
                else null // host:port:user без пароля — неработоспособный SOCKS5
            }
            4 -> {
                val (user, pass) = splitCreds("${parts[2]}:${parts[3]}") ?: return null
                buildSocks5("${parts[0]}:${parts[1]}", user, pass)
            }
            else -> null
        }
    }

    private fun splitCreds(creds: String): Pair<String?, String?>? {
        if (creds.isEmpty()) return null to null
        val idx = creds.indexOf(':')
        return if (idx < 0) creds to null else creds.substring(0, idx) to creds.substring(idx + 1)
    }

    private fun buildSocks5(hostPort: String, user: String?, pass: String?): ProxyEntry? {
        val (host, port) = splitHostPort(hostPort) ?: return null
        return ProxyEntry(
            type = ProxyType.SOCKS5,
            host = host.trimEnd('.'),
            port = port,
            user = user?.takeIf { it.isNotEmpty() },
            pass = pass?.takeIf { it.isNotEmpty() },
        )
    }

    private fun buildMtproto(host: String, portStr: String, secret: String): ProxyEntry? {
        val port = portStr.toIntOrNull() ?: return null
        if (!validHost(host) || !validPort(port)) return null
        if (!looksLikeMtprotoSecret(secret)) return null
        return ProxyEntry(
            type = ProxyType.MTPROTO,
            host = host.trim().trim('[', ']').trimEnd('.'),
            port = port,
            secret = secret,
        )
    }

    fun splitHostPort(hostPort: String): Pair<String, Int>? {
        var s = hostPort.trim()
        if (s.startsWith("[")) {
            // [ipv6]:port
            val close = s.indexOf(']')
            if (close < 0) return null
            val host = s.substring(1, close)
            val rest = s.substring(close + 1)
            if (!rest.startsWith(":")) return null
            val port = rest.substring(1).toIntOrNull() ?: return null
            if (!validPort(port)) return null
            return host.lowercase() to port
        }
        val idx = s.lastIndexOf(':')
        if (idx < 0) return null
        val host = s.substring(0, idx)
        val port = s.substring(idx + 1).toIntOrNull() ?: return null
        if (!validHost(host) || !validPort(port)) return null
        return host.lowercase() to port
    }

    fun validHost(host: String): Boolean {
        val h = host.trim().trim('.', '[', ']')
        if (h.isEmpty() || h.length > 253) return false
        if (h.contains(' ') || h.contains('/')) return false
        // hostname / IPv4 / IPv6
        return h.all { c -> c.isLetterOrDigit() || c in ".-_:[]" }
    }

    fun validPort(port: Int): Boolean = port in 1..65535

    /**
     * MTProto-секрет:
     *  - 32 hex-символа (16 байт, простой);
     *  - "dd" + 32 hex (faketls с паддингом);
     *  - "ee" + 32 hex + домен (итоговая длина 66 hex-символов);
     * допускаем и более длинные dd/ee варианты.
     */
    fun looksLikeMtprotoSecret(s: String): Boolean {
        val t = s.trim()
        if (t.length < 32 || t.length > 96) return false
        if (t.startsWith("dd", true) || t.startsWith("ee", true)) {
            return isHex(t.substring(2)) && t.length >= 34
        }
        return isHex(t) && t.length >= 32
    }

    private fun isHex(s: String): Boolean = s.isNotEmpty() && s.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    // ------------------------------------------------------------- URI (tg://, t.me)

    fun parseTgStyleUri(uri: String): ProxyEntry? {
        val l = uri.trim()
        val queryStart = l.indexOf('?')
        val query = if (queryStart >= 0) l.substring(queryStart + 1) else ""
        if (query.isEmpty()) return null

        val schemeEnd = l.indexOf("://")
        val pathPart = if (queryStart >= 0) {
            if (schemeEnd >= 0) l.substring(schemeEnd + 3, queryStart)
            else l.substring(0, queryStart) // t.me/proxy?...
        } else {
            l.substringAfter("://").ifEmpty { l }
        }
        val path = pathPart.substringAfterLast('/').lowercase()

        val params = parseQueryParams(query)
        val server = params["server"] ?: params["host"]
        val port = params["port"]?.toIntOrNull()
        if (server == null || port == null) return null
        if (!validHost(server) || !validPort(port)) return null

        return when (path) {
            "proxy" -> {
                val secret = params["secret"]
                if (secret == null || !looksLikeMtprotoSecret(secret)) null
                else ProxyEntry(
                    type = ProxyType.MTPROTO,
                    host = server.trim().trim('[', ']').trimEnd('.').lowercase(),
                    port = port,
                    secret = secret,
                )
            }
            "socks", "socks5" -> ProxyEntry(
                type = ProxyType.SOCKS5,
                host = server.trim().trim('[', ']').trimEnd('.').lowercase(),
                port = port,
                user = params["user"],
                pass = params["pass"],
            )
            else -> null
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        val map = HashMap<String, String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            val k = percentDecode(pair.substring(0, eq).lowercase())
            val v = percentDecode(pair.substring(eq + 1))
            if (k.isNotEmpty()) map[k] = v
        }
        return map
    }

    private fun percentDecode(s: String): String {
        if (!s.contains('%')) return s
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length + 1) {
                val hex = s.substring(i + 1, minOf(i + 3, s.length))
                val code = hex.toIntOrNull(16)
                if (hex.length == 2 && code != null) {
                    out.append(code.toChar())
                    i += 3
                    continue
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }

    // ------------------------------------------------------------- JSON

    fun parseJsonOrNull(text: String, sourceId: String?, now: Long): ParseResult? {
        return try {
            val element = kotlinx.serialization.json.Json.parseToJsonElement(text)
            val array = findProxyArray(element) ?: return null
            val entries = ArrayList<ProxyEntry>()
            var bad = 0
            val sampleBad = ArrayList<String>(4)
            for (item in array) {
                if (item !is kotlinx.serialization.json.JsonObject) {
                    bad++
                    continue
                }
                val entry = parseJsonObject(item)
                if (entry != null) {
                    entries.add(entry.copy(sourceId = sourceId, firstSeenAt = now, lastSeenAt = now))
                } else {
                    bad++
                    if (sampleBad.size < 4) sampleBad.add(item.toString().take(120))
                }
            }
            if (entries.isEmpty() && array.size > 0 && bad == array.size) null
            else ParseResult(entries, array.size, bad, sampleBad)
        } catch (_: Exception) {
            null
        }
    }

    /** Ищет массив прокси: сам корень, либо первое массив-поле объекта. */
    private fun findProxyArray(element: kotlinx.serialization.json.JsonElement): List<kotlinx.serialization.json.JsonElement>? {
        return when (element) {
            is kotlinx.serialization.json.JsonArray ->
                if (element.all { it is kotlinx.serialization.json.JsonObject }) element.toList() else element.toList()
            is kotlinx.serialization.json.JsonObject -> {
                for ((_, v) in element) {
                    if (v is kotlinx.serialization.json.JsonArray && v.isNotEmpty() &&
                        v.all { it is kotlinx.serialization.json.JsonObject }
                    ) {
                        return v.toList()
                    }
                }
                null
            }
            else -> null
        }
    }

    private fun parseJsonObject(obj: kotlinx.serialization.json.JsonObject): ProxyEntry? {
        fun str(vararg keys: String): String? {
            for (k in keys) {
                val v = obj[k] as? kotlinx.serialization.json.JsonPrimitive ?: continue
                if (v.isString || v.content.toLongOrNull() != null) {
                    if (v.content.isNotEmpty()) return v.content
                }
            }
            return null
        }

        val host = str("server", "host", "ip", "address", "hostname") ?: return null
        val port = str("port")?.toIntOrNull() ?: return null
        if (!validHost(host) || !validPort(port)) return null
        val h = host.trim().trim('[', ']').trimEnd('.').lowercase()

        val secret = str("secret")
        if (secret != null && looksLikeMtprotoSecret(secret)) {
            return ProxyEntry(type = ProxyType.MTPROTO, host = h, port = port, secret = secret)
        }
        val user = str("user", "username", "login")
        val pass = str("pass", "password")
        if (secret == null || secret.isEmpty()) {
            return ProxyEntry(type = ProxyType.SOCKS5, host = h, port = port, user = user, pass = pass)
        }
        // secret есть, но не похож на MTProto — считаем SOCKS5
        return ProxyEntry(type = ProxyType.SOCKS5, host = h, port = port, user = user, pass = pass)
    }
}
