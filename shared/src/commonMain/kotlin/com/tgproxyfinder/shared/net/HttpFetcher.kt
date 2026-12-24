package com.tgproxyfinder.shared.net

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders

/** Ошибка загрузки. */
class FetchException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Создание HttpClient с движком платформы (CIO на desktop, OkHttp на Android). */
expect fun createHttpClient(): HttpClient

private const val MAX_BYTES: Int = 8 * 1024 * 1024

/**
 * Загрузка текстовых списков. Для raw.githubusercontent.com при недоступности
 * прямого запроса используется fallback через GitHub Contents API.
 */
class HttpFetcher(private val githubToken: String? = null) {

    private val client by lazy { createHttpClient() }

    suspend fun fetchText(url: String): String {
        val direct = tryFetch(url)
        if (direct != null) return direct

        val apiFallback = toGithubContentsApiUrl(url)
            ?: throw FetchException("Не удалось загрузить $url")
        val viaApi = tryFetch(apiFallback)
        if (viaApi != null) {
            val bytes = decodeGithubContentsJson(viaApi)
                ?: throw FetchException("Неожиданный ответ GitHub API для $url")
            return decodeUtf8(bytes)
        }
        throw FetchException("Не удалось загрузить $url (прямой запрос и GitHub API)")
    }

    /** GET с ограничением размера; null вместо исключения при сетевой ошибке. */
    suspend fun tryFetch(url: String): String? = try {
        fetchLimited(url)
    } catch (_: Exception) {
        null
    }

    private suspend fun fetchLimited(url: String): String {
        val bytes = client.prepareGet(url) {
            header(HttpHeaders.UserAgent, "TgProxyFinder/1.0")
            header(
                HttpHeaders.Accept,
                if (url.contains("api.github.com")) "application/vnd.github+json" else "text/plain, application/json, */*",
            )
            if (githubToken != null && url.contains("github.com", ignoreCase = true)) {
                header(HttpHeaders.Authorization, "Bearer $githubToken")
            }
        }.execute { response ->
            if (!response.status.value.let { it in 200..299 }) {
                throw FetchException("HTTP ${response.status.value} для $url")
            }
            response.bodyAsBytes()
        }
        if (bytes.size > MAX_BYTES) throw FetchException("Ответ превышает 8 МБ: $url")
        return decodeUtf8(bytes)
    }

    companion object {
        /** raw.githubusercontent.com/{owner}/{repo}/{branch}/{path} -> Contents API. */
        fun toGithubContentsApiUrl(rawUrl: String): String? {
            val m = Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$")
                .find(rawUrl.trim()) ?: return null
            val (owner, repo, branch, path) = m.destructured
            return "https://api.github.com/repos/$owner/$repo/contents/$path?ref=$branch"
        }

        /** Достаёт поле content (base64) из JSON-ответа GitHub Contents API. */
        fun decodeGithubContentsJson(json: String): ByteArray? = try {
            val element = kotlinx.serialization.json.Json.parseToJsonElement(json)
            val content = (element as? kotlinx.serialization.json.JsonObject)
                ?.get("content") as? kotlinx.serialization.json.JsonPrimitive ?: return null
            decodeBase64(content.content)
        } catch (_: Exception) {
            null
        }
    }
}

/** Декодирование UTF-8 в строку с защитой от битых последовательностей. */
internal fun decodeUtf8(bytes: ByteArray): String {
    val sb = StringBuilder(bytes.size)
    var i = 0
    while (i < bytes.size) {
        val b = bytes[i].toInt() and 0xFF
        when {
            b < 0x80 -> {
                sb.append(b.toChar()); i++
            }
            b and 0xE0 == 0xC0 && i + 1 < bytes.size -> {
                sb.append((((b and 0x1F) shl 6) or (bytes[i + 1].toInt() and 0x3F)).toChar()); i += 2
            }
            b and 0xF0 == 0xE0 && i + 2 < bytes.size -> {
                sb.append(
                    (((b and 0x0F) shl 12) or ((bytes[i + 1].toInt() and 0x3F) shl 6) or
                        (bytes[i + 2].toInt() and 0x3F)).toChar(),
                ); i += 3
            }
            b and 0xF8 == 0xF0 && i + 3 < bytes.size -> {
                val cp = ((b and 0x07) shl 18) or ((bytes[i + 1].toInt() and 0x3F) shl 12) or
                    ((bytes[i + 2].toInt() and 0x3F) shl 6) or (bytes[i + 3].toInt() and 0x3F)
                val v = cp - 0x10000
                sb.append((0xD800 + (v shr 10)).toChar())
                sb.append((0xDC00 + (v and 0x3FF)).toChar())
                i += 4
            }
            else -> {
                sb.append('\uFFFD'); i++
            }
        }
    }
    return sb.toString()
}

/** Декодирование base64 без внешних зависимостей. */
internal fun decodeBase64(input: String): ByteArray {
    val table = IntArray(128) { -1 }
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    alphabet.forEachIndexed { i, c -> table[c.code] = i }

    val out = ArrayList<Byte>(input.length / 4 * 3)
    var acc = 0
    var bits = 0
    for (c in input) {
        if (c == '=') break
        val v = if (c.code < 128) table[c.code] else -1
        if (v < 0) continue
        acc = (acc shl 6) or v
        bits += 6
        if (bits >= 8) {
            bits -= 8
            out.add(((acc shr bits) and 0xFF).toByte())
        }
    }
    return out.toByteArray()
}
