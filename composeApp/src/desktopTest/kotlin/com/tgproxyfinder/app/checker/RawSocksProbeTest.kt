package com.tgproxyfinder.app.checker

import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.test.Test

/**
 * Диагностический тест: сырой SOCKS5 + MTProto req_pq через публичный SOCKS5.
 * Отвечает на вопрос: пропускает ли эта сеть проксированный MTProto-трафик к DC Telegram.
 * Запуск вручную: ./gradlew :composeApp:desktopTest --tests "*RawSocksProbe*"
 */
class RawSocksProbeTest {

    @Test
    fun probe() {
        val proxies = listOf(
            "77.51.182.67" to 1080,
            "213.165.54.5" to 1080,
            "195.3.219.148" to 1081,
        )
        val dc = "149.154.167.50" // DC2
        for ((host, port) in proxies) {
            try {
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, port), 8000)
                    s.soTimeout = 8000
                    val out = DataOutputStream(s.getOutputStream())
                    val ins = DataInputStream(s.getInputStream())

                    // SOCKS5: greeting (no auth)
                    out.write(byteArrayOf(0x05, 0x01, 0x00)); out.flush()
                    val m = ins.readNBytes(2)
                    println("PROBE $host SOCKS greeting: ${m.joinToString(" ") { "%02x".format(it) }}")

                    // CONNECT dc:443
                    out.write(byteArrayOf(0x05, 0x01, 0x00, 0x01) + dc.split(".").map { it.toInt().toByte() }.toByteArray() +
                        byteArrayOf(0x01.toByte(), 0xBB.toByte())); out.flush()
                    val resp = ins.readNBytes(4)
                    println("PROBE $host CONNECT resp: ${resp.joinToString(" ") { "%02x".format(it) }}")
                    if (resp.size >= 2 && resp[1] == 0.toByte()) {
                        // пропустить bnd.addr/port
                        when (resp[3]) {
                            0x01.toByte() -> ins.readNBytes(6)
                            0x03.toByte() -> { val l = ins.read().toInt(); ins.readNBytes(l + 2) }
                            0x04.toByte() -> ins.readNBytes(18)
                        }
                        // MTProto unencrypted req_pq: auth_key_id=0 (8), msg_id (8), len (4), req_pq ctor 0x60469778 + nonce(16) + паддинг до 64
                        val msg = ByteArray(64)
                        val body = byteArrayOf(
                            0x78, 0x97.toByte(), 0x46, 0x60, // req_pq LE
                        ) + ByteArray(16) { (it * 7 + 3).toByte() } // nonce
                        // msg_id: unix * 2^32
                        val msgId = (System.currentTimeMillis() / 1000 - 1420070400L) * 4294967296L
                        for (i in 0 until 8) { msg[8 + i] = (msgId ushr (8 * (7 - i))).toByte() }
                        val len = 20 + 16 // ctor + nonce
                        for (i in 0 until 4) { msg[16 + i] = ((len ushr (8 * i))).toByte() }
                        System.arraycopy(body, 0, msg, 20, body.size)
                        out.write(msg); out.flush()
                        val reply = ByteArray(64)
                        val n = ins.read(reply)
                        println("PROBE $host DC reply ($n bytes): ${reply.take(minOf(n, 16)).joinToString(" ") { "%02x".format(it) }}")
                    } else {
                        println("PROBE $host CONNECT refused code=${resp.getOrNull(1)}")
                    }
                }
            } catch (e: Exception) {
                println("PROBE $host ERROR: ${e.message}")
            }
        }
    }
}
