package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.link.TgLinks
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import kotlin.test.Test
import kotlin.test.assertEquals

class TgLinksTest {

    @Test
    fun mtprotoLink() {
        val e = ProxyEntry(type = ProxyType.MTPROTO, host = "example.com", port = 443, secret = "dd160dd8f1be686ce0e91e5b3e63c393")
        assertEquals(
            "tg://proxy?server=example.com&port=443&secret=dd160dd8f1be686ce0e91e5b3e63c393",
            TgLinks.build(e),
        )
    }

    @Test
    fun socksLinkWithoutCreds() {
        val e = ProxyEntry(type = ProxyType.SOCKS5, host = "1.2.3.4", port = 1080)
        assertEquals("tg://socks?server=1.2.3.4&port=1080", TgLinks.build(e))
    }

    @Test
    fun socksLinkWithCreds() {
        val e = ProxyEntry(type = ProxyType.SOCKS5, host = "1.2.3.4", port = 1080, user = "us er", pass = "p@ss:word")
        assertEquals(
            "tg://socks?server=1.2.3.4&port=1080&user=us%20er&pass=p%40ss%3Aword",
            TgLinks.build(e),
        )
    }

    @Test
    fun roundTripParse() {
        val e = ProxyEntry(type = ProxyType.SOCKS5, host = "1.2.3.4", port = 1080, user = "abc", pass = "def")
        val link = TgLinks.build(e)
        val parsed = com.tgproxyfinder.shared.parser.ProxyParser.parseLine(link)
        assertEquals(e.host, parsed!!.host)
        assertEquals(e.port, parsed.port)
        assertEquals(e.user, parsed.user)
        assertEquals(e.pass, parsed.pass)
    }

    @Test
    fun encode() {
        assertEquals("abc123-_.~", TgLinks.encode("abc123-_.~"))
        assertEquals("%20%40%3A%2F%3F", TgLinks.encode(" @:/?"))
        assertEquals("%D0%B0", TgLinks.encode("а"))
    }
}
