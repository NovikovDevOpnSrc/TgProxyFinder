package com.tgproxyfinder.shared.link

import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType

/**
 * Построение ссылок для добавления прокси в Telegram.
 *
 * Всегда генерируются только нативные ссылки tg:// (не https://t.me):
 *  - MTProto: tg://proxy?server=...&port=...&secret=...
 *  - SOCKS5:  tg://socks?server=...&port=...[&user=...&pass=...]
 */
object TgLinks {

    fun build(entry: ProxyEntry): String = when (entry.type) {
        ProxyType.MTPROTO -> {
            requireNotNull(entry.secret) { "MTProto proxy must have a secret" }
            "tg://proxy?server=${encode(entry.host)}&port=${entry.port}&secret=${encode(entry.secret)}"
        }
        ProxyType.SOCKS5 -> buildString {
            append("tg://socks?server=")
            append(encode(entry.host))
            append("&port=")
            append(entry.port)
            if (!entry.user.isNullOrEmpty()) {
                append("&user=")
                append(encode(entry.user))
            }
            if (!entry.pass.isNullOrEmpty()) {
                append("&pass=")
                append(encode(entry.pass))
            }
        }
    }

    private val HEX = "0123456789ABCDEF".toCharArray()

    /** Процентное кодирование параметра URI (UTF-8). */
    fun encode(s: String): String {
        val sb = StringBuilder(s.length + 16)
        var i = 0
        while (i < s.length) {
            val c = s[i].code
            // объединяем суррогатную пару в кодовую точку
            val cp = if (c in 0xD800..0xDBFF && i + 1 < s.length && s[i + 1].code in 0xDC00..0xDFFF) {
                val v = 0x10000 + ((c - 0xD800) shl 10) + (s[i + 1].code - 0xDC00)
                i++
                v
            } else {
                c
            }
            i++
            when {
                cp < 0x80 -> appendByte(sb, cp, false)
                cp < 0x800 -> {
                    appendByte(sb, 0xC0 or (cp shr 6), true)
                    appendByte(sb, 0x80 or (cp and 0x3F), false)
                }
                cp < 0x10000 -> {
                    appendByte(sb, 0xE0 or (cp shr 12), true)
                    appendByte(sb, 0x80 or ((cp shr 6) and 0x3F), false)
                    appendByte(sb, 0x80 or (cp and 0x3F), false)
                }
                else -> {
                    appendByte(sb, 0xF0 or (cp shr 18), true)
                    appendByte(sb, 0x80 or ((cp shr 12) and 0x3F), false)
                    appendByte(sb, 0x80 or ((cp shr 6) and 0x3F), false)
                    appendByte(sb, 0x80 or (cp and 0x3F), false)
                }
            }
        }
        return sb.toString()
    }

    private fun appendByte(sb: StringBuilder, value: Int, percent: Boolean) {
        val v = value and 0xFF
        if (!percent && (v in 'A'.code..'Z'.code || v in 'a'.code..'z'.code ||
                v in '0'.code..'9'.code || v == '-'.code || v == '_'.code ||
                v == '.'.code || v == '~'.code)
        ) {
            sb.append(v.toChar())
        } else {
            sb.append('%')
            sb.append(HEX[(v shr 4) and 0xF])
            sb.append(HEX[v and 0xF])
        }
    }
}
