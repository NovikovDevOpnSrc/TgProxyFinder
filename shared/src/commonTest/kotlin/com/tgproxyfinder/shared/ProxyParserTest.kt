package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.model.ProxyType
import com.tgproxyfinder.shared.parser.ProxyParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SECRET_PLAIN = "160dd8f1be686ce0e91e5b3e63c393aa" // 32 hex
private const val SECRET_DD = "dd160dd8f1be686ce0e91e5b3e63c393aa" // dd + 32 hex
private const val SECRET_EE = "ee160dd8f1be686ce0e91e5b3e63c393aaa0d4fddd4aa98c34d13c5a86e9b6b0e6" // ee + 32 hex + домен (32 hex)

class ProxyParserTest {

    @Test
    fun hostPort() {
        val e = ProxyParser.parseLine("208.102.51.6:58208")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals("208.102.51.6", e.host)
        assertEquals(58208, e.port)
        assertNull(e.user)
        assertNull(e.pass)
    }

    @Test
    fun hostPortUserPass() {
        val e = ProxyParser.parseLine("1.2.3.4:1080:myuser:mypass")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals("myuser", e.user)
        assertEquals("mypass", e.pass)
    }

    @Test
    fun userPassAtHostPort() {
        val e = ProxyParser.parseLine("8888:8888@47.236.168.243:1080")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals("47.236.168.243", e.host)
        assertEquals(1080, e.port)
        assertEquals("8888", e.user)
        assertEquals("8888", e.pass)
    }

    @Test
    fun socks5Scheme() {
        val e = ProxyParser.parseLine("socks5://user:pass@5.6.7.8:1080")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals("5.6.7.8", e.host)
        assertEquals("user", e.user)
        assertEquals("pass", e.pass)
    }

    @Test
    fun socks5SchemeNoCreds() {
        val e = ProxyParser.parseLine("socks5://9.9.9.9:1080")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals(1080, e.port)
        assertNull(e.user)
    }

    @Test
    fun mtprotoColonSecret() {
        val e = ProxyParser.parseLine("proxy.example.com:443:$SECRET_DD")
        assertNotNull(e)
        assertEquals(ProxyType.MTPROTO, e.type)
        assertEquals(SECRET_DD, e.secret)
        assertEquals("proxy.example.com", e.host)
    }

    @Test
    fun mtprotoPlainSecret() {
        val e = ProxyParser.parseLine("proxy.example.com:443:$SECRET_PLAIN")
        assertNotNull(e)
        assertEquals(ProxyType.MTPROTO, e.type)
    }

    @Test
    fun tgProxyUri() {
        val e = ProxyParser.parseLine("tg://proxy?server=example.com&port=443&secret=$SECRET_EE")
        assertNotNull(e)
        assertEquals(ProxyType.MTPROTO, e.type)
        assertEquals("example.com", e.host)
        assertEquals(443, e.port)
        assertEquals(SECRET_EE, e.secret)
    }

    @Test
    fun tgSocksUri() {
        val e = ProxyParser.parseLine("tg://socks?server=example.com&port=1080&user=abc&pass=p%40ss")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
        assertEquals("abc", e.user)
        assertEquals("p@ss", e.pass)
    }

    @Test
    fun tmeProxyLink() {
        val e = ProxyParser.parseLine("https://t.me/proxy?server=srv.io&port=8080&secret=$SECRET_EE")
        assertNotNull(e)
        assertEquals(ProxyType.MTPROTO, e.type)
        assertEquals("srv.io", e.host)
    }

    @Test
    fun tmeSocksLink() {
        val e = ProxyParser.parseLine("https://t.me/socks?server=1.1.1.1&port=9050")
        assertNotNull(e)
        assertEquals(ProxyType.SOCKS5, e.type)
    }

    @Test
    fun badLinesRejected() {
        assertNull(ProxyParser.parseLine("это не прокси"))
        assertNull(ProxyParser.parseLine("host:99999"))
        assertNull(ProxyParser.parseLine("host:0"))
        assertNull(ProxyParser.parseLine(""))
        assertNull(ProxyParser.parseLine("https://example.com/some/page"))
        assertNull(ProxyParser.parseLine("1.2.3.4:1080:onlyuser"))
    }

    @Test
    fun textWithComments() {
        val text = """
            # список прокси
            10.0.0.1:1080

            // comment
            10.0.0.2:1080
        """.trimIndent()
        val r = ProxyParser.parseText(text, null, 0L)
        assertEquals(2, r.entries.size)
        assertEquals(2, r.totalLines)
    }

    @Test
    fun jsonArrayWithServerPortSecret() {
        val json = """
            [
              {"server": "a.example.com", "port": 443, "secret": "$SECRET_EE"},
              {"host": "b.example.com", "port": "8080", "secret": "$SECRET_DD"}
            ]
        """.trimIndent()
        val r = ProxyParser.parseText(json, null, 0L)
        assertEquals(2, r.entries.size)
        assertEquals(ProxyType.MTPROTO, r.entries[0].type)
        assertEquals(ProxyType.MTPROTO, r.entries[1].type)
        assertEquals("b.example.com", r.entries[1].host)
    }

    @Test
    fun jsonArraySocksWithIpPort() {
        val json = """[{"ip": "1.2.3.4", "port": 1080, "user": "u", "pass": "p"}]"""
        val r = ProxyParser.parseText(json, null, 0L)
        assertEquals(1, r.entries.size)
        assertEquals(ProxyType.SOCKS5, r.entries[0].type)
        assertEquals("u", r.entries[0].user)
    }

    @Test
    fun jsonObjectWithNestedArray() {
        val json = """{"updated": 12345, "proxies": [{"server": "x.io", "port": 1, "secret": "$SECRET_DD"}]}"""
        val r = ProxyParser.parseText(json, null, 0L)
        assertEquals(1, r.entries.size)
        assertEquals(ProxyType.MTPROTO, r.entries[0].type)
    }

    @Test
    fun dedupeByNormalizedKey() {
        val a = ProxyParser.parseLine("Example.COM:443")!!
        val b = ProxyParser.parseLine("example.com:443")!!
        assertEquals(a.key, b.key)

        val mtA = ProxyParser.parseLine("tg://proxy?server=X.io&port=1&secret=${SECRET_DD.uppercase()}")!!
        val mtB = ProxyParser.parseLine("tg://proxy?server=x.io&port=1&secret=$SECRET_DD")!!
        assertEquals(mtA.key, mtB.key)
    }
}
