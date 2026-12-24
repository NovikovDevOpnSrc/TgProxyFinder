package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.export.ExportFormat
import com.tgproxyfinder.shared.export.ProxyExport
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProxyExportTest {

    private val mtproto = ProxyEntry(
        type = ProxyType.MTPROTO,
        host = "mt.example.com",
        port = 443,
        secret = "dd160dd8f1be686ce0e91e5b3e63c393aa",
    )

    private val socks = ProxyEntry(
        type = ProxyType.SOCKS5,
        host = "1.2.3.4",
        port = 1080,
        user = "abc",
        pass = "d:f",
    )

    private val socksNoAuth = ProxyEntry(type = ProxyType.SOCKS5, host = "5.6.7.8", port = 9050)

    @Test
    fun tgLinksFormat() {
        val text = ProxyExport.tgLinks(listOf(mtproto, socksNoAuth))
        assertEquals(
            "tg://proxy?server=mt.example.com&port=443&secret=dd160dd8f1be686ce0e91e5b3e63c393aa\n" +
                "tg://socks?server=5.6.7.8&port=9050",
            text,
        )
    }

    @Test
    fun plainFormat() {
        val text = ProxyExport.plain(listOf(mtproto, socks, socksNoAuth))
        assertEquals(
            "mt.example.com:443:dd160dd8f1be686ce0e91e5b3e63c393aa\n" +
                "1.2.3.4:1080:abc:d:f\n" +
                "5.6.7.8:9050",
            text,
        )
    }

    @Test
    fun jsonFormat() {
        val text = ProxyExport.json(listOf(mtproto))
        assertTrue(text.contains("\"type\": \"MTPROTO\""))
        assertTrue(text.contains("\"host\": \"mt.example.com\""))
        assertTrue(text.contains("\"secret\": \"dd160dd8f1be686ce0e91e5b3e63c393aa\""))
        // и обратный разбор нашим же парсером
        val parsed = com.tgproxyfinder.shared.parser.ProxyParser.parseText(text, null, 0L)
        assertEquals(1, parsed.entries.size)
        assertEquals(mtproto.host, parsed.entries[0].host)
        assertEquals(mtproto.secret, parsed.entries[0].secret)
    }

    @Test
    fun dispatchAndNames() {
        assertEquals(ProxyExport.tgLinks(listOf(socksNoAuth)), ProxyExport.content(listOf(socksNoAuth), ExportFormat.TG_LINKS))
        assertTrue(ProxyExport.defaultFileName(ExportFormat.JSON).endsWith(".json"))
    }
}
